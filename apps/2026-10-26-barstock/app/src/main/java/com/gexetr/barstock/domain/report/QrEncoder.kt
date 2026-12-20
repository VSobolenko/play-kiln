package com.gexetr.barstock.domain.report

/**
 * A QR Code symbol as a matrix of modules — the encoder's only output, and the one thing a JVM
 * test can inspect without Android.
 *
 * Row `0` is the top of the symbol and column `0` its left edge, exactly as a camera sees it. The
 * matrix carries **no quiet zone**: the white border is a rendering decision, so it belongs to
 * whoever draws the bitmap (`PieceLabelPdf`) and never to the encoder. A test that wants the symbol
 * as text can use [asRows].
 *
 * @property version the QR version, `1…9`.
 * @property mask the data mask actually applied, `0…7` (chosen by the penalty score).
 */
class QrMatrix internal constructor(
    val version: Int,
    val mask: Int,
    private val modules: Array<BooleanArray>,
    private val functionModules: Array<BooleanArray>,
) {

    /** Side length in modules, `17 + 4 × version`. */
    val size: Int = modules.size

    /** Whether the module at [row], [col] is dark. */
    fun isDark(row: Int, col: Int): Boolean = modules[row][col]

    /**
     * Whether the module at [row], [col] belongs to a **function pattern** — a finder, a separator,
     * a timing line, an alignment pattern, the format information, the version information or the
     * dark module.
     *
     * Exposed because it is the only way to read a symbol back: a decoder has to know which modules
     * carry data before it can undo the mask and the zig-zag, and the label test does exactly that.
     */
    fun isFunctionModule(row: Int, col: Int): Boolean = functionModules[row][col]

    /** The symbol as `0`/`1` strings, for a failure message a human can read. */
    fun asRows(): List<String> = modules.map { row -> row.joinToString("") { if (it) "1" else "0" } }
}

/**
 * The one QR encoder this app ships.
 *
 * ## Why it is written here rather than added as a dependency
 *
 * A label is the app's promise that a physical offcut can be found again months later, so the
 * encoder has to be **correct** and it has to be **reviewable**. A third-party QR library would add
 * a few hundred kilobytes and a licence to a slot that already ships a solver, a camera pipeline and
 * a PDF writer, and the symbol it produced would be a black box in exactly the place where a defect
 * is invisible until a shop cannot scan anything.
 *
 * ## What it implements, and what it refuses
 *
 * **Byte mode, error correction M, versions 1 to 9, one data block layout per version, automatic
 * version selection, all eight data masks with the standard penalty score.** That is the whole of
 * what an offcut label needs: the payload is `barstock:<32 hex>?v=1`, 46 bytes, which lands on
 * version 4.
 *
 * It deliberately does **not** implement numeric or alphanumeric modes, Kanji, micro symbols,
 * structured append, versions 10–40, or error correction levels other than M. A payload longer than
 * [MAX_PAYLOAD_BYTES] throws instead of silently truncating: a label that encodes half an identity
 * resolves to nothing, which is worse than a failure that stops the print.
 *
 * ## How it was verified
 *
 * The algorithm was transcribed from a Python reference implementation of the same code and checked
 * against an independent reader: every symbol for versions 1–9 (payloads from 1 to 180 bytes, all
 * eight masks) decoded back to its exact payload through OpenCV's `QRCodeDetector`, which shares no
 * code with this file. `QrEncoderTest` then locks the parts a JVM test can see: the finder and
 * timing patterns, the dark module, the two format-information copies at their known ISO value, the
 * version-information bit string, the module count for the version, and a full **read-back** — mask
 * removed, zig-zag reversed, codewords de-interleaved and compared with the encoded data.
 */
object QrEncoder {

    /** Smallest version this encoder emits. */
    const val MIN_VERSION: Int = 1

    /**
     * Largest version this encoder emits.
     *
     * Capped at 9 because byte mode switches to a **16-bit** character count at version 10, and a
     * second count width is a second code path nothing here needs: version 9 at level M holds 180
     * bytes, and the label payload is 46.
     */
    const val MAX_VERSION: Int = 9

