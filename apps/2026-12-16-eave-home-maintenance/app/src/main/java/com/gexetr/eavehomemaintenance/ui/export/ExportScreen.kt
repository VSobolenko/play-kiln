package com.gexetr.eavehomemaintenance.ui.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.ImportResult
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.components.EaveCardShape
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.PillTone
import com.gexetr.eavehomemaintenance.ui.components.StatTile
import java.io.File
import kotlinx.coroutines.launch

/**
 * Export, import and backup route. `isUnlocked` decides whether PDF/CSV export is available; import
 * and JSON backup/restore stay available without the unlock so records can always move.
 */
@Composable
fun ExportRoute(
    onBack: () -> Unit,
    isUnlocked: Boolean,
    onOpenUnlock: () -> Unit,
    modifier: Modifier = Modifier,
    entitlement: () -> Boolean = { isUnlocked },
    viewModel: ExportViewModel = viewModel(
        factory = ExportViewModel.factory(
            context = LocalContext.current,
            ledger = LocalAppContainer.current.ledger,
            reminders = LocalAppContainer.current.reminders,
            pdf = LocalAppContainer.current.pdfExport,
            photos = LocalAppContainer.current.photos,
            isEntitled = entitlement,
        ),
    ),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val ledger by viewModel.ledger.collectAsStateWithLifecycle()
    val working by viewModel.working.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val pendingImport by viewModel.pendingImport.collectAsStateWithLifecycle()
    val nothingImported by viewModel.nothingImported.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val restoreFailure by viewModel.restoreFailure.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pasteDialogOpen by rememberSaveable { mutableStateOf(false) }
    var pasteText by rememberSaveable { mutableStateOf("") }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) viewModel.savePdf(uri)
    }
    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.saveCsv(uri)
    }
    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) viewModel.saveBackup(uri)
    }
    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.readImportCsv(uri)
    }
    val openRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.readRestore(uri)
    }

    LaunchedEffect(event) {
        val current = event ?: return@LaunchedEffect
        val message = when (current) {
            ExportEvent.PdfSaved -> resources.getString(R.string.export_save_pdf_done)
            ExportEvent.CsvSaved -> resources.getString(R.string.export_save_csv_done)
            is ExportEvent.BackupSaved -> resources.getString(
                R.string.export_backup_saved_with_photos,
                current.photos,
            )
            is ExportEvent.BackupRestored -> resources.getString(
                R.string.export_backup_restored_with_counts,
                current.assets,
                current.entries,
                current.photos,
            )
            ExportEvent.ErrorRead -> resources.getString(R.string.export_error_read)
            ExportEvent.ErrorWrite -> resources.getString(R.string.export_error_write)
            ExportEvent.ErrorShare -> resources.getString(R.string.export_error_share)
            ExportEvent.ExportDenied -> resources.getString(R.string.export_error_locked)
            is ExportEvent.Imported -> if (current.skipped > 0) {
                resources.getString(
                    R.string.export_import_done_skipped,
                    current.assets,
                    current.entries,
                    current.skipped,
                )
            } else {
                resources.getString(R.string.export_import_done, current.assets, current.entries)
            }
        }
        snackbarHostState.showSnackbar(message)
        viewModel.clearEvent()
    }

    val sharePdf: () -> Unit = {
        scope.launch {
            val file = viewModel.pdfForShare() ?: return@launch
            val title = resources.getString(R.string.export_share_chooser_pdf)
            if (!shareFile(context, file, "application/pdf", title)) {
                viewModel.reportShareError()
            }
        }
    }
    val shareCsv: () -> Unit = {
        scope.launch {
            val file = viewModel.csvForShare() ?: return@launch
            val title = resources.getString(R.string.export_share_chooser_csv)
            if (!shareFile(context, file, "text/csv", title)) {
                viewModel.reportShareError()
            }
        }
    }

    ExportScreenContent(
        isUnlocked = isUnlocked,
        working = working,
        assetsCount = ledger.assets.size,
        entriesCount = ledger.entries.size,
        remindersCount = ledger.assets.sumOf { asset -> asset.intervals.size },
        onBack = onBack,
        onOpenUnlock = onOpenUnlock,
        onSavePdf = { savePdfLauncher.launch(ExportViewModel.SHARE_PDF_NAME) },
        onSharePdf = sharePdf,
        onSaveCsv = { saveCsvLauncher.launch(ExportViewModel.SHARE_CSV_NAME) },
        onShareCsv = shareCsv,
        onImportCsv = {
            openCsvLauncher.launch(
                arrayOf(
                    "text/*",
                    "text/csv",
                    "text/comma-separated-values",
                    "text/plain",
                    "application/csv",
                    "application/vnd.ms-excel",
                ),
            )
        },
        onOpenPaste = { pasteDialogOpen = true },
        onSaveBackup = { saveBackupLauncher.launch(ExportViewModel.BACKUP_FILE_NAME) },
        onRestoreBackup = {
            openRestoreLauncher.launch(
                arrayOf(
                    "application/zip",
                    "application/octet-stream",
                    "application/json",
                    "text/json",
                    "text/plain",
                    "*/*",
                ),
            )
        },
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )

    if (pasteDialogOpen) {
        PasteDialog(
            text = pasteText,
            onTextChange = { pasteText = it },
            onConfirm = {
                pasteDialogOpen = false
                val submitted = pasteText
                pasteText = ""
                viewModel.parsePastedText(submitted)
            },
            onDismiss = { pasteDialogOpen = false },
        )
    }

    pendingImport?.let { result ->
        ImportConfirmDialog(
            result = result,
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::dismissImport,
        )
    }

    nothingImported?.let { result ->
        NothingImportedDialog(
            result = result,
            onDismiss = viewModel::dismissNothingImported,
        )
    }

    pendingRestore?.let { incoming ->
        RestoreConfirmDialog(
            incoming = incoming,
            isUnlocked = isUnlocked,
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::dismissRestore,
        )
    }

    restoreFailure?.let { issues ->
        RestoreFailureDialog(
            issues = issues,
            onDismiss = viewModel::dismissRestoreFailure,
        )
    }
}

