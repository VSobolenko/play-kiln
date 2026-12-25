package com.gexetr.eavehomemaintenance.data

import com.gexetr.eavehomemaintenance.domain.BackupCodec
import com.gexetr.eavehomemaintenance.domain.DecodeResult
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.PhotoRefs
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Severity of an issue reported while writing or restoring a backup archive. */
enum class ArchiveIssueSeverity { ERROR, WARNING }

/** Typed archive/restore issue; UI translates these codes rather than displaying English prose. */
enum class ArchiveIssueCode {
    EMPTY_INPUT,
    INVALID_ZIP,
    MISSING_LEDGER,
    LEDGER_INVALID,
    FUTURE_VERSION,
    LEDGER_TOO_LARGE,
    UNSAFE_ENTRY_NAME,
    DUPLICATE_ENTRY,
    ENTRY_TOO_LARGE,
    ARCHIVE_TOO_LARGE,
    TOO_MANY_ENTRIES,
    UNSUPPORTED_ENTRY,
    PHOTO_MISSING,
    PHOTO_TOO_LARGE,
    UNREFERENCED_PHOTO,
    UNSAFE_PHOTO_REF,
    LEGACY_JSON,
}

/** One typed issue with an optional offending value/name (never localized prose). */
data class ArchiveIssue(
    val code: ArchiveIssueCode,
    val detail: String? = null,
    val severity: ArchiveIssueSeverity =
        if (code == ArchiveIssueCode.PHOTO_MISSING ||
            code == ArchiveIssueCode.UNSUPPORTED_ENTRY ||
            code == ArchiveIssueCode.UNREFERENCED_PHOTO ||
            code == ArchiveIssueCode.LEGACY_JSON
        ) {
            ArchiveIssueSeverity.WARNING
        } else {
            ArchiveIssueSeverity.ERROR
        },
)

/** Result of writing a backup archive. Missing/oversized photos are warnings, not fatal. */
data class BackupWriteResult(
    val photoCount: Int,
    val issues: List<ArchiveIssue> = emptyList(),
)

/** A photo extracted from a backup archive, ready to be written through PhotoRepository.importBytes. */
data class RestoredPhoto(
    val ref: String,
    val bytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean =
        other is RestoredPhoto && ref == other.ref && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = 31 * ref.hashCode() + bytes.contentHashCode()
}

/** Typed result of restoring a backup archive (or a legacy plain-JSON backup). */
sealed interface BackupRestoreResult {
    /**
     * Archive/ledger validated successfully. [photos] contains only photos referenced by [ledger]
     * and present in the archive; [issues] can still carry warnings (missing photos, unreferenced
     * entries, legacy JSON). The caller writes photos first and applies [ledger] only after
     * preflight succeeds — this class never mutates existing storage itself.
     */
    data class Success(
        val ledger: Ledger,
        val photos: List<RestoredPhoto>,
        val issues: List<ArchiveIssue> = emptyList(),
    ) : BackupRestoreResult

    /** Nothing should be applied; [issues] names the typed failure(s). */
    data class Failure(
        val issues: List<ArchiveIssue>,
    ) : BackupRestoreResult
}

/**
 * Full backup archive (X-01): a ZIP file containing:
 *
 * ```text
 * ledger.json          UTF-8 JSON at BackupCodec.SCHEMA_VERSION (schema v2)
 * photos/<ref>         raw bytes of every referenced asset/receipt photo, one entry per ref
 * ```
 *
 * Entitlement is never stored in or restored from a backup. Writes are streamed through
 * [ZipOutputStream] (no Base64, no all-in-memory bundle of the archive). Restore streams through
 * [ZipInputStream] with strict guards:
 * - entry names are validated against path traversal (`..`, absolute paths, backslashes, NUL);
 *   only `ledger.json` and `photos/<safe bare ref>` are extracted, other safe names are skipped
 *   with [ArchiveIssueCode.UNSUPPORTED_ENTRY];
 * - per-entry, ledger-JSON, total-uncompressed and entry-count caps prevent zip bombs;
 * - duplicate `ledger.json` / photo entries fail closed;
 * - the ledger is decoded with [BackupCodec.decodeResult], so v1 backups migrate in memory and a
 *   future schema version is reported as [ArchiveIssueCode.FUTURE_VERSION] without touching data;
 * - legacy plain-JSON backups (pre-archive format) are accepted and returned with a
 *   [ArchiveIssueCode.LEGACY_JSON] warning and no photos.
 *
 * The class never replaces the live ledger or writes into PhotoStore by itself: callers apply the
 * returned ledger and photo bytes after validation, keeping existing data safe on any failure.
 */
