package com.gexetr.barstock.ui.settings

import com.gexetr.barstock.data.repo.NotebookCounts
import com.gexetr.barstock.data.repo.RestoreRefusal
import com.gexetr.barstock.data.repo.RestoreResult
import com.gexetr.barstock.domain.backup.BackupDecodeResult
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Every refusal reaches the notice that names it, and the numbers survive the trip.
 *
 * The screen resolves a [BackupNotice] to a resource with arguments, so a mapping that collapsed two
 * refusals into one notice — or dropped the field a malformed file was refused at — would tell a shop
 * "that backup could not be restored" while the file said exactly what was wrong with it. These cases
 * pin the mapping; the strings themselves are checked by the resource files having both locales.
 */
class BackupNoticeMappingTest {

    private val counts = NotebookCounts(jobs = 2, materialSpecs = 3, stockMovements = 7)

    @Test
    fun aFileFromANewerFormatNamesBothVersions() {
        assertEquals(
            BackupNotice.FormatTooNew(found = 3, supported = 1),
            BackupDecodeResult.UnsupportedVersion(found = 3, supported = 1).refusalNotice(),
        )
    }

    @Test
    fun aMalformedFileKeepsTheFieldItFailedAt() {
        assertEquals(
            BackupNotice.Malformed(field = "data.parts[12].materialSpecId"),
            BackupDecodeResult.Malformed(field = "data.parts[12].materialSpecId").refusalNotice(),
        )
    }

    @Test
    fun aStrangersJsonIsNotReportedAsDamagedThisApp() {
        assertEquals(
            BackupNotice.NotABarstockFile,
            BackupDecodeResult.NotABarstockFile.refusalNotice(),
        )
    }

    @Test
    fun aRestoreReportsTheCountsItWroteNotTheOnesItReplaced() {
        val replaced = NotebookCounts(jobs = 12)
        assertEquals(
            BackupNotice.Restored(counts),
            RestoreResult.Restored(counts = counts, replaced = replaced).notice(),
        )
    }

    @Test
    fun everyRestoreRefusalHasItsOwnNotice() {
        assertEquals(
            BackupNotice.NotABarstockFile,
            RestoreResult.Refused(RestoreRefusal.NotABarstockFile).notice(),
        )
        assertEquals(
            BackupNotice.FormatTooNew(found = 2, supported = 1),
            RestoreResult.Refused(RestoreRefusal.UnsupportedVersion(found = 2, supported = 1)).notice(),
        )
        assertEquals(
            BackupNotice.Inconsistent(field = "data.jobs[0].activePlanRevisionId", problems = 3),
            RestoreResult.Refused(
                RestoreRefusal.Invalid(
                    finding = "data.jobs[0].activePlanRevisionId",
                    findingCount = 3,
                ),
            ).notice(),
        )
    }

    @Test
    fun aRolledBackTransactionIsNotSilenceAndNotSuccess() {
        assertEquals(BackupNotice.RestoreFailed, RestoreResult.Failed.notice())
    }
}
