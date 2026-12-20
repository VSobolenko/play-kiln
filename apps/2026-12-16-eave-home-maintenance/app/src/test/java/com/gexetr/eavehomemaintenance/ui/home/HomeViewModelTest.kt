package com.gexetr.eavehomemaintenance.ui.home

import com.gexetr.eavehomemaintenance.data.AppSettings
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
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
        assertEquals(listOf("a1", "a2"), state.assets.map { it.id })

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
    fun assetLimitIsReachedAtFreeTierMaximum() {
        val three = (1..3).map { index ->
            Asset(id = "a$index", homeId = "h", name = "Asset $index", typeLabel = "Type")
        }
        val four = three + Asset(id = "a4", homeId = "h", name = "Asset 4", typeLabel = "Type")

        assertFalse(
            buildHomeUiState(Ledger(assets = three), AppSettings(), today).assetLimitReached,
        )
        assertTrue(
            buildHomeUiState(Ledger(assets = four), AppSettings(), today).assetLimitReached,
        )
    }

    @Test
    fun shortSerialKeepsShortValuesAndTrimsLongOnes() {
        assertEquals("SP-00231", shortSerial(" SP-00231 "))
        assertEquals("\u2026456789", shortSerial("SN-123456789"))
    }
}
