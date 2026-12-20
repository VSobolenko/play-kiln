package com.gexetr.eavehomemaintenance.ui.entry

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.data.AppSettings
import com.gexetr.eavehomemaintenance.data.DataStoreSettingsStore
import com.gexetr.eavehomemaintenance.data.LedgerStore
import com.gexetr.eavehomemaintenance.data.PhotoStore
import com.gexetr.eavehomemaintenance.data.ReminderScheduler
import com.gexetr.eavehomemaintenance.data.SettingsStore
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import com.gexetr.eavehomemaintenance.ui.asset.DateInputs
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EntryDateError {
    REQUIRED,
    INVALID,
}

/** Immutable add/edit service-entry form state. */
@Immutable
data class EntryEditUiState(
    val loaded: Boolean = false,
    val assetMissing: Boolean = false,
    val assetName: String = "",
    val entryId: String? = null,
    val date: String = "",
    val kind: ServiceKind = ServiceKind.SERVICE,
    val cost: String = "",
    val vendor: String = "",
    val note: String = "",
    val receiptPhotoRef: String? = null,
    val dateError: EntryDateError? = null,
    val costError: Boolean = false,
    val receiptError: Boolean = false,
    val confirmBeforeDelete: Boolean = true,
    val showDeleteConfirm: Boolean = false,
)

/**
 * Service-entry editor. Saves and deletes persist immediately but keep an undo snapshot, so the
 * screen can show a "Saved"/"Deleted" snackbar with Undo and revert the ledger exactly if tapped.
 */
