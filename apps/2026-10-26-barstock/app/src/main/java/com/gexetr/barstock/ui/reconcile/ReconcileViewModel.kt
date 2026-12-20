package com.gexetr.barstock.ui.reconcile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.records.CutExecutionRecord
import com.gexetr.barstock.domain.records.PlanBarRecord
import com.gexetr.barstock.domain.ledger.BarCompletion
import com.gexetr.barstock.domain.ledger.ReconciliationCommand
import com.gexetr.barstock.domain.ledger.ReconciliationRefusal
import com.gexetr.barstock.domain.ledger.ReconciliationResult
import com.gexetr.barstock.domain.ledger.RemainderDecision
import com.gexetr.barstock.domain.planning.PlanBarParts
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RemainderChoice { NONE, DISCARD, KEEP }

data class ReconcileBarUi(
    val planBarId: String,
    val sequence: Int,
    val partLabels: String,
    val sourceLengthNm: Long,
    val plannedRemainderNm: Long,
    val worked: Boolean,
    val actualRaw: String = "",
    val choice: RemainderChoice = RemainderChoice.NONE,
    val location: String = "",
)

sealed interface ReconcileProblem {
    data object NoTicket : ReconcileProblem
    data object NothingWorked : ReconcileProblem
    data class NotConfirmed(val barSequence: Int) : ReconcileProblem
    data class InvalidLength(val barSequence: Int) : ReconcileProblem
    data class InvalidRemainder(val barSequence: Int) : ReconcileProblem
    data class BelowFloor(val barSequence: Int) : ReconcileProblem
    data object LocationRequired : ReconcileProblem
    data class DiscardAboveFloor(val barSequence: Int) : ReconcileProblem
    data class UnconfirmedWorkedBar(val barSequence: Int) : ReconcileProblem
    data object Generic : ReconcileProblem
}

data class ReconcileUiState(
    val loading: Boolean = true,
    val jobTitle: String = "",
    val execution: CutExecutionRecord? = null,
    val alreadyReconciled: Boolean = false,
    val bars: List<ReconcileBarUi> = emptyList(),
    val unit: LengthUnit = LengthUnit.INCH,
    val precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val minReusableNm: Nm = Nm.ZERO,
    val confirming: Boolean = false,
    val note: UiNote? = null,
    val problem: ReconcileProblem? = null,
    val proRefusal: RefusalReason? = null,
) {
    val worked: List<ReconcileBarUi> get() = bars.filter { it.worked }
    val untouched: List<ReconcileBarUi> get() = bars.filter { !it.worked }
    val plannedMovements: Int
        get() = worked.size + worked.count { it.choice == RemainderChoice.KEEP }
    val releasedHolds: Int get() = untouched.size
}

