package com.gexetr.eavehomemaintenance.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvV2Test {

    private fun richLedger(): Ledger = Ledger(
        homes = listOf(Home("h1", "Maple St")),
        assets = listOf(
            Asset(
                id = "a1",
                homeId = "h1",
                name = "=Furnace \"Main\"",
                typeLabel = "HVAC",
                make = "+Carrier",
                model = "-59TP6",
                serial = "@SN-1",
                installDate = "2024-05-01",
                warrantyEnd = "2029-05-01",
                location = "Basement, left",
                notes = "Line one\nLine two",
                photoRefs = listOf("photo_a.jpg"),
                intervals = listOf(
                    ReminderInterval(
                        id = "i1", assetId = "a1", taskLabel = "=Filter",
                        intervalMonths = 6, lastDoneDate = "2025-01-15",
                        nextDueDate = "2025-07-20", enabled = true,
                    ),
                    ReminderInterval(
                        id = "i2", assetId = "a1", taskLabel = "Inspect",
                        intervalMonths = 12, lastDoneDate = null,
                        nextDueDate = "2026-01-01", enabled = false,
                    ),
                ),
                archivedAt = 1700000000000L,
            ),
        ),
        entries = listOf(
            ServiceEntry(
                id = "e1", assetId = "a1", date = "2025-02-03",
                kind = ServiceKind.REPAIR, cost = 129.5,
                vendor = "Bob's, LLC", note = "quote: \"ok\"\nnext line",
                receiptPhotoRef = "photo_b.jpg",
            ),
        ),
    )

    @Test
    fun exportStartsWithUtf8BomAndUsesCrlf() {
        val csv = Csv.export(richLedger())
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\r\n"))
        assertTrue(csv.contains("# Assets\r\n"))
        assertTrue(csv.contains("# Reminders\r\n"))
        assertTrue(csv.contains("# Service entries\r\n"))

        val noBom = Csv.export(richLedger(), includeBom = false)
        assertFalse(noBom.startsWith("\uFEFF"))
        assertTrue(noBom.startsWith("# Assets"))
    }

    @Test
    fun formulaTriggersAreNeutralizedInTextCellsButCostStaysNumeric() {
        assertEquals("'=SUM(A1)", Csv.neutralizeFormula("=SUM(A1)"))
        assertEquals("'+cmd", Csv.neutralizeFormula("+cmd"))
        assertEquals("'-1", Csv.neutralizeFormula("-1"))
        assertEquals("'@foo", Csv.neutralizeFormula("@foo"))
        assertEquals("'\tbar", Csv.neutralizeFormula("\tbar"))
        assertEquals("'\rbaz", Csv.neutralizeFormula("\rbaz"))
        assertEquals("plain", Csv.neutralizeFormula("plain"))

        val csv = Csv.export(richLedger())
        assertTrue(csv.contains("""'=Furnace"""))
        assertTrue(csv.contains("'+Carrier"))
        assertTrue(csv.contains("'-59TP6"))
        assertTrue(csv.contains("'@SN-1"))
        assertTrue(csv.contains("'=Filter"))
        // Numeric cost cell is not prefixed with an apostrophe.
        assertTrue(csv.contains(",129.5,"))
        assertFalse(csv.contains("'129.5"))
    }

    @Test
    fun quotesCommasAndNewlinesAreEscapedPerRfc4180() {
        val csv = Csv.export(richLedger())
        assertTrue(csv.contains("\"Basement, left\""))
        assertTrue(csv.contains("\"Bob's, LLC\""))
        assertTrue(csv.contains("\"Line one\nLine two\""))
        assertTrue(csv.contains("\"quote: \"\"ok\"\"\nnext line\""))
    }

    @Test
    fun newFieldsAndRemindersRoundTripThroughImportParser() {
        val original = richLedger()
        val csv = Csv.export(original)
        val result = ImportParser.parseCsv(csv, "Maple St")

        assertEquals(emptyList<ImportIssue>(), result.errors)
        assertEquals(0, result.skipped)
        assertEquals("Maple St", result.home!!.label)
        val asset = result.assets.single()
        // Neutralized formula prefixes are part of the exported text and are imported literally.
        assertEquals("'=Furnace \"Main\"", asset.name)
        assertEquals("HVAC", asset.typeLabel)
        assertEquals("'+Carrier", asset.make)
        assertEquals("'-59TP6", asset.model)
        assertEquals("'@SN-1", asset.serial)
        assertEquals("2024-05-01", asset.installDate)
        assertEquals("2029-05-01", asset.warrantyEnd)
        assertEquals("Basement, left", asset.location)
        assertEquals("Line one\nLine two", asset.notes)
        assertNotNull("archived flag round-trips", asset.archivedAt)

        assertEquals(2, asset.intervals.size)
        val first = asset.intervals.first { it.intervalMonths == 6 }
        assertEquals("'=Filter", first.taskLabel)
        assertEquals("2025-01-15", first.lastDoneDate)
        assertEquals("2025-07-20", first.nextDueDate)
        assertTrue(first.enabled)
        val second = asset.intervals.first { it.intervalMonths == 12 }
        assertEquals("Inspect", second.taskLabel)
        assertNull(second.lastDoneDate)
        assertEquals("2026-01-01", second.nextDueDate)
        assertFalse(second.enabled)

        val entry = result.entries.single()
        assertEquals(asset.id, entry.assetId)
        assertEquals("2025-02-03", entry.date)
        assertEquals(ServiceKind.REPAIR, entry.kind)
        assertEquals(129.5, entry.cost!!, 0.0001)
        assertEquals("Bob's, LLC", entry.vendor)
        assertEquals("quote: \"ok\"\nnext line", entry.note)
        assertEquals("photo_b.jpg", entry.receiptPhotoRef)
    }

    @Test
    fun homeFilterOmitsOtherHomesRemindersAndEntries() {
        val ledger = richLedger().copy(
            homes = listOf(Home("h1", "Maple St"), Home("h2", "Oak St")),
            assets = richLedger().assets + Asset(id = "a2", homeId = "h2", name = "Washer", typeLabel = "Appliance"),
        )
        val csv = Csv.export(ledger, homeId = "h2")
        assertTrue(csv.contains("Washer"))
        assertFalse(csv.contains("Furnace"))
        assertFalse(csv.contains("photo_b.jpg"))
        val parsed = ImportParser.parseCsv(csv, "Oak St")
        assertEquals(listOf("Washer"), parsed.assets.map { it.name })
        assertTrue(parsed.entries.isEmpty())
    }
}
