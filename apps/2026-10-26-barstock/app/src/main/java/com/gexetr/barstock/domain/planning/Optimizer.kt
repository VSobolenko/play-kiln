package com.gexetr.barstock.domain.planning

import com.gexetr.barstock.domain.measure.Nm

/**
 * Cooperative cancellation for a solver run (spec § "Deterministic solver strategy" rule 5).
 *
 * A cancelled run returns [PlanResult.Cancelled], writes no revision, leaves the active revision
 * untouched and is never presented as a plan.
 */
fun interface CancellationToken {
    fun isCancelled(): Boolean

    companion object {
        /** The default token: nothing is ever cancelled. */
        val None: CancellationToken = CancellationToken { false }
    }
}

/**
 * The pure planner (annex A §A.7).
 *
 * Nothing here touches a database, a clock, a locale, a device or the main thread: the entry point
 * takes a [PlanInput] value and returns a [PlanResult] value, and its only effect is the progress
 * callback. That purity is what lets every fixture in the corpus run as a JVM unit test.
 *
 * ## Strategy
 *
 * 1. **Exact search** — branch and bound, attempted only at ≤ 5 distinct part lengths, ≤ 3 candidate
 *    source bars and ≤ 12 part instances (DEC-cut-01), still subject to the node budget. Pruning
 *    happens **only** on a proven admissible bound: a branch is cut when the remaining parts cannot
 *    physically fit in the remaining capacity. No heuristic estimate prunes anything.
 * 2. **Best-fit-decreasing** otherwise, with the annex A §A.7 tie-breakers.
 *
 * The status follows the strategy that ran, never the result's attractiveness: only an exhausted
 * search may say `PROVEN_OPTIMAL`, and a completed heuristic run is `BEST_FOUND`.
 */
object Optimizer {

    internal const val EXACT_MAX_DISTINCT_LENGTHS = 5
    internal const val EXACT_MAX_CANDIDATE_BARS = 3
    internal const val EXACT_MAX_INSTANCES = 12

