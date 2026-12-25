package com.gexetr.eavehomemaintenance.domain

import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Stable synthetic task label for warranty expiry; UI maps it to a localized string. */
const val WARRANTY_LABEL: String = "Warranty"

/** How urgent a task's due date is relative to a reference day. */
enum class DueStatus {
    NONE,
    SCHEDULED,
    DUE_SOON,
    OVERDUE,
}

/**
 * One task instance the app can show in a due/reminder list.
 *
 * [dueDate] is null when the underlying reminder has never been completed and has no explicit
 * anchor (there is no date to compute from), when the interval is disabled or non-positive, or
 * when a warranty date is unparseable. Warranty tasks use the synthetic id `<assetId>:warranty`
 * and carry [isWarranty] = true so the UI can distinguish them from user-defined interval
 * reminders without parsing the label.
 */
data class DueTask(
    val id: String,
    val assetId: String,
    val assetName: String,
    val taskLabel: String,
    val dueDate: LocalDate?,
    val isWarranty: Boolean = false,
)

/**
 * Deterministic due-date arithmetic and task aggregation.
 *
 * Rules:
 * - Dates are ISO `yyyy-MM-dd`. Anything unparseable is treated as absent (`null`), never thrown.
 * - Recurrence rule for a [ReminderInterval]:
 *   1. A disabled interval or non-positive `intervalMonths` has no due date (`null`).
 *   2. If `nextDueDate` parses as a valid date it is the next due date — an explicit first-due
 *      anchor takes precedence over `lastDoneDate`.
 *   3. Otherwise, if `lastDoneDate` parses, the next due date is
 *      `lastDoneDate + intervalMonths`, clamped to the last valid day of the target month
 *      (Jan 31 + 1 month becomes Feb 28/29).
 *   4. Otherwise the due date is `null`.
 * - Completing a task on date `D` via [complete] sets `lastDoneDate = D` and clears
 *   `nextDueDate`, so the following due date is `D + intervalMonths`: recurrence is counted from
 *   the actual completion date, not from the planned date.
 * - Status: null date -> [DueStatus.NONE]; before today -> [DueStatus.OVERDUE]; on or before
 *   `today + dueSoonDays` -> [DueStatus.DUE_SOON]; otherwise [DueStatus.SCHEDULED].
 * - [tasks] returns every reminder interval plus one warranty-end task per *active* asset whose
 *   `warrantyEnd` parses, sorted by due date (nulls last) and then label, with id as a final
 *   deterministic tiebreaker. Archived assets (`archivedAt != null`) are excluded from due tasks.
 */
object DueDates {

    /** Public alias for the top-level [WARRANTY_LABEL] used by warranty [DueTask]s. */
    val WARRANTY_LABEL: String get() = com.gexetr.eavehomemaintenance.domain.WARRANTY_LABEL

    /** Parses an ISO local date, returning null for blank or malformed input. */
    fun parseDate(value: String?): LocalDate? {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return try {
            LocalDate.parse(trimmed)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /**
     * Adds calendar months, clamping to the last valid day of the target month (Jan 31 + 1 month
     * becomes Feb 28/29) as `java.time` does.
     */
    fun addMonths(date: LocalDate, months: Int): LocalDate = date.plusMonths(months.toLong())

    /** Computes the next due date for a reminder, or null if it cannot be anchored or is invalid. */
    fun nextIntervalDue(interval: ReminderInterval): LocalDate? {
        if (!interval.enabled) return null
        if (interval.intervalMonths <= 0) return null
        val anchor = parseDate(interval.nextDueDate)
        if (anchor != null) return anchor
        val lastDone = parseDate(interval.lastDoneDate) ?: return null
        return addMonths(lastDone, interval.intervalMonths)
    }

    /**
     * Marks [interval] completed on [completionDate]: `lastDoneDate` becomes the completion date
     * and any explicit first-due anchor (`nextDueDate`) is cleared, so the next due date is
     * `completionDate + intervalMonths` (recurrence counted from completion, not planned date).
     */
    fun complete(interval: ReminderInterval, completionDate: LocalDate): ReminderInterval =
        interval.copy(
            lastDoneDate = completionDate.toString(),
            nextDueDate = null,
        )

    /** ISO-string overload of [complete]; returns null when [completionDate] is not a valid date. */
    fun complete(interval: ReminderInterval, completionDate: String): ReminderInterval? {
        val parsed = parseDate(completionDate) ?: return null
        return complete(interval, parsed)
    }

    /** Classifies a due date against today; see object KDoc for the exact boundary rules. */
    fun status(dueDate: LocalDate?, today: LocalDate, dueSoonDays: Int = 30): DueStatus {
        if (dueDate == null) return DueStatus.NONE
        if (dueDate.isBefore(today)) return DueStatus.OVERDUE
        val horizon = today.plusDays(dueSoonDays.coerceAtLeast(0).toLong())
        return if (dueDate.isAfter(horizon)) DueStatus.SCHEDULED else DueStatus.DUE_SOON
    }

    /**
     * Builds the full due-task list from a ledger. Archived assets are excluded entirely.
     *
     * [dueSoonDays] is accepted for API symmetry with [status]; the returned task list contains
     * all reminders and parseable warranty ends regardless of status (null due dates sort last).
     */
    @Suppress("UNUSED_PARAMETER")
    fun tasks(ledger: Ledger, today: LocalDate, dueSoonDays: Int = 30): List<DueTask> {
        val result = mutableListOf<DueTask>()
        for (asset in ledger.assets) {
            if (asset.archivedAt != null) continue
            for (interval in asset.intervals) {
                result += DueTask(
                    id = interval.id,
                    assetId = asset.id,
                    assetName = asset.name,
                    taskLabel = interval.taskLabel,
                    dueDate = nextIntervalDue(interval),
                )
            }
            val warrantyDue = parseDate(asset.warrantyEnd)
            if (warrantyDue != null) {
                result += DueTask(
                    id = "${asset.id}:warranty",
                    assetId = asset.id,
                    assetName = asset.name,
                    taskLabel = WARRANTY_LABEL,
                    dueDate = warrantyDue,
                    isWarranty = true,
                )
            }
        }
        return result.sortedWith(
            compareBy<DueTask> { it.dueDate == null }
                .thenBy { it.dueDate?.toEpochDay() }
                .thenBy { it.taskLabel }
                .thenBy { it.id },
        )
    }
}
