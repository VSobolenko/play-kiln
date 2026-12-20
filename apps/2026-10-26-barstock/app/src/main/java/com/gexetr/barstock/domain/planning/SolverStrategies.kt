package com.gexetr.barstock.domain.planning

import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.planning.Optimizer.CandidateInstance
import com.gexetr.barstock.domain.planning.Optimizer.PartInstance
import com.gexetr.barstock.domain.planning.Optimizer.SolvedBar
import com.gexetr.barstock.domain.planning.Optimizer.SolveOutcome

/**
 * Best-fit-decreasing (annex A §A.7 strategy 2).
 *
 * Parts are taken in the fixed descending order; each one goes into the **open** bar that leaves the
 * smallest feasible remainder (the tightest fit), and when none can take it a new bar is opened from
 * the candidate list in the documented tie-breaker order.
 *
 * The result is `BEST_FOUND` when every placeable part was placed. It is a heuristic: there is no
 * lower bound behind it, so a better plan may exist, and nothing here may call it optimal.
 */
internal fun solveBestFit(
    input: PlanInput,
    limits: SolverLimits,
    instances: List<PartInstance>,
    candidates: List<CandidateInstance>,
    progress: (Progress) -> Unit,
    cancellation: CancellationToken,
): SolveOutcome {
    if (instances.isEmpty()) {
        return SolveOutcome.Solved(
            bars = emptyList(),
            placedCount = 0,
            provenOptimal = false,
            searchIncomplete = false,
        )
    }

    val available = BooleanArray(candidates.size) { true }
    val openBars = ArrayList<OpenBar>(instances.size)
    var examinedNodes = 0
    var placed = 0
    val startedAt = System.nanoTime()
    var lastProgressAt = 0L

    for (instance in instances) {
        if (cancellation.isCancelled()) return SolveOutcome.Cancelled
        examinedNodes++

        // 1) The tightest fitting open bar.
        var bestIndex = -1
        var bestRemainder = Long.MAX_VALUE
        for (i in openBars.indices) {
            val bar = openBars[i]
            val candidate = candidates[bar.candidateIndex].candidate
            if (Optimizer.ruleFor(instance.materialSpecId, candidate.materialSpecId, input.compatibilityGroups) == null) {
                continue
            }
            val balance = KerfModel.evaluate(
                sourceLengthNm = candidate.lengthNm,
                trimStartNm = input.trimStartNm,
                trimEndNm = input.trimEndNm,
                kerfNm = input.kerfNm,
                partsNm = bar.parts.map { it.lengthNm } + instance.lengthNm,
            ) ?: continue
            if (balance.remainderNm.raw < bestRemainder) {
                bestRemainder = balance.remainderNm.raw
                bestIndex = i
            }
        }
        if (bestIndex >= 0) {
            openBars[bestIndex].parts.add(instance)
            placed++
            continue
        }

        // 2) A new bar, in the documented candidate order.
        for (ci in candidates.indices) {
            if (!available[ci]) continue
            val candidate = candidates[ci].candidate
            if (Optimizer.ruleFor(instance.materialSpecId, candidate.materialSpecId, input.compatibilityGroups) == null) {
                continue
            }
            if (!KerfModel.canHoldOnePart(
                    sourceLengthNm = candidate.lengthNm,
                    partNm = instance.lengthNm,
                    trimStartNm = input.trimStartNm,
                    trimEndNm = input.trimEndNm,
                    kerfNm = input.kerfNm,
                )
            ) {
                continue
            }
            available[ci] = false
            openBars += OpenBar(candidateIndex = ci, parts = mutableListOf(instance))
            placed++
            break
        }
        // No candidate admits this instance: it stays unplaced and the caller builds its row.

        val elapsed = (System.nanoTime() - startedAt) / 1_000_000L
        if (elapsed - lastProgressAt >= limits.progressIntervalMs) {
            lastProgressAt = elapsed
            progress(
                Progress(
                    phase = Progress.Phase.SEARCHING,
                    examinedNodes = examinedNodes,
                    placedInstances = placed,
                    totalInstances = instances.size,
                ),
            )
        }
    }

    val bars = openBars.map { bar ->
        SolvedBar(
            candidate = candidates[bar.candidateIndex].candidate,
            parts = bar.parts.toList(),
        )
    }
    return SolveOutcome.Solved(
        bars = bars,
        placedCount = bars.sumOf { it.parts.size },
        provenOptimal = false,
        searchIncomplete = false,
    )
}

