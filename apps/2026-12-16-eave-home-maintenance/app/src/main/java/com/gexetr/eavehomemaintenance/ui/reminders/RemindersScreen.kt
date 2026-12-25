package com.gexetr.eavehomemaintenance.ui.reminders

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.asset.dueStatusLabel
import com.gexetr.eavehomemaintenance.ui.asset.dueStatusTone
import com.gexetr.eavehomemaintenance.ui.components.EaveDateField
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.EmptyState
import com.gexetr.eavehomemaintenance.ui.components.PillTone
import com.gexetr.eavehomemaintenance.ui.components.StatusPill
import com.gexetr.eavehomemaintenance.ui.components.localizedDate
import com.gexetr.eavehomemaintenance.ui.components.rememberEaveHaptics
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import java.time.LocalDate
import java.util.Locale

private fun notificationsAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
fun RemindersRoute(
    isUnlocked: Boolean,
    onBack: () -> Unit,
    onOpenAsset: (String) -> Unit,
    onOpenUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = LocalAppContainer.current
    val viewModel: RemindersViewModel = viewModel(
        factory = RemindersViewModel.factory(
            ledger = container.ledger,
            reminders = container.reminders,
            settings = container.settings,
        ),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var permissionGranted by remember { mutableStateOf(notificationsAllowed(context)) }
    var permissionPermanentlyDenied by remember { mutableStateOf(false) }

    LaunchedEffect(isUnlocked) { viewModel.setUnlocked(isUnlocked) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted || notificationsAllowed(context)
        if (!permissionGranted) {
            val activity = context.findActivity()
            permissionPermanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
        } else {
            permissionPermanentlyDenied = false
        }
        viewModel.reload()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = notificationsAllowed(context)
                permissionGranted = allowed
                viewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    RemindersScreen(
        state = state,
        isUnlocked = isUnlocked,
        notificationsAllowed = permissionGranted,
        notificationsPermanentlyDenied = permissionPermanentlyDenied,
        onBack = onBack,
        onOpenAsset = onOpenAsset,
        onOpenUnlock = onOpenUnlock,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionPermanentlyDenied) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openNotificationSettings(context)
            }
        },
        onAddInterval = viewModel::openNewIntervalEditor,
        onEditInterval = viewModel::openEditInterval,
        onCompleteInterval = viewModel::completeInterval,
        onSnoozeInterval = viewModel::snoozeInterval,
        onToggleInterval = viewModel::toggleIntervalEnabled,
        onRequestDeleteInterval = viewModel::requestDeleteInterval,
        onUndo = viewModel::undo,
        onDiscardUndo = viewModel::discardUndo,
        onMessageConsumed = viewModel::messageConsumed,
        onEditorChange = viewModel::updateEditor,
        onSaveEditor = viewModel::saveEditor,
        onCloseEditor = viewModel::closeEditor,
        onConfirmDelete = viewModel::confirmDeleteInterval,
        onDismissDelete = viewModel::dismissDeleteInterval,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    state: RemindersUiState,
    isUnlocked: Boolean,
    notificationsAllowed: Boolean,
    onBack: () -> Unit,
    onOpenAsset: (String) -> Unit,
    onOpenUnlock: () -> Unit,
    onRequestNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsPermanentlyDenied: Boolean = false,
    onAddInterval: () -> Unit = {},
    onEditInterval: (String) -> Unit = {},
    onCompleteInterval: (String) -> Unit = {},
    onSnoozeInterval: (String) -> Unit = {},
    onToggleInterval: (String) -> Unit = {},
    onRequestDeleteInterval: (String) -> Unit = {},
    onUndo: () -> Unit = {},
    onDiscardUndo: () -> Unit = {},
    onMessageConsumed: () -> Unit = {},
    onEditorChange: ((IntervalEditorState) -> IntervalEditorState) -> Unit = {},
    onSaveEditor: () -> Unit = {},
    onCloseEditor: () -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onDismissDelete: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val performHaptic = rememberEaveHaptics()
    val undoLabel = stringResource(R.string.assets_undo)
    val messageText = remindersMessageText(state.message)

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        if (messageText != null) {
            val offersUndo = state.canUndo && (message == RemindersMessage.COMPLETED || message == RemindersMessage.DELETED)
            val result = snackbarHostState.showSnackbar(
                message = messageText,
                actionLabel = if (offersUndo) undoLabel else null,
                duration = if (offersUndo) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            onMessageConsumed()
            if (offersUndo) {
                if (result == SnackbarResult.ActionPerformed) onUndo() else onDiscardUndo()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            EaveTopBar(
                title = stringResource(R.string.reminders_title),
                onBack = onBack,
                actions = {
                    if (isUnlocked) {
                        IconButton(
                            onClick = onAddInterval,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = stringResource(R.string.reminders_add_task),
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
        Column(
            modifier = contentModifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!isUnlocked) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_lock), contentDescription = null)
                            Text(
                                text = stringResource(R.string.reminders_locked_title),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = stringResource(R.string.reminders_locked_body),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = onOpenUnlock,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.reminders_unlock_action))
                        }
                    }
                }
            } else {
                NotificationsCard(
                    notificationsAllowed = notificationsAllowed,
                    permanentlyDenied = notificationsPermanentlyDenied,
                    onRequestNotifications = onRequestNotifications,
                )
            }

            AnimatedContent(
                targetState = state.totalTasks == 0,
                label = "reminders-empty",
            ) { empty ->
                if (empty) {
                    EmptyState(
                        title = stringResource(
                            if (isUnlocked) R.string.reminders_empty_title else R.string.reminders_locked_title,
                        ),
                        body = stringResource(
                            if (isUnlocked) R.string.reminders_empty_body else R.string.reminders_locked_body,
                        ),
                        iconRes = if (isUnlocked) R.drawable.ic_reminder else R.drawable.ic_lock,
                        actionLabel = if (isUnlocked) {
                            stringResource(R.string.reminders_empty_action)
                        } else {
                            stringResource(R.string.reminders_unlock_action)
                        },
                        onAction = if (isUnlocked) onAddInterval else onOpenUnlock,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        state.sections.forEach { section ->
                            ReminderSectionBlock(
                                section = section,
                                isUnlocked = isUnlocked,
                                onOpenAsset = onOpenAsset,
                                onEditInterval = onEditInterval,
                                onCompleteInterval = {
                                    performHaptic(HapticFeedbackType.LongPress)
                                    onCompleteInterval(it)
                                },
                                onSnoozeInterval = onSnoozeInterval,
                                onToggleInterval = onToggleInterval,
                                onRequestDeleteInterval = onRequestDeleteInterval,
                            )
                        }
                        Spacer(Modifier.heightIn(min = 12.dp))
                    }
                }
            }
        }
    }

    state.editor?.let { editor ->
        IntervalEditorDialog(
            editor = editor,
            assets = state.assets,
            onChange = onEditorChange,
            onSave = onSaveEditor,
            onDismiss = onCloseEditor,
        )
    }

    if (state.pendingDeleteIntervalId != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.reminders_delete_confirm_title)) },
            text = { Text(stringResource(R.string.reminders_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        performHaptic(HapticFeedbackType.LongPress)
                        onConfirmDelete()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reminders_delete_confirm_action),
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
private fun remindersMessageText(message: RemindersMessage?): String? = when (message) {
    RemindersMessage.SAVED -> stringResource(R.string.reminders_message_saved)
    RemindersMessage.COMPLETED -> stringResource(R.string.reminders_message_completed)
    RemindersMessage.SNOOZED -> stringResource(R.string.reminders_message_snoozed)
    RemindersMessage.DELETED -> stringResource(R.string.reminders_message_deleted)
    RemindersMessage.UPDATED -> stringResource(R.string.reminders_message_updated)
    RemindersMessage.RESTORED -> stringResource(R.string.reminders_message_restored)
    RemindersMessage.RESTORE_FAILED -> stringResource(R.string.reminders_message_restore_failed)
    RemindersMessage.NO_ASSETS -> stringResource(R.string.reminders_message_no_assets)
    RemindersMessage.FAILED -> stringResource(R.string.reminders_message_failed)
    null -> null
}

@Composable
private fun NotificationsCard(
    notificationsAllowed: Boolean,
    permanentlyDenied: Boolean,
    onRequestNotifications: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (notificationsAllowed) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        contentColor = if (notificationsAllowed) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        modifier = Modifier.fillMaxWidth(),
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
                    painter = painterResource(
                        if (notificationsAllowed) R.drawable.ic_check else R.drawable.ic_reminder,
                    ),
                    contentDescription = null,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reminders_notifications_header),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(
                            when {
                                notificationsAllowed -> R.string.reminders_notifications_on
                                permanentlyDenied -> R.string.reminders_notifications_permanently_denied
                                else -> R.string.reminders_notifications_off
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (!notificationsAllowed) {
                Text(
                    text = stringResource(R.string.reminders_notifications_rationale),
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(
                    onClick = onRequestNotifications,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(
                            if (permanentlyDenied) {
                                R.string.reminders_notifications_open_settings
                            } else {
                                R.string.reminders_notifications_enable
                            },
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderSectionBlock(
    section: ReminderSection,
    isUnlocked: Boolean,
    onOpenAsset: (String) -> Unit,
    onEditInterval: (String) -> Unit,
    onCompleteInterval: (String) -> Unit,
    onSnoozeInterval: (String) -> Unit,
    onToggleInterval: (String) -> Unit,
    onRequestDeleteInterval: (String) -> Unit,
) {
    val headerRes = when (section.kind) {
        ReminderSectionKind.OVERDUE -> R.string.reminders_section_overdue
        ReminderSectionKind.DUE_SOON -> R.string.reminders_section_due_soon
        ReminderSectionKind.SCHEDULED -> R.string.reminders_section_scheduled
        ReminderSectionKind.WARRANTY -> R.string.reminders_section_warranty
    }
    val headerColor = when (section.kind) {
        ReminderSectionKind.OVERDUE -> MaterialTheme.colorScheme.tertiary
        ReminderSectionKind.DUE_SOON -> MaterialTheme.colorScheme.secondary
        ReminderSectionKind.SCHEDULED -> MaterialTheme.colorScheme.onBackground
        ReminderSectionKind.WARRANTY -> MaterialTheme.colorScheme.onBackground
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(headerRes),
            style = MaterialTheme.typography.titleMedium,
            color = headerColor,
        )
        section.rows.forEach { row ->
            ReminderRowCard(
                row = row,
                isUnlocked = isUnlocked,
                onOpenAsset = onOpenAsset,
                onEditInterval = onEditInterval,
                onCompleteInterval = onCompleteInterval,
                onSnoozeInterval = onSnoozeInterval,
                onToggleInterval = onToggleInterval,
                onRequestDeleteInterval = onRequestDeleteInterval,
            )
        }
    }
}

@Composable
private fun ReminderRowCard(
    row: ReminderRow,
    isUnlocked: Boolean,
    onOpenAsset: (String) -> Unit,
    onEditInterval: (String) -> Unit,
    onCompleteInterval: (String) -> Unit,
    onSnoozeInterval: (String) -> Unit,
    onToggleInterval: (String) -> Unit,
    onRequestDeleteInterval: (String) -> Unit,
) {
    val task: DueTask = row.task
    val openLabel = stringResource(R.string.reminders_open_asset)
    val taskTitle = if (task.isWarranty) {
        stringResource(R.string.asset_warranty_label)
    } else {
        task.taskLabel
    }
    val dateText = task.dueDate?.let { date ->
        stringResource(R.string.reminders_due_on, localizedDate(date))
    } ?: stringResource(R.string.reminders_no_date)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClickLabel = openLabel, role = Role.Button) { onOpenAsset(task.assetId) },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = taskTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (task.isWarranty) {
                        StatusPill(
                            text = stringResource(R.string.reminders_warranty_badge),
                            tone = PillTone.ACCENT,
                        )
                    }
                    if (!task.isWarranty && !row.enabled) {
                        StatusPill(
                            text = stringResource(R.string.reminders_disabled_badge),
                            tone = PillTone.NEUTRAL,
                        )
                    }
                }
                Text(
                    text = task.assetName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val intervalId = row.intervalId
                if (intervalId != null && row.intervalMonths != null) {
                    Text(
                        text = stringResource(R.string.reminders_row_every_months, row.intervalMonths),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusPill(
                    text = dueStatusLabel(row.status),
                    tone = dueStatusTone(row.status),
                )
                val intervalId = row.intervalId
                if (isUnlocked && intervalId != null) {
                    ReminderActionsMenu(
                        row = row,
                        onEdit = { onEditInterval(intervalId) },
                        onComplete = { onCompleteInterval(intervalId) },
                        onSnooze = { onSnoozeInterval(intervalId) },
                        onToggle = { onToggleInterval(intervalId) },
                        onDelete = { onRequestDeleteInterval(intervalId) },
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderActionsMenu(
    row: ReminderRow,
    onEdit: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by rememberSaveable(row.task.id) { mutableStateOf(false) }
    Box {
        TextButton(
            onClick = { menuOpen = true },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.reminders_row_actions))
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
        ) {
            if (row.enabled) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.reminders_action_complete)) },
                    onClick = {
                        menuOpen = false
                        onComplete()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.reminders_action_snooze)) },
                    onClick = {
                        menuOpen = false
                        onSnooze()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.reminders_action_edit)) },
                onClick = {
                    menuOpen = false
                    onEdit()
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (row.enabled) {
                                R.string.reminders_action_disable
                            } else {
                                R.string.reminders_action_enable
                            },
                        ),
                    )
                },
                onClick = {
                    menuOpen = false
                    onToggle()
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.reminders_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntervalEditorDialog(
    editor: IntervalEditorState,
    assets: List<ReminderAssetOption>,
    onChange: ((IntervalEditorState) -> IntervalEditorState) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (editor.isNew) {
                        R.string.reminders_editor_new_title
                    } else {
                        R.string.reminders_editor_edit_title
                    },
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.reminders_recurrence_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (editor.isNew) {
                    Text(
                        text = stringResource(R.string.reminders_editor_asset_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        assets.forEach { asset ->
                            FilterChip(
                                selected = editor.assetId == asset.id,
                                onClick = { onChange { it.copy(assetId = asset.id, assetError = false) } },
                                label = { Text(asset.name) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    if (editor.assetError) {
                        Text(
                            text = stringResource(R.string.reminders_editor_asset_required),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                OutlinedTextField(
                    value = editor.taskLabel,
                    onValueChange = { value ->
                        onChange { it.copy(taskLabel = value, taskError = false) }
                    },
                    singleLine = true,
                    isError = editor.taskError,
                    label = { Text(stringResource(R.string.reminders_editor_task_label)) },
                    placeholder = { Text(stringResource(R.string.reminders_editor_task_placeholder)) },
                    supportingText = if (editor.taskError) {
                        {
                            Text(
                                text = stringResource(R.string.reminders_editor_task_required),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                )
                OutlinedTextField(
                    value = editor.intervalMonths,
                    onValueChange = { value ->
                        onChange { it.copy(intervalMonths = value, monthsError = false) }
                    },
                    singleLine = true,
                    isError = editor.monthsError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(stringResource(R.string.reminders_editor_months_label)) },
                    supportingText = {
                        Text(
                            text = stringResource(
                                if (editor.monthsError) {
                                    R.string.reminders_editor_months_invalid
                                } else {
                                    R.string.reminders_editor_months_helper
                                },
                            ),
                            color = if (editor.monthsError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                )
                EaveDateField(
                    value = editor.lastDoneDate,
                    onValueChange = { value ->
                        onChange { it.copy(lastDoneDate = value, lastDoneError = false) }
                    },
                    label = stringResource(R.string.reminders_editor_last_done_label),
                    isError = editor.lastDoneError,
                    errorText = stringResource(R.string.reminders_editor_date_invalid),
                )
                EaveDateField(
                    value = editor.nextDueDate,
                    onValueChange = { value ->
                        onChange { it.copy(nextDueDate = value, nextDueError = false) }
                    },
                    label = stringResource(R.string.reminders_editor_next_due_label),
                    isError = editor.nextDueError,
                    errorText = stringResource(R.string.reminders_editor_date_invalid),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.reminders_editor_enabled_label),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.reminders_editor_enabled_helper),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = editor.enabled,
                        onCheckedChange = { checked ->
                            onChange { it.copy(enabled = checked) }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.reminders_editor_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Preview(name = "Reminders light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun RemindersLightPreview() {
    val today = LocalDate.of(2026, 12, 16)
    PlayKilnTheme(darkTheme = false) {
        RemindersScreen(
            state = RemindersUiState(
                loaded = true,
                totalTasks = 3,
                sections = listOf(
                    ReminderSection(
                        kind = ReminderSectionKind.OVERDUE,
                        rows = listOf(
                            ReminderRow(
                                task = DueTask(
                                    id = "r1",
                                    assetId = "a1",
                                    assetName = "Sump pump",
                                    taskLabel = "Test backup float",
                                    dueDate = today.minusDays(4),
                                ),
                                status = DueStatus.OVERDUE,
                                intervalId = "r1",
                                intervalMonths = 6,
                            ),
                        ),
                    ),
                    ReminderSection(
                        kind = ReminderSectionKind.DUE_SOON,
                        rows = listOf(
                            ReminderRow(
                                task = DueTask(
                                    id = "r2",
                                    assetId = "a2",
                                    assetName = "Kitchen fridge",
                                    taskLabel = "Replace water filter",
                                    dueDate = today.plusDays(9),
                                ),
                                status = DueStatus.DUE_SOON,
                                intervalId = "r2",
                                intervalMonths = 6,
                            ),
                        ),
                    ),
                    ReminderSection(
                        kind = ReminderSectionKind.WARRANTY,
                        rows = listOf(
                            ReminderRow(
                                task = DueTask(
                                    id = "w1",
                                    assetId = "a3",
                                    assetName = "Water heater",
                                    taskLabel = "Warranty",
                                    dueDate = today.plusDays(120),
                                    isWarranty = true,
                                ),
                                status = DueStatus.SCHEDULED,
                            ),
                        ),
                    ),
                ),
            ),
            isUnlocked = true,
            notificationsAllowed = false,
            onBack = {},
            onOpenAsset = {},
            onOpenUnlock = {},
            onRequestNotifications = {},
        )
    }
}

@Preview(
    name = "Reminders dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 892,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RemindersDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        RemindersScreen(
            state = RemindersUiState(loaded = true, totalTasks = 0),
            isUnlocked = false,
            notificationsAllowed = false,
            onBack = {},
            onOpenAsset = {},
            onOpenUnlock = {},
            onRequestNotifications = {},
        )
    }
}
