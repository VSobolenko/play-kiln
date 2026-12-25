package com.gexetr.eavehomemaintenance.domain

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A data-safety condition the ledger store recovered from instead of silently resetting.
 *
 * - [CorruptQuarantined]: the ledger file could not be decoded; its bytes were preserved under a
 *   timestamped quarantine filename and the app is running on an empty ledger until the user
 *   restores the preserved copy or starts fresh.
 * - [FutureSchemaVersion]: the ledger was written by a newer app version. The file is left
 *   untouched (and writes are refused) until the user explicitly starts fresh, which preserves a
 *   renamed copy of the future file.
 */
sealed interface StoreRecovery {
    data class CorruptQuarantined(val quarantineFileName: String) : StoreRecovery

    data class FutureSchemaVersion(
        val version: Int,
        val preservedFileName: String,
    ) : StoreRecovery
}

/** Thrown when a write would overwrite a ledger written by a newer schema version. */
class LedgerWriteBlockedException(val recovery: StoreRecovery.FutureSchemaVersion) :
    IllegalStateException("Ledger schema version ${recovery.version} is newer than supported")

/**
 * Persistence boundary for the home-maintenance ledger.
 *
 * Declared in the domain layer so the UI depends on this contract rather than on a concrete file
 * store; the data layer supplies the on-disk implementation.
 */
interface LedgerRepository {
    /** Loads the ledger, returning an empty one when absent or when recovery is active. */
    fun load(): Ledger

    /** Atomically replaces the stored ledger with [ledger]. */
    fun save(ledger: Ledger)

    /**
     * Loads the latest ledger, applies [transform] and saves the result as one atomic
     * read-modify-write. Implementations hold their write lock across the whole transform so two
     * concurrent edits cannot silently overwrite each other. This is also the path import/restore
     * should use so a ledger replacement is one atomic step.
     */
    fun update(transform: (Ledger) -> Ledger): Ledger {
        val updated = transform(load())
        save(updated)
        return updated
    }

    /** Reads and decodes an arbitrary ledger JSON file; null when missing, corrupt or future. */
    fun loadFromFile(file: File): Ledger?

    /**
     * Returns the on-disk ledger file for external backup handoff (e.g. sharing the JSON file), or
     * null when nothing has been saved yet.
     */
    fun backupFile(): File?

    /**
     * Observable data-safety recovery state. Null when no recovery is active; a non-null value is
     * persisted across process restarts until the user explicitly resolves it through
     * [restoreFromQuarantine] or [startFresh].
     */
    val recovery: StateFlow<StoreRecovery?>
        get() = MutableStateFlow(null)

    /** Explicit accessor for the same stream as [recovery]. */
    fun observeRecovery(): StateFlow<StoreRecovery?> = recovery

    /**
     * Restores the preserved quarantined ledger after validating it, clearing recovery state.
     * Returns false when no restorable corrupt-quarantine copy exists or it is still invalid.
     */
    fun restoreFromQuarantine(): Boolean = false

    /**
     * Explicitly resolves recovery by starting with an empty ledger. A future-schema file is
     * preserved under a renamed file, never deleted; a quarantined copy remains preserved until
     * [clearAll].
     */
    fun startFresh(): Boolean = false

    /** Alias for [startFresh] used by recovery banners ("dismiss and continue"). */
    fun dismissRecovery(): Boolean = startFresh()

    /** Deletes every local ledger file, including quarantine/future copies and recovery state. */
    fun clearAll() {
        save(Ledger())
    }
}
