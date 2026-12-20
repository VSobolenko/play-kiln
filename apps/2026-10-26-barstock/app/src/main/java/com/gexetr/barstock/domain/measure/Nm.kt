package com.gexetr.barstock.domain.measure

/**
 * The one canonical length type: a signed 64-bit count of **nanometres**
 * (annex A §A.3).
 *
 * Every stored dimension is this type — stock length, part length, kerf, trim, remainder,
 * threshold. `Float`/`Double` never carries an authoritative length (brief §6.1): floating point
 * appears only in rendering and in test oracles. Conversion to and from human units happens at
 * exactly two boundaries, [LengthParser] and [LengthFormatter]; nothing between them converts.
 *
 * The type is a `value class`, so on a JVM hot path a list of [`Nm`] is a `long[]` and the
 * solver's inner loop does not allocate.
 */
@JvmInline
value class Nm(val raw: Long) : Comparable<Nm> {

    val isZero: Boolean get() = raw == 0L

    val isPositive: Boolean get() = raw > 0L

    val isNegative: Boolean get() = raw < 0L

    operator fun plus(other: Nm): Nm = Nm(raw + other.raw)

    operator fun minus(other: Nm): Nm = Nm(raw - other.raw)

    operator fun times(factor: Long): Nm = Nm(raw * factor)

    /** Integer division truncating toward zero; callers must have ruled out a negative result. */
    operator fun div(divisor: Long): Nm = Nm(raw / divisor)

    override fun compareTo(other: Nm): Int = raw.compareTo(other.raw)

    override fun toString(): String = "${raw}nm"

    companion object {
        /** Exactly 25,400,000 — the international inch by definition, never a rounded constant. */
        const val NM_PER_INCH: Long = 25_400_000L

        const val NM_PER_FOOT: Long = NM_PER_INCH * 12L

        /** Exactly 1,000,000 — the millimetre by definition. */
        const val NM_PER_MM: Long = 1_000_000L

        const val NM_PER_CM: Long = NM_PER_MM * 10L

        const val NM_PER_M: Long = NM_PER_MM * 1_000L

        /** 60 ft = 18,288,000,000 nm — the supported maximum (annex A §A.3). */
        const val MAX_RAW: Long = 18_288_000_000L

        /**
         * 1/64 in = 396,875 nm — the finest fraction the supported display precisions can express.
         *
         * The parser accepts any positive value at or above this and at or below [MAX_RAW]. A
         * smaller positive length is not one of the four precisions and would have no exact
         * representation, so it is refused rather than rounded.
         */
        const val MIN_RAW: Long = 396_875L

        val ZERO: Nm = Nm(0L)

        val MAX: Nm = Nm(MAX_RAW)

        val MIN: Nm = Nm(MIN_RAW)

        /** Sum of a list, in `Nm`. Kept here so no caller re-implements integer accumulation. */
        fun sum(values: Iterable<Nm>): Nm {
            var total = 0L
            for (value in values) total += value.raw
            return Nm(total)
        }
    }
}
