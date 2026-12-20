package com.gexetr.barstock.domain.planning

import com.gexetr.barstock.domain.measure.Nm

/**
 * The one kerf and end-trim model (annex A §A.4).
 *
 * Solver, [PlanValidator], the plan diagram, the step list, the totals and the PDF each consume
 * this object and **none** computes a kerf, trim or cut count of its own. That single-definition
 * rule is what stops a plan from charging 0.375 in of kerf while the ticket prints 0.25.
 *
 * ## The model, in words
 *
 * - A **trim** is length removed to square an end. A non-zero trim is **one cut** and consumes one
 *   kerf.
 * - A **cut** separates a part from the bar. There is one kerf between any two adjacent separated
 *   segments.
 * - **No cut is charged where a part terminates the bar exactly**: with a zero remainder and no tail
 *   trim, the bar's own end is the part's end.
 *
 * ## The balance, solved in two mutually exclusive cases
 *
 * | Case | Cut count | Required relation |
 * |---|---|---|
 * | **Exact** (`r = 0`) | `trimCuts + max(0, n − 1)` | `usable − Σpᵢ − cutCount·k = 0` |
 * | **Remainder** (`r > 0`) | `trimCuts + n` | `r = usable − Σpᵢ − cutCount·k > 0` |
 *
 * A bar is feasible when **exactly one** case holds. The two cannot both hold — the exact case
 * requires `r = 0` and the remainder case requires `r > 0` — so there is no tie to break and no
 * code path may treat one as a fallback for the other. A bar whose numbers satisfy neither is
 * invalid, and [PlanValidator] rejects the plan naming the failing term.
 */
object KerfModel {

    /** Which of annex A §A.4's two cases a bar satisfied. */
    enum class BalanceCase {
        /** `r = 0`: the last part terminates the bar, so one fewer cut is charged. */
        EXACT,

        /** `r > 0`: every part is separated and the remnant is a real length. */
        REMAINDER,
    }

    /**
     * The re-derived arithmetic of one bar.
     *
     * @property cutCount the number of saw cuts, re-derived from the ordered part list — never read
     *   from a stored solver value.
     * @property remainder the length left after the parts, the trims and every charged kerf.
     * @property case which annex A §A.4 case held.
     * @property trimCuts how many cuts the non-zero trims charge (`0…2`).
     */
    data class BarBalance(
        val sourceLengthNm: Nm,
        val trimStartNm: Nm,
        val trimEndNm: Nm,
        val kerfNm: Nm,
        val partsNm: List<Nm>,
        val trimCuts: Int,
        val cutCount: Int,
        val remainderNm: Nm,
        val case: BalanceCase,
    ) {
        val usableNm: Nm get() = sourceLengthNm - trimStartNm - trimEndNm

        val partLengthNm: Nm get() = Nm.sum(partsNm)

        val kerfLossNm: Nm get() = kerfNm * cutCount.toLong()

        val trimLossNm: Nm get() = trimStartNm + trimEndNm

        /**
         * True when every term is non-negative and the invariant holds exactly:
         * `L = tS + tE + Σpᵢ + cutCount·k + r`.
         */
        val balances: Boolean
            get() {
                if (partsNm.any { it.isNegative }) return false
                if (sourceLengthNm.isNegative || trimStartNm.isNegative || trimEndNm.isNegative) return false
                if (kerfNm.isNegative) return false
                if (remainderNm.isNegative) return false
                val derived = trimStartNm +
                    trimEndNm +
                    partLengthNm +
                    kerfLossNm +
                    remainderNm
                return derived == sourceLengthNm
            }
    }

