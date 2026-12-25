package com.gexetr.eavehomemaintenance.ui.entry

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import com.gexetr.eavehomemaintenance.ui.asset.DateInputs
import com.gexetr.eavehomemaintenance.ui.asset.FreeTierLimits
import com.gexetr.eavehomemaintenance.ui.components.costInputText
import com.gexetr.eavehomemaintenance.ui.components.parseCostInput
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

/** A reminder interval this entry can be linked to (shown in the editor's picker). */
@Immutable
data class LinkedIntervalOption(
    val id: String,
    val taskLabel: String,
    val intervalMonths: Int,
    val lastDoneDate: String? = null,
    val nextDueDate: String? = null,
)

/** Immutable add/edit service-entry form state. */
@Immutable
data class EntryEditUiState(
    val loaded: Boolean = false,
    val assetMissing: Boolean = false,
    val paywallBlocked: Boolean = false,
    val assetName: String = "",
    val entryId: String? = null,
    val date: String = "",
    val kind: ServiceKind = ServiceKind.SERVICE,
    val cost: String = "",
    val vendor: String = "",
    val note: String = "",
    val receiptPhotoRef: String? = null,
    val intervalId: String? = null,
    val intervals: List<LinkedIntervalOption> = emptyList(),
    val dateError: EntryDateError? = null,
    val costError: Boolean = false,
    val receiptError: Boolean = false,
    val cameraUnavailable: Boolean = false,
    val confirmBeforeDelete: Boolean = true,
    val showDeleteConfirm: Boolean = false,
    val busy: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val message: EntryEditMessage? = null,
)

/**
 * Pure preview of the next due date a linked interval would have after completing on [entryDate]:
 * `entryDate + intervalMonths` (clamped to month end), mirroring [DueDates.complete].
 */
fun previewLinkedNextDue(
    entryDate: String,
    interval: LinkedIntervalOption,
): LocalDate? {
    val date = DueDates.parseDate(entryDate) ?: return null
    if (interval.intervalMonths <= 0) return null
    return DueDates.addMonths(date, interval.intervalMonths)
}

