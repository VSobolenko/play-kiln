package com.gexetr.eavehomemaintenance.ui.home

import androidx.compose.runtime.Immutable
import com.gexetr.eavehomemaintenance.data.AppSettings
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.domain.Ledger
import java.time.LocalDate

/** How many assets the free tier allows before the unlock is required. */
const val FREE_TIER_ASSET_LIMIT: Int = 4

/** Transient user-facing messages the home screen can show in its snackbar. */
enum class HomeMessage {
    ASSET_LIMIT_REACHED,
}

/** One asset row on the home screen, with its next maintenance due state precomputed. */
@Immutable
data class HomeAssetUi(
    val id: String,
    val name: String,
    val typeLabel: String,
    val make: String = "",
    val model: String = "",
    val serial: String = "",
    val installDate: String? = null,
    val warrantyEnd: String? = null,
    val nextDueDate: LocalDate? = null,
    val nextTaskLabel: String? = null,
    val nextTaskIsWarranty: Boolean = false,
    val nextDueStatus: DueStatus = DueStatus.NONE,
    val hasPhoto: Boolean = false,
    val intervalCount: Int = 0,
    val entryCount: Int = 0,
)

@Immutable
data class HomeUiState(
    val isLoaded: Boolean = false,
    val homeLabel: String = "",
    val assets: List<HomeAssetUi> = emptyList(),
    val dueTasks: List<DueTask> = emptyList(),
    val overdueCount: Int = 0,
    val dueSoonCount: Int = 0,
    val entriesCount: Int = 0,
    val dueSoonDays: Int = 30,
    val assetLimitReached: Boolean = false,
    val snackbarMessage: HomeMessage? = null,
)

/**
 * Pure mapping from the persisted ledger and settings to everything the home screen draws.
 *
 * Kept as a top-level function so the aggregation rules (due counts, per-asset next due state,
 * free-tier limit) are testable without Android, a ViewModel or a coroutine dispatcher.
 */
fun buildHomeUiState(
    ledger: Ledger,
    settings: AppSettings,
    today: LocalDate = LocalDate.now(),
): HomeUiState {
    val tasks = DueDates.tasks(ledger, today, settings.dueSoonDays)
    val statuses = tasks.map { DueDates.status(it.dueDate, today, settings.dueSoonDays) }
    val overdueCount = statuses.count { it == DueStatus.OVERDUE }
    val dueSoonCount = statuses.count { it == DueStatus.DUE_SOON }
    val entriesByAsset = ledger.entries.groupingBy { it.assetId }.eachCount()

    val assets = ledger.assets.map { asset ->
        val assetTasks = tasks.filter { it.assetId == asset.id }
        val nextTask = assetTasks.firstOrNull { it.dueDate != null } ?: assetTasks.firstOrNull()
        val nextTaskStatus = DueDates.status(nextTask?.dueDate, today, settings.dueSoonDays)
        HomeAssetUi(
            id = asset.id,
            name = asset.name,
            typeLabel = asset.typeLabel,
            make = asset.make,
            model = asset.model,
            serial = asset.serial,
            installDate = asset.installDate,
            warrantyEnd = asset.warrantyEnd,
            nextDueDate = nextTask?.dueDate,
            nextTaskLabel = nextTask?.taskLabel,
            nextTaskIsWarranty = nextTask?.isWarranty == true,
            nextDueStatus = nextTaskStatus,
            hasPhoto = asset.photoRefs.isNotEmpty(),
            intervalCount = asset.intervals.size,
            entryCount = entriesByAsset[asset.id] ?: 0,
        )
    }

    return HomeUiState(
        isLoaded = true,
        homeLabel = ledger.homes.firstOrNull()?.label?.trim().orEmpty(),
        assets = assets,
        dueTasks = tasks,
        overdueCount = overdueCount,
        dueSoonCount = dueSoonCount,
        entriesCount = ledger.entries.size,
        dueSoonDays = settings.dueSoonDays,
        assetLimitReached = ledger.assets.size >= FREE_TIER_ASSET_LIMIT,
        snackbarMessage = null,
    )
}
