package com.gexetr.barstock.domain.repo

import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.records.CutExecutionRecord
import com.gexetr.barstock.domain.records.CutStepExecutionRecord

/*
 * The cut ticket's vocabulary, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so the
 * results and refusals a ticket screen renders are contracts here, not classes of the repository
 * that produces them. `data/repo/ExecutionRepository.kt` implements the operations and returns
 * these types; the records are the interfaces a Room row already satisfies.
 */

/** One ticket and its cut lines. */
data class Ticket(
    val execution: CutExecutionRecord,
    val steps: List<CutStepExecutionRecord>,
) {
    /** The first line still to be resolved, which is where a resuming ticket opens. */
    val firstUnresolved: CutStepExecutionRecord?
        get() = steps.firstOrNull { it.status == CutStepStatus.NOT_STARTED }
}

/** One purchase-option bar, named so a refusal can point at it. */
data class PurchaseBar(val planBarId: String, val sequence: Int)

/** What starting a ticket did. */
sealed interface StartResult {
    data class Started(val execution: CutExecutionRecord, val steps: List<CutStepExecutionRecord>) :
        StartResult

    /** A non-terminal ticket already existed; nothing was written and it is returned instead. */
    data class Resumed(val execution: CutExecutionRecord, val steps: List<CutStepExecutionRecord>) :
        StartResult

    data class Refused(val refusal: ExecutionRefusal) : StartResult
}

/** What a step transition did. */
sealed interface StepResult {
    data class Recorded(val step: CutStepExecutionRecord) : StepResult

    data class Refused(val refusal: ExecutionRefusal) : StepResult
}

/** What an execution-level transition did. */
sealed interface ExecutionResult {
    data class Updated(val execution: CutExecutionRecord) : ExecutionResult

    data class Refused(val refusal: ExecutionRefusal) : ExecutionResult
}

/**
 * Why a ticket action was refused. Every value names the row or the count the operator has to act
 * on; the UI resolves these keys into sentences, so no message is composed here.
 */
sealed interface ExecutionRefusal {
    data class JobMissing(val jobId: String) : ExecutionRefusal

    data class ExecutionMissing(val executionId: String) : ExecutionRefusal

    data class StepMissing(val stepId: String) : ExecutionRefusal

    data class RevisionNotNamed(val jobId: String) : ExecutionRefusal

    data class RevisionMissing(val revisionId: String) : ExecutionRefusal

    data class RevisionNotOfJob(val revisionId: String, val jobId: String) : ExecutionRefusal

    data class RevisionNotCurrent(val revisionId: String, val state: PlanState) : ExecutionRefusal

    data class RevisionNotExecutable(val status: SolverStatus) : ExecutionRefusal

    data class NoPlanBars(val revisionId: String) : ExecutionRefusal

    /** A purchase offer is not on the rack; the named bars have to be removed from the plan. */
    data class PurchaseBarsInRevision(
        val revisionId: String,
        val bars: List<PurchaseBar>,
    ) : ExecutionRefusal

    data class CorruptBar(val planBarId: String, val sequence: Int) : ExecutionRefusal

    data class NoCutSteps(val revisionId: String) : ExecutionRefusal

    data class ExecutionNotWorkable(
        val executionId: String,
        val status: ExecutionStatus,
    ) : ExecutionRefusal

    /** `REPLANNED` is written by the system for work that moved to a newer revision. */
    data class SystemOnlyStatus(val stepId: String) : ExecutionRefusal

    data class ProblemNoteRequired(val stepId: String) : ExecutionRefusal

    data class ActualOnUnstartedStep(val stepId: String) : ExecutionRefusal

    data class InvalidActualLength(val stepId: String, val nm: Long) : ExecutionRefusal

    /** Post-work abandonment: the counts are what was found, and reconciliation is the remedy. */
    data class BlockedByPhysicalWork(
        val executionId: String,
        val completedSteps: Int,
        val problemSteps: Int,
        val measuredSteps: Int,
    ) : ExecutionRefusal
}