/**
 * Service-entry editor. Saves and deletes persist immediately but keep an undo snapshot, so the
 * screen can revert the ledger exactly if undo is requested.
 *
 * Free tier: one service entry; creating another while locked shows the unlock prompt. Receipt
 * photos are free. Linking an entry to a reminder interval applies [DueDates.complete] semantics
 * (completion date becomes lastDoneDate, explicit nextDueDate anchor is cleared).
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
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(EntryEditUiState(date = today.toString()))
    val uiState: StateFlow<EntryEditUiState> = _uiState.asStateFlow()

    private var settings = AppSettings()
    private var previousEntry: ServiceEntry? = null
    private var previousIntervals: List<ReminderInterval>? = null
    private var lastSavedEntryId: String? = null
    private var deletedEntry: ServiceEntry? = null
    private var baseline: EntryEditUiState? = null

    init {
        viewModelScope.launch {
            val initial = withContext(ioDispatcher) {
                val ledger = ledgerStore.load()
                val asset = ledger.assets.firstOrNull { it.id == assetId }
                val existing = entryId?.let { id ->
                    ledger.entries.firstOrNull { it.id == id && it.assetId == assetId }
                }
                val intervalOptions = asset?.intervals.orEmpty().map { interval ->
                    LinkedIntervalOption(
                        id = interval.id,
                        taskLabel = interval.taskLabel,
                        intervalMonths = interval.intervalMonths,
                        lastDoneDate = interval.lastDoneDate,
                        nextDueDate = interval.nextDueDate,
                    )
                }
                when {
                    asset == null -> EntryEditUiState(loaded = true, assetMissing = true)
                    existing != null -> EntryEditUiState(
                        loaded = true,
                        assetName = asset.name,
                        entryId = existing.id,
                        date = existing.date,
                        kind = existing.kind,
                        cost = existing.cost?.let(::costInputText) ?: "",
                        vendor = existing.vendor,
                        note = existing.note,
                        receiptPhotoRef = existing.receiptPhotoRef,
                        intervalId = existing.intervalId,
                        intervals = intervalOptions,
                    )
                    !FreeTierLimits.canAddEntry(isUnlocked, ledger.entries.size) -> EntryEditUiState(
                        loaded = true,
                        assetName = asset.name,
                        paywallBlocked = true,
                        intervals = intervalOptions,
                    )
                    else -> EntryEditUiState(
                        loaded = true,
                        assetName = asset.name,
                        date = today.toString(),
                        intervals = intervalOptions,
                    )
                }
            }
            val restored = restoreDraft(initial)
            baseline = restored.copy(hasUnsavedChanges = false)
            _uiState.value = restored.copy(hasUnsavedChanges = differsFromBaseline(restored))
        }
        viewModelScope.launch {
            settingsStore.settings.collect { current ->
                settings = current
                _uiState.update { it.copy(confirmBeforeDelete = current.confirmBeforeDelete) }
            }
        }
    }

    private fun mutate(transform: (EntryEditUiState) -> EntryEditUiState) {
        _uiState.update { current ->
            val next = transform(current)
            if (next == current) {
                current
            } else {
                val updated = next.copy(hasUnsavedChanges = differsFromBaseline(next))
                persistDraft(updated)
                updated
            }
        }
    }

    private fun differsFromBaseline(state: EntryEditUiState): Boolean {
        val base = baseline ?: return false
        return state.date != base.date ||
            state.kind != base.kind ||
            state.cost != base.cost ||
            state.vendor != base.vendor ||
            state.note != base.note ||
            state.receiptPhotoRef != base.receiptPhotoRef ||
            state.intervalId != base.intervalId
    }

    private fun restoreDraft(initial: EntryEditUiState): EntryEditUiState {
        val savedAsset = savedStateHandle.get<String>(KEY_DRAFT_ASSET) ?: return initial
        val savedEntry = savedStateHandle.get<String>(KEY_DRAFT_ENTRY) ?: NEW_ENTRY
        if (savedAsset != assetId || savedEntry != (entryId ?: NEW_ENTRY)) return initial
        val date = savedStateHandle.get<String>(KEY_DATE) ?: return initial
        val kindName = savedStateHandle.get<String>(KEY_KIND)
        return initial.copy(
            date = date,
            kind = kindName?.let { runCatching { ServiceKind.valueOf(it) }.getOrNull() }
                ?: initial.kind,
            cost = savedStateHandle.get<String>(KEY_COST) ?: initial.cost,
            vendor = savedStateHandle.get<String>(KEY_VENDOR) ?: initial.vendor,
            note = savedStateHandle.get<String>(KEY_NOTE) ?: initial.note,
            receiptPhotoRef = savedStateHandle.get<String>(KEY_RECEIPT) ?: initial.receiptPhotoRef,
            intervalId = savedStateHandle.get<String>(KEY_INTERVAL) ?: initial.intervalId,
        )
    }

    private fun persistDraft(state: EntryEditUiState) {
        savedStateHandle[KEY_DRAFT_ASSET] = assetId
        savedStateHandle[KEY_DRAFT_ENTRY] = entryId ?: NEW_ENTRY
        savedStateHandle[KEY_DATE] = state.date
        savedStateHandle[KEY_KIND] = state.kind.name
        savedStateHandle[KEY_COST] = state.cost
        savedStateHandle[KEY_VENDOR] = state.vendor
        savedStateHandle[KEY_NOTE] = state.note
        savedStateHandle[KEY_RECEIPT] = state.receiptPhotoRef
        savedStateHandle[KEY_INTERVAL] = state.intervalId
    }

    fun discardDraft() {
        listOf(
            KEY_DRAFT_ASSET, KEY_DRAFT_ENTRY, KEY_DATE, KEY_KIND, KEY_COST, KEY_VENDOR,
            KEY_NOTE, KEY_RECEIPT, KEY_INTERVAL,
        ).forEach { savedStateHandle.remove<Any>(it) }
    }

    fun onDateChange(value: String) = mutate { it.copy(date = value, dateError = null) }

    fun onKindChange(value: ServiceKind) = mutate { it.copy(kind = value) }

    fun onCostChange(value: String) = mutate { it.copy(cost = value, costError = false) }

    fun onVendorChange(value: String) = mutate { it.copy(vendor = value) }

    fun onNoteChange(value: String) = mutate { it.copy(note = value) }

    fun onIntervalChange(intervalId: String?) = mutate { it.copy(intervalId = intervalId) }

    private var pendingCameraRef: String? = null

    /** Camera receipt photos are free (system camera needs no runtime permission). */
    fun newCameraUri(): Uri? {
        val uriString = runCatching { photoStore.newCameraUriString() }.getOrNull() ?: return null
        val uri = Uri.parse(uriString)
        pendingCameraRef = uri.lastPathSegment?.takeIf { photoStore.fileFor(it) != null }
        return uri
    }

    /** Records the camera result: attaches the captured ref on success, removes the empty file otherwise. */
    fun onCameraResult(success: Boolean) {
        val ref = pendingCameraRef
        pendingCameraRef = null
        if (ref == null) return
        if (success) {
            mutate { it.copy(receiptPhotoRef = ref, receiptError = false, cameraUnavailable = false) }
        } else {
            viewModelScope.launch(ioDispatcher) { runCatching { photoStore.delete(ref) } }
        }
    }

    fun cameraUnavailableShown() = mutate { it.copy(cameraUnavailable = true) }

    fun addReceiptFromUri(uri: Uri) {
        viewModelScope.launch {
            val ref = withContext(ioDispatcher) {
                runCatching { photoStore.importFromUriString(uri.toString()) }.getOrNull()
            }
            if (ref == null) {
                mutate { it.copy(receiptError = true) }
            } else {
                mutate {
                    it.copy(
                        receiptPhotoRef = ref,
                        receiptError = false,
                        cameraUnavailable = false,
                    )
                }
            }
        }
    }

    fun removeReceipt() {
        mutate { it.copy(receiptPhotoRef = null, receiptError = false) }
    }

    fun requestDelete() {
        if (_uiState.value.entryId == null) return
        if (settings.confirmBeforeDelete) {
            mutate { it.copy(showDeleteConfirm = true) }
        } else {
            delete()
        }
    }

    fun dismissDeleteConfirm() {
        mutate { it.copy(showDeleteConfirm = false) }
    }

    /** Validates and persists the entry, keeping the previous entry as an undo snapshot. */
    fun save() {
        val current = _uiState.value
        if (current.assetMissing || current.busy || current.paywallBlocked) return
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
            val value = parseCostInput(costText)
            if (value == null) {
                parsedCost = null
                costInvalid = true
            } else {
                parsedCost = value
                costInvalid = false
            }
        }
        if (dateError != null || costInvalid) {
            mutate { it.copy(dateError = dateError, costError = costInvalid) }
            return
        }

        mutate { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val outcome = withContext(ioDispatcher) {
                runCatching {
                    var assetName: String? = null
                    var saved: ServiceEntry? = null
                    var previous: ServiceEntry? = null
                    var previousAssetIntervals: List<ReminderInterval>? = null
                    var paywalled = false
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
                        intervalId = current.intervalId,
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
                        if (existing == null &&
                            !FreeTierLimits.canAddEntry(isUnlocked, ledger.entries.size)
                        ) {
                            paywalled = true
                            return@update ledger
                        }
                        previous = existing
                        previousAssetIntervals = asset.intervals
                        saved = entry
                        val entries = if (existing != null) {
                            ledger.entries.map { if (it.id == existing.id) entry else it }
                        } else {
                            ledger.entries + entry
                        }
                        val linkedId = current.intervalId
                        val updatedIntervals = if (linkedId != null) {
                            asset.intervals.map { interval ->
                                if (interval.id == linkedId) {
                                    DueDates.complete(interval, dateText) ?: interval
                                } else {
                                    interval
                                }
                            }
                        } else {
                            asset.intervals
                        }
                        val assets = if (linkedId != null) {
                            ledger.assets.map { item ->
                                if (item.id == assetId) item.copy(intervals = updatedIntervals) else item
                            }
                        } else {
                            ledger.assets
                        }
                        ledger.copy(entries = entries, assets = assets)
                    }
                    val savedEntry = saved
                    val name = assetName
                    when {
                        paywalled -> SaveOutcome.Paywall
                        name == null -> SaveOutcome.Missing
                        savedEntry == null -> SaveOutcome.Failed
                        else -> {
                            reminderScheduler.sync(updated)
                            SaveOutcome.Saved(savedEntry, previous, previousAssetIntervals, name)
                        }
                    }
                }.getOrElse { SaveOutcome.Failed }
            }
            when (outcome) {
                is SaveOutcome.Saved -> {
                    val entry = outcome.entry
                    previousEntry = outcome.previous
                    previousIntervals = outcome.previousIntervals
                    lastSavedEntryId = entry.id
                    deletedEntry = null
                    discardDraft()
                    val next = _uiState.value.copy(
                        loaded = true,
                        assetMissing = false,
                        assetName = outcome.assetName,
                        entryId = entry.id,
                        date = entry.date,
                        kind = entry.kind,
                        cost = entry.cost?.let(::costInputText) ?: "",
                        vendor = entry.vendor,
                        note = entry.note,
                        receiptPhotoRef = entry.receiptPhotoRef,
                        intervalId = entry.intervalId,
                        dateError = null,
                        costError = false,
                        receiptError = false,
                        busy = false,
                        hasUnsavedChanges = false,
                        message = EntryEditMessage.SAVED,
                    )
                    baseline = next
                    _uiState.value = next
                }
                SaveOutcome.Paywall -> mutate {
                    it.copy(busy = false, paywallBlocked = true)
                }
                SaveOutcome.Missing -> mutate {
                    it.copy(busy = false, assetMissing = true, loaded = true, message = EntryEditMessage.SAVE_FAILED)
                }
                SaveOutcome.Failed -> mutate {
                    it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED)
                }
            }
        }
    }

    /** Reverts the most recent save: restores the prior entry or removes the newly created one. */
    fun undoSave() {
        val savedId = lastSavedEntryId ?: return
        val before = previousEntry
        val beforeIntervals = previousIntervals
        if (_uiState.value.busy) return
        mutate { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val ok = withContext(ioDispatcher) {
                runCatching {
                    val updated = ledgerStore.update { ledger ->
                        val entries = if (before == null) {
                            ledger.entries.filterNot { it.id == savedId }
                        } else {
                            ledger.entries.map { if (it.id == savedId) before else it }
                        }
                        val assets = if (beforeIntervals != null) {
                            ledger.assets.map { asset ->
                                if (asset.id == assetId) {
                                    asset.copy(intervals = beforeIntervals)
                                } else {
                                    asset
                                }
                            }
                        } else {
                            ledger.assets
                        }
                        ledger.copy(entries = entries, assets = assets)
                    }
                    reminderScheduler.sync(updated)
                    true
                }.getOrDefault(false)
            }
            if (!ok) {
                mutate { it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED) }
                return@launch
            }
            lastSavedEntryId = null
            previousEntry = null
            previousIntervals = null
            if (before != null) {
                mutate {
                    it.copy(
                        entryId = before.id,
                        date = before.date,
                        kind = before.kind,
                        cost = before.cost?.let(::costInputText) ?: "",
                        vendor = before.vendor,
                        note = before.note,
                        receiptPhotoRef = before.receiptPhotoRef,
                        intervalId = before.intervalId,
                        dateError = null,
                        costError = false,
                        busy = false,
                        hasUnsavedChanges = false,
                        message = EntryEditMessage.RESTORED,
                    )
                }
            } else {
                mutate {
                    it.copy(
                        entryId = null,
                        busy = false,
                        hasUnsavedChanges = false,
                        message = EntryEditMessage.RESTORED,
                    )
                }
            }
        }
    }

    /** Deletes the stored entry, keeping a snapshot for [undoDelete]. */
    fun delete() {
        val current = _uiState.value
        val currentId = current.entryId ?: return
        if (current.busy) return
        mutate { it.copy(busy = true, showDeleteConfirm = false, message = null) }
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
                        runCatching { photoStore.cleanupOrphans(updated) }
                        found
                    }
                }.getOrElse { null }
            }
            if (deleted == null) {
                mutate { it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED) }
            } else {
                deletedEntry = deleted
                lastSavedEntryId = null
                previousEntry = null
                discardDraft()
                mutate { it.copy(busy = false, hasUnsavedChanges = false, message = EntryEditMessage.DELETED) }
            }
        }
    }

    /** Restores the entry removed by [delete]. */
    fun undoDelete() {
        val entry = deletedEntry ?: return
        if (_uiState.value.busy) return
        mutate { it.copy(busy = true, message = null) }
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
                mutate { it.copy(busy = false, message = EntryEditMessage.SAVE_FAILED) }
                return@launch
            }
            deletedEntry = null
            mutate {
                it.copy(
                    entryId = entry.id,
                    date = entry.date,
                    kind = entry.kind,
                    cost = entry.cost?.let(::costInputText) ?: "",
                    vendor = entry.vendor,
                    note = entry.note,
                    receiptPhotoRef = entry.receiptPhotoRef,
                    intervalId = entry.intervalId,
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
            val previousIntervals: List<ReminderInterval>?,
            val assetName: String,
        ) : SaveOutcome
        data object Paywall : SaveOutcome
        data object Missing : SaveOutcome
        data object Failed : SaveOutcome
    }

    companion object {
        private const val NEW_ENTRY = "__new__"
        private const val KEY_DRAFT_ASSET = "entry_edit_draft_asset"
        private const val KEY_DRAFT_ENTRY = "entry_edit_draft_entry"
        private const val KEY_DATE = "entry_edit_draft_date"
        private const val KEY_KIND = "entry_edit_draft_kind"
        private const val KEY_COST = "entry_edit_draft_cost"
        private const val KEY_VENDOR = "entry_edit_draft_vendor"
        private const val KEY_NOTE = "entry_edit_draft_note"
        private const val KEY_RECEIPT = "entry_edit_draft_receipt"
        private const val KEY_INTERVAL = "entry_edit_draft_interval"

        fun factory(
            assetId: String,
            entryId: String?,
            isUnlocked: Boolean,
            ledger: LedgerRepository,
            photos: PhotoRepository,
            reminders: ReminderSchedulerService,
            settingsStore: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            private fun build(handle: SavedStateHandle): EntryEditViewModel = EntryEditViewModel(
                assetId = assetId,
                entryId = entryId,
                isUnlocked = isUnlocked,
                ledgerStore = ledger,
                photoStore = photos,
                reminderScheduler = reminders,
                settingsStore = settingsStore,
                savedStateHandle = handle,
            )

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                build(SavedStateHandle()) as T

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                build(extras.createSavedStateHandle()) as T
        }
    }
}
