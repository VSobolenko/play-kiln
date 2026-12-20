package com.gexetr.barstock.ui.jobs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.ConfirmDialog
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.ProSheet
import com.gexetr.barstock.ui.common.StatusPill
import com.gexetr.barstock.ui.common.TextEntry
import com.gexetr.barstock.ui.common.formatRelative
import com.gexetr.barstock.ui.common.jobStatusLabel
import com.gexetr.barstock.ui.common.purchaseNoteText
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsRoute(
    container: AppContainer,
    initialQuery: String = "",
    onOpenJob: (String) -> Unit,
    onCreateJob: (String) -> Unit,
) {
    val vm: JobsViewModel = viewModel(factory = viewModelFactory { JobsViewModel(container) })
    val state by vm.state.collectAsStateWithLifecycle()
    val proPrice by container.proPurchase.price.collectAsStateWithLifecycle()
    val proPurchasing by container.proPurchase.purchasing.collectAsStateWithLifecycle()
    val proNote by container.proPurchase.note.collectAsStateWithLifecycle()
    val proNoteText = purchaseNoteText(proNote)
    val savedQuery = remember { initialQuery }
    var querySet by remember { mutableStateOf(initialQuery.isBlank()) }
    if (!querySet && initialQuery.isNotBlank()) {
        querySet = true
        vm.setQuery(initialQuery)
    }
    if (savedQuery.isBlank() && !querySet) querySet = true

    JobsScreen(
        state = state,
        proPrice = proPrice,
        proPurchasing = proPurchasing,
        proNote = proNoteText,
        onBuyPro = container.proPurchase::buy,
        onRestorePro = container.proPurchase::restore,
        onQueryChange = vm::setQuery,
        onFilterChange = vm::setFilter,
        onOpenJob = onOpenJob,
        onCreate = { title -> vm.createJob(title, onCreateJob) },
        onArchive = vm::archive,
        onDelete = vm::delete,
        onDuplicate = vm::duplicate,
        onDismissProSheet = {
            container.proPurchase.clearNote()
            vm.dismissProSheet()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JobsScreen(
    state: JobsUiState,
    proPrice: String?,
    proPurchasing: Boolean,
    proNote: String?,
    onBuyPro: () -> Unit,
    onRestorePro: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (JobsFilter) -> Unit,
    onOpenJob: (String) -> Unit,
    onCreate: (String) -> Unit,
    onArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDismissProSheet: () -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var archiveTarget by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    val now = remember(state.rows) { System.currentTimeMillis() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = stringResource(R.string.jobs_title))
                        Text(
                            text = stringResource(R.string.jobs_count, state.rows.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { showCreate = true }) {
                        Text(stringResource(R.string.jobs_new))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TextEntry(
                label = stringResource(R.string.action_search),
                value = state.query,
                onValueChange = onQueryChange,
                hint = stringResource(R.string.jobs_search_hint),
                modifier = Modifier.padding(horizontal = Dimens.Gutter),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Gutter, vertical = Dimens.XS),
                horizontalArrangement = Arrangement.spacedBy(Dimens.S),
            ) {
                JobsFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(jobsFilterLabel(filter)) },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    )
                }
            }
            if (state.note != null) {
                Banner(
                    text = com.gexetr.barstock.ui.common.noteText(state.note),
                    tone = if (state.note.isError) BannerTone.ERROR else BannerTone.NEUTRAL,
                    modifier = Modifier.padding(horizontal = Dimens.Gutter),
                )
            }
            when {
                state.loading -> com.gexetr.barstock.ui.common.LoadingLine(
                    text = stringResource(R.string.jobs_title),
                )
                state.isEmptyNotebook -> EmptyState(
                    title = stringResource(R.string.jobs_empty_title),
                    body = stringResource(R.string.jobs_empty_body),
                    actionLabel = stringResource(R.string.jobs_new),
                    onAction = { showCreate = true },
                )
                state.rows.isEmpty() && state.query.isNotBlank() -> EmptyState(
                    title = stringResource(R.string.jobs_empty_title),
                    body = stringResource(R.string.jobs_empty_filtered_body, state.query),
                    actionLabel = stringResource(R.string.action_clear),
                    onAction = { onQueryChange("") },
                )
                state.rows.isEmpty() -> EmptyState(
                    title = stringResource(R.string.jobs_empty_title),
                    body = stringResource(R.string.jobs_empty_body),
                    actionLabel = stringResource(R.string.jobs_new),
                    onAction = { showCreate = true },
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = Dimens.Gutter,
                        end = Dimens.Gutter,
                        top = Dimens.XS,
                        bottom = Dimens.XXXL,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.S),
                ) {
                    items(state.rows, key = { it.job.id }) { row ->
                        JobListRow(
                            row = row,
                            now = now,
                            onOpen = { onOpenJob(row.job.id) },
                            onMenu = { menuFor = row.job.id },
                        )
                        if (menuFor == row.job.id) {
                            JobRowMenu(
                                onDuplicate = {
                                    menuFor = null
                                    onDuplicate(row.job.id)
                                },
                                onArchive = {
                                    menuFor = null
                                    archiveTarget = row.job.id
                                },
                                onDelete = {
                                    menuFor = null
                                    deleteTarget = row.job.id
                                },
                                onDismiss = { menuFor = null },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        com.gexetr.barstock.ui.common.ReasonDialog(
            title = stringResource(R.string.jobs_new),
            label = stringResource(R.string.job_name_label),
            hint = stringResource(R.string.job_name_hint),
            confirmLabel = stringResource(R.string.action_confirm),
            onConfirm = { title ->
                showCreate = false
                newTitle = ""
                onCreate(title)
            },
            onDismiss = { showCreate = false },
        )
    }

    deleteTarget?.let { jobId ->
        ConfirmDialog(
            title = stringResource(R.string.job_delete_title),
            body = stringResource(R.string.job_delete_body),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                onDelete(jobId)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }

    archiveTarget?.let { jobId ->
        ConfirmDialog(
            title = stringResource(R.string.job_menu_archive_title),
            body = stringResource(R.string.job_menu_archive_body),
            confirmLabel = stringResource(R.string.action_archive),
            onConfirm = {
                onArchive(jobId)
                archiveTarget = null
            },
            onDismiss = { archiveTarget = null },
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
private fun JobListRow(
    row: JobRow,
    now: Long,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(Dimens.PanelCorner))
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = Dimens.MinTarget)
            .padding(Dimens.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = row.job.title, style = MaterialTheme.typography.titleMedium)
            val reference = row.job.reference
            if (reference != null) {
                Text(
                    text = reference,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.jobs_row_parts, row.partCount) + " · " +
                    formatRelative(row.job.updatedAt, now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusPill(text = jobStatusLabel(row.job.status))
        Spacer(Modifier.width(Dimens.XS))
        Box {
            TextButton(
                onClick = onMenu,
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.action_more))
            }
        }
    }
}

@Composable
private fun JobRowMenu(
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.job_menu_duplicate)) },
            onClick = onDuplicate,
            modifier = Modifier.heightIn(min = Dimens.MinTarget),
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_archive)) },
            onClick = onArchive,
            modifier = Modifier.heightIn(min = Dimens.MinTarget),
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.job_menu_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            onClick = onDelete,
            modifier = Modifier.heightIn(min = Dimens.MinTarget),
        )
    }
}

@Composable
fun jobsFilterLabel(filter: JobsFilter): String = when (filter) {
    JobsFilter.ALL -> stringResource(R.string.jobs_filter_all)
    JobsFilter.ACTIVE -> stringResource(R.string.jobs_filter_active)
    JobsFilter.DONE -> stringResource(R.string.jobs_filter_done)
    JobsFilter.ARCHIVED -> stringResource(R.string.jobs_filter_archived)
}
