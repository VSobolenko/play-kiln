package com.gexetr.barstock.ui.jobdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.ConfirmDialog
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.SaveLine
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.SectionStrip
import com.gexetr.barstock.ui.common.StatusPill
import com.gexetr.barstock.ui.common.TextEntry
import com.gexetr.barstock.ui.common.WorkflowStage
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatTimestamp
import com.gexetr.barstock.ui.common.jobStatusLabel
import com.gexetr.barstock.ui.common.planStateLabel
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

private val STAGES = listOf(
    WorkflowStage.DETAILS,
    WorkflowStage.PARTS,
    WorkflowStage.STOCK,
    WorkflowStage.PLAN,
    WorkflowStage.TICKET,
    WorkflowStage.RECONCILE,
    WorkflowStage.REPORT,
)

@Composable
fun JobDetailRoute(
    container: AppContainer,
    jobId: String,
    onBack: () -> Unit,
    onOpenStage: (WorkflowStage) -> Unit,
    onDeleted: () -> Unit,
    onDuplicated: (String) -> Unit,
) {
    val vm: JobDetailViewModel = viewModel(
        key = "job-$jobId",
        factory = viewModelFactory { JobDetailViewModel(container, jobId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings(),
    )
    JobDetailScreen(
        state = state,
        settings = settings,
        onBack = onBack,
        onSave = vm::save,
        onDismissSave = vm::dismissSaveMessage,
        onOpenStage = onOpenStage,
        onArchive = { vm.archive(onBack) },
        onDuplicate = vm::duplicate,
        onDelete = { vm.delete(onDeleted) },
        onDuplicated = onDuplicated,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JobDetailScreen(
    state: JobDetailUiState,
    settings: AppSettings,
    onBack: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
    onDismissSave: () -> Unit,
    onOpenStage: (WorkflowStage) -> Unit,
    onArchive: () -> Unit,
    onDuplicate: (onCreated: (String) -> Unit) -> Unit,
    onDelete: () -> Unit,
    onDuplicated: (String) -> Unit,
) {
    if (state.missing) {
        Scaffold(
            topBar = { BackBar(title = stringResource(R.string.job_wizard_title), onBack = onBack) },
        ) { padding ->
            EmptyState(
                title = stringResource(R.string.error_not_found),
                body = stringResource(R.string.jobs_empty_body),
                modifier = Modifier.padding(padding),
            )
        }
        return
    }
    if (state.loading || state.job == null) {
        Scaffold(
            topBar = { BackBar(title = stringResource(R.string.job_wizard_title), onBack = onBack) },
        ) { padding ->
            LoadingLine(stringResource(R.string.label_loading), Modifier.padding(padding))
        }
        return
    }

    val job = state.job
    var title by remember(job.id, job.title) { mutableStateOf(job.title) }
    var reference by remember(job.id, job.reference) { mutableStateOf(job.reference.orEmpty()) }
    var customer by remember(job.id, job.customerRef) { mutableStateOf(job.customerRef.orEmpty()) }
    var notes by remember(job.id, job.notes) { mutableStateOf(job.notes.orEmpty()) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.job_wizard_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                        Text(stringResource(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(stringResource(R.string.action_more))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.job_menu_duplicate)) },
                            onClick = {
                                menuOpen = false
                                onDuplicate(onDuplicated)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_archive)) },
                            onClick = {
                                menuOpen = false
                                confirmArchive = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.job_menu_delete)) },
                            onClick = {
                                menuOpen = false
                                confirmDelete = true
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = Dimens.SectionGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.M),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.Gutter, vertical = Dimens.XS),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(jobStatusLabel(job.status), emphasis = true)
            }

            SectionStrip(
                stages = STAGES,
                currentIndex = STAGES.indexOf(state.stage).coerceAtLeast(0),
                onSelect = { stage ->
                    if (STAGES.indexOf(stage) <= STAGES.indexOf(state.stage)) onOpenStage(stage)
                },
            )

            Column(
                modifier = Modifier.padding(horizontal = Dimens.Gutter),
                verticalArrangement = Arrangement.spacedBy(Dimens.S),
            ) {
                TextEntry(
                    label = stringResource(R.string.job_name_label),
                    value = title,
                    onValueChange = { title = it },
                )
                TextEntry(
                    label = stringResource(R.string.job_customer_label),
                    value = customer,
                    onValueChange = { customer = it },
                    hint = stringResource(R.string.job_customer_hint),
                )
                TextEntry(
                    label = stringResource(R.string.label_optional) + " — " + stringResource(R.string.job_accepted_label),
                    value = reference,
                    onValueChange = { reference = it },
                )
                TextEntry(
                    label = stringResource(R.string.job_notes_label),
                    value = notes,
                    onValueChange = { notes = it },
                    hint = stringResource(R.string.job_notes_hint),
                    minLines = 3,
                )
                val saveText = when (state.saveMessage) {
                    "saved" -> stringResource(R.string.job_saved)
                    "not-saved" -> stringResource(R.string.error_save)
                    else -> null
                }
                SaveLine(saveText)
                Button(
                    onClick = {
                        onSave(title, reference, customer, notes)
                        onDismissSave()
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }

            if (state.plan != null) {
                SectionPanel(
                    title = stringResource(R.string.job_step_plan),
                    modifier = Modifier.padding(horizontal = Dimens.Gutter),
                ) {
                    ReadingRow(
                        label = stringResource(R.string.job_status_section),
                        value = planStateLabel(state.plan.state),
                        emphasise = state.plan.state == PlanState.CURRENT,
                    )
                    ReadingRow(
                        label = stringResource(R.string.plan_bars_used),
                        value = state.plan.barCount.toString(),
                    )
                    ReadingRow(
                        label = stringResource(R.string.plan_waste),
                        value = formatLength(state.plan.wasteNm, settings.defaultUnit, settings.displayPrecision),
                    )
                    ReadingRow(
                        label = stringResource(R.string.plan_generated_label),
                        value = formatTimestamp(state.plan.generatedAt),
                    )
                }
            }

            if (state.plan?.state == PlanState.STALE) {
                Banner(
                    text = stringResource(R.string.job_plan_stale_hint),
                    tone = BannerTone.WARNING,
                    modifier = Modifier.padding(horizontal = Dimens.Gutter),
                )
            } else if (state.plan == null && state.parts.isNotEmpty()) {
                Banner(
                    text = stringResource(R.string.job_plan_missing_hint),
                    modifier = Modifier.padding(horizontal = Dimens.Gutter),
                )
            } else if (state.parts.isEmpty()) {
                Banner(
                    text = stringResource(R.string.job_empty_parts_hint),
                    tone = BannerTone.WARNING,
                    modifier = Modifier.padding(horizontal = Dimens.Gutter),
                )
            }

            val next = when (state.stage) {
                WorkflowStage.DETAILS, WorkflowStage.PARTS -> WorkflowStage.PARTS
                WorkflowStage.STOCK -> WorkflowStage.PLAN
                WorkflowStage.PLAN -> WorkflowStage.TICKET
                WorkflowStage.TICKET -> WorkflowStage.TICKET
                WorkflowStage.RECONCILE -> WorkflowStage.RECONCILE
                WorkflowStage.REPORT -> WorkflowStage.REPORT
            }
            Button(
                onClick = { onOpenStage(next) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Gutter)
                    .heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.job_next_step, stageTitle(next)))
            }
        }
    }

    if (confirmArchive) {
        ConfirmDialog(
            title = stringResource(R.string.job_menu_archive_title),
            body = stringResource(R.string.job_menu_archive_body),
            confirmLabel = stringResource(R.string.action_archive),
            onConfirm = {
                confirmArchive = false
                onArchive()
            },
            onDismiss = { confirmArchive = false },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.job_delete_title),
            body = stringResource(R.string.job_delete_body, job.title),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun stageTitle(stage: WorkflowStage): String = when (stage) {
    WorkflowStage.DETAILS -> stringResource(R.string.job_step_details)
    WorkflowStage.PARTS -> stringResource(R.string.job_step_parts)
    WorkflowStage.STOCK -> stringResource(R.string.job_step_stock)
    WorkflowStage.PLAN -> stringResource(R.string.job_step_plan)
    WorkflowStage.TICKET -> stringResource(R.string.job_step_ticket)
    WorkflowStage.RECONCILE -> stringResource(R.string.job_step_reconcile)
    WorkflowStage.REPORT -> stringResource(R.string.job_step_report)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_back))
            }
        },
    )
}
