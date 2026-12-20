package com.gexetr.barstock.data.repo

import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gexetr.barstock.data.db.BarstockDatabase
import com.gexetr.barstock.domain.backup.NotebookBackup
import com.gexetr.barstock.domain.backup.NotebookSnapshot
import com.gexetr.barstock.domain.backup.StockOptionRow
import com.gexetr.barstock.domain.backup.toEntity
import com.gexetr.barstock.domain.backup.toRow
import com.gexetr.barstock.domain.repo.NotebookCounts
import com.gexetr.barstock.domain.repo.NotebookRepository as NotebookContract
import com.gexetr.barstock.domain.repo.RestoreRefusal
import com.gexetr.barstock.domain.repo.RestoreResult
import kotlin.coroutines.cancellation.CancellationException

/**
 * The notebook as a whole: read it into one [NotebookSnapshot], write one back, or replace it.
 *
 * ## Why this file exists at all
 *
 * `domain/backup/NotebookBackup.kt` owns the file format and every row ↔ entity mapping, but it never
 * touches the database on purpose — a format object that also reads tables is two responsibilities in
 * one file. This repository is the other half: it is the only place that answers "what is in the
 * notebook now" and "make the notebook be this file instead".
 *
 * ## One transaction per direction
 *
 * An export is read inside a transaction so a concurrent write cannot make the file disagree with
 * itself (a job row without its parts). A restore validates the candidate **before** the transaction
 * opens and then deletes and inserts inside one: a failure anywhere in that block — a constraint, a
 * full disk, process death — leaves the live notebook exactly as it was, because Room rolls the
 * transaction back. Nothing is retried automatically: the caller reports what happened and the shop
 * decides.
 *
 * ## Two statements that skip the DAO layer, and why each one is unavoidable here
 *
 * Deleting a notebook's rows has no DAO method by design: `StockMovementDao` documents that a delete
 * would be "a one-line way to make a shop's history lie", and the revisions, executions, pieces,
 * batches and materials expose archive/no-delete rather than removal. A `REPLACE` restore still has
 * to clear thirteen tables, and the only atomic way to do that inside this transaction is one
 * `DELETE` per table on the connection the transaction already holds. The order below is
 * child-before-parent so no foreign key is ever violated.
 *
 * Reading the purchase options is the same shape of gap: the catalog's only one-shot read is
 * `active()`, which would silently drop an option whose `active` flag is off and make a backup lose a
 * row. One `SELECT` over the same connection reads what the table holds.
 *
 * Both exist because the DAOs are the wrong shape for a whole-notebook operation, and both disappear
 * the day `Daos.kt` grows `suspend fun deleteAll()` per table and `StockOptionDao.all()`. They are
 * named here rather than hidden in a helper so a reviewer can see exactly what bypasses the DAO.
 */
class NotebookRepository(private val database: BarstockDatabase) : NotebookContract {

    private val jobDao = database.jobDao()
    private val partDao = database.partDao()
    private val materialSpecDao = database.materialSpecDao()
    private val stockOptionDao = database.stockOptionDao()
    private val inventoryBatchDao = database.inventoryBatchDao()
    private val stockPieceDao = database.stockPieceDao()
    private val planRevisionDao = database.planRevisionDao()
    private val planBarDao = database.planBarDao()
    private val cutExecutionDao = database.cutExecutionDao()
    private val cutStepExecutionDao = database.cutStepExecutionDao()
    private val executionBarOutcomeDao = database.executionBarOutcomeDao()
    private val stockMovementDao = database.stockMovementDao()
    private val stockReservationDao = database.stockReservationDao()

    /**
     * The notebook as a portable snapshot, timestamped with the moment of the export.
     *
     * Parts, revisions and executions are read per job because the DAO offers no "all rows" query for
     * them. That is also why an execution whose job was deleted — reachable, since `cut_execution`
     * carries no foreign key to `job` — is not part of the file: it belongs to no visible job, and a
     * restore would refuse a row naming a job the file does not carry.
     */
    override suspend fun exportSnapshot(): NotebookSnapshot = database.withTransaction {
        readNotebook(exportedAtEpochMillis = System.currentTimeMillis())
    }

