package com.gexetr.barstock.data.ledger

import androidx.room.Transaction
import androidx.room.withTransaction
import com.gexetr.barstock.data.db.BarstockDatabase
import com.gexetr.barstock.data.db.CutExecutionEntity
import com.gexetr.barstock.data.db.CutStepExecutionEntity
import com.gexetr.barstock.data.db.ExecutionBarOutcomeEntity
import com.gexetr.barstock.data.db.PlanBarEntity
import com.gexetr.barstock.data.db.StockPieceEntity
import com.gexetr.barstock.data.ledger.ReconciliationPlanning.Planned
import com.gexetr.barstock.data.ledger.ReconciliationPlanning.Rejected
import com.gexetr.barstock.domain.ledger.BarCompletion
import com.gexetr.barstock.domain.ledger.ReconciliationCommand
import com.gexetr.barstock.domain.ledger.ReconciliationRefusal
import com.gexetr.barstock.domain.ledger.ReconciliationResult
import com.gexetr.barstock.domain.ledger.RemainderDecision
import com.gexetr.barstock.domain.ledger.LedgerWriteResult
import com.gexetr.barstock.domain.ledger.StockMovementCandidate
import com.gexetr.barstock.domain.ledger.pieceStatusWhenHoldClosed
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.RemainderDisposition
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.SourceDisposition
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.planning.SourceKind
import java.math.BigInteger
import java.util.UUID

/**
 * Confirming a cut ticket: the one transaction that turns a prediction into history
 * (annex A §A.20, `D26`–`D32`).
 *
 * ## Why this is one transaction and not six writes
 *
 * A reconciliation touches six tables — outcomes, movements, pieces, reservations, the execution and
 * the job — and every one of those writes is part of a single physical fact. A partial commit is not
 * a half-finished confirmation the operator could resume; it is a shop whose shelf, ledger and ticket
 * disagree, which is the class of defect that makes the ledger worthless. So the whole thing is one
 * `withTransaction` block: either the ticket is confirmed or nothing happened.
 *
 * `@Transaction` is on [confirm] because the brief names it, but a class outside a `@Dao` is not
 * processed by Room's compiler — the guarantee is the real `androidx.room.withTransaction` call in
 * the body, which is the same mechanism a generated DAO would use. The annotation is documentation
 * for a reader grepping for the boundary; the call is the boundary.
 *
 * ## Idempotency is the execution's `completionKey`
 *
 * The key exists from the moment the ticket is started (unique index on `cut_execution`), so it
 * survives a process death between the operator's tap and the commit. A second `confirm` for an
 * execution already `RECONCILED` returns its recorded outcomes and writes nothing. The movement
 * keys derived from the same `completionKey` are a redundant second line of defence, so even a
 * hypothetical re-entry inside the transaction cannot produce a second `CONSUMPTION` for one bar.
 *
 * ## What is *not* written
 *
 * A remainder the operator marked as scrap writes **no movement and creates no piece**: the
 * consumption movement is full-source (`−length`), so the scrap is already accounted for as material
 * that left the rack, and a `SCRAP` row for the same length would subtract it twice. The decision
 * survives on `ExecutionBarOutcome.remainderDisposition` and `actualRemainderNm`, which is where a
 * later reader should look — not in a fabricated ledger line.
 *
 * ## Reservations are closed, never left dangling
 *
 * Every `ACTIVE` hold the execution owns (`executionId` or `adoptedByExecutionId`) is closed:
 * `CONSUMED` when the material it held was cut, `RELEASED` when the source was confirmed untouched.
 * A hold that stayed `ACTIVE` after the job finished is a bar nobody can plan around, forever.
 */
