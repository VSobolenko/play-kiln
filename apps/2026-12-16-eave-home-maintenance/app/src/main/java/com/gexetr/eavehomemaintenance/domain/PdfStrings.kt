package com.gexetr.eavehomemaintenance.domain

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Every user-visible label, date formatter, cost formatter and locale used by the PDF exporter.
 * The caller supplies localized labels (e.g. built from Android string resources) so the PDF
 * matches the app's language; [forLocale] is a locale-aware EN/RU fallback for callers that have
 * not yet wired resources, never a hardcoded English document.
 */
data class PdfStrings(
    val locale: Locale,
    val title: String,
    val allHomes: String,
    val homeFallback: String,
    val summaryFormat: String,
    val assetsHeading: String,
    val noAssets: String,
    val unnamedAsset: String,
    val archived: String,
    val disabled: String,
    val make: String,
    val model: String,
    val serial: String,
    val location: String,
    val notes: String,
    val installed: String,
    val warrantyEnds: String,
    val interval: String,
    val everyMonthsFormat: String,
    val lastDone: String,
    val nextDue: String,
    val notAvailable: String,
    val serviceHistory: String,
    val noEntries: String,
    val cost: String,
    val receiptAttached: String,
    val pageFormat: String,
    val kindService: String,
    val kindRepair: String,
    val kindFilterChange: String,
    val kindInspection: String,
    val kindOther: String,
    val dateFormatter: DateTimeFormatter,
    val costFormatter: (Double) -> String,
) {
    fun serviceKindLabel(kind: ServiceKind): String = when (kind) {
        ServiceKind.SERVICE -> kindService
        ServiceKind.REPAIR -> kindRepair
        ServiceKind.FILTER_CHANGE -> kindFilterChange
        ServiceKind.INSPECTION -> kindInspection
        ServiceKind.OTHER -> kindOther
    }

    companion object {
        /**
         * Locale-aware EN/RU defaults. Russian uses localized labels and a comma decimal separator;
         * English is only the fallback for locales this factory does not translate. UI code that
         * has string resources should construct a [PdfStrings] from them instead.
         */
        fun forLocale(locale: Locale): PdfStrings = when (locale.language) {
            "ru" -> russian(locale)
            else -> english(locale)
        }

        fun english(locale: Locale): PdfStrings = base(locale).copy(
            title = "Eave — Home Maintenance",
            allHomes = "All homes",
            homeFallback = "Home",
            summaryFormat = "%1\$d assets   ·   %2\$d entries   ·   Generated: %3\$s",
            assetsHeading = "Assets",
            noAssets = "No assets recorded.",
            unnamedAsset = "Unnamed asset",
            archived = "Archived",
            disabled = "disabled",
            make = "Make",
            model = "Model",
            serial = "Serial",
            location = "Location",
            notes = "Notes",
            installed = "Installed",
            warrantyEnds = "Warranty ends",
            interval = "Interval",
            everyMonthsFormat = "every %1\$d mo",
            lastDone = "last done",
            nextDue = "next due",
            notAvailable = "—",
            serviceHistory = "Service history",
            noEntries = "No service entries recorded.",
            cost = "Cost",
            receiptAttached = "Receipt attached",
            pageFormat = "Page %1\$d",
            kindService = "Service",
            kindRepair = "Repair",
            kindFilterChange = "Filter change",
            kindInspection = "Inspection",
            kindOther = "Other",
        )

        fun russian(locale: Locale): PdfStrings = base(locale).copy(
            title = "Eave — Журнал дома",
            allHomes = "Все дома",
            homeFallback = "Дом",
            summaryFormat = "Активов: %1\$d   ·   Записей: %2\$d   ·   Создано: %3\$s",
            assetsHeading = "Активы",
            noAssets = "Активы не добавлены.",
            unnamedAsset = "Актив без названия",
            archived = "В архиве",
            disabled = "выключено",
            make = "Марка",
            model = "Модель",
            serial = "Серийный номер",
            location = "Расположение",
            notes = "Заметки",
            installed = "Установлено",
            warrantyEnds = "Гарантия до",
            interval = "Интервал",
            everyMonthsFormat = "каждые %1\$d мес.",
            lastDone = "последнее обслуживание",
            nextDue = "следующий срок",
            notAvailable = "—",
            serviceHistory = "История обслуживания",
            noEntries = "Записей обслуживания нет.",
            cost = "Стоимость",
            receiptAttached = "Чек прикреплён",
            pageFormat = "Страница %1\$d",
            kindService = "Обслуживание",
            kindRepair = "Ремонт",
            kindFilterChange = "Замена фильтра",
            kindInspection = "Осмотр",
            kindOther = "Другое",
        )

        private fun base(locale: Locale): PdfStrings = PdfStrings(
            locale = locale,
            title = "",
            allHomes = "",
            homeFallback = "",
            summaryFormat = "",
            assetsHeading = "",
            noAssets = "",
            unnamedAsset = "",
            archived = "",
            disabled = "",
            make = "",
            model = "",
            serial = "",
            location = "",
            notes = "",
            installed = "",
            warrantyEnds = "",
            interval = "",
            everyMonthsFormat = "",
            lastDone = "",
            nextDue = "",
            notAvailable = "",
            serviceHistory = "",
            noEntries = "",
            cost = "",
            receiptAttached = "",
            pageFormat = "",
            kindService = "",
            kindRepair = "",
            kindFilterChange = "",
            kindInspection = "",
            kindOther = "",
            dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale),
            costFormatter = defaultCostFormatter(locale),
        )

        /** Locale-aware decimal cost formatting; no hardcoded currency symbol or US locale. */
        fun defaultCostFormatter(locale: Locale): (Double) -> String = { value ->
            NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }.format(value)
        }
    }
}

