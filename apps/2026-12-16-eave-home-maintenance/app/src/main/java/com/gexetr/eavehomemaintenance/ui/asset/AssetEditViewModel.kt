package com.gexetr.eavehomemaintenance.ui.asset

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.gexetr.eavehomemaintenance.data.LedgerStore
import com.gexetr.eavehomemaintenance.data.PhotoStore
import com.gexetr.eavehomemaintenance.data.ReminderScheduler
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Add/edit asset form state holder.
 *
 * Free-tier gate: adding a second asset while locked replaces the form with an unlock prompt (the
 * ViewModel also refuses to save in that state). Photos and intervals are gated separately: the form
 * stays usable, their add controls route to the unlock impression, and existing values are kept.
 */
class AssetEditViewModel(
    private val assetId: String?,
    private val isUnlocked: Boolean,
    private val ledgerStore: LedgerStore,
    private val photoStore: PhotoStore,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetEditUiState())
    val uiState: StateFlow<AssetEditUiState> = _uiState.asStateFlow()

    init {
        val ledger = ledgerStore.load()
        val existing = assetId?.let { id -> ledger.assets.firstOrNull { it.id == id } }
        val blocked = FreeTierLimits.shouldBlockNewAssetForm(
            assetId = assetId,
            isUnlocked = isUnlocked,
            assetCount = ledger.assets.size,
        )
        _uiState.value = if (existing != null) {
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
        val uri = runCatching { photoStore.newCameraUri() }.getOrNull() ?: return null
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
            photoStore.delete(ref)
        }
    }

    /** Copies the captured/picked image into app-private storage and appends the ref. */
    fun addPhotoFromUri(uri: Uri): Boolean {
        if (!isUnlocked) return false
        val ref = photoStore.importFromUri(uri)
        if (ref == null) {
            _uiState.update { it.copy(photoError = true) }
            return false
        }
        _uiState.update { it.copy(photoRefs = it.photoRefs + ref, photoError = false) }
        return true
    }

    fun removePhoto(ref: String) {
        photoStore.delete(ref)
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
     * Validates and persists the asset. Returns true when the ledger was updated; the screen then
     * navigates through [AssetEditUiState.savedAssetId]. A new asset creates the default home when
     * the ledger has none yet.
     */
    fun save(defaultHomeLabel: String): Boolean {
        val current = _uiState.value
        if (current.paywallBlocked) return false
        val ledger = ledgerStore.load()
        val existing = assetId?.let { id -> ledger.assets.firstOrNull { it.id == id } }
        if (existing == null && !FreeTierLimits.canAddAsset(isUnlocked, ledger.assets.size)) {
            _uiState.update { it.copy(paywallBlocked = true) }
            return false
        }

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
                )
            }
            return false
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
        val updatedLedger = ledger.copy(homes = homes, assets = assets)
        ledgerStore.save(updatedLedger)
        reminderScheduler.sync(updatedLedger)
        _uiState.update {
            it.copy(
                loaded = true,
                paywallBlocked = false,
                isNew = false,
                name = updatedAsset.name,
                typeLabel = updatedAsset.typeLabel,
                make = updatedAsset.make,
                model = updatedAsset.model,
                serial = updatedAsset.serial,
                installDate = updatedAsset.installDate.orEmpty(),
                warrantyEnd = updatedAsset.warrantyEnd.orEmpty(),
                intervals = validatedIntervals,
                nameError = false,
                installDateError = false,
                warrantyEndError = false,
                photoError = false,
                savedAssetId = newId,
            )
        }
        return true
    }

    companion object {
        fun factory(context: Context, assetId: String?, isUnlocked: Boolean): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AssetEditViewModel(
                        assetId = assetId,
                        isUnlocked = isUnlocked,
                        ledgerStore = LedgerStore(appContext),
                        photoStore = PhotoStore(appContext),
                        reminderScheduler = ReminderScheduler(appContext),
                    ) as T
            }
        }
    }
}
