package com.gexetr.eavehomemaintenance.ui.asset

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.ui.asset.FreeTierLimits
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.EmptyState
import com.gexetr.eavehomemaintenance.ui.components.PillTone
import com.gexetr.eavehomemaintenance.ui.components.ServiceSpine
import com.gexetr.eavehomemaintenance.ui.components.StatTile
import com.gexetr.eavehomemaintenance.ui.components.StatusPill
import com.gexetr.eavehomemaintenance.ui.components.localizedDate
import com.gexetr.eavehomemaintenance.ui.components.rememberEaveHaptics
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme

/**
 * Decodes an app-private photo ref off the main thread into a sampled [ImageBitmap], or null when
 * the file is absent/unreadable. Decoding never happens inside composition.
 */
@Composable
internal fun rememberStoredPhoto(
    ref: String?,
    photoStore: PhotoRepository?,
    maxDimensionPx: Int = com.gexetr.eavehomemaintenance.data.PhotoDecode.DEFAULT_MAX_DIMENSION_PX,
): ImageBitmap? {
    val file = remember(ref, photoStore) {
        if (ref == null || photoStore == null) {
            null
        } else {
            photoStore.fileFor(ref)?.takeIf { it.isFile }
        }
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = file, key2 = maxDimensionPx) {
        value = if (file == null) {
            null
        } else {
            runCatching {
                com.gexetr.eavehomemaintenance.data.PhotoDecode
                    .decodeSampledAsync(file, maxDimensionPx)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable
internal fun dueStatusLabel(status: DueStatus): String = stringResource(
    when (status) {
        DueStatus.NONE -> R.string.due_status_none
        DueStatus.SCHEDULED -> R.string.due_status_scheduled
        DueStatus.DUE_SOON -> R.string.due_status_due_soon
        DueStatus.OVERDUE -> R.string.due_status_overdue
    },
)

internal fun dueStatusTone(status: DueStatus): PillTone = when (status) {
    DueStatus.NONE -> PillTone.NEUTRAL
    DueStatus.SCHEDULED -> PillTone.OK
    DueStatus.DUE_SOON -> PillTone.SOON
    DueStatus.OVERDUE -> PillTone.OVERDUE
}

@Composable
fun AssetRoute(
    assetId: String,
    isUnlocked: Boolean,
    onBack: () -> Unit,
    onEditAsset: (String) -> Unit,
    onAddEntry: (String) -> Unit,
    onEditEntry: (assetId: String, entryId: String) -> Unit,
    onOpenUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val viewModel: AssetViewModel = viewModel(
        key = "asset-$assetId",
        factory = AssetViewModel.factory(
            assetId = assetId,
            ledger = container.ledger,
            reminders = container.reminders,
            settings = container.settings,
            photos = container.photos,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val photoStore = container.photos
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    AssetScreen(
        state = state,
        isUnlocked = isUnlocked,
        onBack = onBack,
        onEdit = { onEditAsset(assetId) },
        onAddEntry = { onAddEntry(assetId) },
        onEditEntry = { entry -> onEditEntry(assetId, entry.id) },
        onDeleteRequest = viewModel::requestDelete,
        onDeleteConfirm = viewModel::confirmDelete,
        onDeleteDismiss = viewModel::dismissDeleteConfirm,
        onUndoDelete = viewModel::undoDelete,
        onMessageConsumed = viewModel::messageConsumed,
        onOpenUnlock = onOpenUnlock,
        photoStore = photoStore,
        onArchiveToggle = { viewModel.setArchived(state.asset?.archivedAt == null) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssetScreen(
    state: AssetDetailUiState,
    isUnlocked: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (ServiceEntry) -> Unit,
    onDeleteRequest: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    onUndoDelete: () -> Unit,
    onMessageConsumed: () -> Unit,
    onOpenUnlock: () -> Unit,
    modifier: Modifier = Modifier,
    photoStore: PhotoRepository? = null,
    onArchiveToggle: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val performHaptic = rememberEaveHaptics()
    var fullscreenRef by rememberSaveable { mutableStateOf<String?>(null) }
    val asset = state.asset
    val deletedSnackbar = stringResource(R.string.asset_detail_deleted_snackbar)
    val restoredSnackbar = stringResource(R.string.asset_detail_restored_snackbar)
    val archivedSnackbar = stringResource(R.string.asset_detail_archived_snackbar)
    val unarchivedSnackbar = stringResource(R.string.asset_detail_unarchived_snackbar)
    val saveFailedSnackbar = stringResource(R.string.save_failed)
    val undoLabel = stringResource(R.string.assets_undo)

    LaunchedEffect(state.message) {
        when (state.message) {
            AssetDetailMessage.DELETED -> {
                val result = snackbarHostState.showSnackbar(
                    message = deletedSnackbar,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    onUndoDelete()
                } else {
                    onMessageConsumed()
                }
            }
            AssetDetailMessage.RESTORED -> {
                snackbarHostState.showSnackbar(message = restoredSnackbar)
                onMessageConsumed()
            }
            AssetDetailMessage.ARCHIVED -> {
                val result = snackbarHostState.showSnackbar(
                    message = archivedSnackbar,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) onArchiveToggle()
                onMessageConsumed()
            }
            AssetDetailMessage.UNARCHIVED -> {
                snackbarHostState.showSnackbar(message = unarchivedSnackbar)
                onMessageConsumed()
            }
            AssetDetailMessage.SAVE_FAILED -> {
                snackbarHostState.showSnackbar(message = saveFailedSnackbar)
                onMessageConsumed()
            }
            null -> Unit
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            EaveTopBar(
                title = asset?.name ?: stringResource(R.string.asset_detail_title_fallback),
                onBack = onBack,
                actions = {
                    if (asset != null) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.asset_detail_edit),
                            )
                        }
                        IconButton(onClick = onDeleteRequest) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.asset_detail_delete),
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
            asset == null && state.canUndoDelete -> {
                Box(
                    modifier = contentModifier.padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.asset_detail_deleted_title),
                        body = stringResource(R.string.asset_detail_deleted_body),
                        iconRes = R.drawable.ic_delete,
                        actionLabel = stringResource(R.string.assets_undo),
                        onAction = onUndoDelete,
                    )
                }
            }
            asset == null -> {
                Box(
                    modifier = contentModifier.padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.asset_detail_missing_title),
                        body = stringResource(R.string.asset_detail_missing_body),
                        iconRes = R.drawable.ic_wrench,
                        actionLabel = stringResource(R.string.asset_detail_go_back),
                        onAction = onBack,
                    )
                }
            }
            else -> {
                AssetDetailContent(
                    asset = asset,
                    state = state,
                    isUnlocked = isUnlocked,
                    photoStore = photoStore,
                    onAddEntry = onAddEntry,
                    onEditEntry = onEditEntry,
                    onOpenUnlock = onOpenUnlock,
                    onArchiveToggle = onArchiveToggle,
                    onPhotoClick = { ref -> fullscreenRef = ref },
                    modifier = contentModifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
    }

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = onDeleteDismiss,
            title = { Text(stringResource(R.string.asset_detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.asset_detail_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        performHaptic(HapticFeedbackType.LongPress)
                        onDeleteConfirm()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.asset_detail_delete_confirm_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDeleteDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    val activeFullscreen = fullscreenRef
    if (activeFullscreen != null) {
        val bitmap = rememberStoredPhoto(activeFullscreen, photoStore)
        val fullscreenFallbackName = stringResource(R.string.asset_detail_title_fallback)
        val fullscreenDisplayName = asset?.name?.trim()?.ifBlank { fullscreenFallbackName }
            ?: fullscreenFallbackName
        val fullscreenRefs = asset?.photoRefs ?: emptyList()
        val fullscreenIndex = fullscreenRefs.indexOf(activeFullscreen)
        val fullscreenDescription = stringResource(
            R.string.asset_detail_photo_fullscreen_description,
            fullscreenDisplayName,
            if (fullscreenIndex >= 0) fullscreenIndex + 1 else 1,
            fullscreenRefs.size.takeIf { it > 0 } ?: 1,
        )
        Dialog(onDismissRequest = { fullscreenRef = null }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = fullscreenDescription,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(MaterialTheme.shapes.medium),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_photo),
                                contentDescription = fullscreenDescription,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    }
                    TextButton(
                        onClick = { fullscreenRef = null },
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.asset_detail_close_photo))
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetDetailContent(
    asset: Asset,
    state: AssetDetailUiState,
    isUnlocked: Boolean,
    photoStore: PhotoRepository?,
    onAddEntry: () -> Unit,
    onEditEntry: (ServiceEntry) -> Unit,
    onOpenUnlock: () -> Unit,
    onArchiveToggle: () -> Unit,
    onPhotoClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        AssetHero(asset = asset, state = state)
        DetailCard(asset = asset)
        OutlinedButton(
            onClick = onArchiveToggle,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(
                    if (asset.archivedAt == null) {
                        R.string.asset_detail_archive_action
                    } else {
                        R.string.asset_detail_unarchive_action
                    },
                ),
            )
        }
        AssetPhotos(
            assetName = asset.name,
            photoRefs = asset.photoRefs,
            photoStore = photoStore,
            onPhotoClick = onPhotoClick,
        )
        AnimatedVisibility(visible = !isUnlocked) {
            FreeTierPanel(
                hasReachedEntryLimit = state.entries.size >= FreeTierLimits.MAX_FREE_ENTRIES,
                onOpenUnlock = onOpenUnlock,
            )
        }
        Button(
            onClick = onAddEntry,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("asset_add_entry"),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.asset_detail_add_entry))
        }
        Text(
            text = stringResource(R.string.asset_detail_service_history),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        AnimatedContent(targetState = state.entries.isEmpty(), label = "service-history") { empty ->
            if (empty) {
                EmptyState(
                    title = stringResource(R.string.asset_detail_empty_title),
                    body = stringResource(R.string.asset_detail_empty_body),
                    iconRes = R.drawable.ic_history,
                    actionLabel = stringResource(R.string.asset_detail_add_entry),
                    onAction = onAddEntry,
                )
            } else {
                ServiceSpine(entries = state.entries, onEntryClick = onEditEntry)
            }
        }
        Spacer(Modifier.heightIn(min = 8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetHero(asset: Asset, state: AssetDetailUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ),
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_wrench),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(28.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (asset.typeLabel.isNotBlank()) {
                        Text(
                            text = asset.typeLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusPill(
                    text = dueStatusLabel(state.nextDueStatus),
                    tone = dueStatusTone(state.nextDueStatus),
                )
                if (state.warrantyStatus != DueStatus.NONE) {
                    StatusPill(
                        text = stringResource(
                            R.string.due_status_warranty,
                            dueStatusLabel(state.warrantyStatus),
                        ),
                        tone = dueStatusTone(state.warrantyStatus),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatTile(
                    value = stringResource(
                        R.string.asset_detail_stat_entries_value,
                        state.entries.size,
                    ),
                    label = stringResource(R.string.asset_detail_stat_entries),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = localizedDate(state.nextDueTask?.dueDate?.toString()),
                    label = stringResource(R.string.asset_detail_stat_next_due),
                    tone = dueStatusTone(state.nextDueStatus),
                    modifier = Modifier.weight(1f),
                )
            }
            state.lastService?.let { last ->
                Text(
                    text = stringResource(
                        R.string.asset_detail_last_service_format,
                        localizedDate(last.date),
                        com.gexetr.eavehomemaintenance.ui.components.serviceKindLabel(last.kind),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (asset.archivedAt != null) {
                StatusPill(
                    text = stringResource(R.string.asset_detail_archived_pill),
                    tone = PillTone.NEUTRAL,
                )
            }
        }
    }
}

@Composable
private fun DetailCard(asset: Asset) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.asset_detail_details_header),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            DetailRow(
                label = stringResource(R.string.asset_detail_type_label),
                value = asset.typeLabel.ifBlank { stringResource(R.string.asset_detail_not_set) },
            )
            if (asset.make.isNotBlank()) {
                DetailRow(
                    label = stringResource(R.string.asset_detail_make_label),
                    value = asset.make,
                )
            }
            if (asset.model.isNotBlank()) {
                DetailRow(
                    label = stringResource(R.string.asset_detail_model_label),
                    value = asset.model,
                )
            }
            if (asset.serial.isNotBlank()) {
                DetailRow(
                    label = stringResource(R.string.asset_detail_serial_label),
                    value = asset.serial,
                )
            }
            if (asset.location.isNotBlank()) {
                DetailRow(
                    label = stringResource(R.string.asset_detail_location_label),
                    value = asset.location,
                )
            }
            if (asset.notes.isNotBlank()) {
                DetailRow(
                    label = stringResource(R.string.asset_detail_notes_label),
                    value = asset.notes,
                )
            }
            DetailRow(
                label = stringResource(R.string.asset_detail_installed_label),
                value = asset.installDate?.let { localizedDate(it) }
                    ?: stringResource(R.string.asset_detail_not_set),
            )
            DetailRow(
                label = stringResource(R.string.asset_detail_warranty_label),
                value = asset.warrantyEnd?.let { localizedDate(it) }
                    ?: stringResource(R.string.asset_detail_not_set),
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AssetPhotos(
    assetName: String,
    photoRefs: List<String>,
    photoStore: PhotoRepository?,
    onPhotoClick: (String) -> Unit,
) {
    val fallbackName = stringResource(R.string.asset_detail_title_fallback)
    val displayName = assetName.trim().ifBlank { fallbackName }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.asset_detail_photos_header),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (photoRefs.isEmpty()) {
            Text(
                text = stringResource(R.string.asset_detail_photos_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                photoRefs.forEachIndexed { index, ref ->
                    val bitmap = rememberStoredPhoto(ref, photoStore)
                    val description = stringResource(
                        R.string.asset_detail_photo_content_description,
                        displayName,
                        index + 1,
                        photoRefs.size,
                    )
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(132.dp, 99.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .semantics { contentDescription = description }
                            .clickable { onPhotoClick(ref) },
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = null,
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
                }
            }
        }
    }
}

@Composable
private fun FreeTierPanel(
    hasReachedEntryLimit: Boolean,
    onOpenUnlock: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(painterResource(R.drawable.ic_lock), contentDescription = null)
                Text(
                    text = stringResource(
                        if (hasReachedEntryLimit) {
                            R.string.asset_detail_free_entry_new_limit_note
                        } else {
                            R.string.asset_detail_free_entry_note
                        },
                    ),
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
                Text(stringResource(R.string.asset_detail_unlock_action))
            }
        }
    }
}

@Preview(name = "Asset detail light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun AssetScreenLightPreview() {
    PlayKilnTheme(darkTheme = false) {
        AssetScreen(
            state = AssetDetailUiState(
                loaded = true,
                asset = Asset(
                    id = "a1",
                    homeId = "h1",
                    name = "Kitchen fridge",
                    typeLabel = "Fridge",
                    make = "Acme",
                    model = "X100",
                    serial = "SN-42",
                    installDate = "2024-03-12",
                    warrantyEnd = "2027-03-12",
                ),
                entries = listOf(
                    ServiceEntry(
                        id = "e1",
                        assetId = "a1",
                        date = "2026-11-02",
                        kind = ServiceKind.FILTER_CHANGE,
                        cost = 24.5,
                        vendor = "Local plumbing",
                        note = "Replaced filter",
                    ),
                ),
                nextDueStatus = DueStatus.DUE_SOON,
                warrantyStatus = DueStatus.SCHEDULED,
            ),
            isUnlocked = false,
            onBack = {},
            onEdit = {},
            onAddEntry = {},
            onEditEntry = {},
            onDeleteRequest = {},
            onDeleteConfirm = {},
            onDeleteDismiss = {},
            onUndoDelete = {},
            onMessageConsumed = {},
            onOpenUnlock = {},
        )
    }
}

@Preview(
    name = "Asset detail dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AssetScreenDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        AssetScreen(
            state = AssetDetailUiState(
                loaded = true,
                asset = Asset(
                    id = "a1",
                    homeId = "h1",
                    name = "Sump pump",
                    typeLabel = "Sump pump",
                    make = "Acme",
                    model = "P-2",
                ),
                nextDueStatus = DueStatus.OVERDUE,
                warrantyStatus = DueStatus.OVERDUE,
            ),
            isUnlocked = true,
            onBack = {},
            onEdit = {},
            onAddEntry = {},
            onEditEntry = {},
            onDeleteRequest = {},
            onDeleteConfirm = {},
            onDeleteDismiss = {},
            onUndoDelete = {},
            onMessageConsumed = {},
            onOpenUnlock = {},
        )
    }
}
