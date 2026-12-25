package com.gexetr.eavehomemaintenance.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCodecTest {

    private fun sample(): Ledger = Ledger(
        homes = listOf(Home("h1", "Maple St", "1 Maple", 1234L)),
        assets = listOf(
            Asset(
                id = "a1",
                homeId = "h1",
                name = "Furnace",
                typeLabel = "HVAC",
                make = "Acme",
                model = "F900",
                serial = "SER-1",
                installDate = "2024-01-01",
                warrantyEnd = "2029-01-01",
                photoRefs = listOf("photo_a.jpg"),
                intervals = listOf(
                    ReminderInterval("i1", "a1", "Filter", 3, "2026-01-01"),
                ),
            ),
        ),
        entries = listOf(
            ServiceEntry(
                id = "e1",
                assetId = "a1",
                date = "2026-02-01",
                kind = ServiceKind.FILTER_CHANGE,
                cost = 45.0,
                vendor = "Acme Co",
                note = "Changed filter",
                receiptPhotoRef = "photo_b.jpg",
            ),
        ),
    )

    @Test
    fun encodeDecodeRoundTrip() {
        val ledger = sample()
        val encoded = BackupCodec.encode(ledger)
        assertEquals(ledger, BackupCodec.decode(encoded))
    }

    @Test
    fun corruptOrFutureVersionDecodesToNullButEmptyV2IsValid() {
        assertNull(BackupCodec.decode(""))
        assertNull(BackupCodec.decode("not json {{"))
        assertNotNull(BackupCodec.decode("""{"schemaVersion":2,"homes":[],"assets":[],"entries":[]}"""))
        assertNull(BackupCodec.decode("""{"schemaVersion":3,"homes":[],"assets":[],"entries":[]}"""))
        assertNull(BackupCodec.decode("""{"schemaVersion":0,"homes":[],"assets":[],"entries":[]}"""))
        assertNull(BackupCodec.decode("""{"homes":"wrong type"}"""))
    }

    @Test
    fun unknownKeysAreIgnoredOnDecode() {
        val decoded = BackupCodec.decode(
            """{"schemaVersion":1,"futureField":true,"homes":[{"id":"h","label":"Home","extra":1}],"assets":[],"entries":[]}""",
        )
        assertNotNull(decoded)
        assertEquals(listOf(Home("h", "Home")), decoded!!.homes)
    }

    @Test
    fun mergeUnionsByIdWithIncomingWinningAndPreservingLocalOrder() {
        val local = Ledger(
            homes = listOf(Home("h1", "Local", "", 1L), Home("h2", "Second", "", 2L)),
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h1",
                    name = "Local Furnace",
                    typeLabel = "HVAC",
                    intervals = listOf(
                        ReminderInterval("i1", "a1", "Filter", 3, "2025-01-01"),
                        ReminderInterval("i2", "a1", "Inspect", 12, "2025-02-01"),
                    ),
                ),
                Asset(id = "a2", homeId = "h2", name = "Washer", typeLabel = "Appliance"),
            ),
            entries = listOf(
                ServiceEntry("e1", "a1", "2025-01-01", note = "local"),
                ServiceEntry("e2", "a2", "2025-01-02", note = "keep"),
            ),
        )
        val incoming = Ledger(
            homes = listOf(Home("h1", "Incoming", "", 9L), Home("h3", "New", "", 3L)),
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h1",
                    name = "Incoming Furnace",
                    typeLabel = "HVAC",
                    intervals = listOf(
                        ReminderInterval("i1", "a1", "Filter v2", 6, "2025-03-01"),
                        ReminderInterval("i1", "a1", "Filter dup", 6, "2025-04-01"),
                        ReminderInterval("i3", "a1", "New", 6, null),
                    ),
                ),
                Asset(id = "a3", homeId = "h3", name = "New Asset", typeLabel = "Other"),
            ),
            entries = listOf(
                ServiceEntry("e1", "a1", "2025-06-01", note = "incoming"),
                ServiceEntry("e3", "a3", "2025-06-02", note = "new"),
            ),
        )

        val merged = BackupCodec.merge(local, incoming)

        assertEquals(listOf("h1", "h2", "h3"), merged.homes.map { it.id })
        assertEquals("Incoming", merged.homes.first { it.id == "h1" }.label)
        assertEquals(listOf("a1", "a2", "a3"), merged.assets.map { it.id })
        assertEquals("Incoming Furnace", merged.assets.first { it.id == "a1" }.name)
        val intervals = merged.assets.first { it.id == "a1" }.intervals
        assertEquals(listOf("i1", "i3"), intervals.map { it.id })
        assertEquals(listOf("e1", "e2", "e3"), merged.entries.map { it.id })
        assertEquals("incoming", merged.entries.first { it.id == "e1" }.note)
        assertEquals("keep", merged.entries.first { it.id == "e2" }.note)
        assertEquals(BackupCodec.SCHEMA_VERSION, merged.schemaVersion)
    }
}
