package com.gexetr.eavehomemaintenance.ui

import com.gexetr.eavehomemaintenance.data.ReminderScheduler
import com.gexetr.eavehomemaintenance.domain.Asset
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.ReminderInterval
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Deep-link resolution: a live asset opens, a deleted/missing one falls back to Home (null). */
class DeepLinkTest {

    private class FakeLedgerRepository(private val ledger: Ledger) : LedgerRepository {
        override fun load(): Ledger = ledger
        override fun save(ledger: Ledger) = Unit
        override fun loadFromFile(file: File): Ledger? = null
        override fun backupFile(): File? = null
    }

    private val ledger = Ledger(
        assets = listOf(
            Asset(
                id = "a1",
                homeId = "h",
                name = "Furnace",
                typeLabel = "HVAC",
                intervals = listOf(
                    ReminderInterval(
                        id = "i1",
                        assetId = "a1",
                        taskLabel = "Replace filter",
                        intervalMonths = 6,
                        lastDoneDate = "2026-01-10",
                    ),
                ),
            ),
        ),
    )

    @Test
    fun uiDeepLinkExtrasMatchSchedulerExtras() {
        assertEquals(ReminderScheduler.EXTRA_ASSET_ID, EXTRA_ASSET_ID)
        assertEquals(ReminderScheduler.EXTRA_REMINDER_ID, EXTRA_REMINDER_ID)
        assertEquals(ReminderScheduler.EXTRA_INTERVAL_ID, EXTRA_INTERVAL_ID)
    }

    @Test
    fun existingAssetIdResolvesToItself() = runBlocking {
        val id = resolveDeepLinkAsset(
            DeepLinkRequest(assetId = "a1", reminderId = "i1", intervalId = null),
            FakeLedgerRepository(ledger),
        )
        assertEquals("a1", id)
    }

    @Test
    fun deletedAssetFallsBackToNull() = runBlocking {
        val id = resolveDeepLinkAsset(
            DeepLinkRequest(assetId = "gone", reminderId = "i1", intervalId = null),
            FakeLedgerRepository(ledger),
        )
        assertNull(id)
    }

    @Test
    fun intervalIdResolvesOwningAssetWhenAssetExtraIsAbsent() = runBlocking {
        val id = resolveDeepLinkAsset(
            DeepLinkRequest(assetId = null, reminderId = null, intervalId = "i1"),
            FakeLedgerRepository(ledger),
        )
        assertEquals("a1", id)
    }

    @Test
    fun emptyLedgerAndNullRequestFallBackGracefully() = runBlocking {
        assertNull(resolveDeepLinkAsset(DeepLinkRequest("a1", null, null), FakeLedgerRepository(Ledger())))
        assertNull(resolveDeepLinkAsset(null, FakeLedgerRepository(ledger)))
        assertNull(resolveDeepLinkAsset(DeepLinkRequest(null, null, null), FakeLedgerRepository(ledger)))
    }
}