class ReconcileViewModel(
    private val container: AppContainer,
    private val jobId: String,
) : ViewModel() {

    private val loaded = MutableStateFlow(Loaded())
    private val drafts = MutableStateFlow<List<ReconcileBarUi>>(emptyList())
    private val note = MutableStateFlow<UiNote?>(null)
    private val problem = MutableStateFlow<ReconcileProblem?>(null)
    private val proRefusal = MutableStateFlow<RefusalReason?>(null)
    private val confirming = MutableStateFlow(false)

    private val messages = combine(note, problem, proRefusal, confirming) { n, p, r, c ->
        Messages(n, p, r, c)
    }

    val state: StateFlow<ReconcileUiState> = combine(
        loaded,
        drafts,
        container.jobRepository.observeJob(jobId),
        container.settingsStore.settings,
        messages,
    ) { load, barDrafts, jobWithParts, settings, message ->
        ReconcileUiState(
            loading = false,
            jobTitle = jobWithParts?.job?.title.orEmpty(),
            execution = load.execution,
            alreadyReconciled = load.alreadyReconciled,
            bars = barDrafts,
            unit = settings.defaultUnit,
            precision = settings.displayPrecision,
            minReusableNm = settings.minReusableNm,
            confirming = message.confirming,
            note = message.note,
            problem = message.problem,
            proRefusal = message.proRefusal,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReconcileUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val executions = container.executionRepository.observeForJob(jobId).first()
            val execution = executions.lastOrNull {
                it.status == ExecutionStatus.AWAITING_RECONCILIATION
            }
            val reconciled = executions.any { it.status == ExecutionStatus.RECONCILED }
            loaded.value = Loaded(alreadyReconciled = reconciled && execution == null)
            if (execution == null) {
                drafts.value = emptyList()
                return@launch
            }
            val ticket = container.executionRepository.loadTicket(execution.id)
            val steps = ticket?.steps.orEmpty()
            val revision = container.planRepository.loadRevision(execution.planRevisionId)
            val bars = revision?.bars.orEmpty().sortedBy { it.sequence }
            val stepsByBar = steps.groupBy { it.planBarId }
            val list = ArrayList<ReconcileBarUi>(bars.size)
            for (bar in bars) {
                val sourceLength = when (bar.sourceKind) {
                    com.gexetr.barstock.domain.planning.SourceKind.BATCH_BAR ->
                        bar.sourceId?.let { container.database.inventoryBatchDao().byId(it)?.lengthNm }
                    com.gexetr.barstock.domain.planning.SourceKind.STOCK_OFFCUT ->
                        bar.sourceId?.let { container.database.stockPieceDao().byId(it)?.lengthNm }
                    com.gexetr.barstock.domain.planning.SourceKind.PURCHASE_OPTION -> null
                } ?: bar.lengthNm
                val worked = stepsByBar[bar.id].orEmpty().any {
                    it.status != CutStepStatus.NOT_STARTED || it.actualNm != null
                }
                list += ReconcileBarUi(
                    planBarId = bar.id,
                    sequence = bar.sequence,
                    partLabels = partLabels(bar),
                    sourceLengthNm = sourceLength,
                    plannedRemainderNm = bar.remainderNm,
                    worked = worked,
                )
            }
            loaded.value = Loaded(execution = execution)
            drafts.value = list
        }
    }

    private fun partLabels(bar: PlanBarRecord): String =
        PlanBarParts.decodeOrNull(bar.partsJson)
            ?.joinToString(", ") { it.label }
            .orEmpty()

    fun setActual(planBarId: String, raw: String) {
        drafts.value = drafts.value.map {
            if (it.planBarId == planBarId) it.copy(actualRaw = raw) else it
        }
        problem.value = null
    }

    fun setChoice(planBarId: String, choice: RemainderChoice) {
        drafts.value = drafts.value.map {
            if (it.planBarId == planBarId) it.copy(choice = choice) else it
        }
        problem.value = null
    }

    fun setLocation(planBarId: String, location: String) {
        drafts.value = drafts.value.map {
            if (it.planBarId == planBarId) it.copy(location = location) else it
        }
        problem.value = null
    }

    fun confirm(onDone: () -> Unit) {
        val current = state.value
        val execution = current.execution ?: return
        if (confirming.value) return
        problem.value = null
        note.value = null
        val worked = current.worked
        if (worked.isEmpty()) {
            problem.value = ReconcileProblem.NothingWorked
            return
        }

        val completions = ArrayList<BarCompletion>(worked.size)
        for (bar in worked) {
            val decision = when (bar.choice) {
                RemainderChoice.NONE -> RemainderDecision.None
                RemainderChoice.DISCARD -> {
                    val nm = LengthParser.parseOrNull(bar.actualRaw, current.unit)
                    if (bar.actualRaw.isBlank() || nm == null) {
                        problem.value = ReconcileProblem.InvalidLength(bar.sequence)
                        return
                    }
                    RemainderDecision.Discard(nm)
                }
                RemainderChoice.KEEP -> {
                    val nm = LengthParser.parseOrNull(bar.actualRaw, current.unit)
                    if (bar.actualRaw.isBlank() || nm == null) {
                        problem.value = ReconcileProblem.InvalidLength(bar.sequence)
                        return
                    }
                    if (bar.location.isBlank()) {
                        problem.value = ReconcileProblem.LocationRequired
                        return
                    }
                    RemainderDecision.Keep(nm, bar.location)
                }
            }
            completions += BarCompletion(planBarId = bar.planBarId, remainder = decision)
        }

        viewModelScope.launch {
            val decision = ProPolicy.decide(
                container.entitlements.snapshot(container.jobRepository.countActiveJobs()),
                ProFeature.INVENTORY_LEDGER,
            )
            if (decision is ProDecision.Refused) {
                proRefusal.value = decision.reason
                container.proPurchase.open()
                return@launch
            }
            confirming.value = true
            val result = container.reconciliation.confirm(
                ReconciliationCommand(
                    executionId = execution.id,
                    completions = completions,
                    minReusableNm = current.minReusableNm,
                ),
            )
            confirming.value = false
            when (result) {
                is ReconciliationResult.Reconciled,
                is ReconciliationResult.AlreadyReconciled,
                -> {
                    note.value = UiNote(NoteKind.RECONCILED)
                    load()
                    onDone()
                }
                is ReconciliationResult.Rejected -> problem.value = result.refusal.toProblem(current)
            }
        }
    }

    fun dismiss() {
        note.value = null
        problem.value = null
    }

    fun dismissProSheet() {
        proRefusal.value = null
    }

    private fun ReconciliationRefusal.toProblem(state: ReconcileUiState): ReconcileProblem {
        fun sequenceOf(planBarId: String): Int =
            state.bars.firstOrNull { it.planBarId == planBarId }?.sequence ?: 0
        return when (this) {
            is ReconciliationRefusal.NothingConfirmed -> ReconcileProblem.NothingWorked
            is ReconciliationRefusal.InvalidRemainder -> ReconcileProblem.InvalidRemainder(sequenceOf(planBarId))
            is ReconciliationRefusal.RemainderBelowReusable -> ReconcileProblem.BelowFloor(sequenceOf(planBarId))
            is ReconciliationRefusal.RemainderLocationRequired -> ReconcileProblem.LocationRequired
            is ReconciliationRefusal.DispositionContradictsRemainder ->
                ReconcileProblem.DiscardAboveFloor(sequenceOf(planBarId))
            is ReconciliationRefusal.WorkedBarUnconfirmed ->
                ReconcileProblem.UnconfirmedWorkedBar(sequenceOf(planBarId))
            else -> ReconcileProblem.Generic
        }
    }

    private data class Loaded(
        val execution: CutExecutionRecord? = null,
        val alreadyReconciled: Boolean = false,
    )

    private data class Messages(
        val note: UiNote?,
        val problem: ReconcileProblem?,
        val proRefusal: RefusalReason?,
        val confirming: Boolean,
    )
}
