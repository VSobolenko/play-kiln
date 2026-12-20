package com.gexetr.barstock.domain.planning

/**
 * The independent re-check of a produced plan (annex A §A.7, spec § "PlanValidator independently
 * re-checks every bar", FR-OPT-006…008).
 *
 * It is a **separate component from the solver**, it runs before a plan is displayed, saved or used
 * to start an execution, and it recomputes everything it judges from the plan's own ordered part
 * lists — it never trusts a number the solver stored. That is the whole point: a solver and a
 * checker written by the same author agree about their shared mistake unless the checker derives its
 * answer from scratch.
 *
 * Each rule below is one of the spec's eight, and each carries a fixture that builds a deliberately
 * invalid plan and observes the rejection (a validator that cannot fail is not a validator).
 */
object PlanValidator {

    /** One rule violation, naming the bar and the term so a message never has to guess. */
    data class Finding(
        val rule: String,
        val barSequence: Int? = null,
        val term: String? = null,
        val detail: String? = null,
    )

    /** Rule ids, so a test and the UI name the same string. */
    object Rules {
        const val PART_COUNT = "PART_COUNT_MISMATCH"
        const val UNKNOWN_PART = "UNKNOWN_PART"
        const val UNPLACED_QUANTITY = "UNPLACED_QUANTITY_INVALID"
        const val DUPLICATE_INSTANCE = "DUPLICATE_PART_INSTANCE"
        const val BALANCE = "BAR_BALANCE_INVALID"
        const val CASE = "BAR_CASE_INVALID"
        const val MATERIAL_MISMATCH = "MATERIAL_SPEC_MISMATCH"
        const val RULE_MISMATCH = "COMPATIBILITY_RULE_MISMATCH"
        const val OVER_ALLOCATION = "OVER_ALLOCATION"
        const val UNKNOWN_SOURCE = "UNKNOWN_SOURCE"
        const val SOURCE_KIND = "SOURCE_KIND_MISMATCH"
        const val UNPLACED_PLACEABLE = "UNPLACED_PART_PLACEABLE"
        const val STEP_LIST = "STEP_LIST_INVALID"
    }

    /**
     * Returns every finding, in rule order. An empty list means the plan is internally consistent;
     * a non-empty one is a `FAILED` result, never a note.
     */
    fun validate(
        input: PlanInput,
        bars: List<PlannedBar>,
        unplaced: List<UnplacedPart>,
    ): List<Finding> {
        val findings = ArrayList<Finding>()
        val partsById = input.parts.associateBy { it.partId }
        val candidatesById = input.candidates.groupBy { it.sourceId }

        checkCounts(input, bars, unplaced, partsById, findings)
        checkInstances(bars, partsById, findings)
        checkBars(input, bars, candidatesById, partsById, findings)
        checkAllocation(input, bars, candidatesById, findings)
        checkSourceKinds(bars, candidatesById, findings)
        checkUnplacedPlaceable(input, bars, unplaced, partsById, candidatesById, findings)
        checkStepLists(bars, findings)

        return findings
    }

    // 1 + 2 — every requested instance placed exactly `quantity` times, or unplaced with a reason;
    // never both, never neither; no instance in two places.
    private fun checkCounts(
        input: PlanInput,
        bars: List<PlannedBar>,
        unplaced: List<UnplacedPart>,
        partsById: Map<String, PlanPart>,
        findings: MutableList<Finding>,
    ) {
        val placedByPart = bars.flatMap { it.parts }.groupingBy { it.partId }.eachCount()
        val unplacedByPart = HashMap<String, Int>()
        for (row in unplaced) {
            if (row.unplacedQuantity <= 0) {
                findings += Finding(
                    rule = Rules.UNPLACED_QUANTITY,
                    detail = "part '${row.partId}' is listed as unplaced with quantity " +
                        "${row.unplacedQuantity}; an unplaced row must be positive",
                )
            }
            unplacedByPart.merge(row.partId, row.unplacedQuantity.coerceAtLeast(0), Int::plus)
        }

        for (part in input.parts.sortedBy { it.partId }) {
            val placed = placedByPart[part.partId] ?: 0
            val missing = unplacedByPart[part.partId] ?: 0
            if (placed + missing != part.quantity) {
                findings += Finding(
                    rule = Rules.PART_COUNT,
                    detail = "part '${part.partId}' requested ${part.quantity}, " +
                        "placed $placed, unplaced $missing",
                )
            }
            if (placed > 0 && missing > 0) {
                findings += Finding(
                    rule = Rules.PART_COUNT,
                    detail = "part '${part.partId}' is both placed ($placed) and unplaced ($missing)",
                )
            }
        }

        for (partId in unplacedByPart.keys.sorted()) {
            if (partsById[partId] == null) {
                findings += Finding(
                    rule = Rules.UNKNOWN_PART,
                    detail = "unplaced row names part '$partId', which is not in the snapshot",
                )
            }
        }
    }

