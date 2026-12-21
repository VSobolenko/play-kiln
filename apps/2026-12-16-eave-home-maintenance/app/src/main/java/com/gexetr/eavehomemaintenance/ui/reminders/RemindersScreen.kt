package com.gexetr.eavehomemaintenance.ui.reminders

import android.Manifest
import android.content.Context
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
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
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.components.EmptyState
import com.gexetr.eavehomemaintenance.ui.components.PillTone
import com.gexetr.eavehomemaintenance.ui.components.StatusPill
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import java.time.LocalDate

private fun notificationsAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted
        if (granted) viewModel.syncReminders() else viewModel.reload()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = notificationsAllowed(context)
                permissionGranted = allowed
                if (allowed) viewModel.syncReminders() else viewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    RemindersScreen(
        state = state,
        isUnlocked = isUnlocked,
        notificationsAllowed = permissionGranted,
        onBack = onBack,
        onOpenAsset = onOpenAsset,
        onOpenUnlock = onOpenUnlock,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }
        },
        modifier = modifier,
    )
}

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
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            EaveTopBar(
                title = stringResource(R.string.reminders_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
        if (!isUnlocked) {
            Box(
                modifier = contentModifier.padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(R.string.reminders_locked_title),
                    body = stringResource(R.string.reminders_locked_body),
                    iconRes = R.drawable.ic_lock,
                    actionLabel = stringResource(R.string.reminders_unlock_action),
                    onAction = onOpenUnlock,
                )
            }
        } else {
            Column(
                modifier = contentModifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                NotificationsCard(
                    notificationsAllowed = notificationsAllowed,
                    onRequestNotifications = onRequestNotifications,
                )
                AnimatedContent(
                    targetState = state.totalTasks == 0,
                    label = "reminders-empty",
                ) { empty ->
                    if (empty) {
                        EmptyState(
                            title = stringResource(R.string.reminders_empty_title),
                            body = stringResource(R.string.reminders_empty_body),
                            iconRes = R.drawable.ic_reminder,
                            actionLabel = stringResource(R.string.reminders_empty_action),
                            onAction = onBack,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            state.sections.forEach { section ->
                                ReminderSectionBlock(
                                    section = section,
                                    onOpenAsset = onOpenAsset,
                                )
                            }
                            Spacer(Modifier.heightIn(min = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsCard(
    notificationsAllowed: Boolean,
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
                            if (notificationsAllowed) {
                                R.string.reminders_notifications_on
                            } else {
                                R.string.reminders_notifications_off
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (!notificationsAllowed) {
                Button(
                    onClick = onRequestNotifications,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.reminders_notifications_enable))
                }
            }
        }
    }
}

@Composable
private fun ReminderSectionBlock(
    section: ReminderSection,
    onOpenAsset: (String) -> Unit,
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
            ReminderRowCard(row = row, onOpenAsset = onOpenAsset)
        }
    }
}

@Composable
private fun ReminderRowCard(
    row: ReminderRow,
    onOpenAsset: (String) -> Unit,
) {
    val task: DueTask = row.task
    val openLabel = stringResource(R.string.reminders_open_asset)
    val dateText = task.dueDate?.let { date ->
        stringResource(R.string.reminders_due_on, date.toString())
    } ?: stringResource(R.string.reminders_no_date)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClickLabel = openLabel) { onOpenAsset(task.assetId) },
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
                Text(
                    text = task.taskLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = task.assetName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (task.isWarranty) {
                        StatusPill(
                            text = stringResource(R.string.reminders_warranty_badge),
                            tone = PillTone.ACCENT,
                        )
                    }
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
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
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
                                    taskLabel = "Water heater",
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
            isUnlocked = true,
            notificationsAllowed = true,
            onBack = {},
            onOpenAsset = {},
            onOpenUnlock = {},
            onRequestNotifications = {},
        )
    }
}
