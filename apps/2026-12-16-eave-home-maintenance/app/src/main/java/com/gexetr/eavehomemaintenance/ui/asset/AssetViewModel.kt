package com.gexetr.eavehomemaintenance.ui.asset

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.data.AppSettings
import com.gexetr.eavehomemaintenance.data.DataStoreSettingsStore
import com.gexetr.eavehomemaintenance.data.LedgerStore
import com.gexetr.eavehomemaintenance.data.ReminderScheduler
import com.gexetr.eavehomemaintenance.data.SettingsStore
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Holds the asset detail screen's readings and performs its mutations against [LedgerStore].
 *
 * Every write reloads the ledger from disk, replaces only the affected rows, saves, and then
 * re-runs [ReminderScheduler.sync] so pending alarms match the stored ledger. Deleting keeps an
 * in-memory undo snapshot of the asset and its entries so the snackbar's Undo restores them exactly.
 */
class AssetViewModel(
    private val assetId: String,
    private val ledgerStore: LedgerStore,
    private val reminderScheduler: ReminderScheduler,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetDetailUiState())
    val uiState: StateFlow<AssetDetailUiState> = _uiState.asStateFlow()

    private var settings = AppSettings()
    private var undoAsset: Asset? = null
    private var undoEntries: List<ServiceEntry> = emptyList()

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
        val ledger = ledgerStore.load()
        val asset = ledger.assets.firstOrNull { it.id == assetId }
        val entries = ledger.entries
            .filter { it.assetId == assetId }
            .sortedWith(compareByDescending<ServiceEntry> { it.date }.thenByDescending { it.id })
        val today = LocalDate.now()
        val dueSoonDays = settings.dueSoonDays
        val tasks = DueDates.tasks(ledger, today, dueSoonDays)
        val nextTask = tasks
            .filter { it.assetId == assetId && !it.isWarranty && it.dueDate != null }
            .minByOrNull { it.dueDate ?: LocalDate.MAX }
        val warrantyDate = DueDates.parseDate(asset?.warrantyEnd)
        _uiState.update { current ->
            current.copy(
                loaded = true,
                asset = asset,
                entries = entries,
                nextDueTask = nextTask,
                nextDueStatus = DueDates.status(nextTask?.dueDate, today, dueSoonDays),
                warrantyStatus = DueDates.status(warrantyDate, today, dueSoonDays),
                confirmBeforeDelete = settings.confirmBeforeDelete,
            )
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
        val ledger = ledgerStore.load()
        val asset = ledger.assets.firstOrNull { it.id == targetId } ?: return
        val entries = ledger.entries.filter { it.assetId == targetId }
        undoAsset = asset
        undoEntries = entries
        val updated = ledger.copy(
            assets = ledger.assets.filterNot { it.id == targetId },
            entries = ledger.entries.filterNot { it.assetId == targetId },
        )
        ledgerStore.save(updated)
        reminderScheduler.sync(updated)
        _uiState.update {
            it.copy(
                asset = null,
                entries = emptyList(),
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

    /** Restores the last deleted asset and its entries; the save is then synced to reminders. */
    fun undoDelete() {
        val asset = undoAsset ?: return
        val ledger = ledgerStore.load()
        val existingEntryIds = ledger.entries.map { it.id }.toSet()
        val updated = ledger.copy(
            assets = ledger.assets.filterNot { it.id == asset.id } + asset,
            entries = ledger.entries + undoEntries.filterNot { it.id in existingEntryIds },
        )
        ledgerStore.save(updated)
        reminderScheduler.sync(updated)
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
    }

    /** Re-inserts one service entry if it is no longer in the ledger (used by undo affordances). */
    fun restoreEntry(entry: ServiceEntry) {
        val ledger = ledgerStore.load()
        if (ledger.entries.any { it.id == entry.id }) return
        val updated = ledger.copy(entries = ledger.entries + entry)
        ledgerStore.save(updated)
        reminderScheduler.sync(updated)
        refreshFromStore()
    }

    fun messageConsumed() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        fun factory(context: Context, assetId: String): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AssetViewModel(
                        assetId = assetId,
                        ledgerStore = LedgerStore(appContext),
                        reminderScheduler = ReminderScheduler(appContext),
                        settingsStore = DataStoreSettingsStore(appContext),
                    ) as T
            }
        }
    }
}