    private fun checkInstances(
        bars: List<PlannedBar>,
        partsById: Map<String, PlanPart>,
        findings: MutableList<Finding>,
    ) {
        val seen = HashSet<String>()
        for (bar in bars) {
            for (placed in bar.parts) {
                val part = partsById[placed.partId]
                if (part == null) {
                    findings += Finding(
                        rule = Rules.UNKNOWN_PART,
                        barSequence = bar.sequence,
                        detail = "bar ${bar.sequence} carries part '${placed.partId}', " +
                            "which is not in the snapshot",
                    )
                    continue
                }
                if (placed.instanceOrdinal !in 0 until part.quantity) {
                    findings += Finding(
                        rule = Rules.PART_COUNT,
                        barSequence = bar.sequence,
                        detail = "bar ${bar.sequence} carries instance ${placed.instanceOrdinal} " +
                            "of part '${placed.partId}', whose quantity is ${part.quantity}",
                    )
                }
                val key = "${placed.partId}#${placed.instanceOrdinal}"
                if (!seen.add(key)) {
                    findings += Finding(
                        rule = Rules.DUPLICATE_INSTANCE,
                        barSequence = bar.sequence,
                        detail = "part '${placed.partId}' instance ${placed.instanceOrdinal} " +
                            "appears on more than one bar",
                    )
                }
            }
        }
    }

