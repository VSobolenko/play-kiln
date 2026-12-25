package com.gexetr.eavehomemaintenance.ui.home

import androidx.compose.runtime.Immutable
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import com.gexetr.eavehomemaintenance.domain.StoreRecovery
import com.gexetr.eavehomemaintenance.ui.asset.FreeTierLimits
import java.time.LocalDate

/** Transient user-facing messages the home screen can show in its snackbar. */
enum class HomeMessage {
    ASSET_LIMIT_REACHED,
    RECOVERY_ACTION_FAILED,
}

/** Quick filters over the active asset list. */
enum class HomeFilter { ALL, OVERDUE, DUE_SOON, WARRANTY_EXPIRING }

/** Sort orders over the active asset list. */
enum class HomeSort { NAME, RECENT_SERVICE, NEXT_DUE, WARRANTY }

/** One asset row on the home screen, with its next maintenance due state precomputed. */
@Immutable
data class HomeAssetUi(
    val id: String,
    val name: String,
    val typeLabel: String,
    val make: String = "",
    val model: String = "",
    val serial: String = "",
    val location: String = "",
    val installDate: String? = null,
    val warrantyEnd: String? = null,
    val nextDueDate: LocalDate? = null,
    val nextTaskLabel: String? = null,
    val nextTaskIsWarranty: Boolean = false,
    val nextDueStatus: DueStatus = DueStatus.NONE,
    val hasPhoto: Boolean = false,
    val intervalCount: Int = 0,
    val entryCount: Int = 0,
    val lastServiceDate: String? = null,
    val lastServiceKind: ServiceKind? = null,
    val archived: Boolean = false,
    val warrantyExpiring: Boolean = false,
)

@Immutable
data class HomeUiState(
    val isLoaded: Boolean = false,
    val homeLabel: String = "",
    val assets: List<HomeAssetUi> = emptyList(),
    val archivedAssets: List<HomeAssetUi> = emptyList(),
    val dueTasks: List<DueTask> = emptyList(),
    val overdueCount: Int = 0,
    val dueSoonCount: Int = 0,
    val warrantyExpiringCount: Int = 0,
    val entriesCount: Int = 0,
    val dueSoonDays: Int = 30,
    val assetLimitReached: Boolean = false,
    val recovery: StoreRecovery? = null,
    val query: String = "",
    val filter: HomeFilter = HomeFilter.ALL,
    val sort: HomeSort = HomeSort.NAME,
    val snackbarMessage: HomeMessage? = null,
)

/**
 * Pure mapping from the persisted ledger and settings to everything the home screen draws.
 *
 * Kept as a top-level function so the aggregation rules (due counts, per-asset next due state,
 * free-tier limit, search/filter/sort) are testable without Android, a ViewModel or a dispatcher.
 */
