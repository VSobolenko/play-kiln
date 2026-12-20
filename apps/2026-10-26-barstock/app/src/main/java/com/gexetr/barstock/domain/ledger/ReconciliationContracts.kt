package com.gexetr.barstock.domain.ledger

import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.RemainderDisposition
import com.gexetr.barstock.domain.records.ExecutionBarOutcomeRecord
import com.gexetr.barstock.domain.records.StockPieceRecord

/*
 * What a reconciliation is asked for and what it answers, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so the
 * command a reconcile screen builds and the result it renders are contracts here.
 * `data/ledger/Reconciliation.kt` implements the confirmation and returns these types; the records
 * are the interfaces a Room row already satisfies.
 */

/**
 * What the operator confirmed, one entry per plan bar that was cut.
 *
 * A plan bar with **no** entry is a bar confirmed as untouched - the ticket was printed, the bar was
 * not cut, and its hold is released. That state is reached by omission because it is the common case
 * on a partial run, and a control for it would be a second way to say "I did not touch this".
 */
data class ReconciliationCommand(
    val executionId: String,
    val completions: List<BarCompletion>,
    /** Read from the shop's settings at confirmation time; a later change never rewrites history. */
    val minReusableNm: Nm,
)

/** One confirmed source bar and what the operator decided about what was left of it. */
data class BarCompletion(
    val planBarId: String,
    val remainder: RemainderDecision = RemainderDecision.None,
)

/** The three things a remainder can be. A measured length is always required, never inferred. */
sealed interface RemainderDecision {
    /** The source was fully consumed; nothing usable is left. */
    data object None : RemainderDecision

    /** Something is left and it is waste; normalised to [RemainderDisposition.SCRAP] when small. */
    data class Discard(val measuredRemainderNm: Nm) : RemainderDecision

    /** Something reusable is left and it goes back on the shelf, at a named location. */
    data class Keep(val measuredRemainderNm: Nm, val location: String) : RemainderDecision
}

/** What a confirmation did. */
sealed interface ReconciliationResult {
    data class Reconciled(
        val executionId: String,
        val jobStatus: JobStatus,
        val outcomes: List<ExecutionBarOutcomeRecord>,
        val movementsWritten: Int,
        val piecesCreated: List<StockPieceRecord>,
        val reservationsClosed: Int,
    ) : ReconciliationResult

    /** The ticket was already confirmed; the recorded rows are returned and nothing was written. */
    data class AlreadyReconciled(
        val executionId: String,
        val outcomes: List<ExecutionBarOutcomeRecord>,
    ) : ReconciliationResult

    data class Rejected(val refusal: ReconciliationRefusal) : ReconciliationResult
}

/** Why a ticket could not be confirmed. Every value names the row the operator has to look at. */
sealed interface ReconciliationRefusal {
    data class NoSuchExecution(val executionId: String) : ReconciliationRefusal

    data class ExecutionNotOpen(val status: ExecutionStatus) : ReconciliationRefusal

    data class JobMissing(val jobId: String) : ReconciliationRefusal

    data class InconsistentOutcomeRows(val executionId: String, val existing: Int) : ReconciliationRefusal

    data class NoPlanBars(val executionId: String) : ReconciliationRefusal

    /** Confirming nothing is not a confirmation; the operator abandons the ticket instead. */
    data object NothingConfirmed : ReconciliationRefusal

    data class DuplicateCompletion(val planBarId: String) : ReconciliationRefusal

    data class UnknownPlanBar(val planBarId: String) : ReconciliationRefusal

    data class SourceMissing(val planBarId: String) : ReconciliationRefusal

    /** A purchase bar reached a ticket; it can be planned but never cut (annex A §A.7). */
    data class PurchaseBarInExecution(val planBarId: String) : ReconciliationRefusal

    /** A bar was worked - a step left `NOT_STARTED` or carries a measured length - and not confirmed. */
    data class WorkedBarUnconfirmed(val planBarId: String) : ReconciliationRefusal

    data class InvalidRemainder(val planBarId: String, val measuredNm: Long, val sourceNm: Long) :
        ReconciliationRefusal

    /** A remainder that could be reused cannot be silently scrapped. */
    data class DispositionContradictsRemainder(
        val planBarId: String,
        val measuredNm: Long,
        val minReusableNm: Long,
    ) : ReconciliationRefusal

    /** A remainder below the shop's reusable floor cannot be kept as an offcut. */
    data class RemainderBelowReusable(
        val planBarId: String,
        val measuredNm: Long,
        val minReusableNm: Long,
    ) : ReconciliationRefusal

    data class RemainderLocationRequired(val planBarId: String) : ReconciliationRefusal
}
