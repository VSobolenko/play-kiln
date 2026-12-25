package com.gexetr.eavehomemaintenance.ui.export

import android.content.Context
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.PdfStrings
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale

/**
 * Builds the PDF's label/formatter table from the app's own localized string resources, so the
 * exported document speaks the same language as the UI (EN and RU) instead of the English-only
 * fallback in [PdfStrings.forLocale].
 */
object LocalizedPdfStrings {
    fun fromContext(context: Context): PdfStrings {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        return PdfStrings(
            locale = locale,
            title = context.getString(R.string.pdf_title),
            allHomes = context.getString(R.string.pdf_all_homes),
            homeFallback = context.getString(R.string.pdf_home_fallback),
            summaryFormat = context.getString(R.string.pdf_summary_format),
            assetsHeading = context.getString(R.string.pdf_assets_heading),
            noAssets = context.getString(R.string.pdf_no_assets),
            unnamedAsset = context.getString(R.string.pdf_unnamed_asset),
            archived = context.getString(R.string.pdf_archived),
            disabled = context.getString(R.string.pdf_disabled),
            make = context.getString(R.string.pdf_make),
            model = context.getString(R.string.pdf_model),
            serial = context.getString(R.string.pdf_serial),
            location = context.getString(R.string.pdf_location),
            notes = context.getString(R.string.pdf_notes),
            installed = context.getString(R.string.pdf_installed),
            warrantyEnds = context.getString(R.string.pdf_warranty_ends),
            interval = context.getString(R.string.pdf_interval),
            everyMonthsFormat = context.getString(R.string.pdf_every_months_format),
            lastDone = context.getString(R.string.pdf_last_done),
            nextDue = context.getString(R.string.pdf_next_due),
            notAvailable = context.getString(R.string.pdf_not_available),
            serviceHistory = context.getString(R.string.pdf_service_history),
            noEntries = context.getString(R.string.pdf_no_entries),
            cost = context.getString(R.string.pdf_cost),
            receiptAttached = context.getString(R.string.pdf_receipt_attached),
            pageFormat = context.getString(R.string.pdf_page_format),
            kindService = context.getString(R.string.pdf_kind_service),
            kindRepair = context.getString(R.string.pdf_kind_repair),
            kindFilterChange = context.getString(R.string.pdf_kind_filter_change),
            kindInspection = context.getString(R.string.pdf_kind_inspection),
            kindOther = context.getString(R.string.pdf_kind_other),
            dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale),
            costFormatter = { value ->
                val format = NumberFormat.getCurrencyInstance(locale)
                format.currency = Currency.getInstance("USD")
                format.format(value)
            },
        )
    }
}