fun buildHomeUiState(
    ledger: Ledger,
    settings: AppSettings,
today: LocalDate = LocalDate.now(),
    isUnlocked: Boolean = false,
    query: String = "",
    filter: HomeFilter = HomeFilter.ALL,
    sort: HomeSort = HomeSort.NAME,
    recovery: StoreRecovery? = null,
): HomeUiState {
    val tasks = DueDates.tasks(ledger, today, settings.dueSoonDays)
    val statuses = tasks.map { DueDates.status(it.dueDate, today, settings.dueSoonDays) }
    val overdueCount = statuses.count { it == DueStatus.OVERDUE }
    val dueSoonCount = statuses.count { it == DueStatus.DUE_SOON }
    val entriesByAsset = ledger.entries.groupBy { it.assetId }
    val horizon = today.plusDays(settings.dueSoonDays.coerceAtLeast(0).toLong())

    val allAssets = ledger.assets.map { asset ->
        val assetEntries = entriesByAsset[asset.id].orEmpty()
        val latest = assetEntries.maxByOrNull { it.date }
        val assetTasks = tasks.filter { it.assetId == asset.id }
        val nextTask = assetTasks.firstOrNull { it.dueDate != null } ?: assetTasks.firstOrNull()
        val nextTaskStatus = DueDates.status(nextTask?.dueDate, today, settings.dueSoonDays)
        val warrantyDate = DueDates.parseDate(asset.warrantyEnd)
        val warrantyStatus = DueDates.status(warrantyDate, today, settings.dueSoonDays)
        val warrantyExpiring = warrantyDate != null &&
            !warrantyDate.isBefore(today) &&
            !warrantyDate.isAfter(horizon)
        HomeAssetUi(
            id = asset.id,
            name = asset.name,
            typeLabel = asset.typeLabel,
            make = asset.make,
            model = asset.model,
            serial = asset.serial,
            location = asset.location,
            installDate = asset.installDate,
            warrantyEnd = asset.warrantyEnd,
            nextDueDate = nextTask?.dueDate,
            nextTaskLabel = nextTask?.taskLabel,
            nextTaskIsWarranty = nextTask?.isWarranty == true,
            nextDueStatus = nextTaskStatus,
            hasPhoto = asset.photoRefs.isNotEmpty(),
            intervalCount = asset.intervals.size,
            entryCount = assetEntries.size,
            lastServiceDate = latest?.date,
            lastServiceKind = latest?.kind,
            archived = asset.archivedAt != null,
            warrantyExpiring = warrantyExpiring && warrantyStatus != DueStatus.OVERDUE,
        )
    }

    val active = filterAndSortAssets(
        assets = allAssets.filter { !it.archived },
        query = query,
        filter = filter,
        sort = sort,
        today = today,
        dueSoonDays = settings.dueSoonDays,
    )
    val archived = allAssets.filter { it.archived }.sortedBy { it.name.lowercase() }
    val warrantyExpiringCount = allAssets.count { !it.archived && it.warrantyExpiring }
    // Due counts reflect active assets only; archive removes an asset from due lists.
    val activeSet = allAssets.filter { !it.archived }.map { it.id }.toSet()
    val activeStatuses = tasks.mapIndexedNotNull { index, task ->
        if (task.assetId in activeSet) statuses[index] else null
    }
    val overdueActive = activeStatuses.count { it == DueStatus.OVERDUE }
    val dueSoonActive = activeStatuses.count { it == DueStatus.DUE_SOON }

    return HomeUiState(
        isLoaded = true,
        homeLabel = ledger.homes.firstOrNull()?.label?.trim().orEmpty(),
        assets = active,
        archivedAssets = archived,
        dueTasks = tasks.filter { it.assetId in activeSet },
        overdueCount = overdueActive,
        dueSoonCount = dueSoonActive,
        warrantyExpiringCount = warrantyExpiringCount,
        entriesCount = ledger.entries.size,
        dueSoonDays = settings.dueSoonDays,
        assetLimitReached = !isUnlocked &&
            ledger.assets.count { it.archivedAt == null } >= FreeTierLimits.MAX_FREE_ASSETS,
        recovery = recovery,
        query = query,
        filter = filter,
        sort = sort,
        snackbarMessage = null,
    )
}

/** Pure search/filter/sort pipeline over active asset rows. */
fun filterAndSortAssets(
    assets: List<HomeAssetUi>,
    query: String,
    filter: HomeFilter,
    sort: HomeSort,
    today: LocalDate,
    dueSoonDays: Int,
): List<HomeAssetUi> {
    val needle = query.trim().lowercase()
    val filtered = assets.filter { asset ->
        val matchesQuery = needle.isEmpty() || listOf(
            asset.name,
            asset.make,
            asset.model,
            asset.serial,
            asset.location,
            asset.typeLabel,
        ).any { it.lowercase().contains(needle) }
        val matchesFilter = when (filter) {
            HomeFilter.ALL -> true
            HomeFilter.OVERDUE -> asset.nextDueStatus == DueStatus.OVERDUE
            HomeFilter.DUE_SOON -> asset.nextDueStatus == DueStatus.DUE_SOON
            HomeFilter.WARRANTY_EXPIRING -> asset.warrantyExpiring
        }
        matchesQuery && matchesFilter
    }
    return when (sort) {
        HomeSort.NAME -> filtered.sortedBy { it.name.lowercase() }
        HomeSort.RECENT_SERVICE -> filtered.sortedWith(
            compareByDescending<HomeAssetUi> { it.lastServiceDate ?: "" }
                .thenBy { it.name.lowercase() },
        )
        HomeSort.NEXT_DUE -> filtered.sortedWith(
            compareBy<HomeAssetUi> { it.nextDueDate == null }
                .thenBy { it.nextDueDate?.toEpochDay() ?: Long.MAX_VALUE }
                .thenBy { it.name.lowercase() },
        )
        HomeSort.WARRANTY -> filtered.sortedWith(
            compareBy<HomeAssetUi> { it.warrantyEnd.isNullOrBlank() }
                .thenBy { it.warrantyEnd.orEmpty() }
                .thenBy { it.name.lowercase() },
        )
    }
}
