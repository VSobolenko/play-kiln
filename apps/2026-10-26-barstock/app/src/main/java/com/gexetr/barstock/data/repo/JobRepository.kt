package com.gexetr.barstock.data.repo

import com.gexetr.barstock.data.db.BarstockDatabase
import com.gexetr.barstock.data.db.JobEntity
import com.gexetr.barstock.data.db.PartEntity
import com.gexetr.barstock.domain.ledger.Availability
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.PlanInput
import com.gexetr.barstock.domain.planning.PlanPart
import com.gexetr.barstock.domain.planning.SolverLimits
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.domain.records.PartRecord
import com.gexetr.barstock.domain.repo.JobRefusal
import com.gexetr.barstock.domain.repo.JobWriteResult
import com.gexetr.barstock.domain.repo.PartWriteResult
import com.gexetr.barstock.domain.repo.PlanInputBuild
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Jobs and their part rows: the operator's side of the app.
 *
 * ## A job is the unit of everything else
 *
 * One job owns its parts, its plan revisions, its cut tickets and (through them) its reservations.
 * Nothing here reaches into another job's rows: the only cross-job fact this repository reads is the
 * shelf, and it reads it through [Availability] so a hold belonging to another job can never be
 * silently spent here (annex A §A.19.1).
 *
 * ## `updatedAt` is a fact, not a formality
 *
 * The Home list is ordered by `Job.updatedAt` (see `JobDao.observeAll`), so every write that changes
 * anything a person would recognise as "this job" bumps it — including a part edit, which touches no
 * column of the job row and would otherwise leave the job at the bottom of the list. That is why
 * [touchJob] exists and why the part methods call it.
 *
 * ## Archived jobs stay in the database and leave the list
 *
 * `archivedAt` is set, the status is left alone: archiving is "take this off my screen", not "this
 * job was completed" and not "it was cancelled" — the closed set of `JobStatus` has a meaning for
 * each of those and none for this. The list filter therefore lives here, in one place, rather than
 * being forgotten by one screen and remembered by another.
 */
