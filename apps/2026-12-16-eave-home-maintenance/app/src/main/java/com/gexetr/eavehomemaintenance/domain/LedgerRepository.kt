package com.gexetr.eavehomemaintenance.domain

import java.io.File

/**
 * Persistence boundary for the home-maintenance ledger.
 *
 * Declared in the domain layer so the UI depends on this contract rather than on a concrete file
 * store; the data layer supplies the on-disk implementation.
 */
interface LedgerRepository {
    /** Loads the ledger, returning an empty one when absent or unreadable. */
    fun load(): Ledger

    /** Atomically replaces the stored ledger with [ledger]. */
    fun save(ledger: Ledger)

    /**
     * Loads the latest ledger, applies [transform] and saves the result as one atomic
     * read-modify-write. Implementations should hold their write lock across the whole transform
     * so two concurrent edits cannot silently overwrite each other.
     */
    fun update(transform: (Ledger) -> Ledger): Ledger {
        val updated = transform(load())
        save(updated)
        return updated
    }

    /** Reads and decodes an arbitrary ledger JSON file; null when missing or corrupt. */
    fun loadFromFile(file: File): Ledger?

    /**
     * Returns the on-disk ledger file for external backup handoff (e.g. sharing the JSON file), or
     * null when nothing has been saved yet.
     */
    fun backupFile(): File?
}
