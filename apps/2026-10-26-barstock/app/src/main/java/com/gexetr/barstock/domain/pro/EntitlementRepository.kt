package com.gexetr.barstock.domain.pro

import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.capability.billing.BillingCatalog
import com.gexetr.capability.billing.BillingController
import com.gexetr.capability.billing.Entitlements
import com.gexetr.capability.billing.ProductId
import com.gexetr.capability.core.PlayKilnResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The one owner of "does this shop own Pro", and the only file in the slot that names a Billing type
 * (annex A §A.10, brief §8.7, `DEC-bill-04`).
 *
 * ## It wraps the capability; it does not re-implement it
 *
 * Verification, granting, acknowledgement, idempotent settlement per purchase token and the
 * library's outcome states already live in `com.gexetr.capability.billing`. This class adds the
 * three things only a slot can add: the **cached verified state**, the **two-value vocabulary this
 * app sells in**, and the **rules about what an unanswerable query means**. Every connect, query,
 * purchase and acknowledgement is a call into the capability, so a fix there reaches this file
 * instead of being re-derived here.
 *
 * ## Only an OK answer moves the tier down
 *
 * [CachedEntitlement] holds the last state a **successful** query established, never an
 * interpretation of a failure (`DEC-bill-09`). A service error, a timeout, a missing Play Store or a
 * disconnected client leaves the cached answer alone and turns the *reading* into
 * [Entitlement.UNKNOWN_OFFLINE] when — and only when — that cached answer was Pro. A device that
 * never verified is `FREE`, so an offline first run is not ownership; a device that verified once and
 * is now offline is not a refund either.
 *
 * ## An acknowledgement failure keeps Pro
 *
 * The user paid. Failing to acknowledge is our problem with Play, not a reason to revoke, so Pro
 * stays granted, [pendingAcknowledgement] becomes `true`, and the retry runs on the next
 * [connect] or [retryPendingAcknowledgement] until it lands (`DEC-bill-03`, `FR-BILL-006`).
 *
 * ## The entitlement is not data
 *
 * It is cached in its **own** DataStore file ([DataStoreEntitlementCache]), never in the Room
 * notebook (`DEC-bill-10`), so a restored JSON backup cannot grant Pro and a notebook the shop hands
 * to somebody else carries no purchase state. No token, order id, price or entitlement value is ever
 * written into a report, a CSV or a backup.
 *
 * ## What this class deliberately does not do
 *
 * It never launches Play's account management or any Play Store screen (`DEC-bill-08`) — the app has
 * no account, Play owns that surface, so the copy instructs and the app does not act. It never
 * presents a price it did not receive in the current session (`DEC-bill-06`), and it never stores a
 * price. And it never decides a gate: [ProPolicy] does, from the state this class publishes.
 *
 * @param clock a millisecond clock, injected so a test can assert `verifiedAtMillis` without
 *   pretending to know what time it is.
 */
