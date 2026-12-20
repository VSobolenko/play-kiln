package com.gexetr.barstock.data.ledger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The redundant idempotency keys a confirmation derives from its `completionKey`.
 *
 * The primary defence is the unique index on `cut_execution.completionKey`, which is why a retry
 * after a process death is cheap to detect. These keys are the second line — the one that stops a
 * re-entry *inside* the transaction from writing a second `CONSUMPTION` for one bar — and a second
 * line nobody can exercise is not a defence. The properties below are what "keyed" has to mean.
 */
class MovementKeysTest {

    @Test
    fun theSameConfirmationOfTheSameBarAlwaysYieldsTheSameKey() {
        // A retry is the same act, so it must produce the same key; the ledger's unique index then
        // answers `AlreadyPresent` instead of appending a second movement.
        assertEquals(
            MovementKeys.consumption("completion-1", "bar-1"),
            MovementKeys.consumption("completion-1", "bar-1"),
        )
        assertEquals(
            MovementKeys.offcut("completion-1", "bar-1"),
            MovementKeys.offcut("completion-1", "bar-1"),
        )
    }

    @Test
    fun twoBarsOfOneConfirmationGetDifferentKeys() {
        // One confirmation writes one movement per consumed bar. A completion-scoped key alone would
        // make the second bar's consumption look like a retry of the first and drop it.
        assertNotEquals(
            MovementKeys.consumption("completion-1", "bar-1"),
            MovementKeys.consumption("completion-1", "bar-2"),
        )
    }

    @Test
    fun consumptionAndOffcutNeverShareAKeyForTheSameBar() {
        assertNotEquals(
            MovementKeys.consumption("completion-1", "bar-1"),
            MovementKeys.offcut("completion-1", "bar-1"),
        )
    }

    @Test
    fun twoConfirmationsOfTwoTicketsNeverCollide() {
        assertNotEquals(
            MovementKeys.consumption("completion-1", "bar-1"),
            MovementKeys.consumption("completion-2", "bar-1"),
        )
    }

    @Test
    fun theKeyCarriesItsCompletionSoALedgerRowCanBeTracedBack() {
        // The keys are stored on `stock_movement.idempotencyKey`; a reader who finds one must be able
        // to see which confirmation wrote it without a join table.
        val key = MovementKeys.consumption("completion-1", "bar-1")

        assertTrue(key.contains("completion-1"))
        assertTrue(key.contains("bar-1"))
    }
}
