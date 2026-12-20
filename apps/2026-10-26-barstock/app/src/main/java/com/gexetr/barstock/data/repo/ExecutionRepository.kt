package com.gexetr.barstock.data.repo

import androidx.room.withTransaction
import com.gexetr.barstock.data.db.BarstockDatabase
import com.gexetr.barstock.data.db.CutExecutionEntity
import com.gexetr.barstock.data.db.CutStepExecutionEntity
import com.gexetr.barstock.data.db.PlanBarEntity
import com.gexetr.barstock.domain.ledger.pieceStatusWhenHoldClosed
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.planning.PlanBarParts
import com.gexetr.barstock.domain.planning.PlacedPart
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.records.CutExecutionRecord
import com.gexetr.barstock.domain.repo.ExecutionRefusal
import com.gexetr.barstock.domain.repo.ExecutionResult
import com.gexetr.barstock.domain.repo.PurchaseBar
import com.gexetr.barstock.domain.repo.StartResult
import com.gexetr.barstock.domain.repo.StepResult
import com.gexetr.barstock.domain.repo.Ticket
import java.util.UUID
import kotlinx.coroutines.flow.Flow

/**
 * The cut ticket: starting one from a revision, ticking steps off at the saw, and the one legal way
 * to make a ticket disappear (annex A §A.19–§A.21, `specs/cut-ticket-execution`).
 *
 * ## A ticket is a snapshot of a revision, and it never re-plans
 *
 * Starting reads the revision's `PlanBar` rows and turns their `partsJson` into one
 * [CutStepExecutionEntity] per **part instance**, in `(PlanBar.sequence, part order)` order. The
 * steps are the ticket: there is no deletion, no re-identification and no insert after start, so
 * "what was on the ticket when it was printed" stays answerable (`DEC-cut-ticket-02`). Kerf and trim
 * are deliberately not copied onto a step — a step reads them from its bar, so the ticket and the
 * plan cannot disagree about the same number.
 *
 * ## Start is idempotent by resume, not by key
 *
 * The same operator pressing `Start` twice must not produce two tickets. The first thing
 * [startExecution] does — before any refusal about the revision — is look for a non-terminal
 * execution on the job and return it. That order is load-bearing: starting a ticket reserves its
 * source bars, which changes the digest of the very revision the ticket was started from, so a
 * re-start after a process death would otherwise be refused as `STALE` exactly when the operator
 * needs to resume. The ticket already exists; the refusal would be about a plan the ticket itself
 * made stale.
 *
 * ## Abandonment is pre-work only, and the predicate is counted, not felt
 *
 * Annex A §A.21.1 defines `preWork(e)` exactly: the execution is `NOT_STARTED` or `IN_PROGRESS`, no
 * step is `COMPLETED`, no step is `PROBLEM`, and no step carries a measured `actualNm`. A `SKIPPED`
 * step does **not** fail the predicate — nothing physical happened — and the refusal after real
 * work names the three counts, because the operator's remedy is reconciliation or the correction
 * flow, not a different wording.
 *
 * ## Entitlement is not decided here
 *
 * `specs/cut-ticket-execution` refuses a start when the entitlement is not `PRO`, checked at start
 * only. That check belongs to the entitlement layer, which this repository does not own; it is
 * deliberately absent rather than silently assumed, so a caller that forgets it is a caller whose
 * diff shows the omission.
 */
