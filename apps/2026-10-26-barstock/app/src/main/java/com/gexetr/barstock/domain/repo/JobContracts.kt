package com.gexetr.barstock.domain.repo

import com.gexetr.barstock.domain.planning.PlanInput
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.domain.records.PartRecord

/*
 * What a job or part write is asked for and what it answers, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so a ViewModel
 * cannot name a Room entity or a repository's own result type. `data/repo/JobRepository.kt` implements
 * these results with the entities it writes; the records are the interfaces those entities satisfy.
 */

/** The job a write produced, or why it did not. */
sealed interface JobWriteResult {
    data class Saved(val job: JobRecord) : JobWriteResult

    data class Refused(val refusal: JobRefusal) : JobWriteResult
}

/** The part a write produced, or why it did not. */
sealed interface PartWriteResult {
    data class Saved(val part: PartRecord) : PartWriteResult

    data class Refused(val refusal: JobRefusal) : PartWriteResult
}

/** The snapshot, or the reason there isn't one. */
sealed interface PlanInputBuild {
    data class Ready(val input: PlanInput) : PlanInputBuild

    data class JobMissing(val jobId: String) : PlanInputBuild
}

/** Why a job or part write was refused. Every value names the field the operator has to fix. */
sealed interface JobRefusal {
    data object TitleRequired : JobRefusal

    data object PartLabelRequired : JobRefusal

    data class JobMissing(val jobId: String) : JobRefusal

    data class PartMissing(val partId: String) : JobRefusal

    data class MaterialMissing(val materialSpecId: String) : JobRefusal

    /** Outside `Nm.MIN_RAW..Nm.MAX_RAW`; a length outside the supported range is refused, not clamped. */
    data class InvalidLength(val nm: Long) : JobRefusal

    /** Outside `PlanInput.MIN_QUANTITY..PlanInput.MAX_QUANTITY`. */
    data class InvalidQuantity(val quantity: Int) : JobRefusal

    data class ReorderMismatch(val jobId: String) : JobRefusal
}