/**
 * Exact branch-and-bound search (annex A §A.7 strategy 1, DEC-cut-01).
 *
 * The search is exhaustive up to symmetry — two branches that differ only in the order of parts on
 * a bar, or in which of several identical candidate bars was opened, are the same state and are
 * visited once — so an untruncated run is a proof within the model and may be labelled
 * `PROVEN_OPTIMAL`. A run stopped by the node budget claims nothing.
 *
 * Pruning is admissible only: a branch is cut when the remaining part length cannot fit in the
 * remaining capacity even with every kerf forgotten. No heuristic estimate is allowed to prune.
 */
internal fun solveExact(
    input: PlanInput,
    limits: SolverLimits,
    instances: List<PartInstance>,
    candidates: List<CandidateInstance>,
    progress: (Progress) -> Unit,
    cancellation: CancellationToken,
): SolveOutcome {
    val comparability = Optimizer.costComparability(input)
    val search = ExactSearch(
        input = input,
        limits = limits,
        instances = instances,
        candidates = candidates,
        comparability = comparability,
        progress = progress,
        cancellation = cancellation,
    )
    return search.run()
}

/** One bar being built during the exact search. Immutable so backtracking is a value swap. */
internal data class OpenBar(
    val candidateIndex: Int,
    val parts: MutableList<PartInstance>,
)

private data class BarState(
    val candidateIndex: Int,
    val parts: List<PartInstance>,
)

/** The total order two complete plans are compared by (annex A §A.7, DEC-cut-04). */
private data class PlanScore(
    val purchaseCostCents: Long,
    val purchaseLengthNm: Long,
    val purchaseBarCount: Int,
    val barCount: Int,
    val kerfLossNm: Long,
    val remainderNm: Long,
    val signature: String,
) {
    fun betterThan(other: PlanScore): Boolean = compare(this, other) < 0

    companion object {
        fun compare(a: PlanScore, b: PlanScore): Int {
            a.purchaseCostCents.compareTo(b.purchaseCostCents).let { if (it != 0) return it }
            a.purchaseLengthNm.compareTo(b.purchaseLengthNm).let { if (it != 0) return it }
            a.purchaseBarCount.compareTo(b.purchaseBarCount).let { if (it != 0) return it }
            a.barCount.compareTo(b.barCount).let { if (it != 0) return it }
            a.kerfLossNm.compareTo(b.kerfLossNm).let { if (it != 0) return it }
            a.remainderNm.compareTo(b.remainderNm).let { if (it != 0) return it }
            return a.signature.compareTo(b.signature)
        }
    }
}

