package com.gexetr.barstock.data.ledger

import com.gexetr.barstock.data.db.CutExecutionEntity
import com.gexetr.barstock.data.db.CutStepExecutionEntity
import com.gexetr.barstock.data.db.PlanBarEntity
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.RemainderDisposition
import com.gexetr.barstock.domain.model.SourceDisposition
import com.gexetr.barstock.domain.planning.SourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The reconciliation *rule*, driven as values.
 *
 * Reconciliation is the transaction the workshop will argue with — "I marked it scrap and the app
 * said the remainder was reusable" — so every decision it can make is exercised here without a
 * database, a clock or an id generator. The ledger's own writes are another file's business; this
 * suite pins down what those writes are allowed to mean.
 */
class ReconciliationPlannerTest {

    @Test
    fun aFullyConsumedBarProducesOneConsumedOutcomeAndNoRemainder() {
        val plan = planned(
            plan(completions = listOf(BarCompletion("bar-1", RemainderDecision.None))),
        )

        val draft = plan.drafts.single()
        assertEquals(SourceDisposition.CONSUMED, draft.disposition)
        assertEquals(RemainderDisposition.NONE, draft.remainderDisposition)
        assertNull(draft.actualRemainderNm)
        assertNull(draft.remainderLocation)
        assertEquals(SOURCE, draft.sourceLengthNm)
        // `plannedLengthNm` is copied from `PlanBar.lengthNm` (the bar the plan was built on), not
        // from the sum of its cuts: the row exists so a variance between prediction and reality can
        // be displayed, and the prediction is the bar's length.
        assertEquals(SOURCE, draft.plannedLengthNm)
        assertEquals(JobStatus.COMPLETED, plan.jobStatus)
        assertEquals("exec-1", plan.executionId)
        assertEquals("job-1", plan.jobId)
    }

    @Test
    fun aBarWithNoCompletionAndNoWorkIsConfirmedUntouched() {
        // Omission is how a partial run says "I printed the ticket and did not touch this bar": its
        // hold is released and it produces no movement. A step that never left NOT_STARTED is not
        // work, so it does not force a word from the operator.
        val untouchedStep = step(status = CutStepStatus.NOT_STARTED)
        val plan = planned(
            plan(
                completions = listOf(BarCompletion("bar-1", RemainderDecision.None)),
                bars = listOf(bar("bar-1", sequence = 1), bar("bar-2", sequence = 2)),
                steps = listOf(untouchedStep.copy(planBarId = "bar-2")),
            ),
        )

        val untouched = plan.drafts.single { it.planBarId == "bar-2" }
        assertEquals(SourceDisposition.UNTOUCHED, untouched.disposition)
        assertEquals(RemainderDisposition.NONE, untouched.remainderDisposition)
        assertNull(untouched.actualRemainderNm)
        assertEquals(2, plan.drafts.size)
    }

    @Test
    fun aCompletedStepOnAnUnconfirmedBarIsRefused() {
        val refusal = refusal(
            plan(
                completions = listOf(BarCompletion("bar-1", RemainderDecision.None)),
                bars = listOf(bar("bar-1", sequence = 1), bar("bar-2", sequence = 2)),
                steps = listOf(step(planBarId = "bar-2", status = CutStepStatus.COMPLETED)),
            ),
        )

        assertEquals(ReconciliationRefusal.WorkedBarUnconfirmed("bar-2"), refusal)
    }

    @Test
    fun aMeasuredLengthOnAnUnstartedStepIsWorkAndIsRefused() {
        // `D37`: a length recorded without advancing the status is still a bar that was worked. The
        // status alone would let it be released as untouched, which is a lie about the rack.
        val refusal = refusal(
            plan(
                completions = listOf(BarCompletion("bar-1", RemainderDecision.None)),
                bars = listOf(bar("bar-1", sequence = 1), bar("bar-2", sequence = 2)),
                steps = listOf(
                    step(
                        planBarId = "bar-2",
                        status = CutStepStatus.NOT_STARTED,
                        actualNm = 1_000_000L,
                    ),
                ),
            ),
        )

        assertEquals(ReconciliationRefusal.WorkedBarUnconfirmed("bar-2"), refusal)
    }

    @Test
    fun discardingARemainderBelowTheFloorIsNormalisedToScrap() {
        val measured = Nm.NM_PER_INCH * 6L

        val draft = planned(
            plan(
                completions = listOf(
                    BarCompletion("bar-1", RemainderDecision.Discard(Nm(measured))),
                ),
            ),
        ).drafts.single()

        assertEquals(RemainderDisposition.SCRAP, draft.remainderDisposition)
        assertEquals(measured, requireNotNull(draft.actualRemainderNm))
        assertNull(draft.remainderLocation)
    }

