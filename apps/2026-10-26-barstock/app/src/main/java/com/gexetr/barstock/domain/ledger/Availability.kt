package com.gexetr.barstock.domain.ledger

import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.StockCandidate
import com.gexetr.barstock.domain.records.InventoryBatchRecord
import com.gexetr.barstock.domain.records.StockMovementRecord
import com.gexetr.barstock.domain.records.StockOptionRecord
import com.gexetr.barstock.domain.records.StockPieceRecord
import com.gexetr.barstock.domain.records.StockReservationRecord

/**
 * The availability projection — the one place `physical on hand − outstanding holds` is computed
 * (annex A §A.19.1, DEC-stock-03).
 *
 * Three things are deliberate here.
 *
 * **It is pure.** No database handle, no clock, no coroutine: the same rows always produce the same
 * numbers, which is what lets the projection be a JVM unit test rather than a claim. The repository
 * loads the rows and hands them over; this file decides what they mean.
 *
 * **A hold never changes the physical balance.** A reservation makes material unavailable to other
 * jobs and leaves `physicalOnHand` exactly where it was, so the rack count stays truthful even
 * while a job is holding a bar (DEC-stock-03). The entity's reserve-side is the sum of
 * `StockReservation.quantity` over `ACTIVE` rows — never a UI flag, never a count of pieces whose
 * status happens to read `RESERVED` (annex A §A.19.1).
 *
 * **`quantityAvailable` is clamped, never trusted.** It is `max(0, min(physical, physical −
 * reservations held by other jobs))`. A negative balance is a ledger-integrity defect, and the
 * projection reports it as zero availability rather than as a negative one, because a negative
 * number reaching the solver would be read as "more room" by any arithmetic that adds it up. The
 * defect itself is surfaced by [physicalOnHand] versus the stored cache, never silently repaired
 * here.
 */
object Availability {

    /**
     * The derived balance of one batch (annex A §A.19.1): the signed sum of the quantity effects of
     * the committed movements for it.
     *
     * Reservation and reservation-release rows carry a zero effect by construction — the hold lives
     * on `StockReservation`, and a non-zero effect here would count the same bar twice and inflate
     * the rack.
     */
    fun physicalOnHand(batchId: String, movements: List<StockMovementRecord>): Int {
        var total = 0
        for (movement in movements) {
            if (movement.batchId == batchId) total += movement.deltaQuantity
        }
        return total
    }

    /**
     * `activeReservedQuantity(b)` — the sum of `quantity` over the batch's `ACTIVE` reservations,
     * and nothing else. A piece reservation names a piece, not a batch, so it is not part of this
     * sum (annex A §A.19.1); including it would report a hold on material nobody reserved.
     */
    fun activeReservedQuantity(batchId: String, reservations: List<StockReservationRecord>): Int {
        var total = 0
        for (reservation in reservations) {
            if (reservation.batchId == batchId && reservation.status == ReservationStatus.ACTIVE) {
                total += reservation.quantity
            }
        }
        return total
    }

    /**
     * One batch's availability as a plan sees it.
     *
     * `reservedByOtherJobs` is the amount that must stay on the rack for jobs that are not this one;
     * `reservedByThisJob` is this job's own hold, which is **available to this job** and flagged so
     * the plan screen can say `reserved for this job` rather than pretending the bar is free
     * (annex A §A.19.1, `D2-b`).
     */
    fun projectBatches(
        batches: List<InventoryBatchRecord>,
        reservations: List<StockReservationRecord>,
        jobId: String?,
    ): List<BatchAvailability> = batches.map { batch ->
        val physical = batch.quantityOnHand
        var otherJobs = 0
        var thisJob = 0
        for (reservation in reservations) {
            if (reservation.batchId != batch.id) continue
            if (reservation.status != ReservationStatus.ACTIVE) continue
            if (jobId != null && reservation.jobId == jobId) thisJob += reservation.quantity else otherJobs += reservation.quantity
        }
        val available = (physical - otherJobs).coerceIn(0, physical.coerceAtLeast(0))
        BatchAvailability(
            batchId = batch.id,
            materialSpecId = batch.materialSpecId,
            lengthNm = Nm(batch.lengthNm),
            physicalOnHand = physical,
            reservedByOtherJobs = otherJobs,
            reservedByThisJob = thisJob,
            quantityAvailable = available,
            location = batch.location,
            unitCostCents = batch.unitCostCents,
            supplierRef = batch.supplierRef,
            lotRef = batch.lotRef,
        )
    }

