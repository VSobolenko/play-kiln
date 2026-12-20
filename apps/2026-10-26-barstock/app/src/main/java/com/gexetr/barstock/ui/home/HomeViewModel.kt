package com.gexetr.barstock.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.domain.repo.JobWriteResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.ProState
import com.gexetr.barstock.domain.pro.RefusalReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Home's state holder.
 *
 * Everything it shows is derived from the notebook, never remembered: the active count, the ticket
 * to resume and the stage of each recent job are all read from the same rows the other screens
 * write, so a reconcile performed in another screen is visible here without a refresh hook.
 */
class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val refusal = MutableStateFlow<RefusalReason?>(null)

    private data class Snapshot(
        val jobs: List<com.gexetr.barstock.domain.records.JobRecord>,
        val open: List<com.gexetr.barstock.domain.records.CutExecutionRecord>,
        val settings: AppSettings,
        val entitlement: com.gexetr.barstock.domain.model.Entitlement,
    )

    val state: StateFlow<HomeUiState> = combine(
        container.jobRepository.observeAllJobs(""),
        container.executionRepository.observeOpenExecutions(),
        container.settingsStore.settings,
        container.entitlements.entitlement,
    ) { jobs, open, settings, entitlement -> Snapshot(jobs, open, settings, entitlement) }
        .map { snapshot -> read(snapshot) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = HomeUiState(),
        )

    /** The paywall's reason, when the free ceiling refused the action. */
    val proRefusal: StateFlow<RefusalReason?> = refusal

    private suspend fun read(snapshot: Snapshot): HomeUiState {
        val active = snapshot.jobs.filter { it.status.isActive }
        val recent = snapshot.jobs.take(6).map { job ->
            val withParts = container.jobRepository.loadJob(job.id)
            val plan = container.planRepository.currentPlan(job.id)
            RecentJobUi(
                job = job,
                partCount = withParts?.parts?.size ?: 0,
                planState = plan?.state,
                updatedAt = job.updatedAt,
            )
        }
        val ticket = snapshot.open.firstOrNull()?.let { execution ->
            val loaded = container.executionRepository.loadTicket(execution.id)
            val job = snapshot.jobs.firstOrNull { it.id == execution.jobId }
            if (loaded == null || job == null) {
                null
            } else {
                OpenTicketUi(
                    executionId = execution.id,
                    jobId = job.id,
                    jobTitle = job.title,
                    done = loaded.steps.count {
                        it.status == CutStepStatus.COMPLETED ||
                            it.status == CutStepStatus.SKIPPED ||
                            it.status == CutStepStatus.PROBLEM
                    },
                    total = loaded.steps.size,
                )
            }
        }
        val lastExport = snapshot.settings.backup.lastExportedAtUtc
        val backupDue = snapshot.settings.backupReminder &&
            (lastExport == null || System.currentTimeMillis() - lastExport > BACKUP_REMINDER_INTERVAL_MS)

        return HomeUiState(
            loading = false,
            activeJobCount = active.size,
            jobLimit = ProPolicy.FREE_ACTIVE_JOB_LIMIT,
            entitlement = snapshot.entitlement,
            openTicket = ticket,
            recentJobs = recent,
            offcutCount = 0,
            backupDue = backupDue,
            settings = snapshot.settings,
        )
    }

    fun dismissProSheet() {
        refusal.value = null
    }

    /** Creates a job from the Home dialog; the ceiling is asked about here, before any row is written. */
    fun createJob(title: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val active = container.jobRepository.countActiveJobs()
            val decision = ProPolicy.canCreateJob(
                ProState(container.entitlements.entitlement.value, active),
            )
            if (decision is ProDecision.Refused) {
                refusal.value = decision.reason
                container.proPurchase.open()
                return@launch
            }
            when (val result = container.jobRepository.createJob(title)) {
                is JobWriteResult.Saved -> onCreated(result.job.id)
                is JobWriteResult.Refused -> Unit
            }
        }
    }

    private companion object {
        const val BACKUP_REMINDER_INTERVAL_MS: Long = 7L * 24 * 60 * 60 * 1_000
    }
}