    /**
     * How much the live notebook holds, for the restore confirmation's "what will be replaced".
     *
     * It is a read of the same function the export uses, so the dialog cannot describe a notebook
     * that is not the one the transaction will replace.
     */
    override suspend fun liveCounts(): NotebookCounts = database.withTransaction {
        NotebookCounts.of(readNotebook(exportedAtEpochMillis = 0L))
    }

    /**
     * Replace the whole notebook with [snapshot], or change nothing at all.
     *
     * The candidate is validated first, and a refusal returns before a transaction is opened — a
     * backup that names a material the file does not contain is refused while the live notebook is
     * still untouched. Only a candidate that passed validation reaches the destructive half.
     */
    override suspend fun restoreSnapshot(snapshot: NotebookSnapshot): RestoreResult {
        if (snapshot.format != NotebookBackup.FORMAT_MARKER) {
            return RestoreResult.Refused(RestoreRefusal.NotABarstockFile)
        }
        if (snapshot.schemaVersion != NotebookBackup.SCHEMA_VERSION) {
            return RestoreResult.Refused(
                RestoreRefusal.UnsupportedVersion(
                    found = snapshot.schemaVersion,
                    supported = NotebookBackup.SCHEMA_VERSION,
                ),
            )
        }
        val findings = NotebookBackup.validate(snapshot)
        if (findings.isNotEmpty()) {
            return RestoreResult.Refused(
                RestoreRefusal.Invalid(findings.first(), findings.size),
            )
        }

        return try {
            // The block returns the pre-replace counts, so the numbers the screen reports as
            // "what was there" are the ones this transaction actually overwrote.
            val replaced = database.withTransaction {
                val before = NotebookCounts.of(readNotebook(exportedAtEpochMillis = 0L))
                deleteNotebookRows(database.openHelper.writableDatabase)
                insertNotebookRows(snapshot)
                before
            }
            RestoreResult.Restored(counts = NotebookCounts.of(snapshot), replaced = replaced)
        } catch (cancelled: CancellationException) {
            // The screen went away mid-restore. The transaction is already rolled back; the caller
            // must not be told the restore failed and the scope must still see the cancellation.
            throw cancelled
        } catch (_: Exception) {
            RestoreResult.Failed
        }
    }

    // ------------------------------------------------------------------ read

    private suspend fun readNotebook(exportedAtEpochMillis: Long): NotebookSnapshot {
        val jobs = jobDao.all()
        val revisions = jobs.flatMap { planRevisionDao.forJob(it.id) }
        val executions = jobs.flatMap { cutExecutionDao.forJob(it.id) }
        return NotebookSnapshot(
            exportedAtEpochMillis = exportedAtEpochMillis,
            jobs = jobs.map { it.toRow() },
            parts = jobs.flatMap { partDao.forJob(it.id) }.map { it.toRow() },
            materialSpecs = materialSpecDao.all().map { it.toRow() },
            stockOptions = readStockOptions(),
            inventoryBatches = inventoryBatchDao.all().map { it.toRow() },
            stockPieces = stockPieceDao.all().map { it.toRow() },
            planRevisions = revisions.map { it.toRow() },
            planBars = revisions.flatMap { planBarDao.forRevision(it.id) }.map { it.toRow() },
            cutExecutions = executions.map { it.toRow() },
            cutStepExecutions = executions
                .flatMap { cutStepExecutionDao.forExecution(it.id) }
                .map { it.toRow() },
            executionBarOutcomes = executions
                .flatMap { executionBarOutcomeDao.forExecution(it.id) }
                .map { it.toRow() },
            stockMovements = stockMovementDao.all().map { it.toRow() },
            stockReservations = stockReservationDao.all().map { it.toRow() },
        )
    }

