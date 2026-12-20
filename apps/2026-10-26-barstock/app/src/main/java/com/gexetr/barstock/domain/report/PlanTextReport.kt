package com.gexetr.barstock.domain.report

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthFormatter
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.PlanResult
import com.gexetr.barstock.domain.planning.PlannedBar

/**
 * Everything one rendered document needs, assembled once and then shared by the text report and the
 * PDF (`DEC-report-01`).
 *
 * ## Why this is a value and not a pile of arguments
 *
 * The two renderers must print the same numbers, so they must be handed the same numbers: one model,
 * two projections. A renderer that reads the database itself would let the PDF and the share text
 * disagree about a bar, and the disagreement would appear only after the shop handed the paper to a
 * customer.
 *
 * ## What is deliberately *not* here
 *
 * No clock, no locale, no `Context`, no currency. [generatedAt] and [purchaseCostText] arrive
 * **already formatted** by the caller, because a timestamp is the device's business and a currency
 * symbol chosen in this layer would be a symbol Play never mentioned (`DEC-bill-05` reasoning, one
 * level down). No optimizer and no validator: the model carries the finished [PlanResult.Success],
 * and [PlanTextReport] re-derives nothing.
 *
 * @property assumptions the revision's recorded kerf and trims. Read, never recomputed — a plan with
 *   no bars at all still has to print what it assumed (annex A §A.4).
 * @property materialSpecNames display names by spec id. A missing id prints the id: an identifier is
 *   data the shop can search for, while an empty cell would be a material nobody can identify.
 * @property shopName the Pro branding value; the caller passes it only when `SHOP_BRANDING` is
 *   allowed, so this layer never decides a gate.
 */
data class PlanReportModel(
    val jobTitle: String,
    val generatedAt: String,
    val revisionLabel: String,
    val plan: PlanResult.Success,
    val unit: LengthUnit,
    val precision: DisplayPrecision,
    val assumptions: PlanAssumptions,
    /** The revision's recorded objective — `PlanResult.Success` does not carry it. */
    val objective: Objective,
    val entitlement: Entitlement,
    val strings: ReportStrings,
    val jobReference: String? = null,
    val customerRef: String? = null,
    val shopName: String? = null,
    val materialSpecNames: Map<String, String> = emptyMap(),
    /** Pre-formatted amount for `totals.purchaseCostCents`; `null` while costs are unknown. */
    val purchaseCostText: String? = null,
)

/** The plan's own assumptions, recorded on the revision and printed as recorded. */
data class PlanAssumptions(
    val kerfNm: Nm,
    val trimStartNm: Nm,
    val trimEndNm: Nm,
    val minReusableNm: Nm,
)

/**
 * The plain-text cutting report: what the shop copies into a message, pastes into a job file or
 * prints from any device (brief §4.7.7, `ADD-002`).
 *
 * ## It is a full report, not a summary
 *
 * Every bar with its ordered cuts, every unplaced part with exactly one reason, every total, and the
 * assumptions the plan was built under. A text export that drops the unplaced parts is the export
 * that lets a shop quote a job it cannot cut — the single most expensive omission this app can
 * print (brief §0.5 #2, §13.6).
 *
 * ## Same numbers as the screen, because they are the same numbers
 *
 * Nothing here is computed from parts: lengths come from `KerfModel`'s already-derived
 * [PlannedBar.balance], counts from [PlanResult.Success.totals], and formatting from the one
 * [LengthFormatter]. Re-adding a bar's parts would be a second arithmetic, and a second arithmetic
 * is a second answer.
 *
 * ## The Free footer is a line, never a watermark
 *
 * A `FREE` document ends with one sentence naming what Pro adds; a `PRO` or `UNKNOWN_OFFLINE`
 * document does not, and nothing else about the document changes (`DEC-report-12`).
 */
object PlanTextReport {

