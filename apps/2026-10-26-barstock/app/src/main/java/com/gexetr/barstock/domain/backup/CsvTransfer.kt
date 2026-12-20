package com.gexetr.barstock.domain.backup

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthFormatter
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.planning.PlanInput
import java.time.Instant

/**
 * The Pro spreadsheet boundary: a parts list in, a stock list out (`ADD-004`, `FR-REPORT-004`).
 *
 * ## Why a CSV and not "export the database"
 *
 * A shop that already keeps its parts list in a spreadsheet wants to hand that list to the app, and a
 * shop that keeps its stock in a spreadsheet wants the app's stock back. The file is therefore a
 * **transfer contract** rather than an archive — that is the JSON notebook's job — and the contract is
 * a column order rather than a parse of anything the app wrote.
 *
 * ## The column order, documented once
 *
 * Parts — four columns, in this order, one part row per record:
 *
 * | # | Column | Read as |
 * |---|---|---|
 * | 1 | label | the part's name; must not be blank |
 * | 2 | material | the material specification's display name |
 * | 3 | length | anything [LengthParser] accepts; a bare number is the session's unit |
 * | 4 | quantity | an integer in `1..999` |
 *
 * Stock pieces — four columns: material, length, status, location.
 * Stock movements — six columns: type, material, quantity delta, length delta, job reference, reason,
 * plus the movement's own UTC timestamp.
 *
 * The **header row is written, and its text is not read**: the order is the contract, and a shop that
 * renames a column in its own spreadsheet must not be told its data is unreadable. `ru-RU` is a
 * shipped locale, so header text is localised through [CsvStrings] and the importer ignores it —
 * a reader keyed on English header words would break in exactly one of the two locales.
 *
 * ## A refusal is a line, never a silent skip
 *
 * `importParts` returns the rows it accepted **and** the lines it refused with one reason each. A
 * partial silent import is the worst possible outcome here: the shop sees a list that looks complete,
 * plans a job from it, and discovers the missing part at the saw. Every refusal names the line it came
 * from, so the shop can fix that line and import again.
 *
 * ## Not English, and not arithmetic
 *
 * No length is converted here beyond the two boundaries — [LengthFormatter] writes and [LengthParser]
 * reads — and no money is formatted: a CSV cell is a machine's field first and a human's second, and a
 * currency symbol in one would make the column unsummable by the spreadsheet that opens it.
 */
object CsvTransfer {

    /** Four columns of a parts file; the header is localised, so only the count is a contract. */
    const val PART_COLUMN_COUNT: Int = 4

    const val STOCK_PIECE_COLUMN_COUNT: Int = 4

    const val STOCK_MOVEMENT_COLUMN_COUNT: Int = 7

    private const val CRLF = "\r\n"

    /**
     * Writes a parts CSV: a localised header row, then one record per part.
     *
     * The length is written with its unit (`37 3/8 in`, `950 mm`), because a bare number in a column
     * headed "length" is ambiguous the moment the shop changes its unit between export and import —
     * and the parser gives an explicit suffix precedence over the session's unit, so the value
     * round-trips exactly whatever the app is set to when the file comes back.
     */
    fun exportParts(
        rows: List<CsvPartRow>,
        unit: LengthUnit,
        strings: CsvStrings,
    ): String {
        val builder = StringBuilder()
        builder.append(
            csvLine(
                listOf(
                    strings.partLabelColumn,
                    strings.partMaterialColumn,
                    strings.partLengthColumn,
                    strings.partQuantityColumn,
                ),
            ),
        )
        rows.forEach { row ->
            builder.append(
                csvLine(
                    listOf(
                        row.label,
                        row.material,
                        formatLength(row.lengthNm, unit),
                        row.quantity.toString(),
                    ),
                ),
            )
        }
        return builder.toString()
    }

