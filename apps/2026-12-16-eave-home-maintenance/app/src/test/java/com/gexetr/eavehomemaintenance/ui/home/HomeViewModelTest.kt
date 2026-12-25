package com.gexetr.eavehomemaintenance.ui.home

import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import com.gexetr.eavehomemaintenance.domain.StoreRecovery
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {

    private val today: LocalDate = LocalDate.of(2026, 3, 1)

    @Test
    fun emptyLedgerBuildsLoadedEmptyState() {
        val state = buildHomeUiState(
            ledger = Ledger(),
            settings = AppSettings(),
            today = today,
        )

        assertTrue(state.isLoaded)
        assertEquals("", state.homeLabel)
        assertTrue(state.assets.isEmpty())
        assertTrue(state.dueTasks.isEmpty())
        assertEquals(0, state.overdueCount)
        assertEquals(0, state.dueSoonCount)
        assertEquals(0, state.entriesCount)
        assertEquals(30, state.dueSoonDays)
        assertFalse(state.assetLimitReached)
        assertNull(state.snackbarMessage)
    }

    @Test
    fun aggregatesDueCountsPerAssetNextDueAndEntryTotals() {
        val ledger = Ledger(
            homes = listOf(Home(id = "h", label = "Maple Street House")),
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h",
                    name = "Furnace",
                    typeLabel = "HVAC",
                    make = "Acme",
                    model = "F90",
                    serial = "SN-123456789",
                    warrantyEnd = "2026-04-01",
                    intervals = listOf(
                        ReminderInterval(
                            id = "i-overdue",
                            assetId = "a1",
                            taskLabel = "Replace filter",
                            intervalMonths = 6,
                            lastDoneDate = "2025-08-15",
                        ),
                        ReminderInterval(
                            id = "i-soon",
                            assetId = "a1",
                            taskLabel = "Clean blower",
                            intervalMonths = 3,
                            lastDoneDate = "2025-12-10",
                        ),
                    ),
                ),
                Asset(
                    id = "a2",
                    homeId = "h",
                    name = "Fridge",
                    typeLabel = "Refrigerator",
                    intervals = listOf(
                        ReminderInterval(
                            id = "i-fridge",
                            assetId = "a2",
                            taskLabel = "Water filter",
                            intervalMonths = 6,
                            lastDoneDate = "2026-01-05",
                        ),
                    ),
                ),
            ),
            entries = listOf(
                ServiceEntry(id = "e1", assetId = "a1", date = "2026-01-10", kind = ServiceKind.SERVICE),
                ServiceEntry(id = "e2", assetId = "a1", date = "2026-02-10", kind = ServiceKind.INSPECTION),
                ServiceEntry(id = "e3", assetId = "a2", date = "2026-02-20", kind = ServiceKind.FILTER_CHANGE),
            ),
        )

        val state = buildHomeUiState(ledger, AppSettings(), today)

        assertEquals("Maple Street House", state.homeLabel)
        assertEquals(3, state.entriesCount)
        assertEquals(1, state.overdueCount)
        assertEquals(1, state.dueSoonCount)
        assertEquals(
            listOf("i-overdue", "i-soon", "a1:warranty", "i-fridge"),
            state.dueTasks.map { it.id },
        )
        // Default sort is NAME: Fridge sorts before Furnace.
        assertEquals(listOf("a2", "a1"), state.assets.map { it.id })

        val furnace = state.assets.first { it.id == "a1" }
        assertEquals("Replace filter", furnace.nextTaskLabel)
        assertEquals(LocalDate.of(2026, 2, 15), furnace.nextDueDate)
        assertEquals(DueStatus.OVERDUE, furnace.nextDueStatus)
        assertFalse(furnace.nextTaskIsWarranty)
        assertEquals(2, furnace.entryCount)
        assertEquals(2, furnace.intervalCount)
        assertEquals("SN-123456789", furnace.serial)

        val fridge = state.assets.first { it.id == "a2" }
        assertEquals("Water filter", fridge.nextTaskLabel)
        assertEquals(LocalDate.of(2026, 7, 5), fridge.nextDueDate)
        assertEquals(DueStatus.SCHEDULED, fridge.nextDueStatus)
        assertEquals(1, fridge.entryCount)
    }

    @Test
    fun warrantyTaskCanBeTheNextDueItemAndIsFlagged() {
        val ledger = Ledger(
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h",
                    name = "Water heater",
                    typeLabel = "Plumbing",
                    warrantyEnd = "2026-03-20",
                ),
            ),
        )

        val state = buildHomeUiState(ledger, AppSettings(), today)

        val asset = state.assets.single()
        assertTrue(asset.nextTaskIsWarranty)
        assertEquals(LocalDate.of(2026, 3, 20), asset.nextDueDate)
        assertEquals(DueStatus.DUE_SOON, asset.nextDueStatus)
        assertEquals(1, state.dueSoonCount)
        assertEquals(0, state.overdueCount)
    }

    @Test
    fun dueSoonHorizonComesFromSettings() {
        val ledger = Ledger(
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h",
                    name = "Sump pump",
                    typeLabel = "Pump",
                    intervals = listOf(
                        ReminderInterval(
                            id = "i1",
                            assetId = "a1",
                            taskLabel = "Test float",
                            intervalMonths = 1,
                            lastDoneDate = "2026-02-20",
                        ),
                    ),
                ),
            ),
        )
        // Due 2026-03-20: inside a 30-day horizon, outside a 7-day horizon.
        val wide = buildHomeUiState(ledger, AppSettings(dueSoonDays = 30), today)
        assertEquals(30, wide.dueSoonDays)
        assertEquals(1, wide.dueSoonCount)
        assertEquals(DueStatus.DUE_SOON, wide.assets.single().nextDueStatus)

        val narrow = buildHomeUiState(ledger, AppSettings(dueSoonDays = 7), today)
        assertEquals(7, narrow.dueSoonDays)
        assertEquals(0, narrow.dueSoonCount)
        assertEquals(DueStatus.SCHEDULED, narrow.assets.single().nextDueStatus)
    }

    @Test
    fun assetLimitIsReachedAtFreeTierMaximumOfFour() {
        assertFalse(
            buildHomeUiState(Ledger(), AppSettings(), today).assetLimitReached,
        )
        val assets = (1..4).map { Asset(id = "a$it", homeId = "h", name = "Asset $it", typeLabel = "Type") }
        assertTrue(
            buildHomeUiState(Ledger(assets = assets), AppSettings(), today).assetLimitReached,
        )
        assertFalse(
            buildHomeUiState(Ledger(assets = assets), AppSettings(), today, isUnlocked = true).assetLimitReached,
        )
    }

    @Test
    fun archivedAssetIsExcludedFromActiveDueListsButKeptReachable() {
        val ledger = Ledger(
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h",
                    name = "Old furnace",
                    typeLabel = "HVAC",
                    archivedAt = 100L,
                    intervals = listOf(
                        ReminderInterval(
                            id = "i1",
                            assetId = "a1",
                            taskLabel = "Replace filter",
                            intervalMonths = 6,
                            lastDoneDate = "2025-01-01",
                        ),
                    ),
                ),
                Asset(
                    id = "a2",
                    homeId = "h",
                    name = "Fridge",
                    typeLabel = "Appliance",
                ),
            ),
        )

        val state = buildHomeUiState(ledger, AppSettings(), today)

        assertEquals(listOf("a2"), state.assets.map { it.id })
        assertEquals(listOf("a1"), state.archivedAssets.map { it.id })
        assertTrue(state.archivedAssets.single().archived)
        assertTrue(state.dueTasks.isEmpty())
        assertEquals(0, state.overdueCount)
        assertEquals(0, state.dueSoonCount)
    }

    @Test
    fun searchMatchesNameBrandModelSerialLocationAndType() {
        val ledger = Ledger(
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h",
                    name = "Kitchen fridge",
                    typeLabel = "Appliance",
                    make = "Nordic",
                    model = "Fresh 400",
                    serial = "FR-2291-88413",
                    location = "Kitchen",
                ),
                Asset(
                    id = "a2",
                    homeId = "h",
                    name = "Water heater",
                    typeLabel = "Plumbing",
                    make = "Thermo",
                    model = "TH-50",
                    serial = "WH-999",
                    location = "Basement",
                ),
            ),
        )

        assertEquals(listOf("a1"), buildHomeUiState(ledger, AppSettings(), today, query = "kitchen").assets.map { it.id })
        assertEquals(listOf("a1"), buildHomeUiState(ledger, AppSettings(), today, query = "nordic").assets.map { it.id })
        assertEquals(listOf("a1"), buildHomeUiState(ledger, AppSettings(), today, query = "fresh 400").assets.map { it.id })
        assertEquals(listOf("a1"), buildHomeUiState(ledger, AppSettings(), today, query = "fr-2291").assets.map { it.id })
        assertEquals(listOf("a2"), buildHomeUiState(ledger, AppSettings(), today, query = "basement").assets.map { it.id })
        assertEquals(listOf("a2"), buildHomeUiState(ledger, AppSettings(), today, query = "plumbing").assets.map { it.id })
        assertTrue(buildHomeUiState(ledger, AppSettings(), today, query = "no-such-thing").assets.isEmpty())
    }

    @Test
    fun filterChipsSelectOverdueDueSoonAndWarrantyExpiring() {
        val ledger = Ledger(
            assets = listOf(
                Asset(
                    id = "overdue",
                    homeId = "h",
                    name = "A overdue",
                    typeLabel = "HVAC",
                    intervals = listOf(
                        ReminderInterval(
                            id = "i-overdue",
                            assetId = "overdue",
                            taskLabel = "Filter",
                            intervalMonths = 6,
                            lastDoneDate = "2025-01-01",
                        ),
                    ),
                ),
                Asset(
                    id = "soon",
                    homeId = "h",
                    name = "B soon",
                    typeLabel = "HVAC",
                    intervals = listOf(
                        ReminderInterval(
                            id = "i-soon",
                            assetId = "soon",
                            taskLabel = "Filter",
                            intervalMonths = 3,
                            lastDoneDate = "2025-12-10",
                        ),
                    ),
                ),
                Asset(
                    id = "warranty",
                    homeId = "h",
                    name = "C warranty",
                    typeLabel = "HVAC",
                    warrantyEnd = "2026-03-20",
                ),
            ),
        )

        assertEquals(
            listOf("overdue"),
            buildHomeUiState(ledger, AppSettings(), today, filter = HomeFilter.OVERDUE).assets.map { it.id },
        )
        assertEquals(
            listOf("soon", "warranty"),
            buildHomeUiState(ledger, AppSettings(), today, filter = HomeFilter.DUE_SOON).assets.map { it.id },
        )
        assertEquals(
            listOf("warranty"),
            buildHomeUiState(ledger, AppSettings(), today, filter = HomeFilter.WARRANTY_EXPIRING).assets.map { it.id },
        )
        assertEquals(1, buildHomeUiState(ledger, AppSettings(), today).warrantyExpiringCount)
    }

    @Test
    fun sortOrdersByRecentServiceNextDueAndWarranty() {
        val ledger = Ledger(
            assets = listOf(
                Asset(id = "a", homeId = "h", name = "Alpha", typeLabel = "T", warrantyEnd = "2028-01-01"),
                Asset(id = "b", homeId = "h", name = "Beta", typeLabel = "T", warrantyEnd = "2027-01-01"),
                Asset(id = "c", homeId = "h", name = "Gamma", typeLabel = "T"),
            ),
            entries = listOf(
                ServiceEntry(id = "e1", assetId = "b", date = "2026-02-01", kind = ServiceKind.SERVICE),
                ServiceEntry(id = "e2", assetId = "a", date = "2026-02-10", kind = ServiceKind.SERVICE),
            ),
        )

        assertEquals(
            listOf("a", "b", "c"),
            buildHomeUiState(ledger, AppSettings(), today, sort = HomeSort.RECENT_SERVICE).assets.map { it.id },
        )
        assertEquals(
            listOf("b", "a", "c"),
            buildHomeUiState(ledger, AppSettings(), today, sort = HomeSort.WARRANTY).assets.map { it.id },
        )
        val gamma = buildHomeUiState(ledger, AppSettings(), today, sort = HomeSort.NAME)
            .assets.first { it.id == "c" }
        assertNull(gamma.lastServiceDate)
        val alpha = buildHomeUiState(ledger, AppSettings(), today).assets.first { it.id == "a" }
        assertEquals("2026-02-10", alpha.lastServiceDate)
        assertEquals(ServiceKind.SERVICE, alpha.lastServiceKind)
    }

    @Test
    fun recoveryStateIsCarriedIntoHomeStateForTheBanner() {
        listOf(
            StoreRecovery.CorruptQuarantined("ledger-corrupt-1.json"),
            StoreRecovery.FutureSchemaVersion(version = 99, preservedFileName = "ledger-v99.json"),
        ).forEach { recovery ->
            val state = buildHomeUiState(Ledger(), AppSettings(), today, recovery = recovery)
            assertEquals(recovery, state.recovery)
        }
    }

    @Test
    fun shortSerialKeepsShortValuesAndTrimsLongOnes() {
        assertEquals("SP-00231", shortSerial(" SP-00231 "))
        assertEquals("\u2026456789", shortSerial("SN-123456789"))
    }
}
