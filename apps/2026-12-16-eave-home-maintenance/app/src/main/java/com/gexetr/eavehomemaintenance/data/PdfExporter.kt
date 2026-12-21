package com.gexetr.eavehomemaintenance.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.PdfExportService
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

/**
 * Writes the home service history as an A4-ish PDF (595 x 842 points) using only the platform's
 * [PdfDocument] — no external PDF library and no network. The file is written into
 * `cacheDir/exports/` so the export/share flow can hand its URI out through FileProvider.
 *
 * The PDF has a cover-style header (title, selected home label/address, summary, generated date),
 * then each asset with its nameplate fields, install/warranty dates and recurring intervals, then
 * that asset's service history lines. Long text wraps and pages break automatically; every page
 * carries a page-number footer. An empty ledger still produces a valid cover page.
 */
class PdfExporter(context: Context) : PdfExportService {

    private val appContext = context.applicationContext ?: context

    override fun write(ledger: Ledger, homeId: String?): File {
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
            home != null -> home.label.ifBlank { "Home" }
            homeId != null -> "Home"
            else -> "All homes"
        }
        val homeAddress = home?.address?.takeIf { it.isNotBlank() }

        val document = PdfDocument()
        val titlePaint = textPaint(20f, Color.BLACK, bold = true)
        val headingPaint = textPaint(13f, Color.BLACK, bold = true)
        val strongPaint = textPaint(11f, 0xFF1F2933.toInt(), bold = true)
        val bodyPaint = textPaint(10f, 0xFF3E4C59.toInt())
        val mutedPaint = textPaint(9f, 0xFF616E7C.toInt())
        val footerPaint = textPaint(9f, Color.GRAY).apply { textAlign = Paint.Align.CENTER }

        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
        )
        var canvas = page.canvas
        var y = MARGIN + titlePaint.textSize

        fun drawFooter(pageNumberOnPage: Int, target: android.graphics.Canvas) {
            target.drawText("Page $pageNumberOnPage", PAGE_WIDTH / 2f, FOOTER_BASELINE, footerPaint)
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
            for (line in wrapText(text, paint, maxWidth)) {
                if (y + lineHeight > CONTENT_BOTTOM) startNewPage()
                canvas.drawText(line, MARGIN + indent, y, paint)
                y += lineHeight
            }
        }

        fun spacer(amount: Float) {
            if (y + amount > CONTENT_BOTTOM) startNewPage() else y += amount
        }

        drawFooter(pageNumber, canvas)

        // Header.
        drawWrapped(TITLE, titlePaint, titlePaint.textSize + 10f, 0f)
        drawWrapped(homeLabel, strongPaint, 17f, 0f)
        homeAddress?.let { address ->
            drawWrapped(address, bodyPaint, 14f, 0f)
        }
        val summary = "Assets: ${assets.size}   ·   Entries: ${entries.size}   ·   " +
            "Generated: ${LocalDate.now()}"
        drawWrapped(summary, mutedPaint, 14f, 0f)
        spacer(10f)

        // Assets and their service histories.
        drawWrapped("Assets", headingPaint, 19f, 0f)
        if (assets.isEmpty()) {
            drawWrapped("No assets recorded.", bodyPaint, 14f, 0f)
        } else {
            for (asset in assets) {
                drawAsset(asset, entries, ::drawWrapped, ::spacer, strongPaint, headingPaint, bodyPaint, mutedPaint)
            }
        }

        document.finishPage(page)
        val outputDirectory = File(appContext.cacheDir, "exports")
        if (!outputDirectory.exists()) outputDirectory.mkdirs()
        val output = File(outputDirectory, "eave-service-history-${System.currentTimeMillis()}.pdf")
        FileOutputStream(output).use { stream -> document.writeTo(stream) }
        document.close()
        return output
    }

    private fun drawAsset(
        asset: Asset,
        entries: List<ServiceEntry>,
        drawWrapped: (String, Paint, Float, Float) -> Unit,
        spacer: (Float) -> Unit,
        strongPaint: Paint,
        headingPaint: Paint,
        bodyPaint: Paint,
        mutedPaint: Paint,
    ) {
        spacer(6f)
        val heading = buildString {
            append(asset.name.ifBlank { "Unnamed asset" })
            if (asset.typeLabel.isNotBlank()) append("  ·  ${asset.typeLabel}")
        }
        drawWrapped(heading, headingPaint, 17f, 0f)

        val nameplate = buildList {
            if (asset.make.isNotBlank()) add("Make: ${asset.make}")
            if (asset.model.isNotBlank()) add("Model: ${asset.model}")
            if (asset.serial.isNotBlank()) add("Serial: ${asset.serial}")
        }
        if (nameplate.isNotEmpty()) {
            drawWrapped(nameplate.joinToString("   ·   "), bodyPaint, 14f, 0f)
        }
        val dates = "Installed: ${asset.installDate ?: "-"}   ·   Warranty ends: ${asset.warrantyEnd ?: "-"}"
        drawWrapped(dates, bodyPaint, 14f, 0f)

        if (asset.intervals.isNotEmpty()) {
            for (interval in asset.intervals) {
                val nextDue = DueDates.nextIntervalDue(interval)?.toString() ?: "-"
                val line = "Interval: ${interval.taskLabel}  ·  every ${interval.intervalMonths} mo" +
                    "  ·  last done ${interval.lastDoneDate ?: "-"}  ·  next due $nextDue"
                drawWrapped(line, bodyPaint, 14f, 0f)
            }
        }

        val history = entries
            .filter { entry -> entry.assetId == asset.id }
            .sortedWith(compareByDescending<ServiceEntry> { it.date }.thenBy { it.id })
        if (history.isEmpty()) {
            drawWrapped("No service entries recorded.", mutedPaint, 14f, 0f)
        } else {
            drawWrapped("Service history", strongPaint, 15f, 0f)
            for (entry in history) {
                val segments = buildList {
                    add(entry.date)
                    add(serviceKindLabel(entry.kind))
                    add("cost ${entry.cost?.let { formatCost(it) } ?: "-"}")
                    if (entry.vendor.isNotBlank()) add(entry.vendor)
                    if (entry.note.isNotBlank()) add(entry.note)
                    if (!entry.receiptPhotoRef.isNullOrBlank()) add("receipt: ${entry.receiptPhotoRef}")
                }
                drawWrapped("•  " + segments.joinToString("  ·  "), bodyPaint, 14f, 8f)
            }
        }
    }

    private fun serviceKindLabel(kind: ServiceKind): String =
        kind.name.lowercase().replace('_', ' ')

    private fun formatCost(cost: Double): String = String.format(Locale.US, "%.2f", cost)

    private fun textPaint(size: Float, color: Int, bold: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return listOf("")
        val words = trimmed.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current.clear().append(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines += current.toString()
                    current.clear()
                }
                if (paint.measureText(word) <= maxWidth) {
                    current.append(word)
                } else {
                    var chunk = StringBuilder()
                    for (character in word) {
                        if (chunk.isNotEmpty() &&
                            paint.measureText(chunk.toString() + character) > maxWidth
                        ) {
                            lines += chunk.toString()
                            chunk = StringBuilder()
                        }
                        chunk.append(character)
                    }
                    current.append(chunk)
                }
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return if (lines.isEmpty()) listOf("") else lines
    }

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 40f
        const val CONTENT_BOTTOM = PAGE_HEIGHT - 56f
        const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
        const val FOOTER_BASELINE = PAGE_HEIGHT - 24f
        const val TITLE = "Eave — Home Maintenance"
    }
}
