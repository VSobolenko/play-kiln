package com.gexetr.eavehomemaintenance.ui.components

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattingTest {

    @Test
    fun costParserAcceptsDotAndCommaRegardlessOfLocale() {
        assertEquals(24.5, parseCostInput("24.50")!!, 0.0001)
        assertEquals(24.5, parseCostInput("24,50")!!, 0.0001)
        assertEquals(1234.5, parseCostInput("1 234,50")!!, 0.0001)
        assertEquals(1234.5, parseCostInput("1\u00A0234,50")!!, 0.0001)
        assertEquals(1234.5, parseCostInput("1,234.50")!!, 0.0001)
        assertEquals(0.0, parseCostInput("0")!!, 0.0001)
    }

    @Test
    fun costParserRejectsNegativeNonNumericAndMalformedInputs() {
        assertNull(parseCostInput(""))
        assertNull(parseCostInput("   "))
        assertNull(parseCostInput("-5"))
        assertNull(parseCostInput("-0.01"))
        assertNull(parseCostInput("abc"))
        assertNull(parseCostInput("12abc"))
        assertNull(parseCostInput("."))
        assertNull(parseCostInput(",5"))
        assertNull(parseCostInput("5."))
        assertNull(parseCostInput("1.2.3"))
        assertNull(parseCostInput("1,2,3"))
        assertNull(parseCostInput("1e5"))
        assertNull(parseCostInput("1/2"))
    }

    @Test
    fun costInputTextPrefillsWithoutTrailingZero() {
        assertEquals("12", costInputText(12.0))
        assertEquals("12.5", costInputText(12.5))
        assertEquals("0.99", costInputText(0.99))
    }

    @Test
    fun isoDateFormattingIsLocalizedAndFallsBackSafely() {
        val date = LocalDate.of(2026, 12, 16)
        val us = Locale.US
        val ru = Locale.forLanguageTag("ru-RU")
        val expectedUs = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(us).format(date)
        val expectedRu = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(ru).format(date)
        assertEquals(expectedUs, formatIsoDate("2026-12-16", us))
        assertEquals(expectedRu, formatIsoDate("2026-12-16", ru))
        assertFalse(expectedUs == expectedRu)
        assertEquals("\u2014", formatIsoDate(null, us))
        assertEquals("\u2014", formatIsoDate("  ", us))
        assertEquals("not-a-date", formatIsoDate("not-a-date", us))
    }

    @Test
    fun currencyFormattingUsesOneAccountingCurrencyPerLocale() {
        val value = 24.5
        val us = Locale.US
        val ru = Locale.forLanguageTag("ru-RU")
        val usFormat = NumberFormat.getCurrencyInstance(us).apply { currency = Currency.getInstance("USD") }
        val ruFormat = NumberFormat.getCurrencyInstance(ru).apply { currency = Currency.getInstance("USD") }
        assertEquals(usFormat.format(value), formatCost(value, us))
        assertEquals(ruFormat.format(value), formatCost(value, ru))
        assertTrue(formatCost(value, us).contains("$"))
        assertFalse(formatCost(value, us) == formatCost(value, ru))
    }

    @Test
    fun shortDateFormatIsNotEmptyForBothLocales() {
        val date = LocalDate.of(2026, 12, 16)
        assertNotNull(formatShortDate(date, Locale.US))
        assertTrue(formatShortDate(date, Locale.US).isNotBlank())
        assertTrue(formatShortDate(date, Locale.forLanguageTag("ru-RU")).isNotBlank())
    }
}