@Composable
private fun ExportScreenContent(
    isUnlocked: Boolean,
    working: Boolean,
    assetsCount: Int,
    entriesCount: Int,
    remindersCount: Int,
    onBack: () -> Unit,
    onOpenUnlock: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onSaveCsv: () -> Unit,
    onShareCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onOpenPaste: () -> Unit,
    onSaveBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            EaveTopBar(
                title = stringResource(R.string.export_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.export_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                StatTile(
                    value = assetsCount.toString(),
                    label = stringResource(R.string.export_stat_assets),
                    tone = PillTone.ACCENT,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = entriesCount.toString(),
                    label = stringResource(R.string.export_stat_entries),
                    tone = PillTone.OK,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = remindersCount.toString(),
                    label = stringResource(R.string.export_stat_reminders),
                    tone = PillTone.NEUTRAL,
                    modifier = Modifier.weight(1f),
                )
            }

            if (working) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = stringResource(R.string.export_working),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isUnlocked) {
                SectionHeader(title = stringResource(R.string.export_section_share))
                DocumentCard(
                    iconRes = R.drawable.ic_export,
                    title = stringResource(R.string.export_pdf_title),
                    summary = stringResource(R.string.export_pdf_summary),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSavePdf,
                            enabled = !working,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = EaveCardShape,
                        ) {
                            Text(text = stringResource(R.string.export_pdf_save))
                        }
                        Button(
                            onClick = onSharePdf,
                            enabled = !working,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = EaveCardShape,
                        ) {
                            Text(text = stringResource(R.string.export_pdf_share))
                        }
                    }
                }
                DocumentCard(
                    iconRes = R.drawable.ic_history,
                    title = stringResource(R.string.export_csv_title),
                    summary = stringResource(R.string.export_csv_summary),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSaveCsv,
                            enabled = !working,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = EaveCardShape,
                        ) {
                            Text(text = stringResource(R.string.export_csv_save))
                        }
                        Button(
                            onClick = onShareCsv,
                            enabled = !working,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = EaveCardShape,
                        ) {
                            Text(text = stringResource(R.string.export_csv_share))
                        }
                    }
                }
            } else {
                LockedExportPanel(onOpenUnlock = onOpenUnlock)
            }

            SectionHeader(title = stringResource(R.string.export_section_import))
            DocumentCard(
                iconRes = R.drawable.ic_import,
                title = stringResource(R.string.export_import_csv_title),
                summary = stringResource(R.string.export_import_csv_summary),
            ) {
                Button(
                    onClick = onImportCsv,
                    enabled = !working,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = EaveCardShape,
                ) {
                    Text(text = stringResource(R.string.export_import_csv_action))
                }
            }
            DocumentCard(
                iconRes = R.drawable.ic_edit,
                title = stringResource(R.string.export_import_paste_title),
                summary = stringResource(R.string.export_import_paste_summary),
            ) {
                Button(
                    onClick = onOpenPaste,
                    enabled = !working,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = EaveCardShape,
                ) {
                    Text(text = stringResource(R.string.export_import_paste_action))
                }
            }

            SectionHeader(title = stringResource(R.string.export_section_backup))
            DocumentCard(
                iconRes = R.drawable.ic_share,
                title = stringResource(R.string.export_backup_title),
                summary = stringResource(R.string.export_backup_summary),
            ) {
                Button(
                    onClick = onSaveBackup,
                    enabled = !working,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = EaveCardShape,
                ) {
                    Text(text = stringResource(R.string.export_backup_action))
                }
            }
            DocumentCard(
                iconRes = R.drawable.ic_import,
                title = stringResource(R.string.export_restore_title),
                summary = stringResource(R.string.export_restore_summary),
            ) {
                Button(
                    onClick = onRestoreBackup,
                    enabled = !working,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = EaveCardShape,
                ) {
                    Text(text = stringResource(R.string.export_restore_action))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun LockedExportPanel(onOpenUnlock: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(20.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.export_locked_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = stringResource(R.string.export_locked_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = onOpenUnlock,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = EaveCardShape,
            ) {
                Text(text = stringResource(R.string.export_locked_action))
            }
        }
    }
}

@Composable
private fun DocumentCard(
    iconRes: Int,
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(20.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            actions()
        }
    }
}