class JobRepository(
    private val database: BarstockDatabase,
    private val planSettings: suspend () -> PlanSnapshotSettings,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {

    private val jobDao get() = database.jobDao()
    private val partDao get() = database.partDao()

    /** The Home list, filtered by [query] over title, shop reference and customer reference. */
    fun observeJobs(query: String): Flow<List<JobRecord>> =
        jobDao.observeMatching(query).map { jobs -> jobs.filter { it.archivedAt == null } }

    /**
     * The same query **including** archived jobs, for the Jobs screen's archived filter only.
     * Everywhere else uses [observeJobs]: an archived job is still readable, and it is still not
     * part of the working list (annex B §B.4).
     */
    fun observeAllJobs(query: String): Flow<List<JobRecord>> = jobDao.observeMatching(query)

    /** One job with its parts in the operator's own order; absent when the job does not exist. */
    fun observeJob(jobId: String): Flow<JobWithParts?> =
        combine(jobDao.observeById(jobId), partDao.observeForJob(jobId)) { job, parts ->
            job?.let { JobWithParts(job = it, parts = parts) }
        }

    suspend fun loadJob(jobId: String): JobWithParts? {
        val job = jobDao.byId(jobId) ?: return null
        return JobWithParts(job = job, parts = partDao.forJob(jobId))
    }

    /**
     * The Free tier's three-saved-jobs reading (annex A §A.10). A count, not a policy: the
     * entitlement layer decides what to do with it, and a repository that refused the fourth job
     * would be a paywall the UI cannot explain.
     */
    suspend fun countActiveJobs(): Int = jobDao.countActive()

    suspend fun createJob(
        title: String,
        reference: String? = null,
        customerRef: String? = null,
        notes: String? = null,
    ): JobWriteResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return JobWriteResult.Refused(JobRefusal.TitleRequired)

        val now = clock()
        val job = JobEntity(
            id = newId(),
            title = cleanTitle,
            reference = reference.normalisedOrNull(),
            customerRef = customerRef.normalisedOrNull(),
            notes = notes.normalisedOrNull(),
            status = JobStatus.DRAFT,
            activePlanRevisionId = null,
            createdAt = now,
            updatedAt = now,
            archivedAt = null,
        )
        jobDao.insert(job)
        return JobWriteResult.Saved(job)
    }

    suspend fun updateJobDetails(
        jobId: String,
        title: String,
        reference: String? = null,
        customerRef: String? = null,
        notes: String? = null,
    ): JobWriteResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return JobWriteResult.Refused(JobRefusal.TitleRequired)
        val existing = jobDao.byId(jobId)
            ?: return JobWriteResult.Refused(JobRefusal.JobMissing(jobId))

        val updated = existing.copy(
            title = cleanTitle,
            reference = reference.normalisedOrNull(),
            customerRef = customerRef.normalisedOrNull(),
            notes = notes.normalisedOrNull(),
            updatedAt = clock(),
        )
        jobDao.update(updated)
        return JobWriteResult.Saved(updated)
    }

    suspend fun setJobStatus(jobId: String, status: JobStatus): JobWriteResult {
        val existing = jobDao.byId(jobId)
            ?: return JobWriteResult.Refused(JobRefusal.JobMissing(jobId))
        val now = clock()
        jobDao.setStatus(jobId, status, now)
        return JobWriteResult.Saved(existing.copy(status = status, updatedAt = now))
    }

    /**
     * Takes the job off the list without claiming an outcome. See the class KDoc: the status is
     * deliberately untouched, because `COMPLETED` and `CANCELLED` already mean something specific
     * and neither of them means "hidden".
     */
    suspend fun archiveJob(jobId: String): JobWriteResult {
        val existing = jobDao.byId(jobId)
            ?: return JobWriteResult.Refused(JobRefusal.JobMissing(jobId))
        val now = clock()
        val archived = existing.copy(archivedAt = now, updatedAt = now)
        jobDao.update(archived)
        return JobWriteResult.Saved(archived)
    }

    /**
     * The destructive path, and the only one that removes rows.
     *
     * Parts, revisions, bars, executions, steps and outcomes disappear with the job through their
     * cascading foreign keys. The screen asks first and names those records; this method does not
     * pretend the act is reversible (annex B §B.4, JobWorkbook "Archive preserves reading; delete is
     * destructive and named").
     */
    suspend fun deleteJob(jobId: String): Boolean = jobDao.deleteById(jobId) > 0

    /**
     * Copies a job's identity and its parts into a new `DRAFT` job with new ids.
     *
     * History is deliberately not copied: revisions, executions and outcomes belong to the job that
     * produced them, and a duplicate that carried them would claim work nobody did (JobWorkbook
     * "Rename and duplicate without copying history").
     */
    suspend fun duplicateJob(jobId: String): JobWriteResult {
        val source = loadJob(jobId)
            ?: return JobWriteResult.Refused(JobRefusal.JobMissing(jobId))
        val copy = createJob(
            title = source.job.title,
            reference = source.job.reference,
            customerRef = source.job.customerRef,
            notes = source.job.notes,
        )
        if (copy !is JobWriteResult.Saved) return copy
        for (part in source.parts) {
            addPart(
                jobId = copy.job.id,
                materialSpecId = part.materialSpecId,
                label = part.label,
                requestedNm = Nm(part.requestedNm),
                quantity = part.quantity,
                priority = part.priority,
                note = part.note,
            )
        }
        return copy
    }

    suspend fun addPart(
        jobId: String,
        materialSpecId: String,
        label: String,
        requestedNm: Nm,
        quantity: Int,
        priority: Int? = null,
        note: String? = null,
    ): PartWriteResult {
        val job = jobDao.byId(jobId)
            ?: return PartWriteResult.Refused(JobRefusal.JobMissing(jobId))
        val refusal = validatePart(materialSpecId, label, requestedNm, quantity)
        if (refusal != null) return PartWriteResult.Refused(refusal)

        val part = PartEntity(
            id = newId(),
            jobId = job.id,
            materialSpecId = materialSpecId,
            label = label.trim(),
            requestedNm = requestedNm.raw,
            quantity = quantity,
            priority = priority,
            note = note.normalisedOrNull(),
            sortOrder = partDao.nextSortOrder(jobId),
        )
        partDao.insert(part)
        touchJob(job)
        return PartWriteResult.Saved(part)
    }

    suspend fun updatePart(
        partId: String,
        materialSpecId: String,
        label: String,
        requestedNm: Nm,
        quantity: Int,
        priority: Int? = null,
        note: String? = null,
    ): PartWriteResult {
        val existing = partDao.byId(partId)
            ?: return PartWriteResult.Refused(JobRefusal.PartMissing(partId))
        val refusal = validatePart(materialSpecId, label, requestedNm, quantity)
        if (refusal != null) return PartWriteResult.Refused(refusal)

        val updated = existing.copy(
            materialSpecId = materialSpecId,
            label = label.trim(),
            requestedNm = requestedNm.raw,
            quantity = quantity,
            priority = priority,
            note = note.normalisedOrNull(),
        )
        partDao.update(updated)
        jobDao.byId(existing.jobId)?.let { touchJob(it) }
        return PartWriteResult.Saved(updated)
    }

    /** Returns `true` when a row was removed, `false` when the part was already gone. */
    suspend fun deletePart(partId: String): Boolean {
        val existing = partDao.byId(partId) ?: return false
        val removed = partDao.deleteById(partId) > 0
        if (removed) jobDao.byId(existing.jobId)?.let { touchJob(it) }
        return removed
    }

    /**
     * Rewrites `sortOrder` to `0..n-1` in the given order.
     *
     * The reorder is **refused** unless the ids are exactly the job's current parts. A partial list
     * would leave the untouched rows sharing an index with the reordered ones, and a UI that dropped
     * one id (a deleted row it had not refreshed) would silently scramble the plan order — which is
     * also the ticket's cut order.
     */
    suspend fun reorderParts(jobId: String, orderedPartIds: List<String>): JobWriteResult {
        val job = jobDao.byId(jobId)
            ?: return JobWriteResult.Refused(JobRefusal.JobMissing(jobId))
        val current = partDao.forJob(jobId).map { it.id }.toSet()
        if (orderedPartIds.size != current.size || orderedPartIds.toSet() != current) {
            return JobWriteResult.Refused(JobRefusal.ReorderMismatch(jobId))
        }
        orderedPartIds.forEachIndexed { index, partId -> partDao.setSortOrder(partId, index) }
        return JobWriteResult.Saved(touchJob(job))
    }

    /**
     * The consistent snapshot the solver plans against (annex A §A.7).
     *
     * It is built in one place so what a plan was computed from is exactly what a revision is checked
     * against later — a second builder would be a second definition of "the same plan", and the
     * digest would disagree with itself for reasons no screen could show.
     *
     * `blockedByOtherJobs` is deliberately **empty** here. The digest covers it, and its text names a
     * holding job — a mutable label. A job rename would then change the digest and mark an untouched
     * revision `STALE`. The blockages are reported live by
     * [com.gexetr.barstock.data.ledger.Availability.blockedMaterials] instead, where they belong: they
     * describe the shelf right now, not the plan that was made from it.
     *
     * `inventoryVersion` is recorded and never decides staleness (DEC-cut-12).
     */
    suspend fun buildPlanInput(jobId: String): PlanInputBuild {
        val job = jobDao.byId(jobId) ?: return PlanInputBuild.JobMissing(jobId)
        val settings = planSettings()
        val parts = partDao.forJob(jobId)
        val batches = database.inventoryBatchDao().onHand()
        // Every piece, not only the AVAILABLE ones: a piece this job holds is usable by this job and
        // must appear as a candidate flagged `reservedForThisJob` (annex A §A.19.1, `D2-b`).
        val pieces = database.stockPieceDao().all()
        val reservations = database.stockReservationDao().allActive()
        val options = database.stockOptionDao().active()

        val projection = Availability.candidates(
            batches = batches,
            pieces = pieces,
            reservations = reservations,
            options = options,
            jobId = job.id,
        )

        return PlanInputBuild.Ready(
            PlanInput(
                jobId = job.id,
                parts = parts.map { part ->
                    PlanPart(
                        partId = part.id,
                        materialSpecId = part.materialSpecId,
                        label = part.label,
                        requestedNm = Nm(part.requestedNm),
                        quantity = part.quantity,
                    )
                },
                candidates = projection.candidates,
                kerfNm = settings.kerfNm,
                trimStartNm = settings.trimStartNm,
                trimEndNm = settings.trimEndNm,
                precision = settings.precision,
                objective = settings.objective,
                minReusableNm = settings.minReusableNm,
                // No persisted compatibility-group table exists yet (see `Entities.kt`), so a group
                // cannot be read back. Empty is the honest value: an inferred grouping would admit
                // cross-spec material that nobody asserted.
                compatibilityGroups = emptyList(),
                blockedByOtherJobs = emptyList(),
                inventoryVersion = database.stockMovementDao().count().toLong(),
                limits = settings.limits,
            ),
        )
    }

    private suspend fun touchJob(job: JobEntity): JobEntity {
        val updated = job.copy(updatedAt = clock())
        jobDao.update(updated)
        return updated
    }

    private suspend fun validatePart(
        materialSpecId: String,
        label: String,
        requestedNm: Nm,
        quantity: Int,
    ): JobRefusal? {
        if (database.materialSpecDao().byId(materialSpecId) == null) {
            return JobRefusal.MaterialMissing(materialSpecId)
        }
        if (label.trim().isEmpty()) return JobRefusal.PartLabelRequired
        if (requestedNm.raw < Nm.MIN_RAW || requestedNm.raw > Nm.MAX_RAW) {
            return JobRefusal.InvalidLength(requestedNm.raw)
        }
        if (quantity < PlanInput.MIN_QUANTITY || quantity > PlanInput.MAX_QUANTITY) {
            return JobRefusal.InvalidQuantity(quantity)
        }
        return null
    }
}