    /**
     * Reads a parts CSV.
     *
     * The header is skipped when its fourth cell is not an integer, which is how a hand-made file
     * without a header keeps its first row instead of losing it silently. A header with the wrong
     * number of columns refuses the whole file: the column order is then unknown, and guessing it is
     * how a quantity becomes a length.
     */
    fun importParts(text: String, unit: LengthUnit): CsvImportResult {
        val records = parseRecords(text)
        if (records.isEmpty()) {
            return CsvImportResult(emptyList(), listOf(CsvRefusal(line = 1, reason = CsvRefusalReason.EMPTY_FILE)))
        }

        val accepted = mutableListOf<CsvPartRow>()
        val refused = mutableListOf<CsvRefusal>()
        var index = 0

        val first = records.first()
        if (!looksLikeData(first.fields)) {
            if (first.fields.size != PART_COLUMN_COUNT) {
                return CsvImportResult(
                    accepted = emptyList(),
                    refused = listOf(CsvRefusal(first.line, CsvRefusalReason.HEADER_MISMATCH)),
                )
            }
            index = 1
        }

        while (index < records.size) {
            val record = records[index]
            index++
            when (val read = readPart(record, unit)) {
                is PartRead.Ok -> accepted += read.row
                is PartRead.Refused -> refused += CsvRefusal(record.line, read.reason)
            }
        }
        return CsvImportResult(accepted = accepted, refused = refused)
    }

    /** Writes the shelf as four columns per piece: material, length, status, location. */
    fun exportStockPieces(
        rows: List<CsvStockPieceRow>,
        unit: LengthUnit,
        strings: CsvStrings,
    ): String {
        val builder = StringBuilder()
        builder.append(
            csvLine(
                listOf(
                    strings.pieceMaterialColumn,
                    strings.pieceLengthColumn,
                    strings.pieceStatusColumn,
                    strings.pieceLocationColumn,
                ),
            ),
        )
        rows.forEach { row ->
            builder.append(
                csvLine(
                    listOf(
                        row.material,
                        formatLength(row.lengthNm, unit),
                        row.status.name,
                        row.location,
                    ),
                ),
            )
        }
        return builder.toString()
    }

    /**
     * Writes the append-only ledger as seven columns per movement.
     *
     * The type and status columns carry the closed-set constant's own name rather than a translated
     * sentence: this file is a transfer an accountant filters and sums, and a column whose values
     * change with the device's locale cannot be filtered in a spreadsheet. It is the same choice the
     * database makes (`StatusConverters` stores by name), applied to the file that mirrors it.
     */
    fun exportStockMovements(
        rows: List<CsvStockMovementRow>,
        materialNames: Map<String, String>,
        unit: LengthUnit,
        strings: CsvStrings,
    ): String {
        val builder = StringBuilder()
        builder.append(
            csvLine(
                listOf(
                    strings.movementTypeColumn,
                    strings.movementMaterialColumn,
                    strings.movementQuantityColumn,
                    strings.movementLengthColumn,
                    strings.movementJobColumn,
                    strings.movementReasonColumn,
                    strings.movementTimestampColumn,
                ),
            ),
        )
        rows.forEach { row ->
            builder.append(
                csvLine(
                    listOf(
                        row.type.name,
                        materialNames[row.materialSpecId] ?: row.materialSpecId,
                        row.deltaQuantity.toString(),
                        formatLength(row.deltaLengthNm, unit),
                        row.jobId.orEmpty(),
                        row.reason.orEmpty(),
                        Instant.ofEpochMilli(row.createdAtEpochMillis).toString(),
                    ),
                ),
            )
        }
        return builder.toString()
    }

    // --- reading ---------------------------------------------------------------------------------

    private sealed interface PartRead {
        data class Ok(val row: CsvPartRow) : PartRead
        data class Refused(val reason: CsvRefusalReason) : PartRead
    }

