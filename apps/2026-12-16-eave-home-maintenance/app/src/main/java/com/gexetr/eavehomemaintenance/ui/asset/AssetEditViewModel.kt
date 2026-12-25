package com.gexetr.eavehomemaintenance.ui.asset

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Add/edit asset form state holder.
 *
 * Free-tier gate: a new asset beyond [FreeTierLimits.MAX_FREE_ASSETS] replaces the form with the
 * unlock prompt (the ViewModel also refuses to save in that state). Photos are free. Reminder
 * intervals are paid: existing intervals remain visible and preserved while locked, but creating,
 * editing or removing them requires the unlock.
 *
 * All ledger reads/writes and photo imports run on the IO dispatcher; state updates happen on main.
 */
class AssetEditViewModel(
    private val assetId: String?,
    private val isUnlocked: Boolean,
    private val ledgerStore: LedgerRepository,
    private val photoStore: PhotoRepository,
    private val reminderScheduler: ReminderSchedulerService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetEditUiState())
    val uiState: StateFlow<AssetEditUiState> = _uiState.asStateFlow()

    private var archivedAt: Long? = null
    private var baseline: AssetEditUiState? = null

    init {
        viewModelScope.launch {
            val initial = withContext(ioDispatcher) {
                val ledger = ledgerStore.load()
                val existing = assetId?.let { id -> ledger.assets.firstOrNull { it.id == id } }
                val blocked = FreeTierLimits.shouldBlockNewAssetForm(
                    assetId = assetId,
                    isUnlocked = isUnlocked,
                    assetCount = ledger.assets.size,
                )
                if (existing != null) {
                    archivedAt = existing.archivedAt
                    AssetEditUiState(
                        loaded = true,
                        paywallBlocked = false,
                        isNew = false,
                        name = existing.name,
                        typeLabel = existing.typeLabel,
                        make = existing.make,
                        model = existing.model,
                        serial = existing.serial,
                        location = existing.location,
                        notes = existing.notes,
                        installDate = existing.installDate.orEmpty(),
                        warrantyEnd = existing.warrantyEnd.orEmpty(),
                        photoRefs = existing.photoRefs,
                        intervals = existing.intervals.map { interval ->
                            IntervalDraft(
                                id = interval.id,
                                taskLabel = interval.taskLabel,
                                intervalMonths = interval.intervalMonths.toString(),
                                lastDoneDate = interval.lastDoneDate.orEmpty(),
                                nextDueDate = interval.nextDueDate.orEmpty(),
                                enabled = interval.enabled,
                            )
                        },
                    )
                } else {
                    AssetEditUiState(loaded = true, paywallBlocked = blocked, isNew = true)
                }
            }
            val restored = restoreDraft(initial)
            baseline = restored.copy(hasUnsavedChanges = false)
            _uiState.value = restored.copy(hasUnsavedChanges = differsFromBaseline(restored))
        }
    }

    private fun mutate(transform: (AssetEditUiState) -> AssetEditUiState) {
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

    /** Restores a typed draft after process death, keyed to the asset being edited. */
    private fun restoreDraft(initial: AssetEditUiState): AssetEditUiState {
        val savedAsset = savedStateHandle.get<String>(KEY_DRAFT_ASSET_ID) ?: return initial
        if (savedAsset != (assetId ?: NEW_ASSET)) return initial
        val name = savedStateHandle.get<String>(KEY_NAME) ?: return initial
        val intervalsEncoded: List<String> = savedStateHandle.get<ArrayList<String>>(KEY_INTERVALS)
            ?: arrayListOf()
        val photos: List<String> = savedStateHandle.get<ArrayList<String>>(KEY_PHOTOS)
            ?: arrayListOf()
        return initial.copy(
            name = name,
            typeLabel = savedStateHandle.get<String>(KEY_TYPE) ?: initial.typeLabel,
            make = savedStateHandle.get<String>(KEY_MAKE) ?: initial.make,
            model = savedStateHandle.get<String>(KEY_MODEL) ?: initial.model,
            serial = savedStateHandle.get<String>(KEY_SERIAL) ?: initial.serial,
            location = savedStateHandle.get<String>(KEY_LOCATION) ?: initial.location,
            notes = savedStateHandle.get<String>(KEY_NOTES) ?: initial.notes,
            installDate = savedStateHandle.get<String>(KEY_INSTALL) ?: initial.installDate,
            warrantyEnd = savedStateHandle.get<String>(KEY_WARRANTY) ?: initial.warrantyEnd,
            photoRefs = if (savedStateHandle.contains(KEY_PHOTOS)) photos else initial.photoRefs,
            intervals = if (savedStateHandle.contains(KEY_INTERVALS)) {
                intervalsEncoded.mapNotNull(::decodeInterval)
            } else {
                initial.intervals
            },
        )
    }

    private fun persistDraft(state: AssetEditUiState) {
        savedStateHandle[KEY_DRAFT_ASSET_ID] = assetId ?: NEW_ASSET
        savedStateHandle[KEY_NAME] = state.name
        savedStateHandle[KEY_TYPE] = state.typeLabel
        savedStateHandle[KEY_MAKE] = state.make
        savedStateHandle[KEY_MODEL] = state.model
        savedStateHandle[KEY_SERIAL] = state.serial
        savedStateHandle[KEY_LOCATION] = state.location
        savedStateHandle[KEY_NOTES] = state.notes
        savedStateHandle[KEY_INSTALL] = state.installDate
        savedStateHandle[KEY_WARRANTY] = state.warrantyEnd
        savedStateHandle[KEY_PHOTOS] = ArrayList(state.photoRefs)
        savedStateHandle[KEY_INTERVALS] = ArrayList(state.intervals.map(::encodeInterval))
    }

    /** Clears the process-death draft after discard or a completed save. */
    fun discardDraft() {
        listOf(
            KEY_DRAFT_ASSET_ID, KEY_NAME, KEY_TYPE, KEY_MAKE, KEY_MODEL, KEY_SERIAL,
            KEY_LOCATION, KEY_NOTES, KEY_INSTALL, KEY_WARRANTY, KEY_PHOTOS, KEY_INTERVALS,
        ).forEach { savedStateHandle.remove<Any>(it) }
    }

    private fun encodeInterval(draft: IntervalDraft): String = listOf(
        draft.id.orEmpty(),
        draft.taskLabel,
        draft.intervalMonths,
        draft.lastDoneDate,
        draft.nextDueDate,
        draft.enabled.toString(),
    ).joinToString(SEP)

    private fun decodeInterval(raw: String): IntervalDraft? {
        val parts = raw.split(SEP)
        if (parts.size < 6) return null
        return IntervalDraft(
            id = parts[0].takeIf { it.isNotEmpty() },
            taskLabel = parts[1],
            intervalMonths = parts[2],
            lastDoneDate = parts[3],
            nextDueDate = parts[4],
            enabled = parts[5].toBooleanStrictOrNull() ?: true,
        )
    }

    private fun differsFromBaseline(state: AssetEditUiState): Boolean {
        val base = baseline ?: return false
        return state.name != base.name ||
            state.typeLabel != base.typeLabel ||
            state.make != base.make ||
            state.model != base.model ||
            state.serial != base.serial ||
            state.location != base.location ||
            state.notes != base.notes ||
            state.installDate != base.installDate ||
            state.warrantyEnd != base.warrantyEnd ||
            state.photoRefs != base.photoRefs ||
            state.intervals != base.intervals
    }

    fun onNameChange(value: String) =
        mutate { it.copy(name = value, nameError = false) }

    fun onTypeChange(value: String) = mutate { it.copy(typeLabel = value) }

    fun onMakeChange(value: String) = mutate { it.copy(make = value) }

    fun onModelChange(value: String) = mutate { it.copy(model = value) }

    fun onSerialChange(value: String) = mutate { it.copy(serial = value) }

    fun onLocationChange(value: String) = mutate { it.copy(location = value) }

    fun onNotesChange(value: String) = mutate { it.copy(notes = value) }

    fun onInstallDateChange(value: String) =
        mutate { it.copy(installDate = value, installDateError = false) }

    fun onWarrantyEndChange(value: String) =
        mutate { it.copy(warrantyEnd = value, warrantyEndError = false) }

    private var pendingCameraRef: String? = null

    /** Creates the camera target URI in app-private storage. Camera photos are free. */
    fun newCameraUri(): Uri? {
        val uriString = runCatching { photoStore.newCameraUriString() }.getOrNull() ?: return null
        val uri = Uri.parse(uriString)
        pendingCameraRef = uri.lastPathSegment?.takeIf { photoStore.fileFor(it) != null }
        return uri
    }

    /** Records the camera result: appends the captured ref on success, cleans up on cancel. */
    fun onCameraResult(success: Boolean) {
        val ref = pendingCameraRef
        pendingCameraRef = null
        if (ref == null) return
        if (success) {
            mutate { it.copy(photoRefs = it.photoRefs + ref, photoError = false) }
        } else {
            viewModelScope.launch(ioDispatcher) { runCatching { photoStore.delete(ref) } }
        }
    }

    /** Copies the picked image into app-private storage and appends the ref. Photos are free. */
    fun addPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val ref = withContext(ioDispatcher) {
                runCatching { photoStore.importFromUriString(uri.toString()) }.getOrNull()
            }
            if (ref == null) {
                mutate { it.copy(photoError = true) }
            } else {
                mutate { it.copy(photoRefs = it.photoRefs + ref, photoError = false) }
            }
        }
    }

    fun cameraUnavailableShown() {
        mutate { it.copy(cameraUnavailable = true) }
    }

    fun cameraUnavailableConsumed() {
        mutate { it.copy(cameraUnavailable = false) }
    }

    fun removePhoto(ref: String) {
        // The file is not deleted here: an existing photo ref may belong to the saved ledger and
        // removing it from the draft must not destroy it if the user backs out. Unreferenced files
        // are reclaimed by PhotoRepository.cleanupOrphans after the grace window.
        mutate { it.copy(photoRefs = it.photoRefs.filterNot { it == ref }, photoError = false) }
    }

    fun addInterval() {
        if (!isUnlocked) return
        mutate { it.copy(intervals = it.intervals + IntervalDraft()) }
    }

    fun requestRemoveInterval(index: Int) {
        if (!isUnlocked) return
        val current = _uiState.value
        if (index !in current.intervals.indices) return
        if (current.confirmBeforeDelete) {
            mutate { it.copy(pendingIntervalRemovalIndex = index) }
        } else {
            removeInterval(index)
        }
    }

    fun dismissIntervalRemoval() {
        mutate { it.copy(pendingIntervalRemovalIndex = null) }
    }

    fun confirmIntervalRemoval() {
        val index = _uiState.value.pendingIntervalRemovalIndex ?: return
        mutate { it.copy(pendingIntervalRemovalIndex = null) }
        removeInterval(index)
    }

    private fun removeInterval(index: Int) {
        if (!isUnlocked) return
        mutate { state ->
            state.copy(
                intervals = state.intervals.filterIndexed { i, _ -> i != index },
            )
        }
    }

    fun onIntervalTaskChange(index: Int, value: String) {
        if (!isUnlocked) return
        updateInterval(index) { it.copy(taskLabel = value, taskError = false) }
    }

    fun onIntervalMonthsChange(index: Int, value: String) {
        if (!isUnlocked) return
        updateInterval(index) { it.copy(intervalMonths = value, monthsError = false) }
    }

    fun setIntervalMonthsPreset(index: Int, months: Int) {
        if (!isUnlocked) return
        updateInterval(index) { it.copy(intervalMonths = months.toString(), monthsError = false) }
    }

    fun onIntervalLastDoneChange(index: Int, value: String) {
        if (!isUnlocked) return
        updateInterval(index) { it.copy(lastDoneDate = value, lastDoneError = false) }
    }

    fun onIntervalNextDueChange(index: Int, value: String) {
        if (!isUnlocked) return
        updateInterval(index) { it.copy(nextDueDate = value, nextDueError = false) }
    }

    fun onIntervalEnabledChange(index: Int, enabled: Boolean) {
        if (!isUnlocked) return
        updateInterval(index) { it.copy(enabled = enabled) }
    }

    private fun updateInterval(index: Int, transform: (IntervalDraft) -> IntervalDraft) {
        mutate { state ->
            if (index !in state.intervals.indices) {
                state
            } else {
                state.copy(
                    intervals = state.intervals.mapIndexed { i, draft ->
                        if (i == index) transform(draft) else draft
                    },
                )
            }
        }
    }

    /**
     * Validates and persists the asset on IO. On success [AssetEditUiState.savedAssetId] is set and
     * the screen navigates to the asset; on a write failure the form stays open with
     * [AssetEditUiState.saveError] set. A new asset creates the default home when the ledger has
     * none yet.
     */
    fun save(defaultHomeLabel: String) {
        val current = _uiState.value
        if (current.paywallBlocked || current.saving || !current.loaded) return

        val nameInvalid = current.name.trim().isEmpty()
        val installInvalid = !DateInputs.optionalDateIsValid(current.installDate)
        val warrantyInvalid = !DateInputs.optionalDateIsValid(current.warrantyEnd)
        val validatedIntervals = current.intervals.map { draft ->
            val taskInvalid = draft.taskLabel.trim().isEmpty()
            val months = draft.intervalMonths.trim().toIntOrNull()
            val monthsInvalid = months == null || months !in 1..120
            val lastDoneInvalid = !DateInputs.optionalDateIsValid(draft.lastDoneDate)
            val nextDueInvalid = !DateInputs.optionalDateIsValid(draft.nextDueDate)
            draft.copy(
                taskError = taskInvalid,
                monthsError = monthsInvalid,
                lastDoneError = lastDoneInvalid,
                nextDueError = nextDueInvalid,
            )
        }
        val intervalsInvalid = validatedIntervals.any {
            it.taskError || it.monthsError || it.lastDoneError || it.nextDueError
        }
        if (nameInvalid || installInvalid || warrantyInvalid || intervalsInvalid) {
            mutate {
                it.copy(
                    nameError = nameInvalid,
                    installDateError = installInvalid,
                    warrantyEndError = warrantyInvalid,
                    intervals = validatedIntervals,
                    saveError = false,
                    validationFailed = true,
                )
            }
            return
        }

        mutate { it.copy(saving = true, saveError = false) }
        viewModelScope.launch {
            val outcome = withContext(ioDispatcher) {
                runCatching {
                    var paywalled = false
                    var savedAsset: Asset? = null
                    val frozen = _uiState.value
                    val updatedLedger = ledgerStore.update { ledger ->
                        val existing = assetId?.let { id -> ledger.assets.firstOrNull { it.id == id } }
                        if (existing == null && !FreeTierLimits.canAddAsset(isUnlocked, ledger.assets.size)) {
                            paywalled = true
                            return@update ledger
                        }
                        val newId = existing?.id ?: UUID.randomUUID().toString()
                        val homes: List<Home>
                        val homeId: String
                        if (existing != null) {
                            homes = ledger.homes
                            homeId = existing.homeId
                        } else {
                            val firstHome = ledger.homes.firstOrNull()
                            if (firstHome != null) {
                                homes = ledger.homes
                                homeId = firstHome.id
                            } else {
                                val created = Home(
                                    id = UUID.randomUUID().toString(),
                                    label = defaultHomeLabel.trim(),
                                    createdAt = System.currentTimeMillis(),
                                )
                                homes = ledger.homes + created
                                homeId = created.id
                            }
                        }
                        val intervals = validatedIntervals.map { draft ->
                            ReminderInterval(
                                id = draft.id ?: UUID.randomUUID().toString(),
                                assetId = newId,
                                taskLabel = draft.taskLabel.trim(),
                                intervalMonths = draft.intervalMonths.trim().toInt(),
                                lastDoneDate = DateInputs.normalizeOptional(draft.lastDoneDate),
                                nextDueDate = DateInputs.normalizeOptional(draft.nextDueDate),
                                enabled = draft.enabled,
                            )
                        }
                        val updatedAsset = Asset(
                            id = newId,
                            homeId = homeId,
                            name = frozen.name.trim(),
                            typeLabel = frozen.typeLabel.trim(),
                            make = frozen.make.trim(),
                            model = frozen.model.trim(),
                            serial = frozen.serial.trim(),
                            installDate = DateInputs.normalizeOptional(frozen.installDate),
                            warrantyEnd = DateInputs.normalizeOptional(frozen.warrantyEnd),
                            photoRefs = frozen.photoRefs,
                            intervals = intervals,
                            location = frozen.location.trim(),
                            notes = frozen.notes.trim(),
                            archivedAt = if (existing != null) existing.archivedAt else archivedAt,
                        )
                        val assets = if (existing != null) {
                            ledger.assets.map { if (it.id == existing.id) updatedAsset else it }
                        } else {
                            ledger.assets + updatedAsset
                        }
                        savedAsset = updatedAsset
                        ledger.copy(homes = homes, assets = assets)
                    }
                    if (paywalled) {
                        SaveOutcome.Paywall
                    } else {
                        val saved = savedAsset ?: throw IllegalStateException("Asset was not saved")
                        reminderScheduler.sync(updatedLedger)
                        SaveOutcome.Saved(saved)
                    }
                }.getOrElse { SaveOutcome.Failed }
            }
            when (outcome) {
                is SaveOutcome.Saved -> {
                    val saved = outcome.asset
                    discardDraft()
                    archivedAt = saved.archivedAt
                    val nextState = _uiState.value.copy(
                        loaded = true,
                        paywallBlocked = false,
                        saving = false,
                        saveError = false,
                        isNew = false,
                        name = saved.name,
                        typeLabel = saved.typeLabel,
                        make = saved.make,
                        model = saved.model,
                        serial = saved.serial,
                        location = saved.location,
                        notes = saved.notes,
                        installDate = saved.installDate.orEmpty(),
                        warrantyEnd = saved.warrantyEnd.orEmpty(),
                        photoRefs = saved.photoRefs,
                        intervals = validatedIntervals,
                        nameError = false,
                        installDateError = false,
                        warrantyEndError = false,
                        photoError = false,
                        savedAssetId = saved.id,
                        hasUnsavedChanges = false,
                        pendingIntervalRemovalIndex = null,
                        validationFailed = false,
                    )
                    baseline = nextState
                    _uiState.value = nextState
                }
                SaveOutcome.Paywall -> mutate {
                    it.copy(saving = false, paywallBlocked = true, saveError = false)
                }
                SaveOutcome.Failed -> mutate {
                    it.copy(saving = false, saveError = true)
                }
            }
        }
    }

    private sealed interface SaveOutcome {
        data class Saved(val asset: Asset) : SaveOutcome
        data object Paywall : SaveOutcome
        data object Failed : SaveOutcome
    }

    companion object {
        private const val NEW_ASSET = "__new__"
        private const val SEP = "\u001F"
        private const val KEY_DRAFT_ASSET_ID = "asset_edit_draft_asset"
        private const val KEY_NAME = "asset_edit_draft_name"
        private const val KEY_TYPE = "asset_edit_draft_type"
        private const val KEY_MAKE = "asset_edit_draft_make"
        private const val KEY_MODEL = "asset_edit_draft_model"
        private const val KEY_SERIAL = "asset_edit_draft_serial"
        private const val KEY_LOCATION = "asset_edit_draft_location"
        private const val KEY_NOTES = "asset_edit_draft_notes"
        private const val KEY_INSTALL = "asset_edit_draft_install"
        private const val KEY_WARRANTY = "asset_edit_draft_warranty"
        private const val KEY_PHOTOS = "asset_edit_draft_photos"
        private const val KEY_INTERVALS = "asset_edit_draft_intervals"

        fun factory(
            assetId: String?,
            isUnlocked: Boolean,
            ledger: LedgerRepository,
            photos: PhotoRepository,
            reminders: ReminderSchedulerService,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            private fun build(handle: SavedStateHandle): AssetEditViewModel = AssetEditViewModel(
                assetId = assetId,
                isUnlocked = isUnlocked,
                ledgerStore = ledger,
                photoStore = photos,
                reminderScheduler = reminders,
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
