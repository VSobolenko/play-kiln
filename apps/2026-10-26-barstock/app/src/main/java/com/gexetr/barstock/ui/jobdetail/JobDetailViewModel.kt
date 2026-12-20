package com.gexetr.barstock.ui.jobdetail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.records.CutExecutionRecord
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.domain.records.PartRecord
import com.gexetr.barstock.domain.repo.JobWriteResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.ui.common.WorkflowStage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class JobPlanSummary(
    val revisionId: String,
    val state: PlanState,
    val barCount: Int,
    val wasteNm: Nm,
    val unplacedCount: Int,
    val generatedAt: Long,
)

@Immutable
data class JobDetailUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val job: JobRecord? = null,
    val parts: List<PartRecord> = emptyList(),
    val plan: JobPlanSummary? = null,
    val openExecution: CutExecutionRecord? = null,
    val reconciledExecution: CutExecutionRecord? = null,
    val stage: WorkflowStage = WorkflowStage.DETAILS,
    val saveMessage: String? = null,
) {
    val title: String get() = job?.title.orEmpty()
    val canPlan: Boolean get() = parts.isNotEmpty()
}

/**
 * One job's workbook view.
 *
 * The stage is **derived** from what the notebook holds rather than stored: a job is at Parts while
 * it has none, at Plan while it has no revision or a stale one, at the ticket while a non-terminal
 * execution exists, and at Report once that execution is reconciled. Storing a stage would let the
 * screen claim a plan a deleted revision no longer backs.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class JobDetailViewModel(
    private val container: AppContainer,
    private val jobId: String,
) : ViewModel() {

    private val refresh = MutableStateFlow(0)
    private val saveMessage = MutableStateFlow<String?>(null)

    val state: StateFlow<JobDetailUiState> = combine(
        container.jobRepository.observeJob(jobId),
        container.planRepository.observeRevisions(jobId),
        container.executionRepository.observeForJob(jobId),
        refresh,
        saveMessage,
    ) { jobWithParts, revisions, executions, _, message ->
        if (jobWithParts == null) {
            JobDetailUiState(loading = false, missing = true)
        } else {
            val plan = container.planRepository.currentPlan(jobId)
            val latest = plan?.revision
            val open = executions.firstOrNull {
                it.status == ExecutionStatus.NOT_STARTED ||
                    it.status == ExecutionStatus.IN_PROGRESS ||
                    it.status == ExecutionStatus.AWAITING_RECONCILIATION
            }
            val reconciled = executions.firstOrNull { it.status == ExecutionStatus.RECONCILED }
            val summary = if (latest == null) {
                null
            } else {
                JobPlanSummary(
                    revisionId = latest.id,
                    state = plan?.state ?: latest.state,
                    barCount = plan?.bars?.size ?: 0,
                    wasteNm = plan?.totals?.predictedScrapNm ?: Nm.ZERO,
                    unplacedCount = plan?.totals?.unplacedInstances ?: 0,
                    generatedAt = latest.createdAt,
                )
            }
            JobDetailUiState(
                loading = false,
                job = jobWithParts.job,
                parts = jobWithParts.parts,
                plan = summary,
                openExecution = open,
                reconciledExecution = reconciled,
                stage = stageFor(jobWithParts.parts, summary, open, reconciled),
                saveMessage = message,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = JobDetailUiState(),
    )

    fun save(title: String, reference: String, customer: String, notes: String) {
        viewModelScope.launch {
            val result = container.jobRepository.updateJobDetails(
                jobId = jobId,
                title = title,
                reference = reference,
                customerRef = customer,
                notes = notes,
            )
            saveMessage.value = if (result is JobWriteResult.Saved) SAVED else NOT_SAVED
        }
    }

    fun dismissSaveMessage() {
        saveMessage.value = null
    }

    fun archive(onDone: () -> Unit) {
        viewModelScope.launch {
            container.jobRepository.archiveJob(jobId)
            onDone()
        }
    }

    fun duplicate(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val result = container.jobRepository.duplicateJob(jobId)
            if (result is JobWriteResult.Saved) onCreated(result.job.id)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            container.jobRepository.deleteJob(jobId)
            onDeleted()
        }
    }

    private fun stageFor(
        parts: List<PartRecord>,
        plan: JobPlanSummary?,
        open: CutExecutionRecord?,
        reconciled: CutExecutionRecord?,
    ): WorkflowStage = when {
        parts.isEmpty() -> WorkflowStage.PARTS
        plan == null || plan.state == PlanState.STALE -> WorkflowStage.STOCK
        open != null && open.status == ExecutionStatus.AWAITING_RECONCILIATION -> WorkflowStage.RECONCILE
        open != null -> WorkflowStage.TICKET
        reconciled != null -> WorkflowStage.REPORT
        else -> WorkflowStage.PLAN
    }

    private companion object {
        const val SAVED = "saved"
        const val NOT_SAVED = "not-saved"
    }
}
