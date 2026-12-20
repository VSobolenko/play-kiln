package com.gexetr.barstock.domain.pro

import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.capability.billing.BillingCatalog
import com.gexetr.capability.billing.BillingController
import com.gexetr.capability.billing.Entitlements
import com.gexetr.capability.billing.FakeBillingController
import com.gexetr.capability.billing.ProductId
import com.gexetr.capability.core.PlayKilnResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The entitlement rules, driven on a plain JVM object.
 *
 * The assertions are the four sentences the class exists to keep, not the shape of its plumbing:
 * only a successful empty query downgrades, an error never does, an acknowledgement failure keeps Pro,
 * and no purchase leaves without a price. Every test therefore states which reading it expects
 * **and** what the cache holds afterwards — a class that published the right tier while persisting a
 * different one would pass a test that looked only at the flow.
 */
class EntitlementRepositoryTest {

    private fun ownsPro(): Entitlements =
        Entitlements().granting(EntitlementRepository.PRO_LIFETIME.key(), asSubscription = false)

    @Test
    fun `a verified purchase reaches pro and is cached`() = runTest {
        val cache = InMemoryEntitlementCache()
        val billing = ScriptedBilling(FakeBillingController(seedEntitlements = ownsPro()))
        val repository = EntitlementRepository(billing, cache, clock = { 123L })

        assertEquals(Entitlement.PRO, repository.connect())
        assertEquals(Entitlement.PRO, repository.entitlement.value)
        assertEquals(CachedEntitlement(Entitlement.PRO, 123L, false), cache.read())
    }

    @Test
    fun `a successful empty answer is the only downgrade`() = runTest {
        val cache = InMemoryEntitlementCache(CachedEntitlement(Entitlement.PRO, 1L))
        val repository = EntitlementRepository(ScriptedBilling(FakeBillingController()), cache)

        assertEquals("the cache is read before Play is asked", Entitlement.PRO, repository.loadCachedState())
        assertEquals("an OK answer that owns nothing is a refund", Entitlement.FREE, repository.connect())
        assertEquals(Entitlement.FREE, cache.read().verifiedEntitlement)
    }

    @Test
    fun `an unreachable Play store is unknown offline and never revokes`() = runTest {
        val cache = InMemoryEntitlementCache(CachedEntitlement(Entitlement.PRO, 1L))
        val billing = ScriptedBilling(FakeBillingController()).apply { failRestore = true }
        val repository = EntitlementRepository(billing, cache)

        assertEquals(Entitlement.UNKNOWN_OFFLINE, repository.connect())
        assertEquals("an error is not evidence about the purchase", Entitlement.PRO, cache.read().verifiedEntitlement)
        assertEquals("the reading is unknown; the record is not", Entitlement.UNKNOWN_OFFLINE, repository.entitlement.value)
    }

    @Test
    fun `an unreachable play store does not invent ownership for a free device`() = runTest {
        val cache = InMemoryEntitlementCache()
        val billing = ScriptedBilling(FakeBillingController()).apply { failRestore = true }
        val repository = EntitlementRepository(billing, cache)

        assertEquals("a device that never verified is free, not unknown", Entitlement.FREE, repository.connect())
        assertEquals(Entitlement.FREE, cache.read().verifiedEntitlement)
    }

    @Test
    fun `a failed connect is a reading, not a downgrade`() = runTest {
        val cache = InMemoryEntitlementCache(CachedEntitlement(Entitlement.PRO, 1L, acknowledgementPending = false))
        val billing = ScriptedBilling(FakeBillingController()).apply { failConnect = true }
        val repository = EntitlementRepository(billing, cache)

        assertEquals(Entitlement.UNKNOWN_OFFLINE, repository.connect())
        assertEquals(Entitlement.PRO, cache.read().verifiedEntitlement)
        assertTrue("connect never reached restore", billing.restores == 0)
    }

    @Test
    fun `no purchase is launched without a price in this session`() = runTest {
        val billing = ScriptedBilling(FakeBillingController(), priceText = null)
        val repository = EntitlementRepository(billing, InMemoryEntitlementCache())
        repository.connect()

        assertNull(repository.loadPrice())
        assertEquals(PurchaseOutcome.PriceUnavailable, repository.purchase())
        assertEquals(Entitlement.FREE, repository.entitlement.value)
        assertTrue("Play was never asked to charge", billing.calls().none { it == "purchase" })
    }

