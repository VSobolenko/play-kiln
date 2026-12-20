package com.gexetr.barstock.ui.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.report.PlanReportModel
import com.gexetr.barstock.domain.report.ReportLengths
import java.io.File
import java.io.FileOutputStream

/**
 * The cutting report as a **document**, for the shop that has to hand a plan to a saw operator
 * (brief §4.7.7, `ADD-002`).
 *
 * ## Why `PdfDocument` and not a library
 *
 * The job is a printed table with a header and a page number, and every third-party PDF writer pulls
 * a text-shaping stack, font assets and a licence into an offline app that already ships a solver and
 * a camera. `android.graphics.pdf.PdfDocument` is in the platform, writes a real PDF, and prints on
 * any shop printer without asking anything of the network.
 *
 * ## Black on white, and nothing else
 *
 * Every glyph and rule is drawn in black or in one neutral grey. Not a preference: a coloured line in
 * a cutting report turns into an unreadable band on a monochrome laser printer, which is what a shop
 * actually owns, and a report whose numbers vanish when it is printed is worse than no report. The
 * palette is therefore two constants ([INK], [RULE]) and no caller can pass a third.
 *
 * ## The measurements on the page are the ones the plan produced
 *
 * Nothing here re-derives a length: text comes from [ReportLengths], so the paper and the share text
 * print the same characters, and both come from [com.gexetr.barstock.domain.measure.LengthFormatter].
 * `Float` appears in this file for **canvas coordinates only** — a text baseline, a column offset, a
 * font size — and never for a length, a kerf, a trim, a remainder or an amount. A `Float` length
 * would be a second, silently rounded arithmetic (annex A §A.3).
 *
 * ## Pagination is laid out twice on purpose
 *
 * `Page %1$d of %2$d` needs the total before the first page is drawn, and `PdfDocument` cannot be
 * asked how many pages a text block will need. So the document is laid out into positioned lines
 * first, then drawn; the two passes share the wrap and the paint, so the sheet cannot disagree with
 * the count printed on it.
 *
 * ## The Free footer is a line, never a watermark
 *
 * A `FREE` document carries one extra footer sentence; a `PRO` or `UNKNOWN_OFFLINE` document does not,
 * and no geometry changes between them (`DEC-report-12`).
 */
object PlanPdf {

    /** A4 at 72 dpi — the size `PdfDocument` treats as a point, so 595×842 is exactly 210×297 mm. */
    const val PAGE_WIDTH_PT: Int = 595
    const val PAGE_HEIGHT_PT: Int = 842

    /** The only two colours a page may contain: ink, and a neutral rule. Both are greys. */
    private val INK: Int = Color.BLACK
    private val RULE: Int = 0xFF6E6E6E.toInt()

    private const val MARGIN_PT = 40f
    private const val HEADER_PT = 54f
    private const val FOOTER_PT = 46f

    private const val TITLE_PT = 17f
    private const val SUBTITLE_PT = 9.5f
    private const val HEADING_PT = 11.5f
    private const val BODY_PT = 9f
    private const val FOOTER_FONT_PT = 7f

    /** One line's height as a multiple of its font size: tight enough to read, loose enough to scan. */
    private const val LINE_FACTOR = 1.32f

    /**
     * How much of `inputDigest` the footer prints.
     *
     * A digest is 64 hex characters and a footer is 7 pt: truncation is the only way it fits, and 16
     * characters is still enough for a human to match a printed sheet against a revision on screen.
     * The full value stays in the text report and in the database — this is a printed fingerprint,
     * not the record.
     */
    const val FOOTER_DIGEST_CHARS: Int = 16

