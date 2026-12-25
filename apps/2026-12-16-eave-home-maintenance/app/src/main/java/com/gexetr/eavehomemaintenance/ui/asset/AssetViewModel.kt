package com.gexetr.eavehomemaintenance.ui.asset

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds the asset detail screen's readings and performs its mutations against [LedgerRepository].
 *
 * Every write reloads the latest ledger under the store's lock, replaces only the affected rows,
 * saves, cleans up unreferenced photos after the grace window, and then re-runs the reminder
 * scheduler so pending alarms match the stored ledger. Deleting keeps an in-memory undo snapshot
 * of the asset and its entries so the snackbar's Undo restores them exactly.
 */
class AssetViewModel(
    private val assetId: String,
    private val ledgerStore: LedgerRepository,
    private val reminderScheduler: ReminderSchedulerService,
    private val settingsStore: SettingsStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val photoStore: PhotoRepository? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetDetailUiState())
    val uiState: StateFlow<AssetDetailUiState> = _uiState.asStateFlow()

    private var settings = AppSettings()
    private var undoAsset: Asset? = null
    private var undoEntries: List<ServiceEntry> = emptyList()
    private var refreshJob: Job? = null

    init {
        refreshFromStore()
        viewModelScope.launch {
            settingsStore.settings.collect { current ->
                settings = current
                refreshFromStore()
            }
        }
    }

    /** Re-reads the ledger from disk; called on resume so edits from sibling screens appear. */
    fun reload() {
        refreshFromStore()
    }

    private fun refreshFromStore() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val data = withContext(ioDispatcher) {
                val ledger = ledgerStore.load()
                val asset = ledger.assets.firstOrNull { it.id == assetId }
                val entries = ledger.entries
                    .filter { it.assetId == assetId }
                    .sortedWith(
                        compareByDescending<ServiceEntry> { it.date }
                            .thenByDescending { it.id },
                    )
                val today = LocalDate.now()
                val dueSoonDays = settings.dueSoonDays
                val tasks = DueDates.tasks(ledger, today, dueSoonDays)
                val nextTask = tasks
                    .filter { it.assetId == assetId && !it.isWarranty && it.dueDate != null }
                    .minByOrNull { it.dueDate ?: LocalDate.MAX }
                val warrantyDate = DueDates.parseDate(asset?.warrantyEnd)
                RefreshedAsset(
                    asset = asset,
                    entries = entries,
                    lastService = entries.firstOrNull(),
                    nextTask = nextTask,
                    today = today,
                    dueSoonDays = dueSoonDays,
                    warrantyDate = warrantyDate,
                )
            }
            val dueSoonDays = data.dueSoonDays
            _uiState.update { current ->
                current.copy(
                    loaded = true,
                    asset = data.asset,
                    entries = data.entries,
                    lastService = data.lastService,
                    nextDueTask = data.nextTask,
                    nextDueStatus = DueDates.status(data.nextTask?.dueDate, data.today, dueSoonDays),
                    warrantyStatus = DueDates.status(data.warrantyDate, data.today, dueSoonDays),
                    confirmBeforeDelete = settings.confirmBeforeDelete,
                )
            }
        }
    }

    /** Honours the confirm-before-delete preference before removing anything. */
    fun requestDelete() {
        if (_uiState.value.asset == null) return
        if (settings.confirmBeforeDelete) {
            _uiState.update { it.copy(showDeleteConfirm = true) }
        } else {
            deleteAsset(assetId)
        }
    }

    fun dismissDeleteConfirm() {
        _uiState.update { it.copy(showDeleteConfirm = false) }
    }

    fun confirmDelete() {
        _uiState.update { it.copy(showDeleteConfirm = false) }
        deleteAsset(assetId)
    }

    /** Deletes the asset, its service entries, and lets the reminder sync cancel its alarms. */
    fun deleteAsset(targetId: String) {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                runCatching {
                    var snapshotAsset: Asset? = null
                    var snapshotEntries: List<ServiceEntry> = emptyList()
                    val updated = ledgerStore.update { ledger ->
                        val asset = ledger.assets.firstOrNull { it.id == targetId }
                            ?: return@update ledger
                        snapshotAsset = asset
                        snapshotEntries = ledger.entries.filter { it.assetId == targetId }
                        ledger.copy(
                            assets = ledger.assets.filterNot { it.id == targetId },
                            entries = ledger.entries.filterNot { it.assetId == targetId },
                        )
                    }
                    val asset = snapshotAsset
                    if (asset != null) {
                        reminderScheduler.sync(updated)
                        // Orphan cleanup respects the grace window so an immediate Undo keeps working.
                        runCatching { photoStore?.cleanupOrphans(updated) }
                        asset to snapshotEntries
                    } else {
                        null
                    }
                }
            }
            result.fold(
                onSuccess = { deleted ->
                    if (deleted != null) {
                        undoAsset = deleted.first
                        undoEntries = deleted.second
                        _uiState.update {
                            it.copy(
                                asset = null,
                                entries = emptyList(),
                                lastService = null,
                                nextDueTask = null,
                                nextDueStatus = DueStatus.NONE,
                                warrantyStatus = DueStatus.NONE,
                                showDeleteConfirm = false,
                                canUndoDelete = true,
                                message = AssetDetailMessage.DELETED,
                                loaded = true,
                            )
                        }
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            showDeleteConfirm = false,
                            message = AssetDetailMessage.SAVE_FAILED,
                        )
                    }
                },
            )
        }
    }

    /** Restores the last deleted asset and its entries; the save is then synced to reminders. */
    fun undoDelete() {
        val asset = undoAsset ?: return
        val entries = undoEntries
        viewModelScope.launch {
            val ok = withContext(ioDispatcher) {
                runCatching {
                    val updated = ledgerStore.update { ledger ->
                        val existingEntryIds = ledger.entries.map { it.id }.toSet()
                        ledger.copy(
                            assets = ledger.assets.filterNot { it.id == asset.id } + asset,
                            entries = ledger.entries + entries.filterNot { it.id in existingEntryIds },
                        )
                    }
                    reminderScheduler.sync(updated)
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                undoAsset = null
                undoEntries = emptyList()
                _uiState.update {
                    it.copy(
                        showDeleteConfirm = false,
                        canUndoDelete = false,
                        message = AssetDetailMessage.RESTORED,
                    )
                }
                refreshFromStore()
            } else {
                _uiState.update { it.copy(message = AssetDetailMessage.SAVE_FAILED) }
            }
        }
    }

    /** Archives (hides from due lists and reminders) or unarchives the asset while keeping history. */
    fun setArchived(archived: Boolean) {
        viewModelScope.launch {
            val ok = withContext(ioDispatcher) {
                runCatching {
                    val updated = ledgerStore.update { ledger ->
                        ledger.copy(
                            assets = ledger.assets.map { asset ->
                                if (asset.id == assetId) {
                                    asset.copy(
                                        archivedAt = if (archived) System.currentTimeMillis() else null,
                                    )
                                } else {
                                    asset
                                }
                            },
                        )
                    }
                    reminderScheduler.sync(updated)
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                _uiState.update {
                    it.copy(
                        message = if (archived) {
                            AssetDetailMessage.ARCHIVED
                        } else {
                            AssetDetailMessage.UNARCHIVED
                        },
                    )
                }
                refreshFromStore()
            } else {
                _uiState.update { it.copy(message = AssetDetailMessage.SAVE_FAILED) }
            }
        }
    }

    /** Re-inserts one service entry if it is no longer in the ledger (used by undo affordances). */
    fun restoreEntry(entry: ServiceEntry) {
        viewModelScope.launch {
            val ok = withContext(ioDispatcher) {
                runCatching {
                    val updated = ledgerStore.update { ledger ->
                        if (ledger.entries.any { it.id == entry.id }) ledger
                        else ledger.copy(entries = ledger.entries + entry)
                    }
                    reminderScheduler.sync(updated)
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                refreshFromStore()
            } else {
                _uiState.update { it.copy(message = AssetDetailMessage.SAVE_FAILED) }
            }
        }
    }

    fun messageConsumed() {
        _uiState.update { it.copy(message = null) }
    }

    private data class RefreshedAsset(
        val asset: Asset?,
        val entries: List<ServiceEntry>,
        val lastService: ServiceEntry?,
        val nextTask: com.gexetr.eavehomemaintenance.domain.DueTask?,
        val today: LocalDate,
        val dueSoonDays: Int,
        val warrantyDate: LocalDate?,
    )

    companion object {
        fun factory(
            assetId: String,
            ledger: LedgerRepository,
            reminders: ReminderSchedulerService,
            settings: SettingsStore,
            photos: PhotoRepository? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AssetViewModel(
                assetId = assetId,
                ledgerStore = ledger,
                reminderScheduler = reminders,
                settingsStore = settings,
                photoStore = photos,
            ) as T
        }
    }
}