class Reconciliation(
    private val database: BarstockDatabase,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val newQrToken: () -> String = { UUID.randomUUID().toString().replace("-", "") },
) {

    private val ledger: LedgerWriter by lazy { LedgerWriter(database.stockMovementDao()) }

    @Transaction
    suspend fun confirm(command: ReconciliationCommand): ReconciliationResult =
        database.withTransaction {
            val now = clock()
            val executionDao = database.cutExecutionDao()
            val execution = executionDao.byId(command.executionId)
                ?: return@withTransaction ReconciliationResult.Rejected(
                    ReconciliationRefusal.NoSuchExecution(command.executionId),
                )

            // The retry path. Returning the recorded rows is what lets the UI show "already
            // confirmed" instead of an error after the screen was killed mid-commit.
            if (execution.status == ExecutionStatus.RECONCILED) {
                return@withTransaction ReconciliationResult.AlreadyReconciled(
                    executionId = execution.id,
                    outcomes = database.executionBarOutcomeDao().forExecution(execution.id),
                )
            }
            if (execution.status != ExecutionStatus.NOT_STARTED &&
                execution.status != ExecutionStatus.IN_PROGRESS &&
                execution.status != ExecutionStatus.AWAITING_RECONCILIATION
            ) {
                return@withTransaction ReconciliationResult.Rejected(
                    ReconciliationRefusal.ExecutionNotOpen(execution.status),
                )
            }

            val job = database.jobDao().byId(execution.jobId)
                ?: return@withTransaction ReconciliationResult.Rejected(
                    ReconciliationRefusal.JobMissing(execution.jobId),
                )

            val bars = database.planBarDao().forRevision(execution.planRevisionId)
            val steps = database.cutStepExecutionDao().forExecution(execution.id)

            // Outcomes on an execution that is not reconciled are a state no path in this app
            // produces: refusing names it instead of overwriting the halves of a previous attempt.
            val existingOutcomes = database.executionBarOutcomeDao().countForExecution(execution.id)
            if (existingOutcomes > 0) {
                return@withTransaction ReconciliationResult.Rejected(
                    ReconciliationRefusal.InconsistentOutcomeRows(execution.id, existingOutcomes),
                )
            }

            val sources = loadSources(bars)
            val plan = when (val planning = ReconciliationPlanner.plan(

                    execution = execution,
                    bars = bars,
                    steps = steps,
                    completions = command.completions,
                    sources = sources,
                    minReusableNm = command.minReusableNm,
                )
            ) {
                is Rejected -> return@withTransaction ReconciliationResult.Rejected(planning.refusal)
                is Planned -> planning.plan
            }

            val written = writePlan(execution = execution, plan = plan, sources = sources, now = now)
            closeReservations(execution = execution, plan = plan, written = written, now = now)
            syncBatchCaches(written.batchIds)
            database.jobDao().setStatus(job.id, plan.jobStatus, now)
            executionDao.setStatus(execution.id, ExecutionStatus.RECONCILED, now)

            ReconciliationResult.Reconciled(
                executionId = execution.id,
                jobStatus = plan.jobStatus,
                outcomes = written.outcomes,
                movementsWritten = written.movementsWritten,
                piecesCreated = written.pieces,
                reservationsClosed = written.reservationsClosed,
            )
        }

    /**
     * The material and length of every source a plan bar points at, resolved before anything is
     * written.
     *
     * A closed `CONSUMPTION` movement requires the material specification, and a `PlanBar` records
     * only the source's id — so this map is the join the ledger needs. A bar whose source is gone is
     * refused by the planner rather than written with a guessed material.
     */
    private suspend fun loadSources(bars: List<PlanBarEntity>): Map<String, SourceFacts> {
        val batchDao = database.inventoryBatchDao()
        val pieceDao = database.stockPieceDao()
        val result = LinkedHashMap<String, SourceFacts>()
        for (bar in bars) {
            val sourceId = bar.sourceId ?: continue
            if (result.containsKey(sourceId)) continue
            val facts = when (bar.sourceKind) {
                SourceKind.BATCH_BAR -> batchDao.byId(sourceId)?.let {
                    SourceFacts(it.materialSpecId, it.lengthNm, it.unitCostCents)
                }

                SourceKind.STOCK_OFFCUT -> pieceDao.byId(sourceId)?.let {
                    SourceFacts(it.materialSpecId, it.lengthNm, it.costBasisCents)
                }

                // A purchase bar can never execute (annex A §A.7): no facts exist for it, and the
                // planner refuses a ticket that contains one before this map is read.
                SourceKind.PURCHASE_OPTION -> null
            }
            if (facts != null) result[sourceId] = facts
        }
        return result
    }

    private suspend fun writePlan(
        execution: CutExecutionEntity,
        plan: ReconciliationPlan,
        sources: Map<String, SourceFacts>,
        now: Long,
    ): Written {
        val outcomeDao = database.executionBarOutcomeDao()
        val pieceDao = database.stockPieceDao()
        val outcomes = ArrayList<ExecutionBarOutcomeEntity>(plan.drafts.size)
        val pieces = ArrayList<StockPieceEntity>()
        val batchIds = LinkedHashSet<String>()
        val movementByBar = LinkedHashMap<String, String>()
        var movementsWritten = 0

        for (draft in plan.drafts) {
            // The planner refuses a bar without a source, so absence here is a bug in this file and
            // not a state the shop can reach; failing loudly rolls the transaction back.
            val sourceId = checkNotNull(draft.sourceId) { "plan bar ${draft.planBarId} has no source" }
            val facts = checkNotNull(sources[sourceId]) { "no facts for source $sourceId" }

            var consumptionMovementId: String? = null
            var offcutPieceId: String? = null

            if (draft.disposition == SourceDisposition.CONSUMED) {
                val movementId = when (val appended = ledger.append(
                        StockMovementCandidate(
                            id = newId(),
                            type = MovementType.CONSUMPTION,
                            materialSpecId = facts.materialSpecId,
                            // Exactly one side of the pair is set: a batch bar is counted by the
                            // batch, an offcut is one piece, and writing both would count it twice.
                            batchId = sourceId.takeIf { draft.sourceKind == SourceKind.BATCH_BAR },
                            pieceId = sourceId.takeIf { draft.sourceKind == SourceKind.STOCK_OFFCUT },
                            // Full-source consumption (annex A §A.20): the whole bar leaves the
                            // rack; what remains is either a reusable offcut or scrap, never a
                            // partial row.
                            deltaQuantity = -1,
                            deltaLengthNm = -facts.lengthNm,
                            jobId = execution.jobId,
                            executionId = execution.id,
                            planRevisionId = execution.planRevisionId,
                            idempotencyKey = consumptionKey(execution.completionKey, draft.planBarId),
                            createdAt = now,
                        ),
                    )
                ) {
                    is LedgerWriteResult.Appended -> {
                        movementsWritten++
                        appended.movementId
                    }

                    // Only reachable if a previous attempt left this row committed, which the
                    // transaction forbids — but reading it back is cheaper than a second movement.
                    is LedgerWriteResult.AlreadyPresent -> appended.movementId

                    is LedgerWriteResult.Refused ->
                        error("consumption refused for plan bar ${draft.planBarId}: ${appended.refusal}")
                }
                consumptionMovementId = movementId
                movementByBar[draft.planBarId] = movementId
                if (draft.sourceKind == SourceKind.BATCH_BAR) batchIds += sourceId
                if (draft.sourceKind == SourceKind.STOCK_OFFCUT) {
                    closeSourcePiece(sourceId, consumed = true, now = now)
                }
            }

            if (draft.remainderDisposition == RemainderDisposition.REUSABLE) {
                val remainderNm = draft.actualRemainderNm ?: 0L
                val piece = StockPieceEntity(
                    id = newId(),
                    materialSpecId = facts.materialSpecId,
                    lengthNm = remainderNm,
                    status = StockPieceStatus.AVAILABLE,
                    // Required by the schema and by a shop: a piece nobody can walk to is not stock.
                    location = draft.remainderLocation.orEmpty(),
                    originJobId = execution.jobId,
                    originExecutionId = execution.id,
                    costBasisCents = proportionalCostBasis(facts.costBasisCents, remainderNm, facts.lengthNm),
                    qrToken = newQrToken(),
                    createdAt = now,
                    updatedAt = now,
                    measuredAt = now,
                )
                pieceDao.insert(piece)
                pieces += piece
                offcutPieceId = piece.id

                val appended = ledger.append(
                    StockMovementCandidate(
                        id = newId(),
                        type = MovementType.OFFCUT_CREATED,
                        materialSpecId = facts.materialSpecId,
                        batchId = null,
                        pieceId = piece.id,
                        // Nothing is added back to the batch: that bar was consumed in full above,
                        // and the piece is its own row with its own length.
                        deltaQuantity = 0,
                        deltaLengthNm = remainderNm,
                        jobId = execution.jobId,
                        executionId = execution.id,
                        planRevisionId = execution.planRevisionId,
                        idempotencyKey = offcutKey(execution.completionKey, draft.planBarId),
                        createdAt = now,
                    ),
                )
                if (appended is LedgerWriteResult.Appended) movementsWritten++
            }
            // A SCRAP remainder writes nothing: the consumption above already removed the full
            // source, and a scrap row for the same length would subtract it twice.

            val outcome = ExecutionBarOutcomeEntity(
                id = newId(),
                executionId = execution.id,
                planBarId = draft.planBarId,
                sourceKind = draft.sourceKind,
                sourceId = sourceId,
                sourceDisposition = draft.disposition,
                plannedLengthNm = draft.plannedLengthNm,
                actualSourceLengthNm = facts.lengthNm,
                actualRemainderNm = draft.actualRemainderNm,
                remainderDisposition = draft.remainderDisposition,
                offcutPieceId = offcutPieceId,
                consumptionMovementId = consumptionMovementId,
                overrideReason = null,
                varianceAcknowledged = false,
                varianceNote = null,
                createdAt = now,
                updatedAt = now,
                // Every disposition on this path was stated by the operator at confirmation; a
                // deferred remainder (`AWAITING_CONFIRMATION`) belongs to the post-confirmation
                // path, not to this one.
                resolvedAt = now,
            )
            outcomeDao.insert(outcome)
            outcomes += outcome
        }

        return Written(
            outcomes = outcomes,
            pieces = pieces,
            batchIds = batchIds,
            movementByBar = movementByBar,
            movementsWritten = movementsWritten,
        )
    }

    /**
     * Closes every hold this execution owns.
     *
     * A batch hold is `CONSUMED` only when **all** the bars drawn from that batch were consumed. A
     * hold has one status and the schema cannot split it, so a partially-consumed batch releases the
     * hold instead: the physical count has already dropped by the bars that were cut, and leaving the
     * remainder held would hide stock the shop can use.
     */
    private suspend fun closeReservations(
        execution: CutExecutionEntity,
        plan: ReconciliationPlan,
        written: Written,
        now: Long,
    ) {
        val reservationDao = database.stockReservationDao()
        val consumedSources = plan.drafts
            .filter { it.disposition == SourceDisposition.CONSUMED }
            .mapNotNull { it.sourceId }
            .toSet()
        val untouchedSources = plan.drafts
            .filter { it.disposition == SourceDisposition.UNTOUCHED }
            .mapNotNull { it.sourceId }
            .toSet()

        for (reservation in reservationDao.activeForExecution(execution.id)) {
            val sourceId = reservation.batchId ?: reservation.pieceId
            val consumed = sourceId != null &&
                sourceId in consumedSources &&
                sourceId !in untouchedSources

            // The movement that used the material, so a hold and the row that consumed it are
            // linkable in both directions. For a batch split across bars the last bar's movement is
            // chosen — the batch is the same, and a fixed rule keeps the record replayable.
            val closingMovement = if (consumed) {
                plan.drafts
                    .lastOrNull { it.sourceId == sourceId && it.disposition == SourceDisposition.CONSUMED }
                    ?.let { written.movementByBar[it.planBarId] }
            } else {
                null
            }

            reservationDao.close(
                reservationId = reservation.id,
                status = if (consumed) ReservationStatus.CONSUMED else ReservationStatus.RELEASED,
                closedAt = now,
                closingMovementId = closingMovement,
            )
            written.reservationsClosed++

            val pieceId = reservation.pieceId
            if (pieceId != null) closeSourcePiece(pieceId, consumed = consumed, now = now)
        }
    }

    /**
     * A piece's own status follows the hold that was just closed: a consumed piece becomes
     * `CONSUMED`, a released one returns to `AVAILABLE`. The mapping lives in
     * [pieceStatusWhenHoldClosed] so the manual release path in `InventoryRepository` cannot decide
     * it differently.
     */
    private suspend fun closeSourcePiece(pieceId: String, consumed: Boolean, now: Long) {
        val pieceDao = database.stockPieceDao()
        val piece = pieceDao.byId(pieceId) ?: return
        val next = pieceStatusWhenHoldClosed(piece.status, consumed) ?: return
        pieceDao.setStatus(pieceId, next, now)
    }

    /** The cache is set from the derived sum, never from arithmetic of our own (annex A §A.19.1). */
    private suspend fun syncBatchCaches(batchIds: Set<String>) {
        val batchDao = database.inventoryBatchDao()
        val movementDao = database.stockMovementDao()
        for (batchId in batchIds) {
            batchDao.setQuantityOnHand(batchId, movementDao.quantitySumForBatch(batchId))
        }
    }

    /** Mutable accumulator for the rows one confirmation produced. */
    private data class Written(
        val outcomes: List<ExecutionBarOutcomeEntity>,
        val pieces: List<StockPieceEntity>,
        val batchIds: Set<String>,
        val movementByBar: Map<String, String>,
        val movementsWritten: Int,
    ) {
        var reservationsClosed: Int = 0
    }

    private fun consumptionKey(completionKey: String, planBarId: String): String =
        MovementKeys.consumption(completionKey, planBarId)

    private fun offcutKey(completionKey: String, planBarId: String): String =
        MovementKeys.offcut(completionKey, planBarId)
}

