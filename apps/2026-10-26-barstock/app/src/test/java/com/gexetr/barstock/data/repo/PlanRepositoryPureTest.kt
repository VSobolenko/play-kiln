package com.gexetr.barstock.data.repo

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.planning.CompatibilityGroup
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.PlanInput
import com.gexetr.barstock.domain.planning.PlanInputDigest
import com.gexetr.barstock.domain.planning.PlanPart
import com.gexetr.barstock.domain.planning.PlanTotals
import com.gexetr.barstock.domain.planning.PlacedPart
import com.gexetr.barstock.domain.planning.SolverLimits
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.StockCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pure half of `PlanRepository`: staleness and the stored documents.
 *
 * Staleness is judged by **recomputing the digest over a fresh snapshot**, never from
 * `inventoryVersion` alone (DEC-cut-12). A version bump is evidence about the shelf, not about this
 * job; blocking on the global counter would teach the operator to dismiss the conflict reflexively,
 * and the reflex is what lets a real one through. The matrix below is that rule, exhaustively.
 */
class PlanRepositoryPureTest {

    // --- staleness ---------------------------------------------------------------------------

    @Test
    fun anUnchangedSnapshotStaysCurrent() {
        assertEquals(
            PlanState.CURRENT,
            recomputePlanState(PlanState.CURRENT, storedDigest = "d1", freshDigest = "d1"),
        )
    }

    @Test
    fun aChangedCandidateSetMakesTheRevisionStale() {
        assertEquals(
            PlanState.STALE,
            recomputePlanState(PlanState.CURRENT, storedDigest = "d1", freshDigest = "d2"),
        )
    }

    @Test
    fun aStaleRevisionBecomesCurrentAgainWhenTheShelfIsRestored() {
        // The shelf can be put back — a receipt reversed, a reservation released — and the digest is
        // byte-identical to what was approved, so the plan is usable again without replanning.
        assertEquals(
            PlanState.CURRENT,
            recomputePlanState(PlanState.STALE, storedDigest = "d1", freshDigest = "d1"),
        )
    }

    @Test
    fun supersededIsStickyWhateverTheFreshDigestSays() {
        assertEquals(
            PlanState.SUPERSEDED,
            recomputePlanState(PlanState.SUPERSEDED, storedDigest = "d1", freshDigest = "d1"),
        )
        assertEquals(
            PlanState.SUPERSEDED,
            recomputePlanState(PlanState.SUPERSEDED, storedDigest = "d1", freshDigest = "d2"),
        )
    }

    @Test
    fun anUnbuildableSnapshotLeavesTheStoredStateAlone() {
        // A null fresh digest is "the snapshot could not be built", not "the plan is stale".
        // Inventing STALE from an absence of information is a claim the data does not support.
        assertEquals(
            PlanState.CURRENT,
            recomputePlanState(PlanState.CURRENT, storedDigest = "d1", freshDigest = null),
        )
        assertEquals(
            PlanState.STALE,
            recomputePlanState(PlanState.STALE, storedDigest = "d1", freshDigest = null),
        )
    }

    // --- one bar's partsJson -----------------------------------------------------------------

    @Test
    fun aBarsPlacedPartsSurviveTheStoredDocumentWithTheirOrder() {
        val parts = listOf(
            PlacedPart(partId = "p1", instanceOrdinal = 1, label = "Leg", lengthNm = Nm(Nm.NM_PER_FOOT * 3L)),
            PlacedPart(partId = "p1", instanceOrdinal = 2, label = "Leg", lengthNm = Nm(Nm.NM_PER_FOOT * 3L)),
            PlacedPart(partId = "p2", instanceOrdinal = 1, label = "Rail", lengthNm = Nm(Nm.NM_PER_FOOT * 8L)),
        )

        val decoded = PlanBarParts.decodeOrNull(PlanBarParts.encode(parts))

        assertEquals(parts, decoded)
    }

    @Test
    fun aMalformedBarsDocumentIsNullRatherThanAnEmptyTicket() {
        // An empty step list would be a ticket claiming a cut nobody can tick off, so the caller
        // gets `null` and refuses the bar instead.
        assertNull(PlanBarParts.decodeOrNull(""))
        assertNull(PlanBarParts.decodeOrNull("not json"))
        assertNull(PlanBarParts.decodeOrNull("""[{"partId":"p1"}]"""))
    }

    // --- the snapshot document ---------------------------------------------------------------

    @Test
    fun aSnapshotRoundTripPreservesEverythingTheDigestReads() {
        val input = sampleInput()
        val stored = PlanSnapshots.encode(input)

        val decoded = PlanSnapshots.decodeOrNull(stored)

        assertNotNull(decoded)
        assertEquals(input, decoded)
        assertEquals(PlanInputDigest.compute(input), PlanInputDigest.compute(requireNotNull(decoded)))
    }

    @Test
    fun theStoredSnapshotTextIsStableForTheSameInput() {
        // `encodeDefaults = true` means the document is complete, so a later reader never has to know
        // which field was implied: the same input yields the same bytes.
        val first = PlanSnapshots.encode(sampleInput())
        val second = PlanSnapshots.encode(sampleInput())

        assertEquals(first, second)
        assertTrue(first.contains("\"schemaVersion\":${PlanSnapshots.SNAPSHOT_SCHEMA_VERSION}"))
    }

    @Test
    fun aSnapshotNamingAnUnknownSourceKindIsRefusedRatherThanGuessed() {
        // `ignoreUnknownKeys` lets an older revision be read by a newer app, but an enum constant this
        // build does not know is a source kind it may not invent: the plan would cut the wrong bar.
        val broken = PlanSnapshots.encode(sampleInput()).replace(
            "\"sourceKind\":\"BATCH_BAR\"",
            "\"sourceKind\":\"PLASMA_RACK\"",
        )

        assertNull(PlanSnapshots.decodeOrNull(broken))
    }