    /**
     * Renders [model] into [outputFile] and returns that file.
     *
     * The caller owns the destination — normally a `content://` document created through
     * `ACTION_CREATE_DOCUMENT` — because a report must never be written somewhere the shop did not
     * choose. The file's parent directories are created when missing; an empty parent is fine.
     *
     * @throws java.io.IOException when the file cannot be written. The failure is surfaced rather than
     *   swallowed: a share sheet offering a zero-byte PDF is a worse outcome than an error the screen
     *   can explain.
     */
    fun render(model: PlanReportModel, outputFile: File): File {
        val pens = Pens()
        val pages = paginate(buildBlocks(model), pens)
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, lines ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, index + 1).create()
                val page = document.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                drawHeader(canvas, model, pens)
                lines.forEach { line ->
                    canvas.drawText(line.text, line.xPt, line.baselinePt, pens.of(line.sizePt, line.bold))
                }
                drawFooter(canvas, model, pens, pageNumber = index + 1, total = pages.size)
                document.finishPage(page)
            }
            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use(document::writeTo)
        } finally {
            document.close()
        }
        return outputFile
    }

    // --- content -------------------------------------------------------------------------------

    /**
     * The document as an ordered list of positioned rows.
     *
     * It mirrors [PlanTextReport]'s order line for line, deliberately: a shop that reads the PDF and
     * a customer who reads the pasted text must find the same sections in the same sequence, or one
     * of the two is wrong.
     */
    private fun buildBlocks(model: PlanReportModel): List<Block> {
        val strings = model.strings
        val digits = ReportLengths(model)
        val blocks = mutableListOf<Block>()

        model.shopName?.takeIf { it.isNotBlank() }?.let { shop ->
            blocks += Block(strings.field(strings.shopNameHeading, shop), SUBTITLE_PT, spaceBefore = 4f)
        }
        blocks += Block(strings.field(strings.jobLabel, model.jobTitle), BODY_PT, bold = true, spaceBefore = 6f)
        model.jobReference?.takeIf { it.isNotBlank() }?.let {
            blocks += Block(strings.field(strings.referenceLabel, it), BODY_PT)
        }
        model.customerRef?.takeIf { it.isNotBlank() }?.let {
            blocks += Block(strings.field(strings.customerLabel, it), BODY_PT)
        }
        blocks += Block(strings.field(strings.generatedLabel, model.generatedAt), BODY_PT)
        blocks += Block(strings.field(strings.revisionLabel, model.revisionLabel), BODY_PT)
        blocks += Block(strings.unitsLine(model.unit, model.precision), BODY_PT, spaceBefore = 3f)
        blocks += Block(strings.field(strings.solverLabel, strings.solverStatus(model.plan.status)), BODY_PT)
        blocks += Block(strings.field(strings.objectiveLabel, strings.objective(model.objective)), BODY_PT)
        blocks += Block(strings.costComparability(model.plan.costComparability), BODY_PT)

        blocks += Block(strings.assumptionsHeading, HEADING_PT, bold = true, spaceBefore = 12f)
        blocks += Block(strings.field(strings.kerfLabel, digits.text(model.assumptions.kerfNm)), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.trimStartLabel, digits.text(model.assumptions.trimStartNm)), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.trimEndLabel, digits.text(model.assumptions.trimEndNm)), BODY_PT, indent = 8f)
        blocks += Block(
            strings.field(strings.minReusableLabel, digits.text(model.assumptions.minReusableNm)),
            BODY_PT,
            indent = 8f,
        )
        if (model.assumptions.kerfNm.isZero) {
            blocks += Block(strings.zeroKerfNote, BODY_PT, indent = 8f)
        }

        blocks += Block(strings.totalsHeading, HEADING_PT, bold = true, spaceBefore = 12f)
        val totals = model.plan.totals
        blocks += Block(strings.field(strings.requestedLabel, totals.requestedInstances.toString()), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.placedLabel, totals.placedInstances.toString()), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.unplacedCountLabel, totals.unplacedInstances.toString()), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.existingBarsLabel, totals.existingBarCount.toString()), BODY_PT, indent = 8f)
        blocks += Block(
            strings.field(strings.existingLengthLabel, digits.text(totals.existingLengthConsumedNm)),
            BODY_PT,
            indent = 8f,
        )
        blocks += Block(strings.field(strings.purchaseBarsLabel, totals.purchaseBarCount.toString()), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.purchaseLengthLabel, digits.text(totals.purchaseLengthNm)), BODY_PT, indent = 8f)
        val costText = model.purchaseCostText
        if (costText != null && totals.purchaseCostCents != null) {
            blocks += Block(strings.field(strings.purchaseCostLabel, costText), BODY_PT, indent = 8f)
        }
        blocks += Block(strings.field(strings.partLengthLabel, digits.text(totals.partLengthNm)), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.kerfLossLabel, digits.text(totals.kerfLossNm)), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.trimLossLabel, digits.text(totals.trimLossNm)), BODY_PT, indent = 8f)
        blocks += Block(strings.field(strings.predictedRemainderLabel, digits.text(totals.remainderNm)), BODY_PT, indent = 8f)
        blocks += Block(
            strings.field(strings.predictedReusableCountLabel, totals.predictedReusableCount.toString()),
            BODY_PT,
            indent = 8f,
        )
        blocks += Block(
            strings.field(strings.predictedReusableLengthLabel, digits.text(totals.predictedReusableNm)),
            BODY_PT,
            indent = 8f,
        )
        blocks += Block(strings.field(strings.predictedScrapLabel, digits.text(totals.predictedScrapNm)), BODY_PT, indent = 8f)

        blocks += Block(strings.unplacedHeading, HEADING_PT, bold = true, spaceBefore = 12f)
        if (model.plan.unplaced.isEmpty()) {
            blocks += Block(strings.noUnplacedLabel, BODY_PT, indent = 8f)
        } else {
            blocks += Block(strings.unplacedColumnsHeader, BODY_PT, bold = true, indent = 8f)
            model.plan.unplaced.forEach { unplaced ->
                val material = model.materialSpecNames[unplaced.materialSpecId] ?: unplaced.materialSpecId
                blocks += Block(
                    strings.unplacedPartLine(
                        label = unplaced.label,
                        material = material,
                        length = digits.text(unplaced.requestedNm),
                        quantity = unplaced.unplacedQuantity,
                        reason = strings.unplacedReason(unplaced.reason),
                    ),
                    BODY_PT,
                    indent = 8f,
                )
                unplaced.blockingReservationNote?.takeIf { it.isNotBlank() }?.let { note ->
                    blocks += Block(strings.blockingReservation(note), BODY_PT, indent = 18f)
                }
            }
        }

        blocks += Block(strings.barsHeading, HEADING_PT, bold = true, spaceBefore = 12f)
        if (model.plan.bars.isEmpty()) {
            blocks += Block(strings.noBarsLabel, BODY_PT, indent = 8f)
        } else {
            model.plan.bars.forEach { bar ->
                blocks += Block(strings.barHeading(bar.sequence), HEADING_PT, bold = true, spaceBefore = 10f)
                blocks += Block(strings.field(strings.barLengthLabel, digits.text(bar.lengthNm)), BODY_PT, indent = 8f)
                blocks += Block(strings.field(strings.trimStartLabel, digits.text(bar.trimStartNm)), BODY_PT, indent = 8f)
                blocks += Block(strings.field(strings.trimEndLabel, digits.text(bar.trimEndNm)), BODY_PT, indent = 8f)
                blocks += Block(strings.field(strings.barKerfLabel, digits.text(bar.kerfNm)), BODY_PT, indent = 8f)
                val source = strings.sourceKind(bar.sourceKind)
                blocks += Block(
                    bar.sourceId?.takeIf { it.isNotBlank() }?.let { "$source $it" } ?: source,
                    BODY_PT,
                    indent = 8f,
                )
                blocks += Block(strings.compatibilityRule(bar.compatibilityRule), BODY_PT, indent = 8f)
                // Cuts are printed as one line each — number, length, label — rather than as three
                // positioned columns: the label wraps, and a wrapped column in a fixed offset is a
                // label drawn over the length beside it.
                bar.parts.forEachIndexed { index, part ->
                    blocks += Block(
                        "${index + 1}. " + digits.text(part.lengthNm) + "  " + part.label,
                        BODY_PT,
                        indent = 8f,
                    )
                }
                blocks += Block(
                    strings.field(strings.barRemainderLabel, digits.text(bar.remainderNm)),
                    BODY_PT,
                    indent = 8f,
                    spaceBefore = 4f,
                )
            }
        }

        blocks += Block(strings.closingHeading, HEADING_PT, bold = true, spaceBefore = 14f)
        blocks += Block(strings.nonCertificationNote, BODY_PT)
        blocks += Block(strings.field(strings.revisionLabel, model.revisionLabel), BODY_PT, spaceBefore = 4f)
        return blocks
    }

    // --- layout --------------------------------------------------------------------------------

    /** One unbroken run of text, as authored. Wrapping happens in [paginate]. */
    private class Block(
        val text: String,
        val sizePt: Float,
        val bold: Boolean = false,
        /** Offset from the content margin, so a cut table's columns line up without padding guesswork. */
        val indent: Float = 0f,
        val spaceBefore: Float = 0f,
    )

    /** One drawn line, with the coordinates the second pass needs and nothing else. */
    private class PlacedLine(
        val text: String,
        val sizePt: Float,
        val bold: Boolean,
        val xPt: Float,
        val baselinePt: Float,
    )

    private fun paginate(blocks: List<Block>, pens: Pens): List<List<PlacedLine>> {
        val pages = mutableListOf<MutableList<PlacedLine>>()
        var page = mutableListOf<PlacedLine>()
        var y = MARGIN_PT + HEADER_PT
        val contentBottom = PAGE_HEIGHT_PT - MARGIN_PT - FOOTER_PT
        val contentRight = PAGE_WIDTH_PT - MARGIN_PT

        blocks.forEach { block ->
            val pen = pens.of(block.sizePt, block.bold)
            val x = MARGIN_PT + block.indent
            val wrapped = wrap(block.text, contentRight - x, pen)
            val lineHeight = block.sizePt * LINE_FACTOR
            val height = block.spaceBefore + wrapped.size * lineHeight
            if (y + height > contentBottom && page.isNotEmpty()) {
                pages += page
                page = mutableListOf()
                y = MARGIN_PT + HEADER_PT
            }
            y += block.spaceBefore
            wrapped.forEach { text ->
                page += PlacedLine(text, block.sizePt, block.bold, x, y + block.sizePt)
                y += lineHeight
            }
        }
        if (page.isNotEmpty() || pages.isEmpty()) pages += page
        return pages
    }

    /**
     * Greedy word wrap against the pen's own measurement.
     *
     * Measurement rather than a character count because `ru-RU` is a shipped locale: a 48-character
     * label in Cyrillic is wider than the same 48 characters in Latin, and a column sized in
     * characters would clip it on exactly the documents a Russian shop prints.
     */
    private fun wrap(text: String, maxWidth: Float, pen: Paint): List<String> {
        if (text.isEmpty()) return listOf("")
        if (pen.measureText(text) <= maxWidth) return listOf(text)

        val out = mutableListOf<String>()
        val words = text.split(' ')
        var current = StringBuilder()
        var index = 0
        while (index < words.size) {
            val word = words[index]
            val candidate = if (current.isEmpty()) word else current.toString() + " " + word
            when {
                pen.measureText(candidate) <= maxWidth -> {
                    current = StringBuilder(candidate)
                    index++
                }
                current.isNotEmpty() -> {
                    out += current.toString()
                    current = StringBuilder()
                }
                else -> {
                    val (head, tail) = hardSplit(word, maxWidth, pen)
                    if (head.isNotEmpty()) out += head
                    current = StringBuilder(tail)
                    index++
                }
            }
        }
        if (current.isNotEmpty()) out += current.toString()
        return if (out.isEmpty()) listOf("") else out
    }

    /** Splits one over-long token so a part name is never clipped and never lost (brief §7.11). */
    private fun hardSplit(word: String, maxWidth: Float, pen: Paint): Pair<String, String> {
        var fit = 0
        var index = 1
        while (index <= word.length) {
            if (pen.measureText(word.substring(0, index)) > maxWidth) break
            fit = index
            index++
        }
        if (fit == 0) return "" to word
        return word.substring(0, fit) to word.substring(fit)
    }

    // --- chrome --------------------------------------------------------------------------------

    /** The header repeats on every page, so a sheet that separates from the rest still names its job. */
    private fun drawHeader(canvas: Canvas, model: PlanReportModel, pens: Pens) {
        val strings = model.strings
        canvas.drawText(strings.documentTitle, MARGIN_PT, MARGIN_PT + TITLE_PT, pens.of(TITLE_PT, true))
        val jobLine = strings.field(strings.jobLabel, model.jobTitle)
        canvas.drawText(jobLine, MARGIN_PT, MARGIN_PT + TITLE_PT + 16f, pens.of(SUBTITLE_PT, false))
        val ruleY = MARGIN_PT + HEADER_PT - 8f
        canvas.drawLine(MARGIN_PT, ruleY, PAGE_WIDTH_PT - MARGIN_PT, ruleY, rulePen())
    }

    /**
     * The footer: engine version, the revision's fingerprint, the page number, and on a `FREE`
     * document the one line that says what Pro adds.
     */
    private fun drawFooter(
        canvas: android.graphics.Canvas,
        model: PlanReportModel,
        pens: Pens,
        pageNumber: Int,
        total: Int,
    ) {
        val strings = model.strings
        val pen = pens.of(FOOTER_FONT_PT, false)
        val top = PAGE_HEIGHT_PT - MARGIN_PT - FOOTER_PT + 6f
        canvas.drawLine(MARGIN_PT, top, PAGE_WIDTH_PT - MARGIN_PT, top, rulePen())

        val firstBaseline = top + 12f
        canvas.drawText(strings.engineLine(model.plan.engineVersion), MARGIN_PT, firstBaseline, pen)
        val pageText = strings.pageNumber(pageNumber, total)
        val pageWidth = pen.measureText(pageText)
        canvas.drawText(pageText, PAGE_WIDTH_PT - MARGIN_PT - pageWidth, firstBaseline, pen)

        val digest = model.plan.inputDigest.take(FOOTER_DIGEST_CHARS)
        canvas.drawText(strings.digestLine(digest), MARGIN_PT, firstBaseline + 10f, pen)

        when (model.entitlement) {
            Entitlement.FREE ->
                canvas.drawText(strings.freeFooter, MARGIN_PT, firstBaseline + 20f, pen)
            Entitlement.PRO, Entitlement.UNKNOWN_OFFLINE -> Unit
        }
    }

    private fun rulePen(): Paint = Paint().apply {
        isAntiAlias = true
        color = RULE
        strokeWidth = 0.6f
        style = Paint.Style.STROKE
    }

    /**
     * Paint reuse per (size, weight).
     *
     * A page of a long plan is several hundred `drawText` calls, and allocating a `Paint` per call
     * both churns the heap on a low-end shop phone and throws away the shaper's cache on every line.
     */
    private class Pens {
        private val cache = HashMap<Long, Paint>()

        fun of(sizePt: Float, bold: Boolean): Paint =
            cache.getOrPut((sizePt * 100f).toLong() * 2L + if (bold) 1L else 0L) {
                Paint().apply {
                    isAntiAlias = true
                    color = INK
                    textSize = sizePt
                    typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
                }
            }
    }
}