    private fun readPart(record: Record, unit: LengthUnit): PartRead {
        if (record.fields.size != PART_COLUMN_COUNT) return PartRead.Refused(CsvRefusalReason.WRONG_COLUMN_COUNT)
        val label = record.fields[0].trim()
        val material = record.fields[1].trim()
        val lengthText = record.fields[2].trim()
        val quantityText = record.fields[3].trim()

        if (label.isEmpty()) return PartRead.Refused(CsvRefusalReason.EMPTY_LABEL)
        if (material.isEmpty()) return PartRead.Refused(CsvRefusalReason.EMPTY_MATERIAL)

        val length = when (val parsed = LengthParser.parse(lengthText, unit)) {
            is LengthParser.Result.Accepted -> parsed.value
            is LengthParser.Result.Rejected -> {
                val reason = when (parsed.error) {
                    LengthParser.ParseError.EMPTY -> CsvRefusalReason.EMPTY_LENGTH
                    LengthParser.ParseError.UNPARSABLE -> CsvRefusalReason.UNPARSEABLE_LENGTH
                    LengthParser.ParseError.AMBIGUOUS_UNIT -> CsvRefusalReason.UNPARSEABLE_LENGTH
                    LengthParser.ParseError.ZERO_OR_NEGATIVE -> CsvRefusalReason.LENGTH_NOT_POSITIVE
                    LengthParser.ParseError.EXCEEDS_MAX -> CsvRefusalReason.LENGTH_EXCEEDS_MAX
                }
                return PartRead.Refused(reason)
            }
        }

        val quantity = quantityText.toIntOrNull()
            ?: return PartRead.Refused(CsvRefusalReason.INVALID_QUANTITY)
        if (quantity < PlanInput.MIN_QUANTITY || quantity > PlanInput.MAX_QUANTITY) {
            return PartRead.Refused(CsvRefusalReason.QUANTITY_OUT_OF_RANGE)
        }

        return PartRead.Ok(CsvPartRow(label = label, material = material, lengthNm = length, quantity = quantity))
    }

    /**
     * `true` when a record reads as a part row, which is how the importer tells a header from data.
     *
     * The test is the quantity cell only: a header's fourth cell is a word, and a data row's is a
     * number. It is deliberately not "does the line equal a known header", because the header text is
     * translated and the importer must not depend on any one language.
     */
    private fun looksLikeData(fields: List<String>): Boolean =
        fields.size == PART_COLUMN_COUNT && fields[3].trim().toIntOrNull() != null

    private class Record(val line: Int, val fields: List<String>)

    /**
     * RFC 4180 records.
     *
     * Quoted fields may contain commas, doubled quotes and newlines, so the line number a refusal
     * reports is the record's **first** physical line rather than the line its failing cell sits on:
     * a shop editing the file finds the record by its start, which is the only line a spreadsheet
     * shows as one row.
     */
    private fun parseRecords(text: String): List<Record> {
        val records = mutableListOf<Record>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var lineNumber = 1
        var recordLine = 1
        var started = false
        var index = 0

        fun endRecord() {
            if (!started && fields.isEmpty() && field.isEmpty()) return
            fields += field.toString()
            records += Record(recordLine, fields)
            fields = mutableListOf()
            field.setLength(0)
            started = false
        }

        while (index < text.length) {
            val char = text[index]
            when {
                inQuotes -> when {
                    char == '"' && index + 1 < text.length && text[index + 1] == '"' -> {
                        field.append('"')
                        index++
                    }
                    char == '"' -> inQuotes = false
                    else -> {
                        if (char == '\n') lineNumber++
                        field.append(char)
                    }
                }
                char == '"' && field.isEmpty() -> {
                    inQuotes = true
                    started = true
                }
                char == ',' -> {
                    fields += field.toString()
                    field.setLength(0)
                    started = true
                }
                char == '\r' -> {
                    // Swallowed: the record ends on `\n`, or on `\r` alone in a file written by an
                    // older tool. Both must yield one record per row.
                    if (index + 1 >= text.length || text[index + 1] != '\n') {
                        endRecord()
                        lineNumber++
                        recordLine = lineNumber
                    }
                }
                char == '\n' -> {
                    endRecord()
                    lineNumber++
                    recordLine = lineNumber
                }
                else -> {
                    field.append(char)
                    started = true
                }
            }
            index++
        }
        if (started || field.isNotEmpty() || fields.isNotEmpty()) endRecord()
        return records
    }

