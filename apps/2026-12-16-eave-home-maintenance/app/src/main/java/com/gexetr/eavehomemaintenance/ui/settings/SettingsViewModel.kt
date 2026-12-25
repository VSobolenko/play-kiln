package com.gexetr.eavehomemaintenance.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.capability.core.PlayKilnResult
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.BillingService
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import com.gexetr.eavehomemaintenance.domain.ThemeMode
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-shot results of purchase restore / billing retry from the Settings purchase section. */
enum class SettingsBillingMessage {
    RESTORED,
    NOTHING_TO_RESTORE,
    RESTORE_FAILED,
    RETRY_FAILED,
}

/**
 * The settings screen's state holder.
 *
 * Preferences are owned by the DataStore as the single source of truth; this ViewModel forwards the
 * store's flow and the user's writes. It also owns the two data-adjacent Settings actions that need
 * repositories rather than a preference value: restoring purchases from Play and deleting every
 * local byte (ledger, photos, reminders, preferences).
 *
 * `WhileSubscribed(5_000)` keeps the flow alive across a configuration change without keeping it
 * alive while the screen is off the back stack.
 */
class SettingsViewModel(private val store: SettingsStore) : ViewModel() {

    private var billing: BillingService? = null
    private var ledger: LedgerRepository? = null
    private var photos: PhotoRepository? = null
    private var reminders: ReminderSchedulerService? = null
    private var ioDispatcher: CoroutineDispatcher = Dispatchers.IO

    constructor(
        store: SettingsStore,
        billing: BillingService?,
        ledger: LedgerRepository?,
        photos: PhotoRepository?,
        reminders: ReminderSchedulerService?,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) : this(store) {
        this.billing = billing
        this.ledger = ledger
        this.photos = photos
        this.reminders = reminders
        this.ioDispatcher = ioDispatcher
    }

    val state: StateFlow<AppSettings> = store.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = AppSettings(),
    )

    private val _billingBusy = MutableStateFlow(false)
    val billingBusy: StateFlow<Boolean> = _billingBusy.asStateFlow()

    private val _billingMessage = MutableStateFlow<SettingsBillingMessage?>(null)
    val billingMessage: StateFlow<SettingsBillingMessage?> = _billingMessage.asStateFlow()

    private val _deleting = MutableStateFlow(false)
    val deleting: StateFlow<Boolean> = _deleting.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { store.setThemeMode(mode) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { store.setHapticsEnabled(enabled) }
    }

    fun setConfirmBeforeDelete(enabled: Boolean) {
        viewModelScope.launch { store.setConfirmBeforeDelete(enabled) }
    }

    fun setDueSoonDays(days: Int) {
        viewModelScope.launch { store.setDueSoonDays(days) }
    }

    /** Reconciles the local entitlement with Play; works for locked and unlocked users. */
    fun restorePurchase() {
        val repository = billing
        if (repository == null || _billingBusy.value) {
            if (repository == null) _billingMessage.value = SettingsBillingMessage.RESTORE_FAILED
            return
        }
        viewModelScope.launch {
            _billingBusy.value = true
            runCatching { repository.retry() }
            val result = repository.refresh()
            _billingBusy.value = false
            _billingMessage.value = when (result) {
                is PlayKilnResult.Success -> {
                    if (result.value.owns(BillingService.UNLOCK_PRODUCT_KEY)) {
                        SettingsBillingMessage.RESTORED
                    } else {
                        SettingsBillingMessage.NOTHING_TO_RESTORE
                    }
                }
                is PlayKilnResult.Failure -> SettingsBillingMessage.RESTORE_FAILED
            }
        }
    }

    /** Retries the Play connection and re-reads the localized price without a process restart. */
    fun retryBilling() {
        val repository = billing
        if (repository == null || _billingBusy.value) {
            if (repository == null) _billingMessage.value = SettingsBillingMessage.RETRY_FAILED
            return
        }
        viewModelScope.launch {
            _billingBusy.value = true
            runCatching { repository.retry() }
            runCatching { repository.refreshPrice() }
            val failed = repository.availability.value == CapabilityAvailability.FAILED ||
                repository.availability.value == CapabilityAvailability.UNSUPPORTED
            _billingBusy.value = false
            _billingMessage.value = if (failed) SettingsBillingMessage.RETRY_FAILED else null
        }
    }

    fun clearBillingMessage() {
        _billingMessage.value = null
    }

    /**
     * Deletes every local record and preference: ledger (including quarantine/future copies),
     * photos, scheduled reminders/notifications and settings. The Play entitlement is untouched —
     * it belongs to the Google account, not to this device's files.
     */
    fun deleteAllLocalData(onDone: () -> Unit = {}) {
        if (_deleting.value) return
        viewModelScope.launch {
            _deleting.value = true
            withContext(ioDispatcher) {
                val empty = Ledger()
                runCatching { reminders?.sync(empty, LocalDate.now()) }
                runCatching { ledger?.clearAll() }
                runCatching { photos?.deleteAll() }
                runCatching { store.clear() }
            }
            _deleting.value = false
            onDone()
        }
    }

    companion object {
        /**
         * Builds the ViewModel against the container's domain contracts (all optional except the
         * settings store, so previews and tests can construct it with an in-memory store).
         */
        fun factory(
            store: SettingsStore,
            billing: BillingService? = null,
            ledger: LedgerRepository? = null,
            photos: PhotoRepository? = null,
            reminders: ReminderSchedulerService? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                store = store,
                billing = billing,
                ledger = ledger,
                photos = photos,
                reminders = reminders,
            ) as T
        }
    }
}
