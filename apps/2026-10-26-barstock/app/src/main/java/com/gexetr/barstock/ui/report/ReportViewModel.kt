package com.gexetr.barstock.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.planning.PlanBarParts
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.planning.PlanTotals
import com.gexetr.barstock.domain.planning.SolverStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The report is a reading of two records that already exist: the current plan revision and the cut
 * tickets started from it. Nothing is recomputed here — a bar's length, a step's measured length and
 * the totals are the stored values, so the paper cannot disagree with the screen that produced it.
 */
class ReportViewModel(
    private val container: AppContainer,
    private val jobId: String,
) : ViewModel() {

    private val mutableState = MutableStateFlow(ReportState())
    val state: StateFlow<ReportState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, message = null)
            val job = container.jobRepository.loadJob(jobId)
            val current = container.planRepository.currentPlan(jobId)
            val entitlement = container.entitlements.entitlement.first()
            val executions = container.executionRepository.observeForJob(jobId).first()

            val planBars = current?.bars.orEmpty()
            val barSequenceById = planBars.associate { it.id to it.sequence }
            val partLabelById = planBars
                .flatMap { PlanBarParts.decodeOrNull(it.partsJson).orEmpty() }
                .associate { it.partId to it.label }

            val cuts = executions.sortedByDescending { it.startedAt }.flatMap { execution ->
                val ticket = container.executionRepository.loadTicket(execution.id)
                ticket?.steps.orEmpty().map { step ->
                    ReportCutRow(
                        executionCreatedAt = execution.startedAt,
                        sequence = barSequenceById[step.planBarId] ?: step.sequence,
                        label = partLabelById[step.partId] ?: step.partId,
                        status = step.status,
                        plannedNm = Nm(step.plannedNm),
                        actualNm = step.actualNm?.let(::Nm),
                    )
                }
            }

            val bars = planBars.mapNotNull { bar ->
                val parts = PlanBarParts.decodeOrNull(bar.partsJson) ?: return@mapNotNull null
                ReportBarRow(
                    sequence = bar.sequence,
                    lengthNm = Nm(bar.lengthNm),
                    trimStartNm = Nm(bar.trimStartNm),
                    trimEndNm = Nm(bar.trimEndNm),
                    kerfNm = Nm(bar.kerfNm),
                    remainderNm = Nm(bar.remainderNm),
                    parts = parts.map { ReportPartRow(it.label, it.lengthNm) },
                )
            }

            mutableState.value = ReportState(
                loading = false,
                jobTitle = job?.job?.title.orEmpty(),
                customerRef = job?.job?.customerRef,
                revisionLabel = current?.revision?.createdAt?.toString().orEmpty(),
                planState = current?.state,
                solverStatus = current?.revision?.solverStatus,
                generatedAtMillis = System.currentTimeMillis(),
                totals = current?.totals,
                bars = bars,
                cuts = cuts,
                entitlement = entitlement,
            )
        }
    }

    fun setMessage(message: String?) {
        mutableState.value = mutableState.value.copy(message = message)
    }
}

data class ReportState(
    val loading: Boolean = true,
    val jobTitle: String = "",
    val customerRef: String? = null,
    val revisionLabel: String = "",
    val planState: PlanState? = null,
    val solverStatus: SolverStatus? = null,
    val generatedAtMillis: Long = 0L,
    val totals: PlanTotals? = null,
    val bars: List<ReportBarRow> = emptyList(),
    val cuts: List<ReportCutRow> = emptyList(),
    val entitlement: Entitlement = Entitlement.FREE,
    val message: String? = null,
) {
    val hasPlan: Boolean get() = planState != null
    val recordedLengthNm: Nm
        get() = Nm.sum(cuts.mapNotNull { it.actualNm })
}

data class ReportBarRow(
    val sequence: Int,
    val lengthNm: Nm,
    val trimStartNm: Nm,
    val trimEndNm: Nm,
    val kerfNm: Nm,
    val remainderNm: Nm,
    val parts: List<ReportPartRow>,
)

data class ReportPartRow(val label: String, val lengthNm: Nm)

data class ReportCutRow(
    val executionCreatedAt: Long,
    val sequence: Int,
    val label: String,
    val status: CutStepStatus,
    val plannedNm: Nm,
    val actualNm: Nm?,
)
