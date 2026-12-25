package com.gexetr.eavehomemaintenance.ui.asset

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.components.EaveCardShape
import com.gexetr.eavehomemaintenance.ui.components.EaveDateField
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.EmptyState
import com.gexetr.eavehomemaintenance.ui.components.rememberEaveHaptics
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme

@Composable
fun AssetEditRoute(
    assetId: String?,
    isUnlocked: Boolean,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    onOpenUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val viewModel: AssetEditViewModel = viewModel(
        key = "asset-edit-${assetId ?: "new"}",
        factory = AssetEditViewModel.factory(
            assetId = assetId,
            isUnlocked = isUnlocked,
            ledger = container.ledger,
            photos = container.photos,
            reminders = container.reminders,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val photoStore = container.photos

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.addPhotoFromUri(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success -> viewModel.onCameraResult(success) }

    val launchGallery: () -> Unit = {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }
    val launchCamera: () -> Unit = {
        val uri = viewModel.newCameraUri()
        if (uri == null) {
            viewModel.cameraUnavailableShown()
            launchGallery()
        } else {
            try {
                cameraLauncher.launch(uri)
            } catch (_: Exception) {
                // No camera app installed: discard the empty temp target and fall back to the gallery.
                viewModel.onCameraResult(false)
                viewModel.cameraUnavailableShown()
                launchGallery()
            }
        }
    }

    LaunchedEffect(state.savedAssetId) {
        state.savedAssetId?.let(onSaved)
    }

    val discardAndLeave: () -> Unit = {
        viewModel.discardDraft()
        onBack()
    }

    AssetEditScreen(
        state = state,
        isUnlocked = isUnlocked,
        photoStore = photoStore,
        onBack = onBack,
        onDiscardAndLeave = discardAndLeave,
        onNameChange = viewModel::onNameChange,
        onTypeChange = viewModel::onTypeChange,
        onMakeChange = viewModel::onMakeChange,
        onModelChange = viewModel::onModelChange,
        onSerialChange = viewModel::onSerialChange,
        onLocationChange = viewModel::onLocationChange,
        onNotesChange = viewModel::onNotesChange,
        onInstallDateChange = viewModel::onInstallDateChange,
        onWarrantyEndChange = viewModel::onWarrantyEndChange,
        onTakePhoto = launchCamera,
        onPickGallery = launchGallery,
        onRemovePhoto = viewModel::removePhoto,
        onCameraUnavailableConsumed = viewModel::cameraUnavailableConsumed,
        onAddInterval = {
            if (!isUnlocked) onOpenUnlock() else viewModel.addInterval()
        },
        onRemoveInterval = viewModel::requestRemoveInterval,
        onIntervalRemovalDismiss = viewModel::dismissIntervalRemoval,
        onIntervalRemovalConfirm = viewModel::confirmIntervalRemoval,
        onIntervalTaskChange = viewModel::onIntervalTaskChange,
        onIntervalMonthsChange = viewModel::onIntervalMonthsChange,
        onIntervalMonthsPreset = viewModel::setIntervalMonthsPreset,
        onIntervalLastDoneChange = viewModel::onIntervalLastDoneChange,
        onIntervalNextDueChange = viewModel::onIntervalNextDueChange,
        onIntervalEnabledChange = viewModel::onIntervalEnabledChange,
        onSave = { defaultHomeLabel -> viewModel.save(defaultHomeLabel) },
        onOpenUnlock = onOpenUnlock,
        modifier = modifier,
    )
}

@Composable
fun AssetEditScreen(
    state: AssetEditUiState,
    isUnlocked: Boolean,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onMakeChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onSerialChange: (String) -> Unit,
    onInstallDateChange: (String) -> Unit,
    onWarrantyEndChange: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onAddInterval: () -> Unit,
    onRemoveInterval: (Int) -> Unit,
    onIntervalTaskChange: (Int, String) -> Unit,
    onIntervalMonthsChange: (Int, String) -> Unit,
    onIntervalMonthsPreset: (Int, Int) -> Unit,
    onIntervalLastDoneChange: (Int, String) -> Unit,
    onSave: (defaultHomeLabel: String) -> Unit,
    onOpenUnlock: () -> Unit,
    modifier: Modifier = Modifier,
    photoStore: PhotoRepository? = null,
    onDiscardAndLeave: () -> Unit = onBack,
    onLocationChange: (String) -> Unit = {},
    onNotesChange: (String) -> Unit = {},
    onCameraUnavailableConsumed: () -> Unit = {},
    onIntervalRemovalDismiss: () -> Unit = {},
    onIntervalRemovalConfirm: () -> Unit = {},
    onIntervalNextDueChange: (Int, String) -> Unit = { _, _ -> },
    onIntervalEnabledChange: (Int, Boolean) -> Unit = { _, _ -> },
) {
    val defaultHomeLabel = stringResource(R.string.asset_edit_default_home_label)
    val performHaptic = rememberEaveHaptics()
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = state.hasUnsavedChanges) {
        showDiscardDialog = true
    }

    val handleBack: () -> Unit = {
        if (state.hasUnsavedChanges) showDiscardDialog = true else onBack()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.unsaved_changes_title)) },
            text = { Text(stringResource(R.string.unsaved_changes_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onDiscardAndLeave()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_discard),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDiscardDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_keep_editing))
                }
            },
        )
    }

    val pendingRemoval = state.pendingIntervalRemovalIndex
    if (pendingRemoval != null && pendingRemoval in state.intervals.indices) {
        AlertDialog(
            onDismissRequest = onIntervalRemovalDismiss,
            title = { Text(stringResource(R.string.asset_edit_interval_remove_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.asset_edit_interval_remove_confirm_body,
                        state.intervals[pendingRemoval].taskLabel,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onIntervalRemovalConfirm,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.asset_edit_interval_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onIntervalRemovalDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    LaunchedEffect(state.cameraUnavailable) {
        if (state.cameraUnavailable) onCameraUnavailableConsumed()
    }

    val typeSuggestions = listOf(
        stringResource(R.string.asset_type_fridge),
        stringResource(R.string.asset_type_freezer),
        stringResource(R.string.asset_type_hvac),
        stringResource(R.string.asset_type_water_heater),
        stringResource(R.string.asset_type_sump_pump),
        stringResource(R.string.asset_type_water_softener),
        stringResource(R.string.asset_type_septic),
        stringResource(R.string.asset_type_well),
        stringResource(R.string.asset_type_roof),
        stringResource(R.string.asset_type_gutters),
        stringResource(R.string.asset_type_generator),
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            EaveTopBar(
                title = stringResource(
                    if (state.isNew) R.string.asset_edit_title_add else R.string.asset_edit_title_edit,
                ),
                onBack = handleBack,
            )
        },
    ) { innerPadding ->
        if (state.paywallBlocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(R.string.asset_edit_paywall_title),
                    body = stringResource(R.string.asset_edit_paywall_body),
                    iconRes = R.drawable.ic_lock,
                    actionLabel = stringResource(R.string.asset_edit_paywall_action),
                    onAction = onOpenUnlock,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SectionHeader(stringResource(R.string.asset_edit_name_label))
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = onNameChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("asset_name_field"),
                        singleLine = true,
                        isError = state.nameError,
                        label = { Text(stringResource(R.string.asset_edit_name_label)) },
                        placeholder = { Text(stringResource(R.string.asset_edit_name_placeholder)) },
                        supportingText = if (state.nameError) {
                            {
                                Text(
                                    text = stringResource(R.string.asset_edit_name_required),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    )

                    OutlinedTextField(
                        value = state.typeLabel,
                        onValueChange = onTypeChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.asset_edit_type_label)) },
                        placeholder = { Text(stringResource(R.string.asset_edit_type_placeholder)) },
                    )
                    Text(
                        text = stringResource(R.string.asset_edit_type_chips_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        typeSuggestions.forEach { suggestion ->
                            val selected = state.typeLabel.trim().equals(suggestion, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onTypeChange(if (selected) "" else suggestion) },
                                label = { Text(suggestion) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.make,
                        onValueChange = onMakeChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.asset_edit_make_label)) },
                    )
                    OutlinedTextField(
                        value = state.model,
                        onValueChange = onModelChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.asset_edit_model_label)) },
                    )
                    OutlinedTextField(
                        value = state.serial,
                        onValueChange = onSerialChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.asset_edit_serial_label)) },
                    )
                    OutlinedTextField(
                        value = state.location,
                        onValueChange = onLocationChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        label = { Text(stringResource(R.string.asset_edit_location_label)) },
                    )
                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = onNotesChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp),
                        minLines = 2,
                        maxLines = 5,
                        label = { Text(stringResource(R.string.asset_edit_notes_label)) },
                    )
                    EaveDateField(
                        value = state.installDate,
                        onValueChange = onInstallDateChange,
                        label = stringResource(R.string.asset_edit_install_date_label),
                        isError = state.installDateError,
                        errorText = stringResource(R.string.asset_edit_date_invalid),
                    )
                    EaveDateField(
                        value = state.warrantyEnd,
                        onValueChange = onWarrantyEndChange,
                        label = stringResource(R.string.asset_edit_warranty_end_label),
                        isError = state.warrantyEndError,
                        errorText = stringResource(R.string.asset_edit_date_invalid),
                    )

                    PhotosSection(
                        assetName = state.name,
                        photoRefs = state.photoRefs,
                        photoError = state.photoError,
                        cameraUnavailable = state.cameraUnavailable,
                        photoStore = photoStore,
                        onTakePhoto = onTakePhoto,
                        onPickGallery = onPickGallery,
                        onRemovePhoto = onRemovePhoto,
                    )

                    IntervalsSection(
                        intervals = state.intervals,
                        isUnlocked = isUnlocked,
                        onAddInterval = onAddInterval,
                        onRemoveInterval = onRemoveInterval,
                        onIntervalTaskChange = onIntervalTaskChange,
                        onIntervalMonthsChange = onIntervalMonthsChange,
                        onIntervalMonthsPreset = onIntervalMonthsPreset,
                        onIntervalLastDoneChange = onIntervalLastDoneChange,
                        onIntervalNextDueChange = onIntervalNextDueChange,
                        onIntervalEnabledChange = onIntervalEnabledChange,
                        onOpenUnlock = onOpenUnlock,
                    )

                    if (state.saveError) {
                        Text(
                            text = stringResource(R.string.save_failed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Button(
                        onClick = {
                            performHaptic(HapticFeedbackType.LongPress)
                            onSave(defaultHomeLabel)
                        },
                        enabled = state.loaded && !state.saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("asset_save_button"),
                    ) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.asset_edit_save))
                    }
                    Spacer(Modifier.heightIn(min = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun PhotosSection(
    assetName: String,
    photoRefs: List<String>,
    photoError: Boolean,
    cameraUnavailable: Boolean,
    photoStore: PhotoRepository?,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRemovePhoto: (String) -> Unit,
) {
    val fallbackName = stringResource(R.string.asset_detail_title_fallback)
    val displayName = assetName.trim().ifBlank { fallbackName }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(stringResource(R.string.asset_edit_photos_header))
        Text(
            text = stringResource(R.string.asset_edit_photos_free_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (photoRefs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                photoRefs.forEachIndexed { index, ref ->
                    val bitmap = rememberStoredPhoto(ref, photoStore, maxDimensionPx = 1024)
                    val description = stringResource(
                        R.string.asset_edit_photo_content_description,
                        displayName,
                        index + 1,
                        photoRefs.size,
                    )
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
                                        contentDescription = stringResource(
                                            R.string.asset_detail_photo_unavailable,
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onRemovePhoto(ref) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(48.dp)
                                .semantics {
                                    contentDescription = description
                                },
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_delete),
                                    contentDescription = stringResource(R.string.asset_edit_photo_remove),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onTakePhoto,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_camera), contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.asset_edit_take_photo))
            }
            OutlinedButton(
                onClick = onPickGallery,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_gallery), contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.asset_edit_pick_gallery))
            }
        }
        if (cameraUnavailable) {
            Text(
                text = stringResource(R.string.asset_edit_camera_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (photoError) {
            Text(
                text = stringResource(R.string.asset_edit_photo_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntervalsSection(
    intervals: List<IntervalDraft>,
    isUnlocked: Boolean,
    onAddInterval: () -> Unit,
    onRemoveInterval: (Int) -> Unit,
    onIntervalTaskChange: (Int, String) -> Unit,
    onIntervalMonthsChange: (Int, String) -> Unit,
    onIntervalMonthsPreset: (Int, Int) -> Unit,
    onIntervalLastDoneChange: (Int, String) -> Unit,
    onIntervalNextDueChange: (Int, String) -> Unit,
    onIntervalEnabledChange: (Int, Boolean) -> Unit,
    onOpenUnlock: () -> Unit,
) {
    val presets = listOf(3, 6, 12, 24)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(stringResource(R.string.asset_edit_intervals_header))
        Text(
            text = stringResource(R.string.reminder_recurrence_helper),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!isUnlocked) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_lock), contentDescription = null)
                        Text(
                            text = stringResource(R.string.asset_edit_intervals_locked),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenUnlock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.assets_unlock_action))
                    }
                }
            }
            intervals.forEach { draft ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            R.string.asset_edit_interval_summary,
                            stringResource(
                                R.string.asset_edit_interval_months_chip,
                                draft.intervalMonths.toIntOrNull() ?: 0,
                            ),
                            draft.taskLabel,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            return@Column
        }
        if (intervals.isEmpty()) {
            Text(
                text = stringResource(R.string.asset_edit_intervals_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        intervals.forEachIndexed { index, draft ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.asset_edit_interval_task_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onRemoveInterval(index) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.asset_edit_interval_remove),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draft.taskLabel,
                        onValueChange = { onIntervalTaskChange(index, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        isError = draft.taskError,
                        label = { Text(stringResource(R.string.asset_edit_interval_task_label)) },
                        placeholder = {
                            Text(stringResource(R.string.asset_edit_interval_task_placeholder))
                        },
                        supportingText = if (draft.taskError) {
                            {
                                Text(
                                    text = stringResource(R.string.asset_edit_interval_task_required),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    )
                    OutlinedTextField(
                        value = draft.intervalMonths,
                        onValueChange = { onIntervalMonthsChange(index, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        isError = draft.monthsError,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                        ),
                        label = { Text(stringResource(R.string.asset_edit_interval_months_label)) },
                        supportingText = if (draft.monthsError) {
                            {
                                Text(
                                    text = stringResource(R.string.asset_edit_interval_months_invalid),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        presets.forEach { months ->
                            val selected = draft.intervalMonths.trim() == months.toString()
                            FilterChip(
                                selected = selected,
                                onClick = { onIntervalMonthsPreset(index, months) },
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.asset_edit_interval_months_chip,
                                            months,
                                        ),
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    EaveDateField(
                        value = draft.lastDoneDate,
                        onValueChange = { onIntervalLastDoneChange(index, it) },
                        label = stringResource(R.string.asset_edit_interval_last_done_label),
                        isError = draft.lastDoneError,
                        errorText = stringResource(R.string.asset_edit_date_invalid),
                    )
                    EaveDateField(
                        value = draft.nextDueDate,
                        onValueChange = { onIntervalNextDueChange(index, it) },
                        label = stringResource(R.string.asset_edit_interval_next_due_label),
                        isError = draft.nextDueError,
                        errorText = stringResource(R.string.asset_edit_date_invalid),
                        supportingText = stringResource(R.string.asset_edit_interval_next_due_helper),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.asset_edit_interval_enabled_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = draft.enabled,
                            onCheckedChange = { onIntervalEnabledChange(index, it) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        }
        OutlinedButton(
            onClick = onAddInterval,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.asset_edit_interval_add))
        }
    }
}

@Preview(name = "Asset edit light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun AssetEditLightPreview() {
    PlayKilnTheme(darkTheme = false) {
        AssetEditScreen(
            state = AssetEditUiState(
                loaded = true,
                isNew = true,
                typeLabel = "Fridge",
                intervals = listOf(
                    IntervalDraft(taskLabel = "Replace water filter", intervalMonths = "6"),
                ),
            ),
            isUnlocked = true,
            onBack = {},
            onNameChange = {},
            onTypeChange = {},
            onMakeChange = {},
            onModelChange = {},
            onSerialChange = {},
            onInstallDateChange = {},
            onWarrantyEndChange = {},
            onTakePhoto = {},
            onPickGallery = {},
            onRemovePhoto = {},
            onAddInterval = {},
            onRemoveInterval = {},
            onIntervalTaskChange = { _, _ -> },
            onIntervalMonthsChange = { _, _ -> },
            onIntervalMonthsPreset = { _, _ -> },
            onIntervalLastDoneChange = { _, _ -> },
            onSave = {},
            onOpenUnlock = {},
        )
    }
}

@Preview(
    name = "Asset edit dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AssetEditDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        AssetEditScreen(
            state = AssetEditUiState(
                loaded = true,
                isNew = false,
                name = "Sump pump",
                typeLabel = "Sump pump",
                photoError = true,
            ),
            isUnlocked = false,
            onBack = {},
            onNameChange = {},
            onTypeChange = {},
            onMakeChange = {},
            onModelChange = {},
            onSerialChange = {},
            onInstallDateChange = {},
            onWarrantyEndChange = {},
            onTakePhoto = {},
            onPickGallery = {},
            onRemovePhoto = {},
            onAddInterval = {},
            onRemoveInterval = {},
            onIntervalTaskChange = { _, _ -> },
            onIntervalMonthsChange = { _, _ -> },
            onIntervalMonthsPreset = { _, _ -> },
            onIntervalLastDoneChange = { _, _ -> },
            onSave = {},
            onOpenUnlock = {},
        )
    }
}
