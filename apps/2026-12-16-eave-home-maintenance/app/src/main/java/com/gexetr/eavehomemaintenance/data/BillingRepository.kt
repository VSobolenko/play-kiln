package com.gexetr.eavehomemaintenance.data

import android.app.Activity
import android.content.Context
import com.gexetr.capability.billing.BillingCatalog
import com.gexetr.capability.billing.BillingController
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
 *
 * Connection failure is never sticky: [retry] re-attempts initialization after an offline launch or
 * Play outage while keeping the locally cached confirmed entitlement intact. Only a successful
 * `queryPurchases` (through [refresh]/[restore]) may clear a cached entitlement that Play no longer
 * reports as owned.
 */
class BillingRepository internal constructor(
    private val controller: BillingController,
) : BillingService {

    /**
     * Production constructor: wires the real Play Billing controller over the durable
     * SharedPreferences-backed entitlement cache.
     */
    constructor(
        context: Context,
        activityProvider: () -> Activity?,
    ) : this(
        PlayBillingController(
            context = context.applicationContext ?: context,
            activityProvider = activityProvider,
            authority = null,
            store = SharedPreferencesBillingStateStore(context.applicationContext ?: context),
        ),
    )

    private val catalog = BillingCatalog(inAppProducts = listOf(UNLOCK_PRODUCT_ID))

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val initMutex = Mutex()
    private var initialized = false

    private val mutablePriceLabel = MutableStateFlow<String?>(null)
    private val mutablePendingUnlock = MutableStateFlow(false)

    /** What the user currently owns, as a flow that survives process death through the store. */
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
     * True when Play reported the unlock purchase as pending. Pending grants nothing: the
     * purchase is acknowledged only after Play settles it as `PURCHASED`.
     */
    override val pendingUnlock: StateFlow<Boolean> = mutablePendingUnlock.asStateFlow()

    /**
     * Play's localized formatted price for the unlock, or `null` while it is not known.
     * `null` is never a guessed amount; the UI keeps its own fallback until Play answers.
     */
    override val priceLabel: StateFlow<String?> = mutablePriceLabel.asStateFlow()

    /**
     * Connects the billing client and asks Play for the localized price.
     *
     * Repeated calls after a successful connection are ignored. Every failure is swallowed so the
     * app stays usable offline, and [initialized] stays false so a later [initialize]/[retry] call
     * retries the connection instead of being stuck unavailable forever.
     */
    override suspend fun initialize() {
        attemptConnect(force = false)
    }

    /**
     * Explicit retry path for an offline launch, Play outage or transient connection failure. Resets
     * a transient `FAILED` availability through the capability's retry-safe `connect()` and preserves
     * the local entitlement cache until Play answers authoritatively.
     */
    override suspend fun retry() {
        attemptConnect(force = true)
    }

    private suspend fun attemptConnect(force: Boolean) {
        initMutex.withLock {
            if (initialized && controller.availability.value == CapabilityAvailability.READY) return@withLock
            if (!force && initialized) return@withLock
            initialized = false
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
        if (result is PlayKilnResult.Success) {
            // A successful purchase flow that owns nothing is Play's pending/unsettled answer:
            // surface it truthfully without ever granting entitlement.
            mutablePendingUnlock.value = !result.value.owns(BillingService.UNLOCK_PRODUCT_KEY)
        }
        refreshPriceLocked()
        return result
    }

    /** Re-reads purchases from Play after a reinstall or device change. */
    override suspend fun restore(): PlayKilnResult<Entitlements> {
        if (controller.availability.value != CapabilityAvailability.READY) {
            retry()
        }
        val result = runCatching { controller.restore() }
            .getOrElse { cause ->
                PlayKilnResult.Failure(PlayKilnResult.Reason.UNKNOWN, cause)
            }
        if (result is PlayKilnResult.Success) {
            mutablePendingUnlock.value =
                !result.value.owns(BillingService.UNLOCK_PRODUCT_KEY) && mutablePendingUnlock.value
            refreshPriceLocked()
        }
        return result
    }

    /**
     * Reconciles the local entitlement cache with Play. If the client is not connected it first
     * retries initialization; a failed query returns the failure and leaves local ownership as-is.
     */
    override suspend fun refresh(): PlayKilnResult<Entitlements> = restore()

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
 * Local read of the durable entitlement cache, shared by the reminder scheduling boundary and the
 * notification worker so paid reminders are gated on the same single source of truth.
 */
internal fun localEntitlementUnlocked(context: Context): Boolean =
    SharedPreferencesBillingStateStore(context).loadEntitlements().owns(BillingService.UNLOCK_PRODUCT_KEY)

/**
 * Durable [BillingStateStore] backed by SharedPreferences `billing_state`.
 *
 * Only the parts this app needs persist: owned entitlement keys and settled purchase tokens (so
 * Play's repeated reports are idempotent). There are no consumables, so the wallet is always empty
 * and no server-bound pending purchase intent exists.
 *
 * `billing_state.xml` is excluded from Android Auto Backup and device-to-device transfer in
 * `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`, so cached ownership cannot
 * travel between devices through backup; Play's restore is the only recovery path.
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
