package com.gexetr.eavehomemaintenance.ui.entry

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import com.gexetr.eavehomemaintenance.ui.asset.DateInputs
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class EntryDateError {
    REQUIRED,
    INVALID,
}

/** One-shot feedback the editor screen renders as a snackbar; the next screen maps it to copy. */
enum class EntryEditMessage {
    SAVED,
    DELETED,
    RESTORED,
    SAVE_FAILED,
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
    val busy: Boolean = false,
    val message: EntryEditMessage? = null,
)

/**
 * Service-entry editor. Saves and deletes persist immediately but keep an undo snapshot, so the
 * screen can show a "Saved"/"Deleted" snackbar with Undo and revert the ledger exactly if tapped.
 *
 * All disk I/O and reminder sync run on the IO dispatcher; the ViewModel publishes one-shot
 * [EntryEditUiState.message] values and keeps [EntryEditUiState.busy] set while a mutation runs so
 * double taps cannot issue overlapping writes. Undo snapshots are captured inside the same locked
 * read-modify-write that saves the change.
 */
class EntryEditViewModel(
    private val assetId: String,
    private val entryId: String?,
    private val isUnlocked: Boolean,
    private val ledgerStore: LedgerRepository,
    private val photoStore: PhotoRepository,
    private val reminderScheduler: ReminderSchedulerService,
    settingsStore: SettingsStore,
    today: LocalDate = LocalDate.now(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EntryEditUiState(date = today.toString()))
    val uiState: StateFlow<EntryEditUiState> = _uiState.asStateFlow()

    private var settings = AppSettings()
    private var previousEntry: ServiceEntry? = null
    private var lastSavedEntryId: String? = null
    private var deletedEntry: ServiceEntry? = null

    init {
        viewModelScope.launch {
            val initial = withContext(ioDispatcher) {
                val ledger = ledgerStore.load()
                val asset = ledger.assets.firstOrNull { it.id == assetId }
                val existing = entryId?.let { id ->
                    ledger.entries.firstOrNull { it.id == id && it.assetId == assetId }
                }
                when {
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
                    else -> EntryEditUiState(
                        loaded = true,
                        assetName = asset.name,
                        date = today.toString(),
                    )
                }
            }
            _uiState.update {
                it.copy(
                    loaded = initial.loaded,
                    assetMissing = initial.assetMissing,
                    assetName = initial.assetName,
                    entryId = initial.entryId,
                    date = initial.date,
                    kind = initial.kind,
                    cost = initial.cost,
                    vendor = initial.vendor,
                    note = initial.note,
                    receiptPhotoRef = initial.receiptPhotoRef,
                )
            }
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
        val uriString = runCatching { photoStore.newCameraUriString() }.getOrNull() ?: return null
        val uri = Uri.parse(uriString)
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
            viewModelScope.launch(ioDispatcher) { runCatching { photoStore.delete(ref) } }
        }
    }

    fun addReceiptFromUri(uri: Uri) {
        if (!isUnlocked) return
        viewModelScope.launch {
            val ref = withContext(ioDispatcher) {
                runCatching { photoStore.importFromUriString(uri.toString()) }.getOrNull()
            }
            if (ref == null) {
                _uiState.update { it.copy(receiptError = true) }
            } else {
                _uiState.update { it.copy(receiptPhotoRef = ref, receiptError = false) }
            }
        }
    }

    fun removeReceipt() {
        _uiState.update { it.copy(receiptPhotoRef = null, receiptError = false) }
    }

    fun requestDelete() {
        if (_uiState.value.entryId == null) return
        if (settings.confirmBeforeDelete) {
            _uiState.update { it.copy(showDeleteConfirm = true) }
        } else {
            delete()
        }
    }

    fun dismissDeleteConfirm() {
        _uiState.update { it.copy(showDeleteConfirm = false) }
    }

    /** Validates and persists the entry, keeping the previous entry as an undo snapshot. */
    fun save() {
        val current = _uiState.value
        if (current.assetMissing || current.busy) return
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
            return
        }

        _uiState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val outcome = withContext(ioDispatcher) {
                runCatching {
                    var assetName: String? = null
                    var saved: ServiceEntry? = null
                    var previous: ServiceEntry? = null
                    val newId = current.entryId ?: UUID.randomUUID().toString()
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
                    val updated = ledgerStore.update { ledger ->
                        val asset = ledger.assets.firstOrNull { it.id == assetId }
                            ?: return@update ledger
                        assetName = asset.name
                        val existing = current.entryId?.let { id ->
                            ledger.entries.firstOrNull { it.id == id && it.assetId == assetId }
                        }
                        if (current.entryId != null && existing == null) {
                            return@update ledger
                        }
                        previous = existing
                        saved = entry
                        val entries = if (existing != null) {
                            ledger.entries.map { if (it.id == existing.id) entry else it }
                        } else {
                            ledger.entries + entry
                        }
                        ledger.copy(entries = entries)
                    }
                    val savedEntry = saved
                    val name = assetName
                    when {
                        name == null -> SaveOutcome.Missing
                        savedEntry == null -> SaveOutcome.Failed
                        else -> {
                            reminderScheduler.sync(updated)
                            SaveOutcome.Saved(savedEntry, previous, name)
                        }
                    }
                }.getOrElse { SaveOutcome.Failed }
            }
            when (outcome) {
                is SaveOutcome.Saved -> {
                    val entry = outcome.entry
                    previousEntry = outcome.previous
                    lastSavedEntryId = entry.id
                    deletedEntry = null
                    _uiState.update {
                        it.copy(
                            loaded = true,
                            assetMissing = false,
                            assetName = outcome.assetName,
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
                            busy = false,
                            message = EntryEditMessage.SAVED,
                        )
                    }
                }
                SaveOutcome.Missing -> _uiState.update {
                    it.copy(
                        busy = false,
                        assetMissing = true,
                        loaded = true,
                        message = EntryEditMessage.SAVE_FAILED,
                    )
                }
                SaveOutcome.Failed -> _uiState.update {
                    it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED)
                }
            }
        }
    }

    /** Reverts the most recent save: restores the prior entry or removes the newly created one. */
    fun undoSave() {
        val savedId = lastSavedEntryId ?: return
        val before = previousEntry
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val ok = withContext(ioDispatcher) {
                runCatching {
                    val updated = ledgerStore.update { ledger ->
                        val entries = if (before == null) {
                            ledger.entries.filterNot { it.id == savedId }
                        } else {
                            ledger.entries.map { if (it.id == savedId) before else it }
                        }
                        ledger.copy(entries = entries)
                    }
                    reminderScheduler.sync(updated)
                    true
                }.getOrDefault(false)
            }
            if (!ok) {
                _uiState.update { it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED) }
                return@launch
            }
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
                        busy = false,
                        message = EntryEditMessage.RESTORED,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(entryId = null, busy = false, message = EntryEditMessage.RESTORED)
                }
            }
        }
    }

    /** Deletes the stored entry, keeping a snapshot for [undoDelete]. */
    fun delete() {
        val current = _uiState.value
        val currentId = current.entryId ?: return
        if (current.busy) return
        _uiState.update { it.copy(busy = true, showDeleteConfirm = false, message = null) }
        viewModelScope.launch {
            val deleted = withContext(ioDispatcher) {
                runCatching {
                    var snapshot: ServiceEntry? = null
                    val updated = ledgerStore.update { ledger ->
                        val entry = ledger.entries.firstOrNull {
                            it.id == currentId && it.assetId == assetId
                        } ?: return@update ledger
                        snapshot = entry
                        ledger.copy(
                            entries = ledger.entries.filterNot {
                                it.id == currentId && it.assetId == assetId
                            },
                        )
                    }
                    val found = snapshot
                    if (found == null) {
                        null
                    } else {
                        reminderScheduler.sync(updated)
                        found
                    }
                }.getOrElse { null }
            }
            if (deleted == null) {
                _uiState.update {
                    it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED)
                }
            } else {
                deletedEntry = deleted
                lastSavedEntryId = null
                previousEntry = null
                _uiState.update {
                    it.copy(busy = false, message = EntryEditMessage.DELETED)
                }
            }
        }
    }

    /** Restores the entry removed by [delete]. */
    fun undoDelete() {
        val entry = deletedEntry ?: return
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val ok = withContext(ioDispatcher) {
                runCatching {
                    val updated = ledgerStore.update { ledger ->
                        ledger.copy(
                            entries = ledger.entries.filterNot { it.id == entry.id } + entry,
                        )
                    }
                    reminderScheduler.sync(updated)
                    true
                }.getOrDefault(false)
            }
            if (!ok) {
                _uiState.update { it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED) }
                return@launch
            }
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
                    busy = false,
                    message = EntryEditMessage.RESTORED,
                )
            }
        }
    }

    fun messageConsumed() {
        _uiState.update { it.copy(message = null) }
    }

    private sealed interface SaveOutcome {
        data class Saved(
            val entry: ServiceEntry,
            val previous: ServiceEntry?,
            val assetName: String,
        ) : SaveOutcome
        data object Missing : SaveOutcome
        data object Failed : SaveOutcome
    }

    companion object {
        fun factory(
            assetId: String,
            entryId: String?,
            isUnlocked: Boolean,
            ledger: LedgerRepository,
            photos: PhotoRepository,
            reminders: ReminderSchedulerService,
            settingsStore: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = EntryEditViewModel(
                assetId = assetId,
                entryId = entryId,
                isUnlocked = isUnlocked,
                ledgerStore = ledger,
                photoStore = photos,
                reminderScheduler = reminders,
                settingsStore = settingsStore,
            ) as T
        }
    }
}

private fun formatCost(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
