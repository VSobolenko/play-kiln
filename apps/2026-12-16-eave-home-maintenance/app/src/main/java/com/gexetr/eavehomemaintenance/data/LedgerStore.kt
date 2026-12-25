package com.gexetr.eavehomemaintenance.data

import android.content.Context
import com.gexetr.eavehomemaintenance.domain.BackupCodec
import com.gexetr.eavehomemaintenance.domain.DecodeResult
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.LedgerWriteBlockedException
import com.gexetr.eavehomemaintenance.domain.StoreRecovery
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * File-backed ledger persistence in app-private storage (`filesDir/eave_ledger.json`).
 *
 * Reads are tolerant and never silently destroy data:
 * - a missing file yields an empty [Ledger];
 * - a corrupt/unreadable file is **quarantined** under a unique timestamped name
 *   (`eave_ledger.json.corrupt_<millis>`), its bytes preserved, and a
 *   [StoreRecovery.CorruptQuarantined] signal is persisted in `eave_ledger.recovery.json`;
 * - a file written by a newer schema version is **never moved or overwritten**; it stays in place,
 *   a [StoreRecovery.FutureSchemaVersion] signal is exposed/persisted, and [save]/[update] throw
 *   [LedgerWriteBlockedException] until the user explicitly calls [startFresh] (which preserves
 *   the future file under a renamed copy) or [clearAll].
 *
 * Recovery state survives process death until explicitly resolved via [restoreFromQuarantine],
 * [startFresh], [dismissRecovery] or [clearAll].
 *
 * Writes are atomic — JSON is written to a sibling `.tmp` file in the same directory and then
 * moved over the target (ATOMIC_MOVE where supported, REPLACE_EXISTING fallback) — so a crash
 * mid-write cannot truncate the previous ledger. Every operation (including recovery resolution
 * and [clearAll]) synchronizes on one lock so concurrent writers cannot interleave or lose an
 * update.
 *
 * The primary constructor takes the directory so the store is pure-JVM unit-testable; the
 * secondary constructor binds it to `context.filesDir`.
 */
class LedgerStore(private val directory: File) : LedgerRepository {

    constructor(context: Context) : this(context.applicationContext.filesDir)

    private val ledgerFile = File(directory, FILE_NAME)
    private val tempFile = File(directory, TEMP_FILE_NAME)
    private val recoveryFile = File(directory, RECOVERY_FILE_NAME)
    private val legacyCorruptFile = File(directory, CORRUPT_FILE_NAME)
    private val lock = Any()

    private val mutableRecovery = MutableStateFlow(readPersistedRecovery())
    override val recovery: StateFlow<StoreRecovery?> = mutableRecovery.asStateFlow()

    /** Loads the ledger, returning an empty one when absent or when recovery is active. */
    override fun load(): Ledger = synchronized(lock) { loadLocked() }

    /** Atomically replaces the ledger file with the encoded JSON. */
    override fun save(ledger: Ledger) {
        synchronized(lock) { saveLocked(ledger) }
    }

    /**
     * Applies [transform] and writes the result while holding the same lock for the whole
     * read-modify-write. Refuses to write over a future-schema ledger.
     */
    override fun update(transform: (Ledger) -> Ledger): Ledger = synchronized(lock) {
        val current = loadLocked()
        val activeFuture = mutableRecovery.value as? StoreRecovery.FutureSchemaVersion
        if (activeFuture != null) throw LedgerWriteBlockedException(activeFuture)
        val updated = transform(current)
        saveLocked(updated)
        updated
    }

    /** Reads and decodes an arbitrary ledger JSON file; null when missing/corrupt/future. */
    override fun loadFromFile(file: File): Ledger? {
        if (!file.isFile) return null
        return BackupCodec.decode(runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty())
    }

    /**
     * Returns the on-disk ledger file for external backup handoff (e.g. sharing the JSON file), or
     * null when nothing has been saved yet or a future-schema ledger is blocking writes.
     */
    override fun backupFile(): File? = synchronized(lock) {
        if (mutableRecovery.value is StoreRecovery.FutureSchemaVersion) return@synchronized null
        if (ledgerFile.isFile) ledgerFile else null
    }