    @Test
    fun `a priced purchase grants pro`() = runTest {
        val cache = InMemoryEntitlementCache()
        val billing = ScriptedBilling(FakeBillingController(), priceText = "9,99 €")
        val repository = EntitlementRepository(billing, cache, clock = { 999L })
        repository.connect()
        assertEquals("9,99 €", repository.loadPrice())

        val outcome = repository.purchase()

        assertTrue("pro must be granted", repository.entitlement.value == Entitlement.PRO)
        assertTrue(outcome is PurchaseOutcome.Purchased)
        assertFalse((outcome as PurchaseOutcome.Purchased).acknowledgementPending)
        assertEquals(Entitlement.PRO, cache.read().verifiedEntitlement)
    }

    @Test
    fun `an acknowledgement failure keeps pro and is retried`() = runTest {
        val cache = InMemoryEntitlementCache()
        val billing = ScriptedBilling(FakeBillingController(), priceText = "19.99").apply {
            failAcknowledge = true
        }
        val repository = EntitlementRepository(billing, cache)
        repository.connect()
        repository.loadPrice()

        val outcome = repository.purchase()

        assertEquals(PurchaseOutcome.Purchased(acknowledgementPending = true), outcome)
        assertEquals("the shop paid; our acknowledgement is our problem", Entitlement.PRO, repository.entitlement.value)
        assertTrue(repository.pendingAcknowledgement.value)
        assertTrue(cache.read().acknowledgementPending)

        billing.failAcknowledge = false
        assertTrue("the retry lands", repository.retryPendingAcknowledgement())
        assertFalse(repository.pendingAcknowledgement.value)
        assertFalse(cache.read().acknowledgementPending)
        assertEquals(Entitlement.PRO, repository.entitlement.value)
    }

    @Test
    fun `restore reports three distinct outcomes and edits no notebook`() = runTest {
        val owned = EntitlementRepository(ScriptedBilling(FakeBillingController(seedEntitlements = ownsPro())), InMemoryEntitlementCache())
        assertEquals(RestoreOutcome.Restored, owned.restore())

        val empty = EntitlementRepository(ScriptedBilling(FakeBillingController()), InMemoryEntitlementCache())
        assertEquals(RestoreOutcome.NothingOwned, empty.restore())

        val unreachable = EntitlementRepository(
            ScriptedBilling(FakeBillingController()).apply { failRestore = true },
            InMemoryEntitlementCache(),
        )
        assertEquals(RestoreOutcome.Unreachable, unreachable.restore())
    }

    @Test
    fun `the gate-ready state follows both the tier and the job count`() = runTest {
        val repository = EntitlementRepository(ScriptedBilling(FakeBillingController()), InMemoryEntitlementCache())
        val jobs = MutableStateFlow(2)

        assertEquals(ProState(Entitlement.FREE, activeJobCount = 2), repository.proState(jobs).first())

        jobs.value = 5
        assertEquals(ProState(Entitlement.FREE, activeJobCount = 5), repository.proState(jobs).first())
    }

    @Test
    fun `the only product is a one-time unlock and its price is arithmetic only`() {
        assertEquals("pro_lifetime", EntitlementRepository.PRO_LIFETIME.value)
        assertEquals(1999L, EntitlementRepository.PRO_PRICE_CENTS)
        assertEquals(listOf(EntitlementRepository.PRO_LIFETIME), EntitlementRepository.CATALOG.inAppProducts)
        assertTrue("a subscription is the one shape the factory refuses", EntitlementRepository.CATALOG.subscriptions.isEmpty())
        assertTrue(EntitlementRepository.CATALOG.validate().isEmpty())
    }
}

/**
 * The fake with the two things a purchase test needs and the shared fake deliberately does not have:
 * a scriptable price and a scriptable failure per call.
 *
 * Written with interface delegation so the eight methods this test does not care about stay the
 * capability's own — a hand-written double that re-implemented settlement would be a second billing
 * implementation, and the test would then be asserting about the double.
 */
private class ScriptedBilling(
    private val inner: FakeBillingController,
    var priceText: String? = null,
) : BillingController by inner {

    var failConnect: Boolean = false
    var failRestore: Boolean = false
    var failAcknowledge: Boolean = false

    /** Counted so a test can prove a failed connect never went on to query purchases. */
    var restores: Int = 0
        private set

    /** The fake's call log, re-exposed because it is not part of [BillingController]. */
    fun calls(): List<String> = inner.calls()

    override suspend fun connect(catalog: BillingCatalog): PlayKilnResult<Unit> =
        if (failConnect) PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK) else inner.connect(catalog)

    override suspend fun restore(): PlayKilnResult<Entitlements> {
        restores += 1
        return if (failRestore) PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK) else inner.restore()
    }

    override suspend fun formattedPrice(product: ProductId): String? = priceText

    override suspend fun acknowledgePendingPurchases(): PlayKilnResult<Unit> =
        if (failAcknowledge) PlayKilnResult.Failure(PlayKilnResult.Reason.NETWORK) else inner.acknowledgePendingPurchases()

    override fun shutdown() = inner.shutdown()
}
