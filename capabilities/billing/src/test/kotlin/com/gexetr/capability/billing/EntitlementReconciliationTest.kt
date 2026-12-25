package com.gexetr.capability.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementReconciliationTest {
    @Test
    fun `keeps an owned entitlement backed by an active purchased product`() {
        val unlock = ProductKey("unlock")
        val local = Entitlements(owned = setOf(unlock))

        val reconciled = EntitlementReconciliation.reconcile(local, setOf("unlock"))

        assertEquals(setOf(unlock), reconciled.owned)
        assertTrue(reconciled.owns(unlock))
    }

    @Test
    fun `removes a cached owned entitlement Play no longer reports`() {
        val unlock = ProductKey("unlock")
        val extra = ProductKey("bundle")
        val local = Entitlements(owned = setOf(unlock, extra))

        val reconciled = EntitlementReconciliation.reconcile(local, setOf("unlock"))

        assertEquals(setOf(unlock), reconciled.owned)
        assertTrue(reconciled.owns(unlock))
        assertFalse(reconciled.owns(extra))
    }

    @Test
    fun `empty authoritative answer clears every cached entitlement`() {
        val unlock = ProductKey("unlock")
        val local = Entitlements(
            owned = setOf(unlock),
            subscriptions = mapOf(ProductKey("premium") to SubscriptionStatus.ACTIVE),
        )

        val reconciled = EntitlementReconciliation.reconcile(local, emptySet())

        assertTrue(reconciled.owned.isEmpty())
        assertTrue(reconciled.subscriptions.isEmpty())
        assertFalse(reconciled.owns(unlock))
        assertFalse(reconciled.hasAnyActiveSubscription())
    }

    @Test
    fun `keeps only the subscriptions Play still reports and preserves their status`() {
        val premium = ProductKey("premium")
        val legacy = ProductKey("legacy")
        val local = Entitlements(
            subscriptions = mapOf(
                premium to SubscriptionStatus.GRACE_PERIOD,
                legacy to SubscriptionStatus.ACTIVE,
            ),
        )

        val reconciled = EntitlementReconciliation.reconcile(local, setOf("premium"))

        assertEquals(mapOf(premium to SubscriptionStatus.GRACE_PERIOD), reconciled.subscriptions)
        assertTrue(reconciled.owns(premium))
        assertFalse(reconciled.owns(legacy))
    }

    @Test
    fun `active product ids are normalized through ProductId keys`() {
        val unlock = ProductKey("eave_unlock")
        val local = Entitlements(owned = setOf(unlock))

        val reconciled = EntitlementReconciliation.reconcile(local, setOf("eave_unlock", "eave_unlock"))

        assertEquals(setOf(unlock), reconciled.owned)
    }
}
