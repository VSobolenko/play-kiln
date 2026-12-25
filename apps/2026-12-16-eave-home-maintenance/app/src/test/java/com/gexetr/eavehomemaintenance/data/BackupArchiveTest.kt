package com.gexetr.eavehomemaintenance.data

import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.BackupCodec
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackupArchiveTest {

    private lateinit var dir: File
    private lateinit var photosDir: File

    @Before
    fun setUp() {
        val root = File("build/test-scratch").apply { mkdirs() }
        dir = File(root, "archive-${System.nanoTime()}").apply { mkdirs() }
        photosDir = File(dir, "photos").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun sampleLedger() = Ledger(
        homes = listOf(Home("h1", "Maple St", "1 Maple", 10L)),
        assets = listOf(
            Asset(
                id = "a1", homeId = "h1", name = "Furnace", typeLabel = "HVAC",
                location = "Basement", notes = "Annual service", archivedAt = 42L,
                photoRefs = listOf("photo_a.jpg", "photo_missing.jpg"),
                intervals = listOf(
                    ReminderInterval("i1", "a1", "Filter", 6, "2025-01-15", "2025-07-20", true),
                ),
            ),
        ),
        entries = listOf(
            ServiceEntry(
                id = "e1", assetId = "a1", date = "2025-02-03", kind = ServiceKind.REPAIR,
                cost = 12.5, vendor = "Bob", note = "Fixed", receiptPhotoRef = "photo_r.jpg",
                intervalId = "i1",
            ),
        ),
    )

    private fun writePhoto(ref: String, bytes: ByteArray): File =
        File(photosDir, ref).apply { writeBytes(bytes) }

    private fun lookup(): (String) -> File? = { ref -> File(photosDir, ref).takeIf { it.isFile } }

    private fun archiveWith(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun validZipRoundTripsLedgerAndReferencedPhotos() {
        val ledger = sampleLedger()
        writePhoto("photo_a.jpg", byteArrayOf(1, 2, 3, 4))
        writePhoto("photo_r.jpg", byteArrayOf(9, 8, 7))
        writePhoto("photo_orphan.jpg", byteArrayOf(0))

        val archiveFile = File(dir, "backup.zip")
        val archive = BackupArchive()
        val write = archive.write(ledger, lookup(), archiveFile)

        assertEquals(2, write.photoCount)
        assertTrue(write.issues.any { it.code == ArchiveIssueCode.PHOTO_MISSING && it.detail == "photo_missing.jpg" })
        assertEquals(1, write.issues.size)
        assertTrue(archiveFile.isFile)

        val restored = archive.restore(archiveFile)
        assertTrue(restored is BackupRestoreResult.Success)
        restored as BackupRestoreResult.Success
        assertEquals(ledger, restored.ledger)
        assertEquals(2, restored.photos.size)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4), restored.photos.first { it.ref == "photo_a.jpg" }.bytes)
        assertArrayEquals(byteArrayOf(9, 8, 7), restored.photos.first { it.ref == "photo_r.jpg" }.bytes)
        assertTrue("unreferenced file is never packed", restored.photos.none { it.ref == "photo_orphan.jpg" })
        assertTrue(restored.issues.any { it.code == ArchiveIssueCode.PHOTO_MISSING })
    }

    @Test
    fun legacyPlainJsonV1BackupRestoresWithWarningAndNoPhotos() {
        val v1 = """
            {"schemaVersion":1,
             "homes":[{"id":"h1","label":"Maple"}],
             "assets":[{"id":"a1","homeId":"h1","name":"Boiler","typeLabel":"Heat",
               "intervals":[{"id":"i1","assetId":"a1","taskLabel":"Service","intervalMonths":12,"lastDoneDate":"2025-01-01"}]}],
             "entries":[]}
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val restored = BackupArchive().restore(v1)
        assertTrue(restored is BackupRestoreResult.Success)
        restored as BackupRestoreResult.Success
        assertEquals(2, restored.ledger.schemaVersion)
        assertEquals("Boiler", restored.ledger.assets.single().name)
        assertTrue(restored.photos.isEmpty())
        assertTrue(restored.issues.any {
            it.code == ArchiveIssueCode.LEGACY_JSON && it.severity == ArchiveIssueSeverity.WARNING
        })
    }

    @Test
    fun corruptZipEmptyInputAndFutureVersionFailClosed() {
        val empty = BackupArchive().restore(ByteArray(0))
        assertTrue(empty is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.EMPTY_INPUT, (empty as BackupRestoreResult.Failure).issues.single().code)

        val corrupt = BackupArchive().restore("PK\u0003\u0004not a real zip".toByteArray(StandardCharsets.UTF_8))
        assertTrue(corrupt is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.INVALID_ZIP, (corrupt as BackupRestoreResult.Failure).issues.single().code)

        val futureJson = """{"schemaVersion":99,"homes":[],"assets":[],"entries":[]}"""
            .toByteArray(StandardCharsets.UTF_8)
        val future = BackupArchive().restore(futureJson)
        assertTrue(future is BackupRestoreResult.Failure)
        val futureIssue = (future as BackupRestoreResult.Failure).issues.single()
        assertEquals(ArchiveIssueCode.FUTURE_VERSION, futureIssue.code)
        assertEquals("99", futureIssue.detail)

        val futureZip = archiveWith(mapOf("ledger.json" to futureJson))
        val futureInZip = BackupArchive().restore(futureZip)
        assertTrue(futureInZip is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.FUTURE_VERSION, (futureInZip as BackupRestoreResult.Failure).issues.single().code)

        val missingLedger = archiveWith(mapOf("photos/photo_a.jpg" to byteArrayOf(1)))
        val noLedger = BackupArchive().restore(missingLedger)
        assertTrue(noLedger is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.MISSING_LEDGER, (noLedger as BackupRestoreResult.Failure).issues.single().code)
    }

    @Test
    fun traversalEntryNameIsRejectedBeforeExtraction() {
        val ledgerBytes = BackupCodec.encode(sampleLedger()).toByteArray(StandardCharsets.UTF_8)
        val traversal = archiveWith(
            mapOf(
                "ledger.json" to ledgerBytes,
                "../escape.txt" to byteArrayOf(1, 2, 3),
            ),
        )
        val result = BackupArchive().restore(traversal)
        assertTrue(result is BackupRestoreResult.Failure)
        val issue = (result as BackupRestoreResult.Failure).issues.single()
        assertEquals(ArchiveIssueCode.UNSAFE_ENTRY_NAME, issue.code)
        assertEquals("../escape.txt", issue.detail)
        assertFalse(File(dir, "escape.txt").exists())

        val nestedTraversal = archiveWith(
            mapOf(
                "ledger.json" to ledgerBytes,
                "photos/../evil.jpg" to byteArrayOf(1),
            ),
        )
        val nested = BackupArchive().restore(nestedTraversal)
        assertTrue(nested is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.UNSAFE_ENTRY_NAME, (nested as BackupRestoreResult.Failure).issues.single().code)
    }

    @Test
    fun sizeCapsAndEntryCapsRejectOversizedInput() {
        val ledgerBytes = BackupCodec.encode(sampleLedger()).toByteArray(StandardCharsets.UTF_8)

        val bigPhoto = archiveWith(
            mapOf(
                "ledger.json" to ledgerBytes,
                "photos/photo_a.jpg" to ByteArray(128) { 1 },
            ),
        )
        val capped = BackupArchive(maxEntryBytes = 64)
        val tooLargeEntry = capped.restore(bigPhoto)
        assertTrue(tooLargeEntry is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.ENTRY_TOO_LARGE, (tooLargeEntry as BackupRestoreResult.Failure).issues.single().code)

        val totalCapped = BackupArchive(maxEntryBytes = 1024, maxTotalBytes = 16)
        val tooLargeTotal = totalCapped.restore(archiveWith(mapOf("ledger.json" to ledgerBytes)))
        assertTrue(tooLargeTotal is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.ARCHIVE_TOO_LARGE, (tooLargeTotal as BackupRestoreResult.Failure).issues.single().code)

        val ledgerCapped = BackupArchive(maxLedgerBytes = 16)
        val tooLargeLedger = ledgerCapped.restore(ledgerBytes)
        assertTrue(tooLargeLedger is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.LEDGER_TOO_LARGE, (tooLargeLedger as BackupRestoreResult.Failure).issues.single().code)

        val manyEntries = archiveWith(
            mapOf(
                "ledger.json" to ledgerBytes,
                "extra/a.txt" to byteArrayOf(1),
                "extra/b.txt" to byteArrayOf(2),
            ),
        )
        val entryCapped = BackupArchive(maxEntries = 2).restore(manyEntries)
        assertTrue(entryCapped is BackupRestoreResult.Failure)
        assertTrue(
            (entryCapped as BackupRestoreResult.Failure).issues.any {
                it.code == ArchiveIssueCode.TOO_MANY_ENTRIES
            },
        )
    }

    @Test
    fun unsafePhotoEntryNameIsRejected() {
        val ledgerBytes = BackupCodec.encode(sampleLedger()).toByteArray(StandardCharsets.UTF_8)
        val badPhotoEntry = archiveWith(
            mapOf(
                "ledger.json" to ledgerBytes,
                "photos/bad\\ref.jpg" to byteArrayOf(1),
            ),
        )
        val bad = BackupArchive().restore(badPhotoEntry)
        assertTrue(bad is BackupRestoreResult.Failure)
        assertEquals(ArchiveIssueCode.UNSAFE_ENTRY_NAME, (bad as BackupRestoreResult.Failure).issues.single().code)
    }
}
