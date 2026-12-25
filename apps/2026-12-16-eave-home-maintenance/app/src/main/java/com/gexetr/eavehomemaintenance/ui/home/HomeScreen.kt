package com.gexetr.eavehomemaintenance.ui.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.domain.StoreRecovery
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.asset.FreeTierLimits
import com.gexetr.eavehomemaintenance.ui.components.BrandMark
import com.gexetr.eavehomemaintenance.ui.components.DueStatusPill
import com.gexetr.eavehomemaintenance.ui.components.EaveCardShape
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.EmptyState
import com.gexetr.eavehomemaintenance.ui.components.PillTone
import com.gexetr.eavehomemaintenance.ui.components.StatTile
import com.gexetr.eavehomemaintenance.ui.components.StatusPill
import com.gexetr.eavehomemaintenance.ui.components.formatIsoDate
import com.gexetr.eavehomemaintenance.ui.components.localizedDate
import com.gexetr.eavehomemaintenance.ui.components.serviceKindLabel
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import java.time.LocalDate

/**
 * The home route: collects the ViewModel's state, reloads the ledger whenever the screen resumes
 * or the unlock state changes, and maps the callbacks the app shell supplies.
 */
@Composable
fun HomeRoute(
    onOpenAsset: (String) -> Unit,
    onAddAsset: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenUnlock: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAbout: () -> Unit,
    isUnlocked: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    onLogServiceForAsset: (String) -> Unit = {},
    viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(
            ledger = LocalAppContainer.current.ledger,
            settingsStore = LocalAppContainer.current.settings,
        ),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isUnlocked) {
        viewModel.setUnlocked(isUnlocked)
        viewModel.refresh()
    }

    HomeScreen(
        state = state,
        isUnlocked = isUnlocked,
        hapticsEnabled = hapticsEnabled,
        onOpenAsset = onOpenAsset,
        onAddAsset = onAddAsset,
        onOpenReminders = onOpenReminders,
        onOpenExport = onOpenExport,
        onOpenUnlock = onOpenUnlock,
        onSettingsClick = onNavigateToSettings,
        onAboutClick = onNavigateToAbout,
        onDismissMessage = viewModel::dismissMessage,
        onQueryChange = viewModel::setQuery,
        onFilterChange = viewModel::setFilter,
        onSortChange = viewModel::setSort,
        onRestoreFromQuarantine = viewModel::restoreFromQuarantine,
        onStartFresh = viewModel::startFresh,
        onDismissRecovery = viewModel::dismissRecovery,
        onLogService = onLogServiceForAsset,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    isUnlocked: Boolean,
    hapticsEnabled: Boolean,
    onOpenAsset: (String) -> Unit,
    onAddAsset: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenUnlock: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
    onQueryChange: (String) -> Unit = {},
    onFilterChange: (HomeFilter) -> Unit = {},
    onSortChange: (HomeSort) -> Unit = {},
    onRestoreFromQuarantine: () -> Unit = {},
    onStartFresh: () -> Unit = {},
    onDismissRecovery: () -> Unit = {},
    onLogService: (String) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showAssetPicker by rememberSaveable { mutableStateOf(false) }
    var showStartFreshConfirm by rememberSaveable { mutableStateOf(false) }

    val onAddAssetClick: () -> Unit = {
        // The haptics preference changes what the app does at the primary action, not just how it
        // looks; reading it here keeps Settings honest.
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!isUnlocked && state.assets.size >= FreeTierLimits.MAX_FREE_ASSETS) {
            onOpenUnlock()
        } else {
            onAddAsset()
        }
    }

    val messageText = when (state.snackbarMessage) {
        HomeMessage.ASSET_LIMIT_REACHED -> stringResource(R.string.home_message_asset_limit)
        HomeMessage.RECOVERY_ACTION_FAILED -> stringResource(R.string.home_recovery_action_failed)
        null -> null
    }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onDismissMessage()
        }
    }

    if (showStartFreshConfirm) {
        AlertDialog(
            onDismissRequest = { showStartFreshConfirm = false },
            title = { Text(stringResource(R.string.home_recovery_start_fresh_confirm_title)) },
            text = { Text(stringResource(R.string.home_recovery_start_fresh_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStartFreshConfirm = false
                        onStartFresh()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.home_recovery_start_fresh))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showStartFreshConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showAssetPicker) {
        AlertDialog(
            onDismissRequest = { showAssetPicker = false },
            title = { Text(stringResource(R.string.home_log_service_pick_asset)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.assets.forEach { asset ->
                        TextButton(
                            onClick = {
                                showAssetPicker = false
                                onLogService(asset.id)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = asset.name.ifBlank { stringResource(R.string.home_asset_untitled) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showAssetPicker = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_root"),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            EaveTopBar(
                title = stringResource(R.string.component_brand_wordmark),
                actions = {
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.home_action_settings),
                        )
                    }
                    IconButton(
                        onClick = onAboutClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = stringResource(R.string.home_action_about),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            state.recovery?.let { recovery ->
                item(key = "recovery") {
                    RecoveryPanel(
                        recovery = recovery,
                        onRestore = onRestoreFromQuarantine,
                        onStartFreshRequest = { showStartFreshConfirm = true },
                        onDismiss = onDismissRecovery,
                    )
                }
            }
            item(key = "hero") {
                HomeHeroPanel(
                    state = state,
                    isUnlocked = isUnlocked,
                    onAddAsset = onAddAssetClick,
                    onExport = onOpenExport,
                    onUnlock = onOpenUnlock,
                    onLogService = if (state.assets.isNotEmpty()) {
                        { showAssetPicker = true }
                    } else {
                        null
                    },
                )
            }
            item(key = "due") {
                DueTasksSection(
                    state = state,
                    onOpenAsset = onOpenAsset,
                    onOpenReminders = onOpenReminders,
                )
            }
            item(key = "assets_controls") {
                AssetsControls(
                    state = state,
                    onQueryChange = onQueryChange,
                    onFilterChange = onFilterChange,
                    onSortChange = onSortChange,
                )
            }
            if (state.isLoaded && !isUnlocked && state.assetLimitReached) {
                item(key = "free_limit") {
                    FreeLimitNotice(onUnlock = onOpenUnlock)
                }
            }
            when {
                !state.isLoaded -> item(key = "loading") { LoadingRow() }
                state.assets.isEmpty() -> item(key = "empty") {
                    if (state.query.isNotBlank() || state.filter != HomeFilter.ALL) {
                        EmptyState(
                            title = stringResource(R.string.home_search_empty_title),
                            body = stringResource(R.string.home_search_empty_body),
                            iconRes = R.drawable.ic_search,
                            modifier = Modifier.testTag("home_filtered_empty_state"),
                        )
                    } else {
                        EmptyState(
                            title = stringResource(R.string.home_assets_empty_title),
                            body = stringResource(R.string.home_assets_empty_body),
                            iconRes = R.drawable.ic_home,
                            actionLabel = stringResource(R.string.home_add_first_asset),
                            onAction = onAddAssetClick,
                            modifier = Modifier
                                .testTag("home_empty_state"),
                        )
                    }
                }
                else -> items(
                    items = state.assets,
                    key = { asset -> "asset_${asset.id}" },
                ) { asset ->
                    AssetCard(
                        asset = asset,
                        onClick = { onOpenAsset(asset.id) },
                    )
                }
            }
            if (state.archivedAssets.isNotEmpty()) {
                item(key = "archived_header") {
                    SectionTitle(stringResource(R.string.home_section_archived_title))
                }
                items(
                    items = state.archivedAssets,
                    key = { asset -> "archived_${asset.id}" },
                ) { asset ->
                    AssetCard(
                        asset = asset,
                        onClick = { onOpenAsset(asset.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecoveryPanel(
    recovery: StoreRecovery,
    onRestore: () -> Unit,
    onStartFreshRequest: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val (title, body) = when (recovery) {
        is StoreRecovery.CorruptQuarantined -> stringResource(
            R.string.home_recovery_corrupt_title,
        ) to stringResource(
            R.string.home_recovery_corrupt_body,
            recovery.quarantineFileName,
        )
        is StoreRecovery.FutureSchemaVersion -> stringResource(
            R.string.home_recovery_future_title,
        ) to stringResource(
            R.string.home_recovery_future_body,
            recovery.version,
            recovery.preservedFileName,
        )
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recovery_panel"),
        shape = EaveCardShape,
        color = scheme.errorContainer.copy(alpha = 0.70f),
        contentColor = scheme.onErrorContainer,
        border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.50f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onErrorContainer,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onErrorContainer,
            )
            if (recovery is StoreRecovery.CorruptQuarantined) {
                Button(
                    onClick = onRestore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("recovery_restore"),
                    shape = EaveCardShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.error,
                        contentColor = scheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.home_recovery_restore))
                }
            }
            OutlinedButton(
                onClick = onStartFreshRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("recovery_start_fresh"),
                shape = EaveCardShape,
            ) {
                Text(stringResource(R.string.home_recovery_start_fresh))
            }
            if (recovery is StoreRecovery.FutureSchemaVersion) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.home_recovery_dismiss))
                }
            }
        }
    }
}

@Composable
private fun AssetsControls(
    state: HomeUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (HomeFilter) -> Unit,
    onSortChange: (HomeSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionTitle(stringResource(R.string.home_section_assets_title))
        if (state.archivedAssets.isEmpty() && state.assets.isEmpty() && !state.isLoaded) return@Column
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_search"),
            label = { Text(stringResource(R.string.home_search_label)) },
            singleLine = true,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (state.query.isNotBlank()) {
                    TextButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.home_search_clear))
                    }
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { sortMenuOpen = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("home_sort"),
                    shape = EaveCardShape,
                ) {
                    Text(
                        text = stringResource(
                            R.string.home_sort_button,
                            stringResource(sortLabelRes(state.sort)),
                        ),
                        maxLines = 2,
                    )
                }
                DropdownMenu(
                    expanded = sortMenuOpen,
                    onDismissRequest = { sortMenuOpen = false },
                ) {
                    HomeSort.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(stringResource(sortLabelRes(sort))) },
                            onClick = {
                                sortMenuOpen = false
                                onSortChange(sort)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HomeFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(stringResource(filterLabelRes(filter)), maxLines = 2) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

private fun filterLabelRes(filter: HomeFilter): Int = when (filter) {
    HomeFilter.ALL -> R.string.home_filter_all
    HomeFilter.OVERDUE -> R.string.home_filter_overdue
    HomeFilter.DUE_SOON -> R.string.home_filter_due_soon
    HomeFilter.WARRANTY_EXPIRING -> R.string.home_filter_warranty_expiring
}

private fun sortLabelRes(sort: HomeSort): Int = when (sort) {
    HomeSort.NAME -> R.string.home_sort_name
    HomeSort.RECENT_SERVICE -> R.string.home_sort_recent_service
    HomeSort.NEXT_DUE -> R.string.home_sort_next_due
    HomeSort.WARRANTY -> R.string.home_sort_warranty
}

@Composable
private fun HomeHeroPanel(
    state: HomeUiState,
    isUnlocked: Boolean,
    onAddAsset: () -> Unit,
    onExport: () -> Unit,
    onUnlock: () -> Unit,
    onLogService: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val defaultHomeLabel = stringResource(R.string.home_default_home_label)
    val homeLabel = state.homeLabel.trim().let { label ->
        if (label.isEmpty()) defaultHomeLabel else label
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp,
            bottomEnd = 28.dp,
            bottomStart = 8.dp,
        ),
        color = Color.Transparent,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.25f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            scheme.primaryContainer.copy(alpha = 0.85f),
                            scheme.surface,
                            scheme.tertiaryContainer.copy(alpha = 0.35f),
                        ),
                    ),
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BrandMark(size = 40.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_hero_kicker),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                        Text(
                            text = homeLabel,
                            style = MaterialTheme.typography.headlineMedium,
                            color = scheme.onSurface,
                        )
                    }
                }
                // The plan pill sits on its own line so a long Russian label or a large font size
                // cannot squeeze the hero title into a narrow column.
                if (isUnlocked) {
                    StatusPill(
                        text = stringResource(R.string.home_plan_unlocked),
                        tone = PillTone.OK,
                    )
                } else {
                    StatusPill(
                        text = stringResource(R.string.home_plan_free),
                        tone = PillTone.NEUTRAL,
                    )
                }

                Text(
                    text = stringResource(R.string.home_hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            value = state.assets.size.toString(),
                            label = stringResource(R.string.home_stat_assets),
                            tone = PillTone.ACCENT,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = state.overdueCount.toString(),
                            label = stringResource(R.string.home_stat_overdue),
                            tone = if (state.overdueCount > 0) PillTone.OVERDUE else PillTone.NEUTRAL,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            value = state.dueSoonCount.toString(),
                            label = stringResource(R.string.home_stat_due_soon),
                            tone = if (state.dueSoonCount > 0) PillTone.SOON else PillTone.NEUTRAL,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = state.warrantyExpiringCount.toString(),
                            label = stringResource(R.string.home_stat_warranty_expiring),
                            tone = if (state.warrantyExpiringCount > 0) PillTone.SOON else PillTone.NEUTRAL,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onAddAsset,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_asset"),
                        shape = EaveCardShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.home_add_asset))
                    }
                }

                if (onLogService != null) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onLogService,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_log_service"),
                            shape = EaveCardShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = scheme.primary,
                            ),
                            border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.55f)),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_wrench),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.home_log_service_action))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onExport,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = EaveCardShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = scheme.primary,
                        ),
                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.55f)),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_export),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.home_export_action))
                    }
                    if (!isUnlocked) {
                        OutlinedButton(
                            onClick = onUnlock,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = EaveCardShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = scheme.primary,
                            ),
                            border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.55f)),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_lock),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.home_unlock_action))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DueTasksSection(
    state: HomeUiState,
    onOpenAsset: (String) -> Unit,
    onOpenReminders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val upcoming = state.dueTasks.filter { it.dueDate != null }.take(4)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionTitle(stringResource(R.string.home_section_due_title))
        when {
            !state.isLoaded -> LoadingRow()
            upcoming.isEmpty() -> HintPanel(
                title = stringResource(R.string.home_section_due_empty_title),
                body = stringResource(R.string.home_section_due_empty_body),
            )
            else -> Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                upcoming.forEach { task ->
                    val status = DueDates.status(task.dueDate, today, state.dueSoonDays)
                    androidx.compose.runtime.key(task.id) {
                        DueTaskRow(
                            task = task,
                            status = status,
                            onClick = { onOpenAsset(task.assetId) },
                        )
                    }
                }
            }
        }
        TextButton(
            onClick = onOpenReminders,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("open_reminders"),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_reminder),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.home_view_all_reminders))
        }
    }
}