/**
 * The redundant idempotency keys one confirmation derives from its `completionKey`.
 *
 * They are a function of values rather than an implementation detail of [Reconciliation] because
 * they are the second line of defence behind the `cut_execution` unique index, and a defence nobody
 * can exercise without a database is a defence nobody has checked. The properties that matter are
 * testable here: the same `(completionKey, planBarId)` always yields the same key, the two movement
 * families never collide with each other, and one bar's key never equals another bar's.
 *
 * `planBarId` is part of the key because a confirmation writes **one** movement per bar — a
 * completion-scoped key alone would let a second bar's `CONSUMPTION` look like a retry of the first
 * and be dropped as `AlreadyPresent`.
 */
internal object MovementKeys {

    fun consumption(completionKey: String, planBarId: String): String =
        "$completionKey:consumption:$planBarId"

    fun offcut(completionKey: String, planBarId: String): String =
        "$completionKey:offcut:$planBarId"
}


/** A source bar's immutable facts, as the ledger needs them. */
data class SourceFacts(
    val materialSpecId: String,
    val lengthNm: Long,
    val costBasisCents: Long?,
)

/**
 * The pure half of reconciliation: decisions only, no writes, no clock, no ids.
 *
 * It is separate on purpose. The mapping from a confirmation to outcomes is the rule the workshop
 * will argue with ("I marked it scrap and it said the remainder was reusable"), and a rule that can
 * only be exercised against a real Room database is a rule nobody tests. Here it is a function from
 * values to values, and `ReconciliationPlannerTest` drives every refusal.
 */
