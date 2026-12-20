package com.gexetr.barstock.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.model.JobStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Completed and archived jobs, newest first — the shop's own record of work that reached a plan. */
class HistoryViewModel(private val container: AppContainer) : ViewModel() {

    private val mutableState = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            container.jobRepository.observeAllJobs("").collect { jobs ->
                val finished = jobs.filter { it.status == JobStatus.COMPLETED || it.archivedAt != null }
                mutableState.value = mutableState.value.copy(loading = false, jobs = finished)
            }
        }
    }

    fun setFilter(filter: HistoryFilter) {
        mutableState.value = mutableState.value.copy(filter = filter)
    }
}

enum class HistoryFilter { ALL, COMPLETE, ARCHIVED }

data class HistoryState(
    val loading: Boolean = true,
    val filter: HistoryFilter = HistoryFilter.ALL,
    val jobs: List<JobRecord> = emptyList(),
) {
    val visible: List<JobRecord>
        get() = when (filter) {
            HistoryFilter.ALL -> jobs
            HistoryFilter.COMPLETE -> jobs.filter { it.status == JobStatus.COMPLETED }
            HistoryFilter.ARCHIVED -> jobs.filter { it.archivedAt != null }
        }
}
