package com.gexetr.barstock.domain.report

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.planning.CompatibilityRule
import com.gexetr.barstock.domain.planning.CostComparability
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.UnplacedReason
import java.util.Locale

/**
 * Every word the cutting report and its PDF print, as one value the UI fills from resources
 * (annex A §A.1, `DEV-002`; brief §0.5 #3).
 *
 * ## Why the text lives here and not in the renderer
 *
 * The renderer is a pure function that a JVM test can drive, so it has no `Context` and no
 * `stringResource` — and the moment a domain class reaches for a resource it stops being testable
 * and starts being a screen. But a renderer that hardcodes English is worse: `ru-RU` is a shipped
 * locale, the report is a file the shop hands to a customer, and a document that half-translates is
 * a document nobody can defend. So the renderer owns **layout and arithmetic** and this class owns
 * **every character**, and the UI's only job at the boundary is
 * `ReportStrings(documentTitle = stringResource(R.string.report_title), …)`.
 *
 * ## The template fields are `String.format` patterns, not concatenations
 *
 * A translated sentence is not its English pieces glued together: `Page %1$d of %2$d` in Russian has
 * the numbers in a different order, and a quantity inside a sentence needs a different plural form.
 * Every composed line is therefore one template with numbered arguments, substituted with
 * [Locale.ROOT] so the digits stay ASCII in every locale — a report a machine reads back must not
 * change shape because the shop's locale writes different numerals.
 *
 * ## The unit and precision names are here too
 *
 * [unitsLineTemplate] needs a word for "inches" and one for "1/16 in", and inventing them in the
 * renderer is the same defect one level down. [precisionLabel] is the only place a precision becomes
 * text, and it is exhaustive over the closed enum, so a new precision cannot be silently printed as
 * the wrong denominator.
 */
