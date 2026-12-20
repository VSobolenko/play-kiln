package com.gexetr.barstock.ui.parts

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.records.MaterialSpecRecord
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.ChoiceDialog
import com.gexetr.barstock.ui.common.ConfirmDialog
import com.gexetr.barstock.ui.common.DecimalField
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.LengthField
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ProSheet
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.TextEntry
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatLengthShort
import com.gexetr.barstock.ui.common.noteText
import com.gexetr.barstock.ui.common.purchaseNoteText
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The MIME types the picker offers for a parts list.
 *
 * Spreadsheets and text editors disagree about the CSV type — `text/comma-separated-values` is the
 * registered name, `text/csv` the common one, `application/csv` what some exporters declare, and a
 * few file managers report nothing more specific than the wildcard text type — so all four are
 * offered rather than leaving a file the user can see but not select.
 */
private val CsvMimeTypes = arrayOf(
    "text/*",
    "text/comma-separated-values",
    "text/csv",
    "application/csv",
)

@Composable
fun PartsRoute(
    container: AppContainer,
    jobId: String,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onOpenMaterials: () -> Unit,
) {
    val vm: PartsViewModel = viewModel(
        key = "parts-$jobId",
        factory = viewModelFactory { PartsViewModel(container, jobId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val proPrice by container.proPurchase.price.collectAsStateWithLifecycle()
    val proPurchasing by container.proPurchase.purchasing.collectAsStateWithLifecycle()
    val proNote by container.proPurchase.note.collectAsStateWithLifecycle()

    PartsScreen(
        state = state,
        proPrice = proPrice,
        proPurchasing = proPurchasing,
        proNote = purchaseNoteText(proNote),
        onBack = onBack,
        onContinue = onContinue,
        onOpenMaterials = onOpenMaterials,
        onSave = vm::save,
        onDelete = vm::delete,
        onMove = vm::move,
        onPaste = vm::importRows,
        onCsvFile = vm::onCsvFile,
        onDismissNote = vm::dismissNote,
        onDismissPaste = vm::dismissImport,
        onRequestCsvImport = vm::requestCsvImport,
        onDismissCsvPreview = vm::dismissCsvPreview,
        onConfirmCsvImport = vm::commitCsvImport,
        onDismissImportProblem = vm::dismissImportProblem,
        onDismissImportCommit = vm::dismissImportCommit,
        onDismissBulkReport = vm::dismissBulkReport,
        onStartSelection = vm::startSelection,
        onEnterSelection = vm::enterSelection,
        onToggleSelection = vm::toggleSelection,
        onSelectAll = vm::selectAll,
        onClearSelection = vm::clearSelection,
        onBulkQuantity = vm::bulkQuantity,
        onBulkMaterial = vm::bulkMaterial,
        onBulkDelete = vm::bulkDelete,
        onBuyPro = container.proPurchase::buy,
        onRestorePro = container.proPurchase::restore,
        onDismissProSheet = {
            container.proPurchase.clearNote()
            vm.dismissProSheet()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartsScreen(
    state: PartsUiState,
    proPrice: String?,
    proPurchasing: Boolean,
    proNote: String?,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onOpenMaterials: () -> Unit,
    onSave: (String?, PartDraft, () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onMove: (String, Boolean) -> Unit,
    onPaste: (String) -> Unit,
    onCsvFile: (ByteArray?) -> Unit,
    onDismissNote: () -> Unit,
    onDismissPaste: () -> Unit,
    onRequestCsvImport: (onProceed: () -> Unit) -> Unit,
    onDismissCsvPreview: () -> Unit,
    onConfirmCsvImport: () -> Unit,
    onDismissImportProblem: () -> Unit,
    onDismissImportCommit: () -> Unit,
    onDismissBulkReport: () -> Unit,
    onStartSelection: () -> Unit,
    onEnterSelection: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onBulkQuantity: (Int) -> Unit,
    onBulkMaterial: (String) -> Unit,
    onBulkDelete: () -> Unit,
    onBuyPro: () -> Unit,
    onRestorePro: () -> Unit,
    onDismissProSheet: () -> Unit,
    io: CoroutineDispatcher = Dispatchers.IO,
) {
    var editorFor by remember { mutableStateOf<String?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PartRowUi?>(null) }
    var pasteOpen by remember { mutableStateOf(false) }
    var quantitySheetOpen by remember { mutableStateOf(false) }
    var materialSheetOpen by remember { mutableStateOf(false) }
    var bulkDeleteOpen by remember { mutableStateOf(false) }

    // The file is opened by the system picker and read off the main thread: a large export on a
    // slow card must not block the list while it is being read.
    val context = LocalContext.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pickedUri = uri
    }
    LaunchedEffect(pickedUri) {
        val uri = pickedUri ?: return@LaunchedEffect
        pickedUri = null
        val bytes = withContext(io) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
        }
        onCsvFile(bytes)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.selectionMode) {
                            stringResource(R.string.parts_bulk_selected_count, state.selectedCount)
                        } else {
                            stringResource(R.string.parts_title)
                        },
                    )
                },
                navigationIcon = {
                    TextButton(
                        // In selection mode the same control leaves the mode, so a tick is never
                        // stranded behind a screen transition the operator did not ask for.
                        onClick = { if (state.selectionMode) onClearSelection() else onBack() },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (state.selectionMode) {
                        if (!state.allSelected) {
                            TextButton(
                                onClick = onSelectAll,
                                modifier = Modifier.heightIn(min = Dimens.MinTarget),
                            ) {
                                Text(stringResource(R.string.parts_bulk_select_all))
                            }
                        }
                        TextButton(
                            onClick = onClearSelection,
                            modifier = Modifier.heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.action_done))
                        }
                    } else {
                        if (state.rows.isNotEmpty()) {
                            TextButton(
                                onClick = onStartSelection,
                                modifier = Modifier.heightIn(min = Dimens.MinTarget),
                            ) {
                                Text(stringResource(R.string.parts_bulk_select))
                            }
                        }
                        TextButton(
                            onClick = {
                                onRequestCsvImport { picker.launch(CsvMimeTypes) }
                            },
                            enabled = state.hasMaterials,
                            modifier = Modifier.heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.parts_import_action))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (state.loading) {
            LoadingLine(stringResource(R.string.label_loading), Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Dimens.Gutter,
                end = Dimens.Gutter,
                top = Dimens.S,
                bottom = Dimens.XXL,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.S),
        ) {
            item {
                Text(
                    text = stringResource(R.string.parts_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.note?.let { note ->
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = noteText(note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (note.isError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onDismissNote,
                            modifier = Modifier.heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.action_dismiss))
                        }
                    }
                }
            }

            state.importProblem?.let { problem ->
                item {
                    Banner(
                        text = importProblemText(problem),
                        actionLabel = stringResource(R.string.action_dismiss),
                        onAction = onDismissImportProblem,
                        tone = BannerTone.ERROR,
                    )
                }
            }

            state.importCommit?.let { commit ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.XS)) {
                        Banner(
                            text = if (commit.refused > 0) {
                                stringResource(
                                    R.string.parts_import_commit_partial,
                                    commit.appended,
                                    commit.total,
                                )
                            } else {
                                stringResource(R.string.parts_import_commit_done, commit.appended)
                            },
                            actionLabel = stringResource(R.string.action_dismiss),
                            onAction = onDismissImportCommit,
                            tone = if (commit.refused > 0) BannerTone.ERROR else BannerTone.NEUTRAL,
                        )
                        commit.firstRefusal?.let { refusal ->
                            Text(
                                text = stringResource(
                                    R.string.parts_import_commit_refused,
                                    refusal.label.orEmpty(),
                                    refusalReasonText(refusal.reason, refusal.detail),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            state.bulkReport?.let { report ->
                item {
                    Banner(
                        text = bulkReportText(report),
                        actionLabel = stringResource(R.string.action_dismiss),
                        onAction = onDismissBulkReport,
                        tone = if (report.failed > 0) BannerTone.ERROR else BannerTone.NEUTRAL,
                    )
                }
            }

            if (!state.hasMaterials) {
                item {
                    SectionPanel(title = stringResource(R.string.materials_specs)) {
                        Text(
                            text = stringResource(R.string.materials_empty_specs),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(R.string.materials_no_specs_first),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Button(
                            onClick = onOpenMaterials,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.materials_add_spec))
                        }
                    }
                }
            }

            if (state.selectionMode) {
                item {
                    SectionPanel(
                        title = stringResource(R.string.parts_bulk_actions_title),
                    ) {
                        Text(
                            text = stringResource(R.string.parts_bulk_hint_select),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { quantitySheetOpen = true },
                            enabled = state.selectedCount > 0,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.parts_bulk_set_quantity))
                        }
                        TextButton(
                            onClick = { materialSheetOpen = true },
                            enabled = state.selectedCount > 0 && state.hasMaterials,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.parts_bulk_set_material))
                        }
                        TextButton(
                            onClick = { bulkDeleteOpen = true },
                            enabled = state.selectedCount > 0,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(
                                text = stringResource(R.string.parts_bulk_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (state.rows.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.parts_empty_title),
                        body = stringResource(R.string.parts_empty_body),
                        actionLabel = stringResource(R.string.parts_add),
                        onAction = {
                            editorFor = null
                            editorOpen = true
                        },
                    )
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.parts_count, state.rows.size, state.pieces),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.parts_total_length,
                                formatLength(state.totalLengthNm, state.unit, state.precision),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.rows, key = { it.part.id }) { row ->
                    PartCard(
                        row = row,
                        unit = state.unit,
                        precision = state.precision,
                        selectionMode = state.selectionMode,
                        selected = row.part.id in state.selection,
                        onToggle = { onToggleSelection(row.part.id) },
                        onEnterSelection = { onEnterSelection(row.part.id) },
                        onEdit = {
                            editorFor = row.part.id
                            editorOpen = true
                        },
                        onDelete = { deleting = row },
                        onMove = { up -> onMove(row.part.id, up) },
                    )
                }
            }

            if (!state.selectionMode) {
                item {
                    Button(
                        onClick = {
                            editorFor = null
                            editorOpen = true
                        },
                        enabled = state.hasMaterials,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.parts_add))
                    }
                }

                item {
                    TextButton(
                        onClick = { pasteOpen = true },
                        enabled = state.hasMaterials,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.parts_bulk_title))
                    }
                }

                if (state.rows.isNotEmpty()) {
                    item {
                        Button(
                            onClick = onContinue,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.job_next_step, stringResource(R.string.job_step_stock)))
                        }
                    }
                }
            }
        }
    }

    val editing = state.rows.firstOrNull { it.part.id == editorFor }
    if (editorOpen) {
        PartEditorDialog(
            row = editing,
            state = state,
            onOpenMaterials = onOpenMaterials,
            onDismiss = {
                editorOpen = false
                editorFor = null
            },
            onSave = { draft ->
                onSave(editing?.part?.id, draft) {
                    editorOpen = false
                    editorFor = null
                }
            },
        )
    }

    deleting?.let { row ->
        ConfirmDialog(
            title = stringResource(R.string.parts_delete_title),
            body = stringResource(R.string.parts_delete_body, row.part.label),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                onDelete(row.part.id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }

    if (pasteOpen) {
        BulkImportDialog(
            unit = state.unit,
            onDismiss = { pasteOpen = false },
            onImport = { text ->
                onPaste(text)
                pasteOpen = false
            },
        )
    }

    if (quantitySheetOpen) {
        BulkQuantityDialog(
            count = state.selectedCount,
            onDismiss = { quantitySheetOpen = false },
            onConfirm = { quantity ->
                onBulkQuantity(quantity)
                quantitySheetOpen = false
            },
        )
    }

    if (materialSheetOpen) {
        ChoiceDialog(
            title = stringResource(R.string.parts_bulk_material_title, state.selectedCount),
            options = state.materials.map { material ->
                material.displayName to {
                    materialSheetOpen = false
                    onBulkMaterial(material.id)
                }
            },
            onDismiss = { materialSheetOpen = false },
        )
    }

    if (bulkDeleteOpen) {
        ConfirmDialog(
            title = stringResource(R.string.parts_bulk_delete_title, state.selectedCount),
            body = stringResource(R.string.parts_bulk_delete_body),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                bulkDeleteOpen = false
                onBulkDelete()
            },
            onDismiss = { bulkDeleteOpen = false },
        )
    }

    state.importReport?.let { report ->
        AlertDialog(
            onDismissRequest = onDismissPaste,
            title = { Text(stringResource(R.string.parts_bulk_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.XS)) {
                    Text(stringResource(R.string.parts_import_report, report.imported, report.skipped))
                    report.skippedLines.forEach { line ->
                        Text(
                            text = stringResource(R.string.parts_import_skipped_line, line, ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onDismissPaste,
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    state.importPreview?.let { preview ->
        PartImportSheet(
            preview = preview,
            unit = state.unit,
            precision = state.precision,
            onDismiss = onDismissCsvPreview,
            onConfirm = onConfirmCsvImport,
        )
    }

    val refusal = state.proRefusal
    if (refusal != null) {
        ProSheet(
            reason = refusal,
            priceText = proPrice,
            purchasing = proPurchasing,
            note = proNote,
            onBuy = onBuyPro,
            onRestore = onRestorePro,
            onDismiss = onDismissProSheet,
        )
    }
}

@Composable
private fun PartCard(
    row: PartRowUi,
    unit: LengthUnit,
    precision: DisplayPrecision,
    selectionMode: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    onEnterSelection: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMove: (Boolean) -> Unit,
) {
    val part = row.part
    val length = Nm(part.requestedNm)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                role = Role.Button,
                onClickLabel = stringResource(
                    if (selectionMode) R.string.parts_bulk_row_toggle else R.string.action_edit,
                ),
                onLongClickLabel = stringResource(R.string.parts_bulk_row_long_press),
                onClick = { if (selectionMode) onToggle() else onEdit() },
                onLongClick = { if (!selectionMode) onEnterSelection() },
            )
            .padding(vertical = Dimens.XS),
        verticalArrangement = Arrangement.spacedBy(Dimens.XS),
    ) {
        if (selectionMode) {
            // The tick and the words carry the state; the colour is only a second cue.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = selected, onCheckedChange = { onToggle() })
                Text(
                    text = stringResource(
                        if (selected) R.string.parts_bulk_row_selected else R.string.parts_bulk_row_not_selected,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = part.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = row.materialName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (part.priority != null) {
                    Text(
                        text = stringResource(R.string.parts_priority_high),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(
                        R.string.parts_row_qty,
                        formatLengthShort(length, unit, precision),
                        part.quantity,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(
                        R.string.parts_row_total,
                        formatLengthShort(Nm(part.requestedNm * part.quantity), unit, precision),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        part.note?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!selectionMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.XS),
            ) {
                if (!row.isFirst) {
                    TextButton(
                        onClick = { onMove(true) },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.parts_reorder_up))
                    }
                }
                if (!row.isLast) {
                    TextButton(
                        onClick = { onMove(false) },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.parts_reorder_down))
                    }
                }
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.action_edit))
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(
                        text = stringResource(R.string.action_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * The CSV preview: the mapping, every row that would be appended, every row that would not — and
 * nothing written until the confirm button.
 *
 * The list scrolls inside the sheet so a 500-row file cannot push the confirm button off a phone
 * screen; the button itself stays outside the scrolling area, at a 48 dp target.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartImportSheet(
    preview: PartImportPreview,
    unit: LengthUnit,
    precision: DisplayPrecision,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.XL)
                .padding(bottom = Dimens.XL),
            verticalArrangement = Arrangement.spacedBy(Dimens.M),
        ) {
            Text(
                text = stringResource(R.string.parts_import_preview_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.parts_import_preview_lead),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.S),
            ) {
                item { ImportColumnsPanel(preview) }

                if (preview.totals.rowsExceeded) {
                    item {
                        Banner(
                            text = stringResource(
                                R.string.parts_import_limit_rows,
                                preview.totals.rows,
                                preview.totals.rowLimit,
                            ),
                            tone = BannerTone.ERROR,
                        )
                    }
                }
                if (preview.totals.instancesExceeded) {
                    item {
                        Banner(
                            text = stringResource(
                                R.string.parts_import_limit_instances,
                                preview.totals.instances,
                                preview.totals.instanceLimit,
                            ),
                            tone = BannerTone.ERROR,
                        )
                    }
                }
                if (preview.totals.blocked) {
                    item {
                        Text(
                            text = stringResource(R.string.parts_import_blocked),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (preview.duplicateLabels.isNotEmpty()) {
                    item {
                        Banner(
                            text = stringResource(
                                R.string.parts_import_duplicate_labels,
                                preview.duplicateLabels.joinToString(", "),
                            ),
                            tone = BannerTone.WARNING,
                        )
                    }
                }
                if (preview.duplicateRows > 0) {
                    item {
                        Banner(
                            text = stringResource(R.string.parts_import_duplicate_rows, preview.duplicateRows),
                            tone = BannerTone.WARNING,
                        )
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.parts_import_rows_title, preview.rows.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (preview.rows.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.parts_import_rows_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                items(preview.rows) { row ->
                    PartImportRowLine(row = row, unit = unit, precision = precision)
                }

                if (preview.refusals.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.parts_import_refused_title, preview.refusals.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(preview.refusals) { refusal ->
                        PartImportRefusalLine(refusal)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = onConfirm,
                    enabled = preview.appendable,
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.parts_import_confirm, preview.rows.size))
                }
            }
        }
    }
}

@Composable
private fun ImportColumnsPanel(preview: PartImportPreview) {
    SectionPanel(title = stringResource(R.string.parts_import_columns_title)) {
        Text(
            text = stringResource(R.string.parts_import_columns_body),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.parts_import_columns_extra),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (preview.hasHeader) {
            if (preview.ignoredColumns.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.parts_import_header_ignored,
                        preview.ignoredColumns.joinToString(", "),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Text(
                text = stringResource(R.string.parts_import_no_header),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PartImportRowLine(row: PartImportRow, unit: LengthUnit, precision: DisplayPrecision) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = row.label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(
                R.string.parts_import_row_detail,
                row.materialName,
                formatLengthShort(row.lengthNm, unit, precision),
                row.quantity,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PartImportRefusalLine(refusal: PartImportRefusal) {
    val reason = refusalReasonText(refusal.reason, refusal.detail)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = refusal.line?.let { line ->
                stringResource(R.string.parts_import_refused_line, line, reason)
            } ?: stringResource(R.string.parts_import_refused_row, refusal.label.orEmpty(), reason),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        refusal.rawText?.takeIf { it.isNotBlank() }?.let { raw ->
            Text(
                text = stringResource(R.string.parts_import_refused_raw, raw),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun refusalReasonText(reason: PartImportRefusalReason, detail: String?): String = when (reason) {
    PartImportRefusalReason.EMPTY_FILE -> stringResource(R.string.parts_import_reason_empty_file)
    PartImportRefusalReason.HEADER_MISMATCH -> stringResource(R.string.parts_import_reason_header)
    PartImportRefusalReason.WRONG_COLUMN_COUNT -> stringResource(R.string.parts_import_reason_columns)
    PartImportRefusalReason.EMPTY_LABEL -> stringResource(R.string.parts_import_reason_label)
    PartImportRefusalReason.EMPTY_MATERIAL -> stringResource(R.string.parts_import_reason_material)
    PartImportRefusalReason.EMPTY_LENGTH -> stringResource(R.string.parts_import_reason_length)
    PartImportRefusalReason.UNPARSEABLE_LENGTH -> stringResource(R.string.parts_import_reason_length_format)
    PartImportRefusalReason.LENGTH_NOT_POSITIVE -> stringResource(R.string.parts_import_reason_length_zero)
    PartImportRefusalReason.LENGTH_EXCEEDS_MAX -> stringResource(R.string.parts_import_reason_length_long)
    PartImportRefusalReason.LENGTH_OUT_OF_RANGE -> stringResource(R.string.parts_import_reason_length_range)
    PartImportRefusalReason.INVALID_QUANTITY -> stringResource(R.string.parts_import_reason_quantity)
    PartImportRefusalReason.QUANTITY_OUT_OF_RANGE -> stringResource(R.string.parts_import_reason_quantity_range)
    PartImportRefusalReason.MATERIAL_UNKNOWN ->
        stringResource(R.string.parts_import_reason_material_unknown, detail.orEmpty())
    PartImportRefusalReason.MATERIAL_AMBIGUOUS ->
        stringResource(R.string.parts_import_reason_material_ambiguous, detail.orEmpty())
    PartImportRefusalReason.SAVE_REFUSED -> stringResource(R.string.parts_import_reason_save)
}

@Composable
private fun importProblemText(problem: PartImportProblem): String = when (problem) {
    PartImportProblem.FILE_UNREADABLE -> stringResource(R.string.parts_import_problem_unreadable)
    PartImportProblem.NOT_UTF8 -> stringResource(R.string.parts_import_problem_encoding)
    PartImportProblem.WRITE_FAILED -> stringResource(R.string.parts_import_problem_write)
}

@Composable
private fun bulkReportText(report: PartBulkReport): String = when (report.action) {
    PartBulkAction.QUANTITY ->
        stringResource(R.string.parts_bulk_result_quantity, report.applied, report.total)
    PartBulkAction.MATERIAL ->
        stringResource(R.string.parts_bulk_result_material, report.applied, report.total)
    PartBulkAction.DELETE ->
        stringResource(R.string.parts_bulk_result_delete, report.applied, report.total)
}

/** One quantity for the whole selection; the count in the title is the confirmation. */
@Composable
private fun BulkQuantityDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var quantityRaw by remember { mutableStateOf("1") }
    val quantity = quantityRaw.trim().toIntOrNull()
    val valid = quantity != null && quantity in 1..999
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.parts_bulk_quantity_title, count)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(
                    text = stringResource(R.string.parts_bulk_quantity_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                DecimalField(
                    label = stringResource(R.string.parts_qty_label),
                    raw = quantityRaw,
                    onRawChange = { quantityRaw = it.filter(Char::isDigit) },
                    error = if (valid) null else stringResource(R.string.parts_error_qty),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { quantity?.let(onConfirm) },
                enabled = valid,
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun PartEditorDialog(
    row: PartRowUi?,
    state: PartsUiState,
    onOpenMaterials: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (PartDraft) -> Unit,
) {
    val part = row?.part
    var label by remember(part?.id) { mutableStateOf(part?.label.orEmpty()) }
    val initialLengthRaw = part?.let {
        formatLengthShort(Nm(it.requestedNm), state.unit, state.precision)
            .filter { ch -> ch.isDigit() || ch == '.' || ch == ' ' || ch == '/' || ch == '-' }
    }.orEmpty()
    var lengthRaw by remember(part?.id) { mutableStateOf(initialLengthRaw) }
    var quantityRaw by remember(part?.id) { mutableStateOf(part?.quantity?.toString() ?: "1") }
    var cutFirst by remember(part?.id) { mutableStateOf(part?.priority != null) }
    var note by remember(part?.id) { mutableStateOf(part?.note.orEmpty()) }
    var materialId by remember(part?.id) {
        mutableStateOf(part?.materialSpecId ?: state.materials.firstOrNull()?.id)
    }
    var materialOpen by remember { mutableStateOf(false) }
    val material = state.materials.firstOrNull { it.id == materialId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (part == null) R.string.parts_add else R.string.parts_edit))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                TextEntry(
                    label = stringResource(R.string.parts_label_label),
                    value = label,
                    onValueChange = { label = it },
                    hint = stringResource(R.string.parts_label_hint),
                    error = if (state.issue == PartIssue.LABEL) {
                        stringResource(R.string.parts_error_label)
                    } else {
                        null
                    },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.parts_material_label),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = material?.displayName
                                ?: stringResource(R.string.parts_material_none),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    TextButton(
                        onClick = { materialOpen = true },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.action_edit))
                    }
                }
                if (state.issue == PartIssue.MATERIAL) {
                    Text(
                        text = stringResource(R.string.parts_error_material),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                LengthField(
                    label = stringResource(R.string.parts_length_label),
                    raw = lengthRaw,
                    onRawChange = { lengthRaw = it },
                    unit = state.unit,
                    precision = state.precision,
                    error = if (state.issue == PartIssue.LENGTH) {
                        stringResource(R.string.parts_error_length)
                    } else {
                        null
                    },
                )
                DecimalField(
                    label = stringResource(R.string.parts_qty_label),
                    raw = quantityRaw,
                    onRawChange = { quantityRaw = it.filter(Char::isDigit) },
                    error = if (state.issue == PartIssue.QUANTITY) {
                        stringResource(R.string.parts_error_qty)
                    } else {
                        null
                    },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.parts_priority_label),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(R.string.parts_priority_high_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = cutFirst, onCheckedChange = { cutFirst = it })
                }
                TextEntry(
                    label = stringResource(R.string.parts_notes_label),
                    value = note,
                    onValueChange = { note = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        PartDraft(
                            label = label,
                            materialSpecId = materialId,
                            lengthRaw = lengthRaw,
                            quantityRaw = quantityRaw,
                            cutFirst = cutFirst,
                            note = note,
                        ),
                    )
                },
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    if (materialOpen) {
        AlertDialog(
            onDismissRequest = { materialOpen = false },
            title = { Text(stringResource(R.string.parts_material_label)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.XS)) {
                    state.materials.forEach { candidate ->
                        TextButton(
                            onClick = {
                                materialId = candidate.id
                                materialOpen = false
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(
                                text = if (candidate.id == materialId) {
                                    "✓ ${candidate.displayName}"
                                } else {
                                    candidate.displayName
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        materialOpen = false
                        onOpenMaterials()
                    },
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.materials_add_spec))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { materialOpen = false },
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun BulkImportDialog(
    unit: LengthUnit,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.parts_bulk_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(
                    text = stringResource(R.string.parts_bulk_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                    minLines = 6,
                    placeholder = { Text(stringResource(R.string.parts_bulk_hint)) },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onImport(text) },
                enabled = text.isNotBlank(),
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.parts_bulk_import))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
