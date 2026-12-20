package com.gexetr.barstock.ui.home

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.GroupHeader
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ProChip
import com.gexetr.barstock.ui.common.ProSheet
import com.gexetr.barstock.ui.common.ReasonDialog
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.StatusPill
import com.gexetr.barstock.ui.common.formatRelative
import com.gexetr.barstock.ui.common.jobStatusLabel
import com.gexetr.barstock.ui.common.purchaseNoteText
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@Composable
fun HomeRoute(
    container: AppContainer,
    onOpenJob: (String) -> Unit,
    onOpenTicket: (String) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNewJob: (String) -> Unit,
) {
    val vm: HomeViewModel = viewModel(factory = viewModelFactory { HomeViewModel(container) })
    val state by vm.state.collectAsStateWithLifecycle()
    val proRefusal by vm.proRefusal.collectAsStateWithLifecycle()
    val price by container.proPurchase.price.collectAsStateWithLifecycle()
    val purchasing by container.proPurchase.purchasing.collectAsStateWithLifecycle()
    val note by container.proPurchase.note.collectAsStateWithLifecycle()
    val noteText = purchaseNoteText(note)

    HomeScreen(
        state = state,
        onOpenJob = onOpenJob,
        onOpenTicket = onOpenTicket,
        onOpenInventory = onOpenInventory,
        onOpenHistory = onOpenHistory,
        onOpenSettings = onOpenSettings,
        onCreateJob = { title -> vm.createJob(title, onOpenNewJob) },
        proRefusal = proRefusal,
        proPrice = price,
        proPurchasing = purchasing,
        proNote = noteText,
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
private fun HomeScreen(
    state: HomeUiState,
    onOpenJob: (String) -> Unit,
    onOpenTicket: (String) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateJob: (String) -> Unit,
    proRefusal: RefusalReason?,
    proPrice: String?,
    proPurchasing: Boolean,
    proNote: String?,
    onBuyPro: () -> Unit,
    onRestorePro: () -> Unit,
    onDismissProSheet: () -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    val now = remember(state.recentJobs) { System.currentTimeMillis() }
    val staleJob = state.recentJobs.firstOrNull { it.planState == PlanState.STALE }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    if (!state.isPro) ProChip(onClick = onOpenSettings)
                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.nav_settings))
                    }
                },
            )
        },
    ) { innerPadding ->
        if (state.loading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                LoadingLine(stringResource(R.string.label_loading))
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(horizontal = Dimens.Gutter),
            verticalArrangement = Arrangement.spacedBy(Dimens.M),
        ) {
            item { BenchBoard(state) }

            state.openTicket?.let { ticket ->
                item {
                    SectionPanel(title = stringResource(R.string.home_resume_title)) {
                        Text(
                            text = ticket.jobTitle,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                R.string.home_resume_progress,
                                ticket.done,
                                ticket.total,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        androidx.compose.material3.Button(
                            onClick = { onOpenTicket(ticket.executionId) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.home_resume_action))
                        }
                    }
                }
            }

            if (staleJob != null) {
                item {
                    Banner(
                        text = stringResource(R.string.home_rescale_title) + "\n" +
                            stringResource(R.string.home_rescale_body),
                        tone = BannerTone.WARNING,
                        actionLabel = stringResource(R.string.home_rescale_action),
                        onAction = { onOpenJob(staleJob.job.id) },
                    )
                }
            }

            if (state.backupDue) {
                item {
                    Banner(
                        text = stringResource(R.string.settings_backup_hint),
                        actionLabel = stringResource(R.string.settings_backup),
                        onAction = onOpenSettings,
                    )
                }
            }

            item { GroupHeader(stringResource(R.string.home_quick_actions)) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.M)) {
                    QuickAction(
                        label = stringResource(R.string.home_create_job),
                        modifier = Modifier.weight(1f),
                        onClick = { showCreate = true },
                    )
                    QuickAction(
                        label = stringResource(R.string.nav_inventory),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenInventory,
                    )
                    QuickAction(
                        label = stringResource(R.string.nav_history),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenHistory,
                    )
                }
            }

            item {
                GroupHeader(
                    text = stringResource(R.string.home_recent_jobs),
                    count = state.recentJobs.size,
                )
            }

            if (state.recentJobs.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.home_empty_title),
                        body = stringResource(R.string.home_empty_body),
                        actionLabel = stringResource(R.string.home_create_job),
                        onAction = { showCreate = true },
                    )
                }
            } else {
                items(state.recentJobs, key = { it.job.id }) { row ->
                    RecentJobRow(row = row, now = now, onClick = { onOpenJob(row.job.id) })
                }
            }

            item {
                Text(
                    text = stringResource(R.string.home_footnote),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Dimens.L),
                )
            }
        }
    }

    if (showCreate) {
        ReasonDialog(
            title = stringResource(R.string.jobs_new),
            label = stringResource(R.string.job_name_label),
            hint = stringResource(R.string.job_name_hint),
            confirmLabel = stringResource(R.string.action_confirm),
            onConfirm = { title ->
                showCreate = false
                onCreateJob(title)
            },
            onDismiss = { showCreate = false },
        )
    }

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
private fun BenchBoard(state: HomeUiState) {
    SectionPanel(title = stringResource(R.string.home_progress_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.M)) {
            StatTile(
                label = stringResource(R.string.home_active_jobs),
                value = if (state.isPro) {
                    state.activeJobCount.toString()
                } else {
                    "${state.activeJobCount} / ${state.jobLimit}"
                },
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.home_parts_to_cut),
                value = state.recentJobs.sumOf { it.partCount }.toString(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.nav_inventory),
                value = state.offcutCount.toString(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(Dimens.PanelCorner))
            .padding(Dimens.M),
        verticalArrangement = Arrangement.spacedBy(Dimens.XXS),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuickAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 64.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(Dimens.PanelCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Dimens.M),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun RecentJobRow(row: RecentJobUi, now: Long, onClick: () -> Unit) {
    val partsText = stringResource(R.string.jobs_row_parts, row.partCount)
    val updatedText = stringResource(R.string.jobs_row_updated, formatRelative(row.updatedAt, now))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(Dimens.PanelCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Dimens.L),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.XXS)) {
            Text(text = row.job.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "$partsText · $updatedText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.widthIn(min = Dimens.S))
        when {
            row.job.status == JobStatus.COMPLETED -> StatusPill(jobStatusLabel(row.job.status))
            row.planState == PlanState.STALE -> StatusPill(
                text = stringResource(R.string.jobs_row_status_rescale),
                emphasis = true,
            )
            row.planState != null -> StatusPill(stringResource(R.string.jobs_row_status_planned))
            else -> StatusPill(jobStatusLabel(row.job.status))
        }
    }
}