    /**
     * Plans [input] against its own snapshot.
     *
     * @param limits the budgets that are hashed into `inputDigest` (DEC-cut-02); defaults to the
     *   snapshot's own.
     * @param progress emitted no more often than `progressIntervalMs` (DEC-cut-07).
     * @param cancellation checked at least once per expanded node and per bar.
     */
    fun plan(
        input: PlanInput,
        limits: SolverLimits = input.limits,
        progress: (Progress) -> Unit = {},
        cancellation: CancellationToken = CancellationToken.None,
    ): PlanResult {
        val startedAt = System.nanoTime()

        admit(input)?.let { refusal -> return PlanResult.Failed(refusal) }

        if (input.objective == Objective.MINIMIZE_WASTE) {
            // The enum carries it because the closed set defines it; the UI never offers it and the
            // engine does not pretend to implement it (annex A §A.7, DEC-cut-05).
            return PlanResult.Failed(
                PlanFailure(
                    rule = "OBJECTIVE_UNIMPLEMENTED",
                    detail = "MINIMIZE_WASTE has no implemented definition or tie-breakers in v1",
                ),
            )
        }

        val instances = expandInstances(input)
        val candidates = expandCandidates(input, instances.size)

        if (cancellation.isCancelled()) return PlanResult.Cancelled

        progress(Progress(phase = Progress.Phase.PREPARING, totalInstances = instances.size))

        val eligibility = ExactEligibility.of(input, instances.size, candidates.size)
        val outcome = if (eligibility.eligible) {
            solveExact(
                input = input,
                limits = limits,
                instances = instances,
                candidates = candidates,
                progress = progress,
                cancellation = cancellation,
            )
        } else {
            solveBestFit(
                input = input,
                limits = limits,
                instances = instances,
                candidates = candidates,
                progress = progress,
                cancellation = cancellation,
            )
        }

        when (outcome) {
            is SolveOutcome.Cancelled -> return PlanResult.Cancelled
            is SolveOutcome.Failed -> return PlanResult.Failed(outcome.failure)
            is SolveOutcome.Solved -> {
                if (cancellation.isCancelled()) return PlanResult.Cancelled

                progress(Progress(phase = Progress.Phase.FINISHING, placedInstances = outcome.placedCount))

                val bars = materialise(outcome.bars, input)
                val unplaced = buildUnplacedRows(input, bars)
                val comparability = costComparability(input)

                val findings = PlanValidator.validate(input = input, bars = bars, unplaced = unplaced)
                if (findings.isNotEmpty()) {
                    val first = findings.first()
                    return PlanResult.Failed(
                        PlanFailure(
                            rule = first.rule,
                            barSequence = first.barSequence,
                            term = first.term,
                            detail = first.detail,
                        ),
                    )
                }

                val totals = computeTotals(input, bars, unplaced, comparability)

                val status = when {
                    unplaced.isNotEmpty() -> SolverStatus.INFEASIBLE
                    outcome.provenOptimal -> SolverStatus.PROVEN_OPTIMAL
                    outcome.searchIncomplete -> SolverStatus.FEASIBLE
                    else -> SolverStatus.BEST_FOUND
                }

                return PlanResult.Success(
                    status = status,
                    costComparability = comparability,
                    bars = bars,
                    unplaced = unplaced,
                    totals = totals,
                    inputDigest = PlanInputDigest.compute(input),
                    engineVersion = input.engineVersion,
                    inventoryVersion = input.inventoryVersion,
                    elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L,
                )
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Admission
    // ---------------------------------------------------------------------------------------------

    /**
     * Annex A §A.3's bounds, enforced **before** solving. Every failure is a readable refusal naming
     * the limit and the observed count; nothing is clamped, truncated or partially solved.
     */
    private fun admit(input: PlanInput): PlanFailure? {
        if (input.parts.isEmpty()) {
            return PlanFailure(rule = "EMPTY_JOB", detail = "a job requires at least one part row")
        }
        if (input.parts.size > PlanInput.MAX_PART_ROWS) {
            return PlanFailure(
                rule = "LIMIT_EXCEEDED",
                detail = "part rows ${input.parts.size} exceed the ${PlanInput.MAX_PART_ROWS} row limit",
            )
        }

        input.parts.firstOrNull { it.quantity !in PlanInput.MIN_QUANTITY..PlanInput.MAX_QUANTITY }?.let { part ->
            return PlanFailure(
                rule = "QUANTITY_OUT_OF_RANGE",
                detail = "part '${part.partId}' has quantity ${part.quantity}; " +
                    "the accepted range is ${PlanInput.MIN_QUANTITY}...${PlanInput.MAX_QUANTITY}",
            )
        }

        input.parts.firstOrNull { !it.requestedNm.isPositive || it.requestedNm.raw > Nm.MAX_RAW }?.let { part ->
            return PlanFailure(
                rule = "LENGTH_OUT_OF_RANGE",
                detail = "part '${part.partId}' has length ${part.requestedNm.raw} nm; " +
                    "the accepted range is above 0 and at most ${Nm.MAX_RAW} nm",
            )
        }

        val instanceCount = input.parts.sumOf { it.quantity }
        if (instanceCount > PlanInput.MAX_PART_INSTANCES) {
            return PlanFailure(
                rule = "LIMIT_EXCEEDED",
                detail = "part instances $instanceCount exceed the ${PlanInput.MAX_PART_INSTANCES} instance limit",
            )
        }

        if (input.kerfNm.isNegative || input.trimStartNm.isNegative || input.trimEndNm.isNegative) {
            return PlanFailure(rule = "INVALID_KERF", detail = "kerf and trims must be zero or positive")
        }
        if (input.minReusableNm.isNegative) {
            return PlanFailure(rule = "INVALID_MIN_REUSABLE", detail = "minReusableNm must be zero or positive")
        }

        val candidateCount = expandCandidates(input, instanceCount).size
        if (candidateCount > PlanInput.MAX_CANDIDATE_PIECES) {
            return PlanFailure(
                rule = "LIMIT_EXCEEDED",
                detail = "candidate pieces $candidateCount exceed the ${PlanInput.MAX_CANDIDATE_PIECES} piece limit",
            )
        }
        return null
    }

    // ---------------------------------------------------------------------------------------------
    // Snapshot expansion
    // ---------------------------------------------------------------------------------------------

    /** One requested part instance. The ordinal distinguishes two instances of the same row. */
    internal data class PartInstance(
        val partId: String,
        val ordinal: Int,
        val label: String,
        val materialSpecId: String,
        val lengthNm: Nm,
    )

    /** One physical (or purchasable) bar the solver may open. */
    internal data class CandidateInstance(
        val index: Int,
        val candidate: StockCandidate,
    )

    /**
     * Expands part rows into instances in the solver's fixed order: descending `requestedNm`, then
     * ascending `partId`, then the instance ordinal (DEC-cut-03). An unspecified order would make
     * determinism untestable.
     */
    private fun expandInstances(input: PlanInput): List<PartInstance> {
        val result = ArrayList<PartInstance>(input.parts.sumOf { it.quantity })
        input.parts.sortedWith(compareBy({ it.partId }, { it.materialSpecId })).forEach { part ->
            for (ordinal in 0 until part.quantity) {
                result += PartInstance(
                    partId = part.partId,
                    ordinal = ordinal,
                    label = part.label,
                    materialSpecId = part.materialSpecId,
                    lengthNm = part.requestedNm,
                )
            }
        }
        return result.sortedWith(
            compareByDescending<PartInstance> { it.lengthNm.raw }
                .thenBy { it.partId }
                .thenBy { it.ordinal },
        )
    }

    /**
     * Expands candidates into one entry per physical bar, in the annex A §A.7 tie-breaker order.
     *
     * A purchase option expands up to the number of part instances, because buying more bars than
     * there are parts to put on them can never help the plan.
     */
    private fun expandCandidates(input: PlanInput, instanceCount: Int): List<CandidateInstance> {
        val ordered = input.candidates.sortedWith(
            compareBy(
                // (a) existing shop stock before purchase options
                { kindRank(it.sourceKind) },
                // (b) longer before shorter — the annex names offcuts explicitly, and the same
                // preference is applied to batch bars so the order stays total.
                { -it.lengthNm.raw },
                // (d) stable ordering by stock id
                { it.sourceId },
            ),
        )
        val result = ArrayList<CandidateInstance>()
        var index = 0
        ordered.forEach { candidate ->
            val copies = if (candidate.isPurchasable) {
                instanceCount.coerceAtLeast(1)
            } else {
                candidate.quantityAvailable
            }
            for (i in 0 until copies) {
                result += CandidateInstance(index = index++, candidate = candidate)
            }
        }
        return result
    }

    private fun kindRank(kind: SourceKind): Int = when (kind) {
        SourceKind.BATCH_BAR -> 0
        SourceKind.STOCK_OFFCUT -> 1
        SourceKind.PURCHASE_OPTION -> 2
    }

    /**
     * The rule that admits a candidate for a part, or `null` when the assignment is forbidden.
     *
     * Length, a display name, a supplier string and a matching profile description never establish
     * compatibility (spec § "Compatibility is a material specification identity"): only an equal
     * `materialSpecId` or an explicit persisted group does.
     */
    internal fun ruleFor(
        partMaterialSpecId: String,
        candidateMaterialSpecId: String,
        groups: List<CompatibilityGroup>,
    ): CompatibilityRule? {
        if (partMaterialSpecId == candidateMaterialSpecId) return CompatibilityRule.SameSpec
        val admitting = groups
            .filter { it.contains(partMaterialSpecId) && it.contains(candidateMaterialSpecId) }
            .minByOrNull { it.groupId }
            ?: return null
        return CompatibilityRule.SharedGroup(admitting.groupId)
    }

    // ---------------------------------------------------------------------------------------------
    // Materialisation
    // ---------------------------------------------------------------------------------------------

    /** A bar a strategy produced, before its balance is re-derived by [KerfModel]. */
    internal data class SolvedBar(
        val candidate: StockCandidate,
        val parts: List<PartInstance>,
    )

    private fun materialise(bars: List<SolvedBar>, input: PlanInput): List<PlannedBar> =
        bars.mapIndexed { position, solved ->
            val balance = requireNotNull(
                KerfModel.evaluate(
                    sourceLengthNm = solved.candidate.lengthNm,
                    trimStartNm = input.trimStartNm,
                    trimEndNm = input.trimEndNm,
                    kerfNm = input.kerfNm,
                    partsNm = solved.parts.map { it.lengthNm },
                ),
            ) { "strategy produced a bar whose balance does not hold" }

            PlannedBar(
                sequence = position + 1,
                sourceKind = solved.candidate.sourceKind,
                sourceId = solved.candidate.sourceId,
                lengthNm = solved.candidate.lengthNm,
                trimStartNm = input.trimStartNm,
                trimEndNm = input.trimEndNm,
                kerfNm = input.kerfNm,
                balance = balance,
                compatibilityRule = ruleForBar(solved, input),
                parts = solved.parts.map { instance ->
                    PlacedPart(
                        partId = instance.partId,
                        instanceOrdinal = instance.ordinal,
                        label = instance.label,
                        lengthNm = instance.lengthNm,
                    )
                },
                reservedForThisJob = solved.candidate.reservedForThisJob,
            )
        }

    /** The most permissive rule that admitted every part on the bar, recorded rather than re-inferred. */
    internal fun ruleForBar(
        candidateSpec: String,
        partSpecs: List<String>,
        groups: List<CompatibilityGroup>,
    ): CompatibilityRule {
        if (partSpecs.all { it == candidateSpec }) return CompatibilityRule.SameSpec
        val admittingGroups = partSpecs
            .mapNotNull { partSpec -> ruleFor(partSpec, candidateSpec, groups) }
            .filterIsInstance<CompatibilityRule.SharedGroup>()
            .map { it.groupId }
            .toSet()
        return admittingGroups.minOrNull()
            ?.let { CompatibilityRule.SharedGroup(it) }
            ?: CompatibilityRule.SameSpec
    }

    private fun ruleForBar(bar: SolvedBar, input: PlanInput): CompatibilityRule =
        ruleForBar(
            candidateSpec = bar.candidate.materialSpecId,
            partSpecs = bar.parts.map { it.materialSpecId },
            groups = input.compatibilityGroups,
        )

    // ---------------------------------------------------------------------------------------------
    // Unplaced reasons
    // ---------------------------------------------------------------------------------------------

    /**
     * Builds one row per unplaced part, choosing the reason by the documented precedence
     * (DEC-cut-06): `EXCEEDS_JOB_LIMIT` → `NO_COMPATIBLE_STOCK` → `EXCEEDS_ALL_STOCK_LENGTHS` →
     * `INSUFFICIENT_STOCK_QUANTITY`. `EXCEEDS_JOB_LIMIT` is caught at admission, so it is never
     * produced here.
     */
    private fun buildUnplacedRows(input: PlanInput, bars: List<PlannedBar>): List<UnplacedPart> {
        val placedByPart = bars
            .flatMap { it.parts }
            .groupingBy { it.partId }
            .eachCount()

        val rows = ArrayList<UnplacedPart>()
        input.parts.forEach { part ->
            val missing = part.quantity - (placedByPart[part.partId] ?: 0)
            if (missing <= 0) return@forEach

            val compatibleCandidates = input.candidates.filter { candidate ->
                ruleFor(part.materialSpecId, candidate.materialSpecId, input.compatibilityGroups) != null
            }
            val reason = when {
                compatibleCandidates.isEmpty() -> UnplacedReason.NO_COMPATIBLE_STOCK
                compatibleCandidates.none { candidate ->
                    KerfModel.canHoldOnePart(
                        sourceLengthNm = candidate.lengthNm,
                        partNm = part.requestedNm,
                        trimStartNm = input.trimStartNm,
                        trimEndNm = input.trimEndNm,
                        kerfNm = input.kerfNm,
                    )
                } -> UnplacedReason.EXCEEDS_ALL_STOCK_LENGTHS
                else -> UnplacedReason.INSUFFICIENT_STOCK_QUANTITY
            }

            val blockage = input.blockedByOtherJobs.firstOrNull { it.materialSpecId == part.materialSpecId }
            rows += UnplacedPart(
                partId = part.partId,
                label = part.label,
                materialSpecId = part.materialSpecId,
                requestedNm = part.requestedNm,
                unplacedQuantity = missing,
                reason = reason,
                blockingReservationNote = if (reason == UnplacedReason.NO_COMPATIBLE_STOCK) blockage?.note else null,
            )
        }
        return rows
    }

    // ---------------------------------------------------------------------------------------------
    // Totals
    // ---------------------------------------------------------------------------------------------

    /**
     * Whether a purchase-cost comparison is possible at all (DEC-cut-11). A missing cost is never
     * treated as zero, which is why this is computed from the snapshot and drives the label.
     */
    internal fun costComparability(input: PlanInput): CostComparability {
        val purchasable = input.candidates.filter { it.isPurchasable }
        if (purchasable.isEmpty()) return CostComparability.COMPARABLE
        val priced = purchasable.count { it.unitPriceCents != null }
        return when (priced) {
            0 -> CostComparability.MISSING
            purchasable.size -> CostComparability.COMPARABLE
            else -> CostComparability.INCOMPARABLE
        }
    }

    private fun computeTotals(
        input: PlanInput,
        bars: List<PlannedBar>,
        unplaced: List<UnplacedPart>,
        comparability: CostComparability,
    ): PlanTotals {
        val existing = bars.filter { it.sourceKind != SourceKind.PURCHASE_OPTION }
        val purchase = bars.filter { it.sourceKind == SourceKind.PURCHASE_OPTION }

        val reusable = bars.filter { it.remainderNm.isPositive && it.remainderNm >= input.minReusableNm }
        val scrap = bars.filter { it.remainderNm.isPositive && it.remainderNm < input.minReusableNm }

        val purchaseCost = if (comparability == CostComparability.COMPARABLE) {
            purchase.sumOf { bar ->
                input.candidates.firstOrNull { it.sourceId == bar.sourceId }?.unitPriceCents ?: 0L
            }
        } else {
            null
        }

        return PlanTotals(
            requestedInstances = bars.sumOf { it.parts.size } + unplaced.sumOf { it.unplacedQuantity },
            placedInstances = bars.sumOf { it.parts.size },
            unplacedInstances = unplaced.sumOf { it.unplacedQuantity },
            existingBarCount = existing.size,
            existingLengthConsumedNm = Nm.sum(existing.map { it.lengthNm }),
            purchaseBarCount = purchase.size,
            purchaseLengthNm = Nm.sum(purchase.map { it.lengthNm }),
            purchaseCostCents = purchaseCost,
            partLengthNm = Nm.sum(bars.map { it.partLengthNm }),
            kerfLossNm = Nm.sum(bars.map { it.kerfLossNm }),
            trimLossNm = Nm.sum(bars.map { it.trimLossNm }),
            remainderNm = Nm.sum(bars.map { it.remainderNm }),
            predictedReusableCount = reusable.size,
            predictedReusableNm = Nm.sum(reusable.map { it.remainderNm }),
            predictedScrapNm = Nm.sum(scrap.map { it.remainderNm }),
            kerfZero = input.kerfNm.isZero,
            perBar = bars.map { bar ->
                PlanTotals.BarTotal(
                    barId = "bar-${bar.sequence}",
                    sourceKind = bar.sourceKind,
                    sourceId = bar.sourceId,
                    lengthNm = bar.lengthNm,
                    trimNm = bar.trimLossNm,
                    kerfNm = bar.kerfLossNm,
                    partNm = bar.partLengthNm,
                    remainderNm = bar.remainderNm,
                )
            },
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Strategy result protocol
    // ---------------------------------------------------------------------------------------------

    internal sealed interface SolveOutcome {
        data class Solved(
            val bars: List<SolvedBar>,
            val placedCount: Int,
            /** The search space was exhausted, or every pruned bound provably cannot win. */
            val provenOptimal: Boolean,
            /** The node budget stopped the search before exhaustion, so no proof is claimed. */
            val searchIncomplete: Boolean,
        ) : SolveOutcome

        data object Cancelled : SolveOutcome

        data class Failed(val failure: PlanFailure) : SolveOutcome
    }

    /** DEC-cut-01's entry condition, derived once so both the run and a test can ask it. */
    internal data class ExactEligibility(val eligible: Boolean) {
        companion object {
            fun of(input: PlanInput, instanceCount: Int, candidateCount: Int): ExactEligibility {
                val distinctLengths = input.parts.map { it.requestedNm.raw }.distinct().size
                return ExactEligibility(
                    eligible = distinctLengths <= EXACT_MAX_DISTINCT_LENGTHS &&
                        candidateCount <= EXACT_MAX_CANDIDATE_BARS &&
                        instanceCount <= EXACT_MAX_INSTANCES,
                )
            }
        }
    }
}
