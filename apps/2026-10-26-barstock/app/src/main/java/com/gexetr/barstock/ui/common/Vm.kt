package com.gexetr.barstock.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.gexetr.barstock.R

/** A factory for a ViewModel with no constructor arguments beyond what the lambda closes over. */
fun viewModelFactory(create: () -> ViewModel): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
    }

/**
 * A one-line message a screen keeps until dismissed or left.
 *
 * It carries a **kind**, never prose: the screen resolves it to a resource, which is what keeps a
 * message translatable when it is raised from a ViewModel that has no `Context` (annex B §B.16).
 */
data class UiNote(val kind: NoteKind, val isError: Boolean = false)

enum class NoteKind {
    SAVE_FAILED,
    CREATE_FAILED,
    ARCHIVE_FAILED,
    DUPLICATE_FAILED,
    LOAD_FAILED,
    RECORD_ADDED,
    RECORD_UPDATED,
    RECORD_REMOVED,
    STOCK_RECEIVED,
    STOCK_CHANGED,
    TICKET_STARTED,
    STEP_RECORDED,
    RECONCILED,
    EXPORT_FAILED,
    EXPORT_WRITTEN,
    RESTORE_FAILED,
    RESTORE_DONE,
    PDF_WRITTEN,
}

@Composable
fun noteText(note: UiNote): String = when (note.kind) {
    NoteKind.SAVE_FAILED -> stringResource(R.string.error_save)
    NoteKind.CREATE_FAILED -> stringResource(R.string.error_create)
    NoteKind.ARCHIVE_FAILED -> stringResource(R.string.error_archive)
    NoteKind.DUPLICATE_FAILED -> stringResource(R.string.error_duplicate)
    NoteKind.LOAD_FAILED -> stringResource(R.string.error_load)
    NoteKind.RECORD_ADDED -> stringResource(R.string.note_record_added)
    NoteKind.RECORD_UPDATED -> stringResource(R.string.note_record_updated)
    NoteKind.RECORD_REMOVED -> stringResource(R.string.note_record_removed)
    NoteKind.STOCK_RECEIVED -> stringResource(R.string.note_stock_received)
    NoteKind.STOCK_CHANGED -> stringResource(R.string.note_stock_changed)
    NoteKind.TICKET_STARTED -> stringResource(R.string.note_ticket_started)
    NoteKind.STEP_RECORDED -> stringResource(R.string.note_step_recorded)
    NoteKind.RECONCILED -> stringResource(R.string.note_reconciled)
    NoteKind.EXPORT_FAILED -> stringResource(R.string.report_export_failed)
    NoteKind.EXPORT_WRITTEN -> stringResource(R.string.report_written)
    NoteKind.RESTORE_FAILED -> stringResource(R.string.settings_restore_failed)
    NoteKind.RESTORE_DONE -> stringResource(R.string.settings_restore_done)
    NoteKind.PDF_WRITTEN -> stringResource(R.string.report_pdf_written)
}