object ReconciliationPlanner {

    fun plan(
        execution: CutExecutionEntity,
        bars: List<PlanBarEntity>,
        steps: List<CutStepExecutionEntity>,
        completions: List<BarCompletion>,
        sources: Map<String, SourceFacts>,
        minReusableNm: Nm,
    ): ReconciliationPlanning {
        if (bars.isEmpty()) return Rejected(ReconciliationRefusal.NoPlanBars(execution.id))
        if (completions.isEmpty()) return Rejected(ReconciliationRefusal.NothingConfirmed)

        val byBar = LinkedHashMap<String, BarCompletion>()
        for (completion in completions) {
            if (byBar.put(completion.planBarId, completion) != null) {
                return Rejected(ReconciliationRefusal.DuplicateCompletion(completion.planBarId))
            }
        }
        val barIds = bars.map { it.id }.toSet()
        for (planBarId in byBar.keys) {
            if (planBarId !in barIds) {
                return Rejected(ReconciliationRefusal.UnknownPlanBar(planBarId))
            }
        }

        val stepsByBar = steps.groupBy { it.planBarId }
        val drafts = ArrayList<BarOutcomeDraft>(bars.size)

        for (bar in bars.sortedWith(compareBy({ it.sequence }, { it.id }))) {
            if (bar.sourceKind == SourceKind.PURCHASE_OPTION) {
                return Rejected(ReconciliationRefusal.PurchaseBarInExecution(bar.id))
            }
            val sourceId = bar.sourceId
                ?: return Rejected(ReconciliationRefusal.SourceMissing(bar.id))
            val facts = sources[sourceId]
                ?: return Rejected(ReconciliationRefusal.SourceMissing(bar.id))

            val completion = byBar[bar.id]
            if (completion == null) {
                if (stepsByBar[bar.id].orEmpty().isWorked()) {
                    return Rejected(ReconciliationRefusal.WorkedBarUnconfirmed(bar.id))
                }
                drafts += BarOutcomeDraft(
                    planBarId = bar.id,
                    sequence = bar.sequence,
                    sourceKind = bar.sourceKind,
                    sourceId = sourceId,
                    disposition = SourceDisposition.UNTOUCHED,
                    plannedLengthNm = bar.lengthNm,
                    sourceLengthNm = facts.lengthNm,
                    actualRemainderNm = null,
                    remainderDisposition = RemainderDisposition.NONE,
                    remainderLocation = null,
                )
                continue
            }

            val resolved = resolveRemainder(bar, completion.remainder, facts.lengthNm, minReusableNm)
            if (resolved is RemainderResolution.Refused) return Rejected(resolved.refusal)

            val remainder = (resolved as RemainderResolution.Resolved).remainder
            drafts += BarOutcomeDraft(
                planBarId = bar.id,
                sequence = bar.sequence,
                sourceKind = bar.sourceKind,
                sourceId = sourceId,
                disposition = SourceDisposition.CONSUMED,
                plannedLengthNm = bar.lengthNm,
                sourceLengthNm = facts.lengthNm,
                actualRemainderNm = remainder.measuredNm,
                remainderDisposition = remainder.disposition,
                remainderLocation = remainder.location,
            )
        }

        return Planned(
            ReconciliationPlan(
                executionId = execution.id,
                jobId = execution.jobId,
                drafts = drafts,
                jobStatus = if (steps.any { it.status == CutStepStatus.PROBLEM }) {
                    JobStatus.NEEDS_REVIEW
                } else {
                    JobStatus.COMPLETED
                },
            ),
        )
    }

