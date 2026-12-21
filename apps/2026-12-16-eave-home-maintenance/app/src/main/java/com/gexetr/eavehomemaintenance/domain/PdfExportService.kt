package com.gexetr.eavehomemaintenance.domain

import java.io.File

/**
 * Writes the home service history as a shareable PDF document.
 *
 * The domain contract exposes only the ledger-to-file operation; page layout and platform document
 * APIs stay in the data layer.
 */
interface PdfExportService {
    /**
     * Writes the service history for [ledger] (optionally filtered to [homeId]) and returns the
     * generated file.
     */
    fun write(ledger: Ledger, homeId: String? = null): File
}