/** Pure formatting helpers used by the PDF writer and unit-testable without Android graphics. */
object PdfFormatting {
    fun formatDate(isoDate: String?, strings: PdfStrings): String {
        val date = DueDates.parseDate(isoDate) ?: return strings.notAvailable
        return formatDate(date, strings)
    }

    fun formatDate(date: LocalDate, strings: PdfStrings): String =
        strings.dateFormatter.withLocale(strings.locale).format(date)

    fun formatCost(cost: Double?, strings: PdfStrings): String =
        if (cost == null) strings.notAvailable else strings.costFormatter(cost)

    fun summaryLine(assetCount: Int, entryCount: Int, generated: LocalDate, strings: PdfStrings): String =
        String.format(
            strings.locale,
            strings.summaryFormat,
            assetCount,
            entryCount,
            formatDate(generated, strings),
        )

    fun pageLabel(pageNumber: Int, strings: PdfStrings): String =
        String.format(strings.locale, strings.pageFormat, pageNumber)
}

/**
 * Pure layout helpers for text wrapping and page breaks. The Android PDF writer supplies a text
 * measurer backed by the active [android.graphics.Paint]; tests supply a deterministic measurer.
 */
object PdfLayout {
    /**
     * Wraps [text] into lines no wider than [maxWidth] according to [measure]. Hard line breaks are
     * preserved; words wider than the line are split character by character so long names/notes
     * never overflow or overlap. Blank input yields one empty line.
     */
    fun wrapText(
        text: String,
        maxWidth: Float,
        measure: (String) -> Float,
    ): List<String> {
        if (maxWidth <= 0f) return listOf(text.trim())
        val paragraphs = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val lines = mutableListOf<String>()
        for (paragraph in paragraphs) {
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) {
                lines += ""
                continue
            }
            val words = trimmed.split(Regex("\\s+"))
            val current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (measure(candidate) <= maxWidth) {
                    current.clear().append(candidate)
                } else {
                    if (current.isNotEmpty()) {
                        lines += current.toString()
                        current.clear()
                    }
                    if (measure(word) <= maxWidth) {
                        current.append(word)
                    } else {
                        val chunk = StringBuilder()
                        for (character in word) {
                            val attempt = chunk.toString() + character
                            if (chunk.isNotEmpty() && measure(attempt) > maxWidth) {
                                lines += chunk.toString()
                                chunk.clear()
                            }
                            chunk.append(character)
                        }
                        current.append(chunk)
                    }
                }
            }
            if (current.isNotEmpty()) lines += current.toString()
        }
        return if (lines.isEmpty()) listOf("") else lines
    }

    /** True when drawing one [lineHeight] line at [y] would cross [contentBottom]. */
    fun needsNewPage(y: Float, lineHeight: Float, contentBottom: Float): Boolean =
        y + lineHeight > contentBottom
}