    /**
     * Evaluates one bar from its ordered part list.
     *
     * Returns `null` when neither case holds — that is the honest answer, and the caller must treat
     * it as an infeasible bar rather than force a fit.
     */
    fun evaluate(
        sourceLengthNm: Nm,
        trimStartNm: Nm,
        trimEndNm: Nm,
        kerfNm: Nm,
        partsNm: List<Nm>,
    ): BarBalance? {
        if (partsNm.isEmpty()) return null
        if (partsNm.any { !it.isPositive }) return null
        if (trimStartNm.isNegative || trimEndNm.isNegative || kerfNm.isNegative) return null

        val usable = sourceLengthNm - trimStartNm - trimEndNm
        if (!usable.isPositive) return null

        val trimCuts = (if (trimStartNm.isPositive) 1 else 0) + (if (trimEndNm.isPositive) 1 else 0)
        val partSum = Nm.sum(partsNm)
        val n = partsNm.size

        // Case 1 — exact: the last part terminates the bar.
        val exactCuts = trimCuts + maxOf(0, n - 1)
        val exactRemainder = usable - partSum - (kerfNm * exactCuts.toLong())
        val exactHolds = exactRemainder.isZero

        // Case 2 — remainder: every part separated, and the remnant is a real positive length.
        val remainderCuts = trimCuts + n
        val remainder = usable - partSum - (kerfNm * remainderCuts.toLong())
        val remainderHolds = remainder.isPositive

        // Exactly one case must hold. Both holding is arithmetically impossible for a non-negative
        // kerf; neither holding is the honest "does not fit", and it is reported as such rather
        // than forced into the nearer case.
        return when {
            exactHolds && !remainderHolds -> BarBalance(
                sourceLengthNm = sourceLengthNm,
                trimStartNm = trimStartNm,
                trimEndNm = trimEndNm,
                kerfNm = kerfNm,
                partsNm = partsNm,
                trimCuts = trimCuts,
                cutCount = exactCuts,
                remainderNm = Nm.ZERO,
                case = BalanceCase.EXACT,
            )

            remainderHolds && !exactHolds -> BarBalance(
                sourceLengthNm = sourceLengthNm,
                trimStartNm = trimStartNm,
                trimEndNm = trimEndNm,
                kerfNm = kerfNm,
                partsNm = partsNm,
                trimCuts = trimCuts,
                cutCount = remainderCuts,
                remainderNm = remainder,
                case = BalanceCase.REMAINDER,
            )

            else -> null
        }
    }

    /**
     * The smallest number of nanometres a bar must supply to hold one part, including the trims and
     * the kerf the annex model requires.
     *
     * This is the "mandatory kerf and trim" a proven lower bound may prune on (spec § "Deterministic
     * solver strategy"): it is derived from this model, never estimated.
     */
    fun minimumSourceForOnePart(partNm: Nm, trimStartNm: Nm, trimEndNm: Nm, kerfNm: Nm): Nm {
        val trimCuts = (if (trimStartNm.isPositive) 1 else 0) + (if (trimEndNm.isPositive) 1 else 0)
        // A bar holding exactly one part needs a positive remainder, so it pays trimCuts + 1 cuts.
        val cuts = trimCuts + 1
        // One nanometre of remainder is the smallest positive remnant.
        return partNm + trimStartNm + trimEndNm + (kerfNm * cuts.toLong()) + Nm(1L)
    }

    /** True when a bar of [sourceLengthNm] can hold [partNm] at all under this model. */
    fun canHoldOnePart(
        sourceLengthNm: Nm,
        partNm: Nm,
        trimStartNm: Nm,
        trimEndNm: Nm,
        kerfNm: Nm,
    ): Boolean = evaluate(
        sourceLengthNm = sourceLengthNm,
        trimStartNm = trimStartNm,
        trimEndNm = trimEndNm,
        kerfNm = kerfNm,
        partsNm = listOf(partNm),
    ) != null

    /**
     * True when [partsNm] is a feasible bar under this model, in **either** case.
     *
     * This is the predicate a greedy placement uses while it grows a bar: an added part is
     * accepted only if the enlarged list still balances. A list that stops balancing is not
     * "almost a fit" — it is infeasible, and the part goes elsewhere.
     */
    fun fits(
        sourceLengthNm: Nm,
        trimStartNm: Nm,
        trimEndNm: Nm,
        kerfNm: Nm,
        partsNm: List<Nm>,
    ): Boolean = evaluate(sourceLengthNm, trimStartNm, trimEndNm, kerfNm, partsNm) != null
}
