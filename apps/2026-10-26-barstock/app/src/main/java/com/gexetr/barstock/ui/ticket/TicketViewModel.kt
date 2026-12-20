package com.gexetr.barstock.ui.ticket

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.records.CutExecutionRecord
import com.gexetr.barstock.domain.records.CutStepExecutionRecord
import com.gexetr.barstock.domain.records.PlanBarRecord
import com.gexetr.barstock.domain.repo.ExecutionResult
import com.gexetr.barstock.domain.repo.ExecutionRefusal
import com.gexetr.barstock.domain.repo.StartResult
import com.gexetr.barstock.domain.repo.StepResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.ProFeature
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.common.NoteKind
import com.gexetr.barstock.ui.common.UiNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TicketRefusal { PURCHASE_BARS, NOT_CURRENT, NO_PLAN, GENERIC }

data class TicketStepUi(
    val step: CutStepExecutionRecord,
    val bar: PlanBarRecord?,
    val barIndex: Int,
    val barCount: Int,
    val partLabel: String = "",
    val materialName: String = "",
)

data class TicketUiState(
    val loading: Boolean = true,
    val jobTitle: String = "",
    val execution: CutExecutionRecord? = null,
    val steps: List<TicketStepUi> = emptyList(),
    val current: TicketStepUi? = null,
    val completed: Int = 0,
    val skipped: Int = 0,
    val problems: Int = 0,
    val unit: LengthUnit = LengthUnit.INCH,
    val precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val issues: List<String> = emptyList(),
    val starting: Boolean = false,
    val note: UiNote? = null,
    val refusal: TicketRefusal? = null,
    val proRefusal: RefusalReason? = null,
    /** `true` when the shop owns Pro, so the start panel stops advertising the unlock. */
    val proOwned: Boolean = false,
) {
    val total: Int get() = steps.size
    val isAwaitingReconcile: Boolean
        get() = execution?.status == ExecutionStatus.AWAITING_RECONCILIATION
    val isClosed: Boolean
        get() = execution == null || execution.status == ExecutionStatus.RECONCILED ||
            execution.status == ExecutionStatus.ABANDONED
    val stillToCut: Int get() = steps.count { it.step.status == CutStepStatus.NOT_STARTED }
}

