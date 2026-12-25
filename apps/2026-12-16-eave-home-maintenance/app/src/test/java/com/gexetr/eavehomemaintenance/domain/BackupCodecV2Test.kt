package com.gexetr.eavehomemaintenance.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecV2Test {

    @Test
    fun v1LedgerMigratesInMemoryToV2WithDefaults() {
        val v1 = """
            {"schemaVersion":1,
             "homes":[{"id":"h1","label":"Home","address":"1 Road","createdAt":5}],
             "assets":[{"id":"a1","homeId":"h1","name":"Furnace","typeLabel":"HVAC",
               "photoRefs":["photo_1.jpg"],
               "intervals":[{"id":"i1","assetId":"a1","taskLabel":"Filter","intervalMonths":3,"lastDoneDate":"2025-01-01"}]}],
             "entries":[{"id":"e1","assetId":"a1","date":"2025-02-02","cost":10.5}]}
        """.trimIndent()

        val decoded = BackupCodec.decodeResult(v1)
        assertTrue(decoded is DecodeResult.Success)
        val ledger = (decoded as DecodeResult.Success).ledger
        assertEquals(2, ledger.schemaVersion)
        val asset = ledger.assets.single()
        assertEquals("", asset.location)
        assertEquals("", asset.notes)
        assertNull(asset.archivedAt)
        val interval = asset.intervals.single()
        assertNull(interval.nextDueDate)
        assertTrue(interval.enabled)
        assertNull(ledger.entries.single().intervalId)
        assertTrue(BackupCodec.encode(ledger).contains("\"schemaVersion\": 2"))
    }

    @Test
    fun v2RoundTripPreservesNewFields() {
        val ledger = Ledger(
            schemaVersion = 2,
            homes = listOf(Home("h1", "Home")),
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h1",
                    name = "Boiler",
                    typeLabel = "Heat",
                    location = "Basement",
                    notes = "Annual service",
                    archivedAt = 123456789L,
                    intervals = listOf(
                        ReminderInterval(
                            id = "i1", assetId = "a1", taskLabel = "Inspect",
                            intervalMonths = 12, lastDoneDate = "2025-03-01",
                            nextDueDate = "2026-04-01", enabled = false,
                        ),
                    ),
                ),
            ),
            entries = listOf(
                ServiceEntry(
                    id = "e1", assetId = "a1", date = "2025-03-01",
                    kind = ServiceKind.INSPECTION, intervalId = "i1",
                ),
            ),
        )
        val encoded = BackupCodec.encode(ledger)
        val decoded = BackupCodec.decodeResult(encoded)
        assertTrue(decoded is DecodeResult.Success)
        assertEquals(ledger, (decoded as DecodeResult.Success).ledger)
        assertEquals("Basement", decoded.ledger.assets.single().location)
        assertTrue(encoded.contains("\"schemaVersion\": 2"))
    }

    @Test
    fun futureSchemaVersionIsTypedSeparatelyFromCorruption() {
        val future = BackupCodec.decodeResult("""{"schemaVersion":7,"homes":[],"assets":[],"entries":[]}""")
        assertTrue(future is DecodeResult.FutureVersion)
        assertEquals(7, (future as DecodeResult.FutureVersion).version)

        val corrupt = BackupCodec.decodeResult("{broken")
        assertTrue(corrupt is DecodeResult.Invalid)
        assertEquals(DecodeFailure.MALFORMED_JSON, (corrupt as DecodeResult.Invalid).reason)

        val empty = BackupCodec.decodeResult("   ")
        assertEquals(DecodeFailure.EMPTY_INPUT, (empty as DecodeResult.Invalid).reason)
    }

    @Test
    fun validateReportsReferentialAndDateIntegrityProblems() {
        val invalid = Ledger(
            homes = listOf(Home("h1", "One"), Home("h1", "Dup")),
            assets = listOf(
                Asset(id = "a1", homeId = "missing-home", name = "Orphan", typeLabel = "X"),
                Asset(
                    id = "a1",
                    homeId = "h1",
                    name = "Dup Asset",
                    typeLabel = "X",
                    installDate = "2024-01-01",
                    warrantyEnd = "not-a-date",
                    photoRefs = listOf("photo_ok.jpg", "../evil.jpg"),
                    intervals = listOf(
                        ReminderInterval(
                            id = "i1", assetId = "other-asset", taskLabel = "T",
                            intervalMonths = 1, lastDoneDate = "bad-date", nextDueDate = "also-bad",
                        ),
                    ),
                ),
            ),
            entries = listOf(
                ServiceEntry(
                    id = "e1", assetId = "unknown-asset", date = "wrong",
                    receiptPhotoRef = "/tmp/evil.jpg", intervalId = "i1",
                ),
            ),
        )
        val result = BackupCodec.validate(invalid)
        assertFalse(result.isValid)
        val codes = result.issues.map { it.code }.toSet()
        assertTrue(LedgerIssueCode.DUPLICATE_HOME_ID in codes)
        assertTrue(LedgerIssueCode.DUPLICATE_ASSET_ID in codes)
        assertTrue(LedgerIssueCode.UNKNOWN_HOME_REFERENCE in codes)
        assertTrue(LedgerIssueCode.INTERVAL_ASSET_MISMATCH in codes)
        assertTrue(LedgerIssueCode.INVALID_WARRANTY_END in codes)
        assertTrue(LedgerIssueCode.INVALID_LAST_DONE_DATE in codes)
        assertTrue(LedgerIssueCode.INVALID_NEXT_DUE_DATE in codes)
        assertTrue(LedgerIssueCode.UNSAFE_PHOTO_REF in codes)
        assertTrue(LedgerIssueCode.UNKNOWN_ASSET_REFERENCE in codes)
        assertTrue(LedgerIssueCode.INVALID_SERVICE_DATE in codes)
        assertTrue(LedgerIssueCode.UNKNOWN_INTERVAL_REFERENCE in codes)

        // Valid ledger (including archived asset) passes.
        assertTrue(BackupCodec.validate(sampleValidLedger()).isValid)
        assertTrue(BackupCodec.decodeResult(BackupCodec.encode(invalid)) is DecodeResult.Invalid)
    }

    @Test
    fun mergeResultDropsOrphanIncomingRecordsAndClearsUnresolvedLinks() {
        val local = Ledger(
            homes = listOf(Home("h1", "One")),
            assets = listOf(
                Asset(
                    id = "a1", homeId = "h1", name = "Furnace", typeLabel = "HVAC",
                    intervals = listOf(ReminderInterval("i1", "a1", "Filter", 3, "2025-01-01")),
                ),
            ),
            entries = listOf(ServiceEntry(id = "e1", assetId = "a1", date = "2025-01-01")),
        )
        val incoming = Ledger(
            homes = listOf(Home("h2", "Two")),
            assets = listOf(
                Asset(id = "a2", homeId = "unknown-home", name = "OrphanHome", typeLabel = "X"),
                Asset(
                    id = "a3", homeId = "h2", name = "Washer", typeLabel = "Appliance",
                    intervals = listOf(
                        ReminderInterval("i3", "wrong-asset", "Bad", 1, null),
                        ReminderInterval("i4", "a3", "Good", 2, "2025-01-01"),
                        ReminderInterval("i4", "a3", "Duplicate", 2, "2025-01-01"),
                    ),
                ),
            ),
            entries = listOf(
                ServiceEntry(id = "e2", assetId = "missing-asset", date = "2025-01-02"),
                ServiceEntry(id = "e3", assetId = "a3", date = "2025-01-03", intervalId = "i-missing"),
                ServiceEntry(id = "e4", assetId = "a3", date = "2025-01-04", intervalId = "i4"),
            ),
        )
        val result = BackupCodec.mergeResult(local, incoming)
        assertEquals(listOf("h1", "h2"), result.ledger.homes.map { it.id })
        assertEquals(listOf("a1", "a3"), result.ledger.assets.map { it.id })
        val a3 = result.ledger.assets.first { it.id == "a3" }
        assertEquals(listOf("i4"), a3.intervals.map { it.id })
        assertEquals("Good", a3.intervals.single().taskLabel)
        assertEquals(listOf("e1", "e3", "e4"), result.ledger.entries.map { it.id })
        assertNull(result.ledger.entries.first { it.id == "e3" }.intervalId)
        assertEquals("i4", result.ledger.entries.first { it.id == "e4" }.intervalId)

        val codes = result.issues.map { it.code }
        assertTrue(LedgerIssueCode.UNKNOWN_HOME_REFERENCE in codes)
        assertTrue(LedgerIssueCode.INTERVAL_ASSET_MISMATCH in codes)
        assertTrue(LedgerIssueCode.UNKNOWN_ASSET_REFERENCE in codes)
        assertTrue(LedgerIssueCode.UNKNOWN_INTERVAL_REFERENCE in codes)
        assertTrue(BackupCodec.validate(result.ledger).isValid)
    }

    private fun sampleValidLedger(): Ledger = Ledger(
        homes = listOf(Home("h1", "One")),
        assets = listOf(
            Asset(
                id = "a1", homeId = "h1", name = "Furnace", typeLabel = "HVAC",
                installDate = "2024-01-01", warrantyEnd = "2029-01-01",
                photoRefs = listOf("photo_1.jpg"),
                intervals = listOf(
                    ReminderInterval(
                        "i1", "a1", "Filter", 3, "2025-01-01",
                        nextDueDate = "2025-04-01", enabled = true,
                    ),
                ),
            ),
        ),
        entries = listOf(
            ServiceEntry(
                id = "e1", assetId = "a1", date = "2025-01-01",
                receiptPhotoRef = "photo_2.jpg", intervalId = "i1",
            ),
        ),
    )
}
