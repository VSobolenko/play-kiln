package com.gexetr.eavehomemaintenance.data

import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import java.io.ByteArrayInputStream
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PhotoFilesAndDecodeTest {

    private lateinit var dir: File
    private lateinit var photosDir: File

    @Before
    fun setUp() {
        val root = File("build/test-scratch").apply { mkdirs() }
        dir = File(root, "photos-${System.nanoTime()}").apply { mkdirs() }
        photosDir = File(dir, "photos").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun resolveFileRejectsTraversalAndUnsafeRefs() {
        val valid = PhotoFiles.resolveFile(photosDir, "photo_a.jpg")
        assertNotNull(valid)
        assertEquals("photo_a.jpg", valid!!.name)
        assertEquals(photosDir.canonicalFile, valid.parentFile)

        assertNull(PhotoFiles.resolveFile(photosDir, "../evil.jpg"))
        assertNull(PhotoFiles.resolveFile(photosDir, "sub/photo.jpg"))
        assertNull(PhotoFiles.resolveFile(photosDir, "sub\\photo.jpg"))
        assertNull(PhotoFiles.resolveFile(photosDir, ""))
        assertNull(PhotoFiles.resolveFile(photosDir, "bad\u0000.jpg"))
        assertNull(PhotoFiles.resolveFile(photosDir, ".."))
        assertFalse(isSafePhotoRef("../evil.jpg"))
    }

    @Test
    fun copyBoundedAcceptsExactLimitAndRejectsOverflowWithoutPartialFile() {
        val okTarget = File(photosDir, "ok.bin")
        val exact = ByteArray(1000) { 7 }
        assertTrue(PhotoFiles.copyBounded(ByteArrayInputStream(exact), okTarget, maxBytes = 1000))
        assertEquals(1000, okTarget.length())

        val overTarget = File(photosDir, "over.bin")
        val over = ByteArray(1001) { 1 }
        assertFalse(PhotoFiles.copyBounded(ByteArrayInputStream(over), overTarget, maxBytes = 1000))
        assertFalse("partial target must be removed", overTarget.exists())

        val negativeTarget = File(photosDir, "neg.bin")
        assertFalse(PhotoFiles.copyBounded(ByteArrayInputStream(ByteArray(1)), negativeTarget, maxBytes = -1))
        assertFalse(negativeTarget.exists())
    }

    @Test
    fun referencedRefsAndOrphanDetectionRespectGraceWindow() {
        val ledger = Ledger(
            homes = listOf(Home("h", "Home")),
            assets = listOf(
                Asset(
                    id = "a", homeId = "h", name = "Furnace", typeLabel = "HVAC",
                    photoRefs = listOf("photo_asset.jpg"),
                ),
            ),
            entries = listOf(
                ServiceEntry(id = "e", assetId = "a", date = "2025-01-01", receiptPhotoRef = "photo_receipt.jpg"),
            ),
        )
        val referenced = PhotoFiles.referencedRefs(ledger)
        assertEquals(setOf("photo_asset.jpg", "photo_receipt.jpg"), referenced)

        val now = 2_000_000_000_000L
        val grace = PhotoFiles.ORPHAN_GRACE_MILLIS
        val oldOrphan = File(photosDir, "photo_old.jpg").apply {
            writeBytes(byteArrayOf(1))
            setLastModified(now - grace - 1)
        }
        val freshOrphan = File(photosDir, "photo_fresh.jpg").apply {
            writeBytes(byteArrayOf(1))
            setLastModified(now - 1000)
        }
        val referencedOld = File(photosDir, "photo_asset.jpg").apply {
            writeBytes(byteArrayOf(1))
            setLastModified(now - grace * 2)
        }
        val directory = File(photosDir, "photo_dir.jpg").apply { mkdirs() }

        assertTrue(PhotoFiles.isOrphanCandidate(oldOrphan, referenced, now))
        assertFalse(PhotoFiles.isOrphanCandidate(freshOrphan, referenced, now))
        assertFalse(PhotoFiles.isOrphanCandidate(referencedOld, referenced, now))
        assertFalse(PhotoFiles.isOrphanCandidate(directory, referenced, now))
        assertFalse(PhotoFiles.isOrphanCandidate(File(photosDir, "missing.jpg"), referenced, now))

        // Boundary: exactly at now - grace is eligible.
        val boundary = File(photosDir, "photo_boundary.jpg").apply {
            writeBytes(byteArrayOf(1))
            setLastModified(now - grace)
        }
        assertTrue(PhotoFiles.isOrphanCandidate(boundary, referenced, now))
    }

    @Test
    fun decodeSampleSizeMathNeverUpscalesAndClampsBounds() {
        assertEquals(2048, PhotoDecode.normalizedMaxDimension(2048))
        assertEquals(PhotoDecode.MIN_MAX_DIMENSION_PX, PhotoDecode.normalizedMaxDimension(0))
        assertEquals(PhotoDecode.MAX_MAX_DIMENSION_PX, PhotoDecode.normalizedMaxDimension(100_000))
        assertEquals(PhotoDecode.MAX_MAX_DIMENSION_PX, PhotoDecode.normalizedMaxDimension(Int.MAX_VALUE))

        // Within bound: no subsampling.
        assertEquals(1, PhotoDecode.calculateInSampleSize(4000, 3000, 4096))
        assertEquals(1, PhotoDecode.calculateInSampleSize(4096, 4096, 4096))
        // Integer sampling 8192 / 2 = 4096 and 8193 / 2 = 4096 both fit a 4096 bound.
        assertEquals(2, PhotoDecode.calculateInSampleSize(8192, 1000, 4096))
        assertEquals(2, PhotoDecode.calculateInSampleSize(8193, 1000, 4096))
        // 64 MP+ photo sampled down to <= 2048 on longest side.
        val sample = PhotoDecode.calculateInSampleSize(12000, 9000, 2048)
        assertEquals(8, sample)
        assertTrue(12000 / sample <= 2048)
        assertTrue(9000 / sample <= 2048)
        // Portrait uses the same longest-side rule.
        assertEquals(8, PhotoDecode.calculateInSampleSize(9000, 12000, 2048))
        // Lower clamp is applied before the math (request 1 clamps to 64 -> sample 128 for 8192).
        assertEquals(128, PhotoDecode.calculateInSampleSize(8192, 64, 1))
        // Invalid dimensions fall back to no sampling rather than dividing by zero.
        assertEquals(1, PhotoDecode.calculateInSampleSize(0, 100, 2048))
        assertEquals(1, PhotoDecode.calculateInSampleSize(100, -1, 2048))
    }

    @Test
    fun sampledDimensionMatchesDecodeContract() {
        assertEquals(0, PhotoDecode.sampledDimension(0, 4))
        assertEquals(100, PhotoDecode.sampledDimension(100, 1))
        assertEquals(100, PhotoDecode.sampledDimension(100, 0))
        assertEquals(25, PhotoDecode.sampledDimension(100, 4))
        assertEquals("rounding never yields zero", 1, PhotoDecode.sampledDimension(3, 8))
    }

    @Test
    fun exifOrientationMapsToRotationAndFlip() {
        // android.media.ExifInterface constants (compile-time inlined): NORMAL=1, FLIP_H=2, ROT180=3,
        // FLIP_V=4, TRANSPOSE=5, ROT90=6, TRANSVERSE=7, ROT270=8.
        assertEquals(0, PhotoDecode.rotationDegreesForOrientation(1))
        assertEquals(180, PhotoDecode.rotationDegreesForOrientation(3))
        assertEquals(90, PhotoDecode.rotationDegreesForOrientation(6))
        assertEquals(270, PhotoDecode.rotationDegreesForOrientation(8))
        assertEquals(90, PhotoDecode.rotationDegreesForOrientation(5))
        assertEquals(270, PhotoDecode.rotationDegreesForOrientation(7))
        assertEquals(0, PhotoDecode.rotationDegreesForOrientation(999))
        assertFalse(PhotoDecode.flipHorizontalForOrientation(1))
        assertTrue(PhotoDecode.flipHorizontalForOrientation(2))
        assertTrue(PhotoDecode.flipHorizontalForOrientation(4))
        assertTrue(PhotoDecode.flipHorizontalForOrientation(5))
        assertTrue(PhotoDecode.flipHorizontalForOrientation(7))
        assertFalse(PhotoDecode.flipHorizontalForOrientation(6))
    }
}
