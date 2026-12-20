package com.gexetr.barstock.ui.plan

import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.planning.CompatibilityRule
import com.gexetr.barstock.domain.planning.CostComparability
import com.gexetr.barstock.domain.planning.KerfModel
import com.gexetr.barstock.domain.planning.PlanTotals
import com.gexetr.barstock.domain.planning.PlacedPart
import com.gexetr.barstock.domain.planning.PlannedBar
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.UnplacedPart
import com.gexetr.barstock.domain.planning.UnplacedReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The document-level consistency rule of `specs/reports-and-backup`, driven as values.
 *
 * The rule exists because the report's bars and its totals are two documents: the bars are rows with
 * a `partsJson`, the counts are a `totalsJson`, and a revision whose two halves disagree would print
 * a sheet that adds up on no page. Nothing here touches a database, a renderer or a device — the
 * refusal is a pure function of the four numbers, which is the only way it can be exercised on every
 * commit.
 */
class PlanDocumentTest {

    @Test
    fun aConsistentRevisionBecomesAPlan() {
        val bar = bar(sequence = 1, partsInches = listOf(6, 6))

        val result = PlanDocument.assemble(
            status = SolverStatus.PROVEN_OPTIMAL,
            costComparability = CostComparability.COMPARABLE,
            bars = listOf(bar),
            unplaced = emptyList(),
            totals = totals(bars = listOf(total(bar))),
            inputDigest = DIGEST,
            engineVersion = ENGINE,
            inventoryVersion = 4,
        )

        val ready = result as PlanDocument.Result.Ready
        assertEquals(1, ready.plan.bars.size)
        assertEquals(2, ready.plan.totals.placedInstances)
        assertEquals(SolverStatus.PROVEN_OPTIMAL, ready.plan.status)
        assertEquals(DIGEST, ready.plan.inputDigest)
        assertEquals(4L, ready.plan.inventoryVersion)
    }

    @Test
    fun aPartCountThatDisagreesWithTheTotalsIsRefused() {
        val bar = bar(sequence = 1, partsInches = listOf(6, 6))

        val result = PlanDocument.assemble(
            status = SolverStatus.BEST_FOUND,
            costComparability = CostComparability.COMPARABLE,
            bars = listOf(bar),
            unplaced = emptyList(),
            // The bars carry two parts and the totals claim three: one of the two documents is
            // describing a different plan, and the export must not choose between them.
            totals = totals(bars = listOf(total(bar)), requested = 3, placed = 3),
            inputDigest = DIGEST,
            engineVersion = ENGINE,
            inventoryVersion = 1,
        )

        val mismatch = result as PlanDocument.Result.Mismatch
        assertEquals(PlanDocument.Field.PLACED, mismatch.field)
        assertEquals(2, mismatch.first)
        assertEquals(3, mismatch.second)
    }

    @Test
    fun aBarCountThatDisagreesWithTheTotalsIsRefused() {
        val bar = bar(sequence = 1, partsInches = listOf(6, 6))

        val result = PlanDocument.assemble(
            status = SolverStatus.BEST_FOUND,
            costComparability = CostComparability.COMPARABLE,
            bars = listOf(bar),
            unplaced = emptyList(),
            // `perBar` is what the totals' section of the document prints; a totals row set that does
            // not describe the bars beside it is the defect this leg names.
            totals = totals(bars = emptyList()),
            inputDigest = DIGEST,
            engineVersion = ENGINE,
            inventoryVersion = 1,
        )

        val mismatch = result as PlanDocument.Result.Mismatch
        assertEquals(PlanDocument.Field.BARS, mismatch.field)
        assertEquals(1, mismatch.first)
        assertEquals(0, mismatch.second)
    }

    @Test
    fun aRevisionWhoseCountsDoNotAddUpIsRefused() {
        val bar = bar(sequence = 1, partsInches = listOf(6, 6))

        val result = PlanDocument.assemble(
            status = SolverStatus.BEST_FOUND,
            costComparability = CostComparability.COMPARABLE,
            bars = listOf(bar),
            unplaced = emptyList(),
            totals = totals(bars = listOf(total(bar)), requested = 5, placed = 2),
            inputDigest = DIGEST,
            engineVersion = ENGINE,
            inventoryVersion = 1,
        )

        val mismatch = result as PlanDocument.Result.Mismatch
        assertEquals(PlanDocument.Field.UNPLACED, mismatch.field)
        assertEquals(2, mismatch.first)
        assertEquals(5, mismatch.second)
    }

