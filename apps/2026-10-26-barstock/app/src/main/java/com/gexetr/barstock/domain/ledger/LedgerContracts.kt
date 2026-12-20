package com.gexetr.barstock.domain.ledger

import com.gexetr.barstock.domain.model.MovementType

/*
 * What appending a ledger movement is asked for and what it answers, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so a screen
 * or a ViewModel cannot name the writer's own types. `data/ledger/LedgerWriter.kt` implements the write;
 * these are the values it takes and returns.
 */

/**
 * A movement about to be appended. The caller owns every decision in it - the delta, the type, the
 * key - because only the caller knows why the rack changed.
 */
data class StockMovementCandidate(
    val id: String,
    val type: MovementType,
    val materialSpecId: String,
    val batchId: String?,
    val pieceId: String?,
    val deltaQuantity: Int,
    /** `0` for a movement that moves no length; never a computed guess. */
    val deltaLengthNm: Long,
    val jobId: String? = null,
    val executionId: String? = null,
    val planRevisionId: String? = null,
    val reason: String? = null,
    val reversesMovementId: String? = null,
    val idempotencyKey: String? = null,
    val createdAt: Long,
)

/** What appending a movement did. */
sealed interface LedgerWriteResult {
    data class Appended(val movementId: String) : LedgerWriteResult

    /** The key was already used; nothing was written and the existing row is named. */
    data class AlreadyPresent(val movementId: String) : LedgerWriteResult

    data class Refused(val refusal: LedgerRefusal) : LedgerWriteResult
}

/** Why a movement was not written. The UI resolves these keys into sentences. */
sealed interface LedgerRefusal {
    data object ReasonRequired : LedgerRefusal

    data class NoSuchMovement(val movementId: String) : LedgerRefusal

    data class AlreadyReversed(val movementId: String) : LedgerRefusal
}
