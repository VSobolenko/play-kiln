package com.gexetr.barstock.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.model.RemainderDisposition
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.StockPieceStatus
import kotlinx.coroutines.flow.Flow

/*
 * The data-access surface, one interface per entity (annex A §A.6).
 *
 * Three rules hold across this whole file and are not repeated on every method:
 *
 * 1. **Every list query has a deterministic `ORDER BY`.** A query whose order is left to SQLite
 *    returns rows in whatever order the plan happens to produce, and a UI that renders it — or a
 *    digest computed over it — then differs between two reads of the same data. Ordering is stated
 *    per query, always ending in a unique column (`id`) so ties cannot swap.
 * 2. **`Flow` where a screen observes, `suspend` where one read answers a question.** A `Flow` for a
 *    one-shot read keeps a Room observer and an open cursor alive for nothing; a `suspend` for a
 *    list a screen watches means the screen polls.
 * 3. **No DAO decides a business rule.** A guard lives in the ledger writer or the repository that
 *    owns it, so it is written once and can be read in one place. A `WHERE` clause may narrow what
 *    is *returned*, never what is *allowed*.
 *
 * `StockMovementDao` is deliberately the shortest interface in the file: it has no update and no
 * delete. History is append-only (annex A §A.8), and a missing method is a stronger guarantee than
 * a comment saying not to call one.
 */

/** Jobs and the parts that belong to them. */
@Dao
interface JobDao {

    /** The Home list: most recently touched first, `id` breaking ties. */
    @Query("SELECT * FROM `job` ORDER BY updatedAt DESC, id ASC")
    fun observeAll(): Flow<List<JobEntity>>

    /**
     * The same list narrowed by a free-text search over the title, the shop reference and the
     * customer reference. An empty query returns everything, so the screen does not need two paths.
     */
    @Query(
        """
        SELECT * FROM `job`
        WHERE :query = ''
           OR title LIKE '%' || :query || '%'
           OR COALESCE(reference, '') LIKE '%' || :query || '%'
           OR COALESCE(customerRef, '') LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC, id ASC
        """,
    )
    fun observeMatching(query: String): Flow<List<JobEntity>>

    @Query("SELECT * FROM `job` WHERE id = :jobId")
    fun observeById(jobId: String): Flow<JobEntity?>

    @Query("SELECT * FROM `job` WHERE id = :jobId")
    suspend fun byId(jobId: String): JobEntity?

    @Query("SELECT * FROM `job` ORDER BY updatedAt DESC, id ASC")
    suspend fun all(): List<JobEntity>

    /**
     * The Free tier's three-saved-jobs count (annex A §A.10). Active is `status !in
     * {COMPLETED, CANCELLED}` — the same predicate as [JobStatus.isActive], written here as SQL
     * because counting must not load every row to throw most of them away.
     */
    @Query("SELECT COUNT(*) FROM `job` WHERE status NOT IN ('COMPLETED', 'CANCELLED')")
    suspend fun countActive(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(job: JobEntity)

    @Update
    suspend fun update(job: JobEntity)

    @Query("UPDATE `job` SET status = :status, updatedAt = :updatedAt WHERE id = :jobId")
    suspend fun setStatus(jobId: String, status: JobStatus, updatedAt: Long)

    @Query("UPDATE `job` SET activePlanRevisionId = :revisionId, updatedAt = :updatedAt WHERE id = :jobId")
    suspend fun setActivePlanRevision(jobId: String, revisionId: String?, updatedAt: Long)

    @Query(
        "UPDATE `job` SET status = :status, archivedAt = :archivedAt, updatedAt = :updatedAt " +
            "WHERE id = :jobId",
    )
    suspend fun archive(jobId: String, status: JobStatus, archivedAt: Long, updatedAt: Long)

    /**
     * The destructive path the Jobs overflow offers. Parts, revisions, bars, executions, steps and
     * outcomes go with it through their `ON DELETE CASCADE` foreign keys — which is exactly why the
     * screen's confirmation names those records before this is called.
     */
    @Query("DELETE FROM `job` WHERE id = :jobId")
    suspend fun deleteById(jobId: String): Int
}

@Dao
interface PartDao {

    /** Plan order: the operator's own row order, `id` breaking ties. */
    @Query("SELECT * FROM `part` WHERE jobId = :jobId ORDER BY sortOrder ASC, id ASC")
    fun observeForJob(jobId: String): Flow<List<PartEntity>>

