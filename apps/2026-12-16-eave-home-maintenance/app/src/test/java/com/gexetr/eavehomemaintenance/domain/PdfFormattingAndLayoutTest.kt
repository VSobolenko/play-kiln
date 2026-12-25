package com.gexetr.eavehomemaintenance.domain

import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfFormattingAndLayoutTest {

    private val english = PdfStrings.english(Locale.US)
    private val russian = PdfStrings.russian(Locale.forLanguageTag("ru-RU"))

    @Test
    fun localizedStringsCoverEveryServiceKindWithoutEnglishLeakInRussian() {
        val enKinds = ServiceKind.entries.map { english.serviceKindLabel(it) }
        val ruKinds = ServiceKind.entries.map { russian.serviceKindLabel(it) }
        assertEquals(ServiceKind.entries.size, enKinds.toSet().size)
        assertEquals(ServiceKind.entries.size, ruKinds.toSet().size)
        assertTrue(ruKinds.any { it.contains("Обслуживание") })
        assertTrue(ruKinds.any { it.contains("Ремонт") })
        assertFalse(ruKinds.any { it == "Service" || it == "Repair" })
        assertTrue(russian.title.contains("Журнал"))
        assertTrue(english.title.contains("Eave"))
        assertEquals(Locale.forLanguageTag("ru-RU"), russian.locale)
    }

    @Test
    fun datesAndCostsAreFormattedWithCallerLocaleAndNeverHardcodeDollar() {
        val date = LocalDate.of(2025, 2, 3)
        val ruDate = PdfFormatting.formatDate(date, russian)
        val enDate = PdfFormatting.formatDate(date, english)
        assertNotEquals("—", ruDate)
        assertNotEquals("—", enDate)
        assertNotEquals(ruDate, enDate)
        assertTrue(ruDate.contains("2025"))
        assertTrue(enDate.contains("2025"))

        val ruCost = PdfFormatting.formatCost(1234.5, russian)
        val enCost = PdfFormatting.formatCost(1234.5, english)
        assertTrue("ru uses decimal comma: $ruCost", ruCost.contains(","))
        assertTrue("en uses decimal dot: $enCost", enCost.contains("."))
        assertFalse(ruCost.contains("$"))
        assertFalse(enCost.contains("$"))
        assertEquals("—", PdfFormatting.formatCost(null, english))
        assertEquals("—", PdfFormatting.formatDate("bad", russian))

        val summary = PdfFormatting.summaryLine(3, 7, date, russian)
        assertTrue(summary.contains("3"))
        assertTrue(summary.contains("7"))
        assertTrue(summary.contains("2025"))
        assertEquals("Страница 2", PdfFormatting.pageLabel(2, russian))
        assertEquals("Page 2", PdfFormatting.pageLabel(2, english))
    }

    @Test
    fun wrapTextWrapsAtWordBoundariesAndSplitsLongWords() {
        val charMeasure: (String) -> Float = { it.length.toFloat() }
        assertEquals(
            listOf("one two", "three"),
            PdfLayout.wrapText("one two three", 7f, charMeasure),
        )
        assertEquals(
            listOf("hello", "world"),
            PdfLayout.wrapText("hello world", 5f, charMeasure),
        )
        // A word wider than the line is broken by character, never left overflowing.
        val broken = PdfLayout.wrapText("abcdef", 2f, charMeasure)
        assertEquals(listOf("ab", "cd", "ef"), broken)
        assertTrue(broken.all { charMeasure(it) <= 2f })

        // Hard line breaks are preserved, including blank paragraphs.
        assertEquals(
            listOf("alpha", "", "omega"),
            PdfLayout.wrapText("alpha\n\nomega", 20f, charMeasure),
        )
        assertEquals(listOf(""), PdfLayout.wrapText("", 20f, charMeasure))
        assertEquals(listOf(""), PdfLayout.wrapText("   ", 20f, charMeasure))
        assertEquals(listOf("trimmed"), PdfLayout.wrapText("  trimmed  ", 0f, charMeasure))
    }

    @Test
    fun wrapTextHandlesCyrillicAndLongNotesWithoutOverlap() {
        val charMeasure: (String) -> Float = { it.length.toFloat() }
        val note = "Ежегодное обслуживание котла: проверить давление, очистить фильтр и записать показания"
        val lines = PdfLayout.wrapText(note, 20f, charMeasure)
        assertTrue(lines.size > 1)
        assertTrue(lines.all { it.length <= 20 })
        assertEquals(note.replace(Regex("\\s+"), " "), lines.joinToString(" "))

        val linesWithLongWord = PdfLayout.wrapText("ok 1234567890123456789012345 end", 10f, charMeasure)
        assertTrue(linesWithLongWord.all { it.length <= 10 })
        assertEquals("ok 1234567890123456789012345 end".replace(" ", ""), linesWithLongWord.joinToString("").replace(" ", ""))
    }

    @Test
    fun pageBreakBoundaryAvoidsOverlapOrClipping() {
        assertEquals(110f, 100f + 10f, 0f)
        // Fits exactly at the bottom: not a new page.
        assertEquals(false, PdfLayout.needsNewPage(100f, 10f, 110f))
        // One pixel past: requires a new page before drawing.
        assertEquals(true, PdfLayout.needsNewPage(100.5f, 10f, 110f))
        assertEquals(true, PdfLayout.needsNewPage(105f, 10f, 110f))
        assertEquals(false, PdfLayout.needsNewPage(40f, 10f, 110f))
    }
}
