package com.gexetr.eavehomemaintenance.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.PdfExportService
import com.gexetr.eavehomemaintenance.domain.PdfFormatting
import com.gexetr.eavehomemaintenance.domain.PdfLayout
import com.gexetr.eavehomemaintenance.domain.PdfStrings
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

/**
 * Writes the home service history as an A4-ish PDF (595 x 842 points) using only the platform's
 * [PdfDocument] — no external PDF library and no network. The file is written into
 * `cacheDir/exports/` so the export/share flow can hand its URI out through FileProvider.
 *
 * Localization: every label, date format, cost format and locale comes from [PdfStrings]. The
 * default provider uses [PdfStrings.forLocale] (EN/RU); UI code with string resources should pass
 * a `strings` object built from them through the three-argument [write].
 *
 * Typography uses the platform's default sans-serif typeface (`Typeface.DEFAULT` /
 * `Typeface.DEFAULT_BOLD`), which renders Cyrillic and is embedded by `PdfDocument`; no monospace
 * or ASCII-only typeface is used, and paint text locale follows the document locale so
 * punctuation/date digits match it. The PDF flows across multiple pages with wrapped long text,
 * long words split by character, and a localized page-number footer on every page.
 */
class PdfExporter(
    context: Context,
    private val stringsProvider: () -> PdfStrings = { PdfStrings.forLocale(Locale.getDefault()) },
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val clock: () -> Long = { System.currentTimeMillis() },
) : PdfExportService {

    private val appContext: Context = context.applicationContext ?: context

    override fun write(ledger: Ledger, homeId: String?): File =
        write(ledger, homeId, stringsProvider())

    override fun write(ledger: Ledger, homeId: String?, strings: PdfStrings): File {
        val assets = if (homeId == null) {
            ledger.assets
        } else {
            ledger.assets.filter { asset -> asset.homeId == homeId }
        }
        val assetIds = assets.mapTo(mutableSetOf()) { asset -> asset.id }
        val entries = if (homeId == null) {
            ledger.entries
        } else {
            ledger.entries.filter { entry -> entry.assetId in assetIds }
        }
        val home = when {
            homeId != null -> ledger.homes.firstOrNull { it.id == homeId }
            ledger.homes.size == 1 -> ledger.homes.first()
            else -> null
        }
        val homeLabel = when {
            home != null -> home.label.ifBlank { strings.homeFallback }
            homeId != null -> strings.homeFallback
            else -> strings.allHomes
        }
        val homeAddress = home?.address?.takeIf { it.isNotBlank() }

        val document = PdfDocument()
        val titlePaint = textPaint(20f, Color.BLACK, strings, bold = true)
        val headingPaint = textPaint(13f, Color.BLACK, strings, bold = true)
        val strongPaint = textPaint(11f, 0xFF1F2933.toInt(), strings, bold = true)
        val bodyPaint = textPaint(10f, 0xFF3E4C59.toInt(), strings)
        val mutedPaint = textPaint(9f, 0xFF616E7C.toInt(), strings)
        val footerPaint = textPaint(9f, Color.GRAY, strings).apply { textAlign = Paint.Align.CENTER }

        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
        )
        var canvas = page.canvas
        var y = MARGIN + titlePaint.textSize

        fun drawFooter(pageNumberOnPage: Int, target: Canvas) {
            target.drawText(
                PdfFormatting.pageLabel(pageNumberOnPage, strings),
                PAGE_WIDTH / 2f,
                FOOTER_BASELINE,
                footerPaint,
            )
        }

        fun startNewPage() {
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
            )
            canvas = page.canvas
            y = MARGIN + titlePaint.textSize
            drawFooter(pageNumber, canvas)
        }

        fun drawWrapped(
            text: String,
            paint: Paint,
            lineHeight: Float,
            indent: Float,
        ) {
            val maxWidth = CONTENT_WIDTH - indent
            val lines = PdfLayout.wrapText(text, maxWidth) { candidate -> paint.measureText(candidate) }
            for (line in lines) {
                if (PdfLayout.needsNewPage(y, lineHeight, CONTENT_BOTTOM)) startNewPage()
                canvas.drawText(line, MARGIN + indent, y, paint)
                y += lineHeight
            }
        }

        fun spacer(amount: Float) {
            if (PdfLayout.needsNewPage(y, amount, CONTENT_BOTTOM)) startNewPage() else y += amount
        }

        try {
            drawFooter(pageNumber, canvas)

            // Header.
            drawWrapped(strings.title, titlePaint, titlePaint.textSize + 10f, 0f)
            drawWrapped(homeLabel, strongPaint, 17f, 0f)
            homeAddress?.let { address ->
                drawWrapped(address, bodyPaint, 14f, 0f)
            }
            val summary = PdfFormatting.summaryLine(assets.size, entries.size, todayProvider(), strings)
            drawWrapped(summary, mutedPaint, 14f, 0f)
            spacer(10f)

            // Assets and their service histories.
            drawWrapped(strings.assetsHeading, headingPaint, 19f, 0f)
            if (assets.isEmpty()) {
                drawWrapped(strings.noAssets, bodyPaint, 14f, 0f)
            } else {
                for (asset in assets) {
                    drawAsset(
                        asset = asset,
                        entries = entries,
                        strings = strings,
                        drawWrapped = ::drawWrapped,
                        spacer = ::spacer,
                        strongPaint = strongPaint,
                        headingPaint = headingPaint,
                        bodyPaint = bodyPaint,
                        mutedPaint = mutedPaint,
                    )
                }
            }

            document.finishPage(page)
            val outputDirectory = File(appContext.cacheDir, "exports")
            if (!outputDirectory.exists()) outputDirectory.mkdirs()
            val output = File(outputDirectory, "eave-service-history-${clock()}.pdf")
            try {
                FileOutputStream(output).use { stream -> document.writeTo(stream) }
            } finally {
                document.close()
            }
            return output
        } catch (failure: Throwable) {
            runCatching { document.close() }
            throw failure
        }
    }

    private fun drawAsset(
        asset: Asset,
        entries: List<ServiceEntry>,
        strings: PdfStrings,
        drawWrapped: (String, Paint, Float, Float) -> Unit,
        spacer: (Float) -> Unit,
        strongPaint: Paint,
        headingPaint: Paint,
        bodyPaint: Paint,
        mutedPaint: Paint,
    ) {
        spacer(6f)
        val heading = buildString {
            append(asset.name.ifBlank { strings.unnamedAsset })
            if (asset.typeLabel.isNotBlank()) append("  ·  ").append(asset.typeLabel)
            if (asset.archivedAt != null) append("  ·  ").append(strings.archived)
        }
        drawWrapped(heading, headingPaint, 17f, 0f)

        val nameplate = buildList {
            if (asset.make.isNotBlank()) add("${strings.make}: ${asset.make}")
            if (asset.model.isNotBlank()) add("${strings.model}: ${asset.model}")
            if (asset.serial.isNotBlank()) add("${strings.serial}: ${asset.serial}")
            if (asset.location.isNotBlank()) add("${strings.location}: ${asset.location}")
        }
        if (nameplate.isNotEmpty()) {
            drawWrapped(nameplate.joinToString("   ·   "), bodyPaint, 14f, 0f)
        }
        if (asset.notes.isNotBlank()) {
            drawWrapped("${strings.notes}: ${asset.notes}", bodyPaint, 14f, 0f)
        }
        val dates = "${strings.installed}: ${PdfFormatting.formatDate(asset.installDate, strings)}" +
            "   ·   ${strings.warrantyEnds}: ${PdfFormatting.formatDate(asset.warrantyEnd, strings)}"
        drawWrapped(dates, bodyPaint, 14f, 0f)

        if (asset.intervals.isNotEmpty()) {
            for (interval in asset.intervals) {
                val nextDue = DueDates.nextIntervalDue(interval)
                    ?.let { due -> PdfFormatting.formatDate(due, strings) }
                    ?: strings.notAvailable
                val lastDone = PdfFormatting.formatDate(interval.lastDoneDate, strings)
                val every = String.format(strings.locale, strings.everyMonthsFormat, interval.intervalMonths)
                val line = buildString {
                    append(strings.interval).append(": ").append(interval.taskLabel)
                    append("  ·  ").append(every)
                    append("  ·  ").append(strings.lastDone).append(' ').append(lastDone)
                    append("  ·  ").append(strings.nextDue).append(' ').append(nextDue)
                    if (!interval.enabled) append("  ·  ").append(strings.disabled)
                }
                drawWrapped(line, bodyPaint, 14f, 0f)
            }
        }

        val history = entries
            .filter { entry -> entry.assetId == asset.id }
            .sortedWith(compareByDescending<ServiceEntry> { it.date }.thenBy { it.id })
        if (history.isEmpty()) {
            drawWrapped(strings.noEntries, mutedPaint, 14f, 0f)
        } else {
            drawWrapped(strings.serviceHistory, strongPaint, 15f, 0f)
            for (entry in history) {
                val segments = buildList {
                    add(PdfFormatting.formatDate(entry.date, strings))
                    add(strings.serviceKindLabel(entry.kind))
                    add("${strings.cost}: ${PdfFormatting.formatCost(entry.cost, strings)}")
                    if (entry.vendor.isNotBlank()) add(entry.vendor)
                    if (entry.note.isNotBlank()) add(entry.note)
                    if (!entry.receiptPhotoRef.isNullOrBlank()) add(strings.receiptAttached)
                }
                drawWrapped("•  " + segments.joinToString("  ·  "), bodyPaint, 14f, 8f)
            }
        }
    }

    private fun textPaint(
        size: Float,
        color: Int,
        strings: PdfStrings,
        bold: Boolean = false,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textLocale = strings.locale
        // Platform default sans-serif embeds Cyrillic cleanly in PdfDocument; never monospace.
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 40f
        const val CONTENT_BOTTOM = PAGE_HEIGHT - 56f
        const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
        const val FOOTER_BASELINE = PAGE_HEIGHT - 24f
    }
}
