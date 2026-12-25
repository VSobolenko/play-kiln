package com.gexetr.capability.billing

import com.android.billingclient.api.BillingFlowParams

internal object BillingFlowParamsFactory {
    fun create(
        productDetails: List<BillingFlowParams.ProductDetailsParams>,
        intent: PurchaseIntent?,
    ): BillingFlowParams {
        val builder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetails)

        obfuscationBinding(intent)?.let { binding ->
            builder
                .setObfuscatedAccountId(binding.accountId)
                .setObfuscatedProfileId(binding.profileId)
        }

        return builder.build()
    }

    /**
     * The Play obfuscation binding carried by [intent], or `null` when there is no intent.
     *
     * Extracted so the binding decision is testable without reading Play's obfuscated getters:
     * Play Billing 9.1.0 no longer exposes public accessors for the bound account/profile ids.
     */
    fun obfuscationBinding(intent: PurchaseIntent?): ObfuscationBinding? =
        intent?.let {
            ObfuscationBinding(
                accountId = it.obfuscatedAccountId,
                profileId = it.obfuscatedProfileId,
            )
        }
}

internal data class ObfuscationBinding(
    val accountId: String,
    val profileId: String,
)