    /**
     * Turns the operator's decision into a disposition, refusing the two states that would make the
     * record lie:
     *
     * - a **discarded remainder at or above the reusable floor** — material the shop could use is
     *   about to be thrown away, and no column would ever show it;
     * - a **kept remainder below the floor** — an offcut too short to cut anything from is not stock,
     *   it is a small piece of scrap with a QR label on it.
     *
     * A discarded remainder *below* the floor is normalised to `SCRAP` rather than refused: that is
     * what the operator meant, and asking them to restate it in the app's vocabulary is friction with
     * no safety value. A discarded zero-length remainder is a full consumption, not a scrap.
     */
    private fun resolveRemainder(
        bar: PlanBarEntity,
        decision: RemainderDecision,
        sourceLengthNm: Long,
        minReusableNm: Nm,
    ): RemainderResolution = when (decision) {
        RemainderDecision.None ->
            RemainderResolution.Resolved(ResolvedRemainder(null, RemainderDisposition.NONE, null))

        is RemainderDecision.Discard -> {
            val measured = decision.measuredRemainderNm.raw
            when {
                !measured.isValidRemainderOf(sourceLengthNm) -> RemainderResolution.Refused(
                    ReconciliationRefusal.InvalidRemainder(bar.id, measured, sourceLengthNm),
                )

                measured == 0L -> RemainderResolution.Resolved(
                    ResolvedRemainder(null, RemainderDisposition.NONE, null),
                )

                measured < minReusableNm.raw -> RemainderResolution.Resolved(
                    ResolvedRemainder(measured, RemainderDisposition.SCRAP, null),
                )

                else -> RemainderResolution.Refused(
                    ReconciliationRefusal.DispositionContradictsRemainder(
                        bar.id,
                        measured,
                        minReusableNm.raw,
                    ),
                )
            }
        }

        is RemainderDecision.Keep -> {
            val measured = decision.measuredRemainderNm.raw
            val location = decision.location.trim()
            when {
                location.isEmpty() -> RemainderResolution.Refused(
                    ReconciliationRefusal.RemainderLocationRequired(bar.id),
                )

                !measured.isValidRemainderOf(sourceLengthNm) -> RemainderResolution.Refused(
                    ReconciliationRefusal.InvalidRemainder(bar.id, measured, sourceLengthNm),
                )

                measured == 0L || measured < minReusableNm.raw -> RemainderResolution.Refused(
                    ReconciliationRefusal.RemainderBelowReusable(bar.id, measured, minReusableNm.raw),
                )

                else -> RemainderResolution.Resolved(
                    ResolvedRemainder(measured, RemainderDisposition.REUSABLE, location),
                )
            }
        }
    }