    /** Every purchase option, active or not; see this class's note about `StockOptionDao.active()`. */
    private fun readStockOptions(): List<StockOptionRow> =
        database.openHelper.writableDatabase.query(STOCK_OPTION_SELECT).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        StockOptionRow(
                            id = cursor.getString(0),
                            materialSpecId = cursor.getString(1),
                            lengthNm = cursor.getLong(2),
                            unitPriceCents = if (cursor.isNull(3)) null else cursor.getLong(3),
                            bundleQuantity = if (cursor.isNull(4)) null else cursor.getInt(4),
                            supplierRef = if (cursor.isNull(5)) null else cursor.getString(5),
                            active = cursor.getLong(6) != 0L,
                        ),
                    )
                }
            }
        }

    // ----------------------------------------------------------------- write

    /**
     * Clear every row, children before parents.
     *
     * `execution_bar_outcome` and `cut_step_execution` name `cut_execution`; `plan_bar` names
     * `plan_revision`; `plan_revision` and `part` name `job`. The five foreign keys in the schema are
     * exactly those, and Room opens the connection with `foreign_keys = ON`, so this order is what
     * keeps the delete legal rather than merely tidy.
     */
    private fun deleteNotebookRows(db: SupportSQLiteDatabase) {
        TABLES_CHILD_FIRST.forEach { table -> db.execSQL("DELETE FROM `$table`") }
    }

    /**
     * Insert the candidate, parents before children.
     *
     * Every entity goes through its DAO, so the type converters decide how a status, a precision or a
     * movement type reaches its column — a second mapping here would be a second truth about the
     * schema.
     */
    private suspend fun insertNotebookRows(snapshot: NotebookSnapshot) {
        snapshot.jobs.forEach { jobDao.insert(it.toEntity()) }
        snapshot.materialSpecs.forEach { materialSpecDao.insert(it.toEntity()) }
        snapshot.stockOptions.forEach { stockOptionDao.upsert(it.toEntity()) }
        snapshot.inventoryBatches.forEach { inventoryBatchDao.insert(it.toEntity()) }
        snapshot.stockPieces.forEach { stockPieceDao.insert(it.toEntity()) }
        if (snapshot.parts.isNotEmpty()) {
            partDao.insertAll(snapshot.parts.map { it.toEntity() })
        }
        snapshot.planRevisions.forEach { planRevisionDao.insert(it.toEntity()) }
        if (snapshot.planBars.isNotEmpty()) {
            planBarDao.insertAll(snapshot.planBars.map { it.toEntity() })
        }
        snapshot.cutExecutions.forEach { cutExecutionDao.insert(it.toEntity()) }
        if (snapshot.cutStepExecutions.isNotEmpty()) {
            cutStepExecutionDao.insertAll(snapshot.cutStepExecutions.map { it.toEntity() })
        }
        snapshot.executionBarOutcomes.forEach { executionBarOutcomeDao.insert(it.toEntity()) }
        snapshot.stockMovements.forEach { stockMovementDao.insert(it.toEntity()) }
        snapshot.stockReservations.forEach { stockReservationDao.insert(it.toEntity()) }
    }

    private companion object {

        /**
         * The thirteen tables, child before parent. Kept as one list rather than thirteen statements
         * so the order that makes the deletes legal is readable in one place.
         */
        val TABLES_CHILD_FIRST: List<String> = listOf(
            "execution_bar_outcome",
            "cut_step_execution",
            "cut_execution",
            "plan_bar",
            "plan_revision",
            "stock_reservation",
            "stock_movement",
            "stock_piece",
            "inventory_batch",
            "stock_option",
            "material_spec",
            "part",
            "job",
        )

        const val STOCK_OPTION_SELECT: String =
            "SELECT id, materialSpecId, lengthNm, unitPriceCents, bundleQuantity, supplierRef, active " +
                "FROM `stock_option` ORDER BY materialSpecId ASC, lengthNm ASC, id ASC"
    }
}