    @Test
    fun discardingARemainderAtOrAboveTheFloorIsRefused() {
        val refusal = refusal(
            plan(
                completions = listOf(
                    BarCompletion("bar-1", RemainderDecision.Discard(MIN_REUSABLE)),
                ),
            ),
        )

        assertEquals(
            ReconciliationRefusal.DispositionContradictsRemainder(
                planBarId = "bar-1",
                measuredNm = MIN_REUSABLE.raw,
                minReusableNm = MIN_REUSABLE.raw,
            ),
            refusal,
        )
    }

    @Test
    fun discardingAZeroRemainderMeansTheBarWasFullyConsumed() {
        val draft = planned(
            plan(completions = listOf(BarCompletion("bar-1", RemainderDecision.Discard(Nm.ZERO)))),
        ).drafts.single()

        assertEquals(SourceDisposition.CONSUMED, draft.disposition)
        assertEquals(RemainderDisposition.NONE, draft.remainderDisposition)
        assertNull(draft.actualRemainderNm)
    }

    @Test
    fun keepingARemainderAtTheFloorCreatesAReusableOffcutAtItsLocation() {
        val draft = planned(
            plan(
                completions = listOf(
                    BarCompletion("bar-1", RemainderDecision.Keep(MIN_REUSABLE, " Bin 4 ")),
                ),
            ),
        ).drafts.single()

        assertEquals(SourceDisposition.CONSUMED, draft.disposition)
        assertEquals(RemainderDisposition.REUSABLE, draft.remainderDisposition)
        assertEquals(MIN_REUSABLE.raw, requireNotNull(draft.actualRemainderNm))
        // Trimmed: a location with a stray space is not a different shelf, and the column is what a
        // person reads on a label.
        assertEquals("Bin 4", draft.remainderLocation)
    }

    @Test
    fun keepingARemainderBelowTheFloorIsRefused() {
        val refusal = refusal(
            plan(
                completions = listOf(
                    BarCompletion("bar-1", RemainderDecision.Keep(Nm(MIN_REUSABLE.raw - 1L), "Bin 4")),
                ),
            ),
        )

        assertEquals(
            ReconciliationRefusal.RemainderBelowReusable("bar-1", MIN_REUSABLE.raw - 1L, MIN_REUSABLE.raw),
            refusal,
        )
    }

    @Test
    fun keepingAZeroRemainderIsRefusedRatherThanInventingAnEmptyOffcut() {
        val refusal = refusal(
            plan(completions = listOf(BarCompletion("bar-1", RemainderDecision.Keep(Nm.ZERO, "Bin 4")))),
        )

        assertEquals(
            ReconciliationRefusal.RemainderBelowReusable("bar-1", 0L, MIN_REUSABLE.raw),
            refusal,
        )
    }

    @Test
    fun keepingARemainderWithoutALocationIsRefusedFirst() {
        // A piece nobody can walk to is not stock, so the missing location is reported even when the
        // measured length is also wrong — the first thing the operator must fix is the one they can
        // see on the ticket.
        val refusal = refusal(
            plan(completions = listOf(BarCompletion("bar-1", RemainderDecision.Keep(Nm.ZERO, "   ")))),
        )

        assertEquals(ReconciliationRefusal.RemainderLocationRequired("bar-1"), refusal)
    }

    @Test
    fun aRemainderCannotBeAsLongAsItsSource() {
        val refusal = refusal(
            plan(completions = listOf(BarCompletion("bar-1", RemainderDecision.Discard(Nm(SOURCE))))),
        )

        assertEquals(
            ReconciliationRefusal.InvalidRemainder("bar-1", SOURCE, SOURCE),
            refusal,
        )
    }

    @Test
    fun aNegativeRemainderIsAMeasurementErrorNotAClamp() {
        val refusal = refusal(
            plan(completions = listOf(BarCompletion("bar-1", RemainderDecision.Discard(Nm(-1L))))),
        )

        assertEquals(ReconciliationRefusal.InvalidRemainder("bar-1", -1L, SOURCE), refusal)
    }