    @Query("SELECT * FROM `part` WHERE jobId = :jobId ORDER BY sortOrder ASC, id ASC")
    suspend fun forJob(jobId: String): List<PartEntity>

    @Query("SELECT * FROM `part` WHERE id = :partId")
    suspend fun byId(partId: String): PartEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(part: PartEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(parts: List<PartEntity>)

    @Update
    suspend fun update(part: PartEntity)

    @Query("DELETE FROM `part` WHERE id = :partId")
    suspend fun deleteById(partId: String): Int

    @Query("DELETE FROM `part` WHERE jobId = :jobId")
    suspend fun deleteForJob(jobId: String): Int

    /** The next free row position; `-1 + 1 = 0` for the first row of a job. */
    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM `part` WHERE jobId = :jobId")
    suspend fun nextSortOrder(jobId: String): Int

    @Query("SELECT COUNT(*) FROM `part` WHERE jobId = :jobId")
    suspend fun countForJob(jobId: String): Int

    @Query("UPDATE `part` SET sortOrder = :sortOrder WHERE id = :partId")
    suspend fun setSortOrder(partId: String, sortOrder: Int)
}

@Dao
interface MaterialSpecDao {

    /** The catalogue, alphabetical and therefore stable across a rename of any single row. */
    @Query("SELECT * FROM `material_spec` ORDER BY displayName COLLATE NOCASE ASC, id ASC")
    fun observeAll(): Flow<List<MaterialSpecEntity>>

    @Query(
        "SELECT * FROM `material_spec` WHERE archived = 0 " +
            "ORDER BY displayName COLLATE NOCASE ASC, id ASC",
    )
    fun observeUsable(): Flow<List<MaterialSpecEntity>>

    @Query("SELECT * FROM `material_spec` ORDER BY displayName COLLATE NOCASE ASC, id ASC")
    suspend fun all(): List<MaterialSpecEntity>

    @Query(
        "SELECT * FROM `material_spec` WHERE archived = 0 " +
            "ORDER BY displayName COLLATE NOCASE ASC, id ASC",
    )
    suspend fun usable(): List<MaterialSpecEntity>

    @Query("SELECT * FROM `material_spec` WHERE id = :specId")
    suspend fun byId(specId: String): MaterialSpecEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(spec: MaterialSpecEntity)

    @Update
    suspend fun update(spec: MaterialSpecEntity)

    @Query("UPDATE `material_spec` SET archived = :archived WHERE id = :specId")
    suspend fun setArchived(specId: String, archived: Boolean)

    @Query("SELECT COUNT(*) FROM `stock_option` WHERE materialSpecId = :specId AND active = 1")
    suspend fun activeOptionCount(specId: String): Int
}

@Dao
interface StockOptionDao {

    /** Purchase candidates for one material: shortest first, so the list reads like a price sheet. */
    @Query(
        "SELECT * FROM `stock_option` WHERE materialSpecId = :specId AND active = 1 " +
            "ORDER BY lengthNm ASC, id ASC",
    )
    fun observeActiveForSpec(specId: String): Flow<List<StockOptionEntity>>

    @Query(
        "SELECT * FROM `stock_option` WHERE materialSpecId = :specId AND active = 1 " +
            "ORDER BY lengthNm ASC, id ASC",
    )
    suspend fun activeForSpec(specId: String): List<StockOptionEntity>

    /**
     * Every purchase candidate, for one plan. Ordered by material, then length, then id: the plan's
     * snapshot and its digest are computed over this order, so it is part of the contract.
     */
    @Query("SELECT * FROM `stock_option` WHERE active = 1 ORDER BY materialSpecId ASC, lengthNm ASC, id ASC")
    suspend fun active(): List<StockOptionEntity>

    @Query("SELECT * FROM `stock_option` ORDER BY materialSpecId ASC, lengthNm ASC, id ASC")
    fun observeAll(): Flow<List<StockOptionEntity>>

    @Query("SELECT * FROM `stock_option` WHERE id = :optionId")
    suspend fun byId(optionId: String): StockOptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(option: StockOptionEntity)

    @Query("DELETE FROM `stock_option` WHERE id = :optionId")
    suspend fun deleteById(optionId: String): Int
}

@Dao
interface InventoryBatchDao {