    // 3 + 4 — the balance is re-derived from the ordered part list and must equal the stored one,
    // with every term non-negative and exactly one annex A §A.4 case holding.
    private fun checkBars(
        input: PlanInput,
        bars: List<PlannedBar>,
        candidatesById: Map<String, List<StockCandidate>>,
        partsById: Map<String, PlanPart>,
        findings: MutableList<Finding>,
    ) {
        for (bar in bars.sortedBy { it.sequence }) {
            val partsNm = bar.parts.map { it.lengthNm }

            if (bar.trimStartNm != input.trimStartNm ||
                bar.trimEndNm != input.trimEndNm ||
                bar.kerfNm != input.kerfNm
            ) {
                findings += Finding(
                    rule = Rules.BALANCE,
                    barSequence = bar.sequence,
                    term = "kerf/trim",
                    detail = "bar ${bar.sequence} carries kerf ${bar.kerfNm.raw} nm and trims " +
                        "${bar.trimStartNm.raw}/${bar.trimEndNm.raw} nm, but the snapshot says " +
                        "${input.kerfNm.raw} and ${input.trimStartNm.raw}/${input.trimEndNm.raw}",
                )
            }

            val recomputed = KerfModel.evaluate(
                sourceLengthNm = bar.lengthNm,
                trimStartNm = bar.trimStartNm,
                trimEndNm = bar.trimEndNm,
                kerfNm = bar.kerfNm,
                partsNm = partsNm,
            )
            if (recomputed == null) {
                // Neither annex A §A.4 case holds: the bar does not fit and must not be presented.
                findings += Finding(
                    rule = Rules.CASE,
                    barSequence = bar.sequence,
                    term = "remainder",
                    detail = "bar ${bar.sequence} satisfies neither the exact nor the remainder " +
                        "case for ${partsNm.size} part(s) on ${bar.lengthNm.raw} nm",
                )
                continue
            }

            if (!recomputed.balances) {
                findings += Finding(
                    rule = Rules.BALANCE,
                    barSequence = bar.sequence,
                    term = "balance",
                    detail = "bar ${bar.sequence} does not satisfy " +
                        "L = tS + tE + Σp + cutCount·k + r",
                )
            }
            if (recomputed.cutCount != bar.balance.cutCount) {
                findings += Finding(
                    rule = Rules.BALANCE,
                    barSequence = bar.sequence,
                    term = "cutCount",
                    detail = "bar ${bar.sequence} stored cut count ${bar.balance.cutCount}; " +
                        "re-derived ${recomputed.cutCount}",
                )
            }
            if (recomputed.remainderNm != bar.balance.remainderNm) {
                findings += Finding(
                    rule = Rules.BALANCE,
                    barSequence = bar.sequence,
                    term = "remainder",
                    detail = "bar ${bar.sequence} stored remainder ${bar.balance.remainderNm.raw} nm; " +
                        "re-derived ${recomputed.remainderNm.raw} nm",
                )
            }
            if (recomputed.trimCuts != bar.balance.trimCuts ||
                recomputed.trimLossNm != bar.balance.trimLossNm ||
                recomputed.sourceLengthNm != bar.balance.sourceLengthNm ||
                recomputed.kerfNm != bar.balance.kerfNm ||
                recomputed.partsNm != bar.balance.partsNm
            ) {
                findings += Finding(
                    rule = Rules.BALANCE,
                    barSequence = bar.sequence,
                    term = "terms",
                    detail = "bar ${bar.sequence} stored balance terms differ from the re-derived ones",
                )
            }

            // Rule 4: the declared case must be the one the arithmetic holds, and its remainder must
            // be shaped like that case (exact ⇒ 0, remainder ⇒ strictly positive).
            val declaredCase = bar.balance.case
            val caseConsistent = when (declaredCase) {
                KerfModel.BalanceCase.EXACT -> bar.balance.remainderNm.isZero
                KerfModel.BalanceCase.REMAINDER -> bar.balance.remainderNm.isPositive
            }
            if (!caseConsistent || declaredCase != recomputed.case) {
                findings += Finding(
                    rule = Rules.CASE,
                    barSequence = bar.sequence,
                    term = "case",
                    detail = "bar ${bar.sequence} declares ${declaredCase.name} with remainder " +
                        "${bar.balance.remainderNm.raw} nm; the model holds ${recomputed.case.name}",
                )
            }

            // Rule 5: the source's specification must be admissible for every part on the bar, and
            // the rule recorded on the bar must be the one that admits them.
            val candidate = candidatesById[bar.sourceId]?.firstOrNull()
            if (candidate == null) {
                findings += Finding(
                    rule = Rules.UNKNOWN_SOURCE,
                    barSequence = bar.sequence,
                    detail = "bar ${bar.sequence} names source '${bar.sourceId}', " +
                        "which is not in the snapshot",
                )
                continue
            }

            var admittedAll = true
            for (placed in bar.parts) {
                val partSpec = partsById[placed.partId]?.materialSpecId ?: continue
                if (Optimizer.ruleFor(partSpec, candidate.materialSpecId, input.compatibilityGroups) == null) {
                    admittedAll = false
                    findings += Finding(
                        rule = Rules.MATERIAL_MISMATCH,
                        barSequence = bar.sequence,
                        detail = "bar ${bar.sequence} carries part '${placed.partId}' of spec " +
                            "'$partSpec' on source spec '${candidate.materialSpecId}'",
                    )
                }
            }

            if (admittedAll) {
                val derived = Optimizer.ruleForBar(
                    candidateSpec = candidate.materialSpecId,
                    partSpecs = bar.parts.mapNotNull { partsById[it.partId]?.materialSpecId },
                    groups = input.compatibilityGroups,
                )
                if (derived != bar.compatibilityRule) {
                    findings += Finding(
                        rule = Rules.RULE_MISMATCH,
                        barSequence = bar.sequence,
                        detail = "bar ${bar.sequence} records ${bar.compatibilityRule}; " +
                            "the admitting rule is $derived",
                    )
                }
            }
        }
    }

