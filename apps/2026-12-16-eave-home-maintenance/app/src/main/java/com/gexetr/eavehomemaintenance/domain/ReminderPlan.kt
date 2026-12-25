package com.gexetr.eavehomemaintenance.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * One reminder that should exist in the platform scheduler.
 *
 * [reminderId] is unique per task: `<assetId>:<intervalId>` for a maintenance interval and
 * `<assetId>:warranty` for a warranty expiry. [dueAt] is the due date at [notificationHour] in the
 * supplied zone; [delayMillis] is zero for today/overdue tasks so they fire immediately.
 */
data class ReminderSchedule(
    val reminderId: String,
    val assetId: String,
    val intervalId: String?,
    val assetName: String,
    val taskLabel: String,
    val isWarranty: Boolean,
    val dueDate: LocalDate,
    val dueAt: Instant,
    val delayMillis: Long,
)

/**
 * Pure, clock- and zone-injected reminder plan. Contains every active (non-archived) asset's
 * scheduled tasks — including overdue ones — with unique identities per task. When [isUnlocked]
 * is false the plan is empty: entitlement is enforced at the scheduling boundary so paid reminder
 * scheduling/notifications cannot be obtained by importing or restoring data.
 */
data class ReminderPlan(
    val schedules: List<ReminderSchedule>,
    val dueByReminderId: Map<String, LocalDate>,
) {
    val activeReminderIds: Set<String> get() = dueByReminderId.keys

    companion object {
        const val DEFAULT_NOTIFICATION_HOUR: Int = 9

        /**
         * Builds the plan for [ledger] at instant [now] in [zone]. Overdue tasks are included with
         * zero delay (they must not be skipped); archived assets, disabled intervals and intervals
         * with no calculable due date are excluded. An explicit `nextDueDate` anchor and recurrence
         * from completion follow [DueDates.nextIntervalDue].
         */
        fun build(
            ledger: Ledger,
            now: Instant,
            zone: ZoneId = ZoneId.systemDefault(),
            isUnlocked: Boolean = true,
            notificationHour: Int = DEFAULT_NOTIFICATION_HOUR,
        ): ReminderPlan {
            if (!isUnlocked) return ReminderPlan(emptyList(), emptyMap())
            val hour = notificationHour.coerceIn(0, 23)
            val schedules = mutableListOf<ReminderSchedule>()
            val dueById = LinkedHashMap<String, LocalDate>()
            for (asset in ledger.assets) {
                if (asset.archivedAt != null) continue
                for (interval in asset.intervals) {
                    val dueDate = DueDates.nextIntervalDue(interval) ?: continue
                    val reminderId = "${asset.id}:${interval.id}"
                    val dueAt = dueInstant(dueDate, zone, hour)
                    schedules += ReminderSchedule(
                        reminderId = reminderId,
                        assetId = asset.id,
                        intervalId = interval.id,
                        assetName = asset.name,
                        taskLabel = interval.taskLabel,
                        isWarranty = false,
                        dueDate = dueDate,
                        dueAt = dueAt,
                        delayMillis = delayMillis(now, dueAt),
                    )
                    dueById[reminderId] = dueDate
                }
                val warrantyDue = DueDates.parseDate(asset.warrantyEnd) ?: continue
                val reminderId = "${asset.id}:warranty"
                val dueAt = dueInstant(warrantyDue, zone, hour)
                schedules += ReminderSchedule(
                    reminderId = reminderId,
                    assetId = asset.id,
                    intervalId = null,
                    assetName = asset.name,
                    taskLabel = WARRANTY_LABEL,
                    isWarranty = true,
                    dueDate = warrantyDue,
                    dueAt = dueAt,
                    delayMillis = delayMillis(now, dueAt),
                )
                dueById[reminderId] = warrantyDue
            }
            val sorted = schedules.sortedWith(
                compareBy<ReminderSchedule> { it.dueDate.toEpochDay() }
                    .thenBy { it.reminderId },
            )
            return ReminderPlan(sorted, dueById)
        }

        /** The local instant a task's notification is due (09:00 local by default). */
        fun dueInstant(dueDate: LocalDate, zone: ZoneId, hour: Int = DEFAULT_NOTIFICATION_HOUR): Instant =
            dueDate.atTime(LocalTime.of(hour.coerceIn(0, 23), 0))
                .atZone(zone)
                .toInstant()

        /** Non-negative delay from [now] to [dueAt]; overdue/today-past-time tasks get zero. */
        fun delayMillis(now: Instant, dueAt: Instant): Long {
            val millis = Duration.between(now, dueAt).toMillis()
            return if (millis < 0L) 0L else millis
        }
    }
}

/**
 * Pure notification dedupe/cancellation policy. State is a map from reminderId to the epoch day of
 * the due date that was last notified; resyncs never re-notify the same due date, and a removed,
 * completed, disabled or rescheduled task's stale posted notification is cancelled.
 */
object ReminderNotificationPolicy {
    fun shouldPost(reminderId: String, dueDate: LocalDate, lastNotifiedEpochDay: Long?): Boolean =
        lastNotifiedEpochDay != dueDate.toEpochDay()

    /**
     * Reminder ids whose posted notification must be cancelled: the task is no longer active
     * (removed/completed/disabled/archived) or its due date changed since it was notified.
     */
    fun notificationsToCancel(
        activeDueByReminderId: Map<String, LocalDate>,
        lastNotifiedEpochDays: Map<String, Long>,
    ): List<String> = lastNotifiedEpochDays.keys.filter { reminderId ->
        val activeEpochDay = activeDueByReminderId[reminderId]?.toEpochDay()
        activeEpochDay == null || activeEpochDay != lastNotifiedEpochDays[reminderId]
    }
}
