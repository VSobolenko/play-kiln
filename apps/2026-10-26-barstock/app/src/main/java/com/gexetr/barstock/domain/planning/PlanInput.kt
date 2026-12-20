package com.gexetr.barstock.domain.planning

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.Nm

/** `SolverStatus` — annex A §A.5's closed set. The proof rule hangs off these values alone. */
enum class SolverStatus {
    /** Nothing could be placed; the result carries the unplaced list and is not an error. */
    INFEASIBLE,

    /** A plan was produced but neither proof nor a full search completed. */
    FEASIBLE,

    /** A completed best-fit-decreasing run: every placeable part placed, no lower bound behind it. */
    BEST_FOUND,

    /** The search space was exhausted (or every pruned bound provably cannot win). */
    PROVEN_OPTIMAL,

    /** The user cancelled. No revision is written and nothing is presented as a result. */
    CANCELLED,

    /** An engine or validation failure naming the bar and term. Never a silent fallback. */
    FAILED,
}

/** `Objective` — annex A §A.5's closed set. */
enum class Objective {
    /** The default. Compares purchase cost only when every purchase candidate's cost is known. */
    MINIMIZE_NEW_PURCHASE,

    /**
     * Present in the enum because the closed set defines it, **absent from the UI** until its
     * definition and tie-breakers are implemented and covered by the corpus (annex A §A.7,
     * DEC-cut-05). Requesting it is a refusal, never a disabled control that lies.
     */
    MINIMIZE_WASTE,
}

/** Why a requested part instance could not be placed (annex A §A.5 is silent; the spec fixes it). */
enum class UnplacedReason {
    /** No candidate of this specification (or shared group) is available to this job at all. */
    NO_COMPATIBLE_STOCK,

    /** Compatible stock exists, but no candidate is long enough for one part plus kerf and trim. */
    EXCEEDS_ALL_STOCK_LENGTHS,

    /** Compatible, long-enough candidates exist, but the quantity available to this job is spent. */
    INSUFFICIENT_STOCK_QUANTITY,

    /** Placing would exceed a declared job or solver limit. */
    EXCEEDS_JOB_LIMIT,
}

/** What a bar's material came from. A purchase option is never on-hand. */
enum class SourceKind {
    /** One physical bar of an `InventoryBatch`. */
    BATCH_BAR,

    /** One tracked offcut / remnant (a `StockPiece`). */
    STOCK_OFFCUT,

    /** A supplier offer that is a planning candidate only and can never execute (annex A §A.7). */
    PURCHASE_OPTION,
}

/** The rule that admitted a source for a part; recorded per bar so nothing is cross-spec silently. */
sealed interface CompatibilityRule {
    /** The candidate's material specification is the part's own. */
    data object SameSpec : CompatibilityRule

    /** An explicit shared compatibility group contains both, with its asserted equal attributes. */
    data class SharedGroup(val groupId: String) : CompatibilityRule
}

/** Whether a cost comparison was possible, which drives the "material-use plan" label. */
enum class CostComparability {
    COMPARABLE,
    MISSING,
    INCOMPARABLE,
}

/** One requested part row in the snapshot. */
data class PlanPart(
    val partId: String,
    val materialSpecId: String,
    val label: String,
    val requestedNm: Nm,
    val quantity: Int,
)

/**
 * One candidate source the solver may place parts on.
 *
 * `quantityAvailable` is **this job's** usable quantity, already net of other jobs' active
 * reservations (annex A §A.19.1). A batch with none left is not in the snapshot at all.
 *
 * @property unitPriceCents a supplier price for a purchase option, in minority units.
 * @property costBasisCents the recorded cost basis of an on-hand bar, when known.
 * @property reservedForThisJob true when this job holds the piece itself, so the plan screen can say
 *   `reserved for this job` (annex A §A.19.1, annex D §D2-b).
 */
