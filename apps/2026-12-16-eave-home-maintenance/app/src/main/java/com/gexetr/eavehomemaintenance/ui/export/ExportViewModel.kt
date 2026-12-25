package com.gexetr.eavehomemaintenance.ui.export

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.BackupCodec
import com.gexetr.eavehomemaintenance.domain.Csv
import com.gexetr.eavehomemaintenance.domain.ImportParser
import com.gexetr.eavehomemaintenance.domain.ImportResult
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.PdfExportService
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import java.io.File
import java.io.Reader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-shot outcomes the export screen reports through a snackbar or a dialog. */
sealed interface ExportEvent {
    data object PdfSaved : ExportEvent
    data object CsvSaved : ExportEvent
    data class BackupSaved(val photos: Int, val warnings: Int) : ExportEvent
    data class BackupRestored(
        val assets: Int,
        val entries: Int,
        val photos: Int,
        val warnings: Int,
    ) : ExportEvent
    data object ErrorRead : ExportEvent
    data object ErrorWrite : ExportEvent
    data object ErrorShare : ExportEvent
    data object ExportDenied : ExportEvent
    data class Imported(
        val assets: Int,
        val entries: Int,
        val skipped: Int,
        val warnings: Int,
    ) : ExportEvent
}

/** Validated backup waiting for the user's confirmation before anything is applied. */
data class PendingRestore(
    val ledger: Ledger,
    val photos: List<com.gexetr.eavehomemaintenance.data.RestoredPhoto>,
    val issues: List<com.gexetr.eavehomemaintenance.data.ArchiveIssue>,
) {
    val photoCount: Int get() = photos.size
}

/**
 * The entitlement boundary for the paid PDF and CSV exports. [ExportViewModel] routes every export
 * through it so a locked install refuses before any file or share artifact is written; import,
 * backup and restore never call it.
 */
internal class ExportAccessGate(private val isEntitled: () -> Boolean) {
    fun isAllowed(): Boolean = isEntitled()

    fun attempt(onDenied: () -> Unit, write: () -> Unit): Boolean {
        if (!isEntitled()) {
            onDenied()
            return false
        }
        write()
        return true
    }
}

/**
 * State holder for export, import and backup.
 *
 * The ledger on disk is the source of truth: every operation reloads it before writing, and every
 * mutation saves atomically through [LedgerRepository] before updating [ledger]. PDF and CSV
 * generation delegate to [PdfExportService] and [Csv]; import and restore delegate to
 * [ImportParser] and [BackupArchive]. This class only moves files through Android's content
 * resolver and reports results.
 *
 * Backups are full ZIP archives (ledger + photos); legacy plain-JSON backups are still accepted by
 * [BackupArchive]. Restore runs a complete preflight before touching local state, then writes
 * photos and merges the ledger in one atomic update. Entitlement is never restored from a backup,
 * and the reminder scheduler refuses to schedule while locked.
 *
 * PDF and CSV export are unlocked-only; import and backup/restore stay available on the free tier
 * so a user can always get their records in and out of the device.
 */