data class ReportStrings(
    // --- document chrome ---------------------------------------------------------------
    /** The document's own title, e.g. "Cutting report". */
    val documentTitle: String,
    /** Heading in front of a Pro shop name, when branding is on (`SHOP_BRANDING`). */
    val shopNameHeading: String,
    val jobLabel: String,
    val referenceLabel: String,
    val customerLabel: String,
    val generatedLabel: String,
    val revisionLabel: String,
    val engineLabel: String,
    val inputDigestLabel: String,
    val solverLabel: String,
    val objectiveLabel: String,

    // --- units and precision -----------------------------------------------------------
    /** `All dimensions in %1$s, shown to %2$s.` — the one prominent units line (brief §7.11). */
    val unitsLineTemplate: String,
    val unitInch: String,
    val unitMillimetre: String,
    val precisionSixteenth: String,
    val precisionThirtySecond: String,
    val precisionSixtyFourth: String,
    val precisionDecimalInch: String,
    val precisionDecimalMillimetre: String,
    /** ` (not exact at %1$s)` — appended to a dimension the stored value cannot express exactly. */
    val notExactSuffixTemplate: String,

    // --- solver status, printed verbatim (annex A §A.7) --------------------------------
    val solverInfeasible: String,
    val solverFeasible: String,
    val solverBestFound: String,
    val solverProvenOptimal: String,
    val solverCancelled: String,
    val solverFailed: String,

    val objectiveMinimizeNewPurchase: String,
    val objectiveMinimizeWaste: String,

    // --- the material-use-plan note when a cost comparison was impossible ---------------
    val costComparable: String,
    val costMissing: String,
    val costIncomparable: String,

    // --- assumptions -------------------------------------------------------------------
    val assumptionsHeading: String,
    val kerfLabel: String,
    val trimStartLabel: String,
    val trimEndLabel: String,
    val minReusableLabel: String,
    /** Printed whenever kerf is zero: a zero kerf is a decision, never an omission (§7.12). */
    val zeroKerfNote: String,
    /** `%1$s` is a value, `%2$s` is a dimension the shop actually holds. */
    val notExactNoteTemplate: String,

    // --- totals ------------------------------------------------------------------------
    val totalsHeading: String,
    val requestedLabel: String,
    val placedLabel: String,
    val unplacedCountLabel: String,
    val existingBarsLabel: String,
    val existingLengthLabel: String,
    val purchaseBarsLabel: String,
    val purchaseLengthLabel: String,
    val purchaseCostLabel: String,
    val partLengthLabel: String,
    val kerfLossLabel: String,
    val trimLossLabel: String,
    val predictedRemainderLabel: String,
    val predictedReusableCountLabel: String,
    val predictedReusableLengthLabel: String,
    val predictedScrapLabel: String,

    // --- unplaced parts, always with exactly one reason --------------------------------
    val unplacedHeading: String,
    val noUnplacedLabel: String,
    /**
     * The unplaced table's column header.
     *
     * The rows themselves are composed by [ReportStrings.unplacedPartLine], so this line is a legend
     * and not a second template: it names the five fields in the order the row prints them.
     */
    val unplacedColumnsHeader: String,
    /** `%1$s` label, `%2$s` material, `%3$s` length, `%4$d` quantity, `%5$s` reason. */
    val unplacedPartLineTemplate: String,
    /** `Reserved by: %1$s` — the note a `NO_COMPATIBLE_STOCK` row carries when a job blocks it. */
    val blockingReservationTemplate: String,
    val unplacedReasonNoCompatibleStock: String,
    val unplacedReasonExceedsAllStockLengths: String,
    val unplacedReasonInsufficientStockQuantity: String,
    val unplacedReasonExceedsJobLimit: String,

    // --- one section per bar -----------------------------------------------------------
    val barsHeading: String,
    val noBarsLabel: String,
    /** `Bar %1$d`. */
    val barHeadingTemplate: String,
    val sourceBatchLabel: String,
    val sourceOffcutLabel: String,
    val sourcePurchaseLabel: String,
    val compatibilitySameSpecLabel: String,
    /** `Shared group %1$s`. */
    val compatibilityGroupTemplate: String,
    val cutNumberHeader: String,
    val cutPartHeader: String,
    val cutLengthHeader: String,
    /** `%1$s` length, `%2$d` cuts, `%3$s` remainder — the bar's own arithmetic summary. */
    val barSummaryTemplate: String,
    val barRemainderLabel: String,
    val barLengthLabel: String,
    val barTrimLabel: String,
    val barKerfLabel: String,

    // --- closing -----------------------------------------------------------------------
    val closingHeading: String,
    /** Unabbreviated, on every page, at ≥ 7.5 pt (brief §10.1). */
    val nonCertificationNote: String,
    /** The one Free difference, on the footer and never as a watermark (`DEC-report-12`). */
    val freeFooter: String,
    /** `Page %1$d of %2$d`. */
    val pageNumberTemplate: String,
    /** `Engine %1$s`. */
    val engineLineTemplate: String,
    /** `Input %1$s`. */
    val digestLineTemplate: String,

    /**
     * Punctuation, kept as a field because it is still a character a translator may change
     * (`Job : 12A` vs `Job: 12A`), and never as a hardcoded literal in the renderer.
     */
    val labelValueSeparator: String = ": ",
    /**
     * The report's own indentation. Whitespace is not prose, so it needs no translation — but it is
     * still a value here rather than six literals in two renderers, so the text report and the PDF
     * indent by the same amount.
     */
    val indent: String = "  ",
) {

    /** The unit's own name, for the units line. */
    fun unitName(unit: LengthUnit): String = when (unit) {
        LengthUnit.INCH -> unitInch
        LengthUnit.MILLIMETRE -> unitMillimetre
    }

    /**
     * A precision as text — `1/16 in`, `0.001 mm` — chosen for the **active unit**, because a
     * decimal precision in inches and a fractional precision in millimetres are both nonsense the
     * formatter would never produce and the report must never print.
     */
    fun precisionLabel(unit: LengthUnit, precision: DisplayPrecision): String = when (precision) {
        DisplayPrecision.SIXTEENTH ->
            if (unit == LengthUnit.INCH) precisionSixteenth else precisionDecimalMillimetre
        DisplayPrecision.THIRTY_SECOND ->
            if (unit == LengthUnit.INCH) precisionThirtySecond else precisionDecimalMillimetre
        DisplayPrecision.SIXTY_FOURTH ->
            if (unit == LengthUnit.INCH) precisionSixtyFourth else precisionDecimalMillimetre
        DisplayPrecision.DECIMAL_3 ->
            if (unit == LengthUnit.INCH) precisionDecimalInch else precisionDecimalMillimetre
    }

    /** `All dimensions in inches, shown to 1/16 in.` */
    fun unitsLine(unit: LengthUnit, precision: DisplayPrecision): String = format(
        unitsLineTemplate,
        unitName(unit),
        precisionLabel(unit, precision),
    )

    /** The `not exact` suffix, or an empty string when the value was exact. */
    fun notExactSuffix(unit: LengthUnit, precision: DisplayPrecision, isExact: Boolean): String =
        if (isExact) "" else format(notExactSuffixTemplate, precisionLabel(unit, precision))

    fun solverStatus(status: SolverStatus): String = when (status) {
        SolverStatus.INFEASIBLE -> solverInfeasible
        SolverStatus.FEASIBLE -> solverFeasible
        SolverStatus.BEST_FOUND -> solverBestFound
        SolverStatus.PROVEN_OPTIMAL -> solverProvenOptimal
        SolverStatus.CANCELLED -> solverCancelled
        SolverStatus.FAILED -> solverFailed
    }

    fun objective(objective: Objective): String = when (objective) {
        Objective.MINIMIZE_NEW_PURCHASE -> objectiveMinimizeNewPurchase
        Objective.MINIMIZE_WASTE -> objectiveMinimizeWaste
    }

    fun costComparability(value: CostComparability): String = when (value) {
        CostComparability.COMPARABLE -> costComparable
        CostComparability.MISSING -> costMissing
        CostComparability.INCOMPARABLE -> costIncomparable
    }

    /**
     * The one localised reason an unplaced part carries (brief §0.5 #2, §13.6).
     *
     * Exhaustive over the closed enum, so a reason added to the solver cannot reach paper as an
     * English constant somebody typed in the renderer.
     */
    fun unplacedReason(reason: UnplacedReason): String = when (reason) {
        UnplacedReason.NO_COMPATIBLE_STOCK -> unplacedReasonNoCompatibleStock
        UnplacedReason.EXCEEDS_ALL_STOCK_LENGTHS -> unplacedReasonExceedsAllStockLengths
        UnplacedReason.INSUFFICIENT_STOCK_QUANTITY -> unplacedReasonInsufficientStockQuantity
        UnplacedReason.EXCEEDS_JOB_LIMIT -> unplacedReasonExceedsJobLimit
    }

    fun sourceKind(kind: SourceKind): String = when (kind) {
        SourceKind.BATCH_BAR -> sourceBatchLabel
        SourceKind.STOCK_OFFCUT -> sourceOffcutLabel
        SourceKind.PURCHASE_OPTION -> sourcePurchaseLabel
    }

    fun compatibilityRule(rule: CompatibilityRule): String = when (rule) {
        CompatibilityRule.SameSpec -> compatibilitySameSpecLabel
        is CompatibilityRule.SharedGroup -> format(compatibilityGroupTemplate, rule.groupId)
    }

    fun barHeading(sequence: Int): String = format(barHeadingTemplate, sequence)

    fun pageNumber(page: Int, total: Int): String = format(pageNumberTemplate, page, total)

    fun engineLine(engineVersion: String): String = format(engineLineTemplate, engineVersion)

    fun digestLine(digest: String): String = format(digestLineTemplate, digest)

    fun unplacedPartLine(
        label: String,
        material: String,
        length: String,
        quantity: Int,
        reason: String,
    ): String = format(unplacedPartLineTemplate, label, material, length, quantity, reason)

    fun blockingReservation(note: String): String = format(blockingReservationTemplate, note)

    fun barSummary(length: String, cuts: Int, remainder: String): String =
        format(barSummaryTemplate, length, cuts, remainder)

    fun notExactNote(value: String, precision: DisplayPrecision, unit: LengthUnit): String =
        format(notExactNoteTemplate, value, precisionLabel(unit, precision))

    /** One label and its value, with the separator this locale's resources chose. */
    fun field(label: String, value: String): String = label + labelValueSeparator + value

    /**
     * Substitutes numbered arguments with [Locale.ROOT].
     *
     * A malformed template is a build-time mistake in `strings.xml`, not a runtime condition a shop
     * can cause, so it is allowed to throw: silently swallowing it would print a raw `%1$s` on a
     * customer's document.
     */
    private fun format(template: String, vararg args: Any): String =
        String.format(Locale.ROOT, template, *args)
}
