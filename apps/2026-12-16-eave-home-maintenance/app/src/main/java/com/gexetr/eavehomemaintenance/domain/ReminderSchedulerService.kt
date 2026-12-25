package com.gexetr.eavehomemaintenance.domain

import java.time.LocalDate

/**
 * Schedules and cancels local due-date reminders.
 *
 * The domain contract carries only reminder identities, labels and dates; the data layer binds it
 * to the platform's background work and notification APIs, enforces the paid entitlement at the
 * scheduling boundary, and reschedules on timezone/date changes.
 */
interface ReminderSchedulerService {
    /** Creates the single reminder notification channel idempotently. */
    fun ensureChannel()

    /**
     * Schedules one reminder, replacing any previously queued work under the same reminder id.
     * The implementation refuses to schedule while the paid entitlement is not owned.
     * [intervalId] links the notification deep link back to the originating interval (null for a
     * warranty reminder).
     */
    fun schedule(
        reminderId: String,
        assetId: String,
        assetName: String,
        taskLabel: String,
        dueDate: LocalDate,
        intervalId: String? = null,
    )

    /** Cancels the queued reminder and any posted notification for [reminderId]. */
    fun cancel(reminderId: String)

    /**
     * Rebuilds the whole reminder queue from [ledger]: every active (non-archived) asset's
     * interval with a calculable due date — including overdue tasks — and every warranty end is
     * scheduled, stale work from earlier ledgers is cancelled first, and duplicate notifications
     * for an already-notified due date are suppressed. When locked, pending work and posted
     * notifications are cancelled instead.
     */
    fun sync(ledger: Ledger, today: LocalDate = LocalDate.now())
}
