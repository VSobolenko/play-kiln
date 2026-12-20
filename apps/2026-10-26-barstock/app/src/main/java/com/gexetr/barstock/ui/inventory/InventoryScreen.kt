package com.gexetr.barstock.ui.inventory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.records.InventoryBatchRecord
import com.gexetr.barstock.domain.records.StockMovementRecord
import com.gexetr.barstock.domain.records.StockPieceRecord
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.TextEntry
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatTimestamp
import com.gexetr.barstock.ui.common.movementTypeLabel
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@Composable
fun InventoryRoute(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val vm: InventoryViewModel = viewModel(factory = viewModelFactory { InventoryViewModel(container) })
    val state by vm.state.collectAsStateWithLifecycle()
    InventoryScreen(
        state = state,
        onBack = onBack,
        onTab = vm::setTab,
        onStocktake = vm::openStocktake,
        onDismissDialog = vm::dismissDialog,
        onConfirmStocktake = vm::confirmStocktake,
        onDismissMessage = vm::dismissMessage,
        onPieceQuery = vm::setSearchQuery,
        onMaterialFilter = vm::setMaterialFilter,
        onMinLength = vm::setMinLengthRaw,
        onMaxLength = vm::setMaxLengthRaw,
        onClearFilters = vm::clearPieceFilters,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventoryScreen(
    state: InventoryState,
    onBack: () -> Unit,
    onTab: (InventoryTab) -> Unit,
    onStocktake: (String) -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmStocktake: (Int, String) -> Unit,
    onDismissMessage: () -> Unit,
    onPieceQuery: (String) -> Unit,
    onMaterialFilter: (String?) -> Unit,
    onMinLength: (String) -> Unit,
    onMaxLength: (String) -> Unit,
    onClearFilters: () -> Unit,
) {
    val message = when (val value = state.message) {
        null -> null
        InventoryMessage.StocktakeSaved -> stringResource(R.string.report_written)
        InventoryMessage.NeedsPro -> stringResource(R.string.inventory_stocktake_pro)
        is InventoryMessage.Refused -> stringResource(R.string.error_generic)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.inventory_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Dimens.Gutter),
            verticalArrangement = Arrangement.spacedBy(Dimens.M),
        ) {
            item {
                Text(
                    text = stringResource(R.string.inventory_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Dimens.M),
                )
            }
            message?.let {
                item {
                    Banner(
                        text = it,
                        actionLabel = stringResource(R.string.action_dismiss),
                        onAction = onDismissMessage,
                        tone = BannerTone.NEUTRAL,
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.S)) {
                    FilterChip(
                        selected = state.tab == InventoryTab.BATCHES,
                        onClick = { onTab(InventoryTab.BATCHES) },
                        label = { Text(stringResource(R.string.inventory_tab_batches)) },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    )
                    FilterChip(
                        selected = state.tab == InventoryTab.PIECES,
                        onClick = { onTab(InventoryTab.PIECES) },
                        label = { Text(stringResource(R.string.inventory_tab_pieces)) },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    )
                    FilterChip(
                        selected = state.tab == InventoryTab.MOVEMENTS,
                        onClick = { onTab(InventoryTab.MOVEMENTS) },
                        label = { Text(stringResource(R.string.inventory_tab_movements)) },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    )
                }
            }
            if (state.loading) {
                item { LoadingLine(stringResource(R.string.label_loading)) }
            } else {
                when (state.tab) {
                    InventoryTab.BATCHES -> if (state.batches.isEmpty()) {
                        item {
                            EmptyState(
                                title = stringResource(R.string.inventory_empty_batches),
                                body = stringResource(R.string.stock_add_batches),
                            )
                        }
                    } else {
                        items(state.batches, key = { it.id }) { batch ->
                            BatchPanel(
                                batch = batch,
                                material = state.materialNames[batch.materialSpecId] ?: batch.materialSpecId,
                                onStocktake = { onStocktake(batch.id) },
                            )
                        }
                    }

                    InventoryTab.PIECES -> {
                        item {
                            PieceFilterRow(
                                state = state,
                                onQuery = onPieceQuery,
                                onMaterial = onMaterialFilter,
                                onMinLength = onMinLength,
                                onMaxLength = onMaxLength,
                                onClear = onClearFilters,
                            )
                        }
                        if (state.pieces.isEmpty()) {
                            item {
                                if (state.pieceFilterActive) {
                                    EmptyState(
                                        title = stringResource(R.string.inventory_empty_filtered_pieces),
                                        body = stringResource(R.string.inventory_piece_search_hint),
                                        actionLabel = stringResource(R.string.inventory_filter_clear),
                                        onAction = onClearFilters,
                                    )
                                } else {
                                    EmptyState(
                                        title = stringResource(R.string.inventory_empty_pieces),
                                        body = stringResource(R.string.inventory_piece_label_hint),
                                    )
                                }
                            }
                        } else {
                            item {
                                Text(
                                    text = stringResource(R.string.inventory_pieces_count, state.pieces.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            items(state.pieces, key = { it.id }) { piece ->
                                PiecePanel(
                                    piece = piece,
                                    material = state.materialNames[piece.materialSpecId] ?: piece.materialSpecId,
                                    unit = state.unit,
                                    precision = state.precision,
                                )
                            }
                        }
                    }

                    InventoryTab.MOVEMENTS -> if (state.movements.isEmpty()) {
                        item {
                            EmptyState(
                                title = stringResource(R.string.inventory_empty_movements),
                                body = stringResource(R.string.inventory_subtitle),
                            )
                        }
                    } else {
                        items(state.movements, key = { it.id }) { movement ->
                            MovementPanel(movement = movement, unit = state.unit, precision = state.precision)
                        }
                    }
                }
            }
            item { Text("", modifier = Modifier.padding(bottom = Dimens.XXL)) }
        }
    }

    state.dialogBatch?.let { batch ->
        StocktakeDialog(
            batch = batch,
            material = state.materialNames[batch.materialSpecId] ?: batch.materialSpecId,
            onDismiss = onDismissDialog,
            onConfirm = onConfirmStocktake,
        )
    }
}

/**
 * The offcut rack's filter row: free text, material chips and a length window.
 *
 * Every control is at least [Dimens.MinTarget] tall, each field has a label the screen reader
 * announces, and the chips scroll horizontally inside their own row so a long material list
 * never pushes the list off a 360 dp phone.
 */
@Composable
private fun PieceFilterRow(
    state: InventoryState,
    onQuery: (String) -> Unit,
    onMaterial: (String?) -> Unit,
    onMinLength: (String) -> Unit,
    onMaxLength: (String) -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
        TextEntry(
            label = stringResource(R.string.action_search),
            value = state.query,
            onValueChange = onQuery,
            hint = stringResource(R.string.inventory_piece_search_hint),
        )

        Text(
            text = stringResource(R.string.inventory_filter_material),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Dimens.S),
        ) {
            FilterChip(
                selected = state.materialFilter == null,
                onClick = { onMaterial(null) },
                label = { Text(stringResource(R.string.inventory_filter_all)) },
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            )
            state.materials.forEach { material ->
                FilterChip(
                    selected = state.materialFilter == material.id,
                    onClick = { onMaterial(material.id) },
                    label = { Text(material.displayName) },
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.S)) {
            OutlinedTextField(
                value = state.minLengthRaw,
                onValueChange = onMinLength,
                modifier = Modifier.weight(1f).heightIn(min = Dimens.MinTarget),
                label = { Text(stringResource(R.string.inventory_filter_min_length)) },
                singleLine = true,
                isError = state.minLengthRefused,
                supportingText = if (state.minLengthRefused) {
                    { Text(stringResource(R.string.inventory_filter_refused)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            OutlinedTextField(
                value = state.maxLengthRaw,
                onValueChange = onMaxLength,
                modifier = Modifier.weight(1f).heightIn(min = Dimens.MinTarget),
                label = { Text(stringResource(R.string.inventory_filter_max_length)) },
                singleLine = true,
                isError = state.maxLengthRefused,
                supportingText = if (state.maxLengthRefused) {
                    { Text(stringResource(R.string.inventory_filter_refused)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }

        if (state.pieceFilterActive) {
            OutlinedButton(
                onClick = onClear,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.inventory_filter_clear))
            }
        }
    }
}

@Composable
private fun BatchPanel(
    batch: InventoryBatchRecord,
    material: String,
    onStocktake: () -> Unit,
) {
    SectionPanel(title = material) {
        ReadingRow(
            label = stringResource(R.string.inventory_tab_batches),
            value = stringResource(
                R.string.inventory_batch_row,
                material,
                batch.location ?: stringResource(R.string.reconcile_none),
                batch.quantityOnHand,
            ),
        )
        ReadingRow(
            label = stringResource(R.string.stock_title),
            value = formatLength(Nm(batch.lengthNm), LengthUnit.INCH, com.gexetr.barstock.domain.measure.DisplayPrecision.DEFAULT),
        )
        OutlinedButton(onClick = onStocktake, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.inventory_stocktake))
        }
    }
}

@Composable
private fun PiecePanel(
    piece: StockPieceRecord,
    material: String,
    unit: LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
) {
    SectionPanel(title = material) {
        ReadingRow(
            label = stringResource(R.string.inventory_piece_label),
            value = piece.qrToken,
        )
        ReadingRow(
            label = stringResource(R.string.inventory_tab_pieces),
            value = formatLength(Nm(piece.lengthNm), unit, precision),
        )
        ReadingRow(
            label = stringResource(R.string.inventory_piece_status_free),
            value = stockPieceStatusLabel(piece.status),
        )
        ReadingRow(
            label = stringResource(R.string.stock_receive_location),
            value = piece.location,
        )
    }
}

@Composable
private fun MovementPanel(
    movement: StockMovementRecord,
    unit: LengthUnit,
    precision: com.gexetr.barstock.domain.measure.DisplayPrecision,
) {
    SectionPanel(title = movementTypeLabel(movement.type)) {
        ReadingRow(
            label = stringResource(R.string.inventory_receive_qty),
            value = movement.deltaQuantity.toString(),
        )
        ReadingRow(
            label = stringResource(R.string.inventory_movement_length),
            value = formatLength(Nm(movement.deltaLengthNm), unit, precision),
        )
        movement.reason?.takeIf { it.isNotBlank() }?.let {
            ReadingRow(stringResource(R.string.inventory_adjust_reason), it)
        }
        ReadingRow(stringResource(R.string.report_generated, ""), formatTimestamp(movement.createdAt))
    }
}

@Composable
private fun StocktakeDialog(
    batch: InventoryBatchRecord,
    material: String,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit,
) {
    var counted by remember { mutableStateOf(batch.quantityOnHand.toString()) }
    var reason by remember { mutableStateOf("") }
    val countValue = counted.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.inventory_stocktake_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(
                    text = stringResource(R.string.inventory_stocktake_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(text = material, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = counted,
                    onValueChange = { counted = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.inventory_stocktake_counted)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(stringResource(R.string.inventory_adjust_reason)) },
                    singleLine = false,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { countValue?.let { onConfirm(it, reason.ifBlank { "Stocktake" }) } },
                enabled = countValue != null,
            ) { Text(stringResource(R.string.inventory_stocktake_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun stockPieceStatusLabel(status: StockPieceStatus): String = when (status) {
    StockPieceStatus.AVAILABLE -> stringResource(R.string.inventory_piece_status_free)
    StockPieceStatus.RESERVED -> stringResource(R.string.inventory_piece_status_reserved)
    StockPieceStatus.CONSUMED -> stringResource(R.string.inventory_piece_status_consumed)
    StockPieceStatus.SCRAPPED -> stringResource(R.string.inventory_piece_status_scrapped)
    StockPieceStatus.ARCHIVED -> stringResource(R.string.inventory_piece_status_scrapped)
}