    /**
     * A remainder is a length *left of* the source: never negative, and strictly shorter than the
     * source it came from. Equal-to-source is not a remainder — nothing was cut — and longer than the
     * source is a measurement error, never a case to clamp.
     */
    private fun Long.isValidRemainderOf(sourceLengthNm: Long): Boolean =
        this >= 0L && this < sourceLengthNm
}

/** The planner's verdict. */
sealed interface ReconciliationPlanning {
    data class Planned(val plan: ReconciliationPlan) : ReconciliationPlanning

    data class Rejected(val refusal: ReconciliationRefusal) : ReconciliationPlanning
}

/** Everything a confirmation will write, decided before the first row exists. */
data class ReconciliationPlan(
    val executionId: String,
    val jobId: String,
    val drafts: List<BarOutcomeDraft>,
    val jobStatus: JobStatus,
)

/** One plan bar's outcome, with the physical facts the ledger row needs. */
data class BarOutcomeDraft(
    val planBarId: String,
    val sequence: Int,
    val sourceKind: SourceKind,
    val sourceId: String?,
    val disposition: SourceDisposition,
    val plannedLengthNm: Long,
    val sourceLengthNm: Long,
    val actualRemainderNm: Long?,
    val remainderDisposition: RemainderDisposition,
    val remainderLocation: String?,
)