    /** Renders [model] to one plain-text document. The trailing newline is part of the document. */
    fun render(model: PlanReportModel): String {
        val strings = model.strings
        val digits = ReportLengths(model)

        val lines = mutableListOf<String>()
        lines += strings.documentTitle
        model.shopName?.takeIf { it.isNotBlank() }?.let { shop ->
            lines += strings.field(strings.shopNameHeading, shop)
        }
        lines += strings.field(strings.jobLabel, model.jobTitle)
        model.jobReference?.takeIf { it.isNotBlank() }?.let {
            lines += strings.field(strings.referenceLabel, it)
        }
        model.customerRef?.takeIf { it.isNotBlank() }?.let {
            lines += strings.field(strings.customerLabel, it)
        }
        lines += strings.field(strings.generatedLabel, model.generatedAt)
        lines += strings.field(strings.revisionLabel, model.revisionLabel)
        lines += strings.engineLine(model.plan.engineVersion)
        lines += strings.digestLine(model.plan.inputDigest)
        lines += strings.unitsLine(model.unit, model.precision)
        lines += strings.field(strings.solverLabel, strings.solverStatus(model.plan.status))
        lines += strings.field(strings.objectiveLabel, strings.objective(model.objective))
        lines += strings.costComparability(model.plan.costComparability)
        lines += ""

        lines += strings.assumptionsHeading
        lines += indent(strings, strings.field(strings.kerfLabel, digits.text(model.assumptions.kerfNm)))
        lines += indent(
            strings,
            strings.field(strings.trimStartLabel, digits.text(model.assumptions.trimStartNm)),
        )
        lines += indent(
            strings,
            strings.field(strings.trimEndLabel, digits.text(model.assumptions.trimEndNm)),
        )
        lines += indent(
            strings,
            strings.field(strings.minReusableLabel, digits.text(model.assumptions.minReusableNm)),
        )
        if (model.assumptions.kerfNm.isZero) {
            lines += indent(strings, strings.zeroKerfNote)
        }
        lines += ""

        val totals = model.plan.totals
        lines += strings.totalsHeading
        lines += indent(strings, strings.field(strings.requestedLabel, totals.requestedInstances.toString()))
        lines += indent(strings, strings.field(strings.placedLabel, totals.placedInstances.toString()))
        lines += indent(strings, strings.field(strings.unplacedCountLabel, totals.unplacedInstances.toString()))
        lines += indent(strings, strings.field(strings.existingBarsLabel, totals.existingBarCount.toString()))
        lines += indent(
            strings,
            strings.field(strings.existingLengthLabel, digits.text(totals.existingLengthConsumedNm)),
        )
        lines += indent(strings, strings.field(strings.purchaseBarsLabel, totals.purchaseBarCount.toString()))
        lines += indent(
            strings,
            strings.field(strings.purchaseLengthLabel, digits.text(totals.purchaseLengthNm)),
        )
        val costText = model.purchaseCostText
        if (costText != null && totals.purchaseCostCents != null) {
            lines += indent(strings, strings.field(strings.purchaseCostLabel, costText))
        }
        lines += indent(strings, strings.field(strings.partLengthLabel, digits.text(totals.partLengthNm)))
        lines += indent(strings, strings.field(strings.kerfLossLabel, digits.text(totals.kerfLossNm)))
        lines += indent(strings, strings.field(strings.trimLossLabel, digits.text(totals.trimLossNm)))
        // Each of these is its own line on purpose: a remainder is a prediction, a loss is a fact,
        // and a single "waste" number would be the second arithmetic annex A §A.4 forbids.
        lines += indent(
            strings,
            strings.field(strings.predictedRemainderLabel, digits.text(totals.remainderNm)),
        )
        lines += indent(
            strings,
            strings.field(strings.predictedReusableCountLabel, totals.predictedReusableCount.toString()),
        )
        lines += indent(
            strings,
            strings.field(
                strings.predictedReusableLengthLabel,
                digits.text(totals.predictedReusableNm),
            ),
        )
        lines += indent(strings, strings.field(strings.predictedScrapLabel, digits.text(totals.predictedScrapNm)))
        lines += ""

        lines += strings.unplacedHeading
        if (model.plan.unplaced.isEmpty()) {
            lines += indent(strings, strings.noUnplacedLabel)
        } else {
            model.plan.unplaced.forEach { unplaced ->
                val material = model.materialSpecNames[unplaced.materialSpecId] ?: unplaced.materialSpecId
                lines += indent(
                    strings,
                    strings.unplacedPartLine(
                        label = unplaced.label,
                        material = material,
                        length = digits.text(unplaced.requestedNm),
                        quantity = unplaced.unplacedQuantity,
                        reason = strings.unplacedReason(unplaced.reason),
                    ),
                )
                unplaced.blockingReservationNote?.takeIf { it.isNotBlank() }?.let { note ->
                    lines += indent(strings, indent(strings, strings.blockingReservation(note)))
                }
            }
        }
        lines += ""

        lines += strings.barsHeading
        if (model.plan.bars.isEmpty()) {
            lines += indent(strings, strings.noBarsLabel)
        } else {
            model.plan.bars.forEach { bar ->
                lines += strings.barHeading(bar.sequence)
                lines += indent(
                    strings,
                    strings.field(strings.barLengthLabel, digits.text(bar.lengthNm)),
                )
                lines += indent(
                    strings,
                    strings.field(strings.trimStartLabel, digits.text(bar.trimStartNm)),
                )
                lines += indent(
                    strings,
                    strings.field(strings.trimEndLabel, digits.text(bar.trimEndNm)),
                )
                lines += indent(strings, strings.field(strings.barKerfLabel, digits.text(bar.kerfNm)))
                val source = strings.sourceKind(bar.sourceKind)
                val sourceLine = bar.sourceId?.takeIf { it.isNotBlank() }?.let { "$source $it" } ?: source
                lines += indent(strings, sourceLine)
                lines += indent(strings, strings.compatibilityRule(bar.compatibilityRule))
                lines += cutTable(strings, bar, digits)
                lines += indent(
                    strings,
                    strings.field(strings.barRemainderLabel, digits.text(bar.remainderNm)),
                )
                lines += ""
            }
        }

        lines += strings.closingHeading
        lines += strings.nonCertificationNote
        lines += strings.engineLine(model.plan.engineVersion)
        lines += strings.digestLine(model.plan.inputDigest)
        lines += strings.field(strings.revisionLabel, model.revisionLabel)
        // A Free document differs by this one line and by nothing else (`DEC-report-12`).
        when (model.entitlement) {
            Entitlement.FREE -> lines += strings.freeFooter
            Entitlement.PRO, Entitlement.UNKNOWN_OFFLINE -> Unit
        }

        return lines.joinToString(separator = "\n", postfix = "\n")
    }