    /** Groups identical bars by material and length: the rack as a list, not a bag of rows. */
    @Query(
        "SELECT * FROM `inventory_batch` ORDER BY materialSpecId ASC, lengthNm ASC, id ASC",
    )
    fun observeAll(): Flow<List<InventoryBatchEntity>>

    @Query(
        "SELECT * FROM `inventory_batch` WHERE archived = 0 " +
            "ORDER BY materialSpecId ASC, lengthNm ASC, id ASC",
    )
    fun observeOnHand(): Flow<List<InventoryBatchEntity>>

    /** The planner's source set: on-hand batches only, in a deterministic order. */
    @Query(
        "SELECT * FROM `inventory_batch` WHERE archived = 0 " +
            "ORDER BY materialSpecId ASC, lengthNm ASC, id ASC",
    )
    suspend fun onHand(): List<InventoryBatchEntity>

    @Query("SELECT * FROM `inventory_batch` ORDER BY materialSpecId ASC, lengthNm ASC, id ASC")
    suspend fun all(): List<InventoryBatchEntity>

    @Query("SELECT * FROM `inventory_batch` WHERE id = :batchId")
    suspend fun byId(batchId: String): InventoryBatchEntity?

    @Query("SELECT * FROM `inventory_batch` WHERE id = :batchId AND archived = 0")
    suspend fun onHandById(batchId: String): InventoryBatchEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(batch: InventoryBatchEntity)

    /**
     * The cache the ledger writes beside its movement (annex A §A.19.1).
     *
     * There is no public update path for `quantityOnHand` outside the ledger writer: the parameter
     * exists so the writer can keep the cache equal to the derived balance in the same transaction.
     */
    @Query("UPDATE `inventory_batch` SET quantityOnHand = :quantityOnHand WHERE id = :batchId")
    suspend fun setQuantityOnHand(batchId: String, quantityOnHand: Int)

    /** A batch is archived, never deleted: its history has to survive it (annex A §A.8). */
    @Query("UPDATE `inventory_batch` SET archived = 1 WHERE id = :batchId")
    suspend fun archive(batchId: String)
}

@Dao
interface StockPieceDao {

    @Query("SELECT * FROM `stock_piece` ORDER BY materialSpecId ASC, lengthNm DESC, id ASC")
    fun observeAll(): Flow<List<StockPieceEntity>>

    /**
     * The offcut rack narrowed by the inventory filter row. Every parameter is optional:
     * an empty [query], a null [materialSpecId] and null bounds each mean "no constraint on
     * that axis", so one query serves every combination instead of the screen composing SQL.
     *
     * The text match reads the three things a piece can be recognised by from the rack: its
     * display code (the upper-cased `id` prefix its label carries, DEC-stock-14), its
     * `qrToken`, and where it lives. `query` is upper-cased inside the query, so a caller
     * never has to remember to do it.
     */
    @Query(
        """
        SELECT * FROM `stock_piece`
        WHERE (:materialSpecId IS NULL OR materialSpecId = :materialSpecId)
          AND (:minLengthNm IS NULL OR lengthNm >= :minLengthNm)
          AND (:maxLengthNm IS NULL OR lengthNm <= :maxLengthNm)
          AND (
              :query = ''
              OR UPPER(id) LIKE '%' || UPPER(:query) || '%'
              OR UPPER(qrToken) LIKE '%' || UPPER(:query) || '%'
              OR location LIKE '%' || :query || '%'
          )
        ORDER BY materialSpecId ASC, lengthNm DESC, id ASC
        """,
    )
    fun observeMatchingPieces(
        query: String,
        materialSpecId: String?,
        minLengthNm: Long?,
        maxLengthNm: Long?,
    ): Flow<List<StockPieceEntity>>

    /** Only `AVAILABLE` pieces are offered to a plan (annex A §A.8, §A.19). */
    @Query(
        "SELECT * FROM `stock_piece` WHERE status = 'AVAILABLE' " +
            "ORDER BY materialSpecId ASC, lengthNm DESC, id ASC",
    )
    fun observeAvailable(): Flow<List<StockPieceEntity>>

    @Query(
        "SELECT * FROM `stock_piece` WHERE status = 'AVAILABLE' " +
            "ORDER BY materialSpecId ASC, lengthNm DESC, id ASC",
    )
    suspend fun available(): List<StockPieceEntity>