class EntitlementRepository(
    private val billing: BillingController,
    private val cache: EntitlementCache,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    companion object {

        /**
         * The only product this app sells: one-time, non-consumable, permanent (annex A §A.10).
         *
         * The id is declared here and nowhere else. A subscription id is not absent because nobody
         * wrote one — it is absent because a subscription is the one shape the factory refuses
         * (`DEC-bill-01`).
         */
        val PRO_LIFETIME: ProductId = ProductId("pro_lifetime")

        /**
         * The price in minor units, for agreement with the economics contract **and nothing a
         * reader ever sees**: `1999` means US$19.99 (brief §9.3).
         *
         * It is arithmetic. It is never formatted as a fallback, never interpolated into a string and
         * never shown when Play did not answer, because a fallback states an amount Play will not
         * charge (`DEC-bill-05`).
         */
        const val PRO_PRICE_CENTS: Long = 1999L

        /** One product, one entitlement. A second entry here would be a spec change, not an edit. */
        val CATALOG: BillingCatalog = BillingCatalog(inAppProducts = listOf(PRO_LIFETIME))
    }

    private val mutex = Mutex()

    private val mutableEntitlement = MutableStateFlow(Entitlement.FREE)

    /**
     * What this shop owns right now, as the app may act on it.
     *
     * Seeded `FREE` until the cache is read: a constructor cannot suspend, and inventing a tier
     * before the device has answered would be a claim. [loadCachedState] and [connect] are the two
     * entry points that make this value meaningful, and both are safe to call more than once.
     */
    val entitlement: StateFlow<Entitlement> = mutableEntitlement.asStateFlow()

    private val mutablePrice = MutableStateFlow<String?>(null)

    /**
     * Play's own price string for this session, or `null` when it could not be answered.
     *
     * `null` is not "free" and not "an unknown amount": it is "no purchase control may be shown".
     * The value is cleared on every load, so a price from a previous session can never be read as
     * this session's (`DEC-bill-06`).
     */
    val price: StateFlow<String?> = mutablePrice.asStateFlow()

    private val mutablePendingAcknowledgement = MutableStateFlow(false)

    /** `true` while a granted purchase is still unacknowledged with Play; retried, never revoked. */
    val pendingAcknowledgement: StateFlow<Boolean> = mutablePendingAcknowledgement.asStateFlow()

    /** The last **verified** state, never `UNKNOWN_OFFLINE`. This is what the cache holds. */
    private var verifiedEntitlement: Entitlement = Entitlement.FREE

    private var verifiedAtMillis: Long? = null

    private var cacheLoaded: Boolean = false

    /**
     * Reads the cached verified state without touching the network.
     *
     * The cheap launch path: a shop that bought Pro sees Pro before Play is asked, and a shop that
     * did not sees Free. It writes nothing and calls nothing.
     */
    suspend fun loadCachedState(): Entitlement = mutex.withLock {
        ensureCacheLoaded()
        mutableEntitlement.value
    }

    /**
     * Connects the billing client, then re-reads purchases.
     *
     * A failed connect is **not** a downgrade: it is an unverified reading, so a shop whose last
     * verified state was Pro becomes [Entitlement.UNKNOWN_OFFLINE] and keeps every record readable
     * while new Pro work waits. A successful connect is followed by this class's own [refresh]
     * rather than by trusting the capability's internal cold-start restore, whose result `connect()`
     * discards: a restore nobody read is not evidence that anything was verified.
     */
    suspend fun connect(): Entitlement = mutex.withLock {
        ensureCacheLoaded()
        when (billing.connect(CATALOG)) {
            is PlayKilnResult.Success -> applyQuery(billing.restore())
            is PlayKilnResult.Failure -> applyUnverified()
        }
    }

    /**
     * Re-reads purchases from Play. The only call that may move the tier, and only when Play
     * answered `OK`.
     *
     * A purchase gone from a successful query is a refund, a revocation or a different Play account,
     * and the tier follows it down — with every job, plan, ledger row and report still readable
     * (`DEC-bill-09`, `DEC-bill-11`).
     */
    suspend fun refresh(): Entitlement = mutex.withLock {
        ensureCacheLoaded()
        applyQuery(billing.restore())
    }

    /**
     * The `Restore purchase` action: a query, never a purchase flow, never an account change.
     *
     * Three outcomes, three sentences, and none of them edits the notebook. `NothingOwned` is only
     * reachable from a successful empty answer, which is exactly what `DEC-bill-09` permits — a
     * restore that could not reach Play says [RestoreOutcome.Unreachable] even on a device whose
     * last verified state was Free, because "this account owns nothing" is a claim about the
     * account and a failed query is not evidence about it.
     */
    suspend fun restore(): RestoreOutcome = mutex.withLock {
        ensureCacheLoaded()
        val answer = billing.restore()
        // The tier still follows the one rule: only an OK answer moves it down.
        applyQuery(answer)
        when (answer) {
            is PlayKilnResult.Success ->
                if (answer.value.owns(PRO_LIFETIME.key())) {
                    RestoreOutcome.Restored
                } else {
                    RestoreOutcome.NothingOwned
                }
            is PlayKilnResult.Failure -> RestoreOutcome.Unreachable
        }
    }

    /**
     * Asks Play for this session's price string, and publishes it — or clears it.
     *
     * Called when the paywall opens, not at launch: a price queried at launch is a price the user
     * did not ask to see, and a price left over from last week is a number nobody will be charged.
     */
    suspend fun loadPrice(): String? {
        val answer = billing.formattedPrice(PRO_LIFETIME)
        mutablePrice.value = answer
        return answer
    }

    /**
     * Opens the purchase flow for `pro_lifetime`.
     *
     * The price guard is first and unconditional: **no purchase without a price shown in this
     * session** (`DEC-bill-06`). After that, only an answer that actually grants the entitlement is
     * Pro; a Play flow that reports a purchase without granting one is [PurchaseOutcome.Unconfirmed],
     * never a success.
     *
     * The lock is deliberately **not** held across Play's sheet: the flow can sit on screen for
     * minutes, and blocking a refresh behind a sheet the user may never finish is a state nobody
     * asked for. The state is mutated only after Play answers.
     *
     * The capability collapses "user cancelled" and "the flow failed" into one failure reason, so
     * this method reports both as [PurchaseOutcome.NotCompleted] rather than guessing between them:
     * the user-visible consequence is identical (nothing charged, nothing granted, the sheet stays
     * open at the price), and inventing an error banner for a cancellation is a worse lie than the
     * silence.
     */
    suspend fun purchase(): PurchaseOutcome {
        if (mutablePrice.value == null) return PurchaseOutcome.PriceUnavailable
        mutex.withLock { ensureCacheLoaded() }

        return when (val result = billing.purchase(PRO_LIFETIME)) {
            is PlayKilnResult.Success -> mutex.withLock { onPurchased(result.value) }
            is PlayKilnResult.Failure -> result.reason.toPurchaseOutcome()
        }
    }

    /**
     * Retries the acknowledgement a granted purchase is still owed.
     *
     * Returns `true` when nothing is outstanding or the retry landed. Pro is not touched either way:
     * the deadline Play enforces is a reason to retry, not a reason to revoke.
     */
    suspend fun retryPendingAcknowledgement(): Boolean = mutex.withLock {
        if (!mutablePendingAcknowledgement.value) return@withLock true
        val landed = billing.acknowledgePendingPurchases() is PlayKilnResult.Success
        mutablePendingAcknowledgement.value = !landed
        persist()
        landed
    }

    /** One decision snapshot for a caller that already knows the active job count. */
    fun snapshot(activeJobCount: Int): ProState =
        ProState(entitlement = mutableEntitlement.value, activeJobCount = activeJobCount)

    /**
     * A gate-ready state that follows both the tier and the notebook.
     *
     * Combined rather than sampled because both halves move: a refund closes gates while the job
     * count stands still, and archiving a fourth job re-opens `Create job` without any billing
     * event at all.
     */
    fun proState(activeJobCount: Flow<Int>): Flow<ProState> =
        combine(mutableEntitlement, activeJobCount) { entitlement, count ->
            ProState(entitlement = entitlement, activeJobCount = count)
        }

    private suspend fun ensureCacheLoaded() {
        if (cacheLoaded) return
        val cached = cache.read()
        verifiedEntitlement = cached.verifiedEntitlement
        verifiedAtMillis = cached.verifiedAtMillis
        mutablePendingAcknowledgement.value = cached.acknowledgementPending
        // `UNKNOWN_OFFLINE` is derived, never stored; the cache can only hold a verified answer.
        mutableEntitlement.value = cached.verifiedEntitlement
        cacheLoaded = true
    }

    private suspend fun onPurchased(entitlements: Entitlements): PurchaseOutcome {
        if (!entitlements.owns(PRO_LIFETIME.key())) return PurchaseOutcome.Unconfirmed

        applyVerified(Entitlement.PRO)
        val acknowledged = billing.acknowledgePendingPurchases()
        val pending = acknowledged is PlayKilnResult.Failure
        if (pending) {
            mutablePendingAcknowledgement.value = true
            persist()
        }
        return PurchaseOutcome.Purchased(acknowledgementPending = pending)
    }

    private suspend fun applyQuery(result: PlayKilnResult<Entitlements>): Entitlement = when (result) {
        is PlayKilnResult.Success -> {
            val owned = result.value.owns(PRO_LIFETIME.key())
            applyVerified(if (owned) Entitlement.PRO else Entitlement.FREE)
        }
        // An error is not a downgrade: it is the absence of an answer (`DEC-bill-09`).
        is PlayKilnResult.Failure -> applyUnverified()
    }

    private suspend fun applyVerified(value: Entitlement): Entitlement {
        verifiedEntitlement = value
        verifiedAtMillis = clock()
        mutableEntitlement.value = value
        persist()
        return value
    }

    private suspend fun applyUnverified(): Entitlement {
        val value = if (verifiedEntitlement == Entitlement.PRO) {
            Entitlement.UNKNOWN_OFFLINE
        } else {
            Entitlement.FREE
        }
        mutableEntitlement.value = value
        // The cache keeps the verified answer, not this reading: a restart must not learn that the
        // shop was offline and forget that it had paid.
        persist()
        return value
    }

    private suspend fun persist() {
        cache.write(
            CachedEntitlement(
                verifiedEntitlement = verifiedEntitlement,
                verifiedAtMillis = verifiedAtMillis,
                acknowledgementPending = mutablePendingAcknowledgement.value,
            )
        )
    }
}

