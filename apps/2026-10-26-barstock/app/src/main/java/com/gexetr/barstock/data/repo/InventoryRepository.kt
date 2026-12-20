package com.gexetr.barstock.data.repo

import androidx.room.withTransaction
import com.gexetr.barstock.data.db.BarstockDatabase
import com.gexetr.barstock.data.db.InventoryBatchEntity
import com.gexetr.barstock.data.db.MaterialSpecEntity
import com.gexetr.barstock.data.db.StockMovementEntity
import com.gexetr.barstock.data.db.StockOptionEntity
import com.gexetr.barstock.data.db.StockPieceEntity
import com.gexetr.barstock.data.db.StockReservationEntity
import com.gexetr.barstock.data.ledger.LedgerWriter
import com.gexetr.barstock.domain.ledger.pieceStatusWhenHoldClosed
import com.gexetr.barstock.domain.ledger.Availability
import com.gexetr.barstock.domain.ledger.BatchAvailability
import com.gexetr.barstock.domain.ledger.LedgerRefusal
import com.gexetr.barstock.domain.ledger.LedgerWriteResult
import com.gexetr.barstock.domain.ledger.PieceAvailability
import com.gexetr.barstock.domain.ledger.StockMovementCandidate
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.repo.BatchIntegrity
import com.gexetr.barstock.domain.repo.MaterialResult
import com.gexetr.barstock.domain.repo.ReceiveResult
import com.gexetr.barstock.domain.repo.ReservationResult
import com.gexetr.barstock.domain.repo.StockAvailability
import com.gexetr.barstock.domain.repo.StockChangeResult
import com.gexetr.barstock.domain.repo.StockRefusal
import java.util.UUID
import kotlinx.coroutines.flow.Flow

/**
 * The shelf: materials, batches, offcuts, movements and holds.
 *
 * ## Every physical change goes through the ledger, and the cache follows it
 *
 * A batch's `quantityOnHand` is a **cache of the ledger**, never an independent number
 * (annex A §A.19.1). Each mutating method here appends a movement and then sets the cache to the
 * derived sum — `quantitySumForBatch` — rather than to `old + delta`. The difference is invisible
 * while everything works and total when something does not: arithmetic after a lost row is a second
 * wrong number, while re-derivation always agrees with the rows a reader can see.
 *
 * ## Holds are not movements
 *
 * A reservation lives in `StockReservation.quantity` and never changes a physical balance
 * (DEC-stock-03). The `RESERVATION` / `RESERVATION_RELEASE` rows written here carry a **zero**
 * quantity effect: they exist so the activity log can say who held what and when, and they cannot
 * inflate the rack no matter how often they are replayed.
 *
 * ## The invariant, and where it is enforced
 *
 * `physicalOnHand(b) ≥ activeReservedQuantity(b) ≥ 0`. A hold is refused when it would exceed what
 * the batch has available to this job, and an adjustment (or a stocktake count) is refused when the
 * resulting physical quantity would fall below the holds other jobs are relying on. A refused write
 * names the batch, the holds and the number that did not fit, because the remedy is a count, not a
 * retry.
 *
 * ## A receipt is a lot
 *
 * [receiveStock] always creates a **new** batch row rather than merging into an existing one. Two
 * deliveries are two lots with their own supplier, lot reference and date, and merging them would
 * overwrite the identity of both. The rack groups them for display; the ledger keeps them apart.
 */
