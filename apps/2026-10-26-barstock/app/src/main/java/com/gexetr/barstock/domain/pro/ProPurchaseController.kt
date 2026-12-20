package com.gexetr.barstock.domain.pro

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The purchase flow's own small state machine, hoisted out of every screen.
 *
 * A paywall opens at the action that was refused, on several different screens; keeping
 * `purchasing` and the outcome in one object means two screens cannot disagree about whether a flow
 * is already running, and no screen owns a second copy of the price (annex A §A.10, `DEC-bill-06`).
 */
class ProPurchaseController(
    private val entitlements: EntitlementRepository,
    private val scope: CoroutineScope,
) {

    /** Play's localised price for this session, or `null` when no control may be shown. */
    val price: StateFlow<String?> = entitlements.price

    private val mutablePurchasing = MutableStateFlow(false)
    val purchasing: StateFlow<Boolean> = mutablePurchasing.asStateFlow()

    private val mutableNote = MutableStateFlow<PurchaseNote?>(null)
    val note: StateFlow<PurchaseNote?> = mutableNote.asStateFlow()

    /** Called as the sheet opens: a price is asked for at the moment it will be shown, never at launch. */
    fun open() {
        scope.launch { entitlements.loadPrice() }
    }

    fun buy() {
        if (mutablePurchasing.value) return
        mutablePurchasing.value = true
        scope.launch {
            mutableNote.value = when (val outcome = entitlements.purchase()) {
                is PurchaseOutcome.Purchased ->
                    if (outcome.acknowledgementPending) PurchaseNote.PENDING_ACK else PurchaseNote.PURCHASED
                PurchaseOutcome.NotCompleted -> PurchaseNote.NOT_COMPLETED
                PurchaseOutcome.PriceUnavailable -> PurchaseNote.PRICE_UNAVAILABLE
                PurchaseOutcome.Unconfirmed -> PurchaseNote.NOT_COMPLETED
                PurchaseOutcome.BillingUnavailable -> PurchaseNote.UNREACHABLE
            }
            mutablePurchasing.value = false
        }
    }

    fun restore() {
        if (mutablePurchasing.value) return
        mutablePurchasing.value = true
        scope.launch {
            mutableNote.value = when (entitlements.restore()) {
                RestoreOutcome.Restored -> PurchaseNote.RESTORED
                RestoreOutcome.NothingOwned -> PurchaseNote.NOTHING_OWNED
                RestoreOutcome.Unreachable -> PurchaseNote.UNREACHABLE
            }
            mutablePurchasing.value = false
        }
    }

    fun clearNote() {
        mutableNote.value = null
    }
}

/** The closed set of purchase outcomes a surface may say out loud. */
enum class PurchaseNote {
    PURCHASED,
    PENDING_ACK,
    NOT_COMPLETED,
    PRICE_UNAVAILABLE,
    RESTORED,
    NOTHING_OWNED,
    UNREACHABLE,
}
