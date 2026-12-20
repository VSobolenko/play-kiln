package com.gexetr.barstock.ui.parts

import com.gexetr.barstock.data.db.MaterialSpecEntity
import com.gexetr.barstock.domain.backup.CsvTransfer
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.planning.PlanInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The import preview is the only place between a shop's spreadsheet and the notebook where a wrong
 * row can still be stopped, so these tests assert what the sheet *shows* before anything is written
 * (`FR-JOB-010`): a strict decode, a material that is resolved or refused but never guessed, the
 * duplicate warnings that are warnings and not merges, and the two limits that block the whole
 * commit instead of truncating it.
 *
 * Everything here is pure: no Android, no database, no coroutine. `CsvTransfer` is exercised as it
 * ships, so the preview is tested against the real parser rather than a fixture of it.
 */
class PartsImportTest {

    private val steel = material("spec-steel", "Steel 40x40")
    private val aluminium = material("spec-alu", "Aluminium 30x30")

    // --- the strict decode -----------------------------------------------------------------------

    @Test
    fun `a UTF-8 file decodes and loses its byte-order mark`() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Деталь,Steel,2000 mm,2".toByteArray()

        assertEquals("Деталь,Steel,2000 mm,2", decodeCsvUtf8(bytes))
    }

    @Test
    fun `a non-UTF-8 file is refused before it can become mojibake`() {
        // 0xFF is never a valid UTF-8 lead byte; a lenient read would turn it into a replacement char.
        assertNull(decodeCsvUtf8(byteArrayOf(0x4C, 0x65, 0x67, 0x2C, 0xFF.toByte(), 0x2C, 0x31)))
    }

    // --- material resolution ----------------------------------------------------------------------

    @Test
    fun `a material name resolves by exact display name`() {
        val preview = previewOf(
            "LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,Steel 40x40,2000 mm,2\r\n",
            materials = listOf(steel, aluminium),
        )

        assertEquals(listOf(steel.id), preview.rows.map { it.materialSpecId })
        assertTrue(preview.refusals.isEmpty())
    }

    @Test
    fun `a name in another case still resolves when exactly one spec matches`() {
        val preview = previewOf(
            "Leg,steel 40X40,2000 mm,2\r\n",
            materials = listOf(steel, aluminium),
        )

        assertEquals(steel.id, preview.rows.single().materialSpecId)
    }

    @Test
    fun `an unknown material is a refusal, never a guessed default`() {
        val preview = previewOf(
            "LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,Unobtainium,2000 mm,2\r\n",
            materials = listOf(steel),
        )

        assertTrue(preview.rows.isEmpty())
        val refusal = preview.refusals.single()
        assertEquals(PartImportRefusalReason.MATERIAL_UNKNOWN, refusal.reason)
        assertEquals("Unobtainium", refusal.detail)
        assertEquals("Leg", refusal.label)
    }

    @Test
    fun `a name matching two specs is refused rather than resolved by ordering`() {
        val duplicateNames = listOf(
            material("spec-a", "Steel"),
            material("spec-b", "steel"),
        )
        val preview = previewOf(
            "LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,STEEL,2000 mm,2\r\n",
            materials = duplicateNames,
        )

        assertTrue(preview.rows.isEmpty())
        assertEquals(PartImportRefusalReason.MATERIAL_AMBIGUOUS, preview.refusals.single().reason)
    }

    // --- refusals keep the file's own words --------------------------------------------------------

    @Test
    fun `a refused line keeps its number and the raw text a shop can find in the spreadsheet`() {
        val text = "LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,Steel 40x40,2000 mm,2\r\nRail,Steel 40x40,1500 mm,two\r\n"

        val preview = previewOf(text, materials = listOf(steel))

        assertEquals(1, preview.rows.size)
        val refusal = preview.refusals.single()
        assertEquals(3, refusal.line)
        assertEquals(PartImportRefusalReason.INVALID_QUANTITY, refusal.reason)
        assertEquals("Rail,Steel 40x40,1500 mm,two", refusal.rawText)
    }

    @Test
    fun `lineTextAt drops the CRLF tail and answers null past the end`() {
        val text = "first\r\nsecond\r\n"

        assertEquals("first", lineTextAt(text, 1))
        assertEquals("second", lineTextAt(text, 2))
        assertNull(lineTextAt(text, 3))
        assertNull(lineTextAt(text, 0))
    }

    // --- duplicates are warnings, not merges -------------------------------------------------------

    @Test
    fun `a label repeated in the file is warned about and both rows survive`() {
        val text = "LABEL,MATERIAL,LENGTH,QUANTITY\r\n" +
            "Leg,Steel 40x40,2000 mm,2\r\n" +
            "Leg,Steel 40x40,2100 mm,2\r\n"

        val preview = previewOf(text, materials = listOf(steel))

        assertEquals(2, preview.rows.size)
        assertEquals(listOf("Leg"), preview.duplicateLabels)
        assertEquals(0, preview.duplicateRows)
    }

    @Test
    fun `a label already on the job is warned about and not merged`() {
        val preview = previewOf(
            "LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,Steel 40x40,2000 mm,2\r\n",
            materials = listOf(steel),
            existingLabels = listOf("Leg"),
        )

        assertEquals(listOf("Leg"), preview.duplicateLabels)
        assertEquals(1, preview.rows.size)
    }

    @Test
    fun `a row repeating an earlier row's every value is counted`() {
        val text = "LABEL,MATERIAL,LENGTH,QUANTITY\r\n" +
            "Leg,Steel 40x40,2000 mm,2\r\n" +
            "Leg,Steel 40x40,2000 mm,2\r\n"

        val preview = previewOf(text, materials = listOf(steel))

        assertEquals(2, preview.rows.size)
        assertEquals(1, preview.duplicateRows)
    }

    // --- the limits block the whole commit ---------------------------------------------------------

    @Test
    fun `a file that would pass the row limit blocks the confirm and names the limit`() {
        val text = buildString {
            append("LABEL,MATERIAL,LENGTH,QUANTITY\r\n")
            repeat(PlanInput.MAX_PART_ROWS + 1) { index ->
                append("Leg $index,Steel 40x40,2000 mm,1\r\n")
            }
        }

        val preview = previewOf(text, materials = listOf(steel))

        assertEquals(PlanInput.MAX_PART_ROWS + 1, preview.rows.size)
        assertTrue(preview.totals.rowsExceeded)
        assertTrue(preview.totals.blocked)
        assertFalse(preview.appendable)
    }

    @Test
    fun `a file that would pass the instance limit blocks the confirm`() {
        val text = "LABEL,MATERIAL,LENGTH,QUANTITY\r\n" +
            "Leg,Steel 40x40,2000 mm,900\r\n" +
            "Rail,Steel 40x40,1500 mm,900\r\n" +
            "Post,Steel 40x40,1800 mm,900\r\n"

        val preview = previewOf(text, materials = listOf(steel))

        assertEquals(3, preview.rows.size)
        assertEquals(2_700, preview.totals.instances)
        assertTrue(preview.totals.instancesExceeded)
        assertFalse(preview.appendable)
    }

    @Test
    fun `the projected counts include the parts already on the job`() {
        val text = "LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,Steel 40x40,2000 mm,6\r\n"

        val preview = previewOf(
            text,
            materials = listOf(steel),
            existingRows = 2,
            existingInstances = 1_996,
        )

        assertEquals(3, preview.totals.rows)
        assertEquals(2_002, preview.totals.instances)
        assertTrue("six more pieces over a 2 000 limit blocks the commit", preview.totals.blocked)
        assertFalse(preview.appendable)
    }

    @Test
    fun `a file with nothing appendable cannot be confirmed`() {
        val preview = previewOf(
            "LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,Unobtainium,2000 mm,2\r\n",
            materials = listOf(steel),
        )

        assertFalse(preview.appendable)
    }

    // --- the header is named, never read ----------------------------------------------------------

    @Test
    fun `cells after the fourth are named as ignored rather than dropped invisibly`() {
        val info = csvHeaderInfo("LABEL,MATERIAL,LENGTH,QUANTITY,PRIORITY,NOTE\r\nLeg,Steel,2000 mm,2,1,cut\r\n")

        assertTrue(info.present)
        assertEquals(listOf("PRIORITY", "NOTE"), info.ignoredColumns)
    }

    @Test
    fun `a first line whose fourth cell is a number is data, not a header`() {
        val info = csvHeaderInfo("Leg,Steel 40x40,2000 mm,2\r\n")

        assertFalse(info.present)
        assertTrue(info.ignoredColumns.isEmpty())
    }

    @Test
    fun `a header of exactly four columns ignores nothing`() {
        val info = csvHeaderInfo("LABEL,MATERIAL,LENGTH,QUANTITY\r\nLeg,Steel,2000 mm,2\r\n")

        assertTrue(info.present)
        assertTrue(info.ignoredColumns.isEmpty())
    }

    // --- fixtures ----------------------------------------------------------------------------------

    private fun previewOf(
        text: String,
        materials: List<MaterialSpecEntity>,
        existingLabels: List<String> = emptyList(),
        existingRows: Int = 0,
        existingInstances: Int = 0,
    ): PartImportPreview = buildPartImportPreview(
        result = CsvTransfer.importParts(text, LengthUnit.MILLIMETRE),
        text = text,
        materials = materials,
        existingLabels = existingLabels,
        existingRows = existingRows,
        existingInstances = existingInstances,
    )

    private fun material(id: String, name: String): MaterialSpecEntity = MaterialSpecEntity(
        id = id,
        displayName = name,
        family = "Steel",
        profileType = "Square tube",
        profileDescription = "40 × 40 × 2 mm",
        createdAt = 0L,
    )
}
