package com.gexetr.barstock.domain.report

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.planning.CompatibilityRule
import com.gexetr.barstock.domain.planning.CostComparability
import com.gexetr.barstock.domain.planning.KerfModel
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.PlanInput
import com.gexetr.barstock.domain.planning.PlanResult
import com.gexetr.barstock.domain.planning.PlanTotals
import com.gexetr.barstock.domain.planning.PlacedPart
import com.gexetr.barstock.domain.planning.PlannedBar
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.UnplacedPart
import com.gexetr.barstock.domain.planning.UnplacedReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The text report is the document a shop hands to a customer, so these tests assert the two things a
 * wrong report would cost: a bar or a refusal that silently went missing, and a Free/Pro difference
 * that is larger than the one footer line `DEC-report-12` allows.
 *
 * [testReportStrings] gives every field a distinctive token, so a renderer that printed the wrong
 * field fails here instead of passing on two English words that happen to read alike.
 */
class PlanTextReportTest {

    private val strings = testReportStrings()

    // --- unplaced parts -------------------------------------------------------------------------

    @Test
    fun `every unplaced reason reaches the document exactly once`() {
        val rows = UnplacedReason.entries.map { unplaced(it) }

        val document = PlanTextReport.render(model(unplaced = rows))

        UnplacedReason.entries.forEach { reason ->
            val text = strings.unplacedReason(reason)
            assertHas(document, text)
            assertEquals("<$text> printed once per reason", 1, occurrences(document, text))
        }
    }

    @Test
    fun `an unplaced row prints its label, material, length, quantity and reason`() {
        val document = PlanTextReport.render(
            model(unplaced = listOf(unplaced(UnplacedReason.INSUFFICIENT_STOCK_QUANTITY))),
        )

        assertHas(
            document,
            "unplaced-INSUFFICIENT_STOCK_QUANTITY|Steel 40x40|2000 mm|2|REASON-INSUFFICIENT-STOCK-QUANTITY",
        )
    }

    @Test
    fun `a material with no display name prints its id rather than an empty cell`() {
        val document = PlanTextReport.render(
            model(
                unplaced = listOf(unplaced(UnplacedReason.NO_COMPATIBLE_STOCK)),
                materialSpecNames = emptyMap(),
            ),
        )

        assertHas(document, "unplaced-NO_COMPATIBLE_STOCK|spec-steel|")
    }

    @Test
    fun `a blocking reservation is named so the operator can release it`() {
        val document = PlanTextReport.render(
            model(unplaced = listOf(unplaced(UnplacedReason.NO_COMPATIBLE_STOCK))),
        )

        assertHas(document, strings.blockingReservation("reservation-42"))
        assertEquals("only the blocking reason carries a note", 1, occurrences(document, "BLOCKED-BY"))
    }

    @Test
    fun `a plan with nothing unplaced says so instead of printing an empty heading`() {
        val document = PlanTextReport.render(model())

        assertHas(document, strings.noUnplacedLabel)
        assertFalse(document.contains(strings.blockingReservation("")))
    }

    // --- bars and cuts --------------------------------------------------------------------------