    override fun restoreFromQuarantine(): Boolean = synchronized(lock) {
        val active = mutableRecovery.value ?: readPersistedRecovery()
        val corrupt = active as? StoreRecovery.CorruptQuarantined ?: return@synchronized false
        val quarantine = safeChildFile(corrupt.quarantineFileName) ?: return@synchronized false
        if (!quarantine.isFile) return@synchronized false
        if (decodeFile(quarantine) !is DecodeResult.Success) return@synchronized false
        val bytes = runCatching { quarantine.readBytes() }.getOrNull() ?: return@synchronized false
        if (ledgerFile.isFile) {
            // Keep the ledger that was about to be replaced rather than discarding it.
            val backup = uniqueFile("$FILE_NAME.before_restore_${System.currentTimeMillis()}")
            val moved = runCatching {
                Files.move(ledgerFile.toPath(), backup.toPath())
                true
            }.getOrDefault(false)
            if (!moved) {
                runCatching { ledgerFile.copyTo(backup, overwrite = true) }
            }
        }
        val restored = runCatching { atomicWriteBytesLocked(ledgerFile, bytes) }.isSuccess
        if (!restored) return@synchronized false
        runCatching { quarantine.delete() }
        clearRecoveryLocked()
        true
    }

    override fun startFresh(): Boolean = synchronized(lock) {
        val active = mutableRecovery.value ?: readPersistedRecovery()
        if (active is StoreRecovery.FutureSchemaVersion) {
            if (!preserveFutureFileLocked(active)) return@synchronized false
        } else {
            runCatching { if (ledgerFile.exists()) ledgerFile.delete() }
        }
        runCatching { if (tempFile.exists()) tempFile.delete() }
        clearRecoveryLocked()
        true
    }

    override fun dismissRecovery(): Boolean = synchronized(lock) {
        val active = mutableRecovery.value ?: readPersistedRecovery()
        if (active is StoreRecovery.FutureSchemaVersion) {
            if (!preserveFutureFileLocked(active)) return@synchronized false
        }
        clearRecoveryLocked()
        true
    }

    override fun clearAll() {
        synchronized(lock) {
            val files = directory.listFiles().orEmpty()
            for (file in files) {
                if (!file.isFile) continue
                if (file.name == recoveryFile.name ||
                    file.name == legacyCorruptFile.name ||
                    file.name == FILE_NAME ||
                    file.name == TEMP_FILE_NAME ||
                    file.name.startsWith("$FILE_NAME.")
                ) {
                    runCatching { file.delete() }
                }
            }
            mutableRecovery.value = null
        }
    }

    private fun loadLocked(): Ledger {
        if (!ledgerFile.isFile) return Ledger()
        return when (val result = decodeFile(ledgerFile)) {
            is DecodeResult.Success -> result.ledger
            is DecodeResult.FutureVersion -> {
                setRecoveryLocked(
                    StoreRecovery.FutureSchemaVersion(result.version, preservedFileName = ledgerFile.name),
                )
                Ledger()
            }
            is DecodeResult.Invalid -> {
                quarantineCorruptFile()
                Ledger()
            }
        }
    }

    private fun saveLocked(ledger: Ledger) {
        ensureDirectory()
        val active = mutableRecovery.value ?: readPersistedRecovery()?.also { mutableRecovery.value = it }
        if (active is StoreRecovery.FutureSchemaVersion) {
            throw LedgerWriteBlockedException(active)
        }
        if (active == null && ledgerFile.isFile) {
            when (val existing = decodeFile(ledgerFile)) {
                is DecodeResult.FutureVersion -> {
                    val future = StoreRecovery.FutureSchemaVersion(
                        version = existing.version,
                        preservedFileName = ledgerFile.name,
                    )
                    setRecoveryLocked(future)
                    throw LedgerWriteBlockedException(future)
                }
                is DecodeResult.Invalid -> quarantineCorruptFile()
                is DecodeResult.Success -> Unit
            }
        }
        atomicWriteBytesLocked(ledgerFile, BackupCodec.encode(ledger).toByteArray(Charsets.UTF_8))
    }

