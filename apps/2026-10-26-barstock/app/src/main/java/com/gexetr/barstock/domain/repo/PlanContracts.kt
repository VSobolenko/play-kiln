package com.gexetr.barstock.domain.repo

import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.planning.PlanTotals
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.records.PlanBarRecord
import com.gexetr.barstock.domain.records.PlanRevisionRecord

/*
 * What a plan read or save is asked for and what it answers, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so a plan
 * screen cannot name a Room entity or a repository's own result type. `data/repo/PlanRepository.kt`
 * implements these results with the entities it writes; the records are the interfaces those entities
 * satisfy.
 */

/** A revision with everything the plan screen draws, and the state it should believe. */
data class CurrentPlan(
    val revision: PlanRevisionRecord,
    val bars: List<PlanBarRecord>,
    val storedState: PlanState,
    val state: PlanState,
    /** `false` when the snapshot could not be rebuilt, so [state] is the stored value unverified. */
    val verified: Boolean,
    val totals: PlanTotals?,
)

/** One revision with its bars, for the history screen. */
data class RevisionWithBars(
    val revision: PlanRevisionRecord,
    val bars: List<PlanBarRecord>,
    val totals: PlanTotals?,
)

/** What a stale sweep changed, so a caller can report it instead of guessing. */
data class StaleSweep(
    val examined: Int,
    val markedStale: Int,
    val restoredToCurrent: Int,
    val unverified: Int,
)

/** What saving a revision did. */
sealed interface SaveRevisionResult {
    data class Saved(
        val revision: PlanRevisionRecord,
        val bars: List<PlanBarRecord>,
        val digestMatchesSnapshot: Boolean,
    ) : SaveRevisionResult

    data class Refused(val refusal: PlanRefusal) : SaveRevisionResult
}

/** Why a revision was not saved. */
sealed interface PlanRefusal {
    data class JobMissing(val jobId: String) : PlanRefusal

    data class JobMismatch(val inputJobId: String, val jobId: String) : PlanRefusal

    /** A cancelled or failed run is not a plan; nothing is written for one (annex A §A.7). */
    data class NotAPlan(val status: SolverStatus) : PlanRefusal
}