    @Query("SELECT * FROM `stock_piece` ORDER BY materialSpecId ASC, lengthNm DESC, id ASC")
    suspend fun all(): List<StockPieceEntity>

    @Query("SELECT * FROM `stock_piece` WHERE id = :pieceId")
    suspend fun byId(pieceId: String): StockPieceEntity?

    @Query("SELECT * FROM `stock_piece` WHERE qrToken = :qrToken")
    suspend fun byQrToken(qrToken: String): StockPieceEntity?

    /**
     * Manual lookup by the label's display code — the first eight characters of the piece `id`,
     * upper-cased (DEC-stock-14). The caller upper-cases the prefix; `id` is stored lower-case.
     * A prefix can match more than one piece, so this returns a list and the screen shows the
     * candidates rather than choosing one.
     */
    @Query("SELECT * FROM `stock_piece` WHERE UPPER(id) LIKE :upperPrefix || '%' ORDER BY id ASC")
    suspend fun byIdPrefix(upperPrefix: String): List<StockPieceEntity>

    @Query("SELECT COUNT(*) FROM `stock_piece` WHERE materialSpecId = :specId AND status = 'AVAILABLE'")
    suspend fun availableCountForSpec(specId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(piece: StockPieceEntity)

    @Query("UPDATE `stock_piece` SET status = :status, updatedAt = :updatedAt WHERE id = :pieceId")
    suspend fun setStatus(pieceId: String, status: StockPieceStatus, updatedAt: Long)

    /** A measured-length edit is a correction (brief `FR-STK-014`), never a plain update. */
    @Query("UPDATE `stock_piece` SET lengthNm = :lengthNm, updatedAt = :updatedAt WHERE id = :pieceId")
    suspend fun setLength(pieceId: String, lengthNm: Long, updatedAt: Long)

    /**
     * Location is metadata, not a movement: moving a piece changes where it is, not what it is
     * (DEC-stock-04). Only `updatedAt` moves with it.
     */
    @Query("UPDATE `stock_piece` SET location = :location, updatedAt = :updatedAt WHERE id = :pieceId")
    suspend fun setLocation(pieceId: String, location: String, updatedAt: Long)

    @Query("UPDATE `stock_piece` SET measuredAt = :measuredAt, updatedAt = :updatedAt WHERE id = :pieceId")
    suspend fun setMeasuredAt(pieceId: String, measuredAt: Long, updatedAt: Long)
}

@Dao
interface PlanRevisionDao {