class ExecutionRepository(
    private val database: BarstockDatabase,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val newId: () -> String = { UUID.randomUUID().toString() },
    /** A UUID of its own: `completionKey` is the completion transaction's identity, not a row id. */
    private val newCompletionKey: () -> String = { UUID.randomUUID().toString() },
) {

    private val executionDao get() = database.cutExecutionDao()
    private val stepDao get() = database.cutStepExecutionDao()

    /** Home's `Resume cutting` list, newest first. */
    fun observeOpenExecutions(): Flow<List<CutExecutionRecord>> = executionDao.observeOpen()

    fun observeForJob(jobId: String): Flow<List<CutExecutionEntity>> = executionDao.observeForJob(jobId)

    /** Ticket order, which is also the order the saw is worked in. */
    fun observeSteps(executionId: String): Flow<List<CutStepExecutionEntity>> =
        stepDao.observeForExecution(executionId)

    /** One ticket with its steps, for a screen that must show the whole thing at once. */
    suspend fun loadTicket(executionId: String): Ticket? {
        val execution = executionDao.byId(executionId) ?: return null
        return Ticket(execution = execution, steps = stepDao.forExecution(executionId))
    }

    // ---------------------------------------------------------------- start

    /**
     * Starts a ticket for [revisionId], or resumes the job's open one.
     *
     * Every refusal here leaves the plan, the job and the stock untouched: no execution row is
     * written until every check has passed, and the whole body is one transaction so a failure
     * half-way through the step insert cannot leave a ticket with a partial cut list.
     *
     * A `PURCHASE_OPTION` bar is not a cut: it is a supplier offer that has not been bought
     * (annex A §A.7), so a revision carrying one cannot execute at all — even a single bar. The
     * refusal names those bars by sequence, because "this plan contains a purchase bar" is not an
     * actionable sentence and "bar 4 is a purchase option" is.
     */
    suspend fun startExecution(jobId: String, revisionId: String?): StartResult =
        database.withTransaction {
            if (database.jobDao().byId(jobId) == null) {
                return@withTransaction StartResult.Refused(ExecutionRefusal.JobMissing(jobId))
            }

            // Resume first — see the class KDoc: a started ticket is what makes its own revision
            // stale, so refusing on staleness before looking for the open ticket would strand it.
            executionDao.openForJob(jobId)?.let { open ->
                return@withTransaction StartResult.Resumed(
                    execution = open,
                    steps = stepDao.forExecution(open.id),
                )
            }

            if (revisionId == null) {
                return@withTransaction StartResult.Refused(ExecutionRefusal.RevisionNotNamed(jobId))
            }
            val revision = database.planRevisionDao().byId(revisionId)
                ?: return@withTransaction StartResult.Refused(ExecutionRefusal.RevisionMissing(revisionId))
            if (revision.jobId != jobId) {
                return@withTransaction StartResult.Refused(
                    ExecutionRefusal.RevisionNotOfJob(revisionId, jobId),
                )
            }
            if (revision.state != PlanState.CURRENT) {
                return@withTransaction StartResult.Refused(
                    ExecutionRefusal.RevisionNotCurrent(revisionId, revision.state),
                )
            }
            if (revision.solverStatus == SolverStatus.FAILED ||
                revision.solverStatus == SolverStatus.CANCELLED
            ) {
                return@withTransaction StartResult.Refused(
                    ExecutionRefusal.RevisionNotExecutable(revision.solverStatus),
                )
            }

            val bars = database.planBarDao().forRevision(revisionId)
            if (bars.isEmpty()) {
                return@withTransaction StartResult.Refused(ExecutionRefusal.NoPlanBars(revisionId))
            }
            val purchaseBars = bars.filter { it.sourceKind == SourceKind.PURCHASE_OPTION }
            if (purchaseBars.isNotEmpty()) {
                return@withTransaction StartResult.Refused(
                    ExecutionRefusal.PurchaseBarsInRevision(
                        revisionId,
                        purchaseBars
                            .sortedWith(compareBy({ it.sequence }, { it.id }))
                            .map { PurchaseBar(planBarId = it.id, sequence = it.sequence) },
                    ),
                )
            }

            val decoded = ArrayList<Pair<PlanBarEntity, PlacedPart>>()
            for (bar in bars) {
                val parts = PlanBarParts.decodeOrNull(bar.partsJson)
                    ?: return@withTransaction StartResult.Refused(
                        ExecutionRefusal.CorruptBar(planBarId = bar.id, sequence = bar.sequence),
                    )
                for (part in parts) decoded += bar to part
            }
            if (decoded.isEmpty()) {
                // Bars with no part instances would print a ticket with no lines to tick off.
                return@withTransaction StartResult.Refused(ExecutionRefusal.NoCutSteps(revisionId))
            }

            val now = clock()
            val executionId = newId()
            val execution = CutExecutionEntity(
                id = executionId,
                planRevisionId = revisionId,
                jobId = jobId,
                // A row exists to be worked, so it is `IN_PROGRESS` the moment it is written: there
                // is no window in which the operator could start it "again".
                status = ExecutionStatus.IN_PROGRESS,
                startedAt = now,
                finishedAt = null,
                operatorNote = null,
                completionKey = newCompletionKey(),
            )
            executionDao.insert(execution)

            val steps = decoded.mapIndexed { index, (bar, part) ->
                CutStepExecutionEntity(
                    id = newId(),
                    executionId = executionId,
                    planBarId = bar.id,
                    // One global sequence per ticket: `7 of 12 cuts` has one derivation, and the
                    // derived number is never stored (DEC-cut-ticket-02).
                    sequence = index,
                    partId = part.partId,
                    plannedNm = part.lengthNm.raw,
                    actualNm = null,
                    status = CutStepStatus.NOT_STARTED,
                    issueNote = null,
                    completedAt = null,
                )
            }
            stepDao.insertAll(steps)

            // A hold created before the ticket belongs to this execution now (`D2-b`): otherwise
            // reconciliation would close only the holds it created and leave the job's own earlier
            // reservations `ACTIVE` forever.
            for (reservation in database.stockReservationDao().activeForJob(jobId)) {
                database.stockReservationDao().adopt(reservation.id, executionId)
            }

            val job = database.jobDao().byId(jobId)
            if (job != null && job.status.isBeforeCutting()) {
                database.jobDao().setStatus(jobId, JobStatus.IN_PROGRESS, now)
            }

            StartResult.Started(execution = execution, steps = steps)
        }

    // ---------------------------------------------------------------- working the ticket

    /**
     * Records the latest transition of one step.
     *
     * Only the latest status and timestamp survive (`DEC-cut-ticket-04`), which is why a re-mark back
     * to `NOT_STARTED` clears the recorded actual and the note instead of keeping a measurement the
     * status no longer claims. `REPLANNED` is refused here: it is the system's statement that work
     * moved into a newer revision, not an operator's opinion about this one
     * (`DEC-cut-ticket-03`).
     *
     * `PROBLEM` requires an issue note, because the only later reader of that status is someone
     * deciding what to do about it (`specs/cut-ticket-execution`). A measured `actualNm` requires a
     * status that says something was worked; measuring a step nobody cut is a measurement error
     * being filed as fact.
     */
    suspend fun recordStep(
        stepId: String,
        status: CutStepStatus,
        actualNm: Nm? = null,
        issueNote: String? = null,
    ): StepResult = database.withTransaction {
        val step = stepDao.byId(stepId)
            ?: return@withTransaction StepResult.Refused(ExecutionRefusal.StepMissing(stepId))
        val execution = executionDao.byId(step.executionId)
            ?: return@withTransaction StepResult.Refused(
                ExecutionRefusal.ExecutionMissing(step.executionId),
            )
        if (execution.status != ExecutionStatus.IN_PROGRESS &&
            execution.status != ExecutionStatus.NOT_STARTED
        ) {
            return@withTransaction StepResult.Refused(
                ExecutionRefusal.ExecutionNotWorkable(execution.id, execution.status),
            )
        }
        if (status == CutStepStatus.REPLANNED) {
            return@withTransaction StepResult.Refused(ExecutionRefusal.SystemOnlyStatus(stepId))
        }

        val cleanNote = issueNote.normalisedOrNull()
        if (status == CutStepStatus.PROBLEM && cleanNote == null) {
            return@withTransaction StepResult.Refused(ExecutionRefusal.ProblemNoteRequired(stepId))
        }
        if (actualNm != null) {
            if (status == CutStepStatus.NOT_STARTED) {
                return@withTransaction StepResult.Refused(ExecutionRefusal.ActualOnUnstartedStep(stepId))
            }
            if (actualNm.raw < Nm.MIN_RAW || actualNm.raw > Nm.MAX_RAW) {
                return@withTransaction StepResult.Refused(
                    ExecutionRefusal.InvalidActualLength(stepId, actualNm.raw),
                )
            }
        }

        val now = clock()
        val recordedActual = if (status == CutStepStatus.NOT_STARTED) null else actualNm?.raw
        val recordedNote = if (status == CutStepStatus.NOT_STARTED) null else cleanNote
        stepDao.record(
            stepId = step.id,
            status = status,
            actualNm = recordedActual,
            issueNote = recordedNote,
            completedAt = now,
        )
        if (execution.status == ExecutionStatus.NOT_STARTED) {
            executionDao.setStatus(execution.id, ExecutionStatus.IN_PROGRESS, null)
        }

        StepResult.Recorded(
            step.copy(
                status = status,
                actualNm = recordedActual,
                issueNote = recordedNote,
                completedAt = now,
            ),
        )
    }

    /**
     * Ends the cutting pass and hands the ticket to reconciliation.
     *
     * This is its own transition rather than a side effect of the last step, because "I am done at
     * the saw" is the operator's statement and the review is a different screen. Reconciliation
     * accepts `IN_PROGRESS` too, so a process death between the last cut and this tap loses nothing.
     */
    suspend fun finishCutting(executionId: String, operatorNote: String? = null): ExecutionResult =
        database.withTransaction {
            val execution = executionDao.byId(executionId)
                ?: return@withTransaction ExecutionResult.Refused(
                    ExecutionRefusal.ExecutionMissing(executionId),
                )
            if (!execution.status.isWorkable()) {
                return@withTransaction ExecutionResult.Refused(
                    ExecutionRefusal.ExecutionNotWorkable(executionId, execution.status),
                )
            }
            executionDao.setStatus(executionId, ExecutionStatus.AWAITING_RECONCILIATION, null)
            operatorNote.normalisedOrNull()?.let { executionDao.setOperatorNote(executionId, it) }
            ExecutionResult.Updated(execution.copy(status = ExecutionStatus.AWAITING_RECONCILIATION))
        }

    // ---------------------------------------------------------------- abandon

    /**
     * Abandons a ticket that never became physical work.
     *
     * The pre-work predicate is evaluated here, in code, from the step rows — not from a UI flag —
     * because it is the difference between a ticket that may say "no stock changed" and one that
     * must go through reconciliation (annex A §A.21.1–§A.21.3). The refusal carries the three
     * counts so the operator sees what was found rather than an accusation.
     *
     * The execution's own `ACTIVE` reservations are closed `RELEASED` with **no** movement: annex
     * A §A.21.2 says so, and it is true because nothing was consumed. The abandonment itself is
     * recorded on the execution (`ABANDONED`, `finishedAt`, and the operator's note); the schema has
     * no `abandonedBy` column, so the note is where a name goes — stated here rather than implied.
     *
     * A job left `IN_PROGRESS` by this ticket goes back to `READY` when its revision still holds, or
     * `PLANNED` when it does not, because a job whose ticket vanished must not look like work in
     * progress. A job in any other status is left alone: this repository did not set it.
     */
    suspend fun abandonExecution(executionId: String, note: String? = null): ExecutionResult =
        database.withTransaction {
            val execution = executionDao.byId(executionId)
                ?: return@withTransaction ExecutionResult.Refused(
                    ExecutionRefusal.ExecutionMissing(executionId),
                )
            if (execution.status == ExecutionStatus.RECONCILED ||
                execution.status == ExecutionStatus.ABANDONED
            ) {
                return@withTransaction ExecutionResult.Refused(
                    ExecutionRefusal.ExecutionNotWorkable(executionId, execution.status),
                )
            }

            val steps = stepDao.forExecution(executionId)
            val completed = steps.count { it.status == CutStepStatus.COMPLETED }
            val problem = steps.count { it.status == CutStepStatus.PROBLEM }
            val measured = steps.count { it.actualNm != null }
            if (!execution.status.isWorkable() || completed > 0 || problem > 0 || measured > 0) {
                return@withTransaction ExecutionResult.Refused(
                    ExecutionRefusal.BlockedByPhysicalWork(
                        executionId = executionId,
                        completedSteps = completed,
                        problemSteps = problem,
                        measuredSteps = measured,
                    ),
                )
            }

            val now = clock()
            for (reservation in database.stockReservationDao().activeForExecution(executionId)) {
                database.stockReservationDao().close(
                    reservationId = reservation.id,
                    status = ReservationStatus.RELEASED,
                    closedAt = now,
                    closingMovementId = null,
                )
                // A piece the ticket was holding returns to the shelf; a piece already `CONSUMED`
                // or `SCRAPPED` is never resurrected by a hold being released.
                reservation.pieceId?.let { pieceId ->
                    val piece = database.stockPieceDao().byId(pieceId)
                    if (piece != null) {
                        pieceStatusWhenHoldClosed(piece.status, consumed = false)?.let { next ->
                            database.stockPieceDao().setStatus(pieceId, next, now)
                        }
                    }
                }
            }

            executionDao.setStatus(executionId, ExecutionStatus.ABANDONED, now)
            note.normalisedOrNull()?.let { executionDao.setOperatorNote(executionId, it) }

            database.jobDao().byId(execution.jobId)?.let { job ->
                if (job.status == JobStatus.IN_PROGRESS) {
                    val revision = database.planRevisionDao().byId(execution.planRevisionId)
                    val restored =
                        if (revision != null && revision.state == PlanState.CURRENT) {
                            JobStatus.READY
                        } else {
                            JobStatus.PLANNED
                        }
                    database.jobDao().setStatus(job.id, restored, now)
                }
            }

            ExecutionResult.Updated(
                execution.copy(
                    status = ExecutionStatus.ABANDONED,
                    finishedAt = now,
                    operatorNote = note.normalisedOrNull() ?: execution.operatorNote,
                ),
            )
        }
}

/** A ticket can move only from these states; everything else is history. */
private fun ExecutionStatus.isWorkable(): Boolean =
    this == ExecutionStatus.NOT_STARTED || this == ExecutionStatus.IN_PROGRESS

/** The statuses a job may hold when its ticket is started, and no others. */
private fun JobStatus.isBeforeCutting(): Boolean =
    this == JobStatus.DRAFT || this == JobStatus.PLANNED || this == JobStatus.READY
