package com.gexetr.barstock.domain.backup

import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.StockPieceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * The CSV is the boundary a shop hands its own spreadsheet across, so these tests assert the two
 * things a spreadsheet cannot forgive: a round trip that changes a value, and a refused line that
 * imports silently instead of being reported (`FR-REPORT-004`).
 *
 * The header is translated and never read, so every assertion below is about **column order** and
 * values — a test keyed on English header words would pass here and fail in `ru-RU`.
 */
class CsvTransferTest {

    private val strings = testCsvStrings()

    // --- the parts round trip --------------------------------------------------------------------

    @Test
    fun `an exported parts file imports back to the same rows`() {
        val rows = listOf(
            CsvPartRow(label = "Leg, front", material = "Steel 40x40", lengthNm = mm(2000), quantity = 2),
            CsvPartRow(label = "Rail", material = "Steel 40x40", lengthNm = mm(1500), quantity = 1),
        )

        val file = CsvTransfer.exportParts(rows, LengthUnit.MILLIMETRE, strings)
        val result = CsvTransfer.importParts(file, LengthUnit.MILLIMETRE)

        assertEquals(rows, result.accepted)
        assertTrue("nothing should be refused: ${result.refused}", result.isComplete)
    }

    @Test
    fun `a fractional inch round trips exactly`() {
        val rows = listOf(
            CsvPartRow(
                label = "Leg",
                material = "Steel 40x40",
                lengthNm = Nm(37 * Nm.NM_PER_INCH + Nm.NM_PER_INCH / 8),
                quantity = 4,
            ),
        )

        val file = CsvTransfer.exportParts(rows, LengthUnit.INCH, strings)

        assertTrue("the length carries its unit", file.contains("37 1/8 in"))
        assertEquals(rows, CsvTransfer.importParts(file, LengthUnit.INCH).accepted)
    }

    @Test
    fun `the export writes the localised header and one CRLF record per part`() {
        val file = CsvTransfer.exportParts(
            rows = listOf(CsvPartRow("Leg", "Steel", mm(2000), 2)),
            unit = LengthUnit.MILLIMETRE,
            strings = strings,
        )

        assertEquals(
            "PART-LABEL,PART-MATERIAL,PART-LENGTH,PART-QUANTITY\r\n" +
                "Leg,Steel,2000 mm,2\r\n",
            file,
        )
    }

    @Test
    fun `a label with a comma, a quote or a newline survives the file`() {
        val rows = listOf(
            CsvPartRow("Leg, front", "Steel, 40x40", mm(2000), 1),
            CsvPartRow("Say \"hi\"", "Steel", mm(2000), 1),
            CsvPartRow("Two\nlines", "Steel", mm(2000), 1),
        )

        val result = CsvTransfer.importParts(
            CsvTransfer.exportParts(rows, LengthUnit.MILLIMETRE, strings),
            LengthUnit.MILLIMETRE,
        )

        assertEquals(rows, result.accepted)
    }

    @Test
    fun `a file with no header keeps its first row`() {
        val result = CsvTransfer.importParts("Leg,Steel 40x40,2000 mm,2\r\n", LengthUnit.MILLIMETRE)

        assertEquals(listOf(CsvPartRow("Leg", "Steel 40x40", mm(2000), 2)), result.accepted)
        assertTrue(result.isComplete)
    }

    // --- refusals ---------------------------------------------------------------------------------

    @Test
    fun `an empty file is refused rather than reported as an empty plan`() {
        val result = CsvTransfer.importParts("", LengthUnit.MILLIMETRE)

        assertTrue(result.accepted.isEmpty())
        assertEquals(listOf(CsvRefusal(1, CsvRefusalReason.EMPTY_FILE)), result.refused)
        assertFalse(result.isComplete)
    }

    @Test
    fun `a header of the wrong width refuses the whole file because the column order is unknown`() {
        val result = CsvTransfer.importParts("LABEL,MATERIAL,LENGTH\r\nLeg,Steel,2000 mm\r\n", LengthUnit.MILLIMETRE)

        assertTrue(result.accepted.isEmpty())
        assertEquals(listOf(CsvRefusal(1, CsvRefusalReason.HEADER_MISMATCH)), result.refused)
    }

    @Test
    fun `a refused line is reported by number and the good lines still import`() {
        val file = listOf(
            "LABEL,MATERIAL,LENGTH,QUANTITY",
            "Leg,Steel,2000 mm,2",
            "Rail,Steel,1500 mm,two",
            "Post,Steel,1800 mm,1",
        ).joinToString("\r\n", postfix = "\r\n")

        val result = CsvTransfer.importParts(file, LengthUnit.MILLIMETRE)

        assertEquals(2, result.accepted.size)
        assertEquals(listOf(CsvRefusal(3, CsvRefusalReason.INVALID_QUANTITY)), result.refused)
        assertFalse("a half-read file is never complete", result.isComplete)
    }

