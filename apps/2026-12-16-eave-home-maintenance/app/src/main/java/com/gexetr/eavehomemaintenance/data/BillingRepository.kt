package com.gexetr.eavehomemaintenance.data

import android.app.Activity
import android.content.Context
import com.gexetr.capability.billing.BillingCatalog
import com.gexetr.capability.billing.BillingStateStore
import com.gexetr.capability.billing.Entitlements
import com.gexetr.capability.billing.PlayBillingController
import com.gexetr.capability.billing.ProductId
import com.gexetr.capability.billing.ProductKey
import com.gexetr.capability.billing.Wallet
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.capability.core.PlayKilnResult
import com.gexetr.eavehomemaintenance.domain.BillingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The app's single billing entry point: one permanent, non-consumable unlock.
 *
 * The capability owns Play Billing's connection, acknowledgement and restore rules; this class only
 * adapts them to the app's one product and exposes a crash-safe state surface for the UI. Every
 * call into the controller is wrapped because a debug device without Play services, or a user who
 * cannot reach Play, must degrade to "not unlocked / unavailable" rather than crash the app.
 */
class BillingRepository(
    context: Context,
    activityProvider: () -> Activity?,
) : BillingService {
    private val appContext: Context = context.applicationContext ?: context
    private val stateStore = SharedPreferencesBillingStateStore(appContext)
    private val controller = PlayBillingController(
        context = appContext,
        activityProvider = activityProvider,
        authority = null,
        store = stateStore,
    )

    private val catalog = BillingCatalog(inAppProducts = listOf(UNLOCK_PRODUCT_ID))

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val initMutex = Mutex()
    private var initialized = false

    private val mutablePriceLabel = MutableStateFlow<String?>(null)

    /** What the user currently owns, as a flow that survives process death through [stateStore]. */
    override val availability: StateFlow<CapabilityAvailability> = controller.availability

    /** True once the single one-time unlock is owned. */
    override val isUnlocked: StateFlow<Boolean> = controller.entitlements
        .map { entitlements -> entitlements.owns(UNLOCK_PRODUCT_ID.key()) }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = controller.entitlements.value.owns(UNLOCK_PRODUCT_ID.key()),
        )

    /**
     * Play's localized formatted price for the unlock, or `null` while it is not known.
     * `null` is never a guessed amount; the UI keeps its own fallback until Play answers.
     */
    override val priceLabel: StateFlow<String?> = mutablePriceLabel.asStateFlow()

    /**
     * Connects the billing client and asks Play for the localized price.
     *
     * Repeated calls after a successful connection are ignored. Every failure is swallowed so the
     * app stays usable offline, and [initialized] stays false so a later call (for example after
     * the network returns) retries the connection instead of being stuck unavailable forever.
     */
    override suspend fun initialize() {
        initMutex.withLock {
            if (initialized) return@withLock
            val connected = runCatching { controller.connect(catalog) }
                .getOrNull() is PlayKilnResult.Success
            if (connected) {
                initialized = true
                refreshPriceLocked()
            }
        }
    }

    /** Re-reads Play's localized price for the unlock. Failure leaves the previous value in place. */
    override suspend fun refreshPrice() {
        refreshPriceLocked()
    }

    /** Launches Play's purchase flow for the one-time unlock. */
    override suspend fun purchaseUnlock(): PlayKilnResult<Entitlements> {
        val result = runCatching { controller.purchase(UNLOCK_PRODUCT_ID) }
            .getOrElse { cause ->
                PlayKilnResult.Failure(PlayKilnResult.Reason.UNKNOWN, cause)
            }
        refreshPriceLocked()
        return result
    }

    /** Re-reads purchases from Play after a reinstall or device change. */
    override suspend fun restore(): PlayKilnResult<Entitlements> =
        runCatching { controller.restore() }
            .getOrElse { cause ->
                PlayKilnResult.Failure(PlayKilnResult.Reason.UNKNOWN, cause)
            }

    override fun shutdown() {
        runCatching { controller.shutdown() }
        scope.cancel()
    }

    private suspend fun refreshPriceLocked() {
        val price = runCatching { controller.formattedPrice(UNLOCK_PRODUCT_ID) }.getOrNull()
        mutablePriceLabel.value = price
    }

    private companion object {
        val UNLOCK_PRODUCT_ID = ProductId(BillingService.PRODUCT_ID)
    }
}

/**
 * Durable [BillingStateStore] backed by SharedPreferences `billing_state`.
 *
 * Only the parts this app needs persist: owned entitlement keys and settled purchase tokens (so
 * Play's repeated reports are idempotent). There are no consumables, so the wallet is always empty
 * and no server-bound pending purchase intent exists.
 */
class SharedPreferencesBillingStateStore(context: Context) : BillingStateStore {

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadEntitlements(): Entitlements {
        val owned = prefs.getStringSet(KEY_OWNED, emptySet())
            .orEmpty()
            .mapTo(mutableSetOf()) { raw -> ProductKey(raw) }
        return Entitlements(owned = owned)
    }

    override fun saveEntitlements(entitlements: Entitlements) {
        val persisted = entitlements.owned.mapTo(mutableSetOf()) { key -> key.value }
        prefs.edit().putStringSet(KEY_OWNED, persisted).apply()
    }

    override fun loadWallet(): Wallet = Wallet.EMPTY

    override fun saveWallet(wallet: Wallet) = Unit

    override fun isSettled(purchaseToken: String): Boolean =
        prefs.getStringSet(KEY_SETTLED, emptySet()).orEmpty().contains(purchaseToken)

    override fun markSettled(purchaseToken: String) {
        val settled = prefs.getStringSet(KEY_SETTLED, emptySet()).orEmpty().toMutableSet()
        settled += purchaseToken
        prefs.edit().putStringSet(KEY_SETTLED, settled).apply()
    }

    private companion object {
        const val PREFS_NAME = "billing_state"
        const val KEY_OWNED = "owned_keys"
        const val KEY_SETTLED = "settled_tokens"
    }
}
