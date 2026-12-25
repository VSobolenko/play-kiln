package com.gexetr.eavehomemaintenance.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import com.gexetr.eavehomemaintenance.domain.DueDates
import java.text.DateFormat
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale

/**
 * UI-wide locale-aware formatting helpers.
 *
 * Storage, CSV and backups keep ISO dates and dot-decimal numbers; only the presentation layer uses
 * the helpers below. They are pure functions so JVM unit tests can pin EN/RU behaviour.
 */

/** Formats an ISO `yyyy-MM-dd` date with the locale's medium date style; blank becomes an em dash. */
fun formatIsoDate(iso: String?, locale: Locale = Locale.getDefault()): String {
    val trimmed = iso?.trim().orEmpty()
    if (trimmed.isEmpty()) return "\u2014"
    val date = DueDates.parseDate(trimmed) ?: return trimmed
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
}

/** Formats an ISO date for a composable using the configuration locale (survives in-app language). */
@Composable
fun localizedDate(iso: String?): String {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return remember(iso, locale) { formatIsoDate(iso, locale) }
}

/** Formats a local calendar date with the configuration locale. */
@Composable
fun localizedDate(date: java.time.LocalDate?): String {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return remember(date, locale) {
        if (date == null) {
            "\u2014"
        } else {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
        }
    }
}

/**
 * Parses a user-entered cost accepting both `.` and `,` as decimal separators regardless of locale.
 * Grouping spaces/NBSP are removed; when both separators appear, comma is treated as grouping.
 * Returns null for blank, non-numeric, non-finite or negative input.
 */
fun parseCostInput(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    if (!trimmed.matches(Regex("""^[0-9\s\u00A0.,]+$"""))) return null
    val cleaned = trimmed.replace("\u00A0", "").replace(" ", "")
    val normalized = when {
        cleaned.contains(',') && cleaned.contains('.') -> cleaned.replace(",", "")
        cleaned.contains(',') -> cleaned.replace(',', '.')
        else -> cleaned
    }
    if (normalized.count { it == '.' } > 1) return null
    if (normalized.startsWith('.') || normalized.endsWith('.')) return null
    val value = normalized.toDoubleOrNull() ?: return null
    if (!value.isFinite() || value < 0.0) return null
    return value
}

/** Machine-friendly prefill for a cost input: dot decimal, no trailing `.0`. */
fun costInputText(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

/**
 * Displays a cost in the app's single accounting currency (USD), placed and punctuated per locale
 * (e.g. `$24.50` in en-US, `24,50 $` in ru-RU). Keeping one currency avoids mixing symbols in totals.
 */
fun formatCost(value: Double, locale: Locale = Locale.getDefault()): String {
    val format = NumberFormat.getCurrencyInstance(locale)
    format.currency = Currency.getInstance("USD")
    return format.format(value)
}

/** Localized short date+time for file names and previews where a compact string is needed. */
fun formatShortDate(date: java.time.LocalDate, locale: Locale = Locale.getDefault()): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(
        java.util.Date.from(date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()),
    )
