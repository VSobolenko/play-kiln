package com.gexetr.capability.billing

/**
 * Reconciles locally cached entitlements against an authoritative Play purchase query.
 *
 * Play's query is authoritative only when it completes successfully. The caller must not invoke
 * this for a failed/offline query: a transient error leaves local ownership untouched. When Play
 * answers, keys not backed by an active `PURCHASED` purchase are removed so refunded/revoked
 * purchases do not remain unlocked forever; keys backed by a current purchase are preserved.
 */
object EntitlementReconciliation {
    fun reconcile(local: Entitlements, activePurchasedProductIds: Set<String>): Entitlements {
        val activeKeys = activePurchasedProductIds.mapTo(mutableSetOf()) { raw -> ProductId(raw).key() }
        val keptOwned = local.owned.filterTo(mutableSetOf()) { key -> key in activeKeys }
        val keptSubscriptions = local.subscriptions
            .filterKeys { key -> key in activeKeys }
            .toMutableMap()
        return local.copy(owned = keptOwned, subscriptions = keptSubscriptions)
    }
}
