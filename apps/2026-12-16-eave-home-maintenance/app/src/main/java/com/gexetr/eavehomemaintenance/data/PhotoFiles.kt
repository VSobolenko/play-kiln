package com.gexetr.eavehomemaintenance.data

import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.PhotoRefs
import java.io.File
import java.io.InputStream

/**
 * True when [ref] is a bare filename safe to resolve inside the app-private photos directory.
 * Delegates to [PhotoRefs.isSafe], the single source of truth shared with ledger validation and
 * backup archives.
 */
fun isSafePhotoRef(ref: String): Boolean = PhotoRefs.isSafe(ref)

/**
 * Pure, JVM-testable photo filesystem helpers used by [PhotoStore] and backup restore.
 *
 * All path resolution validates the ref and checks canonical containment inside the photos
 * directory, all imports are stream-bounded to [MAX_IMPORT_BYTES], and orphan cleanup keeps a
 * grace window so a freshly captured/copied file still held by an unsaved form is never deleted.
 */
object PhotoFiles {
    const val MAX_IMPORT_BYTES: Long = 64L * 1024 * 1024
    const val ORPHAN_GRACE_MILLIS: Long = 24L * 60 * 60 * 1000
    const val COPY_BUFFER_SIZE: Int = 64 * 1024

    /** Resolves a safe ref to a canonical child of [photosDir], or null when unsafe/escaping. */
    fun resolveFile(photosDir: File, ref: String): File? {
        if (!PhotoRefs.isSafe(ref)) return null
        return try {
            val dir = photosDir.canonicalFile
            val candidate = File(dir, ref).canonicalFile
            if (candidate.parentFile == dir && candidate.name == ref) candidate else null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Copies [source] into [target], refusing more than [maxBytes] bytes. On overflow or I/O error
     * the partial [target] is deleted and false is returned. Caller owns closing [source].
     */
    fun copyBounded(source: InputStream, target: File, maxBytes: Long = MAX_IMPORT_BYTES): Boolean {
        if (maxBytes < 0) return false
        return try {
            target.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
            target.outputStream().use { sink ->
                val buffer = ByteArray(COPY_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val read = source.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    total += read
                    if (total > maxBytes) {
                        throw java.io.IOException("Photo exceeds the import size limit")
                    }
                    sink.write(buffer, 0, read)
                }
            }
            true
        } catch (_: Throwable) {
            runCatching { if (target.exists()) target.delete() }
            false
        }
    }

    /** Set of every photo ref referenced by assets or service entries in [ledger]. */
    fun referencedRefs(ledger: Ledger): Set<String> = buildSet {
        ledger.assets.forEach { asset -> addAll(asset.photoRefs) }
        ledger.entries.forEach { entry -> entry.receiptPhotoRef?.let(::add) }
    }

    /** True when [file] is an unreferenced regular photo older than the grace window. */
    fun isOrphanCandidate(
        file: File,
        referenced: Set<String>,
        nowMillis: Long,
        graceMillis: Long = ORPHAN_GRACE_MILLIS,
    ): Boolean {
        if (!file.isFile) return false
        if (!PhotoRefs.isSafe(file.name)) return false
        if (file.name in referenced) return false
        return file.lastModified() <= nowMillis - graceMillis
    }
}
