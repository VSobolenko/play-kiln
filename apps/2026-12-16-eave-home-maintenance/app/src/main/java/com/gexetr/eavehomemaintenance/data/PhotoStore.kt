package com.gexetr.eavehomemaintenance.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * True when [ref] is a bare filename safe to resolve inside the app-private photos directory.
 * Rejects blank refs, path separators, parent-directory segments and dot-only names so a stored
 * ref can never escape the directory.
 */
fun isSafePhotoRef(ref: String): Boolean {
    if (ref.isBlank()) return false
    if (ref.contains('/') || ref.contains('\\')) return false
    if (ref.contains("..")) return false
    if (ref.contains('\u0000')) return false
    if (ref == "." || ref == "..") return false
    return true
}

/**
 * App-private photo storage for asset/receipt images.
 *
 * Files live in `filesDir/photos/` and are referenced by bare filenames (`photo_<uuid>.jpg`).
 * Camera capture creates an empty target file and returns its [FileProvider] URI string so the
 * camera app can write into it; gallery imports copy an input stream into a new file. A malicious or
 * corrupt ref containing path separators or `..` is rejected rather than resolved.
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
            input.use { source ->
                target.outputStream().use { sink ->
                    val buffer = ByteArray(COPY_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_IMPORT_BYTES) {
                            throw IOException("Image exceeds the import size limit")
                        }
                        sink.write(buffer, 0, read)
                    }
                }
            }
            name
        } catch (_: Throwable) {
            if (target.exists()) target.delete()
            null
        }
    }

    /** Resolves a safe ref to its File in the photos directory; null for unsafe refs. */
    override fun fileFor(ref: String): File? {
        if (!isSafePhotoRef(ref)) return null
        val dir = photosDir
        val candidate = File(dir, ref)
        return if (candidate.parentFile?.canonicalPath == dir.canonicalPath) candidate else null
    }

    /** Deletes the photo file for [ref], ignoring missing or unsafe refs. */
    override fun delete(ref: String) {
        val file = fileFor(ref) ?: return
        if (file.exists()) file.delete()
    }

    override fun cleanupOrphans(ledger: Ledger) {
        val referenced = buildSet {
            ledger.assets.forEach { asset -> addAll(asset.photoRefs) }
            ledger.entries.forEach { entry -> entry.receiptPhotoRef?.let(::add) }
        }
        val files = photosDir.listFiles() ?: return
        val cutoff = System.currentTimeMillis() - ORPHAN_GRACE_MILLIS
        for (file in files) {
            if (!file.isFile) continue
            if (file.name in referenced) continue
            if (file.lastModified() <= cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    private fun ensureDir() {
        if (!photosDir.exists()) photosDir.mkdirs()
    }

    companion object {
        const val DIR_NAME: String = "photos"
        private const val COPY_BUFFER_SIZE: Int = 64 * 1024
        private const val MAX_IMPORT_BYTES: Long = 64L * 1024 * 1024
        private const val ORPHAN_GRACE_MILLIS: Long = 24L * 60 * 60 * 1000
    }
}
