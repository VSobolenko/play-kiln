package com.gexetr.barstock.ui.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.ledger.BatchAvailability
import com.gexetr.barstock.domain.ledger.PieceAvailability
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.LengthUnit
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
import com.gexetr.barstock.ui.common.WorkflowStage
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatLengthShort
import com.gexetr.barstock.ui.common.noteText
import com.gexetr.barstock.ui.common.purchaseNoteText
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@Composable
fun StockRoute(
    container: AppContainer,
    jobId: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onOpenInventory: () -> Unit,
) {
    val vm: StockViewModel = viewModel(
        key = "stock-$jobId",
        factory = viewModelFactory { StockViewModel(container, jobId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val proPrice by container.proPurchase.price.collectAsStateWithLifecycle()
    val proPurchasing by container.proPurchase.purchasing.collectAsStateWithLifecycle()
    val proNote by container.proPurchase.note.collectAsStateWithLifecycle()

    StockScreen(
        state = state,
        proPrice = proPrice,
        proPurchasing = proPurchasing,
        proNote = purchaseNoteText(proNote),
        onBack = onBack,
        onNext = onNext,
        onOpenInventory = onOpenInventory,
        onReceive = vm::receive,
        onHoldBatch = vm::holdBatch,
        onHoldPiece = vm::holdPiece,
        onRelease = vm::release,
        onSaveSaw = vm::saveSawSettings,
        onSelectKerfProfile = vm::selectKerfProfile,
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
private fun StockScreen(
    state: StockUiState,
    proPrice: String?,
    proPurchasing: Boolean,
    proNote: String?,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onOpenInventory: () -> Unit,
    onReceive: (String, ReceiveDraft, () -> Unit) -> Unit,
    onHoldBatch: (String, Int) -> Unit,
    onHoldPiece: (String) -> Unit,
    onRelease: (String) -> Unit,
    onSaveSaw: (String, String, String, String, () -> Unit) -> Unit,
    onSelectKerfProfile: (String) -> Unit,
    onDismissNote: () -> Unit,
    onBuyPro: () -> Unit,
    onRestorePro: () -> Unit,
    onDismissProSheet: () -> Unit,
) {
    var sawDialog by remember { mutableStateOf(false) }
    var receiveFor by remember { mutableStateOf<StockGroupUi?>(null) }
    var holdTarget by remember { mutableStateOf<BatchAvailability?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stock_title), maxLines = 2) },
                navigationIcon = {
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SectionStrip(stages = StageFlow, currentIndex = 2)
            if (state.loading) {
                LoadingLine(text = stringResource(R.string.stock_title))
                return@Column
            }
            LazyColumn(
                // `weight(1f)`, not `fillMaxSize()`: this list shares a Column with the action row
                // below it, and `fillMaxSize` would take the whole height and push "Saw and rules" /
                // "Plan the cuts" off the bottom of the screen — measured on the A40, 2026-10-26.
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = Dimens.Gutter,
                    end = Dimens.Gutter,
                    top = Dimens.XS,
                    bottom = Dimens.XXXL,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.M),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.stock_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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

                item {
                    SawPanel(state = state, onEdit = { sawDialog = true }, onSelectProfile = onSelectKerfProfile)
                }

                item {
                    GroupHeader(
                        text = stringResource(R.string.stock_owned),
                        count = state.groups.sumOf { it.freeBars },
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.stock_owned_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (state.groups.isEmpty()) {
                    item {
                        EmptyState(
                            title = stringResource(R.string.stock_empty_owned),
                            body = stringResource(R.string.materials_no_specs_first),
                            actionLabel = stringResource(R.string.inventory_title),
                            onAction = onOpenInventory,
                        )
                    }
                }

                state.groups.forEach { group ->
                    item(key = "material-${group.materialId}") {
                        MaterialStockBlock(
                            group = group,
                            unit = state.unit,
                            precision = state.precision,
                            onReceive = { receiveFor = group },
                            onHoldBatch = { batch -> holdTarget = batch },
                            onHoldPiece = { piece -> onHoldPiece(piece.pieceId) },
                        )
                    }
                }

                item {
                    GroupHeader(
                        text = stringResource(R.string.stock_reserved_by_job),
                        count = state.reservations.size,
                    )
                }
                if (state.reservations.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.stock_reservations_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    state.reservations.forEach { reservation ->
                        item(key = "res-${reservation.reservationId}") {
                            ReservationRow(reservation = reservation, onRelease = onRelease)
                        }
                    }
                }

                item {
                    TextButton(
                        onClick = onOpenInventory,
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.inventory_title))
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
                    onClick = { sawDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.ShopTarget),
                ) {
                    Text(stringResource(R.string.stock_settings_group))
                }
                ShopAction(
                    label = stringResource(R.string.job_detail_next_plan),
                    onClick = onNext,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }

    if (sawDialog) {
        SawDialog(
            state = state,
            onDismiss = { sawDialog = false },
            onSave = { kerf, trimStart, trimEnd, threshold ->
                onSaveSaw(kerf, trimStart, trimEnd, threshold) { sawDialog = false }
            },
        )
    }

    receiveFor?.let { group ->
        ReceiveDialog(
            materialName = group.materialName,
            unit = state.unit,
            onDismiss = { receiveFor = null },
            onConfirm = { draft ->
                onReceive(group.materialId, draft) { receiveFor = null }
            },
        )
    }

    holdTarget?.let { batch ->
        HoldDialog(
            batch = batch,
            unit = state.unit,
            precision = state.precision,
            onDismiss = { holdTarget = null },
            onConfirm = { quantity ->
                onHoldBatch(batch.batchId, quantity)
                holdTarget = null
            },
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
private fun SawPanel(state: StockUiState, onEdit: () -> Unit, onSelectProfile: (String) -> Unit) {
    SectionPanel(title = stringResource(R.string.stock_settings_group)) {
        if (state.kerfProfiles.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.S),
            ) {
                state.kerfProfiles.forEach { profile ->
                    val selected = profile.id == state.kerfProfileId
                    if (selected) {
                        Button(onClick = { onSelectProfile(profile.id) }, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                            Text(profile.name.ifBlank { formatLength(profile.kerfNm, state.unit, state.precision) })
                        }
                    } else {
                        OutlinedButton(onClick = { onSelectProfile(profile.id) }, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                            Text(profile.name.ifBlank { formatLength(profile.kerfNm, state.unit, state.precision) })
                        }
                    }
                }
            }
        }
        ReadingRow(stringResource(R.string.stock_kerf_label), formatLength(state.kerfNm, state.unit, state.precision))
        ReadingRow(
            label = stringResource(R.string.stock_short),
            value = stringResource(
                R.string.stock_trim_value,
                formatLength(state.trimStartNm, state.unit, state.precision),
                formatLength(state.trimEndNm, state.unit, state.precision),
            ),
        )
        ReadingRow(
            stringResource(R.string.stock_threshold_label),
            formatLength(state.thresholdNm, state.unit, state.precision),
        )
        Text(
            text = stringResource(R.string.stock_kerf_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
            Text(stringResource(R.string.action_edit))
        }
    }
}

@Composable
private fun MaterialStockBlock(
    group: StockGroupUi,
    unit: LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
    onReceive: () -> Unit,
    onHoldBatch: (BatchAvailability) -> Unit,
    onHoldPiece: (PieceAvailability) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.XS)) {
        GroupHeader(text = group.materialName, count = group.freeBars)
        if (group.batches.isEmpty() && group.pieces.isEmpty()) {
            Text(
                text = stringResource(R.string.stock_empty_owned),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        group.batches.forEach { batch ->
            BatchRow(batch = batch, unit = unit, precision = precision, onHold = { onHoldBatch(batch) })
        }
        group.pieces.forEach { piece ->
            PieceRow(piece = piece, unit = unit, precision = precision, onHold = { onHoldPiece(piece) })
        }
        OutlinedButton(
            onClick = onReceive,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
        ) {
            Text(stringResource(R.string.stock_receive_for, group.materialName))
        }
    }
}

@Composable
private fun BatchRow(
    batch: BatchAvailability,
    unit: LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
    onHold: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow,
                RoundedCornerShape(Dimens.PanelCorner),
            )
            .padding(Dimens.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = formatLength(batch.lengthNm, unit, precision),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = buildString {
                    append(stringResource(R.string.inventory_batch_free, batch.quantityAvailable))
                    if (batch.reservedByThisJob > 0) {
                        append(" · ")
                        append(stringResource(R.string.stock_held_count, batch.reservedByThisJob))
                    }
                    if (batch.reservedByOtherJobs > 0) {
                        append(" · ")
                        append(stringResource(R.string.stock_reserved_note, batch.reservedByOtherJobs))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            batch.location?.let { location ->
                Text(
                    text = location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(
            onClick = onHold,
            enabled = batch.quantityAvailable > 0,
            modifier = Modifier.heightIn(min = Dimens.MinTarget),
        ) {
            Text(stringResource(R.string.stock_hold))
        }
    }
}

@Composable
private fun PieceRow(
    piece: PieceAvailability,
    unit: LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
    onHold: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                RoundedCornerShape(Dimens.PanelCorner),
            )
            .padding(Dimens.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = formatLength(piece.lengthNm, unit, precision),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = piece.location,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = onHold,
            enabled = piece.quantityAvailable > 0 && !piece.reservedForThisJob,
            modifier = Modifier.heightIn(min = Dimens.MinTarget),
        ) {
            Text(
                if (piece.reservedForThisJob) {
                    stringResource(R.string.stock_held)
                } else {
                    stringResource(R.string.stock_hold)
                },
            )
        }
    }
}

@Composable
private fun ReservationRow(reservation: ReservationUi, onRelease: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.secondaryContainer,
                RoundedCornerShape(Dimens.PanelCorner),
            )
            .padding(Dimens.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = reservation.materialName, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.stock_held_count, reservation.quantity),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        TextButton(
            onClick = { onRelease(reservation.reservationId) },
            modifier = Modifier.heightIn(min = Dimens.MinTarget),
        ) {
            Text(stringResource(R.string.stock_release))
        }
    }
}

@Composable
private fun SawDialog(
    state: StockUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    val initialKerf = formatLengthShort(state.kerfNm, state.unit, state.precision)
    val initialTrimStart = formatLengthShort(state.trimStartNm, state.unit, state.precision)
    val initialTrimEnd = formatLengthShort(state.trimEndNm, state.unit, state.precision)
    val initialThreshold = formatLengthShort(state.thresholdNm, state.unit, state.precision)
    var kerf by remember { mutableStateOf(initialKerf) }
    var trimStart by remember { mutableStateOf(initialTrimStart) }
    var trimEnd by remember { mutableStateOf(initialTrimEnd) }
    var threshold by remember { mutableStateOf(initialThreshold) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stock_settings_group)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                LengthField(
                    label = stringResource(R.string.stock_kerf_label),
                    raw = kerf,
                    onRawChange = { kerf = it },
                    unit = state.unit,
                    precision = state.precision,
                    error = if (state.issue == StockIssue.KERF) {
                        stringResource(R.string.stock_error_kerf)
                    } else {
                        null
                    },
                )
                LengthField(
                    label = stringResource(R.string.stock_trim_start_label),
                    raw = trimStart,
                    onRawChange = { trimStart = it },
                    unit = state.unit,
                    precision = state.precision,
                )
                LengthField(
                    label = stringResource(R.string.stock_trim_label),
                    raw = trimEnd,
                    onRawChange = { trimEnd = it },
                    unit = state.unit,
                    precision = state.precision,
                    error = if (state.issue == StockIssue.TRIM) {
                        stringResource(R.string.stock_error_trim)
                    } else {
                        null
                    },
                )
                LengthField(
                    label = stringResource(R.string.stock_threshold_label),
                    raw = threshold,
                    onRawChange = { threshold = it },
                    unit = state.unit,
                    precision = state.precision,
                    error = if (state.issue == StockIssue.THRESHOLD) {
                        stringResource(R.string.stock_error_threshold)
                    } else {
                        null
                    },
                )
                Text(
                    text = stringResource(R.string.stock_settings_defaults_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(kerf, trimStart, trimEnd, threshold) },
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
private fun ReceiveDialog(
    materialName: String,
    unit: LengthUnit,
    onDismiss: () -> Unit,
    onConfirm: (ReceiveDraft) -> Unit,
) {
    var length by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1") }
    var location by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var lotRef by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.inventory_receive_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(text = materialName, style = MaterialTheme.typography.bodyMedium)
                LengthField(
                    label = stringResource(R.string.stock_receive_length),
                    raw = length,
                    onRawChange = { length = it },
                    unit = unit,
                    precision = com.gexetr.barstock.domain.measure.DisplayPrecision.DEFAULT,
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.inventory_receive_qty)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                    ),
                )
                TextEntry(
                    label = stringResource(R.string.stock_receive_location),
                    value = location,
                    onValueChange = { location = it },
                )
                TextEntry(
                    label = stringResource(R.string.inventory_receive_price),
                    value = price,
                    onValueChange = { price = it },
                )
                TextEntry(
                    label = stringResource(R.string.stock_receive_lot),
                    value = lotRef,
                    onValueChange = { lotRef = it },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(
                    ReceiveDraft(
                        lengthRaw = length,
                        quantityRaw = quantity,
                        location = location,
                        priceRaw = price,
                        lotRef = lotRef,
                    ),
                )
            }, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.inventory_receive_confirm))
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
private fun HoldDialog(
    batch: BatchAvailability,
    unit: LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var quantity by remember { mutableStateOf("1") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stock_hold_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(
                    text = stringResource(
                        R.string.stock_hold_body,
                        formatLength(batch.lengthNm, unit, precision),
                        batch.quantityAvailable,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.inventory_receive_qty)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { quantity.toIntOrNull()?.let(onConfirm) },
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.stock_hold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
