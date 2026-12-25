package com.gexetr.eavehomemaintenance.ui.unlock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.capability.billing.ProductKey
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.capability.core.PlayKilnResult
import com.gexetr.eavehomemaintenance.domain.BillingService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A one-shot outcome message for the unlock screen; the strings live in resources, not here. */
sealed interface UnlockMessage {
    data object Purchased : UnlockMessage
    data object Restored : UnlockMessage
    data object NothingToRestore : UnlockMessage
    data object PurchaseFailed : UnlockMessage
    data object RestoreFailed : UnlockMessage
}

/**
 * State holder for the one-time unlock screen.
 *
 * The billing repository is the single owner of the entitlement and of the Play connection, so this
 * ViewModel neither caches "unlocked" nor assumes the store is reachable: it forwards the repository's
 * flows and reports the result of an explicit purchase or restore through [message]. A store call
 * that fails is reported as a failure, never as a success — the screen must not unlock itself just
 * because a purchase was attempted.
 */
class UnlockViewModel(
    private val billing: BillingService?,
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<UnlockMessage?>(null)
    val message: StateFlow<UnlockMessage?> = _message.asStateFlow()

    val isUnlocked: StateFlow<Boolean> = billing?.isUnlocked ?: MutableStateFlow<Boolean>(false)
    val pending: StateFlow<Boolean> = billing?.pendingUnlock ?: MutableStateFlow<Boolean>(false)
    val availability: StateFlow<CapabilityAvailability> =
        billing?.availability ?: MutableStateFlow<CapabilityAvailability>(CapabilityAvailability.UNINITIALIZED)
    val priceLabel: StateFlow<String?> = billing?.priceLabel ?: MutableStateFlow<String?>(null)

    fun purchase() {
        val repository = billing
        if (repository == null || _busy.value) {
            if (repository == null) _message.value = UnlockMessage.PurchaseFailed
            return
        }
        viewModelScope.launch {
            _busy.value = true
            runCatching { repository.initialize() }
            val result = repository.purchaseUnlock()
            _busy.value = false
            _message.value = when (result) {
                is PlayKilnResult.Success -> {
                    if (result.value.owns(UnlockProductKey)) {
                        UnlockMessage.Purchased
                    } else if (repository.pendingUnlock.value) {
                        // Play reported the purchase as pending: the screen shows the persistent
                        // pending notice and grants nothing until Play confirms ownership.
                        null
                    } else {
                        UnlockMessage.PurchaseFailed
                    }
                }
                is PlayKilnResult.Failure -> UnlockMessage.PurchaseFailed
            }
        }
    }

    fun restore() {
        val repository = billing
        if (repository == null || _busy.value) {
            if (repository == null) _message.value = UnlockMessage.RestoreFailed
            return
        }
        viewModelScope.launch {
            _busy.value = true
            // A restore after an offline/failed launch retries the connection first, then asks
            // Play for authoritative purchases (refresh() == restore() query + reconcile).
            runCatching { repository.retry() }
            val result = repository.refresh()
            _busy.value = false
            _message.value = when (result) {
                is PlayKilnResult.Success -> {
                    if (result.value.owns(UnlockProductKey)) {
                        UnlockMessage.Restored
                    } else if (repository.pendingUnlock.value) {
                        // The pending notice stays visible; do not claim there was no purchase.
                        null
                    } else {
                        UnlockMessage.NothingToRestore
                    }
                }
                is PlayKilnResult.Failure -> UnlockMessage.RestoreFailed
            }
        }
    }

    /**
     * Retries billing initialization/connection and re-reads Play's localized price without a
     * process restart. Never unlocks anything by itself; ownership remains Play's answer.
     */
    fun retry() {
        val repository = billing
        if (repository == null || _busy.value) {
            if (repository == null) _message.value = UnlockMessage.RestoreFailed
            return
        }
        viewModelScope.launch {
            _busy.value = true
            runCatching { repository.retry() }
            runCatching { repository.refreshPrice() }
            _busy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    companion object {
        private val UnlockProductKey: ProductKey = BillingService.UNLOCK_PRODUCT_KEY

        fun factory(billing: BillingService?): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    UnlockViewModel(billing) as T
            }
    }
}