class ExportViewModel(
    context: Context,
    private val ledgerStore: LedgerRepository,
    private val reminderScheduler: ReminderSchedulerService,
    private val pdfExportService: PdfExportService,
    private val photos: PhotoRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val isEntitled: () -> Boolean = { false },
) : ViewModel() {

    private val appContext: Context = context.applicationContext ?: context
    private val archive = com.gexetr.eavehomemaintenance.data.BackupArchive()
    private val exportGate = ExportAccessGate(isEntitled)

    private val _ledger = MutableStateFlow(Ledger())
    val ledger: StateFlow<Ledger> = _ledger.asStateFlow()

    private val _working = MutableStateFlow(false)
    val working: StateFlow<Boolean> = _working.asStateFlow()

    private val _event = MutableStateFlow<ExportEvent?>(null)
    val event: StateFlow<ExportEvent?> = _event.asStateFlow()

    private val _pendingImport = MutableStateFlow<ImportResult?>(null)
    val pendingImport: StateFlow<ImportResult?> = _pendingImport.asStateFlow()

    private val _nothingImported = MutableStateFlow<ImportResult?>(null)
    val nothingImported: StateFlow<ImportResult?> = _nothingImported.asStateFlow()

    private val _pendingRestore = MutableStateFlow<PendingRestore?>(null)
    val pendingRestore: StateFlow<PendingRestore?> = _pendingRestore.asStateFlow()

    private val _restoreFailure = MutableStateFlow<List<com.gexetr.eavehomemaintenance.data.ArchiveIssue>?>(null)
    val restoreFailure: StateFlow<List<com.gexetr.eavehomemaintenance.data.ArchiveIssue>?> =
        _restoreFailure.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            val loaded = attempt { withContext(ioDispatcher) { ledgerStore.load() } }
            loaded.onSuccess { _ledger.value = it }
        }
    }

    /** Writes the service history PDF to [uri] from a document picker. */
    fun savePdf(uri: Uri) {
        exportGate.attempt(
            onDenied = { _event.value = ExportEvent.ExportDenied },
            write = {
                viewModelScope.launch {
                    _working.value = true
                    val result = attempt {
                        withContext(ioDispatcher) {
                            val pdf = writeLocalizedPdf(ledgerStore.load())
                            try {
                                val stream = appContext.contentResolver.openOutputStream(uri)
                                    ?: throw IllegalStateException()
                                stream.use { output ->
                                    pdf.inputStream().use { input -> input.copyTo(output) }
                                }
                            } finally {
                                runCatching { pdf.delete() }
                            }
                        }
                    }
                    _working.value = false
                    _event.value = if (result.isSuccess) ExportEvent.PdfSaved else ExportEvent.ErrorWrite
                }
            },
        )
    }

    /** Writes the assets-and-history CSV to [uri] from a document picker. */
    fun saveCsv(uri: Uri) {
        exportGate.attempt(
            onDenied = { _event.value = ExportEvent.ExportDenied },
            write = {
                viewModelScope.launch {
                    _working.value = true
                    val result = attempt {
                        withContext(ioDispatcher) {
                            val ledger = ledgerStore.load()
                            val csv = Csv.export(ledger, homeId = null, includeBom = true)
                            val stream = appContext.contentResolver.openOutputStream(uri)
                                ?: throw IllegalStateException()
                            stream.bufferedWriter(Charsets.UTF_8).use { writer -> writer.write(csv) }
                        }
                    }
                    _working.value = false
                    _event.value = if (result.isSuccess) ExportEvent.CsvSaved else ExportEvent.ErrorWrite
                }
            },
        )
    }

    /** Writes the full ZIP backup (ledger + photos) to [uri] from a document picker. */
    fun saveBackup(uri: Uri) {
        viewModelScope.launch {
            _working.value = true
            val result = attempt {
                withContext(ioDispatcher) {
                    val ledger = ledgerStore.load()
                    val stream = appContext.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException()
                    stream.use { output ->
                        archive.write(
                            ledger = ledger,
                            photoLookup = { ref -> photos.fileFor(ref) },
                            output = output,
                        )
                    }
                }
            }
            _working.value = false
            _event.value = result.fold(
                onSuccess = {
                    ExportEvent.BackupSaved(
                        photos = it.photoCount,
                        warnings = it.issues.size,
                    )
                },
                onFailure = { ExportEvent.ErrorWrite },
            )
        }
    }

    /** Creates a localized PDF in the provider-visible cache directory for sharing; null on failure. */
    suspend fun pdfForShare(): File? {
        if (!exportGate.isAllowed()) {
            _event.value = ExportEvent.ExportDenied
            return null
        }
        _working.value = true
        return try {
            withContext(ioDispatcher) {
                writeLocalizedPdf(ledgerStore.load())
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _event.value = ExportEvent.ErrorWrite
            null
        } finally {
            _working.value = false
        }
    }

    /** Creates a CSV in the provider-visible cache directory for sharing; null on failure. */
    suspend fun csvForShare(): File? {
        if (!exportGate.isAllowed()) {
            _event.value = ExportEvent.ExportDenied
            return null
        }
        _working.value = true
        return try {
            withContext(ioDispatcher) {
                val directory = File(appContext.cacheDir, EXPORT_DIRECTORY)
                if (!directory.exists()) directory.mkdirs()
                val ledger = ledgerStore.load()
                val file = File(directory, SHARE_CSV_NAME)
                file.writeBytes(Csv.export(ledger, homeId = null, includeBom = true).toByteArray(Charsets.UTF_8))
                file
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _event.value = ExportEvent.ErrorWrite
            null
        } finally {
            _working.value = false
        }
    }

    private fun writeLocalizedPdf(ledger: Ledger): File {
        val strings = LocalizedPdfStrings.fromContext(appContext)
        val raw = pdfExportService.write(ledger, homeId = null, strings = strings)
        val base = appContext.getString(R.string.export_pdf_filename).ifBlank { "eave-service-history" }
        val target = File(raw.parentFile, "$base-${raw.nameWithoutExtension.substringAfterLast('-', "export")}.pdf")
        return if (raw.renameTo(target)) target else raw
    }

    /** Reads a CSV file chosen through the document picker and asks for confirmation to import. */
    fun readImportCsv(uri: Uri) {
        viewModelScope.launch {
            _working.value = true
            val result = attempt {
                withContext(ioDispatcher) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException()
                    stream.bufferedReader(Charsets.UTF_8).use { reader ->
                        readBounded(reader, ImportParser.MAX_TEXT_CHARS + 1)
                    }
                }
            }
            _working.value = false
            result.fold(
                onSuccess = { text ->
                    handleImport(
                        ImportParser.parseCsv(
                            text = text,
                            homeLabel = appContext.getString(R.string.export_import_home_csv),
                        ),
                    )
                },
                onFailure = { _event.value = ExportEvent.ErrorRead },
            )
        }
    }

    /** Parses pasted lines and asks for confirmation to import. */
    fun parsePastedText(text: String) {
        val result = ImportParser.parsePastedText(
            text = text,
            homeLabel = appContext.getString(R.string.export_import_home_text),
        )
        handleImport(result)
    }

    private fun readBounded(reader: Reader, maxChars: Int): String {
        val builder = StringBuilder()
        val buffer = CharArray(16 * 1024)
        while (builder.length < maxChars) {
            val remaining = maxChars - builder.length
            val read = reader.read(buffer, 0, minOf(buffer.size, remaining))
            if (read < 0) break
            builder.append(buffer, 0, read)
        }
        return builder.toString()
    }

    private fun handleImport(result: ImportResult) {
        if (result.home == null || result.assets.isEmpty()) {
            _nothingImported.value = result
        } else {
            _pendingImport.value = result
        }
    }

    /** Appends the confirmed import as a new home with its assets and entries (atomic). */
    fun confirmImport() {
        val result = _pendingImport.value ?: return
        _pendingImport.value = null
        val home = result.home ?: return
        if (result.assets.isEmpty()) return
        viewModelScope.launch {
            _working.value = true
            val saveResult = attempt {
                withContext(ioDispatcher) {
                    val updated = ledgerStore.update { current ->
                        current.copy(
                            homes = current.homes + home,
                            assets = current.assets + result.assets,
                            entries = current.entries + result.entries,
                        )
                    }
                    runCatching { reminderScheduler.sync(updated) }
                    updated
                }
            }
            _working.value = false
            saveResult.fold(
                onSuccess = { updated ->
                    _ledger.value = updated
                    _event.value = ExportEvent.Imported(
                        assets = result.assets.size,
                        entries = result.entries.size,
                        skipped = result.skipped,
                        warnings = result.warnings.size,
                    )
                },
                onFailure = { _event.value = ExportEvent.ErrorWrite },
            )
        }
    }

    fun dismissImport() {
        _pendingImport.value = null
    }

    fun dismissNothingImported() {
        _nothingImported.value = null
    }

    /**
     * Reads a backup ZIP (or legacy JSON) and asks for confirmation before merging. Nothing on
     * disk is modified until [confirmRestore] succeeds.
     */
    fun readRestore(uri: Uri) {
        viewModelScope.launch {
            _working.value = true
            val read = attempt {
                withContext(ioDispatcher) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException()
                    stream.use { archive.restore(it) }
                }
            }
            _working.value = false
            read.fold(
                onSuccess = { result ->
                    when (result) {
                        is com.gexetr.eavehomemaintenance.data.BackupRestoreResult.Success -> {
                            _restoreFailure.value = null
                            _pendingRestore.value = PendingRestore(
                                ledger = result.ledger,
                                photos = result.photos,
                                issues = result.issues,
                            )
                        }
                        is com.gexetr.eavehomemaintenance.data.BackupRestoreResult.Failure -> {
                            _restoreFailure.value = result.issues
                        }
                    }
                },
                onFailure = { _event.value = ExportEvent.ErrorRead },
            )
        }
    }

    /**
     * Applies the confirmed restore: writes photos by ref, then merges the incoming ledger into the
     * local one atomically (records with the same id are updated from the backup, nothing local is
     * deleted). Reminders are synced only when the paid entitlement is active.
     */
    fun confirmRestore() {
        val pending = _pendingRestore.value ?: return
        _pendingRestore.value = null
        viewModelScope.launch {
            _working.value = true
            val saveResult = attempt {
                withContext(ioDispatcher) {
                    var photoFailures = 0
                    for (photo in pending.photos) {
                        if (!photos.importBytes(photo.ref, photo.bytes)) photoFailures += 1
                    }
                    val merged = ledgerStore.update { current ->
                        BackupCodec.mergeResult(current, pending.ledger).ledger
                    }
                    runCatching { reminderScheduler.sync(merged) }
                    merged to photoFailures
                }
            }
            _working.value = false
            saveResult.fold(
                onSuccess = { (merged, photoFailures) ->
                    _ledger.value = merged
                    _event.value = ExportEvent.BackupRestored(
                        assets = pending.ledger.assets.size,
                        entries = pending.ledger.entries.size,
                        photos = pending.photoCount - photoFailures,
                        warnings = pending.issues.size + photoFailures,
                    )
                },
                onFailure = { _event.value = ExportEvent.ErrorWrite },
            )
        }
    }

    fun dismissRestore() {
        _pendingRestore.value = null
    }

    fun dismissRestoreFailure() {
        _restoreFailure.value = null
    }

    fun reportShareError() {
        _event.value = ExportEvent.ErrorShare
    }

    fun clearEvent() {
        _event.value = null
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    companion object {
        private const val EXPORT_DIRECTORY: String = "exports"
        const val SHARE_PDF_NAME: String = "eave-service-history.pdf"
        const val SHARE_CSV_NAME: String = "eave-service-history.csv"
        const val BACKUP_FILE_NAME: String = "eave-home-backup.zip"

        fun factory(
            context: Context,
            ledger: LedgerRepository,
            reminders: ReminderSchedulerService,
            pdf: PdfExportService,
            photos: PhotoRepository,
            isEntitled: () -> Boolean = { false },
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ExportViewModel(
                    context = context,
                    ledgerStore = ledger,
                    reminderScheduler = reminders,
                    pdfExportService = pdf,
                    photos = photos,
                    isEntitled = isEntitled,
                ) as T
        }
    }
}
