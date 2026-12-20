package com.gexetr.barstock.ui.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.repo.JobWriteResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.ProState
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.common.UiNote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class JobsFilter { ALL, ACTIVE, DONE, ARCHIVED }

/** One list row: the job plus the two derived readings a row carries (annex B �B.4). */
data class JobRow(val job: JobRecord, val partCount: Int)

data class JobsUiState(
    val loading: Boolean = true,
    val rows: List<JobRow> = emptyList(),
    val filter: JobsFilter = JobsFilter.ACTIVE,
    val query: String = "",
    val entitlement: Entitlement = Entitlement.FREE,
    val activeJobCount: Int = 0,
    val note: UiNote? = null,
    val proRefusal: RefusalReason? = null,
    val archivedCount: Int = 0,
    val createdJobId: String? = null,
) {
    val isEmptyNotebook: Boolean get() = rows.isEmpty() && query.isBlank() && filter == JobsFilter.ACTIVE &&
        activeJobCount == 0 && archivedCount == 0
}

@OptIn(ExperimentalCoroutinesApi::class)
class JobsViewModel(private val container: AppContainer) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(JobsFilter.ACTIVE)
    private val note = MutableStateFlow<UiNote?>(null)
    private val proRefusal = MutableStateFlow<RefusalReason?>(null)
    private val refresh = MutableStateFlow(0L)
    private val createdJobId = MutableStateFlow<String?>(null)

    private val allRows = combine(query, refresh) { text, _ -> text }
        .flatMapLatest { text -> container.jobRepository.observeAllJobs(text) }
        .map { jobs ->
            jobs.map { job ->
                JobRow(job = job, partCount = container.jobRepository.loadJob(job.id)?.parts?.size ?: 0)
            }
        }

    private val entitlement = container.entitlements.entitlement

    val state: StateFlow<JobsUiState> = combine(
        allRows,
        filter,
        note,
        entitlement,
        combine(query, proRefusal) { q, r -> q to r },
    ) { rows, selectedFilter, currentNote, tier, queryAndRefusal ->
        val active = rows.count { it.job.archivedAt == null && it.job.status.isActive }
        val visible = rows
            .filter { row ->
                when (selectedFilter) {
                    JobsFilter.ALL -> row.job.archivedAt == null
                    JobsFilter.ACTIVE -> row.job.archivedAt == null && row.job.status.isActive
                    JobsFilter.DONE -> row.job.archivedAt == null &&
                        (row.job.status == JobStatus.COMPLETED || row.job.status == JobStatus.CANCELLED)
                    JobsFilter.ARCHIVED -> row.job.archivedAt != null
                }
            }
            .sortedByDescending { it.job.updatedAt }
        JobsUiState(
            loading = false,
            rows = visible,
            filter = selectedFilter,
            query = queryAndRefusal.first,
            entitlement = tier,
            activeJobCount = active,
            note = currentNote,
            proRefusal = queryAndRefusal.second,
            archivedCount = rows.count { it.job.archivedAt != null },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JobsUiState())

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: JobsFilter) {
        filter.value = value
    }

    fun dismissNote() {
        note.value = null
    }

    fun dismissProSheet() {
        proRefusal.value = null
    }

    /**
     * Creating a job is the one place the free-tier ceiling is asked about (annex A �A.10). At the
     * limit the refusal opens the sheet and the three existing jobs stay untouched.
     */
    fun createJob(title: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val active = container.jobRepository.countActiveJobs()
            val decision = ProPolicy.canCreateJob(
                ProState(entitlement = container.entitlements.entitlement.value, activeJobCount = active),
            )
            if (decision is ProDecision.Refused) {
                proRefusal.value = decision.reason
                container.proPurchase.open()
                return@launch
            }
            when (val result = container.jobRepository.createJob(title)) {
                is com.gexetr.barstock.domain.repo.JobWriteResult.Saved -> {
                    refresh.value = refresh.value + 1
                    onCreated(result.job.id)
                }
                is com.gexetr.barstock.domain.repo.JobWriteResult.Refused ->
                    note.value = UiNote(com.gexetr.barstock.ui.common.NoteKind.CREATE_FAILED, isError = true)
            }
        }
    }

    fun archive(jobId: String) {
        viewModelScope.launch {
            when (val result = container.jobRepository.archiveJob(jobId)) {
                is com.gexetr.barstock.domain.repo.JobWriteResult.Saved -> {
                    refresh.value = refresh.value + 1
                }
                is com.gexetr.barstock.domain.repo.JobWriteResult.Refused ->
                    note.value = UiNote(com.gexetr.barstock.ui.common.NoteKind.ARCHIVE_FAILED, isError = true)
            }
        }
    }

    fun delete(jobId: String) {
        viewModelScope.launch {
            container.jobRepository.deleteJob(jobId)
            refresh.value = refresh.value + 1
        }
    }

    fun duplicate(jobId: String) {
        viewModelScope.launch {
            when (container.jobRepository.duplicateJob(jobId)) {
                is com.gexetr.barstock.domain.repo.JobWriteResult.Saved -> {
                    refresh.value = refresh.value + 1
                    note.value = UiNote(com.gexetr.barstock.ui.common.NoteKind.RECORD_ADDED)
                }
                is com.gexetr.barstock.domain.repo.JobWriteResult.Refused ->
                    note.value = UiNote(com.gexetr.barstock.ui.common.NoteKind.DUPLICATE_FAILED, isError = true)
            }
        }
    }
}
