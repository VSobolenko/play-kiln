package com.gexetr.eavehomemaintenance.ui.asset

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.Ledger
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
 * Free-tier gate: adding a second asset while locked replaces the form with an unlock prompt (the
 * ViewModel also refuses to save in that state). Photos and intervals are gated separately: the form
 * stays usable, their add controls route to the unlock impression, and existing values are kept.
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
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetEditUiState())
    val uiState: StateFlow<AssetEditUiState> = _uiState.asStateFlow()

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
                    AssetEditUiState(
                        loaded = true,
                        paywallBlocked = false,
                        isNew = false,
                        name = existing.name,
                        typeLabel = existing.typeLabel,
                        make = existing.make,
                        model = existing.model,
                        serial = existing.serial,
                        installDate = existing.installDate.orEmpty(),
                        warrantyEnd = existing.warrantyEnd.orEmpty(),
                        photoRefs = existing.photoRefs,
                        intervals = existing.intervals.map { interval ->
                            IntervalDraft(
                                id = interval.id,
                                taskLabel = interval.taskLabel,
                                intervalMonths = interval.intervalMonths.toString(),
                                lastDoneDate = interval.lastDoneDate.orEmpty(),
                            )
                        },
                    )
                } else {
                    AssetEditUiState(loaded = true, paywallBlocked = blocked, isNew = true)
                }
            }
            _uiState.value = initial
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = false) }

    fun onTypeChange(value: String) = _uiState.update { it.copy(typeLabel = value) }

    fun onMakeChange(value: String) = _uiState.update { it.copy(make = value) }

    fun onModelChange(value: String) = _uiState.update { it.copy(model = value) }

    fun onSerialChange(value: String) = _uiState.update { it.copy(serial = value) }

    fun onInstallDateChange(value: String) =
        _uiState.update { it.copy(installDate = value, installDateError = false) }

    fun onWarrantyEndChange(value: String) =
        _uiState.update { it.copy(warrantyEnd = value, warrantyEndError = false) }

    private var pendingCameraRef: String? = null

    /** Creates the camera target URI in app-private storage, or null when the caller is locked. */
    fun newCameraUri(): Uri? {
        if (!isUnlocked) return null
        val uriString = runCatching { photoStore.newCameraUriString() }.getOrNull() ?: return null
        val uri = Uri.parse(uriString)
        pendingCameraRef = uri.lastPathSegment?.takeIf { photoStore.fileFor(it) != null }
        return uri
    }

    /** Records the camera result: appends the captured ref on success, removes the empty file otherwise. */
    fun onCameraResult(success: Boolean) {
        val ref = pendingCameraRef
        pendingCameraRef = null
        if (ref == null) return
        if (success) {
            _uiState.update { it.copy(photoRefs = it.photoRefs + ref, photoError = false) }
        } else {
            viewModelScope.launch(ioDispatcher) { runCatching { photoStore.delete(ref) } }
        }
    }

    /** Copies the captured/picked image into app-private storage and appends the ref. */
    fun addPhotoFromUri(uri: Uri) {
        if (!isUnlocked) return
        viewModelScope.launch {
            val ref = withContext(ioDispatcher) {
                runCatching { photoStore.importFromUriString(uri.toString()) }.getOrNull()
            }
            if (ref == null) {
                _uiState.update { it.copy(photoError = true) }
            } else {
                _uiState.update { it.copy(photoRefs = it.photoRefs + ref, photoError = false) }
            }
        }
    }

    fun removePhoto(ref: String) {
        // The file is not deleted here: an existing photo ref may belong to the saved ledger and
        // removing it from the draft must not destroy it if the user backs out. Unreferenced files
        // are reclaimed by PhotoRepository.cleanupOrphans after the grace window.
        _uiState.update { it.copy(photoRefs = it.photoRefs.filterNot { it == ref }, photoError = false) }
    }

    fun addInterval() {
        if (!isUnlocked) return
        _uiState.update { it.copy(intervals = it.intervals + IntervalDraft()) }
    }

    fun removeInterval(index: Int) {
        if (!isUnlocked) return
        _uiState.update { state ->
            state.copy(intervals = state.intervals.filterIndexed { i, _ -> i != index })
        }
    }

    fun onIntervalTaskChange(index: Int, value: String) =
        updateInterval(index) { it.copy(taskLabel = value, taskError = false) }

    fun onIntervalMonthsChange(index: Int, value: String) =
        updateInterval(index) { it.copy(intervalMonths = value, monthsError = false) }

    fun setIntervalMonthsPreset(index: Int, months: Int) =
        updateInterval(index) { it.copy(intervalMonths = months.toString(), monthsError = false) }

    fun onIntervalLastDoneChange(index: Int, value: String) =
        updateInterval(index) { it.copy(lastDoneDate = value, lastDoneError = false) }

    private fun updateInterval(index: Int, transform: (IntervalDraft) -> IntervalDraft) {
        _uiState.update { state ->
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
            draft.copy(
                taskError = taskInvalid,
                monthsError = monthsInvalid,
                lastDoneError = lastDoneInvalid,
            )
        }
        val intervalsInvalid = validatedIntervals.any {
            it.taskError || it.monthsError || it.lastDoneError
        }
        if (nameInvalid || installInvalid || warrantyInvalid || intervalsInvalid) {
            _uiState.update {
                it.copy(
                    nameError = nameInvalid,
                    installDateError = installInvalid,
                    warrantyEndError = warrantyInvalid,
                    intervals = validatedIntervals,
                    saveError = false,
                )
            }
            return
        }

        _uiState.update { it.copy(saving = true, saveError = false) }
        viewModelScope.launch {
            val outcome = withContext(ioDispatcher) {
                runCatching {
                    var paywalled = false
                    var savedAsset: Asset? = null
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
                            )
                        }
                        val updatedAsset = Asset(
                            id = newId,
                            homeId = homeId,
                            name = current.name.trim(),
                            typeLabel = current.typeLabel.trim(),
                            make = current.make.trim(),
                            model = current.model.trim(),
                            serial = current.serial.trim(),
                            installDate = DateInputs.normalizeOptional(current.installDate),
                            warrantyEnd = DateInputs.normalizeOptional(current.warrantyEnd),
                            photoRefs = current.photoRefs,
                            intervals = intervals,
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
                    _uiState.update {
                        it.copy(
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
                            installDate = saved.installDate.orEmpty(),
                            warrantyEnd = saved.warrantyEnd.orEmpty(),
                            photoRefs = saved.photoRefs,
                            intervals = validatedIntervals,
                            nameError = false,
                            installDateError = false,
                            warrantyEndError = false,
                            photoError = false,
                            savedAssetId = saved.id,
                        )
                    }
                }
                SaveOutcome.Paywall -> _uiState.update {
                    it.copy(saving = false, paywallBlocked = true, saveError = false)
                }
                SaveOutcome.Failed -> _uiState.update {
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
        fun factory(
            assetId: String?,
            isUnlocked: Boolean,
            ledger: LedgerRepository,
            photos: PhotoRepository,
            reminders: ReminderSchedulerService,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AssetEditViewModel(
                assetId = assetId,
                isUnlocked = isUnlocked,
                ledgerStore = ledger,
                photoStore = photos,
                reminderScheduler = reminders,
            ) as T
        }
    }
}