    private fun formatLength(value: Nm, unit: LengthUnit): String =
        LengthFormatter.format(value, unit, DisplayPrecision.forUnit(unit)).text

    /**
     * One record, quoted per RFC 4180 only when it has to be.
     *
     * The trailing CRLF is part of the file: a spreadsheet that opens a CSV without a final newline
     * offers to append the last row to the previous one.
     */
    private fun csvLine(fields: List<String>): String =
        fields.joinToString(separator = ",", postfix = CRLF) { escape(it) }

    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' } ||
            value != value.trim()
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
}

/**
 * The words a CSV header needs, and nothing else.
 *
 * A second holder rather than more fields on `ReportStrings` because a spreadsheet's column names are
 * not a report: they are translated for the shop and ignored by the importer, while every report
 * string is read by a renderer that prints it.
 */
data class CsvStrings(
    val partLabelColumn: String,
    val partMaterialColumn: String,
    val partLengthColumn: String,
    val partQuantityColumn: String,
    val pieceMaterialColumn: String,
    val pieceLengthColumn: String,
    val pieceStatusColumn: String,
    val pieceLocationColumn: String,
    val movementTypeColumn: String,
    val movementMaterialColumn: String,
    val movementQuantityColumn: String,
    val movementLengthColumn: String,
    val movementJobColumn: String,
    val movementReasonColumn: String,
    val movementTimestampColumn: String,
)

/** One part row, as the file carries it: a name, a material's display name, an exact length, a count. */
data class CsvPartRow(
    val label: String,
    val material: String,
    val lengthNm: Nm,
    val quantity: Int,
)

/** One shelf row for the stock export; `status` is the closed set, not a sentence. */
data class CsvStockPieceRow(
    val material: String,
    val lengthNm: Nm,
    val status: StockPieceStatus,
    val location: String,
)

/** One ledger row for the stock export. `deltaQuantity`/`deltaLengthNm` are signed. */
data class CsvStockMovementRow(
    val type: MovementType,
    val materialSpecId: String,
    val deltaQuantity: Int,
    val deltaLengthNm: Nm,
    val jobId: String?,
    val reason: String?,
    val createdAtEpochMillis: Long,
)

/**
 * What an import did: what it kept, and what it refused **with the line it refused**.
 *
 * [isComplete] is the only "did it all land" question a screen should ask; a caller that checks
 * `accepted.isNotEmpty()` instead will show a success message for a file it half-read.
 */
data class CsvImportResult(
    val accepted: List<CsvPartRow>,
    val refused: List<CsvRefusal>,
) {
    val isComplete: Boolean get() = refused.isEmpty()
}

/** One refused line. [line] is 1-based and counts from the first physical line of the file. */
data class CsvRefusal(
    val line: Int,
    val reason: CsvRefusalReason,
)

/**
 * Why a CSV line was refused. A closed set, so the screen can translate each one and a new reason is a
 * change here rather than a string somebody typed at a call site.
 */
enum class CsvRefusalReason {
    /** The file held no records at all. */
    EMPTY_FILE,

    /** The header row does not have the four columns the format defines, so the order is unknown. */
    HEADER_MISMATCH,

    /** The record does not have exactly four fields — usually an unquoted comma inside a label. */
    WRONG_COLUMN_COUNT,

    /** Column 1 was blank. */
    EMPTY_LABEL,

    /** Column 2 was blank, so the part names no material. */
    EMPTY_MATERIAL,

    /** Column 3 was blank. */
    EMPTY_LENGTH,

    /** Column 3 is outside [LengthParser]'s grammar, including a comma decimal mark. */
    UNPARSEABLE_LENGTH,

    /** Column 3 parsed as zero or a negative value. */
    LENGTH_NOT_POSITIVE,

    /** Column 3 is longer than the 60 ft maximum. */
    LENGTH_EXCEEDS_MAX,

    /** Column 4 is not an integer. */
    INVALID_QUANTITY,

    /** Column 4 is outside `1..999` (`PlanInput.MIN_QUANTITY` / `MAX_QUANTITY`). */
    QUANTITY_OUT_OF_RANGE,
}