    /** The label payload's own shape: `barstock:` + 32 hex characters + `?v=1`. */
    const val LABEL_PAYLOAD_BYTES: Int = 46

    /**
     * Encodes [text] as UTF-8 bytes. The label only ever reaches this with an ASCII payload; UTF-8
     * is chosen so a future field cannot silently become `?` characters.
     */
    fun encode(text: String): QrMatrix = encode(text.toByteArray(Charsets.UTF_8))

    /**
     * Encodes [payload] into a symbol, choosing the smallest version that fits and the mask with the
     * lowest penalty score.
     *
     * @throws IllegalArgumentException when the payload does not fit any supported version.
     */
    fun encode(payload: ByteArray): QrMatrix {
        val version = versionFor(payload.size)
        val data = dataCodewords(payload, version)
        val codewords = interleave(data, version)
        return render(version, codewords)
    }

    // --- version tables (error correction level M) ---------------------------------------------

    /** Error correction codewords per block, indexed by version. Level M. */
    private val ECC_PER_BLOCK = intArrayOf(0, 10, 16, 26, 18, 24, 16, 18, 22, 22)

    /** Number of error correction blocks, indexed by version. Level M. */
    private val BLOCKS = intArrayOf(0, 1, 1, 1, 2, 2, 4, 4, 4, 5)

    /** Total codewords (data plus error correction), indexed by version. */
    private val TOTAL_CODEWORDS = intArrayOf(0, 26, 44, 70, 100, 134, 172, 196, 242, 292)

    /**
     * Longest payload the largest supported version can carry in byte mode at level M.
     *
     * Derived from the tables rather than written as a literal, so a capacity change cannot leave
     * this number describing a symbol the encoder no longer emits. It is not a `const` because an
     * array element is not a compile-time constant.
     */
    val MAX_PAYLOAD_BYTES: Int =
        TOTAL_CODEWORDS[MAX_VERSION] - ECC_PER_BLOCK[MAX_VERSION] * BLOCKS[MAX_VERSION] - 2

    /** Alignment pattern centres per version (ISO/IEC 18004 annex E); version 1 has none. */
    private val ALIGNMENT_CENTRES = arrayOf(
        intArrayOf(),
        intArrayOf(),
        intArrayOf(6, 18),
        intArrayOf(6, 22),
        intArrayOf(6, 26),
        intArrayOf(6, 30),
        intArrayOf(6, 34),
        intArrayOf(6, 22, 38),
        intArrayOf(6, 24, 42),
        intArrayOf(6, 26, 46),
    )

    /**
     * Remainder bits appended after the codewords so the encoding region is exactly filled
     * (ISO/IEC 18004 §7.6). Zero for version 1 and for versions 7–13.
     */
    private fun remainderBits(version: Int): Int = when (version) {
        2, 3, 4, 5, 6 -> 7
        else -> 0
    }

    private fun dataCodewordsPerVersion(version: Int): Int =
        TOTAL_CODEWORDS[version] - ECC_PER_BLOCK[version] * BLOCKS[version]

    /** Byte-mode capacity at level M: four mode bits plus an eight-bit character count. */
    private fun byteCapacity(version: Int): Int = (dataCodewordsPerVersion(version) * 8 - 12) / 8

    private fun versionFor(payloadLength: Int): Int {
        for (version in MIN_VERSION..MAX_VERSION) {
            if (payloadLength <= byteCapacity(version)) return version
        }
        throw IllegalArgumentException(
            "payload of $payloadLength bytes does not fit a version $MIN_VERSION…$MAX_VERSION " +
                "byte-mode symbol at level M (limit ${byteCapacity(MAX_VERSION)})",
        )
    }

    // --- data encoding -------------------------------------------------------------------------