    /**
     * One tracked piece's availability.
     *
     * A piece is exactly one bar, so its usable quantity is `1` or `0`: `1` when it is `AVAILABLE`,
     * or when it is held by this job itself; `0` when it is consumed, scrapped, archived, or held by
     * a different job. `RESERVED` is not a synonym for "unavailable" — it is a statement about
     * *whom* it is unavailable to.
     */
    fun projectPieces(
        pieces: List<StockPieceRecord>,
        reservations: List<StockReservationRecord>,
        jobId: String?,
    ): List<PieceAvailability> = pieces.map { piece ->
        var holder: String? = null
        for (reservation in reservations) {
            if (reservation.pieceId != piece.id) continue
            if (reservation.status != ReservationStatus.ACTIVE) continue
            holder = reservation.jobId
            break
        }
        val heldByThisJob = holder != null && jobId != null && holder == jobId
        val usable = when {
            piece.status == StockPieceStatus.AVAILABLE && holder == null -> true
            piece.status == StockPieceStatus.RESERVED && heldByThisJob -> true
            else -> false
        }
        PieceAvailability(
            pieceId = piece.id,
            materialSpecId = piece.materialSpecId,
            lengthNm = Nm(piece.lengthNm),
            status = piece.status,
            location = piece.location,
            heldByJobId = holder,
            reservedForThisJob = heldByThisJob,
            quantityAvailable = if (usable) 1 else 0,
            costBasisCents = piece.costBasisCents,
        )
    }

    /**
     * The projection the solver consumes: on-hand batches, usable offcuts and purchasable options,
     * in one deterministic order.
     *
     * A source with nothing left for this job is **absent**, not present with a zero quantity
     * (`PlanInput.StockCandidate` says so), because a zero-quantity candidate is a bar the operator
     * can see in the plan and cannot use.
     *
     * The order — kind, then longest first, then id — is the same order `PlanInputDigest` sorts by
     * before hashing. It is repeated rather than shared because the digest's order is part of its
     * own contract; a single helper used by both would silently change the digest when either side
     * was edited.
     */
    fun candidates(
        batches: List<InventoryBatchRecord>,
        pieces: List<StockPieceRecord>,
        reservations: List<StockReservationRecord>,
        options: List<StockOptionRecord>,
        jobId: String?,
    ): CandidateProjection {
        val candidates = ArrayList<StockCandidate>()

        for (batch in projectBatches(batches, reservations, jobId)) {
            if (batch.quantityAvailable <= 0) continue
            candidates += StockCandidate(
                sourceId = batch.batchId,
                sourceKind = SourceKind.BATCH_BAR,
                materialSpecId = batch.materialSpecId,
                lengthNm = batch.lengthNm,
                quantityAvailable = batch.quantityAvailable,
                unitPriceCents = null,
                costBasisCents = batch.unitCostCents,
                location = batch.location,
                reservedForThisJob = batch.reservedByThisJob > 0,
            )
        }

        for (piece in projectPieces(pieces, reservations, jobId)) {
            if (piece.quantityAvailable <= 0) continue
            candidates += StockCandidate(
                sourceId = piece.pieceId,
                sourceKind = SourceKind.STOCK_OFFCUT,
                materialSpecId = piece.materialSpecId,
                lengthNm = piece.lengthNm,
                quantityAvailable = 1,
                unitPriceCents = null,
                costBasisCents = piece.costBasisCents,
                location = piece.location,
                reservedForThisJob = piece.reservedForThisJob,
            )
        }

        // A purchase option is a supplier offer, never physical stock (annex A §A.7, `D2-a`). It is
        // a planning candidate only, its "quantity available" is the bundle the supplier sells (the
        // solver treats a purchase candidate as unbounded and does not read it), and it is never
        // reserved, consumed, scrapped or corrected.
        for (option in options) {
            if (!option.active) continue
            candidates += StockCandidate(
                sourceId = option.id,
                sourceKind = SourceKind.PURCHASE_OPTION,
                materialSpecId = option.materialSpecId,
                lengthNm = Nm(option.lengthNm),
                quantityAvailable = option.bundleQuantity?.coerceAtLeast(1) ?: 1,
                unitPriceCents = option.unitPriceCents,
                costBasisCents = null,
                location = null,
                reservedForThisJob = false,
            )
        }

        candidates.sortWith(
            compareBy({ it.sourceKind.ordinal }, { -it.lengthNm.raw }, { it.sourceId }),
        )

        return CandidateProjection(
            candidates = candidates,
            blockedMaterials = blockedMaterials(batches, pieces, reservations, jobId),
        )
    }

