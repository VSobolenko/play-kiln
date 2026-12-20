package com.gexetr.barstock.domain.repo

import com.gexetr.barstock.domain.ledger.BatchAvailability
import com.gexetr.barstock.domain.ledger.LedgerRefusal
import com.gexetr.barstock.domain.ledger.PieceAvailability
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.records.InventoryBatchRecord
import com.gexetr.barstock.domain.records.MaterialSpecRecord
import com.gexetr.barstock.domain.records.StockOptionRecord
import com.gexetr.barstock.domain.records.StockReservationRecord

/*
 * What a shelf write is asked for and what it answers, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so a stock
 * screen cannot name a Room entity or a repository's own result type. `data/repo/InventoryRepository.kt`
 * implements these results with the entities it writes; the records are the interfaces those entities
 * satisfy.
 */

/** The shelf as the plan and stock screens see it. */
data class StockAvailability(
    val batches: List<BatchAvailability>,
    val pieces: List<PieceAvailability>,
)

/** A batch whose committed state cannot satisfy `physical >= active holds >= 0`. */
data class BatchIntegrity(
    val batchId: String,
    val materialSpecId: String,
    val physicalOnHand: Int,
    val activeReservedQuantity: Int,
)

/** What a material or purchase-option write produced. */
sealed interface MaterialResult {
    data class Saved(val spec: MaterialSpecRecord) : MaterialResult

    data class SavedOption(val option: StockOptionRecord) : MaterialResult

    data class Refused(val refusal: StockRefusal) : MaterialResult
}

/** What a delivery produced. */
sealed interface ReceiveResult {
    data class Received(val batch: InventoryBatchRecord, val movementId: String) : ReceiveResult

    data class Refused(val refusal: StockRefusal) : ReceiveResult
}

/** What a ledger mutation produced; `null` when the operation moves no ledger row. */
sealed interface StockChangeResult {
    data class Written(val movementId: String?) : StockChangeResult

    data class Refused(val refusal: StockRefusal) : StockChangeResult
}

/** What a hold operation produced. */
sealed interface ReservationResult {
    data class Reserved(val reservation: StockReservationRecord) : ReservationResult

    data class Released(val reservation: StockReservationRecord) : ReservationResult

    data class Refused(val refusal: StockRefusal) : ReservationResult
}

/** Why a shelf write was refused. The UI resolves these keys into sentences. */
sealed interface StockRefusal {
    data class MaterialMissing(val materialSpecId: String) : StockRefusal

    data class BatchMissing(val batchId: String) : StockRefusal

    data class PieceMissing(val pieceId: String) : StockRefusal

    data class MovementMissing(val movementId: String) : StockRefusal

    /**
     * The movement already carries a reversing `CORRECTION`. The ledger is append-only, so the
     * second correction is refused rather than allowed to double-count a reversal.
     */
    data class MovementAlreadyCorrected(val movementId: String) : StockRefusal

    data class ReservationMissing(val reservationId: String) : StockRefusal

    data class ReservationNotActive(val reservationId: String, val status: ReservationStatus) : StockRefusal

    data object MaterialNameRequired : StockRefusal

    data object MaterialFamilyRequired : StockRefusal

    data object ProfileTypeRequired : StockRefusal

    data object ProfileDescriptionRequired : StockRefusal

    data class DuplicateMaterialName(val displayName: String) : StockRefusal

    data object ReasonRequired : StockRefusal

    data object LocationRequired : StockRefusal

    data object QuantityUnchanged : StockRefusal

    data object LengthUnchanged : StockRefusal

    data class StatusUnchanged(val pieceId: String) : StockRefusal

    data class InvalidQuantity(val quantity: Int) : StockRefusal

    data class InvalidLength(val nm: Long) : StockRefusal

    data class InvalidPrice(val cents: Long) : StockRefusal

    /** The batch does not have this many bars free for the job asking. */
    data class InsufficientAvailable(val batchId: String, val available: Int, val requested: Int) :
        StockRefusal

    data class NegativeBalance(val batchId: String, val resulting: Int) : StockRefusal

    /** Another job is holding material; the change would take it out from under that job. */
    data class WouldBreakReservation(val batchId: String, val held: Int, val resulting: Int) :
        StockRefusal

    data class PieceReserved(val pieceId: String, val jobId: String) : StockRefusal

    data class PieceNotUsable(val pieceId: String, val status: StockPieceStatus) : StockRefusal

    data class LedgerRefused(val refusal: LedgerRefusal) : StockRefusal
}