    /**
     * Mode, count, payload, terminator, byte alignment and the two alternating pad codewords
     * (ISO/IEC 18004 §7.4.9–§7.4.10).
     */
    private fun dataCodewords(payload: ByteArray, version: Int): IntArray {
        val capacityBits = dataCodewordsPerVersion(version) * 8
        val bits = Bits(capacityBits)
        bits.put(MODE_BYTE, 4)
        bits.put(payload.size, 8)
        payload.forEach { bits.put(it.toInt() and 0xFF, 8) }
        bits.put(0, minOf(4, capacityBits - bits.size))
        bits.padToByteBoundary()
        val codewords = bits.toCodewords()
        var index = 0
        while (codewords.size < dataCodewordsPerVersion(version)) {
            codewords.add(if (index % 2 == 0) PAD_EVEN else PAD_ODD)
            index++
        }
        return codewords.toIntArray()
    }

    /**
     * Splits the data into blocks, appends each block's error correction codewords and interleaves
     * them (ISO/IEC 18004 §7.6).
     *
     * The block lengths are derived from the table rather than listed: every version at level M
     * fills its blocks evenly except that the first `dataTotal % blocks` blocks carry one extra
     * codeword, which is the rule the standard states.
     */
    private fun interleave(data: IntArray, version: Int): IntArray {
        val blocks = BLOCKS[version]
        val eccLength = ECC_PER_BLOCK[version]
        val divisor = rsDivisor(eccLength)
        val shortLength = data.size / blocks
        val longBlocks = data.size % blocks

        val dataBlocks = ArrayList<IntArray>(blocks)
        val eccBlocks = ArrayList<IntArray>(blocks)
        var offset = 0
        for (block in 0 until blocks) {
            val length = shortLength + if (block >= blocks - longBlocks) 1 else 0
            val slice = data.copyOfRange(offset, offset + length)
            offset += length
            dataBlocks += slice
            eccBlocks += rsRemainder(slice, divisor)
        }

        val out = ArrayList<Int>(data.size + eccLength * blocks)
        for (position in 0..shortLength) {
            dataBlocks.forEach { block -> if (position < block.size) out += block[position] }
        }
        for (position in 0 until eccLength) {
            eccBlocks.forEach { block -> out += block[position] }
        }
        return out.toIntArray()
    }

    // --- Reed–Solomon over GF(256), primitive polynomial 0x11D --------------------------------

    private val EXP = IntArray(512)
    private val LOG = IntArray(256)

    init {
        var value = 1
        for (index in 0 until 255) {
            EXP[index] = value
            LOG[value] = index
            value = value shl 1
            if (value and 0x100 != 0) value = value xor 0x11D
        }
        for (index in 255 until 512) EXP[index] = EXP[index - 255]
    }

    private fun multiply(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else EXP[LOG[a] + LOG[b]]

    /** The generator polynomial's coefficients, highest power first (ISO/IEC 18004 annex A). */
    private fun rsDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (index in 0 until degree) {
            for (position in 0 until degree) {
                result[position] = multiply(result[position], root)
                if (position + 1 < degree) result[position] = result[position] xor result[position + 1]
            }
            root = multiply(root, 0x02)
        }
        return result
    }

