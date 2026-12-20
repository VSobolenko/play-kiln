package com.gexetr.barstock.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.domain.settings.SettingsStore
import com.gexetr.barstock.domain.settings.ThemeMode
import com.gexetr.barstock.domain.repo.NotebookCounts
import com.gexetr.barstock.domain.repo.RestoreRefusal
import com.gexetr.barstock.domain.repo.RestoreResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.backup.BackupDecodeResult
import com.gexetr.barstock.domain.backup.NotebookBackup
import com.gexetr.barstock.domain.backup.NotebookSnapshot
import com.gexetr.barstock.domain.model.ProFeature
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.RefusalReason
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The settings screen's state holder.
 *
 * The preferences are not mirrored here: the DataStore is the single source of truth, so this class
 * forwards the store's flow and the operator's writes. A private `MutableStateFlow` copy of a setting
 * is a second truth that drifts from the file the moment two writers disagree.
 *
 * ## The notebook state is the exception, and it is not a mirror
 *
 * A backup is a sequence of side effects — read thirteen tables, encode them, write a stream the
 * system picker handed back, decode a file, replace the notebook — and none of it is a preference.
 * [BackupUiState] therefore holds the only things a recomposition must survive: whether an operation
 * is running, what the last outcome was, and the candidate notebook awaiting confirmation. The
 * candidate is held in memory deliberately: re-reading the file after the operator confirmed it could
 * fail where the first read succeeded, and the dialog would then describe a file that is no longer
 * the one about to be written.
 *
 * ## Why the bytes are handled here and not in the composition
 *
 * Only a composable can register an activity result, so the pickers are launched from the screen. The
 * streams are read and written here, so every message the screen shows is a state this class set
 * *after* the operation returned. There is no path where a success sentence exists before the write
 * did (`FR-EXP-005`, annex A §A.6: `lastExportedAtUtc` moves only on a closed stream).
 */
class SettingsViewModel(private val container: AppContainer, private val settingsStore: SettingsStore, private val contentResolver: ContentResolver, private val io: CoroutineDispatcher = Dispatchers.IO) : ViewModel() {

    private val notebooks = container.notebookRepository

