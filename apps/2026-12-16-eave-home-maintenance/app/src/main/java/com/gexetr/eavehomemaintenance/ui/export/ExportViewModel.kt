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
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import java.io.File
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
    data object BackupSaved : ExportEvent
    data object BackupRestored : ExportEvent
    data object BackupInvalid : ExportEvent
    data object ErrorRead : ExportEvent
    data object ErrorWrite : ExportEvent
    data object ErrorShare : ExportEvent
    data class Imported(val assets: Int, val entries: Int, val skipped: Int) : ExportEvent
}

/**
 * State holder for export, import and backup.
 *
 * The ledger on disk is the source of truth: every operation reloads it before writing, and every
 * mutation saves atomically through [LedgerStore] before updating [ledger]. PDF and CSV generation
 * delegate entirely to [PdfExporter] and [Csv]; import and restore delegate to [ImportParser] and
 * [BackupCodec]. This class only moves files through Android's content resolver and reports results.
 *
 * Export is unlocked-only for PDF and CSV; import and backup/restore stay available on the free tier
 * so a user can always get their records in and out of the device.
 */
class ExportViewModel(
    context: Context,
    private val ledgerStore: LedgerRepository,
    private val reminderScheduler: ReminderSchedulerService,
    private val pdfExportService: PdfExportService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val appContext: Context = context.applicationContext ?: context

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

    private val _pendingRestore = MutableStateFlow<Ledger?>(null)
    val pendingRestore: StateFlow<Ledger?> = _pendingRestore.asStateFlow()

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
        viewModelScope.launch {
            _working.value = true
            val result = attempt {
                withContext(ioDispatcher) {
                    val ledger = ledgerStore.load()
                    val file = pdfExportService.write(ledger)
                    val stream = appContext.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException()
                    stream.use { output ->
                        file.inputStream().use { input -> input.copyTo(output) }
                    }
                    file.delete()
                }
            }
            _working.value = false
            _event.value = if (result.isSuccess) ExportEvent.PdfSaved else ExportEvent.ErrorWrite
        }
    }

    /** Writes the assets-and-history CSV to [uri] from a document picker. */
    fun saveCsv(uri: Uri) {
        viewModelScope.launch {
            _working.value = true
            val result = attempt {
                withContext(ioDispatcher) {
                    val ledger = ledgerStore.load()
                    val csv = Csv.export(ledger)
                    val stream = appContext.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException()
                    stream.bufferedWriter(Charsets.UTF_8).use { writer -> writer.write(csv) }
                }
            }
            _working.value = false
            _event.value = if (result.isSuccess) ExportEvent.CsvSaved else ExportEvent.ErrorWrite
        }
    }

    /** Writes the JSON backup to [uri] from a document picker. */
    fun saveBackup(uri: Uri) {
        viewModelScope.launch {
            _working.value = true
            val result = attempt {
                withContext(ioDispatcher) {
                    val ledger = ledgerStore.load()
                    val text = BackupCodec.encode(ledger)
                    val stream = appContext.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException()
                    stream.bufferedWriter(Charsets.UTF_8).use { writer -> writer.write(text) }
                }
            }
            _working.value = false
            _event.value = if (result.isSuccess) ExportEvent.BackupSaved else ExportEvent.ErrorWrite
        }
    }

    /** Creates a PDF in the provider-visible cache directory for sharing; null on failure. */
    suspend fun pdfForShare(): File? {
        _working.value = true
        return try {
            withContext(ioDispatcher) {
                val ledger = ledgerStore.load()
                pdfExportService.write(ledger)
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
        _working.value = true
        return try {
            withContext(ioDispatcher) {
                val directory = File(appContext.cacheDir, EXPORT_DIRECTORY)
                if (!directory.exists()) directory.mkdirs()
                val ledger = ledgerStore.load()
                val file = File(directory, SHARE_CSV_NAME)
                file.writeText(Csv.export(ledger), Charsets.UTF_8)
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

    /** Reads a CSV file chosen through the document picker and asks for confirmation to import. */
    fun readImportCsv(uri: Uri) {
        viewModelScope.launch {
            _working.value = true
            val result = attempt {
                withContext(ioDispatcher) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException()
                    stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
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

    private fun handleImport(result: ImportResult) {
        if (result.home == null || result.assets.isEmpty()) {
            _nothingImported.value = result
        } else {
            _pendingImport.value = result
        }
    }

    /** Appends the confirmed import as a new home with its assets and entries. */
    fun confirmImport() {
        val result = _pendingImport.value ?: return
        _pendingImport.value = null
        val home = result.home ?: return
        if (result.assets.isEmpty()) return
        viewModelScope.launch {
            _working.value = true
            val saveResult = attempt {
                withContext(ioDispatcher) {
                    val current = ledgerStore.load()
                    val updated = current.copy(
                        homes = current.homes + home,
                        assets = current.assets + result.assets,
                        entries = current.entries + result.entries,
                    )
                    ledgerStore.save(updated)
                    reminderScheduler.sync(updated)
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

    /** Reads a backup JSON file and asks for confirmation before merging. */
    fun readRestore(uri: Uri) {
        viewModelScope.launch {
            _working.value = true
            val read = attempt {
                withContext(ioDispatcher) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException()
                    stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
            }
            _working.value = false
            read.fold(
                onSuccess = { text ->
                    val incoming = BackupCodec.decode(text)
                    if (incoming == null) {
                        _event.value = ExportEvent.BackupInvalid
                    } else {
                        _pendingRestore.value = incoming
                    }
                },
                onFailure = { _event.value = ExportEvent.ErrorRead },
            )
        }
    }

    /** Merges the confirmed backup into the on-disk ledger and reschedules reminders. */
    fun confirmRestore() {
        val incoming = _pendingRestore.value ?: return
        _pendingRestore.value = null
        viewModelScope.launch {
            _working.value = true
            val saveResult = attempt {
                withContext(ioDispatcher) {
                    val current = ledgerStore.load()
                    val merged = BackupCodec.merge(current, incoming)
                    ledgerStore.save(merged)
                    reminderScheduler.sync(merged)
                    merged
                }
            }
            _working.value = false
            saveResult.fold(
                onSuccess = { merged ->
                    _ledger.value = merged
                    _event.value = ExportEvent.BackupRestored
                },
                onFailure = { _event.value = ExportEvent.ErrorWrite },
            )
        }
    }

    fun dismissRestore() {
        _pendingRestore.value = null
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
        const val BACKUP_FILE_NAME: String = "eave-home-backup.json"

        fun factory(
            context: Context,
            ledger: LedgerRepository,
            reminders: ReminderSchedulerService,
            pdf: PdfExportService,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ExportViewModel(context, ledger, reminders, pdf) as T
        }
    }
}
