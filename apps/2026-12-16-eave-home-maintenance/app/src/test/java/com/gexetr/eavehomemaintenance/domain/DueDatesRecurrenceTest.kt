package com.gexetr.eavehomemaintenance.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DueDatesRecurrenceTest {

    @Test
    fun explicitNextDueAnchorTakesPrecedenceOverLastDone() {
        val interval = ReminderInterval(
            id = "i1", assetId = "a1", taskLabel = "Filter", intervalMonths = 6,
            lastDoneDate = "2025-01-15", nextDueDate = "2025-03-01",
        )
        assertEquals(LocalDate.of(2025, 3, 1), DueDates.nextIntervalDue(interval))

        // An unparseable anchor falls back to the lastDone recurrence.
        assertEquals(
            LocalDate.of(2025, 7, 15),
            DueDates.nextIntervalDue(interval.copy(nextDueDate = "not-a-date")),
        )
    }

    @Test
    fun disabledOrNonPositiveIntervalHasNoDueDate() {
        val base = ReminderInterval(
            id = "i1", assetId = "a1", taskLabel = "Filter", intervalMonths = 6,
            lastDoneDate = "2025-01-15", nextDueDate = "2025-03-01",
        )
        assertNull(DueDates.nextIntervalDue(base.copy(enabled = false)))
        assertNull(DueDates.nextIntervalDue(base.copy(intervalMonths = 0)))
        assertNull(DueDates.nextIntervalDue(base.copy(intervalMonths = -1)))
        assertNull(DueDates.nextIntervalDue(base.copy(lastDoneDate = null, nextDueDate = "bad")))
    }

    @Test
    fun completingOnDateDRecursFromCompletionDateAndClearsAnchor() {
        val original = ReminderInterval(
            id = "i1", assetId = "a1", taskLabel = "Filter", intervalMonths = 6,
            lastDoneDate = "2025-01-15", nextDueDate = "2025-07-20",
        )
        val completionDate = LocalDate.of(2025, 3, 20)
        val completed = DueDates.complete(original, completionDate)
        assertEquals("2025-03-20", completed.lastDoneDate)
        assertNull(completed.nextDueDate)
        // Recurrence counts from actual completion, not the planned due date (2025-07-20).
        assertEquals(LocalDate.of(2025, 9, 20), DueDates.nextIntervalDue(completed))

        // String overload validates the date and rejects malformed values without mutating.
        val viaString = DueDates.complete(original, "2025-03-20")
        assertNotNull(viaString)
        assertEquals(completed, viaString)
        assertNull(DueDates.complete(original, "2025-02-30"))
    }

    @Test
    fun completionAtMonthEndClampsToTargetMonthEnd() {
        val interval = ReminderInterval(
            id = "i1", assetId = "a1", taskLabel = "Filter", intervalMonths = 1,
            lastDoneDate = "2024-12-31",
        )
        assertEquals(LocalDate.of(2025, 1, 31), DueDates.nextIntervalDue(interval))
        val completedJan31 = DueDates.complete(interval, LocalDate.of(2025, 1, 31))
        assertEquals(LocalDate.of(2025, 2, 28), DueDates.nextIntervalDue(completedJan31))
        val leap = DueDates.complete(interval, LocalDate.of(2024, 1, 31))
        assertEquals(LocalDate.of(2024, 2, 29), DueDates.nextIntervalDue(leap))
    }

    @Test
    fun archivedAssetsAreExcludedFromDueTasksAndReminderPlan() {
        val active = Asset(
            id = "a1", homeId = "h", name = "Furnace", typeLabel = "HVAC",
            warrantyEnd = "2026-04-01",
            intervals = listOf(
                ReminderInterval("i1", "a1", "Filter", 6, "2025-12-01"),
            ),
        )
        val archived = Asset(
            id = "a2", homeId = "h", name = "Old Washer", typeLabel = "Appliance",
            warrantyEnd = "2026-04-02",
            intervals = listOf(
                ReminderInterval("i2", "a2", "Descale", 3, "2025-12-20"),
            ),
            archivedAt = 1_700_000_000_000L,
        )
        val ledger = Ledger(homes = listOf(Home("h", "Home")), assets = listOf(active, archived))
        val tasks = DueDates.tasks(ledger, LocalDate.of(2026, 3, 1))
        assertEquals(listOf("a1:warranty", "i1"), tasks.map { it.id })
        assertTrue(tasks.none { it.assetId == "a2" })
        assertEquals(WARRANTY_LABEL, tasks.first { it.isWarranty }.taskLabel)
        assertFalse(tasks.first { it.id == "i1" }.isWarranty)
    }
}