    /**
     * Revision numbering is **not** a column (annex A §A.6): the newest revision is the one with
     * the greatest `createdAt`, `id` breaking a same-millisecond tie. `DESC` here and in every
     * other revision query is what makes "the current revision" a single well-defined row.
     */
    @Query("SELECT * FROM `plan_revision` WHERE jobId = :jobId ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun latestForJob(jobId: String): PlanRevisionEntity?

    @Query("SELECT * FROM `plan_revision` WHERE jobId = :jobId ORDER BY createdAt DESC, id DESC")
    fun observeForJob(jobId: String): Flow<List<PlanRevisionEntity>>

    @Query("SELECT * FROM `plan_revision` WHERE jobId = :jobId ORDER BY createdAt DESC, id DESC")
    suspend fun forJob(jobId: String): List<PlanRevisionEntity>

    /** Rows that still describe "the plan": `CURRENT` and `STALE` are the live pair. */
    @Query(
        "SELECT * FROM `plan_revision` WHERE jobId = :jobId AND state IN ('CURRENT', 'STALE') " +
            "ORDER BY createdAt DESC, id DESC",
    )
    suspend fun liveForJob(jobId: String): List<PlanRevisionEntity>

    @Query("SELECT * FROM `plan_revision` WHERE id = :revisionId")
    suspend fun byId(revisionId: String): PlanRevisionEntity?

    @Query("SELECT * FROM `plan_revision` WHERE id = :revisionId")
    fun observeById(revisionId: String): Flow<PlanRevisionEntity?>

    @Query("SELECT COUNT(*) FROM `plan_revision` WHERE jobId = :jobId")
    suspend fun countForJob(jobId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(revision: PlanRevisionEntity)

    @Query("UPDATE `plan_revision` SET state = :state, supersededBy = :supersededBy WHERE id = :revisionId")
    suspend fun setState(revisionId: String, state: PlanState, supersededBy: String?)
}

@Dao
interface PlanBarDao {

    /** Plan order, which is also the ticket's cut order. */
    @Query("SELECT * FROM `plan_bar` WHERE planRevisionId = :revisionId ORDER BY sequence ASC, id ASC")
    suspend fun forRevision(revisionId: String): List<PlanBarEntity>

    @Query("SELECT * FROM `plan_bar` WHERE planRevisionId = :revisionId ORDER BY sequence ASC, id ASC")
    fun observeForRevision(revisionId: String): Flow<List<PlanBarEntity>>

    @Query("SELECT * FROM `plan_bar` WHERE id = :planBarId")
    suspend fun byId(planBarId: String): PlanBarEntity?

    @Query("SELECT COUNT(*) FROM `plan_bar` WHERE planRevisionId = :revisionId")
    suspend fun countForRevision(revisionId: String): Int

    @Query("SELECT COUNT(*) FROM `plan_bar` WHERE planRevisionId = :revisionId AND sourceKind = 'PURCHASE_OPTION'")
    suspend fun purchaseBarCount(revisionId: String): Int

    @Query(
        "SELECT * FROM `plan_bar` WHERE planRevisionId = :revisionId AND sourceKind = 'PURCHASE_OPTION' " +
            "ORDER BY sequence ASC, id ASC",
    )
    suspend fun purchaseBars(revisionId: String): List<PlanBarEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(bars: List<PlanBarEntity>)
}

@Dao
interface CutExecutionDao {

    @Query("SELECT * FROM `cut_execution` WHERE id = :executionId")
    suspend fun byId(executionId: String): CutExecutionEntity?

    /**
     * The completion transaction's identity: a UUID created once at start, under a unique index.
     * A retry after process death resolves the same execution from this key (annex A §A.8).
     */
    @Query("SELECT * FROM `cut_execution` WHERE completionKey = :completionKey")
    suspend fun byCompletionKey(completionKey: String): CutExecutionEntity?

    @Query("SELECT * FROM `cut_execution` WHERE jobId = :jobId ORDER BY startedAt DESC, id ASC")
    fun observeForJob(jobId: String): Flow<List<CutExecutionEntity>>

    @Query("SELECT * FROM `cut_execution` WHERE jobId = :jobId ORDER BY startedAt DESC, id ASC")
    suspend fun forJob(jobId: String): List<CutExecutionEntity>

    @Query("SELECT * FROM `cut_execution` WHERE planRevisionId = :revisionId ORDER BY startedAt DESC, id ASC")
    suspend fun forRevision(revisionId: String): List<CutExecutionEntity>

    /**
     * One non-terminal execution per job (DEC-cut-ticket-01): a second `Start` resumes this row
     * instead of creating a second ticket. Ordered newest-first so "resume" is unambiguous.
     */
    @Query(
        "SELECT * FROM `cut_execution` " +
            "WHERE jobId = :jobId AND status IN ('NOT_STARTED', 'IN_PROGRESS', 'AWAITING_RECONCILIATION') " +
            "ORDER BY startedAt DESC, id ASC LIMIT 1",
    )
    suspend fun openForJob(jobId: String): CutExecutionEntity?

    /** Home's `Resume cutting` list. */
    @Query(
        "SELECT * FROM `cut_execution` " +
            "WHERE status IN ('NOT_STARTED', 'IN_PROGRESS', 'AWAITING_RECONCILIATION') " +
            "ORDER BY startedAt DESC, id ASC",
    )
    fun observeOpen(): Flow<List<CutExecutionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(execution: CutExecutionEntity)

    @Query("UPDATE `cut_execution` SET status = :status, finishedAt = :finishedAt WHERE id = :executionId")
    suspend fun setStatus(executionId: String, status: ExecutionStatus, finishedAt: Long?)

    @Query("UPDATE `cut_execution` SET operatorNote = :note WHERE id = :executionId")
    suspend fun setOperatorNote(executionId: String, note: String?)
}

@Dao
interface CutStepExecutionDao {

    /** Ticket order: one global sequence per execution, so `7 of 12 cuts` has one derivation. */
    @Query("SELECT * FROM `cut_step_execution` WHERE executionId = :executionId ORDER BY sequence ASC, id ASC")
    suspend fun forExecution(executionId: String): List<CutStepExecutionEntity>

    @Query("SELECT * FROM `cut_step_execution` WHERE executionId = :executionId ORDER BY sequence ASC, id ASC")
    fun observeForExecution(executionId: String): Flow<List<CutStepExecutionEntity>>

    @Query(
        "SELECT * FROM `cut_step_execution` WHERE executionId = :executionId AND planBarId = :planBarId " +
            "ORDER BY sequence ASC, id ASC",
    )
    suspend fun forPlanBar(executionId: String, planBarId: String): List<CutStepExecutionEntity>

    @Query("SELECT * FROM `cut_step_execution` WHERE id = :stepId")
    suspend fun byId(stepId: String): CutStepExecutionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(steps: List<CutStepExecutionEntity>)

    /**
     * Records the latest transition of one step. `completedAt` is the time of the latest
     * transition, not only of `COMPLETED`: the entity keeps one timestamp and one status, and the
     * spec is explicit that only the latest transition survives (DEC-cut-ticket-04).
     */
    @Query(
        "UPDATE `cut_step_execution` SET status = :status, actualNm = :actualNm, " +
            "issueNote = :issueNote, completedAt = :completedAt WHERE id = :stepId",
    )
    suspend fun record(
        stepId: String,
        status: CutStepStatus,
        actualNm: Long?,
        issueNote: String?,
        completedAt: Long?,
    )

    /** `REPLANNED` is written by the system only, and only for work that was not performed. */
    @Query(
        "UPDATE `cut_step_execution` SET status = 'REPLANNED' " +
            "WHERE executionId = :executionId AND status IN ('NOT_STARTED', 'SKIPPED')",
    )
    suspend fun markUnresolvedReplanned(executionId: String): Int

    @Query("SELECT COUNT(*) FROM `cut_step_execution` WHERE executionId = :executionId AND status = :status")
    suspend fun countByStatus(executionId: String, status: CutStepStatus): Int

    @Query("SELECT COUNT(*) FROM `cut_step_execution` WHERE executionId = :executionId")
    suspend fun countForExecution(executionId: String): Int

    /** Part of the pre-work predicate: one recorded actual is physical-work evidence (`D37`). */
    @Query("SELECT COUNT(*) FROM `cut_step_execution` WHERE executionId = :executionId AND actualNm IS NOT NULL")
    suspend fun measuredCount(executionId: String): Int
}

@Dao
interface ExecutionBarOutcomeDao {

    @Query("SELECT * FROM `execution_bar_outcome` WHERE executionId = :executionId ORDER BY planBarId ASC, id ASC")
    suspend fun forExecution(executionId: String): List<ExecutionBarOutcomeEntity>

    @Query("SELECT * FROM `execution_bar_outcome` WHERE executionId = :executionId ORDER BY planBarId ASC, id ASC")
    fun observeForExecution(executionId: String): Flow<List<ExecutionBarOutcomeEntity>>

    /** The unique pair that makes a second outcome for one bar impossible (`D32`). */
    @Query(
        "SELECT * FROM `execution_bar_outcome` WHERE executionId = :executionId AND planBarId = :planBarId",
    )
    suspend fun byExecutionAndBar(executionId: String, planBarId: String): ExecutionBarOutcomeEntity?

    @Query("SELECT * FROM `execution_bar_outcome` WHERE planBarId = :planBarId ORDER BY createdAt DESC, id ASC")
    suspend fun forPlanBar(planBarId: String): List<ExecutionBarOutcomeEntity>

    @Query("SELECT COUNT(*) FROM `execution_bar_outcome` WHERE executionId = :executionId")
    suspend fun countForExecution(executionId: String): Int

    /**
     * `ABORT`, never `REPLACE`: a duplicate outcome must fail loudly. `REPLACE` would delete the
     * committed row and write a new one, which is the "second outcome for the same bar" the annex
     * forbids and would silently drop the `createdAt` the audit trail relies on.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(outcome: ExecutionBarOutcomeEntity)

    /**
     * A later resolution of a deferred remainder updates **this** row: disposition, measured
     * length, offcut and `resolvedAt` move; `createdAt` does not (annex A §A.20.7).
     */
    @Query(
        "UPDATE `execution_bar_outcome` SET remainderDisposition = :disposition, " +
            "actualRemainderNm = :actualRemainderNm, offcutPieceId = :offcutPieceId, " +
            "resolvedAt = :resolvedAt, updatedAt = :updatedAt WHERE id = :outcomeId",
    )
    suspend fun resolveRemainder(
        outcomeId: String,
        disposition: RemainderDisposition,
        actualRemainderNm: Long?,
        offcutPieceId: String?,
        resolvedAt: Long,
        updatedAt: Long,
    )

    @Query(
        "UPDATE `execution_bar_outcome` SET varianceAcknowledged = :acknowledged, " +
            "varianceNote = :note, updatedAt = :updatedAt WHERE id = :outcomeId",
    )
    suspend fun setVariance(outcomeId: String, acknowledged: Boolean, note: String?, updatedAt: Long)
}

/**
 * The stock ledger. **Append-only** (annex A §A.8, brief §13.6).
 *
 * There is no `@Update` and no `@Delete` on this interface, and there must never be one: the remedy
 * for a wrong movement is a `CORRECTION` row that references it, so history stays readable and a
 * balance stays provable from the rows themselves. A convenience `deleteById` here would be a
 * one-line way to make a shop's history lie.
 *
 * `insert` is `ABORT`, not `REPLACE`, because the deterministic `idempotencyKey` is the mechanism
 * that makes a retried reconciliation a no-op (DEC-stock-08). `REPLACE` would overwrite the first
 * movement instead of refusing the second.
 */
@Dao
interface StockMovementDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(movement: StockMovementEntity)

    @Query("SELECT * FROM `stock_movement` WHERE id = :movementId")
    suspend fun byId(movementId: String): StockMovementEntity?

    /** The redundant key that makes a retry write nothing (DEC-stock-08). */
    @Query("SELECT * FROM `stock_movement` WHERE idempotencyKey = :idempotencyKey")
    suspend fun byIdempotencyKey(idempotencyKey: String): StockMovementEntity?

    /** A movement is reversible at most once: this is how the second attempt is refused. */
    @Query("SELECT * FROM `stock_movement` WHERE reversesMovementId = :movementId")
    suspend fun reversalOf(movementId: String): StockMovementEntity?

    @Query("SELECT * FROM `stock_movement` WHERE batchId = :batchId ORDER BY createdAt ASC, id ASC")
    suspend fun forBatch(batchId: String): List<StockMovementEntity>

    @Query("SELECT * FROM `stock_movement` WHERE batchId = :batchId ORDER BY createdAt ASC, id ASC")
    fun observeForBatch(batchId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM `stock_movement` WHERE pieceId = :pieceId ORDER BY createdAt ASC, id ASC")
    suspend fun forPiece(pieceId: String): List<StockMovementEntity>

    @Query("SELECT * FROM `stock_movement` WHERE pieceId = :pieceId ORDER BY createdAt ASC, id ASC")
    fun observeForPiece(pieceId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM `stock_movement` WHERE jobId = :jobId ORDER BY createdAt ASC, id ASC")
    suspend fun forJob(jobId: String): List<StockMovementEntity>

    @Query("SELECT * FROM `stock_movement` WHERE jobId = :jobId ORDER BY createdAt ASC, id ASC")
    fun observeForJob(jobId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM `stock_movement` WHERE executionId = :executionId ORDER BY createdAt ASC, id ASC")
    suspend fun forExecution(executionId: String): List<StockMovementEntity>

    /** Global activity, newest first. The `id` tie-break keeps two same-millisecond rows stable. */
    @Query("SELECT * FROM `stock_movement` ORDER BY createdAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM `stock_movement` ORDER BY createdAt DESC, id DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<StockMovementEntity>

    @Query("SELECT * FROM `stock_movement` ORDER BY createdAt ASC, id ASC")
    suspend fun all(): List<StockMovementEntity>

    /** Every committed movement is one increment of the shelf's version (annex A §A.19.6). */
    @Query("SELECT COUNT(*) FROM `stock_movement`")
    suspend fun count(): Int

    /**
     * The derived batch balance of annex A §A.19.1: the signed sum of the quantity effects of the
     * committed movements for this batch. Reservation movements carry a zero quantity effect — the
     * hold lives in `StockReservation.quantity`, so counting it here would double-count it.
     */
    @Query("SELECT COALESCE(SUM(deltaQuantity), 0) FROM `stock_movement` WHERE batchId = :batchId")
    suspend fun quantitySumForBatch(batchId: String): Int

    @Query("SELECT COALESCE(SUM(deltaLengthNm), 0) FROM `stock_movement` WHERE pieceId = :pieceId")
    suspend fun lengthSumForPiece(pieceId: String): Long

    @Query("SELECT COALESCE(SUM(deltaLengthNm), 0) FROM `stock_movement` WHERE type = :type AND executionId = :executionId")
    suspend fun lengthSumForExecution(type: MovementType, executionId: String): Long
}

@Dao
interface StockReservationDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reservation: StockReservationEntity)

    @Query("SELECT * FROM `stock_reservation` WHERE id = :reservationId")
    suspend fun byId(reservationId: String): StockReservationEntity?

    @Query(
        "SELECT * FROM `stock_reservation` WHERE batchId = :batchId AND status = 'ACTIVE' " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun activeForBatch(batchId: String): List<StockReservationEntity>

    @Query(
        "SELECT * FROM `stock_reservation` WHERE pieceId = :pieceId AND status = 'ACTIVE' " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun activeForPiece(pieceId: String): List<StockReservationEntity>

    @Query("SELECT * FROM `stock_reservation` WHERE jobId = :jobId ORDER BY createdAt ASC, id ASC")
    suspend fun forJob(jobId: String): List<StockReservationEntity>

    @Query(
        "SELECT * FROM `stock_reservation` WHERE jobId = :jobId AND status = 'ACTIVE' " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun activeForJob(jobId: String): List<StockReservationEntity>

    /** The same set as a live flow: the job screen must react when a bar is reserved or released. */
    @Query(
        "SELECT * FROM `stock_reservation` WHERE jobId = :jobId AND status = 'ACTIVE' " +
            "ORDER BY createdAt ASC, id ASC",
    )
    fun observeActiveForJob(jobId: String): Flow<List<StockReservationEntity>>

    /**
     * Every `ACTIVE` hold this execution owns — created by it (`executionId`) or adopted at start
     * (`adoptedByExecutionId`). Reconciliation closes exactly this set and nothing else
     * (annex A §A.19.3, `D2-c`).
     */
    @Query(
        "SELECT * FROM `stock_reservation` WHERE status = 'ACTIVE' " +
            "AND (executionId = :executionId OR adoptedByExecutionId = :executionId) " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun activeForExecution(executionId: String): List<StockReservationEntity>

    @Query("SELECT * FROM `stock_reservation` WHERE status = 'ACTIVE' ORDER BY batchId ASC, id ASC")
    suspend fun allActive(): List<StockReservationEntity>

    @Query("SELECT * FROM `stock_reservation` ORDER BY createdAt ASC, id ASC")
    suspend fun all(): List<StockReservationEntity>

    @Query(
        "SELECT COALESCE(SUM(quantity), 0) FROM `stock_reservation` " +
            "WHERE batchId = :batchId AND status = 'ACTIVE'",
    )
    suspend fun activeQuantityForBatch(batchId: String): Int

    /**
     * The batch invariant's right-hand side **as another job sees it** (annex A §A.19.1): the sum of
     * `quantity` over `ACTIVE` reservations that belong to a job other than `jobId`. A pass over the
     * whole table with `jobId IS NULL` is not this query, and a count of `RESERVED` pieces is not
     * this query either.
     */
    @Query(
        "SELECT COALESCE(SUM(quantity), 0) FROM `stock_reservation` " +
            "WHERE batchId = :batchId AND status = 'ACTIVE' AND jobId != :jobId",
    )
    suspend fun activeQuantityForBatchExcludingJob(batchId: String, jobId: String): Int

    @Query("SELECT COUNT(*) FROM `stock_reservation` WHERE jobId = :jobId AND status = 'ACTIVE'")
    suspend fun activeCountForJob(jobId: String): Int

    /** `CONSUMED` closes a hold with the movement that used the material; `RELEASED` closes it with none. */
    @Query(
        "UPDATE `stock_reservation` SET status = :status, closedAt = :closedAt, " +
            "closingMovementId = :closingMovementId WHERE id = :reservationId",
    )
    suspend fun close(
        reservationId: String,
        status: ReservationStatus,
        closedAt: Long,
        closingMovementId: String?,
    )

    /** Ticket start adopts the job's pre-ticket piece reservation instead of duplicating it (`D2-b`). */
    @Query("UPDATE `stock_reservation` SET adoptedByExecutionId = :executionId WHERE id = :reservationId")
    suspend fun adopt(reservationId: String, executionId: String)
}
