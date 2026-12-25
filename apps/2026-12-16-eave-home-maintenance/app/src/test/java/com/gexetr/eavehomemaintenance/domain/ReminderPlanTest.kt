package com.gexetr.eavehomemaintenance.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlanTest {

    private fun ledger(): Ledger = Ledger(
        homes = listOf(Home("h", "Home")),
        assets = listOf(
            Asset(
                id = "a1", homeId = "h", name = "Furnace", typeLabel = "HVAC",
                warrantyEnd = "2026-04-01",
                intervals = listOf(
                    ReminderInterval(
                        id = "i-overdue", assetId = "a1", taskLabel = "Overdue filter",
                        intervalMonths = 6, lastDoneDate = "2025-06-01",
                    ),
                    ReminderInterval(
                        id = "i-anchor", assetId = "a1", taskLabel = "Anchor task",
                        intervalMonths = 1, lastDoneDate = "2026-02-01",
                        nextDueDate = "2026-03-10",
                    ),
                    ReminderInterval(
                        id = "i-disabled", assetId = "a1", taskLabel = "Disabled",
                        intervalMonths = 1, lastDoneDate = "2026-02-01", enabled = false,
                    ),
                    ReminderInterval(
                        id = "i-never", assetId = "a1", taskLabel = "Never",
                        intervalMonths = 3, lastDoneDate = null, nextDueDate = null,
                    ),
                ),
            ),
            Asset(
                id = "a2", homeId = "h", name = "Old heater", typeLabel = "HVAC",
                warrantyEnd = "2026-05-01",
                intervals = listOf(
                    ReminderInterval("i-archived", "a2", "Archived task", 1, "2026-01-01"),
                ),
                archivedAt = 1_750_000_000_000L,
            ),
        ),
    )

    @Test
    fun lockedEntitlementProducesEmptyPlan() {
        val now = Instant.parse("2026-03-01T12:00:00Z")
        val locked = ReminderPlan.build(ledger(), now, ZoneId.of("UTC"), isUnlocked = false)
        assertTrue(locked.schedules.isEmpty())
        assertTrue(locked.activeReminderIds.isEmpty())
    }

    @Test
    fun unlockedPlanIncludesOverdueWithZeroDelayAndUniqueIdsPerTask() {
        val zone = ZoneId.of("UTC")
        // 2026-03-15T08:00Z: i-overdue due 2025-12-01, i-anchor due 2026-03-10, warranty 2026-04-01.
        val now = Instant.parse("2026-03-15T08:00:00Z")
        val plan = ReminderPlan.build(ledger(), now, zone, isUnlocked = true, notificationHour = 9)

        assertEquals(
            listOf("a1:i-overdue", "a1:i-anchor", "a1:warranty"),
            plan.schedules.map { it.reminderId },
        )
        assertEquals(plan.schedules.size, plan.schedules.map { it.reminderId }.toSet().size)
        assertTrue("disabled/never/archived tasks excluded", plan.schedules.none {
            it.reminderId.contains("disabled") ||
                it.reminderId.contains("never") ||
                it.reminderId.contains("archived")
        })

        val overdue = plan.schedules.first { it.reminderId == "a1:i-overdue" }
        assertEquals(LocalDate.of(2025, 12, 1), overdue.dueDate)
        assertEquals(0L, overdue.delayMillis)
        assertEquals("i-overdue", overdue.intervalId)
        assertFalse(overdue.isWarranty)

        val anchor = plan.schedules.first { it.reminderId == "a1:i-anchor" }
        assertEquals(LocalDate.of(2026, 3, 10), anchor.dueDate)
        assertEquals(0L, anchor.delayMillis)

        val warranty = plan.schedules.first { it.reminderId == "a1:warranty" }
        assertEquals("a1:warranty", warranty.reminderId)
        assertNull(warranty.intervalId)
        assertTrue(warranty.isWarranty)
        assertEquals(WARRANTY_LABEL, warranty.taskLabel)
        assertEquals(LocalDate.of(2026, 4, 1), warranty.dueDate)
        assertEquals(Instant.parse("2026-04-01T09:00:00Z"), warranty.dueAt)
        val expectedDelay = Duration.between(now, warranty.dueAt).toMillis()
        assertEquals(expectedDelay, warranty.delayMillis)

        // Plan due map exposes the active identity set for cancellation decisions.
        assertEquals(plan.schedules.map { it.reminderId }.toSet(), plan.activeReminderIds)
        assertEquals(LocalDate.of(2026, 3, 10), plan.dueByReminderId["a1:i-anchor"])
    }

    @Test
    fun timezoneChangeRecomputesDueInstantsAndDelays() {
        val ledger = ledger()
        val zoneUtc = ZoneId.of("UTC")
        val zoneNewYork = ZoneId.of("America/New_York")
        // 2026-03-25T12:00Z — one week before the 2026-04-01 warranty notification.
        val now = Instant.parse("2026-03-25T12:00:00Z")

        val utcPlan = ReminderPlan.build(ledger, now, zoneUtc, isUnlocked = true)
        val nyPlan = ReminderPlan.build(ledger, now, zoneNewYork, isUnlocked = true)
        val utcWarranty = utcPlan.schedules.first { it.reminderId == "a1:warranty" }
        val nyWarranty = nyPlan.schedules.first { it.reminderId == "a1:warranty" }

        assertEquals(Instant.parse("2026-04-01T09:00:00Z"), utcWarranty.dueAt)
        // New York is on EDT (UTC-4) in April: 09:00 local is 13:00 UTC.
        assertEquals(Instant.parse("2026-04-01T13:00:00Z"), nyWarranty.dueAt)
        assertEquals(4 * 60 * 60 * 1000L, nyWarranty.dueAt.toEpochMilli() - utcWarranty.dueAt.toEpochMilli())
        assertEquals(
            Duration.between(now, nyWarranty.dueAt).toMillis(),
            nyWarranty.delayMillis,
        )
        assertTrue(nyWarranty.delayMillis > utcWarranty.delayMillis)
    }

    @Test
    fun notificationPolicyDedupesSameDueDateAndCancelsStaleOrRemovedTasks() {
        val dueDay = LocalDate.of(2026, 3, 10)
        assertTrue(ReminderNotificationPolicy.shouldPost("a:i", dueDay, null))
        assertFalse(ReminderNotificationPolicy.shouldPost("a:i", dueDay, dueDay.toEpochDay()))
        assertTrue(
            ReminderNotificationPolicy.shouldPost(
                "a:i",
                dueDay,
                LocalDate.of(2026, 1, 10).toEpochDay(),
            ),
        )

        val active = mapOf(
            "a:same" to LocalDate.of(2026, 3, 10),
            "a:changed" to LocalDate.of(2026, 4, 10),
        )
        val notified = mapOf(
            "a:same" to LocalDate.of(2026, 3, 10).toEpochDay(),
            "a:changed" to LocalDate.of(2026, 3, 10).toEpochDay(),
            "a:removed" to LocalDate.of(2026, 3, 1).toEpochDay(),
        )
        assertEquals(
            setOf("a:changed", "a:removed"),
            ReminderNotificationPolicy.notificationsToCancel(active, notified).toSet(),
        )
    }
}
