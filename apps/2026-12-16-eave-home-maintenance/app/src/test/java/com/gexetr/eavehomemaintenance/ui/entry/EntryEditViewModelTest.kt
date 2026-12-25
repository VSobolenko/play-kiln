package com.gexetr.eavehomemaintenance.ui.entry

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pure next-due preview shared by the entry editor and the reminder completion semantics. */
class EntryEditViewModelTest {

    @Test
    fun previewAddsIntervalMonthsAndClampsToMonthEnd() {
        val interval = LinkedIntervalOption(id = "i1", taskLabel = "Replace filter", intervalMonths = 1)
        assertEquals(
            LocalDate.of(2026, 2, 28),
            previewLinkedNextDue("2026-01-31", interval),
        )
        assertEquals(
            LocalDate.of(2027, 6, 16),
            previewLinkedNextDue("2026-12-16", interval.copy(intervalMonths = 6)),
        )
        assertEquals(
            LocalDate.of(2028, 2, 29),
            previewLinkedNextDue("2028-01-31", interval.copy(intervalMonths = 1)),
        )
    }

    @Test
    fun previewIgnoresInvalidDatesAndNonPositiveIntervals() {
        val interval = LinkedIntervalOption(id = "i1", taskLabel = "Filter", intervalMonths = 6)
        assertNull(previewLinkedNextDue("", interval))
        assertNull(previewLinkedNextDue("not-a-date", interval))
        assertNull(previewLinkedNextDue("2026-12-16", interval.copy(intervalMonths = 0)))
        assertNull(previewLinkedNextDue("2026-12-16", interval.copy(intervalMonths = -3)))
    }
}
