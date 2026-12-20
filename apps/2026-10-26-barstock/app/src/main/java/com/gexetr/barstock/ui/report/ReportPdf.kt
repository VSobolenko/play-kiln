package com.gexetr.barstock.ui.report

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

/**
 * A deliberately plain A4 document: black ink, one text column, the same lines the share text
 * carries. A shop printer is monochrome, and a coloured report that greys out is worse than none.
 */
internal object ReportPdf {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 42f
    private const val BODY = 10f
    private const val TITLE = 17f
    private const val LINE = 14f

    fun write(title: String, lines: List<String>, output: File): File {
        val document = PdfDocument()
        val titlePaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            textSize = TITLE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
            textSize = BODY
            typeface = Typeface.DEFAULT
        }
        val maxWidth = PAGE_WIDTH - MARGIN * 2
        val wrapped = buildList {
            add(title)
            add("")
            lines.forEach { raw -> addAll(wrap(raw, bodyPaint, maxWidth)) }
        }

        val perPage = ((PAGE_HEIGHT - MARGIN * 2) / LINE).toInt()
        val pages = wrapped.chunked(perPage).ifEmpty { listOf(emptyList()) }
        try {
            pages.forEachIndexed { index, pageLines ->
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create(),
                )
                page.canvas.drawColor(Color.WHITE)
                var y = MARGIN + TITLE
                pageLines.forEachIndexed { lineIndex, text ->
                    val paint = if (index == 0 && lineIndex == 0) titlePaint else bodyPaint
                    page.canvas.drawText(text, MARGIN, y, paint)
                    y += LINE
                }
                page.canvas.drawText(
                    "${index + 1} / ${pages.size}",
                    PAGE_WIDTH - MARGIN - 24f,
                    PAGE_HEIGHT - MARGIN + 14f,
                    bodyPaint,
                )
                document.finishPage(page)
            }
            output.parentFile?.mkdirs()
            FileOutputStream(output).use(document::writeTo)
        } finally {
            document.close()
        }
        return output
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines += current.toString()
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
