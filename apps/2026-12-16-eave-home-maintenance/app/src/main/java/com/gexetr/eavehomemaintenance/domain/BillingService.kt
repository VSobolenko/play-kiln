package com.gexetr.eavehomemaintenance.domain

import com.gexetr.capability.billing.Entitlements
import com.gexetr.capability.billing.ProductKey
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.capability.core.PlayKilnResult
import kotlinx.coroutines.flow.StateFlow

/**
 * The app's single billing contract: one permanent, non-consumable unlock.
 *
 * ViewModels and screens depend on this interface so Play Billing's connection, acknowledgement
 * and persistence rules stay in the data layer.
 */
interface BillingService {
    /** What the user currently owns, surviving process death through the data layer. */
    val availability: StateFlow<CapabilityAvailability>

    /** True once the single one-time unlock is owned. */
    val isUnlocked: StateFlow<Boolean>

    /** Play's localized formatted price for the unlock, or `null` while it is not known. */
    val priceLabel: StateFlow<String?>

    /** Connects the billing client once and asks Play for the localized price. */
    suspend fun initialize()

    /** Re-reads Play's localized price for the unlock. */
    suspend fun refreshPrice()

    /** Launches Play's purchase flow for the one-time unlock. */
    suspend fun purchaseUnlock(): PlayKilnResult<Entitlements>

    /** Re-reads purchases from Play after a reinstall or device change. */
    suspend fun restore(): PlayKilnResult<Entitlements>

    /** Releases the billing client and its scope. */
    fun shutdown()

    companion object {
        const val PRODUCT_ID: String = "eave_unlock"

        val UNLOCK_PRODUCT_KEY: ProductKey = ProductKey(PRODUCT_ID)
    }
}