@Composable
private fun DueTaskRow(
    task: DueTask,
    status: DueStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val taskLabel = if (task.isWarranty) {
        stringResource(R.string.component_warranty_label)
    } else {
        task.taskLabel
    }
    val openLabel = stringResource(R.string.home_asset_open_description, taskLabel)
    val container = when (status) {
        DueStatus.OVERDUE -> scheme.errorContainer.copy(alpha = 0.60f)
        DueStatus.DUE_SOON -> scheme.tertiaryContainer.copy(alpha = 0.60f)
        DueStatus.SCHEDULED, DueStatus.NONE -> scheme.surface
    }
    val borderColor = when (status) {
        DueStatus.OVERDUE -> scheme.error.copy(alpha = 0.40f)
        DueStatus.DUE_SOON -> scheme.tertiary.copy(alpha = 0.40f)
        DueStatus.SCHEDULED, DueStatus.NONE -> scheme.outline.copy(alpha = 0.28f)
    }
    val dotColor = when (status) {
        DueStatus.OVERDUE -> scheme.error
        DueStatus.DUE_SOON -> scheme.tertiary
        DueStatus.SCHEDULED, DueStatus.NONE -> scheme.primary
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("due_task_${task.id}")
            .clickable(
                onClickLabel = openLabel,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomEnd = 16.dp,
            bottomStart = 4.dp,
        ),
        color = container,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (status == DueStatus.SCHEDULED || status == DueStatus.NONE) 1.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(dotColor, CircleShape),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = taskLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
                Text(
                    text = task.assetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                if (task.dueDate != null) {
                    Text(
                        text = localizedDate(task.dueDate.toString()),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            DueStatusPill(status)
        }
    }
}

@Composable
private fun AssetCard(
    asset: HomeAssetUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val untitled = stringResource(R.string.home_asset_untitled)
    val displayName = asset.name.trim().let { name ->
        if (name.isEmpty()) untitled else name
    }
    val openLabel = stringResource(R.string.home_asset_open_description, displayName)
    val warrantyLabel = stringResource(R.string.component_warranty_label)
    val nextTaskLabel = if (asset.nextTaskIsWarranty) {
        warrantyLabel
    } else {
        asset.nextTaskLabel.orEmpty()
    }
    val modelLine = listOf(asset.make.trim(), asset.model.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" ")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("asset_card_${asset.id}")
            .clickable(
                onClickLabel = openLabel,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = EaveCardShape,
        color = scheme.surface,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                    )
                    if (asset.typeLabel.isNotBlank()) {
                        Text(
                            text = asset.typeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                        )
                    }
                }
                if (asset.archived) {
                    StatusPill(
                        text = stringResource(R.string.home_asset_archived_pill),
                        tone = PillTone.NEUTRAL,
                    )
                } else {
                    DueStatusPill(asset.nextDueStatus)
                }
            }
            if (modelLine.isNotEmpty()) {
                Text(
                    text = modelLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (asset.location.isNotBlank()) {
                Text(
                    text = stringResource(R.string.home_asset_location_format, asset.location),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (asset.serial.isNotBlank()) {
                Text(
                    text = stringResource(
                        R.string.home_asset_serial_format,
                        shortSerial(asset.serial),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (!asset.warrantyEnd.isNullOrBlank()) {
                Text(
                    text = stringResource(
                        R.string.home_asset_warranty_format,
                        formatIsoDate(asset.warrantyEnd),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (asset.lastServiceDate != null && asset.lastServiceKind != null) {
                Text(
                    text = stringResource(
                        R.string.home_asset_last_service_format,
                        localizedDate(asset.lastServiceDate),
                        serviceKindLabel(asset.lastServiceKind),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (!asset.archived && asset.nextTaskLabel != null && asset.nextDueDate != null &&
                asset.nextDueStatus != DueStatus.NONE
            ) {
                Text(
                    text = stringResource(
                        R.string.home_asset_next_task_format,
                        nextTaskLabel,
                        localizedDate(asset.nextDueDate.toString()),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = when (asset.nextDueStatus) {
                        DueStatus.OVERDUE -> scheme.error
                        DueStatus.DUE_SOON -> scheme.tertiary
                        DueStatus.SCHEDULED, DueStatus.NONE -> scheme.onSurfaceVariant
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun FreeLimitNotice(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("free_limit_notice"),
        shape = EaveCardShape,
        color = scheme.tertiaryContainer.copy(alpha = 0.60f),
        contentColor = scheme.onTertiaryContainer,
        border = BorderStroke(1.dp, scheme.tertiary.copy(alpha = 0.38f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    tint = scheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.home_free_limit_short),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(R.string.home_free_limit_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onTertiaryContainer,
            )
            Button(
                onClick = onUnlock,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = EaveCardShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.tertiary,
                    contentColor = scheme.onTertiary,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_unlock_action))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .heightIn(min = 18.dp)
                .background(scheme.primary, RoundedCornerShape(2.dp)),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun HintPanel(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = scheme.secondaryContainer.copy(alpha = 0.50f),
        contentColor = scheme.onSecondaryContainer,
        border = BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = scheme.onSecondaryContainer,
                modifier = Modifier.size(24.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSecondaryContainer,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun LoadingRow(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = scheme.surfaceVariant.copy(alpha = 0.45f),
        contentColor = scheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_history),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.component_loading),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Shortens long serial numbers for the card while keeping the distinguishing tail. */
internal fun shortSerial(serial: String): String {
    val trimmed = serial.trim()
    return if (trimmed.length <= 8) trimmed else "\u2026" + trimmed.takeLast(6)
}

private fun previewState(assetLimitReached: Boolean = false): HomeUiState = HomeUiState(
    isLoaded = true,
    homeLabel = "Maple Street House",
    assets = listOf(
        HomeAssetUi(
            id = "a1",
            name = "Kitchen fridge",
            typeLabel = "Refrigerator",
            make = "Nordic",
            model = "Fresh 400",
            serial = "FR-2291-88413",
            location = "Kitchen",
            warrantyEnd = "2027-04-18",
            nextDueDate = LocalDate.of(2026, 12, 20),
            nextTaskLabel = "Replace water filter",
            nextDueStatus = DueStatus.DUE_SOON,
            entryCount = 5,
        ),
        HomeAssetUi(
            id = "a2",
            name = "Basement sump pump",
            typeLabel = "Sump pump",
            make = "Titan",
            model = "SP-60",
            serial = "SP-00231",
            nextDueDate = LocalDate.of(2026, 12, 1),
            nextTaskLabel = "Test float switch",
            nextDueStatus = DueStatus.OVERDUE,
            entryCount = 3,
        ),
        HomeAssetUi(
            id = "a3",
            name = "Roof",
            typeLabel = "Roofing",
            nextDueStatus = DueStatus.NONE,
        ),
    ),
    dueTasks = listOf(
        DueTask(
            id = "i1",
            assetId = "a2",
            assetName = "Basement sump pump",
            taskLabel = "Test float switch",
            dueDate = LocalDate.of(2026, 12, 1),
        ),
        DueTask(
            id = "i2",
            assetId = "a1",
            assetName = "Kitchen fridge",
            taskLabel = "Replace water filter",
            dueDate = LocalDate.of(2026, 12, 20),
        ),
    ),
    overdueCount = 1,
    dueSoonCount = 1,
    warrantyExpiringCount = 1,
    entriesCount = 8,
    dueSoonDays = 30,
    assetLimitReached = assetLimitReached,
)

@Preview(name = "Home light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun HomeScreenLightPreview() {
    PlayKilnTheme(darkTheme = false) {
        HomeScreen(
            state = previewState(),
            isUnlocked = true,
            hapticsEnabled = false,
            onOpenAsset = {},
            onAddAsset = {},
            onOpenReminders = {},
            onOpenExport = {},
            onOpenUnlock = {},
            onSettingsClick = {},
            onAboutClick = {},
            onDismissMessage = {},
        )
    }
}

@Preview(
    name = "Home dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HomeScreenDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        HomeScreen(
            state = previewState(assetLimitReached = true),
            isUnlocked = false,
            hapticsEnabled = false,
            onOpenAsset = {},
            onAddAsset = {},
            onOpenReminders = {},
            onOpenExport = {},
            onOpenUnlock = {},
            onSettingsClick = {},
            onAboutClick = {},
            onDismissMessage = {},
        )
    }
}
