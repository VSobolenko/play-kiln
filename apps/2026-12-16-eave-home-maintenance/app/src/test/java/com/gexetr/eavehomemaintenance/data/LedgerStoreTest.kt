package com.gexetr.eavehomemaintenance.data

import com.gexetr.eavehomemaintenance.domain.BackupCodec
import com.gexetr.eavehomemaintenance.domain.Home
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerWriteBlockedException
import com.gexetr.eavehomemaintenance.domain.StoreRecovery
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class LedgerStoreTest {

    private lateinit var dir: File

    @Before
    fun setUp() {
        val root = File("build/test-scratch").apply { mkdirs() }
        dir = File(root, "ledger-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun sample() = Ledger(
        homes = listOf(Home("h1", "Maple St", "1 Maple", 100L)),
    )

    @Test
    fun saveThenLoadRoundTripsAndLeavesNoTempFile() {
        val store = LedgerStore(dir)
        store.save(sample())

        assertEquals(sample(), store.load())
        assertTrue(File(dir, LedgerStore.FILE_NAME).isFile)
        assertFalse(File(dir, "${LedgerStore.FILE_NAME}.tmp").exists())
        assertNull(store.recovery.value)
    }

    @Test
    fun corruptFileIsQuarantinedPreservedAndRecoveryPersistsAcrossInstances() {
        val ledgerFile = File(dir, LedgerStore.FILE_NAME)
        ledgerFile.writeText("{not valid json", Charsets.UTF_8)

        val store = LedgerStore(dir)
        assertEquals(Ledger(), store.load())

        val recovery = store.recovery.value
        assertTrue(recovery is StoreRecovery.CorruptQuarantined)
        val quarantineName = (recovery as StoreRecovery.CorruptQuarantined).quarantineFileName
        assertTrue(quarantineName.startsWith("${LedgerStore.FILE_NAME}.corrupt_"))
        val quarantine = File(dir, quarantineName)
        assertTrue("corrupt bytes must be preserved", quarantine.isFile)
        assertEquals("{not valid json", quarantine.readText(Charsets.UTF_8))
        assertFalse("quarantined file is not left in the active ledger path", ledgerFile.exists())

        // New process/store instance sees the persisted recovery state, not a silent reset.
        val reopened = LedgerStore(dir)
        assertTrue(reopened.recovery.value is StoreRecovery.CorruptQuarantined)
        assertEquals(Ledger(), reopened.load())

        // Dismiss keeps the preserved quarantine copy and clears only the recovery signal.
        assertTrue(reopened.dismissRecovery())
        assertNull(reopened.recovery.value)
        assertTrue(quarantine.isFile)
        assertNull(LedgerStore(dir).recovery.value)
    }

    @Test
    fun restoreFromQuarantineRestoresValidPreservedLedger() {
        val quarantine = File(dir, "${LedgerStore.FILE_NAME}.corrupt_1")
        quarantine.writeText(BackupCodec.encode(sample()), Charsets.UTF_8)
        val recoveryJson = """{"kind":"CORRUPT_QUARANTINED","fileName":"${quarantine.name}"}"""
        File(dir, LedgerStore.RECOVERY_FILE_NAME).writeText(recoveryJson, Charsets.UTF_8)

        val store = LedgerStore(dir)
        assertTrue(store.recovery.value is StoreRecovery.CorruptQuarantined)

        assertTrue(store.restoreFromQuarantine())
        assertEquals(sample(), store.load())
        assertNull(store.recovery.value)
        assertFalse(quarantine.exists())
        assertNull(LedgerStore(dir).recovery.value)
    }

    @Test
    fun restoreFromQuarantineRefusesInvalidQuarantineCopy() {
        val ledgerFile = File(dir, LedgerStore.FILE_NAME)
        ledgerFile.writeText("garbage", Charsets.UTF_8)
        val store = LedgerStore(dir)
        store.load()
        val recovery = store.recovery.value as StoreRecovery.CorruptQuarantined
        assertFalse(File(dir, recovery.quarantineFileName).let { it.readText() == BackupCodec.encode(sample()) })
        assertFalse(store.restoreFromQuarantine())
        assertEquals(Ledger(), store.load())
    }

    @Test
    fun futureSchemaFileIsNeverOverwrittenAndWritesAreBlocked() {
        val futureText = """{"schemaVersion":99,"homes":[{"id":"h","label":"Future"}]}"""
        val ledgerFile = File(dir, LedgerStore.FILE_NAME)
        ledgerFile.writeText(futureText, Charsets.UTF_8)

        val store = LedgerStore(dir)
        assertEquals(Ledger(), store.load())
        val recovery = store.recovery.value
        assertTrue(recovery is StoreRecovery.FutureSchemaVersion)
        assertEquals(99, (recovery as StoreRecovery.FutureSchemaVersion).version)
        assertEquals("future file stays untouched", futureText, ledgerFile.readText(Charsets.UTF_8))

        try {
            store.save(sample())
            fail("save over a future-schema file must throw")
        } catch (expected: LedgerWriteBlockedException) {
            assertEquals(99, expected.recovery.version)
        }
        try {
            store.update { it.copy(homes = it.homes + Home("h2", "Blocked")) }
            fail("update over a future-schema file must throw")
        } catch (expected: LedgerWriteBlockedException) {
            assertEquals(99, expected.recovery.version)
        }
        assertEquals(futureText, ledgerFile.readText(Charsets.UTF_8))

        // startFresh preserves the future bytes under a renamed copy and unblocks writes.
        assertTrue(store.startFresh())
        assertNull(store.recovery.value)
        val preserved = dir.listFiles().orEmpty().filter {
            it.name.startsWith("${LedgerStore.FILE_NAME}.future_v99_")
        }
        assertEquals(1, preserved.size)
        assertEquals(futureText, preserved.single().readText(Charsets.UTF_8))
        store.save(sample())
        assertEquals(sample(), store.load())
    }

    @Test
    fun clearAllDeletesLedgerQuarantineAndRecoveryFiles() {
        val store = LedgerStore(dir)
        store.save(sample())
        File(dir, LedgerStore.FILE_NAME).writeText("corrupt", Charsets.UTF_8)
        store.load()
        assertNotNull(store.recovery.value)

        store.clearAll()
        assertNull(store.recovery.value)
        assertEquals(Ledger(), store.load())
        assertNull(LedgerStore(dir).recovery.value)
        assertTrue(
            dir.listFiles().orEmpty().none { file ->
                file.name == LedgerStore.FILE_NAME ||
                    file.name == LedgerStore.RECOVERY_FILE_NAME ||
                    file.name.startsWith("${LedgerStore.FILE_NAME}.")
            },
        )
    }

    @Test
    fun concurrentUpdatesDoNotLoseWrites() {
        val store = LedgerStore(dir)
        store.save(Ledger())
        val threads = 8
        val perThread = 10
        val pool = Executors.newFixedThreadPool(threads)
        val start = CountDownLatch(1)
        val done = CountDownLatch(threads * perThread)
        val errors = java.util.Collections.synchronizedList(mutableListOf<Throwable>())
        repeat(threads) { worker ->
            repeat(perThread) { index ->
                pool.execute {
                    try {
                        start.await()
                        val id = "w$worker-$index"
                        store.update { current ->
                            current.copy(homes = current.homes + Home(id, id))
                        }
                    } catch (t: Throwable) {
                        errors += t
                    } finally {
                        done.countDown()
                    }
                }
            }
        }
        start.countDown()
        assertTrue(done.await(20, TimeUnit.SECONDS))
        pool.shutdownNow()
        assertTrue("unexpected update errors: $errors", errors.isEmpty())
        val homes = store.load().homes
        assertEquals(threads * perThread, homes.size)
        assertEquals(homes.size, homes.map { it.id }.toSet().size)
    }

    @Test
    fun recoveryStateIsObservableThroughRepositoryAlias() {
        val store = LedgerStore(dir)
        assertEquals(store.recovery, store.observeRecovery())
        File(dir, LedgerStore.FILE_NAME).writeText("bad", Charsets.UTF_8)
        store.load()
        assertTrue(store.observeRecovery().value is StoreRecovery.CorruptQuarantined)
    }
}