/**
 * What `Restore purchase` found. Three states, three sentences, and the account-switch instruction
 * belongs to the second one (`FR-BILL-004`, `DEC-bill-08`).
 */
sealed interface RestoreOutcome {

    /** Pro was already owned on this Play account and is now verified on this device. */
    data object Restored : RestoreOutcome

    /**
     * Play answered `OK` and this account owns nothing. The copy names switching the Play account in
     * the Play Store and retrying; the app never switches it itself.
     */
    data object NothingOwned : RestoreOutcome

    /** Play could not be reached. Nothing was decided, nothing was lost. */
    data object Unreachable : RestoreOutcome
}

/**
 * What one purchase attempt did.
 *
 * The states are distinct because the copy is (`DEC-bill-07`): "you cancelled", "the store is down"
 * and "Play saw the purchase but granted nothing" are three different sentences, and a single
 * generic error handler is how they become one wrong one.
 */
sealed interface PurchaseOutcome {

    /**
     * Pro is active. [acknowledgementPending] is `true` when the grant landed but Play has not yet
     * confirmed it; Pro stays, one non-blocking note is shown, and the retry is queued.
     */
    data class Purchased(val acknowledgementPending: Boolean) : PurchaseOutcome

    /**
     * Nothing was charged and nothing was granted. Covers the user leaving Play's sheet and a flow
     * that failed before settling; the sheet stays open at the price.
     */
    data object NotCompleted : PurchaseOutcome

