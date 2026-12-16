package com.gexetr.eavehomemaintenance.data

import android.content.Context
import com.gexetr.eavehomemaintenance.domain.BackupCodec
import com.gexetr.eavehomemaintenance.domain.Ledger
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * File-backed ledger persistence in app-private storage (`filesDir/eave_ledger.json`).
 *
 * Reads are tolerant: a missing or corrupt file yields an empty [Ledger] rather than throwing into
 * the UI. Writes are atomic — the JSON is written to a sibling `.tmp` file in the same directory
 * and then moved over the target — so a crash mid-write cannot truncate the previous ledger. Every
 * operation is synchronized on one lock so concurrent writers cannot interleave.
 */
class LedgerStore(context: Context) {
    private val appContext = context.applicationContext
    private val ledgerFile = File(appContext.filesDir, LedgerStore.FILE_NAME)
    private val lock = Any()

    /** Loads the ledger, returning an empty one when absent or unreadable. */
    fun load(): Ledger = synchronized(lock) {
        loadInternal(ledgerFile) ?: Ledger()
    }

    /** Atomically replaces the ledger file with the encoded JSON. */
    fun save(ledger: Ledger) {
        synchronized(lock) {
            val dir = ledgerFile.parentFile
            if (dir != null && !dir.exists()) dir.mkdirs()
            val tmp = File(appContext.filesDir, LedgerStore.TEMP_FILE_NAME)
            tmp.writeText(BackupCodec.encode(ledger), Charsets.UTF_8)
            try {
                Files.move(
                    tmp.toPath(),
                    ledgerFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: Exception) {
                Files.move(
                    tmp.toPath(),
                    ledgerFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }
        }
    }

    /** Reads and decodes an arbitrary ledger JSON file; null when missing or corrupt. */
    fun loadFromFile(file: File): Ledger? {
        if (!file.isFile) return null
        return loadInternal(file)
    }

    /**
     * Returns the on-disk ledger file for external backup handoff (e.g. sharing the JSON file), or
     * null when nothing has been saved yet.
     */
    fun backupFile(): File? = synchronized(lock) {
        if (ledgerFile.isFile) ledgerFile else null
    }

    private fun loadInternal(file: File): Ledger? {
        if (!file.isFile) return null
        val text = try {
            file.readText(Charsets.UTF_8)
        } catch (_: Throwable) {
            return null
        }
        return BackupCodec.decode(text)
    }

    companion object {
        const val FILE_NAME: String = "eave_ledger.json"
        private const val TEMP_FILE_NAME: String = "eave_ledger.json.tmp"
    }
}