class InventoryRepository(
    private val database: BarstockDatabase,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val newQrToken: () -> String = { UUID.randomUUID().toString().replace("-", "") },
) {

    private val ledger = LedgerWriter(database.stockMovementDao())

    private val materialDao get() = database.materialSpecDao()
    private val optionDao get() = database.stockOptionDao()
    private val batchDao get() = database.inventoryBatchDao()
    private val pieceDao get() = database.stockPieceDao()
    private val movementDao get() = database.stockMovementDao()
    private val reservationDao get() = database.stockReservationDao()

    // ---------------------------------------------------------------- material catalogue

    fun observeMaterials(): Flow<List<MaterialSpecEntity>> = materialDao.observeAll()

    fun observeUsableMaterials(): Flow<List<MaterialSpecEntity>> = materialDao.observeUsable()

    suspend fun createMaterial(
        displayName: String,
        family: String,
        profileType: String,
        profileDescription: String,
        grade: String? = null,
        size: String? = null,
        wallThickness: String? = null,
        finish: String? = null,
    ): MaterialResult {
        val refusal = validateMaterial(displayName, family, profileType, profileDescription)
        if (refusal != null) return MaterialResult.Refused(refusal)

        val duplicate = materialDao.all().any { it.displayName.equals(displayName.trim(), ignoreCase = true) }
        if (duplicate) return MaterialResult.Refused(StockRefusal.DuplicateMaterialName(displayName.trim()))

        val spec = MaterialSpecEntity(
            id = newId(),
            displayName = displayName.trim(),
            family = family.trim(),
            profileType = profileType.trim(),
            profileDescription = profileDescription.trim(),
            grade = grade.normalisedOrNull(),
            size = size.normalisedOrNull(),
            wallThickness = wallThickness.normalisedOrNull(),
            finish = finish.normalisedOrNull(),
            archived = false,
            createdAt = clock(),
        )
        materialDao.insert(spec)
        return MaterialResult.Saved(spec)
    }

    suspend fun updateMaterial(
        specId: String,
        displayName: String,
        family: String,
        profileType: String,
        profileDescription: String,
        grade: String? = null,
        size: String? = null,
        wallThickness: String? = null,
        finish: String? = null,
    ): MaterialResult {
        val existing = materialDao.byId(specId)
            ?: return MaterialResult.Refused(StockRefusal.MaterialMissing(specId))
        val refusal = validateMaterial(displayName, family, profileType, profileDescription)
        if (refusal != null) return MaterialResult.Refused(refusal)

        val duplicate = materialDao.all().any {
            it.id != specId && it.displayName.equals(displayName.trim(), ignoreCase = true)
        }
        if (duplicate) return MaterialResult.Refused(StockRefusal.DuplicateMaterialName(displayName.trim()))

        val updated = existing.copy(
            displayName = displayName.trim(),
            family = family.trim(),
            profileType = profileType.trim(),
            profileDescription = profileDescription.trim(),
            grade = grade.normalisedOrNull(),
            size = size.normalisedOrNull(),
            wallThickness = wallThickness.normalisedOrNull(),
            finish = finish.normalisedOrNull(),
        )
        materialDao.update(updated)
        return MaterialResult.Saved(updated)
    }

    /**
     * Archiving hides a material from new plans and leaves every batch, piece and historical row
     * that names it intact — deleting it would orphan the ledger (annex A §A.8).
     */
    suspend fun archiveMaterial(specId: String): Boolean {
        if (materialDao.byId(specId) == null) return false
        materialDao.setArchived(specId, true)
        return true
    }

    // ---------------------------------------------------------------- purchase options

    fun observeOptions(materialSpecId: String): Flow<List<StockOptionEntity>> =
        optionDao.observeActiveForSpec(materialSpecId)

    suspend fun upsertOption(
        optionId: String? = null,
        materialSpecId: String,
        lengthNm: Nm,
        unitPriceCents: Long? = null,
        bundleQuantity: Int? = null,
        supplierRef: String? = null,
    ): MaterialResult {
        if (materialDao.byId(materialSpecId) == null) {
            return MaterialResult.Refused(StockRefusal.MaterialMissing(materialSpecId))
        }
        if (lengthNm.raw < Nm.MIN_RAW || lengthNm.raw > Nm.MAX_RAW) {
            return MaterialResult.Refused(StockRefusal.InvalidLength(lengthNm.raw))
        }
        if (unitPriceCents != null && unitPriceCents < 0L) {
            return MaterialResult.Refused(StockRefusal.InvalidPrice(unitPriceCents))
        }
        if (bundleQuantity != null && bundleQuantity < 1) {
            return MaterialResult.Refused(StockRefusal.InvalidQuantity(bundleQuantity))
        }

        val option = StockOptionEntity(
            id = optionId ?: newId(),
            materialSpecId = materialSpecId,
            lengthNm = lengthNm.raw,
            unitPriceCents = unitPriceCents,
            bundleQuantity = bundleQuantity,
            supplierRef = supplierRef.normalisedOrNull(),
            active = true,
        )
        optionDao.upsert(option)
        return MaterialResult.SavedOption(option)
    }

    suspend fun deleteOption(optionId: String): Boolean = optionDao.deleteById(optionId) > 0

    // ---------------------------------------------------------------- batches

    fun observeBatches(): Flow<List<InventoryBatchEntity>> = batchDao.observeAll()

    fun observeOnHandBatches(): Flow<List<InventoryBatchEntity>> = batchDao.observeOnHand()

    fun observeBatchMovements(batchId: String): Flow<List<StockMovementEntity>> =
        movementDao.observeForBatch(batchId)

    fun observePieceMovements(pieceId: String): Flow<List<StockMovementEntity>> =
        movementDao.observeForPiece(pieceId)

    /** The activity log, newest first. */
    fun observeRecentMovements(limit: Int = 100): Flow<List<StockMovementEntity>> =
        movementDao.observeRecent(limit)

    /**
     * Records a delivery: one new batch (a lot) plus one `RECEIPT` movement for the whole quantity.
     *
     * The batch row is inserted with `quantityOnHand = 0` and the cache is then set from the derived
     * sum, so the invariant "cache equals ledger" holds even if the insert and the movement were ever
     * separated — there is no window in which the cache is a guess.
     */
    suspend fun receiveStock(
        materialSpecId: String,
        lengthNm: Nm,
        quantity: Int,
        location: String?,
        unitCostCents: Long? = null,
        supplierRef: String? = null,
        lotRef: String? = null,
        idempotencyKey: String? = null,
    ): ReceiveResult = database.withTransaction {
        if (materialDao.byId(materialSpecId) == null) {
            return@withTransaction ReceiveResult.Refused(StockRefusal.MaterialMissing(materialSpecId))
        }
        if (lengthNm.raw < Nm.MIN_RAW || lengthNm.raw > Nm.MAX_RAW) {
            return@withTransaction ReceiveResult.Refused(StockRefusal.InvalidLength(lengthNm.raw))
        }
        if (quantity < 1) {
            return@withTransaction ReceiveResult.Refused(StockRefusal.InvalidQuantity(quantity))
        }
        if (unitCostCents != null && unitCostCents < 0L) {
            return@withTransaction ReceiveResult.Refused(StockRefusal.InvalidPrice(unitCostCents))
        }

        val now = clock()
        val batch = InventoryBatchEntity(
            id = newId(),
            materialSpecId = materialSpecId,
            lengthNm = lengthNm.raw,
            quantityOnHand = 0,
            location = location.normalisedOrNull(),
            unitCostCents = unitCostCents,
            supplierRef = supplierRef.normalisedOrNull(),
            lotRef = lotRef.normalisedOrNull(),
            receivedAt = now,
            archived = false,
        )
        batchDao.insert(batch)

        val movementId = when (val appended = ledger.append(
                StockMovementCandidate(
                    id = newId(),
                    type = MovementType.RECEIPT,
                    materialSpecId = materialSpecId,
                    batchId = batch.id,
                    pieceId = null,
                    deltaQuantity = quantity,
                    // The total length this row put on the rack, not the length of one bar.
                    deltaLengthNm = lengthNm.raw * quantity.toLong(),
                    idempotencyKey = idempotencyKey,
                    createdAt = now,
                ),
            )
        ) {
            is LedgerWriteResult.Appended -> appended.movementId
            is LedgerWriteResult.AlreadyPresent -> appended.movementId
            is LedgerWriteResult.Refused -> return@withTransaction ReceiveResult.Refused(
                StockRefusal.LedgerRefused(appended.refusal),
            )
        }

        val physical = syncBatch(batch.id)
        ReceiveResult.Received(batch = batch.copy(quantityOnHand = physical), movementId = movementId)
    }

    /**
     * A signed count correction against a batch: `ADJUSTMENT`, with the operator's reason.
     *
     * `deltaLengthNm` is zero, deliberately: a count correction says "there are fewer bars than the
     * ledger thought", not "some exact number of nanometres left the rack". Writing a length here
     * would invent a measurement nobody took.
     */
    suspend fun adjustBatch(
        batchId: String,
        deltaQuantity: Int,
        reason: String,
        idempotencyKey: String? = null,
    ): StockChangeResult = database.withTransaction {
        val refusal = guardQuantityChange(batchId, deltaQuantity, reason)
        if (refusal != null) return@withTransaction StockChangeResult.Refused(refusal)
        val batch = checkNotNull(batchDao.byId(batchId))
        val now = clock()

        writeAdjustment(
            batch = batch,
            deltaQuantity = deltaQuantity,
            reason = reason.trim(),
            idempotencyKey = idempotencyKey,
            now = now,
        )
    }

    /**
     * Applies a physical count: the difference between what was counted and what the ledger derives
     * becomes one `ADJUSTMENT` (brief `FR-STK-011`).
     *
     * `quantityOnHand` is never set directly. Setting it would produce a cache that disagrees with
     * the movements, and every later question — "why does the app think there are four?" — would be
     * unanswerable from the data.
     */
    suspend fun stocktakeApply(
        batchId: String,
        countedQuantity: Int,
        reason: String,
        idempotencyKey: String? = null,
    ): StockChangeResult = database.withTransaction {
        if (countedQuantity < 0) {
            return@withTransaction StockChangeResult.Refused(StockRefusal.InvalidQuantity(countedQuantity))
        }
        val batch = batchDao.byId(batchId)
            ?: return@withTransaction StockChangeResult.Refused(StockRefusal.BatchMissing(batchId))
        if (reason.trim().isEmpty()) {
            return@withTransaction StockChangeResult.Refused(StockRefusal.ReasonRequired)
        }
        val physical = movementDao.quantitySumForBatch(batchId)
        val delta = countedQuantity - physical
        if (delta == 0) return@withTransaction StockChangeResult.Refused(StockRefusal.QuantityUnchanged)

        val refusal = guardResultingQuantity(batchId, countedQuantity)
        if (refusal != null) return@withTransaction StockChangeResult.Refused(refusal)

        writeAdjustment(
            batch = batch,
            deltaQuantity = delta,
            reason = reason.trim(),
            idempotencyKey = idempotencyKey,
            now = clock(),
        )
    }

    /**
     * A correction of an existing movement: a new `CORRECTION` row that references what it reverses
     * and carries the operator's reason (annex A §A.8). Nothing is edited.
     */
    suspend fun correctMovement(movementId: String, reason: String): StockChangeResult =
        database.withTransaction {
            val movement = movementDao.byId(movementId)
                ?: return@withTransaction StockChangeResult.Refused(StockRefusal.MovementMissing(movementId))
            when (val written = ledger.correct(movementId, reason, newId(), clock())) {
                is LedgerWriteResult.Appended -> {
                    // The batch cache is rebuilt from the movements, so a correction lands in it
                    // without a second piece of arithmetic to get wrong.
                    movement.batchId?.let { syncBatch(it) }
                    StockChangeResult.Written(written.movementId)
                }
                is LedgerWriteResult.AlreadyPresent -> StockChangeResult.Written(written.movementId)
                is LedgerWriteResult.Refused -> StockChangeResult.Refused(written.refusal.toStockRefusal())
            }
        }

    // ---------------------------------------------------------------- pieces

    fun observePieces(): Flow<List<StockPieceEntity>> = pieceDao.observeAll()

    fun observeAvailablePieces(): Flow<List<StockPieceEntity>> = pieceDao.observeAvailable()

    /**
     * The offcut rack narrowed by the inventory filter row: a free-text match on the label
     * code, the QR token or the location, plus an optional material and length range.
     *
     * A blank query and null bounds mean "no constraint", so the screen passes its filter
     * state straight through and the narrowing happens in the DAO's one query rather than
     * over an already-loaded list that could disagree with it.
     */
    fun observeMatchingPieces(
        query: String = "",
        materialSpecId: String? = null,
        minLengthNm: Long? = null,
        maxLengthNm: Long? = null,
    ): Flow<List<StockPieceEntity>> =
        pieceDao.observeMatchingPieces(query.trim(), materialSpecId, minLengthNm, maxLengthNm)

    suspend fun pieceByQrToken(qrToken: String): StockPieceEntity? = pieceDao.byQrToken(qrToken)

    /**
     * Scraps a tracked piece: one `SCRAP` movement for its whole length and a `SCRAPPED` status.
     *
     * A piece another job is holding cannot be scrapped — the hold exists so that the bar is still
     * there when that job is cut, and scrapping it would silently take the material out from under an
     * approved plan.
     */
    suspend fun scrapPiece(
        pieceId: String,
        reason: String,
        idempotencyKey: String? = null,
    ): StockChangeResult = database.withTransaction {
        val piece = pieceDao.byId(pieceId)
            ?: return@withTransaction StockChangeResult.Refused(StockRefusal.PieceMissing(pieceId))
        if (piece.status == StockPieceStatus.CONSUMED || piece.status == StockPieceStatus.SCRAPPED) {
            return@withTransaction StockChangeResult.Refused(
                StockRefusal.PieceNotUsable(pieceId, piece.status),
            )
        }
        if (reason.trim().isEmpty()) {
            return@withTransaction StockChangeResult.Refused(StockRefusal.ReasonRequired)
        }
        val holder = reservationDao.activeForPiece(pieceId).firstOrNull()
        if (holder != null) {
            return@withTransaction StockChangeResult.Refused(
                StockRefusal.PieceReserved(pieceId, holder.jobId),
            )
        }

        val now = clock()
        val movementId = when (val appended = ledger.append(
                StockMovementCandidate(
                    id = newId(),
                    type = MovementType.SCRAP,
                    materialSpecId = piece.materialSpecId,
                    batchId = null,
                    pieceId = piece.id,
                    deltaQuantity = -1,
                    deltaLengthNm = -piece.lengthNm,
                    reason = reason.trim(),
                    idempotencyKey = idempotencyKey,
                    createdAt = now,
                ),
            )
        ) {
            is LedgerWriteResult.Appended -> appended.movementId
            is LedgerWriteResult.AlreadyPresent -> appended.movementId
            is LedgerWriteResult.Refused -> return@withTransaction StockChangeResult.Refused(
                appended.refusal.toStockRefusal(),
            )
        }
        pieceDao.setStatus(piece.id, StockPieceStatus.SCRAPPED, now)
        StockChangeResult.Written(movementId)
    }

    /**
     * Takes a piece out of service without claiming it was used or scrapped — the row and its history
     * survive, and the piece stops being offered to plans (`ARCHIVED`).
     */
    suspend fun archivePiece(pieceId: String, reason: String): StockChangeResult =
        reclassify(pieceId, StockPieceStatus.ARCHIVED, reason)

    /** Puts an archived piece back on the shelf. */
    suspend fun restorePiece(pieceId: String, reason: String): StockChangeResult =
        reclassify(pieceId, StockPieceStatus.AVAILABLE, reason)

    /**
     * Re-measures a piece (brief `FR-STK-014`): a measured-length edit is a correction, never a
     * silent column write, so it writes an `ADJUSTMENT` for the length difference and then moves the
     * stored length.
     *
     * A held piece cannot be re-measured: the plan was made for the length it had, and changing it
     * while a job relies on that length is a plan change wearing a measurement's clothes.
     */
    suspend fun remeasurePiece(
        pieceId: String,
        newLengthNm: Nm,
        reason: String,
        idempotencyKey: String? = null,
    ): StockChangeResult = database.withTransaction {
        val piece = pieceDao.byId(pieceId)
            ?: return@withTransaction StockChangeResult.Refused(StockRefusal.PieceMissing(pieceId))
        if (newLengthNm.raw < Nm.MIN_RAW || newLengthNm.raw > Nm.MAX_RAW) {
            return@withTransaction StockChangeResult.Refused(StockRefusal.InvalidLength(newLengthNm.raw))
        }
        if (reason.trim().isEmpty()) {
            return@withTransaction StockChangeResult.Refused(StockRefusal.ReasonRequired)
        }
        if (piece.status == StockPieceStatus.CONSUMED || piece.status == StockPieceStatus.SCRAPPED) {
            return@withTransaction StockChangeResult.Refused(
                StockRefusal.PieceNotUsable(pieceId, piece.status),
            )
        }
        val holder = reservationDao.activeForPiece(pieceId).firstOrNull()
        if (holder != null) {
            return@withTransaction StockChangeResult.Refused(
                StockRefusal.PieceReserved(pieceId, holder.jobId),
            )
        }
        val delta = newLengthNm.raw - piece.lengthNm
        if (delta == 0L) return@withTransaction StockChangeResult.Refused(StockRefusal.LengthUnchanged)

        val now = clock()
        val movementId = when (val appended = ledger.append(
                StockMovementCandidate(
                    id = newId(),
                    type = MovementType.ADJUSTMENT,
                    materialSpecId = piece.materialSpecId,
                    batchId = null,
                    pieceId = piece.id,
                    deltaQuantity = 0,
                    deltaLengthNm = delta,
                    reason = reason.trim(),
                    idempotencyKey = idempotencyKey,
                    createdAt = now,
                ),
            )
        ) {
            is LedgerWriteResult.Appended -> appended.movementId
            is LedgerWriteResult.AlreadyPresent -> appended.movementId
            is LedgerWriteResult.Refused -> return@withTransaction StockChangeResult.Refused(
                appended.refusal.toStockRefusal(),
            )
        }
        pieceDao.setLength(piece.id, newLengthNm.raw, now)
        pieceDao.setMeasuredAt(piece.id, now, now)
        StockChangeResult.Written(movementId)
    }

    /**
     * Where a piece is, is metadata: moving it changes no quantity and no length, so it writes no
     * movement (DEC-stock-04). Only `updatedAt` moves with it.
     */
    suspend fun movePiece(pieceId: String, location: String): StockChangeResult {
        val clean = location.trim()
        if (clean.isEmpty()) return StockChangeResult.Refused(StockRefusal.LocationRequired)
        if (pieceDao.byId(pieceId) == null) {
            return StockChangeResult.Refused(StockRefusal.PieceMissing(pieceId))
        }
        pieceDao.setLocation(pieceId, clean, clock())
        return StockChangeResult.Written(null)
    }

    // ---------------------------------------------------------------- holds

    /** Every hold one job currently owns, newest last — the "what am I sitting on" list. */
    fun observeActiveReservations(jobId: String): Flow<List<StockReservationEntity>> =
        reservationDao.observeActiveForJob(jobId)

    /**
     * Reserves [quantity] bars of a batch for one job.
     *
     * The quantity is checked against `physical − holds of *other* jobs`, which is the only number
     * that answers "may this job take these bars": a job's own held material is already available to
     * it, and counting it as unavailable would make a second reservation of the same bars look
     * impossible when it is merely unnecessary.
     */
    suspend fun reserveBatchForJob(
        jobId: String,
        batchId: String,
        quantity: Int,
    ): ReservationResult = database.withTransaction {
        if (quantity < 1) {
            return@withTransaction ReservationResult.Refused(StockRefusal.InvalidQuantity(quantity))
        }
        val batch = batchDao.byId(batchId)
            ?: return@withTransaction ReservationResult.Refused(StockRefusal.BatchMissing(batchId))
        val physical = movementDao.quantitySumForBatch(batchId)
        val otherHolds = reservationDao.activeQuantityForBatchExcludingJob(batchId, jobId)
        val available = (physical - otherHolds).coerceAtLeast(0)
        if (quantity > available) {
            return@withTransaction ReservationResult.Refused(
                StockRefusal.InsufficientAvailable(batchId, available, quantity),
            )
        }

        val now = clock()
        val reservation = StockReservationEntity(
            id = newId(),
            jobId = jobId,
            executionId = null,
            materialSpecId = batch.materialSpecId,
            batchId = batch.id,
            pieceId = null,
            quantity = quantity,
            status = ReservationStatus.ACTIVE,
            createdAt = now,
            closedAt = null,
            closingMovementId = null,
            adoptedByExecutionId = null,
        )
        reservationDao.insert(reservation)
        ledger.append(
            StockMovementCandidate(
                id = newId(),
                type = MovementType.RESERVATION,
                materialSpecId = batch.materialSpecId,
                batchId = batch.id,
                pieceId = null,
                // A hold moves no material: the zero delta is what keeps `physicalOnHand` truthful
                // while the activity log still says who is holding what (DEC-stock-03).
                deltaQuantity = 0,
                deltaLengthNm = 0L,
                jobId = jobId,
                idempotencyKey = reservationKey(reservation.id),
                createdAt = now,
            ),
        )
        ReservationResult.Reserved(reservation)
    }

    /** Reserves exactly one tracked piece for one job; its status becomes `RESERVED`. */
    suspend fun reservePieceForJob(jobId: String, pieceId: String): ReservationResult =
        database.withTransaction {
            val piece = pieceDao.byId(pieceId)
                ?: return@withTransaction ReservationResult.Refused(StockRefusal.PieceMissing(pieceId))
            if (piece.status != StockPieceStatus.AVAILABLE) {
                return@withTransaction ReservationResult.Refused(
                    StockRefusal.PieceNotUsable(pieceId, piece.status),
                )
            }
            val existing = reservationDao.activeForPiece(pieceId).firstOrNull()
            if (existing != null) {
                return@withTransaction ReservationResult.Refused(
                    StockRefusal.PieceReserved(pieceId, existing.jobId),
                )
            }

            val now = clock()
            val reservation = StockReservationEntity(
                id = newId(),
                jobId = jobId,
                executionId = null,
                materialSpecId = piece.materialSpecId,
                batchId = null,
                pieceId = piece.id,
                // A piece is one bar; the schema says so and a quantity of two would be a second bar
                // this row cannot name.
                quantity = 1,
                status = ReservationStatus.ACTIVE,
                createdAt = now,
                closedAt = null,
                closingMovementId = null,
                adoptedByExecutionId = null,
            )
            reservationDao.insert(reservation)
            pieceDao.setStatus(piece.id, StockPieceStatus.RESERVED, now)
            ledger.append(
                StockMovementCandidate(
                    id = newId(),
                    type = MovementType.RESERVATION,
                    materialSpecId = piece.materialSpecId,
                    batchId = null,
                    pieceId = piece.id,
                    deltaQuantity = 0,
                    deltaLengthNm = 0L,
                    jobId = jobId,
                    idempotencyKey = reservationKey(reservation.id),
                    createdAt = now,
                ),
            )
            ReservationResult.Reserved(reservation)
        }

    /**
     * Releases a hold without consuming anything: the material goes back to the shelf, a piece
     * returns to `AVAILABLE`, and a `RESERVATION_RELEASE` row records who let go of what.
     */
    suspend fun releaseReservation(reservationId: String): ReservationResult =
        database.withTransaction {
            val reservation = reservationDao.byId(reservationId)
                ?: return@withTransaction ReservationResult.Refused(
                    StockRefusal.ReservationMissing(reservationId),
                )
            if (reservation.status != ReservationStatus.ACTIVE) {
                return@withTransaction ReservationResult.Refused(
                    StockRefusal.ReservationNotActive(reservationId, reservation.status),
                )
            }

            val now = clock()
            val releaseMovement = when (val appended = ledger.append(
                    StockMovementCandidate(
                        id = newId(),
                        type = MovementType.RESERVATION_RELEASE,
                        materialSpecId = reservation.materialSpecId,
                        batchId = reservation.batchId,
                        pieceId = reservation.pieceId,
                        // Zero effect: releasing a hold does not put a bar back on the rack, because
                        // the hold never took one off.
                        deltaQuantity = 0,
                        deltaLengthNm = 0L,
                        jobId = reservation.jobId,
                        idempotencyKey = releaseKey(reservation.id),
                        createdAt = now,
                    ),
                )
            ) {
                is LedgerWriteResult.Appended -> appended.movementId
                is LedgerWriteResult.AlreadyPresent -> appended.movementId
                is LedgerWriteResult.Refused -> return@withTransaction ReservationResult.Refused(
                    appended.refusal.toStockRefusal(),
                )
            }

            reservationDao.close(
                reservationId = reservation.id,
                status = ReservationStatus.RELEASED,
                closedAt = now,
                closingMovementId = releaseMovement,
            )

            val pieceId = reservation.pieceId
            if (pieceId != null) {
                val piece = pieceDao.byId(pieceId)
                if (piece != null) {
                    pieceStatusWhenHoldClosed(piece.status, consumed = false)?.let { next ->
                        pieceDao.setStatus(pieceId, next, now)
                    }
                }
            }

            ReservationResult.Released(reservation.copy(status = ReservationStatus.RELEASED, closedAt = now))
        }

    // ---------------------------------------------------------------- projections

    /** The shelf as a plan sees it: for this job when [jobId] is given, for anybody otherwise. */
    suspend fun availability(jobId: String?): StockAvailability = StockAvailability(
        batches = Availability.projectBatches(
            batches = batchDao.all(),
            reservations = reservationDao.allActive(),
            jobId = jobId,
        ),
        pieces = Availability.projectPieces(
            pieces = pieceDao.all(),
            reservations = reservationDao.allActive(),
            jobId = jobId,
        ),
    )

    /**
     * Batches whose committed state breaks the invariant `physical ≥ active holds ≥ 0`
     * (annex A §A.19.1).
     *
     * A report, not a repair: the numbers are evidence for the operator, and silently "fixing" a
     * negative balance with a fabricated receipt would replace a visible count problem with a hidden
     * one.
     */
    suspend fun integrityViolations(): List<BatchIntegrity> {
        val reservations = reservationDao.allActive()
        return batchDao.all().mapNotNull { batch ->
            val physical = movementDao.quantitySumForBatch(batch.id)
            val held = Availability.activeReservedQuantity(batch.id, reservations)
            when {
                physical < held -> BatchIntegrity(batch.id, batch.materialSpecId, physical, held)
                physical < 0 -> BatchIntegrity(batch.id, batch.materialSpecId, physical, held)
                else -> null
            }
        }
    }

    // ---------------------------------------------------------------- internals

    /** Sets the cache from the derived sum and returns it; never `old + delta`. */
    private suspend fun syncBatch(batchId: String): Int {
        val derived = movementDao.quantitySumForBatch(batchId)
        batchDao.setQuantityOnHand(batchId, derived)
        return derived
    }

    private suspend fun writeAdjustment(
        batch: InventoryBatchEntity,
        deltaQuantity: Int,
        reason: String,
        idempotencyKey: String?,
        now: Long,
    ): StockChangeResult {
        val movementId = when (val appended = ledger.append(
                StockMovementCandidate(
                    id = newId(),
                    type = MovementType.ADJUSTMENT,
                    materialSpecId = batch.materialSpecId,
                    batchId = batch.id,
                    pieceId = null,
                    deltaQuantity = deltaQuantity,
                    // A count correction asserts no length; see the method KDoc.
                    deltaLengthNm = 0L,
                    reason = reason,
                    idempotencyKey = idempotencyKey,
                    createdAt = now,
                ),
            )
        ) {
            is LedgerWriteResult.Appended -> appended.movementId
            is LedgerWriteResult.AlreadyPresent -> appended.movementId
            is LedgerWriteResult.Refused -> return StockChangeResult.Refused(
                appended.refusal.toStockRefusal(),
            )
        }
        syncBatch(batch.id)
        return StockChangeResult.Written(movementId)
    }

    /** The guards an adjustment must pass before it is written. */
    private suspend fun guardQuantityChange(
        batchId: String,
        deltaQuantity: Int,
        reason: String,
    ): StockRefusal? {
        val batch = batchDao.byId(batchId) ?: return StockRefusal.BatchMissing(batchId)
        if (deltaQuantity == 0) return StockRefusal.QuantityUnchanged
        if (reason.trim().isEmpty()) return StockRefusal.ReasonRequired
        val physical = movementDao.quantitySumForBatch(batch.id)
        return guardResultingQuantity(batchId, physical + deltaQuantity)
    }

    /**
     * Refuses a resulting balance that would be negative or below the holds other jobs are relying
     * on. Both numbers are named, because the operator's remedy is a count, not a retry.
     */
    private suspend fun guardResultingQuantity(batchId: String, resulting: Int): StockRefusal? {
        if (resulting < 0) return StockRefusal.NegativeBalance(batchId, resulting)
        val held = reservationDao.activeQuantityForBatch(batchId)
        if (resulting < held) {
            return StockRefusal.WouldBreakReservation(batchId, held, resulting)
        }
        return null
    }

    private suspend fun reclassify(
        pieceId: String,
        status: StockPieceStatus,
        reason: String,
    ): StockChangeResult = database.withTransaction {
        val piece = pieceDao.byId(pieceId)
            ?: return@withTransaction StockChangeResult.Refused(StockRefusal.PieceMissing(pieceId))
        if (reason.trim().isEmpty()) {
            return@withTransaction StockChangeResult.Refused(StockRefusal.ReasonRequired)
        }
        if (piece.status == StockPieceStatus.CONSUMED || piece.status == StockPieceStatus.SCRAPPED) {
            return@withTransaction StockChangeResult.Refused(
                StockRefusal.PieceNotUsable(pieceId, piece.status),
            )
        }
        if (piece.status == status) {
            return@withTransaction StockChangeResult.Refused(StockRefusal.StatusUnchanged(pieceId))
        }
        val holder = reservationDao.activeForPiece(pieceId).firstOrNull()
        if (holder != null) {
            return@withTransaction StockChangeResult.Refused(
                StockRefusal.PieceReserved(pieceId, holder.jobId),
            )
        }

        val now = clock()
        val movementId = when (val appended = ledger.append(
                StockMovementCandidate(
                    id = newId(),
                    type = MovementType.RECLASSIFICATION,
                    materialSpecId = piece.materialSpecId,
                    batchId = null,
                    pieceId = piece.id,
                    // A reclassification changes what the piece *is*, not how much of it there is.
                    deltaQuantity = 0,
                    deltaLengthNm = 0L,
                    reason = reason.trim(),
                    idempotencyKey = null,
                    createdAt = now,
                ),
            )
        ) {
            is LedgerWriteResult.Appended -> appended.movementId
            is LedgerWriteResult.AlreadyPresent -> appended.movementId
            is LedgerWriteResult.Refused -> return@withTransaction StockChangeResult.Refused(
                appended.refusal.toStockRefusal(),
            )
        }
        pieceDao.setStatus(piece.id, status, now)
        StockChangeResult.Written(movementId)
    }

    private fun validateMaterial(
        displayName: String,
        family: String,
        profileType: String,
        profileDescription: String,
    ): StockRefusal? = when {
        displayName.trim().isEmpty() -> StockRefusal.MaterialNameRequired
        family.trim().isEmpty() -> StockRefusal.MaterialFamilyRequired
        profileType.trim().isEmpty() -> StockRefusal.ProfileTypeRequired
        profileDescription.trim().isEmpty() -> StockRefusal.ProfileDescriptionRequired
        else -> null
    }

    private fun reservationKey(reservationId: String): String = "reservation:$reservationId"

    private fun releaseKey(reservationId: String): String = "reservation-release:$reservationId"

}

/** The ledger's refusals, re-expressed as shelf refusals so callers have one vocabulary. */
private fun LedgerRefusal.toStockRefusal(): StockRefusal = when (this) {
    is LedgerRefusal.ReasonRequired -> StockRefusal.ReasonRequired
    is LedgerRefusal.NoSuchMovement -> StockRefusal.MovementMissing(movementId)
    is LedgerRefusal.AlreadyReversed -> StockRefusal.MovementAlreadyCorrected(movementId)
}
