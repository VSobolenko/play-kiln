package com.gexetr.barstock.data.repo

import androidx.room.withTransaction
import com.gexetr.barstock.data.db.BarstockDatabase
import com.gexetr.barstock.data.db.PlanBarEntity
import com.gexetr.barstock.data.db.PlanRevisionEntity
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.planning.PlanBarParts
import com.gexetr.barstock.domain.planning.PlanInput
import com.gexetr.barstock.domain.planning.PlanInputDigest
import com.gexetr.barstock.domain.planning.PlanResult
import com.gexetr.barstock.domain.planning.PlanSnapshots
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.repo.CurrentPlan
import com.gexetr.barstock.domain.repo.PlanInputBuild
import com.gexetr.barstock.domain.repo.PlanRefusal
import com.gexetr.barstock.domain.repo.RevisionWithBars
import com.gexetr.barstock.domain.repo.SaveRevisionResult
import com.gexetr.barstock.domain.repo.StaleSweep
import java.util.UUID
import kotlinx.coroutines.flow.Flow

/**
 * Plan revisions: what was planned, from what, and whether it still holds.
 *
 * ## A revision is immutable evidence, so the only thing that changes is its state
 *
 * The bars, the totals, the snapshot and the digest are written once and never edited. What moves is
 * `state`, and it moves for exactly one reason: the shop's inputs changed since the plan was made.
 * Re-planning writes a **new** revision and marks the old one `SUPERSEDED`, because the operator's
 * question is never "what does the plan say now" — it is "what did the plan say when I printed the
 * ticket", and an edited row cannot answer that.
 *
 * ## Staleness is a digest comparison, never a counter
 *
 * `inventoryVersion` is recorded on the revision and **deliberately not used** to decide staleness
 * (DEC-cut-12, and `PlanInputDigest`'s own KDoc). A receipt of material this job cannot use bumps the
 * global version; the job's candidate set is unchanged; blocking on the counter would teach the
 * operator to click through the warning, which is how a real one gets through. So the check rebuilds
 * the job's snapshot from the database **now** and compares its digest with the one the plan was
 * saved with. Equal → `CURRENT`; different → `STALE`.
 *
 * Rebuilding means the check is honest about everything the digest covers (parts, quantities,
 * candidates and their usable quantities, kerf, trims, precision, objective, `minReusable`, engine
 * version) and about nothing else.
 *
 * ## Reading does not write
 *
 * [currentPlan] recomputes the state and returns it; it does not persist it. [sweepStale] is the one
 * call that writes the recomputed state, and it exists so the sweep happens at a moment the app
 * chooses (opening a job, say) rather than as a side effect of every read.
 */