    @Test
    fun aNewerDocumentsUnknownFieldStillReads() {
        val extended = PlanSnapshots.encode(sampleInput()).replaceFirst("{", """{"fieldFromTheFuture":42,""")

        assertNotNull(PlanSnapshots.decodeOrNull(extended))
    }

    // --- totals ------------------------------------------------------------------------------

    @Test
    fun theStoredTotalsRoundTrip() {
        val totals = PlanTotals(
            requestedInstances = 9,
            placedInstances = 8,
            unplacedInstances = 1,
            existingBarCount = 2,
            existingLengthConsumedNm = Nm(Nm.NM_PER_FOOT * 32L),
            purchaseBarCount = 1,
            purchaseLengthNm = Nm(Nm.NM_PER_FOOT * 20L),
            purchaseCostCents = 4_800L,
            partLengthNm = Nm(Nm.NM_PER_FOOT * 44L),
            kerfLossNm = Nm(Nm.NM_PER_INCH * 8L),
            trimLossNm = Nm(Nm.NM_PER_INCH * 2L),
            remainderNm = Nm(Nm.NM_PER_INCH * 30L),
            predictedReusableCount = 1,
            predictedReusableNm = Nm(Nm.NM_PER_INCH * 28L),
            predictedScrapNm = Nm(Nm.NM_PER_INCH * 2L),
            kerfZero = false,
            perBar = listOf(
                PlanTotals.BarTotal(
                    barId = "bar-1",
                    sourceKind = SourceKind.BATCH_BAR,
                    sourceId = "batch-1",
                    lengthNm = Nm(Nm.NM_PER_FOOT * 20L),
                    trimNm = Nm(Nm.NM_PER_INCH * 2L),
                    kerfNm = Nm(Nm.NM_PER_INCH * 4L),
                    partNm = Nm(Nm.NM_PER_FOOT * 19L),
                    remainderNm = Nm(Nm.NM_PER_INCH * 30L),
                ),
                PlanTotals.BarTotal(
                    barId = "bar-2",
                    sourceKind = SourceKind.PURCHASE_OPTION,
                    sourceId = null,
                    lengthNm = Nm(Nm.NM_PER_FOOT * 20L),
                    trimNm = Nm.ZERO,
                    kerfNm = Nm.ZERO,
                    partNm = Nm(Nm.NM_PER_FOOT * 12L),
                    remainderNm = Nm(Nm.NM_PER_FOOT * 8L),
                ),
            ),
        )

        val decoded = PlanSnapshots.decodeTotals(PlanSnapshots.encodeTotals(totals))

        assertEquals(totals, decoded)
        // A plan that buys nothing must not read as a zero-cost purchase: `null` is "no purchase",
        // zero is "bought it for free".
        assertNull(
            PlanSnapshots.decodeTotals(
                PlanSnapshots.encodeTotals(totals.copy(purchaseCostCents = null)),
            )?.purchaseCostCents,
        )
        // A document this build cannot read is `null`, never a plan with every field zeroed.
        assertNull(PlanSnapshots.decodeTotals("{}"))
    }

    // --- fixtures ---------------------------------------------------------------------------

    private fun sampleInput(): PlanInput = PlanInput(
        jobId = "job-1",
        parts = listOf(
            PlanPart(partId = "p1", materialSpecId = "STEEL-40", label = "Leg", requestedNm = Nm(Nm.NM_PER_FOOT * 3L), quantity = 4),
            PlanPart(partId = "p2", materialSpecId = "STEEL-40", label = "Rail", requestedNm = Nm(Nm.NM_PER_FOOT * 8L), quantity = 2),
        ),
        candidates = listOf(
            StockCandidate(
                sourceId = "batch-1",
                sourceKind = SourceKind.BATCH_BAR,
                materialSpecId = "STEEL-40",
                lengthNm = Nm(Nm.NM_PER_FOOT * 20L),
                quantityAvailable = 3,
                costBasisCents = 2_500L,
                location = "Rack A",
                reservedForThisJob = false,
            ),
            StockCandidate(
                sourceId = "piece-1",
                sourceKind = SourceKind.STOCK_OFFCUT,
                materialSpecId = "STEEL-40",
                lengthNm = Nm(Nm.NM_PER_FOOT * 9L),
                quantityAvailable = 1,
                costBasisCents = 900L,
                location = "Bin 3",
                reservedForThisJob = true,
            ),
            StockCandidate(
                sourceId = "option-1",
                sourceKind = SourceKind.PURCHASE_OPTION,
                materialSpecId = "STEEL-40",
                lengthNm = Nm(Nm.NM_PER_FOOT * 24L),
                quantityAvailable = 1,
                unitPriceCents = 4_800L,
            ),
        ),
        kerfNm = Nm(Nm.NM_PER_INCH / 8L),
        trimStartNm = Nm(Nm.NM_PER_INCH / 4L),
        trimEndNm = Nm(Nm.NM_PER_INCH / 4L),
        precision = DisplayPrecision.DEFAULT,
        objective = Objective.MINIMIZE_NEW_PURCHASE,
        minReusableNm = Nm(Nm.NM_PER_INCH * 12L),
        compatibilityGroups = listOf(
            CompatibilityGroup(
                groupId = "g-40",
                memberMaterialSpecIds = setOf("STEEL-40", "STEEL-40-SHARED"),
                assertedEqualAttributes = listOf("family", "profileType", "size"),
                note = "same rack, same blade",
            ),
        ),
        inventoryVersion = 7L,
        limits = SolverLimits(nodeBudget = 5_000, timeCeilingMs = 1_500L, progressIntervalMs = 50L),
    )
}