    @Test
    fun `each bar prints its cuts in cut order`() {
        val document = PlanTextReport.render(model(bars = listOf(bar(sequence = 1))))

        assertHas(document, strings.barHeading(1))
        assertHas(document, strings.cutNumberHeader)
        assertHas(document, strings.cutPartHeader)
        assertHas(document, strings.cutLengthHeader)

        val positions = listOf("Part 1", "Part 2", "Part 3").map { document.indexOf(it) }
        assertTrue("every cut is present: $positions", positions.all { it >= 0 })
        assertTrue("cuts print in cut order: $positions", positions.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun `the bar's own arithmetic is printed from the kerf model's balance`() {
        val document = PlanTextReport.render(model(bars = listOf(bar(sequence = 2))))

        assertHas(document, "BAR-2")
        assertHas(document, "BAR-LENGTH: 6000 mm")
        // 6000 − 5000 of parts − 3 cuts × 3 mm of kerf = 991 mm, read off the balance, not re-added.
        assertHas(document, "BAR-REMAINDER: 991 mm")
        assertHas(document, "BAR-KERF: 3 mm")
    }

    @Test
    fun `a bar names its source and the rule that admitted it`() {
        val document = PlanTextReport.render(model(bars = listOf(bar())))

        assertHas(document, "SOURCE-BATCH batch-1")
        assertHas(document, "COMPAT-SAME-SPEC")
    }

    @Test
    fun `a document with no bars still prints the assumptions it was planned under`() {
        val document = PlanTextReport.render(model(bars = emptyList()))

        assertHas(document, strings.noBarsLabel)
        assertHas(document, "KERF: 3 mm")
        assertFalse(document.contains(strings.barHeading(1)))
    }

    // --- assumptions and totals -----------------------------------------------------------------

    @Test
    fun `the assumptions are printed as recorded`() {
        val document = PlanTextReport.render(
            model(
                kerfNm = mm(4),
                assumptions = PlanAssumptions(
                    kerfNm = mm(4),
                    trimStartNm = mm(2),
                    trimEndNm = mm(3),
                    minReusableNm = mm(300),
                ),
            ),
        )

        assertHas(document, "  KERF: 4 mm")
        assertHas(document, "  TRIM-START: 2 mm")
        assertHas(document, "  TRIM-END: 3 mm")
        assertHas(document, "  MIN-REUSABLE: 300 mm")
        assertFalse("a non-zero kerf prints no zero-kerf note", document.contains(strings.zeroKerfNote))
    }

    @Test
    fun `a zero kerf is printed with its note because it is a decision`() {
        val document = PlanTextReport.render(model(kerfNm = Nm.ZERO))

        assertHas(document, "  KERF: 0 mm")
        assertHas(document, strings.zeroKerfNote)
    }

    @Test
    fun `the totals are printed as the plan computed them`() {
        val document = PlanTextReport.render(model())

        assertHas(document, "REQUESTED: 3")
        assertHas(document, "PLACED: 3")
        assertHas(document, "UNPLACED-COUNT: 0")
        assertHas(document, "PART-LENGTH: 5000 mm")
        assertHas(document, "KERF-LOSS: 9 mm")
        assertHas(document, "PREDICTED-REMAINDER: 991 mm")
        assertHas(document, "PREDICTED-SCRAP: 991 mm")
    }

    @Test
    fun `a cost line prints only when both the amount and its cents are present`() {
        val withoutCost = PlanTextReport.render(model())
        assertFalse(withoutCost.contains(strings.purchaseCostLabel))

        val halfKnown = PlanTextReport.render(model(purchaseCostText = "123,45"))
        assertFalse("no cents means no cost line", halfKnown.contains(strings.purchaseCostLabel))

        val withCost = PlanTextReport.render(
            model(purchaseCostCents = 12_345L, purchaseCostText = "123,45 EUR"),
        )
        assertHas(withCost, "PURCHASE-COST: 123,45 EUR")
    }

    // --- units, precision and exactness ---------------------------------------------------------

    @Test
    fun `a value the precision cannot express is printed with the not-exact marker`() {
        val document = PlanTextReport.render(
            model(unit = LengthUnit.INCH, precision = DisplayPrecision.SIXTEENTH),
        )

        assertHas(document, strings.notExactSuffix(LengthUnit.INCH, DisplayPrecision.SIXTEENTH, false))
    }

    @Test
    fun `a metric document is exact and carries no marker`() {
        val document = PlanTextReport.render(model())

        assertHas(document, "UNITS MILLIMETRE DECIMAL-MM")
        assertFalse(document.contains("[NOT-EXACT"))
    }

    // --- document chrome ------------------------------------------------------------------------

    @Test
    fun `the header carries the job, revision, engine, digest and units`() {
        val document = PlanTextReport.render(model())

        assertHas(document, "TITLE")
        assertHas(document, "JOB: Job 12A")
        assertHas(document, "GENERATED: 2026-10-26 20:15")
        assertHas(document, "REVISION: rev 3")
        assertHas(document, "ENGINE ${PlanInput.ENGINE_VERSION}")
        assertHas(document, "DIGEST 0123456789abcdef0123456789abcdef")
        assertHas(document, "SOLVER: STATUS-BEST-FOUND")
        assertHas(document, "OBJECTIVE: OBJECTIVE-PURCHASE")
        assertTrue("the document ends with a newline", document.endsWith("\n"))
    }

    @Test
    fun `optional header fields print only when the caller supplied them`() {
        val bare = PlanTextReport.render(model())
        assertFalse(bare.contains("SHOP:"))
        assertFalse(bare.contains("REF:"))
        assertFalse(bare.contains("CUSTOMER:"))

        val branded = PlanTextReport.render(
            model(shopName = "Acme Saws", jobReference = "PO-7", customerRef = "Henderson"),
        )
        assertHas(branded, "SHOP: Acme Saws")
        assertHas(branded, "REF: PO-7")
        assertHas(branded, "CUSTOMER: Henderson")
    }

    @Test
    fun `a blank Pro shop name is not printed as an empty heading`() {
        val document = PlanTextReport.render(model(shopName = "   "))

        assertFalse(document.contains("SHOP:"))
    }

    // --- the Free footer ------------------------------------------------------------------------

    @Test
    fun `a free document differs from a pro one by exactly the footer line`() {
        val free = PlanTextReport.render(model(entitlement = Entitlement.FREE))
        val pro = PlanTextReport.render(model(entitlement = Entitlement.PRO))
        val unknown = PlanTextReport.render(model(entitlement = Entitlement.UNKNOWN_OFFLINE))

        val freeLines = free.trimEnd().lines().toMutableList()
        val proLines = pro.trimEnd().lines().toMutableList()

        assertEquals("one extra line, and nothing else", 1, freeLines.size - proLines.size)
        assertEquals(strings.freeFooter, freeLines.removeAt(freeLines.lastIndex))
        assertEquals(proLines, freeLines)

        assertFalse("an unknown entitlement is not a Free document", unknown.contains(strings.freeFooter))
        assertHas(free, strings.nonCertificationNote)
    }

    // --- fixtures -------------------------------------------------------------------------------

    private fun assertHas(document: String, needle: String) {
        assertTrue("expected <$needle> in:\n$document", document.contains(needle))
    }

    private fun occurrences(document: String, needle: String): Int = document.split(needle).size - 1

    private fun mm(value: Long): Nm = Nm(value * Nm.NM_PER_MM)

    /** The fixture's kerf; 3 mm keeps every balance in this file checkable by hand. */
    private val kerf: Nm = mm(3)

    private fun balance(lengthMm: Long, partsMm: List<Long>, kerfNm: Nm): KerfModel.BarBalance =
        requireNotNull(
            KerfModel.evaluate(
                sourceLengthNm = mm(lengthMm),
                trimStartNm = Nm.ZERO,
                trimEndNm = Nm.ZERO,
                kerfNm = kerfNm,
                partsNm = partsMm.map { mm(it) },
            ),
        ) { "the fixture bar must satisfy the kerf model" }

    private fun bar(
        sequence: Int = 1,
        partsMm: List<Long> = listOf(2000, 2000, 1000),
        kerfNm: Nm = kerf,
        lengthMm: Long = 6000,
    ): PlannedBar = PlannedBar(
        sequence = sequence,
        sourceKind = SourceKind.BATCH_BAR,
        sourceId = "batch-1",
        lengthNm = mm(lengthMm),
        trimStartNm = Nm.ZERO,
        trimEndNm = Nm.ZERO,
        kerfNm = kerfNm,
        balance = balance(lengthMm, partsMm, kerfNm),
        compatibilityRule = CompatibilityRule.SameSpec,
        parts = partsMm.mapIndexed { index, value ->
            PlacedPart(
                partId = "part-${index + 1}",
                instanceOrdinal = 1,
                label = "Part ${index + 1}",
                lengthNm = mm(value),
            )
        },
    )

    private fun unplaced(reason: UnplacedReason): UnplacedPart = UnplacedPart(
        partId = "p-${reason.name}",
        label = "unplaced-${reason.name}",
        materialSpecId = "spec-steel",
        requestedNm = mm(2000),
        unplacedQuantity = 2,
        reason = reason,
        blockingReservationNote =
            if (reason == UnplacedReason.NO_COMPATIBLE_STOCK) "reservation-42" else null,
    )

    private fun totals(
        bars: List<PlannedBar>,
        unplaced: List<UnplacedPart>,
        kerfNm: Nm,
        purchaseCostCents: Long?,
    ): PlanTotals {
        val placedInstances = bars.sumOf { it.parts.size }
        val unplacedInstances = unplaced.sumOf { it.unplacedQuantity }
        val purchases = bars.filter { it.sourceKind == SourceKind.PURCHASE_OPTION }
        val existing = bars.filter { it.sourceKind != SourceKind.PURCHASE_OPTION }
        return PlanTotals(
            requestedInstances = placedInstances + unplacedInstances,
            placedInstances = placedInstances,
            unplacedInstances = unplacedInstances,
            existingBarCount = existing.size,
            existingLengthConsumedNm = Nm.sum(existing.map { it.lengthNm }),
            purchaseBarCount = purchases.size,
            purchaseLengthNm = Nm.sum(purchases.map { it.lengthNm }),
            purchaseCostCents = purchaseCostCents,
            partLengthNm = Nm.sum(bars.map { it.partLengthNm }),
            kerfLossNm = Nm.sum(bars.map { it.kerfLossNm }),
            trimLossNm = Nm.sum(bars.map { it.trimLossNm }),
            remainderNm = Nm.sum(bars.map { it.remainderNm }),
            predictedReusableCount = 0,
            predictedReusableNm = Nm.ZERO,
            predictedScrapNm = Nm.sum(bars.map { it.remainderNm }),
            kerfZero = kerfNm.isZero,
            perBar = emptyList(),
        )
    }

    private fun model(
        entitlement: Entitlement = Entitlement.FREE,
        unit: LengthUnit = LengthUnit.MILLIMETRE,
        precision: DisplayPrecision = DisplayPrecision.DECIMAL_3,
        kerfNm: Nm = kerf,
        bars: List<PlannedBar>? = null,
        unplaced: List<UnplacedPart> = emptyList(),
        assumptions: PlanAssumptions? = null,
        purchaseCostCents: Long? = null,
        purchaseCostText: String? = null,
        shopName: String? = null,
        jobReference: String? = null,
        customerRef: String? = null,
        materialSpecNames: Map<String, String> = mapOf("spec-steel" to "Steel 40x40"),
    ): PlanReportModel {
        val resolvedBars = bars ?: listOf(bar(kerfNm = kerfNm))
        val resolvedAssumptions = assumptions ?: PlanAssumptions(
            kerfNm = kerfNm,
            trimStartNm = Nm.ZERO,
            trimEndNm = Nm.ZERO,
            minReusableNm = mm(300),
        )
        return PlanReportModel(
            jobTitle = "Job 12A",
            generatedAt = "2026-10-26 20:15",
            revisionLabel = "rev 3",
            plan = PlanResult.Success(
                status = SolverStatus.BEST_FOUND,
                costComparability = CostComparability.MISSING,
                bars = resolvedBars,
                unplaced = unplaced,
                totals = totals(resolvedBars, unplaced, kerfNm, purchaseCostCents),
                inputDigest = "0123456789abcdef0123456789abcdef",
                engineVersion = PlanInput.ENGINE_VERSION,
                inventoryVersion = 7L,
            ),
            unit = unit,
            precision = precision,
            assumptions = resolvedAssumptions,
            objective = Objective.MINIMIZE_NEW_PURCHASE,
            entitlement = entitlement,
            strings = strings,
            shopName = shopName,
            jobReference = jobReference,
            customerRef = customerRef,
            materialSpecNames = materialSpecNames,
            purchaseCostText = purchaseCostText,
        )
    }
}