class PlanRepository(
    private val database: BarstockDatabase,
    private val jobRepository: JobRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {

    private val revisionDao get() = database.planRevisionDao()
    private val barDao get() = database.planBarDao()

    fun observeRevisions(jobId: String): Flow<List<PlanRevisionEntity>> = revisionDao.observeForJob(jobId)

    /**
     * Persists one produced plan as a revision plus its bars, inside one transaction.
     *
     * The supersede-then-insert order matters: marking the previous revision `SUPERSEDED` with this
     * revision's id and inserting this one are one decision, and a crash between them would leave a
     * job with two `CURRENT` revisions.
     *
     * `inputDigest` is stored as the engine reported it and is **not** recomputed for the row — the
     * digest is evidence of the input the solver actually used. [SaveRevisionResult.Saved
     * .digestMatchesSnapshot] reports whether that digest agrees with the `input` handed in here, so a
     * caller that passed a stale snapshot sees it in the result instead of in a mysterious `STALE`
     * reading three screens later.
     */
    suspend fun saveRevision(
        jobId: String,
        input: PlanInput,
        result: PlanResult.Success,
    ): SaveRevisionResult {
        if (input.jobId != jobId) {
            return SaveRevisionResult.Refused(PlanRefusal.JobMismatch(input.jobId, jobId))
        }
        // A cancelled or failed run is not a plan and must never become a revision (annex A §A.7).
        if (result.status == SolverStatus.CANCELLED || result.status == SolverStatus.FAILED) {
            return SaveRevisionResult.Refused(PlanRefusal.NotAPlan(result.status))
        }

        return database.withTransaction {
            val job = database.jobDao().byId(jobId)
                ?: return@withTransaction SaveRevisionResult.Refused(PlanRefusal.JobMissing(jobId))

            val revisionId = newId()
            val now = clock()

            // Only the live revisions can be superseded; a `SUPERSEDED` row already names its
            // successor and rewriting that link would erase the chain the history screen draws.
            for (live in revisionDao.liveForJob(jobId)) {
                revisionDao.setState(live.id, PlanState.SUPERSEDED, revisionId)
            }

            val revision = PlanRevisionEntity(
                id = revisionId,
                jobId = jobId,
                engineVersion = result.engineVersion,
                inputDigest = result.inputDigest,
                snapshotJson = PlanSnapshots.encode(input),
                kerfNm = input.kerfNm.raw,
                trimStartNm = input.trimStartNm.raw,
                trimEndNm = input.trimEndNm.raw,
                precision = input.precision,
                objective = input.objective,
                solverStatus = result.status,
                totalsJson = PlanSnapshots.encodeTotals(result.totals),
                state = PlanState.CURRENT,
                supersededBy = null,
                createdAt = now,
            )
            revisionDao.insert(revision)

            val bars = result.bars
                .sortedWith(compareBy({ it.sequence }, { it.sourceId ?: "" }))
                .map { bar ->
                    PlanBarEntity(
                        // Derived from the revision, not random: a bar id appears in step rows and
                        // in outcomes, and a stable derivation makes a printed ticket reproducible.
                        id = planBarIdFor(revisionId, bar.sequence),
                        planRevisionId = revisionId,
                        sequence = bar.sequence,
                        sourceKind = bar.sourceKind,
                        sourceId = bar.sourceId,
                        lengthNm = bar.lengthNm.raw,
                        trimStartNm = bar.trimStartNm.raw,
                        trimEndNm = bar.trimEndNm.raw,
                        kerfNm = bar.kerfNm.raw,
                        remainderNm = bar.remainderNm.raw,
                        partsJson = PlanBarParts.encode(bar.parts),
                    )
                }
            if (bars.isNotEmpty()) barDao.insertAll(bars)

            database.jobDao().setActivePlanRevision(jobId, revisionId, now)

            SaveRevisionResult.Saved(
                revision = revision,
                bars = bars,
                digestMatchesSnapshot = PlanInputDigest.compute(input) == result.inputDigest,
            )
        }
    }

    /**
     * The newest revision for the job with its bars, its totals and its **recomputed** state.
     *
     * `revision.state` is the stored value; [CurrentPlan.state] is what the shop should believe now.
     * They differ exactly while a sweep has not run yet, which is why both are returned rather than
     * one of them being quietly written.
     */
    suspend fun currentPlan(jobId: String): CurrentPlan? {
        val revision = revisionDao.latestForJob(jobId) ?: return null
        val bars = barDao.forRevision(revision.id)
        val freshDigest = freshDigest(jobId)
        return CurrentPlan(
            revision = revision,
            bars = bars,
            storedState = revision.state,
            state = recomputePlanState(revision.state, revision.inputDigest, freshDigest),
            verified = freshDigest != null,
            totals = PlanSnapshots.decodeTotals(revision.totalsJson),
        )
    }

    suspend fun loadRevision(revisionId: String): RevisionWithBars? {
        val revision = revisionDao.byId(revisionId) ?: return null
        return RevisionWithBars(
            revision = revision,
            bars = barDao.forRevision(revisionId),
            totals = PlanSnapshots.decodeTotals(revision.totalsJson),
        )
    }

    /**
     * Recomputes and **persists** the state of every live revision of one job.
     *
     * It walks the live pair only (`CURRENT`/`STALE`): a `SUPERSEDED` revision is history and its
     * state is the record that it was replaced, so re-deriving it would overwrite the only evidence
     * of the chain. A job whose snapshot cannot be built (the job is gone) is left untouched and
     * counted in [StaleSweep.unverified] rather than guessed at.
     */
    suspend fun sweepStale(jobId: String): StaleSweep = database.withTransaction {
        val freshDigest = freshDigest(jobId)
        val live = revisionDao.liveForJob(jobId)
        if (freshDigest == null) {
            return@withTransaction StaleSweep(
                examined = live.size,
                markedStale = 0,
                restoredToCurrent = 0,
                unverified = live.size,
            )
        }

        var markedStale = 0
        var restored = 0
        for (revision in live) {
            val recomputed = recomputePlanState(revision.state, revision.inputDigest, freshDigest)
            if (recomputed == revision.state) continue
            revisionDao.setState(revision.id, recomputed, revision.supersededBy)
            when (recomputed) {
                PlanState.STALE -> markedStale++
                PlanState.CURRENT -> restored++
                // `liveForJob` cannot return a superseded row, so this case is unreachable by
                // construction and is stated rather than silently folded into a counter.
                PlanState.SUPERSEDED -> Unit
            }
        }
        StaleSweep(
            examined = live.size,
            markedStale = markedStale,
            restoredToCurrent = restored,
            unverified = 0,
        )
    }

    private suspend fun freshDigest(jobId: String): String? =
        when (val built = jobRepository.buildPlanInput(jobId)) {
            is PlanInputBuild.Ready -> PlanInputDigest.compute(built.input)
            is PlanInputBuild.JobMissing -> null
        }

    private fun planBarIdFor(revisionId: String, sequence: Int): String = "$revisionId#$sequence"
}

/**
 * Recomputes a revision's state from a freshly built digest.
 *
 * `SUPERSEDED` is sticky: a revision that was replaced was replaced, and no later change to the
 * shelf makes it the current plan again. A `null` fresh digest (no snapshot could be built) also
 * leaves the stored value alone — inventing `STALE` from an absence of information is a claim the
 * data does not support, and `CurrentPlan.verified` carries that gap to the UI instead.
 *
 * Pure, so it is tested without a database: `PlanRepositoryTest.recomputePlanState`.
 */
internal fun recomputePlanState(
    storedState: PlanState,
    storedDigest: String,
    freshDigest: String?,
): PlanState = when (storedState) {
    PlanState.SUPERSEDED -> PlanState.SUPERSEDED
    PlanState.CURRENT -> if (freshDigest == null) storedState else digestState(storedDigest, freshDigest)
    PlanState.STALE -> if (freshDigest == null) storedState else digestState(storedDigest, freshDigest)
}

private fun digestState(storedDigest: String, freshDigest: String): PlanState =
    if (storedDigest == freshDigest) PlanState.CURRENT else PlanState.STALE