    private fun rsRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (byte in data) {
            val factor = byte xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (index in divisor.indices) {
                result[index] = result[index] xor multiply(divisor[index], factor)
            }
        }
        return result
    }

    // --- symbol construction -------------------------------------------------------------------

    private fun render(version: Int, codewords: IntArray): QrMatrix {
        var bestMask = 0
        var bestScore = Int.MAX_VALUE
        var best: Symbols? = null
        for (mask in 0..7) {
            val symbol = Symbols(version)
            symbol.drawFunctionPatterns()
            symbol.reserveFormatModules()
            val free = symbol.freeModuleCount()
            val expected = codewords.size * 8 + remainderBits(version)
            check(free == expected) {
                "version $version has $free free modules but ${codewords.size} codewords and " +
                    "${remainderBits(version)} remainder bits need $expected"
            }
            symbol.drawCodewords(codewords, remainderBits(version))
            symbol.applyMask(mask)
            symbol.drawFormatBits(mask)
            val score = symbol.penalty()
            if (score < bestScore) {
                bestScore = score
                bestMask = mask
                best = symbol
            }
        }
        val chosen = requireNotNull(best)
        return QrMatrix(version, bestMask, chosen.modules, chosen.functionModules)
    }

    /** The mutable drawing surface, kept private so no caller can hand a half-built symbol out. */
    private class Symbols(val version: Int) {
        val size: Int = 17 + 4 * version
        val modules: Array<BooleanArray> = Array(size) { BooleanArray(size) }
        val functionModules: Array<BooleanArray> = Array(size) { BooleanArray(size) }

        fun setFunction(row: Int, col: Int, dark: Boolean) {
            modules[row][col] = dark
            functionModules[row][col] = true
        }

        fun freeModuleCount(): Int = functionModules.sumOf { row -> row.count { !it } }

        /** Finder pattern plus its separator ring, at [row], [col] as the pattern's top-left. */
        fun drawFinder(row: Int, col: Int) {
            for (deltaRow in -1..7) {
                for (deltaCol in -1..7) {
                    val r = row + deltaRow
                    val c = col + deltaCol
                    if (r !in 0 until size || c !in 0 until size) continue
                    val inside = deltaRow in 0..6 && deltaCol in 0..6
                    val dark = inside && (
                        deltaRow == 0 || deltaRow == 6 || deltaCol == 0 || deltaCol == 6 ||
                            (deltaRow in 2..4 && deltaCol in 2..4)
                        )
                    setFunction(r, c, dark)
                }
            }
        }

        /** A 5×5 alignment pattern centred on [row], [col]. */
        fun drawAlignment(row: Int, col: Int) {
            for (deltaRow in -2..2) {
                for (deltaCol in -2..2) {
                    val ring = maxOf(kotlin.math.abs(deltaRow), kotlin.math.abs(deltaCol))
                    setFunction(row + deltaRow, col + deltaCol, ring != 1)
                }
            }
        }

        fun drawFunctionPatterns() {
            drawFinder(0, 0)
            drawFinder(0, size - 7)
            drawFinder(size - 7, 0)

            val centres = ALIGNMENT_CENTRES[version]
            val count = centres.size
            for (rowIndex in 0 until count) {
                for (colIndex in 0 until count) {
                    val isFinderCorner = (rowIndex == 0 && colIndex == 0) ||
                        (rowIndex == 0 && colIndex == count - 1) ||
                        (rowIndex == count - 1 && colIndex == 0)
                    if (isFinderCorner) continue
                    drawAlignment(centres[rowIndex], centres[colIndex])
                }
            }

            // Timing patterns: alternating, the module at index 8 being the first dark one.
            for (index in 8 until size - 8) {
                val dark = index % 2 == 0
                setFunction(6, index, dark)
                setFunction(index, 6, dark)
            }

            if (version >= 7) drawVersionBits()
        }

        /**
         * Reserves both format-information copies and the dark module before any data is placed.
         *
         * Index `6` is skipped on both axes: those two modules belong to the timing patterns, not
         * to the format information, and writing them here would leave the symbol with a broken
         * clock line — visible to a reader as a decode failure and to a human as a symbol that
         * almost looks right.
         */
        fun reserveFormatModules() {
            for (index in 0..8) {
                if (index == 6) continue
                setFunction(8, index, false)
                setFunction(index, 8, false)
            }
            for (index in 0 until 8) {
                setFunction(size - 1 - index, 8, false)
                setFunction(8, size - 1 - index, false)
            }
        }

        /**
         * The two format-information copies (ISO/IEC 18004 §7.9.1), least significant bit first in
         * each copy, and the always-dark module.
         *
         * Copy 1 runs **down column 8** with bits 0–7 and **across row 8** with bits 14–7; copy 2
         * mirrors it — bits 0–7 across row 8 at the right edge, bits 14–8 down column 8 at the
         * bottom edge. The dark module sits at `(4 × version + 9, 8)` and is never written by a
         * data bit.
         */
        fun drawFormatBits(mask: Int) {
            val bits = formatBits(mask)
            fun bit(index: Int): Boolean = (bits ushr index) and 1 != 0
            for (index in 0..5) {
                setFunction(index, 8, bit(index))
                setFunction(8, index, bit(14 - index))
                setFunction(8, size - 1 - index, bit(index))
                setFunction(size - 1 - index, 8, bit(14 - index))
            }
            setFunction(7, 8, bit(6))
            setFunction(8, 7, bit(8))
            setFunction(8, 8, bit(7))
            setFunction(8, size - 7, bit(6))
            setFunction(8, size - 8, bit(7))
            setFunction(size - 7, 8, bit(8))
            setFunction(size - 8, 8, true)
        }

        /** Version information, 18 bits in two mirrored 3×6 blocks (ISO/IEC 18004 §7.10). */
        private fun drawVersionBits() {
            val bits = versionBits(version)
            for (index in 0 until 6) {
                val first = (bits ushr (index * 3)) and 1 != 0
                val second = (bits ushr (index * 3 + 1)) and 1 != 0
                val third = (bits ushr (index * 3 + 2)) and 1 != 0
                setFunction(size - 11, index, first)
                setFunction(size - 10, index, second)
                setFunction(size - 9, index, third)
                setFunction(index, size - 11, first)
                setFunction(index, size - 10, second)
                setFunction(index, size - 9, third)
            }
        }

        /**
         * Places the codeword bits in two-module-wide columns, right to left, alternating upwards
         * and downwards, skipping every function module and the vertical timing column
         * (ISO/IEC 18004 §7.7.3). [remainderBitCount] zero modules are placed after the last
         * codeword so the region is exactly filled — they are part of the symbol, not padding to
         * be skipped.
         */
        fun drawCodewords(codewords: IntArray, remainderBitCount: Int) {
            var index = 0
            var right = size - 1
            while (right >= 1) {
                if (right == 6) right = 5
                for (vertical in 0 until size) {
                    for (column in 0..1) {
                        val col = right - column
                        val upward = ((right + 1) and 2) == 0
                        val row = if (upward) size - 1 - vertical else vertical
                        if (functionModules[row][col]) continue
                        val dark = when {
                            index < codewords.size * 8 ->
                                (codewords[index ushr 3] ushr (7 - (index and 7))) and 1 != 0
                            index < codewords.size * 8 + remainderBitCount -> false
                            else -> continue
                        }
                        modules[row][col] = dark
                        index++
                    }
                }
                right -= 2
            }
        }

        fun applyMask(mask: Int) {
            for (row in 0 until size) {
                for (col in 0 until size) {
                    if (functionModules[row][col]) continue
                    if (maskCondition(mask, row, col)) modules[row][col] = !modules[row][col]
                }
            }
        }

        /** The eight ISO data-mask conditions (ISO/IEC 18004 table 10). */
        private fun maskCondition(mask: Int, row: Int, col: Int): Boolean = when (mask) {
            0 -> (row + col) % 2 == 0
            1 -> row % 2 == 0
            2 -> col % 3 == 0
            3 -> (row + col) % 3 == 0
            4 -> (row / 2 + col / 3) % 2 == 0
            5 -> (row * col) % 2 + (row * col) % 3 == 0
            6 -> ((row * col) % 2 + (row * col) % 3) % 2 == 0
            7 -> ((row + col) % 2 + (row * col) % 3) % 2 == 0
            else -> false
        }

        /**
         * The four penalty rules of ISO/IEC 18004 §7.8.3, summed over both axes.
         *
         * The score never changes whether a symbol is readable — it decides which of the eight
         * masks is *best* — so it is written to match the reference implementation exactly rather
         * than to be clever: a different score picks a different mask and the symbol still scans,
         * which would hide a drift from the reference instead of showing it.
         */
        fun penalty(): Int {
            var score = 0
            val rows = modules
            val columns = Array(size) { col -> BooleanArray(size) { row -> modules[row][col] } }

            // Rule 1 — runs of five or more identical modules in a row or column.
            for (line in sequenceOf(rows, columns)) {
                for (vector in line) {
                    var run = 1
                    for (index in 1 until size) {
                        if (vector[index] == vector[index - 1]) {
                            run++
                        } else {
                            if (run >= 5) score += 3 + (run - 5)
                            run = 1
                        }
                    }
                    if (run >= 5) score += 3 + (run - 5)
                }
            }

            // Rule 2 — every 2×2 block of one colour.
            for (row in 0 until size - 1) {
                for (col in 0 until size - 1) {
                    val value = modules[row][col]
                    if (value == modules[row][col + 1] &&
                        value == modules[row + 1][col] &&
                        value == modules[row + 1][col + 1]
                    ) {
                        score += 3
                    }
                }
            }

            // Rule 3 — the 1:1:3:1:1 finder-like sequence with four light modules on one side.
            for (line in sequenceOf(rows, columns)) {
                for (vector in line) {
                    val extended = BooleanArray(size + 8)
                    vector.copyInto(extended, 1)
                    for (start in 0..extended.size - 11) {
                        if (matchesFinderLike(extended, start)) score += 40
                    }
                }
            }

            // Rule 4 — the proportion of dark modules, in 5 % steps away from 50 %.
            val dark = modules.sumOf { row -> row.count { it } }
            val total = size * size
            score += (kotlin.math.abs(dark * 100 / total - 50) / 5) * 10
            return score
        }

        private fun matchesFinderLike(line: BooleanArray, start: Int): Boolean {
            // 1011101 0000 and 0000 1011101 — the same sequence read from either side.
            val forward = booleanArrayOf(
                true, false, true, true, true, false, true,
                false, false, false, false,
            )
            val backward = booleanArrayOf(
                false, false, false, false,
                true, false, true, true, true, false, true,
            )
            var forwardMatch = true
            var backwardMatch = true
            for (offset in 0..10) {
                val value = line[start + offset]
                if (value != forward[offset]) forwardMatch = false
                if (value != backward[offset]) backwardMatch = false
            }
            return forwardMatch || backwardMatch
        }
    }

    // --- format and version information --------------------------------------------------------

    /**
     * The 15 format bits: two error-correction bits (level M is `00`), three mask bits, ten BCH
     * bits and the `0x5412` xor mask (ISO/IEC 18004 §7.9.1).
     */
    internal fun formatBits(mask: Int): Int {
        val data = mask and 0x07
        var remainder = data shl 10
        for (index in 4 downTo 0) {
            if ((remainder ushr (index + 10)) and 1 != 0) {
                remainder = remainder xor (0x537 shl index)
            }
        }
        return ((data shl 10) or (remainder and 0x3FF)) xor 0x5412
    }

    /**
     * The 18 version bits for [version] (ISO/IEC 18004 §7.10): six version bits and twelve
     * Golay(18, 6) check bits with generator `0x1F25`.
     */
    internal fun versionBits(version: Int): Int {
        var remainder = version
        repeat(12) {
            val overflow = (remainder ushr 11) and 1
            remainder = ((remainder shl 1) xor (if (overflow != 0) 0x1F25 else 0)) and 0xFFF
        }
        return (version shl 12) or remainder
    }

    // --- bit buffer ----------------------------------------------------------------------------

    /** A fixed-capacity bit buffer; the capacity is the data region, so it cannot overflow. */
    private class Bits(private val capacity: Int) {
        private val values = BooleanArray(capacity)
        var size: Int = 0
            private set

        fun put(value: Int, length: Int) {
            for (shift in length - 1 downTo 0) {
                require(size < capacity) { "bit buffer overflow" }
                values[size] = (value ushr shift) and 1 != 0
                size++
            }
        }

        fun padToByteBoundary() {
            while (size % 8 != 0) {
                require(size < capacity) { "bit buffer overflow" }
                values[size] = false
                size++
            }
        }

        fun toCodewords(): MutableList<Int> {
            val out = ArrayList<Int>(capacity / 8)
            var index = 0
            while (index < size) {
                var byte = 0
                for (offset in 0..7) {
                    byte = (byte shl 1) or if (values[index + offset]) 1 else 0
                }
                out += byte
                index += 8
            }
            return out
        }
    }

    private const val MODE_BYTE = 0b0100
    private const val PAD_EVEN = 0xEC
    private const val PAD_ODD = 0x11
}