    private fun atomicWriteBytesLocked(target: File, bytes: ByteArray) {
        ensureDirectory()
        tempFile.writeBytes(bytes)
        try {
            Files.move(
                tempFile.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: Exception) {
            Files.move(
                tempFile.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }

    private fun quarantineCorruptFile() {
        val quarantine = uniqueFile("$FILE_NAME.corrupt_${System.currentTimeMillis()}")
        val moved = runCatching {
            Files.move(ledgerFile.toPath(), quarantine.toPath())
            true
        }.getOrDefault(false)
        if (!moved) {
            val copied = runCatching {
                ledgerFile.copyTo(quarantine, overwrite = true)
                ledgerFile.delete()
                true
            }.getOrDefault(false)
            if (!copied) {
                // Last resort: keep the corrupt file in place and keep the recovery signal active so
                // a later save cannot silently replace it without the user seeing the state.
                setRecoveryLocked(StoreRecovery.CorruptQuarantined(ledgerFile.name))
                return
            }
        }
        setRecoveryLocked(StoreRecovery.CorruptQuarantined(quarantine.name))
    }

    private fun preserveFutureFileLocked(active: StoreRecovery.FutureSchemaVersion): Boolean {
        if (!ledgerFile.isFile) return true
        val preserved = uniqueFile("$FILE_NAME.future_v${active.version}_${System.currentTimeMillis()}")
        val moved = runCatching {
            Files.move(ledgerFile.toPath(), preserved.toPath())
            true
        }.getOrDefault(false)
        if (moved) return true
        val copied = runCatching {
            ledgerFile.copyTo(preserved, overwrite = true)
            true
        }.getOrDefault(false)
        if (!copied) return false
        return runCatching { ledgerFile.delete() }.getOrDefault(true)
    }

    private fun setRecoveryLocked(recovery: StoreRecovery) {
        mutableRecovery.value = recovery
        runCatching {
            ensureDirectory()
            recoveryFile.writeText(RecoveryJson.encodeToString(RecoveryRecord.serializer(), recovery.toRecord()), Charsets.UTF_8)
        }
    }

    private fun clearRecoveryLocked() {
        mutableRecovery.value = null
        runCatching { if (recoveryFile.exists()) recoveryFile.delete() }
    }

    private fun readPersistedRecovery(): StoreRecovery? {
        if (!recoveryFile.isFile) return null
        return try {
            val record = RecoveryJson.decodeFromString(RecoveryRecord.serializer(), recoveryFile.readText(Charsets.UTF_8))
            when (record.kind) {
                KIND_CORRUPT -> record.fileName.takeIf { it.isNotBlank() }?.let {
                    StoreRecovery.CorruptQuarantined(it)
                }
                KIND_FUTURE -> {
                    val version = record.version ?: return null
                    val fileName = record.fileName.takeIf { it.isNotBlank() } ?: FILE_NAME
                    StoreRecovery.FutureSchemaVersion(version = version, preservedFileName = fileName)
                }
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeFile(file: File): DecodeResult {
        val text = try {
            file.readText(Charsets.UTF_8)
        } catch (_: Throwable) {
            return DecodeResult.Invalid(
                reason = com.gexetr.eavehomemaintenance.domain.DecodeFailure.MALFORMED_JSON,
            )
        }
        return BackupCodec.decodeResult(text)
    }

    private fun ensureDirectory() {
        if (!directory.exists()) directory.mkdirs()
    }

    private fun uniqueFile(baseName: String): File {
        var candidate = File(directory, baseName)
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(directory, "${baseName}_$suffix")
            suffix += 1
        }
        return candidate
    }

    private fun safeChildFile(name: String): File? {
        if (name.isBlank() || name.contains('/') || name.contains('\\') || name.contains("..")) return null
        if (name != FILE_NAME && !name.startsWith("$FILE_NAME.")) return null
        val dir = directory.canonicalFile
        val candidate = File(dir, name)
        return if (candidate.canonicalFile.parentFile == dir) candidate else null
    }

    private fun StoreRecovery.toRecord(): RecoveryRecord = when (this) {
        is StoreRecovery.CorruptQuarantined -> RecoveryRecord(KIND_CORRUPT, quarantineFileName, null)
        is StoreRecovery.FutureSchemaVersion -> RecoveryRecord(KIND_FUTURE, preservedFileName, version)
    }

    @Serializable
    private data class RecoveryRecord(
        val kind: String,
        val fileName: String,
        val version: Int? = null,
    )

    companion object {
        const val FILE_NAME: String = "eave_ledger.json"
        const val CORRUPT_FILE_NAME: String = "eave_ledger.json.corrupt"
        const val RECOVERY_FILE_NAME: String = "eave_ledger.recovery.json"
        private const val TEMP_FILE_NAME: String = "eave_ledger.json.tmp"
        private const val KIND_CORRUPT: String = "CORRUPT_QUARANTINED"
        private const val KIND_FUTURE: String = "FUTURE_SCHEMA_VERSION"
        private val RecoveryJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