private class ExactSearch(
    private val input: PlanInput,
    private val limits: SolverLimits,
    private val instances: List<PartInstance>,
    private val candidates: List<CandidateInstance>,
    private val comparability: CostComparability,
    private val progress: (Progress) -> Unit,
    private val cancellation: CancellationToken,
) {
    private var examinedNodes = 0
    private var truncated = false
    private var cancelled = false
    private var bestBars: List<BarState>? = null
    private var bestScore: PlanScore? = null
    private var lastProgressAt = 0L
    private val startedAt = System.nanoTime()

    fun run(): SolveOutcome {
        if (instances.isEmpty()) {
            return SolveOutcome.Solved(emptyList(), 0, provenOptimal = false, searchIncomplete = false)
        }

        depthFirst(
            index = 0,
            current = emptyList(),
            availability = List(candidates.size) { true },
        )

        if (cancelled) return SolveOutcome.Cancelled

        val solution = bestBars
        if (solution == null) {
            // No complete placement exists (or the budget stopped us before finding one). The
            // heuristic run produces the partial plan and the unplaced rows, so the operator still
            // sees the reason per part rather than a bare failure.
            val fallback = solveBestFit(input, limits, instances, candidates, progress, cancellation)
            if (fallback is SolveOutcome.Solved && truncated) {
                return fallback.copy(searchIncomplete = true)
            }
            return fallback
        }

        return SolveOutcome.Solved(
            bars = solution.map { state ->
                SolvedBar(
                    candidate = candidates[state.candidateIndex].candidate,
                    parts = state.parts,
                )
            },
            placedCount = solution.sumOf { it.parts.size },
            provenOptimal = !truncated,
            searchIncomplete = truncated,
        )
    }

    private fun depthFirst(
        index: Int,
        current: List<BarState>,
        availability: List<Boolean>,
    ) {
        if (cancelled || truncated) return
        if (cancellation.isCancelled()) {
            cancelled = true
            return
        }
        if (examinedNodes >= limits.nodeBudget) {
            truncated = true
            return
        }
        if (index == instances.size) {
            consider(current)
            return
        }

        val instance = instances[index]
        if (!capacityCanHoldRest(index, current, availability)) return

        examinedNodes++
        emitProgress(current)

        // (1) Place into an already-open bar. Two bars with the same candidate and the same multiset
        // of part lengths are the same state, so only the first is explored.
        val seenBarSignatures = HashSet<String>()
        current.forEachIndexed { position, bar ->
            val candidate = candidates[bar.candidateIndex].candidate
            if (Optimizer.ruleFor(instance.materialSpecId, candidate.materialSpecId, input.compatibilityGroups) == null) {
                return@forEachIndexed
            }
            val parts = bar.parts + instance
            if (KerfModel.evaluate(
                    sourceLengthNm = candidate.lengthNm,
                    trimStartNm = input.trimStartNm,
                    trimEndNm = input.trimEndNm,
                    kerfNm = input.kerfNm,
                    partsNm = parts.map { it.lengthNm },
                ) == null
            ) {
                return@forEachIndexed
            }
            val signature = "${bar.candidateIndex}:${parts.map { it.lengthNm.raw }.sorted().joinToString(",")}"
            if (!seenBarSignatures.add(signature)) return@forEachIndexed

            val next = current.toMutableList().also { it[position] = bar.copy(parts = parts) }
            depthFirst(index + 1, next, availability)
            if (cancelled || truncated) return
        }

        // (2) Open a new bar. Identical candidate bars are one choice.
        val seenCandidateSignatures = HashSet<String>()
        candidates.forEachIndexed { ci, entry ->
            if (!availability[ci]) return@forEachIndexed
            val candidate = entry.candidate
            if (Optimizer.ruleFor(instance.materialSpecId, candidate.materialSpecId, input.compatibilityGroups) == null) {
                return@forEachIndexed
            }
            val signature = "${candidate.sourceKind}|${candidate.materialSpecId}|${candidate.lengthNm.raw}"
            if (!seenCandidateSignatures.add(signature)) return@forEachIndexed
            if (!KerfModel.canHoldOnePart(
                    sourceLengthNm = candidate.lengthNm,
                    partNm = instance.lengthNm,
                    trimStartNm = input.trimStartNm,
                    trimEndNm = input.trimEndNm,
                    kerfNm = input.kerfNm,
                )
            ) {
                return@forEachIndexed
            }

            val next = current + BarState(candidateIndex = ci, parts = listOf(instance))
            val nextAvailability = availability.toMutableList().also { it[ci] = false }
            depthFirst(index + 1, next, nextAvailability)
            if (cancelled || truncated) return
        }
    }

    private fun consider(bars: List<BarState>) {
        val score = scoreOf(bars)
        val incumbent = bestScore
        if (incumbent == null || score.betterThan(incumbent)) {
            bestScore = score
            bestBars = bars
        }
    }

    private fun scoreOf(bars: List<BarState>): PlanScore {
        var purchaseCost = 0L
        var purchaseLength = 0L
        var purchaseBars = 0
        var kerfLoss = 0L
        var remainder = 0L
        val signature = StringBuilder()

        bars.forEach { bar ->
            val candidate = candidates[bar.candidateIndex].candidate
            val balance = requireNotNull(
                KerfModel.evaluate(
                    sourceLengthNm = candidate.lengthNm,
                    trimStartNm = input.trimStartNm,
                    trimEndNm = input.trimEndNm,
                    kerfNm = input.kerfNm,
                    partsNm = bar.parts.map { it.lengthNm },
                ),
            )
            kerfLoss += balance.kerfLossNm.raw
            remainder += balance.remainderNm.raw
            if (candidate.isPurchasable) {
                purchaseBars++
                purchaseLength += candidate.lengthNm.raw
                purchaseCost += candidate.unitPriceCents ?: 0L
            }
            signature
                .append(candidate.sourceId).append(':')
                .append(bar.parts.map { it.partId + "#" + it.ordinal }.sorted().joinToString(","))
                .append(';')
        }

        return PlanScore(
            // A missing or incomparable price is never read as zero: when comparison is not
            // possible the cost term is held constant so DEC-cut-04's length ordering decides.
            purchaseCostCents = if (comparability == CostComparability.COMPARABLE) purchaseCost else 0L,
            purchaseLengthNm = purchaseLength,
            purchaseBarCount = purchaseBars,
            barCount = bars.size,
            kerfLossNm = kerfLoss,
            remainderNm = remainder,
            signature = signature.toString(),
        )
    }

    /**
     * The only prune in this search: a **proven** infeasibility bound.
     *
     * Capacity is summed generously — every kerf is ignored and each open bar's current parts are
     * subtracted, so the bound can only over-estimate what is left. Cutting a branch when even that
     * over-estimate cannot hold the remaining parts is therefore sound, and it never cuts a branch
     * that could have produced a better plan.
     */
    private fun capacityCanHoldRest(
        index: Int,
        current: List<BarState>,
        availability: List<Boolean>,
    ): Boolean {
        var remainingParts = 0L
        for (i in index until instances.size) remainingParts += instances[i].lengthNm.raw

        var capacity = 0L
        current.forEach { bar ->
            val candidate = candidates[bar.candidateIndex].candidate
            val usable = candidate.lengthNm.raw - input.trimStartNm.raw - input.trimEndNm.raw
            val used = bar.parts.sumOf { it.lengthNm.raw }
            if (usable - used > 0) capacity += usable - used
        }
        availability.forEachIndexed { ci, isAvailable ->
            if (!isAvailable) return@forEachIndexed
            val candidate = candidates[ci].candidate
            val usable = candidate.lengthNm.raw - input.trimStartNm.raw - input.trimEndNm.raw
            if (usable > 0) capacity += usable
        }
        return capacity >= remainingParts
    }

    private fun emitProgress(current: List<BarState>) {
        val elapsed = (System.nanoTime() - startedAt) / 1_000_000L
        if (elapsed - lastProgressAt < limits.progressIntervalMs) return
        lastProgressAt = elapsed
        progress(
            Progress(
                phase = Progress.Phase.SEARCHING,
                examinedNodes = examinedNodes,
                placedInstances = current.sumOf { it.parts.size },
                totalInstances = instances.size,
            ),
        )
    }
}

/** Shared helper so the strategies and a test can ask "does this bar hold exactly this list". */
internal fun barFits(
    input: PlanInput,
    sourceLengthNm: Nm,
    partsNm: List<Nm>,
): Boolean = KerfModel.fits(
    sourceLengthNm = sourceLengthNm,
    trimStartNm = input.trimStartNm,
    trimEndNm = input.trimEndNm,
    kerfNm = input.kerfNm,
    partsNm = partsNm,
)