/** A job with its parts, in the operator's order. Declared as the domain's records so `ui/` never sees a row. */
data class JobWithParts(
    val job: JobRecord,
    val parts: List<PartRecord>,
)

/** The settings a plan snapshot is built with, as values — never a live DataStore handle. */
data class PlanSnapshotSettings(
    val kerfNm: Nm,
    val trimStartNm: Nm,
    val trimEndNm: Nm,
    val precision: DisplayPrecision,
    val objective: Objective,
    val minReusableNm: Nm,
    val limits: SolverLimits = SolverLimits(),
) {
    companion object {
        /** 1/8 in — a common blade; the shop overrides it in Settings. */
        val DEFAULT_KERF: Nm = Nm(Nm.NM_PER_INCH / 8L)

        /** 12 in — the default reusable-remainder floor (annex A §A.6). */
        val DEFAULT_MIN_REUSABLE: Nm = Nm(Nm.NM_PER_INCH * 12L)

        val DEFAULT: PlanSnapshotSettings = PlanSnapshotSettings(
            kerfNm = DEFAULT_KERF,
            trimStartNm = Nm.ZERO,
            trimEndNm = Nm.ZERO,
            precision = DisplayPrecision.DEFAULT,
            objective = Objective.MINIMIZE_NEW_PURCHASE,
            minReusableNm = DEFAULT_MIN_REUSABLE,
        )
    }
}


/** Trimmed, blank-tolerant text: an empty field is `null`, never `""`. */
internal fun String?.normalisedOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