    /**
     * Materials this job can see but not use, because another job holds them.
     *
     * This is structured — a material, a reserved quantity and the holding jobs — rather than a
     * sentence, because the plan screen is the only layer that may compose user-facing text, and a
     * sentence built here would be untranslated prose inside the plan snapshot and inside the
     * digest. `PlanInput.blockedByOtherJobs` stays empty in the snapshot for the same reason.
     */
    fun blockedMaterials(
        batches: List<InventoryBatchRecord>,
        pieces: List<StockPieceRecord>,
        reservations: List<StockReservationRecord>,
        jobId: String?,
    ): List<BlockedMaterial> {
        if (jobId == null) return emptyList()
        val blocked = LinkedHashMap<String, BlockedMaterialBuilder>()
        for (batch in projectBatches(batches, reservations, jobId)) {
            if (batch.quantityAvailable > 0 || batch.reservedByOtherJobs <= 0) continue
            blocked.getOrPut(batch.materialSpecId) { BlockedMaterialBuilder(batch.materialSpecId) }
                .add(batch.reservedByOtherJobs, reservations, batch.batchId)
        }
        for (piece in projectPieces(pieces, reservations, jobId)) {
            if (piece.quantityAvailable > 0 || piece.heldByJobId == null || piece.heldByJobId == jobId) continue
            blocked.getOrPut(piece.materialSpecId) { BlockedMaterialBuilder(piece.materialSpecId) }
                .add(1, reservations, piece.pieceId)
        }
        return blocked.values.map { it.build() }.sortedBy { it.materialSpecId }
    }

    private class BlockedMaterialBuilder(private val materialSpecId: String) {
        private var reservedQuantity: Int = 0
        private val holders = sortedSetOf<String>()

        fun add(quantity: Int, reservations: List<StockReservationRecord>, sourceId: String) {
            reservedQuantity += quantity
            for (reservation in reservations) {
                if (reservation.status != ReservationStatus.ACTIVE) continue
                val sameSource = reservation.batchId == sourceId || reservation.pieceId == sourceId
                if (sameSource) holders += reservation.jobId
            }
        }

        fun build(): BlockedMaterial = BlockedMaterial(
            materialSpecId = materialSpecId,
            reservedQuantity = reservedQuantity,
            holdingJobIds = holders.toList(),
        )
    }
}

/** One batch as the plan sees it. */
data class BatchAvailability(
    val batchId: String,
    val materialSpecId: String,
    val lengthNm: Nm,
    val physicalOnHand: Int,
    val reservedByOtherJobs: Int,
    val reservedByThisJob: Int,
    val quantityAvailable: Int,
    val location: String?,
    val unitCostCents: Long?,
    val supplierRef: String?,
    val lotRef: String?,
) {
    val reservedForThisJob: Boolean get() = reservedByThisJob > 0
}

/** One tracked piece as the plan sees it. */
data class PieceAvailability(
    val pieceId: String,
    val materialSpecId: String,
    val lengthNm: Nm,
    val status: StockPieceStatus,
    val location: String,
    val heldByJobId: String?,
    val reservedForThisJob: Boolean,
    val quantityAvailable: Int,
    val costBasisCents: Long?,
)

/**
 * What a piece's own status becomes when the hold on it is closed — and `null` when nothing should
 * change.
 *
 * It is a separate function because **two** paths close a hold: reconciliation (when the ticket is
 * confirmed) and `InventoryRepository.releaseReservation` (when the operator lets a bar go). If each
 * carried its own idea of the mapping, a piece could be left `RESERVED` forever by one of them — the
 * state that hides stock from every plan — and a consumed piece could be resurrected to `AVAILABLE`
 * by the other, which is inventing a bar out of a cut one.
 *
 * A piece that is already `CONSUMED`, `SCRAPPED` or `ARCHIVED` is never moved back: those are
 * terminal facts about the material, and a hold being released does not un-cut a bar.
 */
fun pieceStatusWhenHoldClosed(current: StockPieceStatus, consumed: Boolean): StockPieceStatus? =
    if (consumed) {
        when (current) {
            StockPieceStatus.AVAILABLE, StockPieceStatus.RESERVED -> StockPieceStatus.CONSUMED
            StockPieceStatus.CONSUMED, StockPieceStatus.SCRAPPED, StockPieceStatus.ARCHIVED -> null
        }
    } else {
        when (current) {
            StockPieceStatus.RESERVED -> StockPieceStatus.AVAILABLE
            StockPieceStatus.AVAILABLE -> null
            StockPieceStatus.CONSUMED -> null
            StockPieceStatus.SCRAPPED -> null
            StockPieceStatus.ARCHIVED -> null
        }
    }

/** A material with no availability left for this job, and who is holding it. */
data class BlockedMaterial(
    val materialSpecId: String,
    val reservedQuantity: Int,
    val holdingJobIds: List<String>,
)

/** The projection's result: what the solver may use, and what it may not. */
data class CandidateProjection(
    val candidates: List<StockCandidate>,
    val blockedMaterials: List<BlockedMaterial>,
) {
    /** A candidate projection for a job that has no parts yet; the plan screen shows an empty state. */
    val isEmpty: Boolean get() = candidates.isEmpty()
}
