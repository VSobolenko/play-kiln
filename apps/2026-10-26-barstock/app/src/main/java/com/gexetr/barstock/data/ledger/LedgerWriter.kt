package com.gexetr.barstock.data.ledger

import com.gexetr.barstock.data.db.StockMovementDao
import com.gexetr.barstock.data.db.StockMovementEntity
import com.gexetr.barstock.domain.ledger.LedgerRefusal
import com.gexetr.barstock.domain.ledger.LedgerWriteResult
import com.gexetr.barstock.domain.ledger.StockMovementCandidate
import com.gexetr.barstock.domain.model.MovementType

/**
 * The only code that writes a `StockMovementEntity` (annex A §A.8, §A.19.2).
 *
 * ## The ledger is append-only, and that is enforced by the shape of this class
 *
 * There is no `update`, no `delete` and no "fix the last row" here, and `StockMovementDao` declares
 * neither — the ledger is the audit trail a shop argues with when a number looks wrong, so a
 * correction is a **new** row that points at the row it reverses, never an edit of history. The
 * only reason this class exists at all, rather than the repositories calling the DAO directly, is
 * that "append-only" is worth being a property of *one* object with three methods instead of a
 * convention every repository is asked to remember.
 *
 * ## The delta is the only thing that moves a balance
 *
 * `physicalOnHand(b)` is the signed sum of `deltaQuantity` over the batch's rows
 * (annex A §A.19.1), so every row this class writes is a statement about the rack. A hold is
 * **not** a movement: it lives in `StockReservation.quantity`, which is why no `RESERVATION` row is
 * written here and why a hold cannot inflate or deflate the physical count. `deltaLengthNm` is the
 * length a length-carrying movement took off or put back; a pure count movement writes `0`, never a
 * guess, because a fabricated length is indistinguishable from a measured one.
 *
 * ## Every write names its intent in a key
 *
 * `StockMovementEntity.idempotencyKey` carries a **unique** index, so a second insert with the same
 * key is refused by SQLite rather than silently duplicated. This class turns that into an
 * [LedgerWriteResult.AlreadyPresent] before the write, naming the row that already exists, so a
 * double-tapped receipt is a no-op the UI can render instead of an exception. A correction gets a
 * key of its own — it may not reuse the key of the row it reverses, because the unique index would
 * refuse it and because the two rows are two events.
 *
 * All writes are `suspend` and must run inside the caller's transaction when they are part of one;
 * this class opens none of its own, because a receipt and its mirrored projection have to commit
 * together or not at all.
 */
class LedgerWriter(private val movementDao: StockMovementDao) {

    /**
     * Append one movement. Returns the id the row got, so the caller can link an `OFFCUT_CREATED`
     * movement to the piece it produced in the same transaction.
     */
    suspend fun append(candidate: StockMovementCandidate): LedgerWriteResult {
        val key = candidate.idempotencyKey
        if (key != null) {
            val existing = movementDao.byIdempotencyKey(key)
            if (existing != null) return LedgerWriteResult.AlreadyPresent(existing.id)
        }

        val movement = StockMovementEntity(
            id = candidate.id,
            type = candidate.type,
            materialSpecId = candidate.materialSpecId,
            batchId = candidate.batchId,
            pieceId = candidate.pieceId,
            deltaQuantity = candidate.deltaQuantity,
            deltaLengthNm = candidate.deltaLengthNm,
            jobId = candidate.jobId,
            executionId = candidate.executionId,
            planRevisionId = candidate.planRevisionId,
            reason = candidate.reason.normalisedReason(),
            reversesMovementId = candidate.reversesMovementId,
            idempotencyKey = key,
            createdAt = candidate.createdAt,
        )
        movementDao.insert(movement)
        return LedgerWriteResult.Appended(movement.id)
    }

    /**
     * A correction is a new movement that names the row it reverses and carries a reason.
     *
     * The reason is mandatory and is not decoration: a ledger with invisible corrections is a ledger
     * nobody can audit, and "why did the count change" is the question the row exists to answer. The
     * delta is the **exact negation** of the reversed movement's delta, so the pair cancels to zero
     * and both rows remain readable.
     *
     * Refused with [LedgerRefusal.NoSuchMovement] rather than written as a blind negation, because a
     * correction of a row this database does not hold is a bug in the caller and a negation of an
     * unknown delta is a fabricated number. Refused with [LedgerRefusal.AlreadyReversed] when the
     * row already has its correction: a correction of a correction makes the pair unreadable, and
     * reversing the *original* again is the operation the operator actually wants.
     */
    suspend fun correct(
        movementId: String,
        reason: String,
        correctionId: String,
        createdAtUtc: Long,
    ): LedgerWriteResult {
        val trimmedReason = reason.trim()
        if (trimmedReason.isEmpty()) return LedgerWriteResult.Refused(LedgerRefusal.ReasonRequired)

        val original = movementDao.byId(movementId)
            ?: return LedgerWriteResult.Refused(LedgerRefusal.NoSuchMovement(movementId))
        if (movementDao.reversalOf(movementId) != null) {
            return LedgerWriteResult.Refused(LedgerRefusal.AlreadyReversed(movementId))
        }

        return append(
            StockMovementCandidate(
                id = correctionId,
                type = MovementType.CORRECTION,
                materialSpecId = original.materialSpecId,
                batchId = original.batchId,
                pieceId = original.pieceId,
                deltaQuantity = -original.deltaQuantity,
                deltaLengthNm = -original.deltaLengthNm,
                jobId = original.jobId,
                executionId = original.executionId,
                planRevisionId = original.planRevisionId,
                reason = trimmedReason,
                reversesMovementId = original.id,
                idempotencyKey = correctionId,
                createdAt = createdAtUtc,
            ),
        )
    }
}

/**
 * `reason` is the operator's words and lands in a column that is also read by the history screen, so
 * it is trimmed, bounded and blank-tolerant: a blank reason becomes `null` rather than an empty
 * string, because the two would render differently for the same absent fact.
 */
private fun String?.normalisedReason(): String? {
    val trimmed = this?.trim().orEmpty()
    return when {
        trimmed.isEmpty() -> null
        trimmed.length > MAX_REASON_LENGTH -> trimmed.take(MAX_REASON_LENGTH)
        else -> trimmed
    }
}

private const val MAX_REASON_LENGTH = 500
