package com.gexetr.eavehomemaintenance.domain

import java.time.LocalDate

/**
 * Schedules and cancels local due-date reminders.
 *
 * The domain contract carries only reminder identities, labels and dates; the data layer binds it
 * to the platform's background work and notification APIs.
 */
interface ReminderSchedulerService {
    /** Creates the single reminder notification channel idempotently. */
    fun ensureChannel()

    /** Schedules one reminder, replacing any previously queued work under the same reminder id. */
    fun schedule(
        reminderId: String,
        assetId: String,
        assetName: String,
        taskLabel: String,
        dueDate: LocalDate,
    )

    /** Cancels the queued reminder for [reminderId]. */
    fun cancel(reminderId: String)

    /**
     * Rebuilds the whole reminder queue from [ledger]: every interval with a future-or-today next
     * due date and every asset with a future-or-today warranty end is scheduled, and stale work
     * from earlier ledgers is cancelled first.
     */
    fun sync(ledger: Ledger, today: LocalDate = LocalDate.now())
}
