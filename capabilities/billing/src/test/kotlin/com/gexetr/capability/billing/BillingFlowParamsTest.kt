package com.gexetr.capability.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BillingFlowParamsTest {
    @Test
    fun `an intent binds account and profile ids into the built Play params`() {
        val intent = PurchaseIntent(
            intentId = "intent-123",
            obfuscatedAccountId = "account-hash",
            obfuscatedProfileId = "profile-hash",
        )

        val binding = BillingFlowParamsFactory.obfuscationBinding(intent)

        assertNotNull(binding)
        assertEquals("account-hash", binding?.accountId)
        assertEquals("profile-hash", binding?.profileId)
    }

    @Test
    fun `params without an intent leave Play obfuscation ids unset`() {
        assertNull(BillingFlowParamsFactory.obfuscationBinding(null))
    }
}
