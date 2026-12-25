package com.gexetr.eavehomemaintenance.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.PhotoRefs
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * App-private photo storage for asset/receipt images.
 *
 * Files live in `filesDir/photos/` and are referenced by bare filenames (`photo_<uuid>.jpg`).
 * Camera capture creates an empty target file and returns its [FileProvider] URI string so the
 * camera app can write into it; gallery imports copy an input stream into a new file with a hard
 * 64 MB bound. A malicious or corrupt ref containing path separators or `..` is rejected rather
 * than resolved (canonical containment is checked by [PhotoFiles.resolveFile]).
 */
class PhotoStore(context: Context) : PhotoRepository {
    private val appContext = context.applicationContext
    private val photosDir = File(appContext.filesDir, DIR_NAME)
    private val authority = "${appContext.packageName}.fileprovider"

    /** Creates a new empty photo file and returns the content URI the camera can write to. */
    override fun newCameraUriString(): String? {
        val uri = runCatching { newCameraUri() }.getOrNull() ?: return null
        return uri.toString()
    }

    private fun newCameraUri(): Uri {
        ensureDir()
        val file = File(photosDir, "photo_${UUID.randomUUID()}.jpg")
        if (!file.exists()) file.createNewFile()
        return FileProvider.getUriForFile(appContext, authority, file)
    }

    /**
     * Copies the content behind [uriString] into a new app-private photo file and returns its bare
     * filename, or null on any failure (unreadable URI, I/O error, oversized input). A partial file
     * is removed. The copy is bounded so a malicious or huge provider stream cannot exhaust disk.
     */
    override fun importFromUriString(uriString: String): String? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        ensureDir()
        val name = "photo_${UUID.randomUUID()}.jpg"
        val target = File(photosDir, name)
        return try {
            val input = appContext.contentResolver.openInputStream(uri) ?: return null
            val ok = input.use { source -> PhotoFiles.copyBounded(source, target) }
            if (ok) name else null
        } catch (_: Throwable) {
            runCatching { if (target.exists()) target.delete() }
            null
        }
    }

    /** Resolves a safe ref to its File in the photos directory; null for unsafe refs. */
    override fun fileFor(ref: String): File? = PhotoFiles.resolveFile(photosDir, ref)

    /** Deletes the photo file for [ref], ignoring missing or unsafe refs. */
    override fun delete(ref: String) {
        val file = fileFor(ref) ?: return
        runCatching { if (file.exists()) file.delete() }
    }

    override fun deleteAll() {
        val files = photosDir.listFiles().orEmpty()
        for (file in files) {
            if (file.isFile) runCatching { file.delete() }
        }
    }

    override fun cleanupOrphans(ledger: Ledger) {
        val referenced = PhotoFiles.referencedRefs(ledger)
        val files = photosDir.listFiles() ?: return
        val now = System.currentTimeMillis()
        for (file in files) {
            if (PhotoFiles.isOrphanCandidate(file, referenced, now)) {
                runCatching { file.delete() }
            }
        }
    }

    override fun importFileAs(ref: String, source: File): Boolean {
        if (!PhotoRefs.isSafe(ref)) return false
        if (!source.isFile) return false
        ensureDir()
        val target = PhotoFiles.resolveFile(photosDir, ref) ?: return false
        val temp = File(photosDir, ".restore_${UUID.randomUUID()}.tmp")
        return try {
            val ok = source.inputStream().use { input -> PhotoFiles.copyBounded(input, temp) }
            if (!ok) {
                runCatching { if (temp.exists()) temp.delete() }
                return false
            }
            moveIntoPlace(temp, target)
            true
        } catch (_: Throwable) {
            runCatching { if (temp.exists()) temp.delete() }
            false
        }
    }

    override fun importBytes(ref: String, bytes: ByteArray): Boolean {
        if (!PhotoRefs.isSafe(ref)) return false
        if (bytes.size.toLong() > PhotoFiles.MAX_IMPORT_BYTES) return false
        ensureDir()
        val target = PhotoFiles.resolveFile(photosDir, ref) ?: return false
        val temp = File(photosDir, ".restore_${UUID.randomUUID()}.tmp")
        return try {
            java.io.FileOutputStream(temp).use { output -> output.write(bytes) }
            moveIntoPlace(temp, target)
            true
        } catch (_: Throwable) {
            runCatching { if (temp.exists()) temp.delete() }
            false
        }
    }

    private fun moveIntoPlace(temp: File, target: File) {
        try {
            Files.move(
                temp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: Exception) {
            Files.move(
                temp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }

    private fun ensureDir() {
        if (!photosDir.exists()) photosDir.mkdirs()
    }

    companion object {
        const val DIR_NAME: String = "photos"
        const val MAX_IMPORT_BYTES: Long = PhotoFiles.MAX_IMPORT_BYTES
        const val ORPHAN_GRACE_MILLIS: Long = PhotoFiles.ORPHAN_GRACE_MILLIS
    }
}