    /**
     * The cut table of one bar, aligned by measuring the rendered rows rather than by padding with a
     * guessed width: a 48-character label and a `1 1/2 in` length must both stay in their column, and
     * an ellipsis is forbidden on a part name (brief §7.11).
     */
    private fun cutTable(strings: ReportStrings, bar: PlannedBar, digits: ReportLengths): List<String> {
        val rows = bar.parts.mapIndexed { index, part ->
            Triple((index + 1).toString(), digits.text(part.lengthNm), part.label)
        }
        val numberWidth = maxOf(strings.cutNumberHeader.length, rows.maxOfOrNull { it.first.length } ?: 0)
        val lengthWidth = maxOf(strings.cutLengthHeader.length, rows.maxOfOrNull { it.second.length } ?: 0)
        val header = padRight(strings.cutNumberHeader, numberWidth) +
            "  " +
            padLeft(strings.cutLengthHeader, lengthWidth) +
            "  " +
            strings.cutPartHeader
        val body = rows.map { (number, length, label) ->
            padRight(number, numberWidth) + "  " + padLeft(length, lengthWidth) + "  " + label
        }
        return listOf(header) + body
    }

    private fun indent(strings: ReportStrings, text: String): String = strings.indent + text

    private fun padRight(text: String, width: Int): String = text + " ".repeat((width - text.length).coerceAtLeast(0))

    private fun padLeft(text: String, width: Int): String = " ".repeat((width - text.length).coerceAtLeast(0)) + text
}

/**
 * The one formatter, at the document's own unit and precision, with its exactness suffix.
 *
 * It lives outside [PlanTextReport] because the PDF prints the same numbers from the same
 * [PlanReportModel]: two copies of "format, then append the marker" is a second arithmetic, and a
 * paper document and a pasted message that disagree about a bar is the defect this layer exists to
 * prevent.
 */
internal class ReportLengths(private val model: PlanReportModel) {

    fun text(value: Nm): String {
        val formatted = LengthFormatter.format(value, model.unit, model.precision)
        return formatted.text + model.strings.notExactSuffix(model.unit, model.precision, formatted.isExact)
    }
}