class BackupArchive(
    private val maxEntryBytes: Long = DEFAULT_MAX_ENTRY_BYTES,
    private val maxTotalBytes: Long = DEFAULT_MAX_TOTAL_BYTES,
    private val maxLedgerBytes: Long = DEFAULT_MAX_LEDGER_BYTES,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {

    /**
     * Writes [ledger] (as schema v2 JSON) and every referenced photo returned by [photoLookup]
     * into [output] as a ZIP stream. The caller's [output] is flushed but not closed.
     */
    fun write(
        ledger: Ledger,
        photoLookup: (String) -> File?,
        output: OutputStream,
    ): BackupWriteResult {
        val issues = mutableListOf<ArchiveIssue>()
        val referenced = referencedRefs(ledger)
        val zip = ZipOutputStream(output)
        val ledgerJson = BackupCodec.encode(ledger).toByteArray(StandardCharsets.UTF_8)
        zip.putNextEntry(ZipEntry(LEDGER_ENTRY))
        zip.write(ledgerJson)
        zip.closeEntry()

        var written = 0
        for (ref in referenced) {
            if (!PhotoRefs.isSafe(ref)) {
                issues += ArchiveIssue(ArchiveIssueCode.UNSAFE_PHOTO_REF, ref, ArchiveIssueSeverity.WARNING)
                continue
            }
            val file = photoLookup(ref)
            if (file == null || !file.isFile) {
                issues += ArchiveIssue(ArchiveIssueCode.PHOTO_MISSING, ref, ArchiveIssueSeverity.WARNING)
                continue
            }
            if (file.length() > maxEntryBytes) {
                issues += ArchiveIssue(ArchiveIssueCode.PHOTO_TOO_LARGE, ref, ArchiveIssueSeverity.WARNING)
                continue
            }
            val entry = ZipEntry("$PHOTOS_PREFIX$ref")
            zip.putNextEntry(entry)
            file.inputStream().use { input -> input.copyTo(zip) }
            zip.closeEntry()
            written += 1
        }
        zip.finish()
        zip.flush()
        return BackupWriteResult(photoCount = written, issues = issues)
    }

    /** File overload: creates [output]'s parent directory if needed and closes the file stream. */
    fun write(
        ledger: Ledger,
        photoLookup: (String) -> File?,
        output: File,
    ): BackupWriteResult {
        output.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
        return FileOutputStream(output).use { stream ->
            write(ledger, photoLookup, stream)
        }
    }

    /** Restores a backup from a file, closing the file stream afterwards. */
    fun restore(input: File): BackupRestoreResult =
        input.inputStream().use { stream -> restore(stream) }

    /**
     * Restores a backup from [input]. The stream is buffered and read but not closed. Accepts both
     * a ZIP archive and a legacy plain-JSON ledger backup.
     */
    fun restore(input: InputStream): BackupRestoreResult {
        val buffered = BufferedInputStream(input)
        return try {
            buffered.mark(2)
            val first = buffered.read()
            val second = buffered.read()
            buffered.reset()
            if (first < 0) {
                return BackupRestoreResult.Failure(
                    listOf(ArchiveIssue(ArchiveIssueCode.EMPTY_INPUT)),
                )
            }
            val isZip = first == 0x50 && second == 0x4B
            if (isZip) restoreZip(buffered) else restoreLegacyJson(buffered)
        } catch (failure: IOException) {
            BackupRestoreResult.Failure(
                listOf(ArchiveIssue(ArchiveIssueCode.INVALID_ZIP, failure.javaClass.simpleName)),
            )
        }
    }

    /** Convenience overload for small inputs and unit tests. */
    fun restore(bytes: ByteArray): BackupRestoreResult =
        restore(ByteArrayInputStream(bytes))

    private fun restoreZip(input: InputStream): BackupRestoreResult {
        val issues = mutableListOf<ArchiveIssue>()
        var ledgerBytes: ByteArray? = null
        val photoBytes = LinkedHashMap<String, ByteArray>()
        var entryCount = 0
        var totalBytes = 0L
        val zip = ZipInputStream(input)
        try {
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount += 1
                if (entryCount > maxEntries) {
                    return BackupRestoreResult.Failure(
                        issues + ArchiveIssue(ArchiveIssueCode.TOO_MANY_ENTRIES, entryCount.toString()),
                    )
                }
                val rawName = entry.name ?: ""
                val isDirectory = entry.isDirectory || rawName.endsWith("/")
                val candidateName = if (rawName.endsWith("/")) rawName.dropLast(1) else rawName
                if (!isSafeEntryName(candidateName)) {
                    return BackupRestoreResult.Failure(
                        issues + ArchiveIssue(ArchiveIssueCode.UNSAFE_ENTRY_NAME, rawName),
                    )
                }
                if (isDirectory) {
                    zip.closeEntry()
                    continue
                }
                val kind = when {
                    candidateName == LEDGER_ENTRY -> EntryKind.LEDGER
                    candidateName.startsWith(PHOTOS_PREFIX) -> {
                        val ref = candidateName.removePrefix(PHOTOS_PREFIX)
                        if (ref.isEmpty() || ref.contains('/') || !PhotoRefs.isSafe(ref)) {
                            return BackupRestoreResult.Failure(
                                issues + ArchiveIssue(ArchiveIssueCode.UNSAFE_ENTRY_NAME, rawName),
                            )
                        }
                        EntryKind.PHOTO
                    }
                    else -> EntryKind.OTHER
                }
                val entryLimit = if (kind == EntryKind.LEDGER) maxLedgerBytes else maxEntryBytes
                val bytes = try {
                    readBoundedEntry(zip, entryLimit, totalBytes)
                } catch (_: EntryTooLargeException) {
                    return BackupRestoreResult.Failure(
                        issues + ArchiveIssue(ArchiveIssueCode.ENTRY_TOO_LARGE, rawName),
                    )
                } catch (_: ArchiveTooLargeException) {
                    return BackupRestoreResult.Failure(
                        issues + ArchiveIssue(ArchiveIssueCode.ARCHIVE_TOO_LARGE, rawName),
                    )
                }
                totalBytes += bytes.size
                when (kind) {
                    EntryKind.LEDGER -> {
                        if (ledgerBytes != null) {
                            return BackupRestoreResult.Failure(
                                issues + ArchiveIssue(ArchiveIssueCode.DUPLICATE_ENTRY, rawName),
                            )
                        }
                        ledgerBytes = bytes
                    }
                    EntryKind.PHOTO -> {
                        val ref = candidateName.removePrefix(PHOTOS_PREFIX)
                        if (photoBytes.containsKey(ref)) {
                            return BackupRestoreResult.Failure(
                                issues + ArchiveIssue(ArchiveIssueCode.DUPLICATE_ENTRY, rawName),
                            )
                        }
                        photoBytes[ref] = bytes
                    }
                    EntryKind.OTHER -> {
                        issues += ArchiveIssue(
                            ArchiveIssueCode.UNSUPPORTED_ENTRY,
                            rawName,
                            ArchiveIssueSeverity.WARNING,
                        )
                    }
                }
                zip.closeEntry()
            }
        } catch (_: ZipException) {
            return BackupRestoreResult.Failure(
                issues + ArchiveIssue(ArchiveIssueCode.INVALID_ZIP),
            )
        } catch (failure: IOException) {
            return BackupRestoreResult.Failure(
                issues + ArchiveIssue(ArchiveIssueCode.INVALID_ZIP, failure.javaClass.simpleName),
            )
        }

        // A stream with ZIP magic that yields zero entries is a malformed/truncated archive, not
        // an archive that merely lacks ledger.json.
        if (entryCount == 0) {
            return BackupRestoreResult.Failure(
                listOf(ArchiveIssue(ArchiveIssueCode.INVALID_ZIP)),
            )
        }
        val encodedLedger = ledgerBytes
            ?: return BackupRestoreResult.Failure(
                issues + ArchiveIssue(ArchiveIssueCode.MISSING_LEDGER),
            )
        val decoded = BackupCodec.decodeResult(encodedLedger.toString(StandardCharsets.UTF_8))
        val ledger = when (decoded) {
            is DecodeResult.Success -> decoded.ledger
            is DecodeResult.FutureVersion -> return BackupRestoreResult.Failure(
                issues + ArchiveIssue(ArchiveIssueCode.FUTURE_VERSION, decoded.version.toString()),
            )
            is DecodeResult.Invalid -> return BackupRestoreResult.Failure(
                issues + ArchiveIssue(ArchiveIssueCode.LEDGER_INVALID, decoded.reason.name),
            )
        }

        val referenced = referencedRefs(ledger).toSet()
        val restoredPhotos = mutableListOf<RestoredPhoto>()
        for (ref in referenced) {
            val bytes = photoBytes[ref]
            if (bytes == null) {
                issues += ArchiveIssue(
                    ArchiveIssueCode.PHOTO_MISSING,
                    ref,
                    ArchiveIssueSeverity.WARNING,
                )
            } else {
                restoredPhotos += RestoredPhoto(ref, bytes)
            }
        }
        for (ref in photoBytes.keys) {
            if (ref !in referenced) {
                issues += ArchiveIssue(
                    ArchiveIssueCode.UNREFERENCED_PHOTO,
                    ref,
                    ArchiveIssueSeverity.WARNING,
                )
            }
        }
        return BackupRestoreResult.Success(ledger, restoredPhotos, issues)
    }

    private fun restoreLegacyJson(input: InputStream): BackupRestoreResult {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(16 * 1024)
        while (true) {
            val read = try {
                input.read(chunk)
            } catch (failure: IOException) {
                return BackupRestoreResult.Failure(
                    listOf(ArchiveIssue(ArchiveIssueCode.INVALID_ZIP, failure.javaClass.simpleName)),
                )
            }
            if (read < 0) break
            if (buffer.size().toLong() + read > maxLedgerBytes) {
                return BackupRestoreResult.Failure(
                    listOf(ArchiveIssue(ArchiveIssueCode.LEDGER_TOO_LARGE)),
                )
            }
            buffer.write(chunk, 0, read)
        }
        val text = buffer.toString(StandardCharsets.UTF_8.name()).removePrefix("\uFEFF")
        return when (val decoded = BackupCodec.decodeResult(text)) {
            is DecodeResult.Success -> BackupRestoreResult.Success(
                ledger = decoded.ledger,
                photos = emptyList(),
                issues = listOf(
                    ArchiveIssue(ArchiveIssueCode.LEGACY_JSON, null, ArchiveIssueSeverity.WARNING),
                ),
            )
            is DecodeResult.FutureVersion -> BackupRestoreResult.Failure(
                listOf(ArchiveIssue(ArchiveIssueCode.FUTURE_VERSION, decoded.version.toString())),
            )
            is DecodeResult.Invalid -> BackupRestoreResult.Failure(
                listOf(ArchiveIssue(ArchiveIssueCode.LEDGER_INVALID, decoded.reason.name)),
            )
        }
    }

    private fun readBoundedEntry(
        input: InputStream,
        entryLimit: Long,
        totalBefore: Long,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val chunk = ByteArray(16 * 1024)
        while (true) {
            val read = input.read(chunk)
            if (read < 0) break
            val nextEntrySize = out.size().toLong() + read
            if (nextEntrySize > entryLimit) throw EntryTooLargeException()
            if (totalBefore + nextEntrySize > maxTotalBytes) throw ArchiveTooLargeException()
            out.write(chunk, 0, read)
        }
        return out.toByteArray()
    }

    private fun referencedRefs(ledger: Ledger): List<String> {
        val refs = LinkedHashSet<String>()
        for (asset in ledger.assets) {
            for (ref in asset.photoRefs) {
                val trimmed = ref.trim()
                if (trimmed.isNotEmpty()) refs += trimmed
            }
        }
        for (entry in ledger.entries) {
            val ref = entry.receiptPhotoRef?.trim().orEmpty()
            if (ref.isNotEmpty()) refs += ref
        }
        return refs.toList()
    }

    private fun isSafeEntryName(name: String): Boolean {
        if (name.isEmpty()) return false
        if (name.startsWith("/") || name.contains('\\') || name.contains('\u0000')) return false
        val parts = name.split('/')
        return parts.none { it.isEmpty() || it == "." || it == ".." }
    }

    private enum class EntryKind { LEDGER, PHOTO, OTHER }

    private class EntryTooLargeException : Exception()
    private class ArchiveTooLargeException : Exception()

    companion object {
        const val LEDGER_ENTRY: String = "ledger.json"
        const val PHOTOS_PREFIX: String = "photos/"

        const val DEFAULT_MAX_ENTRY_BYTES: Long = 64L * 1024L * 1024L
        const val DEFAULT_MAX_TOTAL_BYTES: Long = 256L * 1024L * 1024L
        const val DEFAULT_MAX_LEDGER_BYTES: Long = 10L * 1024L * 1024L
        const val DEFAULT_MAX_ENTRIES: Int = 10_000
    }
}