@Composable
private fun PasteDialog(
    text: String,
    onTextChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.export_paste_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.export_paste_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    label = { Text(text = stringResource(R.string.export_paste_field_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    minLines = 4,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = text.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.export_paste_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ImportIssuesList(issues: List<com.gexetr.eavehomemaintenance.domain.ImportIssue>) {
    if (issues.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.export_import_skipped_header),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        for (issue in issues) {
            Text(
                text = "\u2022 " + importIssueText(issue),
                style = MaterialTheme.typography.bodySmall,
                color = if (issue.severity == com.gexetr.eavehomemaintenance.domain.ImportIssueSeverity.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun ArchiveIssuesList(issues: List<com.gexetr.eavehomemaintenance.data.ArchiveIssue>) {
    if (issues.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.export_restore_issues_header),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        for (issue in issues) {
            Text(
                text = "\u2022 " + archiveIssueText(issue),
                style = MaterialTheme.typography.bodySmall,
                color = if (issue.severity == com.gexetr.eavehomemaintenance.data.ArchiveIssueSeverity.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun ImportConfirmDialog(
    result: ImportResult,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.export_import_confirm_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (result.skipped > 0) {
                        stringResource(
                            R.string.export_import_confirm_summary,
                            result.assets.size,
                            result.entries.size,
                            result.skipped,
                        )
                    } else {
                        stringResource(
                            R.string.export_import_confirm_summary_clean,
                            result.assets.size,
                            result.entries.size,
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.export_import_confirm_mode_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ImportIssuesList(issues = result.issues)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.export_import_action))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun NothingImportedDialog(
    result: ImportResult,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.export_import_nothing_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.export_import_nothing_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                ImportIssuesList(issues = result.issues)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.export_close_action))
            }
        },
    )
}

@Composable
private fun RestoreConfirmDialog(
    incoming: PendingRestore,
    isUnlocked: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ledger = incoming.ledger
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.export_restore_confirm_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.export_restore_confirm_body,
                        ledger.homes.size,
                        ledger.assets.size,
                        ledger.entries.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (incoming.photoCount > 0) {
                    Text(
                        text = stringResource(R.string.export_restore_photos_count, incoming.photoCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.export_restore_merge_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        if (isUnlocked) {
                            R.string.export_restore_reminders_note
                        } else {
                            R.string.export_restore_reminders_locked_note
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.export_restore_entitlement_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ArchiveIssuesList(issues = incoming.issues)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.export_restore_confirm_action))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun RestoreFailureDialog(
    issues: List<com.gexetr.eavehomemaintenance.data.ArchiveIssue>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.export_restore_failed_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.export_restore_failed_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                ArchiveIssuesList(issues = issues)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.export_close_action))
            }
        },
    )
}

/**
 * Hands an exported file to another app through the slot's non-exported [FileProvider].
 * Read access is granted per intent and per clip; no storage permission is involved.
 */
private fun shareFile(
    context: Context,
    file: File,
    mimeType: String,
    chooserTitle: String,
): Boolean {
    return try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, chooserTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        true
    } catch (_: Exception) {
        false
    }
}
