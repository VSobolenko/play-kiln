package com.gexetr.eavehomemaintenance.data

import com.gexetr.capability.billing.BillingCatalog
import com.gexetr.capability.billing.BillingController
import com.gexetr.capability.billing.Entitlements
import com.gexetr.capability.billing.ProductId
import com.gexetr.capability.billing.PurchaseIntent
import com.gexetr.capability.billing.PurchaseResolution
import com.gexetr.capability.billing.Wallet
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.capability.core.PlayKilnResult
import com.gexetr.eavehomemaintenance.domain.BillingService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingRepositoryTest {

    private val unlockKey = BillingService.UNLOCK_PRODUCT_KEY
    private val owned = Entitlements(owned = setOf(unlockKey))

    private class FakeController(seed: Entitlements) : BillingController {
        private val mutableAvailability = MutableStateFlow(CapabilityAvailability.UNINITIALIZED)
        override val availability: StateFlow<CapabilityAvailability> = mutableAvailability.asStateFlow()

        private val mutableEntitlements = MutableStateFlow(seed)
        override val entitlements: StateFlow<Entitlements> = mutableEntitlements.asStateFlow()

        override val wallet: StateFlow<Wallet> = MutableStateFlow(Wallet.EMPTY)

        val connectResults = ArrayDeque<PlayKilnResult<Unit>>()
        val restoreResults = ArrayDeque<PlayKilnResult<Entitlements>>()
        val purchaseResults = ArrayDeque<PlayKilnResult<Entitlements>>()
        var connectCalls = 0
        var restoreCalls = 0
        var shutdownCalls = 0
        var price: String? = "9,99 ₽"

        fun setAvailability(value: CapabilityAvailability) {
            mutableAvailability.value = value
        }

        fun setEntitlements(value: Entitlements) {
            mutableEntitlements.value = value
        }

        override suspend fun connect(catalog: BillingCatalog): PlayKilnResult<Unit> {
            connectCalls += 1
            val result = connectResults.removeFirstOrNull() ?: PlayKilnResult.Success(Unit)
            mutableAvailability.value = if (result is PlayKilnResult.Success) {
                CapabilityAvailability.READY
            } else {
                CapabilityAvailability.FAILED
            }
            return result
        }

        override suspend fun restore(): PlayKilnResult<Entitlements> {
            restoreCalls += 1
            val result = restoreResults.removeFirstOrNull()
            return when (result) {
                null -> PlayKilnResult.Success(mutableEntitlements.value)
                is PlayKilnResult.Success -> {
                    mutableEntitlements.value = result.value
                    result
                }
                is PlayKilnResult.Failure -> result
            }
        }

        override suspend fun formattedPrice(product: ProductId): String? = price

        override suspend fun purchase(product: ProductId): PlayKilnResult<Entitlements> {
            val result = purchaseResults.removeFirstOrNull()
                ?: PlayKilnResult.Success(mutableEntitlements.value)
            if (result is PlayKilnResult.Success) mutableEntitlements.value = result.value
            return result
        }

        override suspend fun purchase(
            product: ProductId,
            intent: PurchaseIntent,
        ): PlayKilnResult<PurchaseResolution> =
            PlayKilnResult.Failure(PlayKilnResult.Reason.NOT_CONFIGURED)

        override suspend fun acknowledgePendingPurchases(): PlayKilnResult<Unit> =
            PlayKilnResult.Success(Unit)

        override suspend fun spend(unit: String, amount: Long): PlayKilnResult<Wallet> =
            PlayKilnResult.Failure(PlayKilnResult.Reason.NOT_AVAILABLE)

        override fun shutdown() {
            shutdownCalls += 1
            mutableAvailability.value = CapabilityAvailability.UNINITIALIZED
        }
    }

    @Test
    fun failedConnectKeepsLocalOwnedEntitlementAndRetryConnectsWithoutRestart() = runBlocking {
        val controller = FakeController(owned)
        controller.connectResults += PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK)
        controller.connectResults += PlayKilnResult.Success(Unit)
        val repository = BillingRepository(controller)

        repository.initialize()
        assertEquals(1, controller.connectCalls)
        assertEquals(CapabilityAvailability.FAILED, repository.availability.value)
        assertTrue("offline launch keeps cached ownership", repository.isUnlocked.value)
        assertNull("no price is invented while disconnected", repository.priceLabel.value)

        // The same process retries successfully: FAILED is transient, not sticky.
        repository.retry()
        assertEquals(2, controller.connectCalls)
        assertEquals(CapabilityAvailability.READY, repository.availability.value)
        assertTrue(repository.isUnlocked.value)
        assertEquals("9,99 ₽", repository.priceLabel.value)

        // Recovery after Play outage also works through refresh()/restore().
        controller.setAvailability(CapabilityAvailability.FAILED)
        repository.restore()
        assertTrue(controller.connectCalls >= 2)
        assertEquals(CapabilityAvailability.READY, repository.availability.value)

        repository.shutdown()
        assertEquals(1, controller.shutdownCalls)
    }

    @Test
    fun failedAuthoritativeQueryPreservesOwnedButSuccessfulNotOwnedClearsIt() = runBlocking {
        val controller = FakeController(owned)
        val repository = BillingRepository(controller)
        repository.initialize()
        assertTrue(repository.isUnlocked.value)

        controller.restoreResults += PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK)
        val failed = repository.refresh()
        assertTrue(failed is PlayKilnResult.Failure)
        assertTrue("a failed query is not evidence of not owning", repository.isUnlocked.value)

        controller.restoreResults += PlayKilnResult.Success(Entitlements.EMPTY)
        val reconciled = repository.refresh()
        assertTrue(reconciled is PlayKilnResult.Success)
        assertFalse((reconciled as PlayKilnResult.Success).value.owns(unlockKey))
        withTimeout(2_000) { repository.isUnlocked.first { unlocked -> !unlocked } }
        assertFalse(repository.isUnlocked.value)
    }

    @Test
    fun refreshRetriesConnectionWhenNotConnectedAndFailureLeavesOwnershipIntact() = runBlocking {
        val controller = FakeController(owned)
        val repository = BillingRepository(controller)

        // refresh() on an uninitialized client triggers a connect attempt first.
        controller.connectResults += PlayKilnResult.Success(Unit)
        controller.restoreResults += PlayKilnResult.Success(owned)
        val first = repository.refresh()
        assertTrue(first is PlayKilnResult.Success)
        assertEquals(1, controller.connectCalls)
        assertTrue(repository.isUnlocked.value)

        // Offline retry: connect and restore both fail; local ownership stays.
        val offline = FakeController(owned)
        val offlineRepo = BillingRepository(offline)
        offline.connectResults += PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK)
        offline.restoreResults += PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK)
        val failed = offlineRepo.refresh()
        assertTrue(failed is PlayKilnResult.Failure)
        assertEquals(CapabilityAvailability.FAILED, offlineRepo.availability.value)
        assertTrue(offlineRepo.isUnlocked.value)
        assertEquals(1, offline.connectCalls)
    }

    @Test
    fun failedPurchaseNeverUnlocksAndPendingNeverGrants() = runBlocking {
        val controller = FakeController(Entitlements.EMPTY)
        controller.purchaseResults += PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK)
        controller.purchaseResults += PlayKilnResult.Success(Entitlements.EMPTY)
        val repository = BillingRepository(controller)
        repository.initialize()

        val failed = repository.purchaseUnlock()
        assertTrue(failed is PlayKilnResult.Failure)
        assertFalse(repository.isUnlocked.value)

        val pending = repository.purchaseUnlock()
        assertTrue(pending is PlayKilnResult.Success)
        assertFalse("PENDING/empty entitlements must not unlock", repository.isUnlocked.value)
        assertTrue("PENDING must be surfaced truthfully", repository.pendingUnlock.value)

        controller.purchaseResults += PlayKilnResult.Success(owned)
        val completed = repository.purchaseUnlock()
        assertTrue(completed is PlayKilnResult.Success)
        assertFalse("owned purchase clears pending", repository.pendingUnlock.value)
        withTimeout(2_000) { repository.isUnlocked.first { it } }
        assertTrue(repository.isUnlocked.value)
    }
}