data class StockCandidate(
    val sourceId: String,
    val sourceKind: SourceKind,
    val materialSpecId: String,
    val lengthNm: Nm,
    val quantityAvailable: Int,
    val unitPriceCents: Long? = null,
    val costBasisCents: Long? = null,
    val location: String? = null,
    val reservedForThisJob: Boolean = false,
) {
    /** Purchase options are candidates for buying, never for cutting. */
    val isPurchasable: Boolean get() = sourceKind == SourceKind.PURCHASE_OPTION
}

/** An explicit, persisted grouping that admits cross-spec assignment (annex A §A.4/spec §6.4). */
data class CompatibilityGroup(
    val groupId: String,
    val memberMaterialSpecIds: Set<String>,
    /** Which attributes the group asserts are equal — recorded, never inferred from field equality. */
    val assertedEqualAttributes: List<String>,
    val note: String? = null,
) {
    fun contains(materialSpecId: String): Boolean = materialSpecId in memberMaterialSpecIds
}

/** A material this job cannot use because another job's reservation holds it. */
data class MaterialBlockage(
    val materialSpecId: String,
    /** The reservation the operator has to release, phrased for the plan screen. */
    val note: String,
)

/** Solver budgets. Part of the snapshot and hashed into `inputDigest` (DEC-cut-02). */
data class SolverLimits(
    val nodeBudget: Int = DEFAULT_NODE_BUDGET,
    val timeCeilingMs: Long = DEFAULT_TIME_CEILING_MS,
    val progressIntervalMs: Long = DEFAULT_PROGRESS_INTERVAL_MS,
) {
    companion object {
        const val DEFAULT_NODE_BUDGET: Int = 250_000
        const val DEFAULT_TIME_CEILING_MS: Long = 10_000L
        const val DEFAULT_PROGRESS_INTERVAL_MS: Long = 120L
    }
}

/**
 * The consistent snapshot the engine plans against (annex A §A.7, spec § "Pure planning boundary").
 *
 * It is a value: no database handle, no clock, no locale, no device. `inventoryVersion` records the
 * shelf state the snapshot was taken from; it is **recorded**, and it never decides staleness on its
 * own (DEC-cut-12).
 */
data class PlanInput(
    val jobId: String,
    val parts: List<PlanPart>,
    val candidates: List<StockCandidate>,
    val kerfNm: Nm,
    val trimStartNm: Nm,
    val trimEndNm: Nm,
    val precision: DisplayPrecision,
    val objective: Objective,
    val minReusableNm: Nm,
    val compatibilityGroups: List<CompatibilityGroup> = emptyList(),
    /**
     * Materials this job cannot use because another job holds them. Recorded so an
     * `NO_COMPATIBLE_STOCK` unplaced row can name the reservation instead of leaving the operator
     * to guess (spec § "Every unplaced part carries one closed-set reason").
     */
    val blockedByOtherJobs: List<MaterialBlockage> = emptyList(),
    val inventoryVersion: Long = 0L,
    val limits: SolverLimits = SolverLimits(),
    val engineVersion: String = ENGINE_VERSION,
) {
    companion object {
        /**
         * The engine version stored on every `PlanRevision` and printed in the PDF footer. Bumping
         * it changes `inputDigest`, so a revision planned by an older engine reads `STALE` rather
         * than being silently re-used under new arithmetic.
         */
        const val ENGINE_VERSION: String = "barstock-engine-1.0.0"

        /** Annex A §A.3 ceilings, enforced before solving, never clamped. */
        const val MAX_PART_ROWS: Int = 500
        const val MAX_PART_INSTANCES: Int = 2_000
        const val MAX_CANDIDATE_PIECES: Int = 500
        const val MIN_QUANTITY: Int = 1
        const val MAX_QUANTITY: Int = 999
    }
}

/** Progress emitted at most every `progressIntervalMs` (DEC-cut-07). */
data class Progress(
    val phase: Phase,
    val examinedNodes: Int = 0,
    val placedInstances: Int = 0,
    val totalInstances: Int = 0,
) {
    enum class Phase { PREPARING, SEARCHING, FINISHING }
}

