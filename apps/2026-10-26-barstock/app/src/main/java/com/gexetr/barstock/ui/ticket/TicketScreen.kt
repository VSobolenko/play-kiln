package com.gexetr.barstock.ui.ticket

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.ConfirmDialog
import com.gexetr.barstock.ui.common.GroupHeader
import com.gexetr.barstock.ui.common.LengthField
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ProSheet
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.ReasonDialog
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.SectionStrip
import com.gexetr.barstock.ui.common.ShopAction
import com.gexetr.barstock.ui.common.StageFlow
import com.gexetr.barstock.ui.common.StatusPill
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatLengthShort
import com.gexetr.barstock.ui.common.noteText
import com.gexetr.barstock.ui.common.purchaseNoteText
import com.gexetr.barstock.ui.common.stepStatusLabel
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@Composable
fun TicketRoute(
    container: AppContainer,
    jobId: String,
    onBack: () -> Unit,
    onOpenReconcile: () -> Unit,
    onOpenReport: () -> Unit,
    onFinished: () -> Unit,
    onAbandoned: () -> Unit,
) {
    val vm: TicketViewModel = viewModel(
        key = "ticket-$jobId",
        factory = viewModelFactory { TicketViewModel(container, jobId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val proPrice by container.proPurchase.price.collectAsStateWithLifecycle()
    val proPurchasing by container.proPurchase.purchasing.collectAsStateWithLifecycle()
    val proNote by container.proPurchase.note.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val shopMode by container.settingsStore.settings
        .map { it.largeTypeShopMode }
        .collectAsStateWithLifecycle(initialValue = false)
    TicketScreen(
        state = state,
        shopMode = shopMode,
        onShopMode = { enabled ->
            scope.launch { container.settingsStore.setLargeTypeShopMode(enabled) }
        },
        proPrice = proPrice,
        proPurchasing = proPurchasing,
        proNote = purchaseNoteText(proNote),
        onBack = onBack,
        onStart = vm::start,
        onDone = vm::recordDone,
        onSkip = vm::skip,
        onProblem = vm::markProblem,
        onFinish = { vm.finish(onFinished) },
        onAbandon = { vm.abandon(onAbandoned) },
        onOpenReconcile = onOpenReconcile,
        onOpenReport = onOpenReport,
        onDismissNote = vm::dismissNote,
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
private fun TicketScreen(
    state: TicketUiState,
    shopMode: Boolean,
    onShopMode: (Boolean) -> Unit,
    proPrice: String?,
    proPurchasing: Boolean,
    proNote: String?,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onDone: (stepId: String, actual: String?) -> Unit,
    onSkip: (String) -> Unit,
    onProblem: (String, String) -> Unit,
    onFinish: () -> Unit,
    onAbandon: () -> Unit,
    onOpenReconcile: () -> Unit,
    onOpenReport: () -> Unit,
    onDismissNote: () -> Unit,
    onBuyPro: () -> Unit,
    onRestorePro: () -> Unit,
    onDismissProSheet: () -> Unit,
) {
    var doneStep by remember { mutableStateOf<TicketStepUi?>(null) }
    var problemStep by remember { mutableStateOf<TicketStepUi?>(null) }
    var confirmAbandon by remember { mutableStateOf(false) }
    var confirmFinish by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ticket_title)) },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) { Text(stringResource(R.string.action_back)) }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SectionStrip(stages = StageFlow, currentIndex = 4)
            if (state.loading) {
                LoadingLine(text = stringResource(R.string.ticket_title))
                return@Column
            }
            val refusal = state.refusal
            if (refusal != null) {
                Banner(
                    text = ticketRefusalText(refusal),
                    tone = BannerTone.WARNING,
                    actionLabel = stringResource(R.string.action_close),
                    onAction = onDismissNote,
                )
            }
            state.note?.let { note ->
                Banner(
                    text = noteText(note),
                    tone = if (note.isError) BannerTone.ERROR else BannerTone.NEUTRAL,
                    actionLabel = stringResource(R.string.action_close),
                    onAction = onDismissNote,
                )
            }

            when {
                state.execution == null -> StartPanel(
                    jobTitle = state.jobTitle,
                    starting = state.starting,
                    proOwned = state.proOwned,
                    onStart = onStart,
                )
                state.isAwaitingReconcile -> FinishedPanel(
                    state = state,
                    onOpenReconcile = onOpenReconcile,
                )
                state.execution?.status == ExecutionStatus.RECONCILED -> ClosedPanel(
                    state = state,
                    onOpenReport = onOpenReport,
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = Dimens.Gutter,
                        end = Dimens.Gutter,
                        top = Dimens.XS,
                        bottom = Dimens.XXXL,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.M),
                ) {
                    item {
                        ProgressPanel(
                            state = state,
                            shopMode = shopMode,
                            onShopMode = onShopMode,
                        )
                    }
                    val current = state.current
                    if (current == null) {
                        item {
                            SectionPanel(title = stringResource(R.string.ticket_complete_title)) {
                                Text(
                                    text = stringResource(R.string.ticket_complete_body, state.completed, state.skipped, state.problems),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                ShopAction(
                                    label = stringResource(R.string.ticket_done),
                                    onClick = { confirmFinish = true },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        item {
                            CurrentCutPanel(
                                state = state,
                                step = current,
                                shopMode = shopMode,
                                onDone = { doneStep = current },
                                onSkip = { onSkip(current.step.id) },
                                onProblem = { problemStep = current },
                            )
                        }
                    }
                    if (!shopMode) {
                        item {
                            GroupHeader(
                                text = stringResource(R.string.ticket_all_bars),
                                count = state.total,
                            )
                        }
                        items(state.steps, key = { it.step.id }) { step ->
                            StepRow(step = step, unit = state.unit, precision = state.precision)
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                            if (state.stillToCut == 0 && !state.isClosed) {
                                ShopAction(
                                    label = stringResource(R.string.ticket_done),
                                    onClick = { confirmFinish = true },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            OutlinedButton(
                                onClick = { confirmAbandon = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                            ) { Text(stringResource(R.string.ticket_abandon)) }
                        }
                    }
                }
            }
        }
    }

    doneStep?.let { step ->
        DoneDialog(
            step = step,
            state = state,
            onConfirm = { actual ->
                onDone(step.step.id, actual)
                doneStep = null
            },
            onDismiss = { doneStep = null },
        )
    }
    problemStep?.let { step ->
        ReasonDialog(
            title = stringResource(R.string.ticket_problem),
            label = stringResource(R.string.ticket_problem_reason),
            hint = stringResource(R.string.ticket_notes_hint),
            confirmLabel = stringResource(R.string.ticket_problem_confirm),
            onConfirm = { text ->
                onProblem(step.step.id, text)
                problemStep = null
            },
            onDismiss = { problemStep = null },
        )
    }
    if (confirmFinish) {
        ConfirmDialog(
            title = stringResource(R.string.ticket_complete_title),
            body = stringResource(R.string.ticket_complete_body, state.completed, state.skipped, state.problems),
            confirmLabel = stringResource(R.string.ticket_complete_action),
            onConfirm = {
                confirmFinish = false
                onFinish()
            },
            onDismiss = { confirmFinish = false },
        )
    }
    if (confirmAbandon) {
        ConfirmDialog(
            title = stringResource(R.string.ticket_abandon_title),
            body = stringResource(R.string.ticket_abandon_body),
            confirmLabel = stringResource(R.string.ticket_abandon),
            destructive = true,
            onConfirm = {
                confirmAbandon = false
                onAbandon()
            },
            onDismiss = { confirmAbandon = false },
        )
    }

    val proRefusal = state.proRefusal
    if (proRefusal != null) {
        ProSheet(
            reason = proRefusal,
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
private fun ticketRefusalText(refusal: TicketRefusal): String = when (refusal) {
    TicketRefusal.PURCHASE_BARS -> stringResource(R.string.ticket_refusal_purchase)
    TicketRefusal.NOT_CURRENT -> stringResource(R.string.ticket_refusal_stale)
    TicketRefusal.NO_PLAN -> stringResource(R.string.ticket_refusal_no_plan)
    TicketRefusal.GENERIC -> stringResource(R.string.ticket_refusal_generic)
}

@Composable
private fun StartPanel(
    jobTitle: String,
    starting: Boolean,
    proOwned: Boolean,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Dimens.L),
        verticalArrangement = Arrangement.spacedBy(Dimens.M),
    ) {
        SectionPanel(title = jobTitle.ifBlank { stringResource(R.string.ticket_title) }) {
            Text(
                text = stringResource(R.string.ticket_start_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!proOwned) {
                Text(
                    text = stringResource(R.string.ticket_pro_only_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ShopAction(
                label = stringResource(R.string.ticket_start),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                enabled = !starting,
            )
        }
    }
}

@Composable
private fun FinishedPanel(state: TicketUiState, onOpenReconcile: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Dimens.L),
        verticalArrangement = Arrangement.spacedBy(Dimens.M),
    ) {
        SectionPanel(title = stringResource(R.string.ticket_complete_title)) {
            Text(
                text = stringResource(R.string.ticket_complete_body, state.completed, state.skipped, state.problems),
                style = MaterialTheme.typography.bodyMedium,
            )
            ShopAction(
                label = stringResource(R.string.ticket_complete_action),
                onClick = onOpenReconcile,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ClosedPanel(state: TicketUiState, onOpenReport: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Dimens.L),
        verticalArrangement = Arrangement.spacedBy(Dimens.M),
    ) {
        SectionPanel(title = stringResource(R.string.ticket_closed_title)) {
            Text(
                text = stringResource(R.string.ticket_closed_body, state.completed),
                style = MaterialTheme.typography.bodyMedium,
            )
            ShopAction(
                label = stringResource(R.string.ticket_closed_action),
                onClick = onOpenReport,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ProgressPanel(
    state: TicketUiState,
    shopMode: Boolean,
    onShopMode: (Boolean) -> Unit,
) {
    SectionPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.ticket_progress, state.completed + state.skipped + state.problems, state.total),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                text = stringResource(
                    R.string.ticket_step,
                    (state.completed + state.skipped + state.problems + 1).coerceAtMost(state.total),
                    state.total,
                ),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.ticket_shop_mode_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = shopMode, onCheckedChange = onShopMode)
        }
    }
}

@Composable
private fun CurrentCutPanel(
    state: TicketUiState,
    step: TicketStepUi,
    shopMode: Boolean,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    onProblem: () -> Unit,
) {
    SectionPanel(title = stringResource(R.string.ticket_bar_of, step.barIndex, step.barCount)) {
        Text(
            text = stringResource(R.string.ticket_step, state.completed + state.skipped + state.problems + 1, state.total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = step.partLabel.ifBlank { stringResource(R.string.ticket_part_length) },
            style = if (shopMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
        )
        Text(
            text = formatLength(Nm(step.step.plannedNm), state.unit, state.precision),
            style = if (shopMode) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        step.bar?.let { bar ->
            ReadingRow(
                label = stringResource(R.string.ticket_bar_of, step.barIndex, step.barCount),
                value = formatLength(Nm(bar.lengthNm), state.unit, state.precision),
            )
            ReadingRow(
                label = stringResource(R.string.reconcile_planned_remainder),
                value = formatLengthShort(Nm(bar.remainderNm), state.unit, state.precision),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.S)) {
            ShopAction(
                label = stringResource(R.string.ticket_done),
                onClick = onDone,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier.weight(1f).heightIn(min = Dimens.ShopTarget),
            ) { Text(stringResource(R.string.ticket_skipped)) }
            OutlinedButton(
                onClick = onProblem,
                modifier = Modifier.weight(1f).heightIn(min = Dimens.ShopTarget),
            ) { Text(stringResource(R.string.ticket_problem)) }
        }
    }
}

@Composable
private fun StepRow(step: TicketStepUi, unit: com.gexetr.barstock.domain.measure.LengthUnit, precision: com.gexetr.barstock.domain.measure.DisplayPrecision) {
    val tokens = com.gexetr.barstock.ui.theme.BarstockTheme.tokens
    val background = when (step.step.status) {
        CutStepStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceContainerLow
        CutStepStatus.SKIPPED -> MaterialTheme.colorScheme.surfaceContainerHigh
        CutStepStatus.PROBLEM -> tokens.warningContainer
        else -> MaterialTheme.colorScheme.surface
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(Dimens.PanelCorner))
            .padding(Dimens.M),
        verticalArrangement = Arrangement.spacedBy(Dimens.XS),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${step.step.sequence}. ${step.partLabel}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            StatusPill(text = stepStatusLabel(step.step.status))
        }
        Row {
            Text(
                text = formatLength(Nm(step.step.plannedNm), unit, precision),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            step.step.actualNm?.let { actual ->
                Text(
                    text = formatLength(Nm(actual), unit, precision),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DoneDialog(
    step: TicketStepUi,
    state: TicketUiState,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var actual by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ticket_done)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(
                    text = "${step.partLabel} · ${formatLength(Nm(step.step.plannedNm), state.unit, state.precision)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                LengthField(
                    label = stringResource(R.string.ticket_measure_actual),
                    raw = actual,
                    onRawChange = { actual = it },
                    unit = state.unit,
                    precision = state.precision,
                )
                Text(
                    text = stringResource(R.string.ticket_measure_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(actual.ifBlank { null }) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