    // 6 — no source consumed beyond its snapshot quantity, and no bar invents a length.
    private fun checkAllocation(
        input: PlanInput,
        bars: List<PlannedBar>,
        candidatesById: Map<String, List<StockCandidate>>,
        findings: MutableList<Finding>,
    ) {
        val consumed = HashMap<String, Int>()
        for (bar in bars) {
            val candidate = candidatesById[bar.sourceId]?.firstOrNull() ?: continue
            if (bar.lengthNm != candidate.lengthNm) {
                findings += Finding(
                    rule = Rules.OVER_ALLOCATION,
                    barSequence = bar.sequence,
                    term = "length",
                    detail = "bar ${bar.sequence} uses ${bar.lengthNm.raw} nm from source " +
                        "'${candidate.sourceId}', whose length is ${candidate.lengthNm.raw} nm",
                )
            }
            if (!candidate.isPurchasable) {
                consumed.merge(candidate.sourceId, 1, Int::plus)
            }
        }

        for (sourceId in consumed.keys.sorted()) {
            val used = consumed.getValue(sourceId)
            val available = input.candidates.first { it.sourceId == sourceId }.quantityAvailable
            if (used > available) {
                findings += Finding(
                    rule = Rules.OVER_ALLOCATION,
                    term = "quantity",
                    detail = "source '$sourceId' is consumed by $used bars but only " +
                        "$available piece(s) are available to this job",
                )
            }
        }
    }

    // 7 — a purchase bar is never presented as on-hand, and an on-hand bar never as a purchase.
    private fun checkSourceKinds(
        bars: List<PlannedBar>,
        candidatesById: Map<String, List<StockCandidate>>,
        findings: MutableList<Finding>,
    ) {
        for (bar in bars) {
            val candidate = candidatesById[bar.sourceId]?.firstOrNull() ?: continue
            val treatedAsPurchase = bar.sourceKind == SourceKind.PURCHASE_OPTION
            if (bar.sourceKind != candidate.sourceKind || treatedAsPurchase != candidate.isPurchasable) {
                findings += Finding(
                    rule = Rules.SOURCE_KIND,
                    barSequence = bar.sequence,
                    detail = "bar ${bar.sequence} is recorded as ${bar.sourceKind} but source " +
                        "'${candidate.sourceId}' is ${candidate.sourceKind}",
                )
            }
        }
    }

    // 8 (first half) — an unplaced row must describe something the returned plan actually cannot
    // take. A part that still fits an existing bar is a solver defect, not an unplaced part.
    private fun checkUnplacedPlaceable(
        input: PlanInput,
        bars: List<PlannedBar>,
        unplaced: List<UnplacedPart>,
        partsById: Map<String, PlanPart>,
        candidatesById: Map<String, List<StockCandidate>>,
        findings: MutableList<Finding>,
    ) {
        for (row in unplaced.sortedBy { it.partId }) {
            val part = partsById[row.partId] ?: continue
            if (row.unplacedQuantity <= 0) continue

            val fitsAnywhere = bars.any { bar ->
                val candidate = candidatesById[bar.sourceId]?.firstOrNull()
                candidate != null &&
                    Optimizer.ruleFor(
                        part.materialSpecId,
                        candidate.materialSpecId,
                        input.compatibilityGroups,
                    ) != null &&
                    KerfModel.evaluate(
                        sourceLengthNm = bar.lengthNm,
                        trimStartNm = bar.trimStartNm,
                        trimEndNm = bar.trimEndNm,
                        kerfNm = bar.kerfNm,
                        partsNm = bar.parts.map { it.lengthNm } + part.requestedNm,
                    ) != null
            }
            if (fitsAnywhere) {
                findings += Finding(
                    rule = Rules.UNPLACED_PLACEABLE,
                    detail = "part '${row.partId}' is listed as unplaced (${row.reason.name}) but " +
                        "still fits a bar in the returned plan",
                )
            }
        }
    }

    // 8 (second half) — a bar with no step list cannot be executed, and the sequence must be a
    // total order so the ticket can be walked.
    private fun checkStepLists(bars: List<PlannedBar>, findings: MutableList<Finding>) {
        for (bar in bars.sortedBy { it.sequence }) {
            if (bar.parts.isEmpty()) {
                findings += Finding(
                    rule = Rules.STEP_LIST,
                    barSequence = bar.sequence,
                    detail = "bar ${bar.sequence} has no parts, so its step list is empty",
                )
            }
            if (bar.parts.any { !it.lengthNm.isPositive }) {
                findings += Finding(
                    rule = Rules.STEP_LIST,
                    barSequence = bar.sequence,
                    detail = "bar ${bar.sequence} carries a part whose length is not positive",
                )
            }
        }

        val sequences = bars.map { it.sequence }
        if (sequences.distinct().size != sequences.size) {
            findings += Finding(
                rule = Rules.STEP_LIST,
                term = "sequence",
                detail = "two bars share a sequence number, so the step list cannot be ordered",
            )
        }
    }
}