    @Test
    fun unplacedRowsThatDoNotSumToTheTotalAreRefused() {
        val bar = bar(sequence = 1, partsInches = listOf(6))

        val result = PlanDocument.assemble(
            status = SolverStatus.FEASIBLE,
            costComparability = CostComparability.MISSING,
            bars = listOf(bar),
            // One part is on a bar, two are not: the counts of the totals and the rows of the unplaced
            // table are two documents, and the table is the one the operator acts on.
            unplaced = listOf(unplacedRow(quantity = 5)),
            totals = totals(bars = listOf(total(bar)), requested = 3, placed = 1, unplacedCount = 2),
            inputDigest = DIGEST,
            engineVersion = ENGINE,
            inventoryVersion = 1,
        )

        val mismatch = result as PlanDocument.Result.Mismatch
        assertEquals(PlanDocument.Field.UNPLACED, mismatch.field)
        assertEquals(5, mismatch.first)
        assertEquals(2, mismatch.second)
    }

    /**
     * The leg that keeps a plan opened from the notebook exportable.
     *
     * The saved revision stores the unplaced **count** and not the rows, so a history-opened plan
     * arrives with `unplacedInstances > 0` and an empty list. That is the documented state of a
     * stored revision, not an inconsistency: refusing it would make the free plan PDF unavailable for
     * every job older than the current session, which is exactly the promise the export exists for.
     */
    @Test
    fun aCountWithoutRowsIsNotARefusal() {
        val bar = bar(sequence = 1, partsInches = listOf(6, 6))

        val result = PlanDocument.assemble(
            status = SolverStatus.BEST_FOUND,
            costComparability = CostComparability.COMPARABLE,
            bars = listOf(bar),
            unplaced = emptyList(),
            totals = totals(bars = listOf(total(bar)), requested = 3, placed = 2, unplacedCount = 1),
            inputDigest = DIGEST,
            engineVersion = ENGINE,
            inventoryVersion = 1,
        )

        val ready = result as PlanDocument.Result.Ready
        assertTrue(ready.plan.unplaced.isEmpty())
        assertEquals(1, ready.plan.totals.unplacedInstances)
    }

    // ---------------------------------------------------------------------------------------------
    // Fixtures — a 12 in bar cut into two exact halves, so the balance is arithmetic and not a stub
    // ---------------------------------------------------------------------------------------------

    private fun inches(value: Long): Nm = Nm(value * Nm.NM_PER_INCH)

    private fun bar(sequence: Int, partsInches: List<Long>): PlannedBar {
        val parts = partsInches.mapIndexed { index, length ->
            PlacedPart(
                partId = "p${index + 1}",
                instanceOrdinal = 1,
                label = "Rail ${index + 1}",
                lengthNm = inches(length),
            )
        }
        val balance = requireNotNull(
            KerfModel.evaluate(
                sourceLengthNm = inches(12),
                trimStartNm = Nm.ZERO,
                trimEndNm = Nm.ZERO,
                kerfNm = Nm.ZERO,
                partsNm = parts.map { it.lengthNm },
            ),
        ) { "the fixture bar must balance" }
        return PlannedBar(
            sequence = sequence,
            sourceKind = SourceKind.BATCH_BAR,
            sourceId = "batch-1",
            lengthNm = inches(12),
            trimStartNm = Nm.ZERO,
            trimEndNm = Nm.ZERO,
            kerfNm = Nm.ZERO,
            balance = balance,
            compatibilityRule = CompatibilityRule.SameSpec,
            parts = parts,
        )
    }

    private fun total(bar: PlannedBar): PlanTotals.BarTotal = PlanTotals.BarTotal(
        barId = "bar-${bar.sequence}",
        sourceKind = bar.sourceKind,
        sourceId = bar.sourceId,
        lengthNm = bar.lengthNm,
        trimNm = bar.trimLossNm,
        kerfNm = bar.kerfLossNm,
        partNm = bar.partLengthNm,
        remainderNm = bar.remainderNm,
    )

    private fun totals(
        bars: List<PlanTotals.BarTotal>,
        requested: Int = 2,
        placed: Int = 2,
        unplacedCount: Int = 0,
    ): PlanTotals = PlanTotals(
        requestedInstances = requested,
        placedInstances = placed,
        unplacedInstances = unplacedCount,
        existingBarCount = bars.size,
        existingLengthConsumedNm = inches(12) * bars.size.toLong(),
        purchaseBarCount = 0,
        purchaseLengthNm = Nm.ZERO,
        purchaseCostCents = null,
        partLengthNm = inches(12) * bars.size.toLong(),
        kerfLossNm = Nm.ZERO,
        trimLossNm = Nm.ZERO,
        remainderNm = Nm.ZERO,
        predictedReusableCount = 0,
        predictedReusableNm = Nm.ZERO,
        predictedScrapNm = Nm.ZERO,
        kerfZero = true,
        perBar = bars,
    )

    private fun unplacedRow(quantity: Int): UnplacedPart = UnplacedPart(
        partId = "p1",
        label = "Rail 1",
        materialSpecId = "spec-1",
        requestedNm = inches(6),
        unplacedQuantity = quantity,
        reason = UnplacedReason.INSUFFICIENT_STOCK_QUANTITY,
    )

    private companion object {
        const val DIGEST: String = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        const val ENGINE: String = "barstock-engine-1.0.0"
    }
}
