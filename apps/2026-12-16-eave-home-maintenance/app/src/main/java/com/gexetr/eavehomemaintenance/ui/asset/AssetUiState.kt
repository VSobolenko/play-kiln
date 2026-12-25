package com.gexetr.eavehomemaintenance.ui.asset

import androidx.compose.runtime.Immutable
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * The asset detail screen's immutable state. It is filled from disk by [AssetViewModel] and never
 * edits the ledger itself — every mutation goes through the ViewModel.
 */
@Immutable
data class AssetDetailUiState(
    val loaded: Boolean = false,
    val asset: Asset? = null,
    val entries: List<ServiceEntry> = emptyList(),
    val lastService: ServiceEntry? = null,
    val nextDueTask: DueTask? = null,
    val nextDueStatus: DueStatus = DueStatus.NONE,
    val warrantyStatus: DueStatus = DueStatus.NONE,
    val confirmBeforeDelete: Boolean = true,
    val showDeleteConfirm: Boolean = false,
    val canUndoDelete: Boolean = false,
    val message: AssetDetailMessage? = null,
)

/** One-shot feedback the detail screen renders as a snackbar; the next screen maps it to copy. */
enum class AssetDetailMessage {
    DELETED,
    RESTORED,
    ARCHIVED,
    UNARCHIVED,
    SAVE_FAILED,
}

/** One editable interval row in the add/edit asset form. */
@Immutable
data class IntervalDraft(
    val id: String? = null,
    val taskLabel: String = "",
    val intervalMonths: String = "12",
    val lastDoneDate: String = "",
    val nextDueDate: String = "",
    val enabled: Boolean = true,
    val taskError: Boolean = false,
    val monthsError: Boolean = false,
    val lastDoneError: Boolean = false,
    val nextDueError: Boolean = false,
)

/** The add/edit asset form's immutable state, including per-field validation flags. */
@Immutable
data class AssetEditUiState(
    val loaded: Boolean = false,
    val paywallBlocked: Boolean = false,
    val isNew: Boolean = true,
    val name: String = "",
    val typeLabel: String = "",
    val make: String = "",
    val model: String = "",
    val serial: String = "",
    val location: String = "",
    val notes: String = "",
    val installDate: String = "",
    val warrantyEnd: String = "",
    val photoRefs: List<String> = emptyList(),
    val intervals: List<IntervalDraft> = emptyList(),
    val nameError: Boolean = false,
    val installDateError: Boolean = false,
    val warrantyEndError: Boolean = false,
    val photoError: Boolean = false,
    val saving: Boolean = false,
    val saveError: Boolean = false,
    val savedAssetId: String? = null,
    val hasUnsavedChanges: Boolean = false,
    val confirmBeforeDelete: Boolean = true,
    val pendingIntervalRemovalIndex: Int? = null,
    val cameraUnavailable: Boolean = false,
    val validationFailed: Boolean = false,
)

/**
 * The free-tier boundary as pure functions, so the rule can be unit-tested without Android.
 *
 * Free: up to [MAX_FREE_ASSETS] assets, nameplate/receipt photos, and one service entry.
 * Unlock: unlimited assets and entries, recurring reminders (scheduling/notifications),
 * and formatted PDF/CSV export. Manual backup/restore and CSV/paste import are free.
 */
object FreeTierLimits {
    const val MAX_FREE_ASSETS: Int = 4
    const val MAX_FREE_PHOTOS: Int = Int.MAX_VALUE
    const val MAX_FREE_ENTRIES: Int = 1

    fun canAddAsset(isUnlocked: Boolean, assetCount: Int): Boolean =
        isUnlocked || assetCount < MAX_FREE_ASSETS

    fun canAddPhoto(isUnlocked: Boolean): Boolean = true

    fun canAddEntry(isUnlocked: Boolean, entryCount: Int): Boolean =
        isUnlocked || entryCount < MAX_FREE_ENTRIES

    fun canAddReminder(isUnlocked: Boolean): Boolean = isUnlocked

    fun canExport(isUnlocked: Boolean): Boolean = isUnlocked

    fun shouldBlockNewAssetForm(assetId: String?, isUnlocked: Boolean, assetCount: Int): Boolean =
        assetId == null && !canAddAsset(isUnlocked, assetCount)
}

/** Strict ISO calendar-date validation shared by the asset and entry forms. */
object DateInputs {
    private val ISO_DATE = Regex("""^\d{4}-\d{2}-\d{2}$""")

    fun isValidIsoDate(value: String): Boolean {
        val trimmed = value.trim()
        if (!ISO_DATE.matches(trimmed)) return false
        return try {
            LocalDate.parse(trimmed)
            true
        } catch (_: DateTimeParseException) {
            false
        }
    }

    fun optionalDateIsValid(value: String): Boolean =
        value.isBlank() || isValidIsoDate(value)

    fun normalizeOptional(value: String): String? =
        value.trim().takeIf { it.isNotEmpty() }
}