    @Test
    fun `every refusal reason is reachable from a real line`() {
        val file = listOf(
            "LABEL,MATERIAL,LENGTH,QUANTITY",
            "Leg,Steel",                        // 2  — two fields
            ",Steel,2000 mm,2",                 // 3  — blank label
            "Leg,,2000 mm,2",                   // 4  — blank material
            "Leg,Steel, ,2",                    // 5  — blank length
            "Leg,Steel,\"12,5\",2",             // 6  — a comma decimal mark
            "Leg,Steel,0,2",                    // 7  — zero length
            "Leg,Steel,61ft,2",                 // 8  — past the 60 ft maximum
            "Leg,Steel,2000 mm,abc",            // 9  — not an integer
            "Leg,Steel,2000 mm,0",              // 10 — below 1
            "Leg,Steel,2000 mm,1000",           // 11 — above 999
        ).joinToString("\r\n", postfix = "\r\n")

        val result = CsvTransfer.importParts(file, LengthUnit.MILLIMETRE)

        assertTrue(result.accepted.isEmpty())
        assertEquals(
            listOf(
                CsvRefusal(2, CsvRefusalReason.WRONG_COLUMN_COUNT),
                CsvRefusal(3, CsvRefusalReason.EMPTY_LABEL),
                CsvRefusal(4, CsvRefusalReason.EMPTY_MATERIAL),
                CsvRefusal(5, CsvRefusalReason.EMPTY_LENGTH),
                CsvRefusal(6, CsvRefusalReason.UNPARSEABLE_LENGTH),
                CsvRefusal(7, CsvRefusalReason.LENGTH_NOT_POSITIVE),
                CsvRefusal(8, CsvRefusalReason.LENGTH_EXCEEDS_MAX),
                CsvRefusal(9, CsvRefusalReason.INVALID_QUANTITY),
                CsvRefusal(10, CsvRefusalReason.QUANTITY_OUT_OF_RANGE),
                CsvRefusal(11, CsvRefusalReason.QUANTITY_OUT_OF_RANGE),
            ),
            result.refused,
        )
    }

    @Test
    fun `a bare number is read in the session's unit`() {
        val metric = CsvTransfer.importParts("Leg,Steel,950,1\r\n", LengthUnit.MILLIMETRE)
        val imperial = CsvTransfer.importParts("Leg,Steel,37.375,1\r\n", LengthUnit.INCH)

        assertEquals(mm(950), metric.accepted.single().lengthNm)
        assertEquals(Nm(37 * Nm.NM_PER_INCH + 3 * Nm.NM_PER_INCH / 8), imperial.accepted.single().lengthNm)
    }

    // --- the stock exports ----------------------------------------------------------------------

    @Test
    fun `stock pieces export material, length, status and location in that order`() {
        val file = CsvTransfer.exportStockPieces(
            rows = listOf(
                CsvStockPieceRow("Steel 40x40", mm(1200), StockPieceStatus.AVAILABLE, "Rack B"),
            ),
            unit = LengthUnit.MILLIMETRE,
            strings = strings,
        )

        assertEquals(
            "PIECE-MATERIAL,PIECE-LENGTH,PIECE-STATUS,PIECE-LOCATION\r\n" +
                "Steel 40x40,1200 mm,AVAILABLE,Rack B\r\n",
            file,
        )
    }

    @Test
    fun `a movement names its closed-set type, never a translated sentence`() {
        val file = CsvTransfer.exportStockMovements(
            rows = listOf(
                CsvStockMovementRow(
                    type = MovementType.CONSUMPTION,
                    materialSpecId = "spec-1",
                    deltaQuantity = -1,
                    deltaLengthNm = mm(-500),
                    jobId = "job-1",
                    reason = null,
                    createdAtEpochMillis = 1_700_000_000_000L,
                ),
            ),
            materialNames = mapOf("spec-1" to "Steel 40x40"),
            unit = LengthUnit.MILLIMETRE,
            strings = strings,
        )

        assertEquals(
            "MOVEMENT-TYPE,MOVEMENT-MATERIAL,MOVEMENT-QUANTITY,MOVEMENT-LENGTH," +
                "MOVEMENT-JOB,MOVEMENT-REASON,MOVEMENT-TIMESTAMP\r\n" +
                "CONSUMPTION,Steel 40x40,-1,-500 mm,job-1,,${Instant.ofEpochMilli(1_700_000_000_000L)}\r\n",
            file,
        )
    }

    @Test
    fun `a material with no display name prints its id so the column is never blank`() {
        val file = CsvTransfer.exportStockMovements(
            rows = listOf(
                CsvStockMovementRow(MovementType.RECEIPT, "spec-9", 4, Nm.ZERO, null, "delivery", 0L),
            ),
            materialNames = emptyMap(),
            unit = LengthUnit.MILLIMETRE,
            strings = strings,
        )

        assertTrue(
            "the id is the material column, and the empty job column stays empty",
            file.contains("RECEIPT,spec-9,4,0 mm,,delivery,1970-01-01T00:00:00Z"),
        )
    }

    @Test
    fun `an export ends with CRLF so a spreadsheet does not merge the last row`() {
        val file = CsvTransfer.exportParts(
            rows = listOf(CsvPartRow("Leg", "Steel", mm(2000), 1)),
            unit = LengthUnit.MILLIMETRE,
            strings = strings,
        )

        assertTrue(file.endsWith("\r\n"))
        assertFalse(file.replace("\r\n", "").contains("\n"))
    }

    // --- fixtures --------------------------------------------------------------------------------

    private fun mm(value: Long): Nm = Nm(value * Nm.NM_PER_MM)

    private fun testCsvStrings(): CsvStrings = CsvStrings(
        partLabelColumn = "PART-LABEL",
        partMaterialColumn = "PART-MATERIAL",
        partLengthColumn = "PART-LENGTH",
        partQuantityColumn = "PART-QUANTITY",
        pieceMaterialColumn = "PIECE-MATERIAL",
        pieceLengthColumn = "PIECE-LENGTH",
        pieceStatusColumn = "PIECE-STATUS",
        pieceLocationColumn = "PIECE-LOCATION",
        movementTypeColumn = "MOVEMENT-TYPE",
        movementMaterialColumn = "MOVEMENT-MATERIAL",
        movementQuantityColumn = "MOVEMENT-QUANTITY",
        movementLengthColumn = "MOVEMENT-LENGTH",
        movementJobColumn = "MOVEMENT-JOB",
        movementReasonColumn = "MOVEMENT-REASON",
        movementTimestampColumn = "MOVEMENT-TIMESTAMP",
    )
}