    /** Play reported a purchase but no entitlement was granted. Not Pro, not a second charge. */
    data object Unconfirmed : PurchaseOutcome

    /** No price was shown in this session, so no purchase was launched (`DEC-bill-06`). */
    data object PriceUnavailable : PurchaseOutcome

    /** Play is absent, disabled, or the service could not be reached. The notebook is untouched. */
    data object BillingUnavailable : PurchaseOutcome
}

private fun PlayKilnResult.Reason.toPurchaseOutcome(): PurchaseOutcome = when (this) {
    PlayKilnResult.Reason.NOT_AVAILABLE -> PurchaseOutcome.BillingUnavailable
    PlayKilnResult.Reason.NOT_CONFIGURED -> PurchaseOutcome.BillingUnavailable
    PlayKilnResult.Reason.POLICY_BLOCKED -> PurchaseOutcome.BillingUnavailable
    PlayKilnResult.Reason.NETWORK -> PurchaseOutcome.BillingUnavailable
    PlayKilnResult.Reason.NO_CONSENT -> PurchaseOutcome.NotCompleted
    PlayKilnResult.Reason.UNKNOWN -> PurchaseOutcome.NotCompleted
}

/**
 * The cached verified answer, as one value.
 *
 * [verifiedEntitlement] is `PRO` or `FREE` and never `UNKNOWN_OFFLINE` — an offline reading is not a
 * fact about the purchase, so storing it would launder a network failure into a tier.
 */
data class CachedEntitlement(
    val verifiedEntitlement: Entitlement = Entitlement.FREE,
    val verifiedAtMillis: Long? = null,
    val acknowledgementPending: Boolean = false,
)

/**
 * Where the verified answer survives process death.
 *
 * An interface so a test or a preview never names DataStore, and so this class's rules are exercised
 * on a plain JVM object. It is `suspend` because the shipped implementation is DataStore, and
 * blocking a disk read on whatever thread constructed a view model is how a cold start stalls.
 */
interface EntitlementCache {
    suspend fun read(): CachedEntitlement
    suspend fun write(cached: CachedEntitlement)
}

/** Process-lifetime [EntitlementCache]: correct for tests and previews, not for a shipped install. */
class InMemoryEntitlementCache(
    initial: CachedEntitlement = CachedEntitlement(),
) : EntitlementCache {

    private var cached: CachedEntitlement = initial

    override suspend fun read(): CachedEntitlement = cached

    override suspend fun write(cached: CachedEntitlement) {
        this.cached = cached
    }
}