    @Test
    fun aTicketContainingAPurchaseBarIsRefusedAndNamesIt() {
        // A purchase offer is a plan candidate that can never execute (annex A §A.7). Confirming one
        // would consume material the shop never owned, so the ticket is refused before any row.
        val refusal = refusal(
            plan(
                completions = listOf(BarCompletion("bar-1", RemainderDecision.None)),
                bars = listOf(
                    bar("bar-1", sequence = 1),
                    bar("bar-2", sequence = 2, sourceKind = SourceKind.PURCHASE_OPTION),
                ),
            ),
        )

        assertEquals(ReconciliationRefusal.PurchaseBarInExecution("bar-2"), refusal)
    }

    @Test
    fun aBarWhoseSourceDisappearedIsRefusedRatherThanGuessed() {
        val refusal = refusal(
            plan(
                completions = listOf(BarCompletion("bar-1", RemainderDecision.None)),
                sources = emptyMap(),
            ),
        )

        assertEquals(ReconciliationRefusal.SourceMissing("bar-1"), refusal)
    }

    @Test
    fun aBarWithoutASourceIsRefused() {
        val refusal = refusal(
            plan(
                completions = listOf(BarCompletion("bar-1", RemainderDecision.None)),
                bars = listOf(bar("bar-1", sequence = 1, sourceId = null)),
            ),
        )

        assertEquals(ReconciliationRefusal.SourceMissing("bar-1"), refusal)
    }

    @Test
    fun confirmingNothingIsNotAConfirmation() {
        assertEquals(
            ReconciliationRefusal.NothingConfirmed,
            refusal(plan(completions = emptyList())),
        )
    }

    @Test
    fun aRevisionWithNoBarsIsRefusedBeforeTheCompletionListIsRead() {
        assertEquals(
            ReconciliationRefusal.NoPlanBars("exec-1"),
            refusal(plan(completions = emptyList(), bars = emptyList())),
        )
    }

    @Test
    fun theSameBarCannotBeConfirmedTwiceInOneCommand() {
        assertEquals(
            ReconciliationRefusal.DuplicateCompletion("bar-1"),
            refusal(
                plan(
                    completions = listOf(
                        BarCompletion("bar-1", RemainderDecision.None),
                        BarCompletion("bar-1", RemainderDecision.None),
                    ),
                ),
            ),
        )
    }

    @Test
    fun aCompletionForABarThisRevisionDoesNotHaveIsRefused() {
        assertEquals(
            ReconciliationRefusal.UnknownPlanBar("bar-404"),
            refusal(
                plan(
                    completions = listOf(
                        BarCompletion("bar-1", RemainderDecision.None),
                        BarCompletion("bar-404", RemainderDecision.None),
                    ),
                ),
            ),
        )
    }

    @Test
    fun aProblemStepOnAConfirmedBarMarksTheJobNeedsReview() {
        val plan = planned(
            plan(
                completions = listOf(BarCompletion("bar-1", RemainderDecision.None)),
                steps = listOf(step(status = CutStepStatus.PROBLEM, issueNote = "blade wandered")),
            ),
        )

        assertEquals(JobStatus.NEEDS_REVIEW, plan.jobStatus)
    }

    @Test
    fun outcomesAreOrderedByTheBarsSequenceNotByTheRequestOrder() {
        val plan = planned(
            plan(
                completions = listOf(
                    BarCompletion("bar-2", RemainderDecision.None),
                    BarCompletion("bar-1", RemainderDecision.None),
                ),
                bars = listOf(bar("bar-2", sequence = 2), bar("bar-1", sequence = 1)),
            ),
        )

        assertEquals(listOf("bar-1", "bar-2"), plan.drafts.map { it.planBarId })
    }

    // --- proportional cost basis -------------------------------------------------------------

    @Test
    fun aRemainderIsWorthItsShareOfTheSourceInExactCents() {
        // 1200 cents for the whole bar, half of it left over: 600, not 600.0000001 and not 599.
        assertEquals(600L, proportionalCostBasis(1_200L, partNm = SOURCE / 2L, wholeNm = SOURCE))
    }

    @Test
    fun anUnknownCostStaysUnknownRatherThanBecomingZero() {
        // Zero is a claim that the material was free; `null` is the truth, and the UI shows "unknown".
        assertNull(proportionalCostBasis(null, partNm = SOURCE / 2L, wholeNm = SOURCE))
    }