private data class ResolvedRemainder(
    val measuredNm: Long?,
    val disposition: RemainderDisposition,
    val location: String?,
)

private sealed interface RemainderResolution {
    data class Resolved(val remainder: ResolvedRemainder) : RemainderResolution

    data class Refused(val refusal: ReconciliationRefusal) : RemainderResolution
}

/**
 * At least one step of this bar was actually worked: it left `NOT_STARTED`, or carries a measured
 * length even though its status was never advanced (`D37`). An untouched bar is the only one whose
 * hold may be released without a word from the operator.
 */
private fun List<CutStepExecutionEntity>.isWorked(): Boolean =
    any { it.status != CutStepStatus.NOT_STARTED || it.actualNm != null }

/**
 * The cost basis of a remainder, carried from its source in exact integer arithmetic.
 *
 * `unitCostCents` is the price of the **whole source bar**, so a remainder is worth the same fraction
 * of it: `unit × remaining ÷ source`, truncated toward zero. `BigInteger` is used for the intermediate
 * product only — a nanometre-scale length times a cent-scale price overflows a `Long` long before the
 * numbers get unusual — and the result is a `Long` of cents like every other amount in this app. An
 * unknown source cost stays unknown (`null`), never zero: zero is a claim that the material was free.
 */
internal fun proportionalCostBasis(unitCostCents: Long?, partNm: Long, wholeNm: Long): Long? {
    if (unitCostCents == null) return null
    if (wholeNm <= 0L || partNm <= 0L) return null
    if (partNm >= wholeNm) return unitCostCents
    return BigInteger.valueOf(unitCostCents)
        .multiply(BigInteger.valueOf(partNm))
        .divide(BigInteger.valueOf(wholeNm))
        .toLong()
}
