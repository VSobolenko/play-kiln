package com.gexetr.barstock.ui.plan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.ui.common.ShareIntents
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.UnplacedReason
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.BarDiagram
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.GroupHeader
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.SectionStrip
import com.gexetr.barstock.ui.common.ShopAction
import com.gexetr.barstock.ui.common.SolverBadge
import com.gexetr.barstock.ui.common.StageFlow
import com.gexetr.barstock.ui.common.StatusPill
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatMoney
import com.gexetr.barstock.ui.common.noteText
import com.gexetr.barstock.ui.common.solverStatusLabel
import com.gexetr.barstock.ui.common.unplacedReasonLabel
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@Composable
fun PlanRoute(
    container: AppContainer,
    jobId: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val vm: PlanViewModel = viewModel(
        key = "plan-$jobId",
        factory = viewModelFactory { PlanViewModel(container, jobId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    PlanScreen(
        state = state,
        onBack = onBack,
        onNext = onNext,
        onCalculate = vm::calculate,
        onDismissNote = vm::dismissNote,
        // The two handoff actions receive the live context and nothing else: the view model owns the
        // render, the write and the outcome, and the screen owns only the picker and the share sheet.
        onDocumentName = { vm.planDocumentName(context) },
        onSavePdf = { uri -> vm.savePlanPdf(context, uri) },
        onShareText = { vm.sharePlanText(context) },
        onDismissExportResult = vm::dismissExportResult,
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PlanScreen(
    state: PlanUiState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onCalculate: () -> Unit,
    onDismissNote: () -> Unit,
    onDocumentName: () -> String,
    onSavePdf: (Uri) -> Unit,
    onShareText: () -> Unit,
    onDismissExportResult: () -> Unit,
) {
    // `CreateDocument` and not a path: the operator picks the folder, the app gets a `content://`
    // write target, and no storage permission is asked for. Same contract the report screen uses,
    // with the MIME type read from `ShareIntents` so the plan's PDF is declared in one place.
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ShareIntents.MIME_PDF),
    ) { uri ->
        // A cancelled picker is not a failure: nothing was attempted, so nothing is reported.
        if (uri != null) onSavePdf(uri)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.plan_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SectionStrip(stages = StageFlow, currentIndex = 3)
            if (state.loading) {
                LoadingLine(text = stringResource(R.string.plan_title))
                return@Column
            }
            LazyColumn(
                // `weight(1f)`, not `fillMaxSize()`: the action row (Recalculate / ticket) is a
                // sibling in this Column, and `fillMaxSize` pushed it off-screen on the A40.
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = Dimens.Gutter,
                    end = Dimens.Gutter,
                    top = Dimens.XS,
                    bottom = Dimens.XXXL,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.M),
            ) {
                state.note?.let { note ->
                    item {
                        Banner(
                            text = noteText(note),
                            tone = if (note.isError) BannerTone.ERROR else BannerTone.NEUTRAL,
                            actionLabel = stringResource(R.string.action_close),
                            onAction = onDismissNote,
                        )
                    }
                }
                state.exportResult?.let { result ->
                    item {
                        Banner(
                            text = exportResultText(result),
                            tone = if (result is PlanExportResult.PdfSaved) {
                                BannerTone.NEUTRAL
                            } else {
                                BannerTone.ERROR
                            },
                            actionLabel = stringResource(R.string.action_close),
                            onAction = onDismissExportResult,
                        )
                    }
                }
                if (state.stale) {
                    item {
                        Banner(
                            text = stringResource(R.string.plan_stale_body),
                            tone = BannerTone.WARNING,
                            actionLabel = stringResource(R.string.plan_recalculate),
                            onAction = onCalculate,
                        )
                    }
                }
                state.failure?.let { failure ->
                    item {
                        Banner(
                            text = buildString {
                                append(failure.rule)
                                failure.barSequence?.let { append(" · bar $it") }
                                failure.term?.let { append(" · $it") }
                                failure.detail?.let { append(" — $it") }
                            },
                            tone = BannerTone.ERROR,
                        )
                    }
                }
                if (state.running) {
                    item {
                        SectionPanel(title = stringResource(R.string.plan_calculate)) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = state.progress?.let {
                                    stringResource(
                                        R.string.plan_parts_placed,
                                    ) + " ${it.placedInstances}/${it.totalInstances} · ${it.examinedNodes} nodes"
                                } ?: stringResource(R.string.plan_title),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (!state.hasPlan) {
                    item {
                        EmptyState(
                            title = stringResource(R.string.plan_empty_title),
                            body = stringResource(R.string.plan_empty_body),
                            actionLabel = stringResource(R.string.plan_calculate),
                            onAction = onCalculate,
                        )
                    }
                } else {
                    state.totals?.let { totals ->
                        item {
                            SectionPanel(title = stringResource(R.string.plan_title)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.S),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    state.revision?.revision?.let { revision ->
                                        SolverBadge(revision.solverStatus)
                                    }
                                    state.yieldPercent?.let { percent ->
                                        StatusPill(
                                            text = stringResource(R.string.plan_utilization) + " $percent%",
                                            emphasis = true,
                                        )
                                    }
                                }
                                ReadingRow(
                                    stringResource(R.string.plan_bars_used),
                                    "${totals.existingBarCount + totals.purchaseBarCount}",
                                    emphasise = true,
                                )
                                ReadingRow(
                                    stringResource(R.string.plan_parts_placed),
                                    "${totals.placedInstances}/${totals.requestedInstances}",
                                )
                                ReadingRow(
                                    stringResource(R.string.plan_waste),
                                    formatLength(totals.predictedScrapNm, state.unit, state.precision),
                                )
                                ReadingRow(
                                    stringResource(R.string.plan_offcut_value),
                                    formatLength(totals.predictedReusableNm, state.unit, state.precision),
                                )
                                if (totals.purchaseBarCount > 0) {
                                    ReadingRow(
                                        stringResource(R.string.plan_bar_source_requested),
                                        totals.purchaseCostCents?.let { formatMoney(it) }
                                            ?: stringResource(R.string.cost_missing),
                                    )
                                }
                                if (totals.unplacedInstances > 0) {
                                    ReadingRow(
                                        stringResource(R.string.plan_unplaced_title),
                                        totals.unplacedInstances.toString(),
                                    )
                                }
                            }
                        }
                        item {
                            SectionPanel(title = stringResource(R.string.plan_assumptions)) {
                                ReadingRow(
                                    stringResource(R.string.stock_kerf_label),
                                    formatLength(Nm(state.revision?.revision?.kerfNm ?: 0L), state.unit, state.precision),
                                )
                                ReadingRow(
                                    stringResource(R.string.stock_trim_label),
                                    formatLength(Nm(state.revision?.revision?.trimStartNm ?: 0L), state.unit, state.precision) +
                                        " / " +
                                        formatLength(Nm(state.revision?.revision?.trimEndNm ?: 0L), state.unit, state.precision),
                                )
                                ReadingRow(
                                    stringResource(R.string.stock_threshold_label),
                                    formatLength(state.minReusableNm, state.unit, state.precision),
                                )
                                ReadingRow(
                                    stringResource(R.string.plan_title),
                                    stringResource(
                                        R.string.plan_assumption_stock,
                                        totals.existingBarCount,
                                        totals.purchaseBarCount,
                                        totals.predictedReusableCount,
                                    ),
                                )
                            }
                        }
                    }

                    item {
                        SectionPanel(title = stringResource(R.string.plan_export_title)) {
                            Text(
                                text = stringResource(R.string.plan_export_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (state.unplacedRowsMissing) {
                                Text(
                                    text = stringResource(
                                        R.string.plan_export_unplaced_not_stored,
                                        state.totals?.unplacedInstances ?: 0,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            // Stacked and full width, not side by side: `Share as text` is six
                            // characters longer in Russian than in English, and a two-button row
                            // that fits here would wrap the longest locale onto two lines.
                            ShopAction(
                                label = stringResource(R.string.plan_share_pdf),
                                onClick = { pdfLauncher.launch(onDocumentName()) },
                                enabled = !state.running && !state.exporting,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedButton(
                                onClick = onShareText,
                                enabled = !state.running && !state.exporting,
                                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.ShopTarget),
                            ) {
                                Text(stringResource(R.string.plan_share_text))
                            }
                            if (state.exporting) {
                                Text(
                                    text = stringResource(R.string.plan_export_working),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item { GroupHeader(text = stringResource(R.string.plan_bars_used), count = state.bars.size) }
                    items(state.bars, key = { it.sequence }) { bar ->
                        PlanBarCard(bar = bar, unit = state.unit, precision = state.precision)
                    }

                    if (state.unplaced.isNotEmpty()) {
                        item {
                            GroupHeader(
                                text = stringResource(R.string.plan_unplaced_title),
                                count = state.unplaced.sumOf { it.unplacedQuantity },
                            )
                        }
                        items(state.unplaced, key = { it.partId }) { part ->
                            UnplacedRow(part = part, unit = state.unit, precision = state.precision)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Gutter, vertical = Dimens.M),
                horizontalArrangement = Arrangement.spacedBy(Dimens.M),
            ) {
                OutlinedButton(
                    onClick = onCalculate,
                    enabled = !state.running,
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.ShopTarget),
                ) {
                    Text(stringResource(if (state.hasPlan) R.string.plan_recalculate else R.string.plan_calculate))
                }
                ShopAction(
                    label = stringResource(R.string.job_step_ticket),
                    onClick = onNext,
                    enabled = state.hasPlan && !state.running,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
}

@Composable
private fun PlanBarCard(
    bar: PlanBarUi,
    unit: com.gexetr.barstock.domain.measure.LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow,
                RoundedCornerShape(Dimens.PanelCorner),
            )
            .padding(Dimens.M),
        verticalArrangement = Arrangement.spacedBy(Dimens.XS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.plan_bar, bar.sequence),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            StatusPill(text = sourceLabel(bar.sourceKind))
        }
        BarDiagram(
            lengthNm = bar.lengthNm,
            trimStartNm = bar.trimStartNm,
            trimEndNm = bar.trimEndNm,
            kerfNm = bar.kerfNm,
            parts = bar.parts.map { it.label to it.lengthNm },
            remainderNm = bar.remainderNm,
            modifier = Modifier.padding(vertical = Dimens.XS),
        )
        Text(
            text = "${formatLength(bar.lengthNm, unit, precision)} · ${bar.parts.size} " +
                stringResource(R.string.job_step_parts).lowercase(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (bar.remainderNm.isPositive) {
            Text(
                text = stringResource(
                    R.string.plan_bar_remainder_kept,
                    formatLength(bar.remainderNm, unit, precision),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UnplacedRow(
    part: com.gexetr.barstock.domain.planning.UnplacedPart,
    unit: com.gexetr.barstock.domain.measure.LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.errorContainer,
                RoundedCornerShape(Dimens.PanelCorner),
            )
            .padding(Dimens.M),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "${part.label} × ${part.unplacedQuantity}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
            text = formatLength(part.requestedNm, unit, precision),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
            text = unplacedReasonText(part.reason),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        part.blockingReservationNote?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun unplacedReasonText(reason: UnplacedReason): String = when (reason) {
    UnplacedReason.NO_COMPATIBLE_STOCK -> stringResource(R.string.plan_unplaced_reason_no_stock)
    UnplacedReason.EXCEEDS_ALL_STOCK_LENGTHS -> stringResource(R.string.plan_unplaced_reason_too_long)
    UnplacedReason.INSUFFICIENT_STOCK_QUANTITY -> stringResource(R.string.plan_unplaced_reason_short, "")
    UnplacedReason.EXCEEDS_JOB_LIMIT -> stringResource(R.string.plan_unplaced_reason_limit)
}

@Composable
private fun sourceLabel(kind: SourceKind): String = when (kind) {
    SourceKind.BATCH_BAR -> stringResource(R.string.plan_bar_source_owned)
    SourceKind.PURCHASE_OPTION -> stringResource(R.string.plan_bar_source_requested)
    SourceKind.STOCK_OFFCUT -> stringResource(R.string.plan_bar_source_offcut)
}

/**
 * One handoff outcome as one sentence.
 *
 * The wording lives here and not in the view model because the view model hands back a *result*, and
 * a `String` built there would be frozen in the locale the export happened in. The integrity refusal
 * names the field and both numbers, so the operator can see what disagreed instead of being told the
 * plan is broken (`specs/reports-and-backup` — DEC-report-04).
 */
@Composable
private fun exportResultText(result: PlanExportResult): String = when (result) {
    PlanExportResult.PdfSaved -> stringResource(R.string.plan_export_pdf_saved)
    PlanExportResult.PdfFailed -> stringResource(R.string.plan_export_pdf_failed)
    PlanExportResult.PlanUnreadable -> stringResource(R.string.plan_export_plan_unreadable)
    PlanExportResult.ShareUnavailable -> stringResource(R.string.plan_export_share_unavailable)
    is PlanExportResult.Integrity -> stringResource(
        R.string.plan_export_integrity_mismatch,
        result.field,
        result.first,
        result.second,
    )
}