class TicketViewModel(
    private val container: AppContainer,
    private val jobId: String,
) : ViewModel() {

    private val loaded = MutableStateFlow(Loaded())
    private val note = MutableStateFlow<UiNote?>(null)
    private val refusal = MutableStateFlow<TicketRefusal?>(null)
    private val proRefusal = MutableStateFlow<RefusalReason?>(null)
    private val starting = MutableStateFlow(false)

    private val messages = combine(note, refusal, proRefusal, starting) { n, r, p, s ->
        Messages(note = n, refusal = r, proRefusal = p, starting = s)
    }

    val state: StateFlow<TicketUiState> = combine(
        loaded,
        container.jobRepository.observeJob(jobId),
        container.settingsStore.settings,
        messages,
        container.entitlements.entitlement,
    ) { load, jobWithParts, settings, message, entitlement ->
        val partLabels = jobWithParts?.parts.orEmpty().associate { it.id to it.label }
        val steps = load.steps.map { step ->
            TicketStepUi(
                step = step,
                bar = load.bars[step.planBarId],
                barIndex = load.barOrder[step.planBarId] ?: 0,
                barCount = load.barOrder.size,
                partLabel = partLabels[step.partId].orEmpty(),
            )
        }
        TicketUiState(
            loading = false,
            jobTitle = jobWithParts?.job?.title.orEmpty(),
            execution = load.execution,
            steps = steps,
            current = steps.firstOrNull { it.step.status == CutStepStatus.NOT_STARTED },
            completed = steps.count { it.step.status == CutStepStatus.COMPLETED },
            skipped = steps.count { it.step.status == CutStepStatus.SKIPPED },
            problems = steps.count { it.step.status == CutStepStatus.PROBLEM },
            unit = settings.defaultUnit,
            precision = settings.displayPrecision,
            starting = message.starting,
            note = message.note,
            refusal = message.refusal,
            proRefusal = message.proRefusal,
            proOwned = entitlement == Entitlement.PRO,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TicketUiState())

    init {
        // Observe the job's executions instead of taking one snapshot. A reconciliation happens on
        // another destination, so a snapshot taken when this screen was first opened kept claiming
        // the ticket was waiting to be reconciled long after the ledger was written.
        viewModelScope.launch {
            container.executionRepository.observeForJob(jobId).collect { refresh() }
        }
    }

    fun load() {
        viewModelScope.launch { refresh() }
    }

    private suspend fun refresh() {
        val executions = container.executionRepository.observeForJob(jobId).first()
        val open = executions.firstOrNull {
            it.status == ExecutionStatus.IN_PROGRESS ||
                it.status == ExecutionStatus.NOT_STARTED ||
                it.status == ExecutionStatus.AWAITING_RECONCILIATION
        }
        // A reconciled ticket is still worth showing: the shop needs to see that the cut is closed
        // and reach its report, instead of being offered a brand-new ticket for a finished plan.
        val settled = executions
            .filter { it.status == ExecutionStatus.RECONCILED }
            .maxByOrNull { it.startedAt }
        val execution = open ?: settled
        if (execution == null) {
            loaded.value = Loaded()
            return
        }
        val ticket = container.executionRepository.loadTicket(execution.id)
        val bars = container.planRepository.loadRevision(execution.planRevisionId)?.bars.orEmpty()
        loaded.value = Loaded(
            execution = execution,
            steps = ticket?.steps.orEmpty().sortedBy { it.sequence },
            bars = bars.associateBy { it.id },
            barOrder = bars.sortedBy { it.sequence }
                .mapIndexed { index, bar -> bar.id to index + 1 }
                .toMap(),
        )
    }

    private suspend fun ensurePro(): Boolean {
        val decision = ProPolicy.decide(
            container.entitlements.snapshot(container.jobRepository.countActiveJobs()),
            ProFeature.CUT_TICKET,
        )
        if (decision is ProDecision.Refused) {
            proRefusal.value = decision.reason
            container.proPurchase.open()
            return false
        }
        return true
    }

    fun start() {
        if (starting.value) return
        refusal.value = null
        note.value = null
        viewModelScope.launch {
            if (!ensurePro()) return@launch
            starting.value = true
            val revisionId = container.planRepository.currentPlan(jobId)?.revision?.id
            val result = container.executionRepository.startExecution(jobId, revisionId)
            starting.value = false
            when (result) {
                is StartResult.Started, is StartResult.Resumed -> {
                    note.value = UiNote(NoteKind.TICKET_STARTED)
                    load()
                }
                is StartResult.Refused -> {
                    refusal.value = when (result.refusal) {
                        is ExecutionRefusal.PurchaseBarsInRevision -> TicketRefusal.PURCHASE_BARS
                        is ExecutionRefusal.RevisionNotCurrent -> TicketRefusal.NOT_CURRENT
                        is ExecutionRefusal.NoPlanBars,
                        is ExecutionRefusal.NoCutSteps,
                        is ExecutionRefusal.RevisionMissing,
                        is ExecutionRefusal.RevisionNotNamed,
                        -> TicketRefusal.NO_PLAN
                        else -> TicketRefusal.GENERIC
                    }
                }
            }
        }
    }

    fun recordDone(stepId: String, actualRaw: String?) {
        val actual = actualRaw?.takeIf { it.isNotBlank() }?.let {
            LengthParser.parseOrNull(it, state.value.unit)
        }
        if (actualRaw?.isNotBlank() == true && actual == null) {
            note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
            return
        }
        record(stepId, CutStepStatus.COMPLETED, actual)
    }

    fun skip(stepId: String) {
        record(stepId, CutStepStatus.SKIPPED, null)
    }

    fun markProblem(stepId: String, noteText: String) {
        record(stepId, CutStepStatus.PROBLEM, null, noteText)
    }

    private fun record(
        stepId: String,
        status: CutStepStatus,
        actual: Nm?,
        issue: String? = null,
    ) {
        viewModelScope.launch {
            when (container.executionRepository.recordStep(stepId, status, actual, issue)) {
                is StepResult.Recorded -> {
                    note.value = UiNote(NoteKind.STEP_RECORDED)
                    load()
                }
                is StepResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
            }
        }
    }

    fun finish(onFinished: () -> Unit) {
        val execution = state.value.execution ?: return
        viewModelScope.launch {
            when (container.executionRepository.finishCutting(execution.id)) {
                is ExecutionResult.Updated -> {
                    load()
                    onFinished()
                }
                is ExecutionResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
            }
        }
    }

    fun abandon(onAbandoned: () -> Unit) {
        val execution = state.value.execution ?: return
        viewModelScope.launch {
            when (container.executionRepository.abandonExecution(execution.id)) {
                is ExecutionResult.Updated -> {
                    load()
                    onAbandoned()
                }
                is ExecutionResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
            }
        }
    }

    fun dismissNote() {
        note.value = null
        refusal.value = null
    }

    fun dismissProSheet() {
        proRefusal.value = null
    }

    private data class Loaded(
        val execution: CutExecutionRecord? = null,
        val steps: List<CutStepExecutionRecord> = emptyList(),
        val bars: Map<String, PlanBarRecord> = emptyMap(),
        val barOrder: Map<String, Int> = emptyMap(),
    )

    private data class Messages(
        val note: UiNote?,
        val refusal: TicketRefusal?,
        val proRefusal: RefusalReason?,
        val starting: Boolean,
    )
}
