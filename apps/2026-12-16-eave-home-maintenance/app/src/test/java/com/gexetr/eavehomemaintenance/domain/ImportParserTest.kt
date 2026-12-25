package com.gexetr.eavehomemaintenance.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportParserTest {

    @Test
    fun pastedPipeLineExtractsNameMakeModelDateAndInterval() {
        val result = ImportParser.parsePastedText(
            "Kitchen fridge | Whirlpool | WRF555 | 2024-05-01 | 6",
            "Maple St",
        )

        assertEquals(0, result.skipped)
        val home = result.home
        assertNotNull(home)
        assertEquals("Maple St", home!!.label)
        val asset = result.assets.single()
        assertEquals("Kitchen fridge", asset.name)
        assertEquals("Whirlpool", asset.make)
        assertEquals("WRF555", asset.model)
        assertEquals("2024-05-01", asset.installDate)
        assertNull(asset.warrantyEnd)
        assertEquals(1, asset.intervals.size)
        assertEquals(6, asset.intervals.single().intervalMonths)
        assertEquals(asset.id, asset.intervals.single().assetId)
        assertTrue(result.entries.isEmpty())
    }

    @Test
    fun pastedCommaLineSplitsCombinedMakeModelAndDate() {
        val result = ImportParser.parsePastedText(
            "Kitchen fridge, Whirlpool WRF555, 2024-05-01",
            "Maple St",
        )

        assertEquals(0, result.skipped)
        val asset = result.assets.single()
        assertEquals("Kitchen fridge", asset.name)
        assertEquals("Whirlpool", asset.make)
        assertEquals("WRF555", asset.model)
        assertEquals("2024-05-01", asset.installDate)
        assertTrue(asset.intervals.isEmpty())
    }

    @Test
    fun pastedSupportsTabsSemicolonsWarrantyAndMonthsWords() {
        val text = listOf(
            "Furnace\tCarrier\t59TP6\t2020-01-15\t2030-01-15\t6 months",
            "Washer; LG; WM4000; 2022-03-04",
            "",
            "   ",
        ).joinToString("\n")

        val result = ImportParser.parsePastedText(text, "Maple St")

        assertEquals(0, result.skipped)
        assertEquals(2, result.assets.size)
        val furnace = result.assets[0]
        assertEquals("Furnace", furnace.name)
        assertEquals("Carrier", furnace.make)
        assertEquals("59TP6", furnace.model)
        assertEquals("2020-01-15", furnace.installDate)
        assertEquals("2030-01-15", furnace.warrantyEnd)
        assertEquals(6, furnace.intervals.single().intervalMonths)
        val washer = result.assets[1]
        assertEquals("Washer", washer.name)
        assertEquals("LG", washer.make)
        assertEquals("WM4000", washer.model)
    }

    @Test
    fun pastedSkipsLinesWithoutANameAndReportsTypedIssue() {
        val result = ImportParser.parsePastedText(
            "|||\nKitchen fridge, Whirlpool WRF555, 2024-05-01\n\"unterminated, weird, line",
            "Maple St",
        )

        assertEquals(1, result.skipped)
        assertEquals(1, result.errors.size)
        assertEquals(ImportIssueCode.MISSING_ASSET_NAME, result.errors.single().code)
        assertEquals(1, result.errors.single().row)
        assertNotNull(result.home)
        assertEquals(2, result.assets.size)
    }

    @Test
    fun pastedEmptyInputReportsEmptyFileWarning() {
        val result = ImportParser.parsePastedText("  \n\n", "Maple St")
        assertTrue(result.assets.isEmpty())
        assertEquals(ImportIssueCode.EMPTY_FILE, result.warnings.single().code)
        assertEquals(0, result.skipped)
    }

    @Test
    fun pastedEmptyInputProducesNoHome() {
        val result = ImportParser.parsePastedText("  \n\n", "Maple St")
        assertNull(result.home)
        assertTrue(result.assets.isEmpty())
        assertEquals(0, result.skipped)
    }

    @Test
    fun parseCsvWithoutHomeLabelFallsBackToRowHomeOrDefault() {
        val csv = "Maple,Boiler,Heat,Acme,B2,SER,2024-02-02,"
        val result = ImportParser.parseCsv(csv, "  ")
        assertNotNull(result.home)
        assertEquals("Maple", result.home!!.label)
        assertEquals(1, result.assets.size)
    }
}
