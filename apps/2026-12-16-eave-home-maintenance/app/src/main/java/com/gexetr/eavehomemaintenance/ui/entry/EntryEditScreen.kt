package com.gexetr.eavehomemaintenance.ui.entry

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.data.PhotoStore
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import com.gexetr.eavehomemaintenance.ui.asset.rememberStoredPhoto
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.EmptyState
import com.gexetr.eavehomemaintenance.ui.components.serviceKindLabel
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import kotlinx.coroutines.launch

@Composable
fun EntryEditRoute(
    assetId: String,
    entryId: String?,
    isUnlocked: Boolean = true,
    onOpenUnlock: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val viewModel: EntryEditViewModel = viewModel(
        key = "entry-edit-$assetId-${entryId ?: "new"}",
        factory = EntryEditViewModel.factory(context, assetId, entryId, isUnlocked),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val photoStore = remember(context) { PhotoStore(context.applicationContext) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success -> viewModel.onCameraResult(success) }
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.addReceiptFromUri(uri)
    }

    EntryEditScreen(
        state = state,
        isUnlocked = isUnlocked,
        photoStore = photoStore,
        onBack = onBack,
        onDateChange = viewModel::onDateChange,
        onKindChange = viewModel::onKindChange,
        onCostChange = viewModel::onCostChange,
        onVendorChange = viewModel::onVendorChange,
        onNoteChange = viewModel::onNoteChange,
        onTakeReceiptPhoto = {
            if (!isUnlocked) {
                onOpenUnlock()
            } else {
                viewModel.newCameraUri()?.let(cameraLauncher::launch)
            }
        },
        onPickReceipt = {
            if (!isUnlocked) {
                onOpenUnlock()
            } else {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }
        },
        onRemoveReceipt = viewModel::removeReceipt,
        onSave = viewModel::save,
        onUndoSave = viewModel::undoSave,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDeleteConfirm,
        onDeleteConfirm = viewModel::delete,
        onUndoDelete = viewModel::undoDelete,
        onOpenUnlock = onOpenUnlock,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryEditScreen(
    state: EntryEditUiState,
    isUnlocked: Boolean,
    onBack: () -> Unit,
    onDateChange: (String) -> Unit,
    onKindChange: (ServiceKind) -> Unit,
    onCostChange: (String) -> Unit,
    onVendorChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onTakeReceiptPhoto: () -> Unit,
    onPickReceipt: () -> Unit,
    onRemoveReceipt: () -> Unit,
    onSave: () -> Boolean,
    onUndoSave: () -> Boolean,
    onRequestDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onDeleteConfirm: () -> Boolean,
    onUndoDelete: () -> Boolean,
    onOpenUnlock: () -> Unit,
    modifier: Modifier = Modifier,
    photoStore: PhotoStore? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val undoLabel = stringResource(R.string.assets_undo)
    val savedLabel = stringResource(R.string.entry_edit_saved)
    val deletedLabel = stringResource(R.string.entry_edit_deleted)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            EaveTopBar(
                title = stringResource(
                    if (state.entryId == null) {
                        R.string.entry_edit_title_add
                    } else {
                        R.string.entry_edit_title_edit
                    },
                ),
                onBack = onBack,
                actions = {
                    if (state.entryId != null && !state.assetMissing) {
                        IconButton(
                            onClick = onRequestDelete,
                            enabled = !busy,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.entry_edit_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
        when {
            state.assetMissing -> {
                Box(
                    modifier = contentModifier.padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.entry_edit_asset_missing),
                        body = stringResource(R.string.entry_edit_asset_missing_body),
                        iconRes = R.drawable.ic_wrench,
                        actionLabel = stringResource(R.string.asset_detail_go_back),
                        onAction = onBack,
                    )
                }
            }
            else -> {
                Column(
                    modifier = contentModifier
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_wrench), contentDescription = null)
                            Text(
                                text = stringResource(R.string.entry_edit_for_asset, state.assetName),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.date,
                        onValueChange = onDateChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        isError = state.dateError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        label = { Text(stringResource(R.string.entry_edit_date_label)) },
                        supportingText = if (state.dateError != null) {
                            {
                                val errorText = when (state.dateError) {
                                    EntryDateError.REQUIRED ->
                                        stringResource(R.string.entry_edit_date_required)
                                    EntryDateError.INVALID ->
                                        stringResource(R.string.entry_edit_date_invalid)
                                    null -> ""
                                }
                                Text(
                                    text = errorText,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    )

                    Text(
                        text = stringResource(R.string.entry_edit_kind_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ServiceKind.entries.forEach { kind ->
                            FilterChip(
                                selected = state.kind == kind,
                                onClick = { onKindChange(kind) },
                                label = { Text(serviceKindLabel(kind)) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.cost,
                        onValueChange = onCostChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        isError = state.costError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = { Text(stringResource(R.string.entry_edit_cost_label)) },
                        supportingText = if (state.costError) {
                            {
                                Text(
                                    text = stringResource(R.string.entry_edit_cost_invalid),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    )

                    OutlinedTextField(
                        value = state.vendor,
                        onValueChange = onVendorChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.entry_edit_vendor_label)) },
                    )

                    OutlinedTextField(
                        value = state.note,
                        onValueChange = onNoteChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                        minLines = 3,
                        label = { Text(stringResource(R.string.entry_edit_note_label)) },
                        placeholder = { Text(stringResource(R.string.entry_edit_note_placeholder)) },
                    )

                    ReceiptSection(
                        receiptRef = state.receiptPhotoRef,
                        receiptError = state.receiptError,
                        isUnlocked = isUnlocked,
                        photoStore = photoStore,
                        onTakeReceiptPhoto = onTakeReceiptPhoto,
                        onPickReceipt = onPickReceipt,
                        onRemoveReceipt = onRemoveReceipt,
                    )

                    Button(
                        onClick = {
                            if (busy) return@Button
                            if (!onSave()) return@Button
                            busy = true
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = savedLabel,
                                    actionLabel = undoLabel,
                                    duration = SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onUndoSave()
                                } else {
                                    onBack()
                                }
                                busy = false
                            }
                        },
                        enabled = !busy && state.loaded,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.entry_edit_save))
                    }

                    if (state.entryId != null) {
                        OutlinedButton(
                            onClick = onRequestDelete,
                            enabled = !busy,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.entry_edit_delete))
                        }
                    }
                    Spacer(Modifier.heightIn(min = 12.dp))
                }
            }
        }
    }

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.entry_edit_delete_confirm_title)) },
            text = { Text(stringResource(R.string.entry_edit_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val deleted = onDeleteConfirm()
                        if (deleted && !busy) {
                            busy = true
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = deletedLabel,
                                    actionLabel = undoLabel,
                                    duration = SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onUndoDelete()
                                } else {
                                    onBack()
                                }
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.entry_edit_delete_confirm_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDelete,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ReceiptSection(
    receiptRef: String?,
    receiptError: Boolean,
    isUnlocked: Boolean,
    photoStore: PhotoStore?,
    onTakeReceiptPhoto: () -> Unit,
    onPickReceipt: () -> Unit,
    onRemoveReceipt: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.entry_edit_receipt_header),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!isUnlocked) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_lock), contentDescription = null)
                    Text(
                        text = stringResource(R.string.entry_edit_receipt_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (receiptRef != null) {
            val bitmap = rememberStoredPhoto(receiptRef, photoStore)
            val description = stringResource(R.string.entry_edit_receipt_content_description)
            Box(modifier = Modifier.size(132.dp, 99.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.medium),
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = description,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_photo),
                                contentDescription = description,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRemoveReceipt,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.entry_edit_receipt_remove),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onTakeReceiptPhoto,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_camera), contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.entry_edit_receipt_take))
            }
            OutlinedButton(
                onClick = onPickReceipt,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_gallery), contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.entry_edit_receipt_pick))
            }
        }
        if (receiptError) {
            Text(
                text = stringResource(R.string.entry_edit_receipt_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Preview(name = "Entry edit light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun EntryEditLightPreview() {
    PlayKilnTheme(darkTheme = false) {
        EntryEditScreen(
            state = EntryEditUiState(
                loaded = true,
                assetName = "Kitchen fridge",
                date = "2026-12-16",
                kind = ServiceKind.FILTER_CHANGE,
            ),
            isUnlocked = true,
            onBack = {},
            onDateChange = {},
            onKindChange = {},
            onCostChange = {},
            onVendorChange = {},
            onNoteChange = {},
            onTakeReceiptPhoto = {},
            onPickReceipt = {},
            onRemoveReceipt = {},
            onSave = { true },
            onUndoSave = { true },
            onRequestDelete = {},
            onDismissDelete = {},
            onDeleteConfirm = { true },
            onUndoDelete = { true },
            onOpenUnlock = {},
        )
    }
}

@Preview(
    name = "Entry edit dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun EntryEditDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        EntryEditScreen(
            state = EntryEditUiState(
                loaded = true,
                assetName = "Sump pump",
                entryId = "e1",
                date = "2026-12-01",
                cost = "120",
                costError = true,
                receiptError = true,
            ),
            isUnlocked = false,
            onBack = {},
            onDateChange = {},
            onKindChange = {},
            onCostChange = {},
            onVendorChange = {},
            onNoteChange = {},
            onTakeReceiptPhoto = {},
            onPickReceipt = {},
            onRemoveReceipt = {},
            onSave = { false },
            onUndoSave = { true },
            onRequestDelete = {},
            onDismissDelete = {},
            onDeleteConfirm = { true },
            onUndoDelete = { true },
            onOpenUnlock = {},
        )
    }
}
