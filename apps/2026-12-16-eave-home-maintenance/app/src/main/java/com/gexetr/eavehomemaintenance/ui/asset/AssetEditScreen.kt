package com.gexetr.eavehomemaintenance.ui.asset

import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.EmptyState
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

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success -> viewModel.onCameraResult(success) }
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.addPhotoFromUri(uri)
    }

    LaunchedEffect(state.savedAssetId) {
        state.savedAssetId?.let(onSaved)
    }

    AssetEditScreen(
        state = state,
        isUnlocked = isUnlocked,
        photoStore = photoStore,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onTypeChange = viewModel::onTypeChange,
        onMakeChange = viewModel::onMakeChange,
        onModelChange = viewModel::onModelChange,
        onSerialChange = viewModel::onSerialChange,
        onInstallDateChange = viewModel::onInstallDateChange,
        onWarrantyEndChange = viewModel::onWarrantyEndChange,
        onTakePhoto = {
            if (!isUnlocked) {
                onOpenUnlock()
            } else {
                viewModel.newCameraUri()?.let(cameraLauncher::launch)
            }
        },
        onPickGallery = {
            if (!isUnlocked) {
                onOpenUnlock()
            } else {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }
        },
        onRemovePhoto = viewModel::removePhoto,
        onAddInterval = {
            if (!isUnlocked) onOpenUnlock() else viewModel.addInterval()
        },
        onRemoveInterval = viewModel::removeInterval,
        onIntervalTaskChange = viewModel::onIntervalTaskChange,
        onIntervalMonthsChange = viewModel::onIntervalMonthsChange,
        onIntervalMonthsPreset = viewModel::setIntervalMonthsPreset,
        onIntervalLastDoneChange = viewModel::onIntervalLastDoneChange,
        onSave = { defaultHomeLabel -> viewModel.save(defaultHomeLabel) },
        onOpenUnlock = onOpenUnlock,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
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
) {
    val defaultHomeLabel = stringResource(R.string.asset_edit_default_home_label)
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
                onBack = onBack,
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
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
                        .heightIn(min = 56.dp),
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
                            onClick = {
                                onTypeChange(if (selected) "" else suggestion)
                            },
                            label = { Text(suggestion) },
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
                    value = state.installDate,
                    onValueChange = onInstallDateChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    singleLine = true,
                    isError = state.installDateError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    label = { Text(stringResource(R.string.asset_edit_install_date_label)) },
                    supportingText = if (state.installDateError) {
                        {
                            Text(
                                text = stringResource(R.string.asset_edit_date_invalid),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        null
                    },
                )
                OutlinedTextField(
                    value = state.warrantyEnd,
                    onValueChange = onWarrantyEndChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    singleLine = true,
                    isError = state.warrantyEndError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    label = { Text(stringResource(R.string.asset_edit_warranty_end_label)) },
                    supportingText = if (state.warrantyEndError) {
                        {
                            Text(
                                text = stringResource(R.string.asset_edit_date_invalid),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        null
                    },
                )

                PhotosSection(
                    photoRefs = state.photoRefs,
                    photoError = state.photoError,
                    isUnlocked = isUnlocked,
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
                    onClick = { onSave(defaultHomeLabel) },
                    enabled = state.loaded && !state.saving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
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
    photoRefs: List<String>,
    photoError: Boolean,
    isUnlocked: Boolean,
    photoStore: PhotoRepository?,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRemovePhoto: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(stringResource(R.string.asset_edit_photos_header))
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
                        text = stringResource(R.string.asset_edit_photos_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (photoRefs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                photoRefs.forEachIndexed { index, ref ->
                    val bitmap = rememberStoredPhoto(ref, photoStore)
                    val description = stringResource(
                        R.string.asset_edit_photo_content_description,
                        index + 1,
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
                                        contentDescription = description,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onRemovePhoto(ref) },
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
    onOpenUnlock: () -> Unit,
) {
    val presets = listOf(3, 6, 12, 24)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(stringResource(R.string.asset_edit_intervals_header))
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
                            R.string.asset_edit_interval_months_chip,
                            draft.intervalMonths.toIntOrNull() ?: 0,
                        ) + " · " + draft.taskLabel,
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
                        IconButton(onClick = { onRemoveInterval(index) }) {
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
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draft.lastDoneDate,
                        onValueChange = { onIntervalLastDoneChange(index, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        singleLine = true,
                        isError = draft.lastDoneError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        label = { Text(stringResource(R.string.asset_edit_interval_last_done_label)) },
                        supportingText = if (draft.lastDoneError) {
                            {
                                Text(
                                    text = stringResource(R.string.asset_edit_date_invalid),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    )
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
