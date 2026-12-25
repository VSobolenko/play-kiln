package com.gexetr.eavehomemaintenance.ui.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-level proof of the paid-export gate that [ExportViewModel] routes every PDF and CSV export
 * through. The write lambda stands for the file-writing coroutine the ViewModel only launches once
 * the gate allows it, so a locked caller must produce no write and report denial.
 */
class ExportViewModelTest {

    @Test
    fun lockedUserPdfAndCsvExportWriteNothingAndReportDenied() {
        val gate = ExportAccessGate { false }
        var writes = 0
        var denials = 0

        val pdfAllowed = gate.attempt(
            onDenied = { denials += 1 },
            write = { writes += 1 },
        )
        val csvAllowed = gate.attempt(
            onDenied = { denials += 1 },
            write = { writes += 1 },
        )

        assertFalse("locked PDF export must be refused", pdfAllowed)
        assertFalse("locked CSV export must be refused", csvAllowed)
        assertEquals("locked export must write no file", 0, writes)
        assertEquals("each locked export reports denial", 2, denials)
    }

    @Test
    fun unlockedUserPdfAndCsvExportProceed() {
        val gate = ExportAccessGate { true }
        var writes = 0
        var denials = 0

        val pdfAllowed = gate.attempt(
            onDenied = { denials += 1 },
            write = { writes += 1 },
        )
        val csvAllowed = gate.attempt(
            onDenied = { denials += 1 },
            write = { writes += 1 },
        )

        assertTrue("unlocked PDF export must proceed", pdfAllowed)
        assertTrue("unlocked CSV export must proceed", csvAllowed)
        assertEquals("unlocked export writes both files", 2, writes)
        assertEquals("unlocked export reports no denial", 0, denials)
    }

    @Test
    fun shareExportGateMatchesEntitlement() {
        assertFalse("locked share export must be refused", ExportAccessGate { false }.isAllowed())
        assertTrue("unlocked share export must proceed", ExportAccessGate { true }.isAllowed())
    }
}