    @Test
    fun aWholeLengthIsWorthTheWholeCostAndADegenerateSourceIsUnknown() {
        assertEquals(1_200L, proportionalCostBasis(1_200L, partNm = SOURCE, wholeNm = SOURCE))
        assertEquals(1_200L, proportionalCostBasis(1_200L, partNm = SOURCE + 1L, wholeNm = SOURCE))
        assertNull(proportionalCostBasis(1_200L, partNm = 0L, wholeNm = SOURCE))
        assertNull(proportionalCostBasis(1_200L, partNm = SOURCE, wholeNm = 0L))
    }

    @Test
    fun theIntermediateProductDoesNotOverflowALong() {
        // Nanometre length × cent price overflows a Long on ordinary shop numbers, which is why the
        // implementation multiplies in BigInteger. A 60 ft bar at $9,999.99 must still be exact.
        val longBar = Nm.MAX_RAW
        val price = 999_999L

        assertEquals(price, proportionalCostBasis(price, partNm = longBar, wholeNm = longBar))
        assertEquals(price / 2L, proportionalCostBasis(price, partNm = longBar / 2L, wholeNm = longBar))
    }

    // --- fixtures ---------------------------------------------------------------------------

    private fun planned(result: ReconciliationPlanning): ReconciliationPlan =
        when (result) {
            is ReconciliationPlanning.Planned -> result.plan
            is ReconciliationPlanning.Rejected -> error("expected a plan, was refused with ${result.refusal}")
        }

    private fun refusal(result: ReconciliationPlanning): ReconciliationRefusal =
        when (result) {
            is ReconciliationPlanning.Rejected -> result.refusal
            is ReconciliationPlanning.Planned -> error("expected a refusal, got a plan of ${result.plan.drafts.size} bars")
        }

    private fun plan(
        completions: List<BarCompletion>,
        bars: List<PlanBarEntity> = listOf(bar("bar-1", sequence = 1)),
        steps: List<CutStepExecutionEntity> = emptyList(),
        sources: Map<String, SourceFacts> = mapOf(SOURCE_ID to DEFAULT_FACTS),
        minReusableNm: Nm = MIN_REUSABLE,
    ): ReconciliationPlanning = ReconciliationPlanner.plan(
        execution = execution(),
        bars = bars,
        steps = steps,
        completions = completions,
        sources = sources,
        minReusableNm = minReusableNm,
    )

    private fun execution(): CutExecutionEntity = CutExecutionEntity(
        id = "exec-1",
        planRevisionId = "rev-1",
        jobId = "job-1",
        status = ExecutionStatus.IN_PROGRESS,
        startedAt = 1L,
        completionKey = "completion-1",
    )

    private fun bar(
        id: String,
        sequence: Int,
        sourceId: String? = SOURCE_ID,
        sourceKind: SourceKind = SourceKind.BATCH_BAR,
        lengthNm: Long = SOURCE,
    ): PlanBarEntity = PlanBarEntity(
        id = id,
        planRevisionId = "rev-1",
        sequence = sequence,
        sourceKind = sourceKind,
        sourceId = sourceId,
        lengthNm = lengthNm,
        trimStartNm = 0L,
        trimEndNm = 0L,
        kerfNm = KERF,
        remainderNm = 0L,
        partsJson = "[]",
    )

    private fun step(
        planBarId: String = "bar-1",
        status: CutStepStatus = CutStepStatus.NOT_STARTED,
        actualNm: Long? = null,
        issueNote: String? = null,
    ): CutStepExecutionEntity = CutStepExecutionEntity(
        id = "step-$planBarId-$status",
        executionId = "exec-1",
        planBarId = planBarId,
        sequence = 1,
        partId = "part-1",
        plannedNm = PLAN_LENGTH,
        actualNm = actualNm,
        status = status,
        issueNote = issueNote,
    )

    private companion object {
        const val SOURCE_ID = "batch-1"

        /** 20 ft — an ordinary shop bar. */
        val SOURCE: Long = Nm.NM_PER_FOOT * 20L

        /** 16 ft of cutting on it, before kerf. */
        val PLAN_LENGTH: Long = Nm.NM_PER_FOOT * 16L

        /** 1/8 in blade. */
        val KERF: Long = Nm.NM_PER_INCH / 8L

        /** The source bar every fixture starts from: 20 ft of the same steel, cost known. */
        val DEFAULT_FACTS: SourceFacts = SourceFacts(
            materialSpecId = "STEEL-40",
            lengthNm = SOURCE,
            costBasisCents = 1_200L,
        )

        /** 12 in — the default reusable floor (annex A §A.6). */
        val MIN_REUSABLE: Nm = Nm(Nm.NM_PER_INCH * 12L)
    }
}
