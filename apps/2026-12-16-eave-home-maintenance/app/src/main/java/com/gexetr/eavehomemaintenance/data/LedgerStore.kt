package com.gexetr.eavehomemaintenance.data

import android.content.Context
import com.gexetr.eavehomemaintenance.domain.BackupCodec
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * File-backed ledger persistence in app-private storage (`filesDir/eave_ledger.json`).
 *
 * Reads are tolerant: a missing file yields an empty [Ledger]. If an existing file cannot be
 * decoded, it is quarantined beside the ledger as `eave_ledger.json.corrupt` before an empty
 * ledger is returned, so the next save cannot silently overwrite the only copy of the user's data.
 * Writes are atomic — the JSON is written to a sibling `.tmp` file in the same directory and then
 * moved over the target — so a crash mid-write cannot truncate the previous ledger. Every operation
 * is synchronized on one lock so concurrent writers cannot interleave.
 */
class LedgerStore(context: Context) : LedgerRepository {
    private val appContext = context.applicationContext
    private val ledgerFile = File(appContext.filesDir, LedgerStore.FILE_NAME)
    private val corruptFile = File(appContext.filesDir, LedgerStore.CORRUPT_FILE_NAME)
    private val lock = Any()

    /** Loads the ledger, returning an empty one when absent or unreadable. */
    override fun load(): Ledger = synchronized(lock) {
        if (!ledgerFile.isFile) return@synchronized Ledger()
        val decoded = loadInternal(ledgerFile)
        if (decoded != null) return@synchronized decoded
        quarantineCorruptFile()
        Ledger()
    }

    /** Atomically replaces the ledger file with the encoded JSON. */
    override fun save(ledger: Ledger) {
        synchronized(lock) {
            saveLocked(ledger)
        }
    }

    /**
     * Applies [transform] and writes the result while holding the same lock for the whole
     * read-modify-write, so two concurrent writers cannot lose one another's update.
     */
    override fun update(transform: (Ledger) -> Ledger): Ledger = synchronized(lock) {
        val current = if (ledgerFile.isFile) {
            loadInternal(ledgerFile) ?: run {
                quarantineCorruptFile()
                Ledger()
            }
        } else {
            Ledger()
        }
        val updated = transform(current)
        saveLocked(updated)
        updated
    }

    /** Reads and decodes an arbitrary ledger JSON file; null when missing or corrupt. */
    override fun loadFromFile(file: File): Ledger? {
        if (!file.isFile) return null
        return loadInternal(file)
    }

    /**
     * Returns the on-disk ledger file for external backup handoff (e.g. sharing the JSON file), or
     * null when nothing has been saved yet.
     */
    override fun backupFile(): File? = synchronized(lock) {
        if (ledgerFile.isFile) ledgerFile else null
    }

    private fun saveLocked(ledger: Ledger) {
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

    private fun quarantineCorruptFile() {
        runCatching {
            Files.move(
                ledgerFile.toPath(),
                corruptFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }.onFailure {
            // If the move fails, copy the bytes instead of discarding them; the next save will
            // still replace the original, so preservation matters more than atomicity here.
            runCatching { ledgerFile.copyTo(corruptFile, overwrite = true) }
        }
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
        const val CORRUPT_FILE_NAME: String = "eave_ledger.json.corrupt"
        private const val TEMP_FILE_NAME: String = "eave_ledger.json.tmp"
    }
}
