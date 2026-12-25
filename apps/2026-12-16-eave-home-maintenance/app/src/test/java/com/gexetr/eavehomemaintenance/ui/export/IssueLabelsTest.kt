package com.gexetr.eavehomemaintenance.ui.export

import com.gexetr.eavehomemaintenance.data.ArchiveIssueCode
import com.gexetr.eavehomemaintenance.domain.ImportIssueCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every typed parser/archive issue code has a string resource of its own, so no raw English parser
 * message can reach the RU UI and no new enum entry falls through to a generic label unnoticed.
 */
class IssueLabelsTest {

    @Test
    fun everyImportIssueCodeMapsToItsOwnResource() {
        val ids = ImportIssueCode.entries.map { importIssueLabelRes(it) }
        assertTrue(ids.all { it != 0 })
        assertEquals(ImportIssueCode.entries.size, ids.distinct().size)
    }

    @Test
    fun everyArchiveIssueCodeMapsToItsOwnResource() {
        val ids = ArchiveIssueCode.entries.map { archiveIssueLabelRes(it) }
        assertTrue(ids.all { it != 0 })
        assertEquals(ArchiveIssueCode.entries.size, ids.distinct().size)
    }

    @Test
    fun sampleCodesMapToExpectedResources() {
        assertNotEquals(
            importIssueLabelRes(ImportIssueCode.INVALID_COST),
            importIssueLabelRes(ImportIssueCode.MISSING_ASSET_NAME),
        )
        assertNotEquals(
            archiveIssueLabelRes(ArchiveIssueCode.INVALID_ZIP),
            archiveIssueLabelRes(ArchiveIssueCode.LEGACY_JSON),
        )
    }
}
