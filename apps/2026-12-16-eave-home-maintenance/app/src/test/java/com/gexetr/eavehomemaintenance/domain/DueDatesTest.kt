package com.gexetr.eavehomemaintenance.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DueDatesTest {

    @Test
    fun parseDateHandlesIsoBlankAndGarbage() {
        assertEquals(LocalDate.of(2024, 5, 1), DueDates.parseDate(" 2024-05-01 "))
        assertNull(DueDates.parseDate(null))
        assertNull(DueDates.parseDate(""))
        assertNull(DueDates.parseDate("   "))
        assertNull(DueDates.parseDate("not-a-date"))
        assertNull(DueDates.parseDate("2024-13-01"))
    }

    @Test
    fun addMonthsClampsToEndOfMonth() {
        assertEquals(LocalDate.of(2024, 2, 29), DueDates.addMonths(LocalDate.of(2024, 1, 31), 1))
        assertEquals(LocalDate.of(2025, 2, 28), DueDates.addMonths(LocalDate.of(2025, 1, 31), 1))
        assertEquals(LocalDate.of(2024, 10, 15), DueDates.addMonths(LocalDate.of(2024, 4, 15), 6))
    }

    @Test
    fun nextIntervalDueRequiresPositiveIntervalAndValidLastDone() {
        val valid = ReminderInterval("i1", "a1", "Filter", 6, "2024-01-15")
        assertEquals(LocalDate.of(2024, 7, 15), DueDates.nextIntervalDue(valid))

        assertNull(DueDates.nextIntervalDue(valid.copy(lastDoneDate = null)))
        assertNull(DueDates.nextIntervalDue(valid.copy(lastDoneDate = "bad")))
        assertNull(DueDates.nextIntervalDue(valid.copy(intervalMonths = 0)))
        assertNull(DueDates.nextIntervalDue(valid.copy(intervalMonths = -3)))
    }

    @Test
    fun statusUsesDocumentedBoundaries() {
        val today = LocalDate.of(2026, 3, 1)
        assertEquals(DueStatus.NONE, DueDates.status(null, today))
        assertEquals(DueStatus.OVERDUE, DueDates.status(today.minusDays(1), today))
        assertEquals(DueStatus.DUE_SOON, DueDates.status(today, today))
        assertEquals(DueStatus.DUE_SOON, DueDates.status(today.plusDays(30), today))
        assertEquals(DueStatus.SCHEDULED, DueDates.status(today.plusDays(31), today))
        assertEquals(DueStatus.SCHEDULED, DueDates.status(today.plusDays(7), today, dueSoonDays = 6))
        assertEquals(DueStatus.DUE_SOON, DueDates.status(today.plusDays(7), today, dueSoonDays = 7))
    }

    @Test
    fun tasksIncludeIntervalsAndWarrantySortedWithNullsLast() {
        val ledger = Ledger(
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h",
                    name = "Furnace",
                    typeLabel = "HVAC",
                    warrantyEnd = "2026-04-01",
                    intervals = listOf(
                        ReminderInterval("i-later", "a1", "Filter", 6, "2025-12-01"),
                        ReminderInterval("i-unscheduled", "a1", "Inspect", 12, null),
                        ReminderInterval("i-invalid", "a1", "Bad", 0, "2025-01-01"),
                    ),
                ),
                Asset(
                    id = "a2",
                    homeId = "h",
                    name = "Washer",
                    typeLabel = "Appliance",
                    warrantyEnd = "not-a-date",
                    intervals = listOf(
                        ReminderInterval("i-soon", "a2", "Descale", 3, "2025-12-20"),
                    ),
                ),
            ),
        )

        val tasks = DueDates.tasks(ledger, LocalDate.of(2026, 3, 1))

        assertEquals(
            listOf("i-soon", "a1:warranty", "i-later", "i-invalid", "i-unscheduled"),
            tasks.map { it.id },
        )
        val warranty = tasks.first { it.isWarranty }
        assertEquals("a1:warranty", warranty.id)
        assertEquals("Furnace", warranty.assetName)
        assertEquals(LocalDate.of(2026, 4, 1), warranty.dueDate)
        assertEquals(1, tasks.count { it.isWarranty })
        assertTrue(tasks.drop(3).all { it.dueDate == null })
    }

    @Test
    fun tasksSortSameDateByLabelThenId() {
        val ledger = Ledger(
            assets = listOf(
                Asset(
                    id = "a1",
                    homeId = "h",
                    name = "Furnace",
                    typeLabel = "HVAC",
                    intervals = listOf(
                        ReminderInterval("i-b", "a1", "Zeta", 1, "2026-01-01"),
                        ReminderInterval("i-a", "a1", "Alpha", 1, "2026-01-01"),
                        ReminderInterval("i-a2", "a1", "Alpha", 1, "2026-01-01"),
                    ),
                ),
            ),
        )
        val ids = DueDates.tasks(ledger, LocalDate.of(2026, 3, 1)).map { it.id }
        assertEquals(listOf("i-a", "i-a2", "i-b"), ids)
    }
}