/**
 * Why a run failed. `FAILED` names the bar and the rule; it is never a silent downgrade to a
 * "good enough" plan (annex A §A.7, spec § "Deterministic solver strategy").
 */
data class PlanFailure(
    val rule: String,
    val barSequence: Int? = null,
    val term: String? = null,
    val detail: String? = null,
)

/** One bar of a produced plan. A prediction only — no disposition, no actual value (annex A §A.20). */
data class PlannedBar(
    val sequence: Int,
    val sourceKind: SourceKind,
    val sourceId: String?,
    val lengthNm: Nm,
    val trimStartNm: Nm,
    val trimEndNm: Nm,
    val kerfNm: Nm,
    val balance: KerfModel.BarBalance,
    val compatibilityRule: CompatibilityRule,
    /** The part instances on this bar, in cut order. */
    val parts: List<PlacedPart>,
    val reservedForThisJob: Boolean = false,
) {
    val remainderNm: Nm get() = balance.remainderNm
    val cutCount: Int get() = balance.cutCount
    val partLengthNm: Nm get() = balance.partLengthNm
    val kerfLossNm: Nm get() = balance.kerfLossNm
    val trimLossNm: Nm get() = balance.trimLossNm
}

/** One placed part instance. The ordinal distinguishes two instances of the same part row. */
data class PlacedPart(
    val partId: String,
    val instanceOrdinal: Int,
    val label: String,
    val lengthNm: Nm,
)

/** One unplaced part row, with exactly one closed-set reason (DEC-cut-06 order). */
data class UnplacedPart(
    val partId: String,
    val label: String,
    val materialSpecId: String,
    val requestedNm: Nm,
    val unplacedQuantity: Int,
    val reason: UnplacedReason,
    /** The reservations that caused a `NO_COMPATIBLE_STOCK`, named so the operator can act. */
    val blockingReservationNote: String? = null,
)

/** Totals, all integer, all derived from the validated bars rather than solver internals. */
data class PlanTotals(
    val requestedInstances: Int,
    val placedInstances: Int,
    val unplacedInstances: Int,
    val existingBarCount: Int,
    val existingLengthConsumedNm: Nm,
    val purchaseBarCount: Int,
    val purchaseLengthNm: Nm,
    val purchaseCostCents: Long?,
    val partLengthNm: Nm,
    val kerfLossNm: Nm,
    val trimLossNm: Nm,
    val remainderNm: Nm,
    val predictedReusableCount: Int,
    val predictedReusableNm: Nm,
    val predictedScrapNm: Nm,
    val kerfZero: Boolean,
    val perBar: List<BarTotal>,
) {
    /** One bar's contribution; predictions only, with no disposition and no stock reference. */
    data class BarTotal(
        val barId: String,
        val sourceKind: SourceKind,
        val sourceId: String?,
        val lengthNm: Nm,
        val trimNm: Nm,
        val kerfNm: Nm,
        val partNm: Nm,
        val remainderNm: Nm,
    )
}

/** What the pure engine returns. */
sealed interface PlanResult {

    /** A plan was produced. [status] says how much is known about its quality. */
    data class Success(
        val status: SolverStatus,
        val costComparability: CostComparability,
        val bars: List<PlannedBar>,
        val unplaced: List<UnplacedPart>,
        val totals: PlanTotals,
        val inputDigest: String,
        val engineVersion: String,
        val inventoryVersion: Long,
        val elapsedMs: Long = 0L,
    ) : PlanResult

    /** The user cancelled. No revision is written and this is never presented as a plan. */
    data object Cancelled : PlanResult

    /** An engine or validation failure naming the bar and term. */
    data class Failed(val failure: PlanFailure) : PlanResult
}

/**
 * A pre-solve refusal: the snapshot exceeded a declared bound. Carried as its own type so the UI
 * cannot accidentally render it as a plan with zero bars.
 */
data class AdmissionRefusal(val limit: String, val observed: Int, val allowed: Int) {
    fun message(): String = "$limit exceeded: observed $observed, allowed $allowed"
}