class EntryEditViewModel(
    private val assetId: String,
    private val entryId: String?,
    private val isUnlocked: Boolean,
    private val ledgerStore: LedgerStore,
    private val photoStore: PhotoStore,
    private val reminderScheduler: ReminderScheduler,
    settingsStore: SettingsStore,
    today: LocalDate = LocalDate.now(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(EntryEditUiState(date = today.toString()))
    val uiState: StateFlow<EntryEditUiState> = _uiState.asStateFlow()

    private var settings = AppSettings()
    private var previousEntry: ServiceEntry? = null
    private var lastSavedEntryId: String? = null
    private var deletedEntry: ServiceEntry? = null

    init {
        val ledger = ledgerStore.load()
        val asset = ledger.assets.firstOrNull { it.id == assetId }
        val existing = entryId?.let { id ->
            ledger.entries.firstOrNull { it.id == id && it.assetId == assetId }
        }
        _uiState.value = when {
            asset == null -> EntryEditUiState(loaded = true, assetMissing = true)
            existing != null -> EntryEditUiState(
                loaded = true,
                assetName = asset.name,
                entryId = existing.id,
                date = existing.date,
                kind = existing.kind,
                cost = existing.cost?.let(::formatCost) ?: "",
                vendor = existing.vendor,
                note = existing.note,
                receiptPhotoRef = existing.receiptPhotoRef,
            )
            else -> EntryEditUiState(loaded = true, assetName = asset.name, date = today.toString())
        }
        viewModelScope.launch {
            settingsStore.settings.collect { current ->
                settings = current
                _uiState.update { it.copy(confirmBeforeDelete = current.confirmBeforeDelete) }
            }
        }
    }

    fun onDateChange(value: String) = _uiState.update { it.copy(date = value, dateError = null) }

    fun onKindChange(value: ServiceKind) = _uiState.update { it.copy(kind = value) }

    fun onCostChange(value: String) = _uiState.update { it.copy(cost = value, costError = false) }

    fun onVendorChange(value: String) = _uiState.update { it.copy(vendor = value) }

    fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }

    private var pendingCameraRef: String? = null

    fun newCameraUri(): Uri? {
        if (!isUnlocked) return null
        val uri = runCatching { photoStore.newCameraUri() }.getOrNull() ?: return null
        pendingCameraRef = uri.lastPathSegment?.takeIf { photoStore.fileFor(it) != null }
        return uri
    }

    /** Records the camera result: attaches the captured receipt ref on success, removes the empty file otherwise. */
    fun onCameraResult(success: Boolean) {
        val ref = pendingCameraRef
        pendingCameraRef = null
        if (ref == null) return
        if (success) {
            _uiState.update { it.copy(receiptPhotoRef = ref, receiptError = false) }
        } else {
            photoStore.delete(ref)
        }
    }

    fun addReceiptFromUri(uri: Uri): Boolean {
        if (!isUnlocked) return false
        val ref = photoStore.importFromUri(uri)
        if (ref == null) {
            _uiState.update { it.copy(receiptError = true) }
            return false
        }
        _uiState.update { it.copy(receiptPhotoRef = ref, receiptError = false) }
        return true
    }

    fun removeReceipt() {
        _uiState.update { it.copy(receiptPhotoRef = null, receiptError = false) }
    }

    fun requestDelete() {
        _uiState.update { it.copy(showDeleteConfirm = true) }
    }

    fun dismissDeleteConfirm() {
        _uiState.update { it.copy(showDeleteConfirm = false) }
    }

    /** Validates and persists the entry, keeping the previous entry as an undo snapshot. */
    fun save(): Boolean {
        val current = _uiState.value
        if (current.assetMissing) return false
        val dateText = current.date.trim()
        val dateError = when {
            dateText.isEmpty() -> EntryDateError.REQUIRED
            !DateInputs.isValidIsoDate(dateText) -> EntryDateError.INVALID
            else -> null
        }
        val costText = current.cost.trim()
        val parsedCost: Double?
        val costInvalid: Boolean
        if (costText.isEmpty()) {
            parsedCost = null
            costInvalid = false
        } else {
            val value = costText.toDoubleOrNull()
            if (value == null || !value.isFinite() || value < 0.0) {
                parsedCost = null
                costInvalid = true
            } else {
                parsedCost = value
                costInvalid = false
            }
        }
        if (dateError != null || costInvalid) {
            _uiState.update { it.copy(dateError = dateError, costError = costInvalid) }
            return false
        }
        val ledger = ledgerStore.load()
        val asset = ledger.assets.firstOrNull { it.id == assetId }
        if (asset == null) {
            _uiState.update { it.copy(assetMissing = true, loaded = true) }
            return false
        }
        val existing = current.entryId?.let { id ->
            ledger.entries.firstOrNull { it.id == id && it.assetId == assetId }
        }
        val newId = existing?.id ?: UUID.randomUUID().toString()
        val entry = ServiceEntry(
            id = newId,
            assetId = assetId,
            date = dateText,
            kind = current.kind,
            cost = parsedCost,
            vendor = current.vendor.trim(),
            note = current.note.trim(),
            receiptPhotoRef = current.receiptPhotoRef,
        )
        previousEntry = existing
        lastSavedEntryId = newId
        deletedEntry = null
        val entries = if (existing != null) {
            ledger.entries.map { if (it.id == existing.id) entry else it }
        } else {
            ledger.entries + entry
        }
        val updated = ledger.copy(entries = entries)
        ledgerStore.save(updated)
        reminderScheduler.sync(updated)
        _uiState.update {
            it.copy(
                loaded = true,
                assetMissing = false,
                assetName = asset.name,
                entryId = newId,
                date = entry.date,
                kind = entry.kind,
                cost = entry.cost?.let(::formatCost) ?: "",
                vendor = entry.vendor,
                note = entry.note,
                receiptPhotoRef = entry.receiptPhotoRef,
                dateError = null,
                costError = false,
                receiptError = false,
            )
        }
        return true
    }

    /** Reverts the most recent save: restores the prior entry or removes the newly created one. */
    fun undoSave(): Boolean {
        val savedId = lastSavedEntryId ?: return false
        val before = previousEntry
        val ledger = ledgerStore.load()
        val entries = if (before == null) {
            ledger.entries.filterNot { it.id == savedId }
        } else {
            ledger.entries.map { if (it.id == savedId) before else it }
        }
        val updated = ledger.copy(entries = entries)
        ledgerStore.save(updated)
        reminderScheduler.sync(updated)
        lastSavedEntryId = null
        previousEntry = null
        if (before != null) {
            _uiState.update {
                it.copy(
                    entryId = before.id,
                    date = before.date,
                    kind = before.kind,
                    cost = before.cost?.let(::formatCost) ?: "",
                    vendor = before.vendor,
                    note = before.note,
                    receiptPhotoRef = before.receiptPhotoRef,
                    dateError = null,
                    costError = false,
                )
            }
        } else {
            _uiState.update { it.copy(entryId = null) }
        }
        return true
    }

    /** Deletes the stored entry, keeping a snapshot for [undoDelete]. */
    fun delete(): Boolean {
        val current = _uiState.value
        val currentId = current.entryId ?: return false
        val ledger = ledgerStore.load()
        val entry = ledger.entries.firstOrNull { it.id == currentId && it.assetId == assetId } ?: return false
        val updated = ledger.copy(
            entries = ledger.entries.filterNot { it.id == currentId && it.assetId == assetId },
        )
        deletedEntry = entry
        lastSavedEntryId = null
        previousEntry = null
        ledgerStore.save(updated)
        reminderScheduler.sync(updated)
        _uiState.update { it.copy(showDeleteConfirm = false) }
        return true
    }

    /** Restores the entry removed by [delete]. */
    fun undoDelete(): Boolean {
        val entry = deletedEntry ?: return false
        val ledger = ledgerStore.load()
        val updated = ledger.copy(
            entries = ledger.entries.filterNot { it.id == entry.id } + entry,
        )
        ledgerStore.save(updated)
        reminderScheduler.sync(updated)
        deletedEntry = null
        _uiState.update {
            it.copy(
                entryId = entry.id,
                date = entry.date,
                kind = entry.kind,
                cost = entry.cost?.let(::formatCost) ?: "",
                vendor = entry.vendor,
                note = entry.note,
                receiptPhotoRef = entry.receiptPhotoRef,
                dateError = null,
                costError = false,
                receiptError = false,
            )
        }
        return true
    }

    companion object {
        fun factory(
            context: Context,
            assetId: String,
            entryId: String?,
            isUnlocked: Boolean,
        ): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    EntryEditViewModel(
                        assetId = assetId,
                        entryId = entryId,
                        isUnlocked = isUnlocked,
                        ledgerStore = LedgerStore(appContext),
                        photoStore = PhotoStore(appContext),
                        reminderScheduler = ReminderScheduler(appContext),
                        settingsStore = DataStoreSettingsStore(appContext),
                    ) as T
            }
        }
    }
}

private fun formatCost(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
