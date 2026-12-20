package com.gexetr.barstock.ui.reconcile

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.GroupHeader
import com.gexetr.barstock.ui.common.LengthField
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ProSheet
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.SectionStrip
import com.gexetr.barstock.ui.common.ShopAction
import com.gexetr.barstock.ui.common.StageFlow
import com.gexetr.barstock.ui.common.TextEntry
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatLengthShort
import com.gexetr.barstock.ui.common.noteText
import com.gexetr.barstock.ui.common.purchaseNoteText
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@Composable
fun ReconcileRoute(
    container: AppContainer,
    jobId: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val vm: ReconcileViewModel = viewModel(
        key = "reconcile-$jobId",
        factory = viewModelFactory { ReconcileViewModel(container, jobId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val proPrice by container.proPurchase.price.collectAsStateWithLifecycle()
    val proPurchasing by container.proPurchase.purchasing.collectAsStateWithLifecycle()
    val proNote by container.proPurchase.note.collectAsStateWithLifecycle()

    ReconcileScreen(
        state = state,
        proPrice = proPrice,
        proPurchasing = proPurchasing,
        proNote = purchaseNoteText(proNote),
        onBack = onBack,
        onActual = vm::setActual,
        onChoice = vm::setChoice,
        onLocation = vm::setLocation,
        onConfirm = { vm.confirm(onDone) },
        onDismissNote = vm::dismiss,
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
private fun ReconcileScreen(
    state: ReconcileUiState,
    proPrice: String?,
    proPurchasing: Boolean,
    proNote: String?,
    onBack: () -> Unit,
    onActual: (String, String) -> Unit,
    onChoice: (String, RemainderChoice) -> Unit,
    onLocation: (String, String) -> Unit,
    onConfirm: () -> Unit,
    onDismissNote: () -> Unit,
    onBuyPro: () -> Unit,
    onRestorePro: () -> Unit,
    onDismissProSheet: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reconcile_title)) },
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
            SectionStrip(stages = StageFlow, currentIndex = 5)
            if (state.loading) {
                LoadingLine(text = stringResource(R.string.reconcile_title))
                return@Column
            }
            if (state.execution == null) {
                EmptyState(
                    title = stringResource(R.string.reconcile_title),
                    body = stringResource(
                        if (state.alreadyReconciled) R.string.reconcile_already else R.string.reconcile_nothing,
                    ),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onBack,
                )
                return@Column
            }
            state.note?.let { note ->
                Banner(
                    text = noteText(note),
                    tone = if (note.isError) BannerTone.ERROR else BannerTone.NEUTRAL,
                    actionLabel = stringResource(R.string.action_close),
                    onAction = onDismissNote,
                )
            }
            state.problem?.let { problem ->
                Banner(
                    text = reconcileProblemText(problem),
                    tone = BannerTone.ERROR,
                    actionLabel = stringResource(R.string.action_close),
                    onAction = onDismissNote,
                )
            }
            LazyColumn(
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
                    SectionPanel(title = state.jobTitle.ifBlank { stringResource(R.string.reconcile_title) }) {
                        Text(
                            text = stringResource(R.string.reconcile_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(R.string.reconcile_purchased_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    GroupHeader(
                        text = stringResource(R.string.ticket_all_bars),
                        count = state.worked.size,
                    )
                }
                items(state.worked, key = { it.planBarId }) { bar ->
                    WorkedBarCard(
                        bar = bar,
                        state = state,
                        onActual = { raw -> onActual(bar.planBarId, raw) },
                        onChoice = { choice -> onChoice(bar.planBarId, choice) },
                        onLocation = { location -> onLocation(bar.planBarId, location) },
                    )
                }
                if (state.untouched.isNotEmpty()) {
                    item {
                        SectionPanel(title = stringResource(R.string.reconcile_none_hint)) {
                            Text(
                                text = state.untouched.joinToString(", ") { "Bar ${it.sequence}" },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(R.string.reconcile_writes, state.plannedMovements, state.releasedHolds),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item {
                    ShopAction(
                        label = stringResource(R.string.reconcile_confirm),
                        onClick = onConfirm,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.confirming && state.worked.isNotEmpty(),
                    )
                }
            }
        }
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
private fun reconcileProblemText(problem: ReconcileProblem): String = when (problem) {
    is ReconcileProblem.NoTicket -> stringResource(R.string.reconcile_nothing)
    is ReconcileProblem.NothingWorked -> stringResource(R.string.reconcile_error_nothing)
    is ReconcileProblem.NotConfirmed -> stringResource(R.string.reconcile_error_not_confirmed, problem.barSequence)
    is ReconcileProblem.InvalidLength -> stringResource(R.string.reconcile_error_measure, problem.barSequence)
    is ReconcileProblem.InvalidRemainder -> stringResource(R.string.reconcile_error_invalid, problem.barSequence)
    is ReconcileProblem.BelowFloor -> stringResource(R.string.reconcile_error_below_floor, problem.barSequence)
    is ReconcileProblem.LocationRequired -> stringResource(R.string.reconcile_error_location)
    is ReconcileProblem.DiscardAboveFloor -> stringResource(R.string.reconcile_error_discard, problem.barSequence)
    is ReconcileProblem.UnconfirmedWorkedBar -> stringResource(R.string.reconcile_error_unconfirmed, problem.barSequence)
    is ReconcileProblem.Generic -> stringResource(R.string.reconcile_error_generic)
}

@Composable
private fun WorkedBarCard(
    bar: ReconcileBarUi,
    state: ReconcileUiState,
    onActual: (String) -> Unit,
    onChoice: (RemainderChoice) -> Unit,
    onLocation: (String) -> Unit,
) {
    SectionPanel(title = stringResource(R.string.reconcile_bar_remainder, bar.sequence, formatLengthShort(Nm(bar.plannedRemainderNm), state.unit, state.precision))) {
        if (bar.partLabels.isNotBlank()) {
            Text(text = bar.partLabels, style = MaterialTheme.typography.bodyMedium)
        }
        ReadingRow(
            label = stringResource(R.string.ticket_part_length),
            value = formatLength(Nm(bar.sourceLengthNm), state.unit, state.precision),
        )
        ReadingRow(
            label = stringResource(R.string.reconcile_planned_remainder),
            value = formatLengthShort(Nm(bar.plannedRemainderNm), state.unit, state.precision),
        )
        Text(
            text = stringResource(R.string.reconcile_disposition),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.XS)) {
            FilterChip(
                selected = bar.choice == RemainderChoice.NONE,
                onClick = { onChoice(RemainderChoice.NONE) },
                label = { Text(stringResource(R.string.reconcile_none)) },
            )
            FilterChip(
                selected = bar.choice == RemainderChoice.DISCARD,
                onClick = { onChoice(RemainderChoice.DISCARD) },
                label = { Text(stringResource(R.string.reconcile_discard)) },
            )
            FilterChip(
                selected = bar.choice == RemainderChoice.KEEP,
                onClick = { onChoice(RemainderChoice.KEEP) },
                label = { Text(stringResource(R.string.reconcile_keep)) },
            )
        }
        when (bar.choice) {
            RemainderChoice.NONE -> Text(
                text = stringResource(R.string.reconcile_none_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RemainderChoice.DISCARD -> {
                LengthField(
                    label = stringResource(R.string.reconcile_actual_remainder),
                    raw = bar.actualRaw,
                    onRawChange = onActual,
                    unit = state.unit,
                    precision = state.precision,
                )
                Text(
                    text = stringResource(R.string.reconcile_discard_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RemainderChoice.KEEP -> {
                LengthField(
                    label = stringResource(R.string.reconcile_actual_remainder),
                    raw = bar.actualRaw,
                    onRawChange = onActual,
                    unit = state.unit,
                    precision = state.precision,
                )
                TextEntry(
                    label = stringResource(R.string.reconcile_label),
                    value = bar.location,
                    onValueChange = onLocation,
                    hint = stringResource(R.string.reconcile_label_hint),
                )
                Text(
                    text = stringResource(R.string.reconcile_keep_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
