package com.gexetr.eavehomemaintenance.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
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
 * Camera capture creates an empty target file and returns its [FileProvider] URI so the camera app
 * can write into it; gallery imports copy an input stream into a new file. A malicious or corrupt
 * ref containing path separators or `..` is rejected rather than resolved.
 */
class PhotoStore(context: Context) {
    private val appContext = context.applicationContext
    private val photosDir = File(appContext.filesDir, DIR_NAME)
    private val authority = "${appContext.packageName}.fileprovider"

    /** Creates a new empty photo file and returns the content URI the camera can write to. */
    fun newCameraUri(): Uri {
        ensureDir()
        val file = File(photosDir, "photo_${UUID.randomUUID()}.jpg")
        if (!file.exists()) file.createNewFile()
        return FileProvider.getUriForFile(appContext, authority, file)
    }

    /**
     * Copies the content behind [uri] into a new app-private photo file and returns its bare
     * filename, or null on any failure (unreadable URI, I/O error). A partial file is removed.
     */
    fun importFromUri(uri: Uri): String? {
        ensureDir()
        val name = "photo_${UUID.randomUUID()}.jpg"
        val target = File(photosDir, name)
        return try {
            val input = appContext.contentResolver.openInputStream(uri) ?: return null
            input.use { source ->
                target.outputStream().use { sink ->
                    source.copyTo(sink)
                }
            }
            name
        } catch (_: Throwable) {
            if (target.exists()) target.delete()
            null
        }
    }

    /** Resolves a stored ref to a FileProvider URI when the file exists and the ref is safe. */
    fun uriFor(ref: String): Uri? {
        val file = fileFor(ref) ?: return null
        if (!file.isFile) return null
        return try {
            FileProvider.getUriForFile(appContext, authority, file)
        } catch (_: Throwable) {
            null
        }
    }

    /** Resolves a safe ref to its File in the photos directory; null for unsafe refs. */
    fun fileFor(ref: String): File? {
        if (!isSafePhotoRef(ref)) return null
        val dir = photosDir
        val candidate = File(dir, ref)
        return if (candidate.parentFile?.canonicalPath == dir.canonicalPath) candidate else null
    }

    /** Deletes the photo file for [ref], ignoring missing or unsafe refs. */
    fun delete(ref: String) {
        val file = fileFor(ref) ?: return
        if (file.exists()) file.delete()
    }

    private fun ensureDir() {
        if (!photosDir.exists()) photosDir.mkdirs()
    }

    companion object {
        const val DIR_NAME: String = "photos"
    }
}
