package com.gexetr.eavehomemaintenance.domain

import java.io.File

/**
 * Writes the home service history as a PDF and returns the generated file.
 */
interface PdfExportService {
    /**
     * Writes the service history for [ledger] (optionally filtered to [homeId]) and returns the
     * generated file. Uses the implementation's configured/localized labels.
     */
    fun write(ledger: Ledger, homeId: String? = null): File

    /**
     * Writes the PDF with caller-supplied localized labels/formatters. Implementations that only
     * support one localization may keep the default delegation; [PdfExporter] overrides it.
     */
    fun write(ledger: Ledger, homeId: String?, strings: PdfStrings): File = write(ledger, homeId)
}
