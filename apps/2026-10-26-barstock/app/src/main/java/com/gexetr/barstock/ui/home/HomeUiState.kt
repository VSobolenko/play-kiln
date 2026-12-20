package com.gexetr.barstock.ui.home

import androidx.compose.runtime.Immutable
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.PlanState

/** What Home reads, in one value: the bench, the ticket to resume, and the notebook's health. */
@Immutable
data class HomeUiState(
    val loading: Boolean = true,
    val activeJobCount: Int = 0,
    val jobLimit: Int = 3,
    val entitlement: Entitlement = Entitlement.FREE,
    val openTicket: OpenTicketUi? = null,
    val recentJobs: List<RecentJobUi> = emptyList(),
    val offcutCount: Int = 0,
    val backupDue: Boolean = false,
    val settings: AppSettings = AppSettings(),
) {
    val isPro: Boolean get() = entitlement == Entitlement.PRO

    /** Free tier with every slot taken: the create action opens the paywall instead of a form. */
    val atJobLimit: Boolean get() = !isPro && activeJobCount >= jobLimit
}

/** The job whose ticket is open, and how far it got. */
@Immutable
data class OpenTicketUi(
    val executionId: String,
    val jobId: String,
    val jobTitle: String,
    val done: Int,
    val total: Int,
)

/** One row of the recent list, with the stage the job is actually at. */
@Immutable
data class RecentJobUi(
    val job: JobRecord,
    val partCount: Int,
    val planState: PlanState?,
    val updatedAt: Long,
)
