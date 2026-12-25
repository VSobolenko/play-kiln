package com.gexetr.eavehomemaintenance.ui.export

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.ImportIssue
import com.gexetr.eavehomemaintenance.domain.ImportIssueCode

// The archive result types are defined by the data layer; UI maps their machine codes to strings
// without an import on the concrete implementation (arch.layers keeps ui -> domain only).
private typealias ArchiveIssueCode = com.gexetr.eavehomemaintenance.data.ArchiveIssueCode

/**
 * Localized presentation for typed import/archive issues. The parser and archive layers emit
 * machine codes only; every human-readable sentence comes from string resources here.
 */
@Composable
fun importIssueText(issue: ImportIssue): String {
    val base = stringResource(importIssueLabelRes(issue.code))
    val withRow = if (issue.row != null) {
        stringResource(R.string.import_issue_row, issue.row, base)
    } else {
        base
    }
    val detail = issue.detail?.trim().orEmpty()
    return if (detail.isNotEmpty()) {
        stringResource(R.string.import_issue_detail, withRow, detail)
    } else {
        withRow
    }
}

@Composable
fun archiveIssueText(issue: com.gexetr.eavehomemaintenance.data.ArchiveIssue): String {
    val base = stringResource(archiveIssueLabelRes(issue.code))
    val detail = issue.detail?.trim().orEmpty()
    return if (detail.isNotEmpty()) {
        stringResource(R.string.import_issue_detail, base, detail)
    } else {
        base
    }
}

internal fun importIssueLabelRes(code: ImportIssueCode): Int = when (code) {
    ImportIssueCode.EMPTY_FILE -> R.string.import_issue_empty_file
    ImportIssueCode.FILE_TOO_LARGE -> R.string.import_issue_file_too_large
    ImportIssueCode.TOO_MANY_ROWS -> R.string.import_issue_too_many_rows
    ImportIssueCode.CSV_PARSE_ERROR -> R.string.import_issue_csv_parse_error
    ImportIssueCode.UNKNOWN_SECTION -> R.string.import_issue_unknown_section
    ImportIssueCode.UNKNOWN_COLUMN -> R.string.import_issue_unknown_column
    ImportIssueCode.DUPLICATE_COLUMN -> R.string.import_issue_duplicate_column
    ImportIssueCode.MISSING_REQUIRED_COLUMN -> R.string.import_issue_missing_required_column
    ImportIssueCode.MISSING_ASSET_NAME -> R.string.import_issue_missing_asset_name
    ImportIssueCode.MISSING_ASSET_NAME_ENTRY -> R.string.import_issue_missing_asset_name_entry
    ImportIssueCode.DUPLICATE_ASSET -> R.string.import_issue_duplicate_asset
    ImportIssueCode.INVALID_INSTALL_DATE -> R.string.import_issue_invalid_install_date
    ImportIssueCode.INVALID_WARRANTY_END -> R.string.import_issue_invalid_warranty_end
    ImportIssueCode.INVALID_ARCHIVED_VALUE -> R.string.import_issue_invalid_archived_value
    ImportIssueCode.INVALID_REMINDER_INTERVAL -> R.string.import_issue_invalid_reminder_interval
    ImportIssueCode.INVALID_LAST_DONE_DATE -> R.string.import_issue_invalid_last_done_date
    ImportIssueCode.INVALID_NEXT_DUE_DATE -> R.string.import_issue_invalid_next_due_date
    ImportIssueCode.INVALID_ENABLED_VALUE -> R.string.import_issue_invalid_enabled_value
    ImportIssueCode.MISSING_SERVICE_DATE -> R.string.import_issue_missing_service_date
    ImportIssueCode.INVALID_SERVICE_DATE -> R.string.import_issue_invalid_service_date
    ImportIssueCode.INVALID_COST -> R.string.import_issue_invalid_cost
    ImportIssueCode.UNKNOWN_SERVICE_KIND -> R.string.import_issue_unknown_service_kind
    ImportIssueCode.UNKNOWN_ASSET -> R.string.import_issue_unknown_asset
    ImportIssueCode.UNSAFE_PHOTO_REF -> R.string.import_issue_unsafe_photo_ref
    ImportIssueCode.PASTED_LINE_PARSE_ERROR -> R.string.import_issue_pasted_line_parse_error
}

internal fun archiveIssueLabelRes(code: ArchiveIssueCode): Int = when (code) {
    ArchiveIssueCode.EMPTY_INPUT -> R.string.archive_issue_empty_input
    ArchiveIssueCode.INVALID_ZIP -> R.string.archive_issue_invalid_zip
    ArchiveIssueCode.MISSING_LEDGER -> R.string.archive_issue_missing_ledger
    ArchiveIssueCode.LEDGER_INVALID -> R.string.archive_issue_ledger_invalid
    ArchiveIssueCode.FUTURE_VERSION -> R.string.archive_issue_future_version
    ArchiveIssueCode.LEDGER_TOO_LARGE -> R.string.archive_issue_ledger_too_large
    ArchiveIssueCode.UNSAFE_ENTRY_NAME -> R.string.archive_issue_unsafe_entry_name
    ArchiveIssueCode.DUPLICATE_ENTRY -> R.string.archive_issue_duplicate_entry
    ArchiveIssueCode.ENTRY_TOO_LARGE -> R.string.archive_issue_entry_too_large
    ArchiveIssueCode.ARCHIVE_TOO_LARGE -> R.string.archive_issue_archive_too_large
    ArchiveIssueCode.TOO_MANY_ENTRIES -> R.string.archive_issue_too_many_entries
    ArchiveIssueCode.UNSUPPORTED_ENTRY -> R.string.archive_issue_unsupported_entry
    ArchiveIssueCode.PHOTO_MISSING -> R.string.archive_issue_photo_missing
    ArchiveIssueCode.PHOTO_TOO_LARGE -> R.string.archive_issue_photo_too_large
    ArchiveIssueCode.UNREFERENCED_PHOTO -> R.string.archive_issue_unreferenced_photo
    ArchiveIssueCode.UNSAFE_PHOTO_REF -> R.string.archive_issue_unsafe_photo_ref
    ArchiveIssueCode.LEGACY_JSON -> R.string.archive_issue_legacy_json
}
