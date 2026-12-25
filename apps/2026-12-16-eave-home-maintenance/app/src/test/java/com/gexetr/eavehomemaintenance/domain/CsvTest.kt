package com.gexetr.eavehomemaintenance.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvTest {

    private fun sampleLedger(): Ledger = Ledger(
        homes = listOf(Home("h1", "Maple St")),
        assets = listOf(
            Asset(
                id = "a1",
                homeId = "h1",
                name = "Fridge, \"Pro\"",
                typeLabel = "Kitchen",
                make = "Acme",
                model = "M1",
                serial = "S1",
                installDate = "2024-05-01",
                warrantyEnd = "2026-05-01",
            ),
        ),
        entries = listOf(
            ServiceEntry(
                id = "e1",
                assetId = "a1",
                date = "2025-01-10",
                kind = ServiceKind.REPAIR,
                cost = 129.5,
                vendor = "Bob's, LLC",
                note = "Replaced \"seal\", checked\nline two",
                receiptPhotoRef = "photo_1.jpg",
            ),
        ),
    )

    @Test
    fun exportQuotesCommasQuotesAndNewlinesPerRfc4180() {
        val csv = Csv.export(sampleLedger())
        assertTrue(csv.contains("# Assets"))
        assertTrue(csv.contains("# Service entries"))
        assertTrue(csv.contains("\"Fridge, \"\"Pro\"\"\""))
        assertTrue(csv.contains("\"Bob's, LLC\""))
        assertTrue(csv.contains("\"Replaced \"\"seal\"\", checked\nline two\""))
    }

    @Test
    fun exportRoundTripsThroughImportParser() {
        val original = sampleLedger()
        val csv = Csv.export(original)

        val result = ImportParser.parseCsv(csv, "Maple St")

        assertEquals(0, result.skipped)
        assertTrue(result.skippedReasons.isEmpty())
        val home = result.home
        assertNotNull(home)
        assertEquals("Maple St", home!!.label)
        assertEquals(1, result.assets.size)
        val asset = result.assets.single()
        assertEquals("Fridge, \"Pro\"", asset.name)
        assertEquals("Kitchen", asset.typeLabel)
        assertEquals("Acme", asset.make)
        assertEquals("M1", asset.model)
        assertEquals("S1", asset.serial)
        assertEquals("2024-05-01", asset.installDate)
        assertEquals("2026-05-01", asset.warrantyEnd)

        assertEquals(1, result.entries.size)
        val entry = result.entries.single()
        assertEquals(asset.id, entry.assetId)
        assertEquals("2025-01-10", entry.date)
        assertEquals(ServiceKind.REPAIR, entry.kind)
        assertEquals(129.5, entry.cost!!, 0.0001)
        assertEquals("Bob's, LLC", entry.vendor)
        assertEquals("Replaced \"seal\", checked\nline two", entry.note)
        assertEquals("photo_1.jpg", entry.receiptPhotoRef)
    }

    @Test
    fun exportFiltersByHomeId() {
        val ledger = Ledger(
            homes = listOf(Home("h1", "First"), Home("h2", "Second")),
            assets = listOf(
                Asset(id = "a1", homeId = "h1", name = "Furnace", typeLabel = "HVAC"),
                Asset(id = "a2", homeId = "h2", name = "Washer", typeLabel = "Appliance"),
            ),
            entries = listOf(
                ServiceEntry(id = "e1", assetId = "a1", date = "2025-01-01"),
                ServiceEntry(id = "e2", assetId = "a2", date = "2025-01-02"),
            ),
        )
        val csv = Csv.export(ledger, homeId = "h2")
        assertTrue(csv.contains("Washer"))
        assertTrue(!csv.contains("Furnace"))
        val parsed = ImportParser.parseCsv(csv, "Second")
        assertEquals(1, parsed.assets.size)
        assertEquals("Washer", parsed.assets.single().name)
        assertEquals(1, parsed.entries.size)
    }

    @Test
    fun invalidDatesAreSkippedWithReasons() {
        val csv = listOf(
            "# Assets",
            "home,asset,type,make,model,serial,installDate,warrantyEnd",
            "Maple,Furnace,HVAC,,, ,not-a-date,",
            "Maple,Washer,Appliance,,,,2024-01-01,",
            "# Service entries",
            "asset,date,kind,cost,vendor,note,receiptPhoto",
            "Washer,bad-date,SERVICE,,,,,",
            "Washer,2025-02-02,REPAIR,10,Vendor,ok,",
        ).joinToString("\n")

        val result = ImportParser.parseCsv(csv, "Maple St")

        assertEquals(2, result.skipped)
        assertEquals(2, result.errors.size)
        assertTrue(result.errors.any { it.code == ImportIssueCode.INVALID_INSTALL_DATE && it.row == 3 })
        assertTrue(result.errors.any { it.code == ImportIssueCode.INVALID_SERVICE_DATE && it.row == 7 })
        assertEquals(1, result.assets.size)
        assertEquals("Washer", result.assets.single().name)
        assertEquals("2024-01-01", result.assets.single().installDate)
        assertEquals(1, result.entries.size)
        assertEquals("2025-02-02", result.entries.single().date)
        assertEquals(10.0, result.entries.single().cost!!, 0.0001)
    }

    @Test
    fun plainSingleTableCsvIsTolerated() {
        val plain = "home,asset,type,make,model,serial,installDate,warrantyEnd\n" +
            "Maple,Boiler,Heat,Acme,B2,SER,2024-02-02,2027-02-02"
        val result = ImportParser.parseCsv(plain, "Maple St")
        assertEquals(0, result.skipped)
        assertEquals(1, result.assets.size)
        val asset = result.assets.single()
        assertEquals("Boiler", asset.name)
        assertEquals("Heat", asset.typeLabel)
        assertEquals("Acme", asset.make)
        assertEquals("2027-02-02", asset.warrantyEnd)
    }
}