    val state: StateFlow<AppSettings> = container.settingsStore.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = AppSettings(),
    )

    private val mutableBackup = MutableStateFlow(BackupUiState())

    /**
     * The export date is taken from the store rather than copied into a field: it is written only
     * after a stream closed, so the row that prints it can never be the first thing to claim a
     * backup exists. A restore never writes it (`FR-EXP-008`).
     */
    val backup: StateFlow<BackupUiState> =
        combine(container.settingsStore.settings, mutableBackup) { settings, backup ->
            backup.copy(lastExportedAtUtc = settings.backup.lastExportedAtUtc)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = BackupUiState(),
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.settingsStore.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { container.settingsStore.setDynamicColor(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsStore.setHapticsEnabled(enabled) }
    }

    // ------------------------------------------------------------------------------ backup / restore

    /**
     * Asks the policy before the destination picker opens, so a free shop never chooses a file it is
     * not allowed to write. [onGranted] runs on a grant only, on the main dispatcher, and is the
     * screen's own launcher call.
     */
    fun requestBackup(onGranted: () -> Unit) {
        if (mutableBackup.value.busy != null) return
        viewModelScope.launch {
            if (!ensurePro(ProFeature.NOTEBOOK_BACKUP)) return@launch
            mutableBackup.update { it.copy(notice = null) }
            onGranted()
        }
    }

    /**
     * Restore asks the same gate but honours its one exception (`DEC-report-07`): a notebook is
     * restorable at `UNKNOWN_OFFLINE`, because a rescue that waits on a network answer would strand
     * data the shop may already have paid for. `FREE` still sees the purchase sheet.
     */
    fun requestRestore(onGranted: () -> Unit) {
        if (mutableBackup.value.busy != null) return
        viewModelScope.launch {
            if (!ensurePro(ProFeature.NOTEBOOK_BACKUP, allowOfflineUnknown = true)) return@launch
            mutableBackup.update { it.copy(notice = null) }
            onGranted()
        }
    }

    /**
     * Writes the notebook to [uri], or reports why it could not.
     *
     * The export date is advanced only after the stream closed without throwing: a cancelled picker
     * never reaches this method at all, and a provider that dies mid-write leaves the previous date
     * exactly where it was. The notice is produced from the write's own result, so "backed up" is
     * never said before the file exists.
     */
    fun writeBackup(uri: Uri) {
        if (mutableBackup.value.busy != null) return
        mutableBackup.update { it.copy(busy = BackupBusy.EXPORTING, notice = null) }
        viewModelScope.launch {
            val written = catchingIo {
                withContext(io) {
                    val snapshot = notebooks.exportSnapshot()
                    val bytes = NotebookBackup.encode(snapshot).toByteArray(Charsets.UTF_8)
                    // The format's own self-check: a document of zero bytes cannot be restored, so it
                    // must not be offered as a backup even if the provider accepted the write.
                    check(bytes.isNotEmpty()) { "an empty document is not a notebook backup" }
                    val stream = contentResolver.openOutputStream(uri, "wt")
                        ?: error("the document provider returned no write target")
                    stream.use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                    NotebookCounts.of(snapshot)
                }
            }
            mutableBackup.update { current ->
                current.copy(
                    busy = null,
                    notice = written.fold(
                        onSuccess = { counts ->
                            if (counts.total == 0) {
                                BackupNotice.NothingToExport
                            } else {
                                BackupNotice.Exported(counts)
                            }
                        },
                        onFailure = { BackupNotice.ExportFailed },
                    ),
                )
            }
            // A bookmark that failed to save is not a failed backup — the file is already on the
            // card — so it is not reported as one. The consequence is visible instead: the row falls
            // back to "Never", which is exactly what the shop should see if the app cannot say when.
            if (written.isSuccess) {
                catchingIo {
                    container.settingsStore.recordBackupExported(
                        exportedAtUtc = System.currentTimeMillis(),
                        schemaVersion = NotebookBackup.SCHEMA_VERSION,
                    )
                }
            }
        }
    }

    /**
     * Reads [uri] into a validated candidate and asks the screen to confirm it.
     *
     * Nothing is written in this phase: a refusal here leaves the live notebook touched by no code
     * path, and the confirmation is what decides whether the destructive half runs at all.
     */
    fun readBackup(uri: Uri) {
        if (mutableBackup.value.busy != null) return
        mutableBackup.update { it.copy(busy = BackupBusy.READING, notice = null, pendingRestore = null) }
        viewModelScope.launch {
            val text = catchingIo { withContext(io) { readDocumentText(uri) } }
            val content = text.getOrNull()
            if (content == null) {
                mutableBackup.update {
                    it.copy(
                        busy = null,
                        notice = if (text.exceptionOrNull() is BackupTooLarge) {
                            BackupNotice.FileTooLarge
                        } else {
                            BackupNotice.FileUnreadable
                        },
                    )
                }
                return@launch
            }

            // Decoding validates the whole candidate, so an `Ok` is the only value that can become a
            // pending restore. A malformed file is refused here, before a transaction is ever opened.
            val decoded = withContext(io) { NotebookBackup.decodeOrNull(content) }
            when (decoded) {
                is BackupDecodeResult.Ok -> {
                    val live = catchingIo { notebooks.liveCounts() }.getOrDefault(NotebookCounts())
                    mutableBackup.update {
                        it.copy(
                            busy = null,
                            liveCounts = live,
                            pendingRestore = PendingRestore(
                                snapshot = decoded.snapshot,
                                counts = NotebookCounts.of(decoded.snapshot),
                                exportedAtEpochMillis = decoded.snapshot.exportedAtEpochMillis,
                            ),
                        )
                    }
                }
                else -> mutableBackup.update {
                    it.copy(busy = null, notice = decoded.refusalNotice())
                }
            }
        }
    }

    /** Commits the candidate the operator confirmed, and reports only what the transaction returned. */
    fun confirmRestore() {
        val pending = mutableBackup.value.pendingRestore ?: return
        if (mutableBackup.value.busy != null) return
        mutableBackup.update { it.copy(busy = BackupBusy.RESTORING, pendingRestore = null, notice = null) }
        viewModelScope.launch {
            val result = catchingIo {
                withContext(io) { notebooks.restoreSnapshot(pending.snapshot) }
            }.getOrElse { RestoreResult.Failed }
            mutableBackup.update { it.copy(busy = null, notice = result.notice()) }
        }
    }

    /** Closes the confirmation without touching the notebook — the file's data stays only in the file. */
    fun cancelRestore() {
        mutableBackup.update { it.copy(pendingRestore = null) }
    }

    fun dismissBackupNotice() {
        mutableBackup.update { it.copy(notice = null) }
    }

    fun dismissProSheet() {
        mutableBackup.update { it.copy(proRefusal = null) }
    }

    /**
     * The same gate every other Pro surface uses (`StockViewModel.ensurePro`), with one flag rather
     * than a second policy: [allowOfflineUnknown] is `true` for restore only (`DEC-report-07`).
     */
    private suspend fun ensurePro(feature: ProFeature, allowOfflineUnknown: Boolean = false): Boolean {
        val decision = ProPolicy.decide(
            container.entitlements.snapshot(container.jobRepository.countActiveJobs()),
            feature,
        )
        if (decision is ProDecision.Refused) {
            if (allowOfflineUnknown && decision.reason == RefusalReason.OFFLINE_UNKNOWN) return true
            mutableBackup.update { it.copy(proRefusal = decision.reason) }
            container.proPurchase.open()
            return false
        }
        return true
    }

    /**
     * The chosen document as text.
     *
     * The 256 MiB cap is the restore requirement's own limit, and it is checked twice: once against
     * the length the provider declares, before the whole file is allocated, and once against the
     * bytes that arrived, because a provider may omit or understate the first.
     */
    private fun readDocumentText(uri: Uri): String {
        val declared = runCatching {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull() ?: -1L
        if (declared > MAX_BACKUP_BYTES) throw BackupTooLarge()
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("the document provider returned no read target")
        if (bytes.size.toLong() > MAX_BACKUP_BYTES) throw BackupTooLarge()
        return bytes.toString(Charsets.UTF_8)
    }

    /** A size refusal the screen can tell apart from an unreadable document. */
    private class BackupTooLarge : Exception()

    companion object {
        /** The restore requirement's file cap; far above any notebook a shop builds by hand. */
        const val MAX_BACKUP_BYTES: Long = 256L * 1024L * 1024L
    }
}

/**
 * `runCatching` that lets cancellation through. Swallowing a `CancellationException` would make the
 * screen report a failure for an operation the operator simply left.
 */
private suspend fun <T> catchingIo(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Result.failure(failure)
}

/** Which operation is running, so a row can say so instead of looking idle. */
enum class BackupBusy { EXPORTING, READING, RESTORING }

/**
 * What a backup or restore produced. It carries counts and field paths, never a sentence: the screen
 * resolves each case to a resource, which is what keeps every message translatable.
 */
sealed interface BackupNotice {

    data class Exported(val counts: NotebookCounts) : BackupNotice

    /** The file was written; it simply holds no rows yet. Not an error, and not silence either. */
    data object NothingToExport : BackupNotice

    data object ExportFailed : BackupNotice

    data class Restored(val counts: NotebookCounts) : BackupNotice

    data object FileUnreadable : BackupNotice

    data object FileTooLarge : BackupNotice

    /** Not this app's file at all (`settings_restore_invalid`, which already exists). */
    data object NotABarstockFile : BackupNotice

    data class FormatTooNew(val found: Int, val supported: Int) : BackupNotice

    data class Malformed(val field: String) : BackupNotice

    data class Inconsistent(val field: String, val problems: Int) : BackupNotice

    /** The transaction opened and could not commit; Room rolled it back and nothing changed. */
    data object RestoreFailed : BackupNotice
}

/** The candidate the confirmation describes; committed only by [SettingsViewModel.confirmRestore]. */
data class PendingRestore(
    val snapshot: NotebookSnapshot,
    val counts: NotebookCounts,
    val exportedAtEpochMillis: Long,
)

/** The notebook surface's state: the export date, the running operation, and the last outcome. */
data class BackupUiState(
    val lastExportedAtUtc: Long? = null,
    val busy: BackupBusy? = null,
    val notice: BackupNotice? = null,
    val pendingRestore: PendingRestore? = null,
    val liveCounts: NotebookCounts = NotebookCounts(),
    val proRefusal: RefusalReason? = null,
)

/** One notice per decode outcome; `Ok` never becomes a message because it becomes a candidate. */
internal fun BackupDecodeResult.refusalNotice(): BackupNotice = when (this) {
    is BackupDecodeResult.Ok -> BackupNotice.RestoreFailed
    is BackupDecodeResult.UnsupportedVersion -> BackupNotice.FormatTooNew(found, supported)
    is BackupDecodeResult.Malformed -> BackupNotice.Malformed(field)
    BackupDecodeResult.NotABarstockFile -> BackupNotice.NotABarstockFile
}

/** One notice per restore outcome, including the rollback, which changed nothing. */
internal fun RestoreResult.notice(): BackupNotice = when (this) {
    is RestoreResult.Restored -> BackupNotice.Restored(counts)
    is RestoreResult.Refused -> when (val cause = reason) {
        RestoreRefusal.NotABarstockFile -> BackupNotice.NotABarstockFile
        is RestoreRefusal.UnsupportedVersion -> BackupNotice.FormatTooNew(cause.found, cause.supported)
        is RestoreRefusal.Invalid -> BackupNotice.Inconsistent(cause.finding, cause.findingCount)
    }
    RestoreResult.Failed -> BackupNotice.RestoreFailed
}
