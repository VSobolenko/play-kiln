package com.gexetr.barstock.di

import android.app.Activity
import android.content.Context
import com.gexetr.barstock.BuildConfig
import com.gexetr.barstock.data.DataStoreSettingsStore
import com.gexetr.barstock.data.ReviewPromptStore
import com.gexetr.barstock.data.db.BarstockDatabase
import com.gexetr.barstock.data.ledger.Reconciliation
import com.gexetr.barstock.data.repo.ExecutionRepository
import com.gexetr.barstock.data.repo.InventoryRepository
import com.gexetr.barstock.data.repo.JobRepository
import com.gexetr.barstock.data.repo.NotebookRepository
import com.gexetr.barstock.data.repo.PlanRepository
import com.gexetr.barstock.data.repo.PlanSnapshotSettings
import com.gexetr.barstock.data.pro.DataStoreEntitlementCache
import com.gexetr.barstock.domain.pro.EntitlementRepository
import com.gexetr.barstock.domain.pro.ProPurchaseController
import com.gexetr.barstock.domain.settings.SettingsStore
import com.gexetr.capability.billing.BillingController
import com.gexetr.capability.billing.Entitlements
import com.gexetr.capability.billing.FakeBillingController
import com.gexetr.capability.billing.PlayBillingController
import java.lang.ref.WeakReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The one place the object graph is built.
 *
 * There is no dependency-injection framework in this slot on purpose: the graph is eight objects
 * deep at most, every one of them has a single implementation, and a framework would add a
 * compile-time processor and a generated graph to a build that has to stay small and fast. Every
 * ViewModel receives this container and nothing else, so a test can build the same graph over an
 * in-memory database.
 *
 * [attachActivity] exists because the Play purchase flow needs a live `Activity` while the billing
 * controller is constructed by the application. The reference is weak so a finished activity is
 * never kept alive by the billing client, and a null answer is a `NOT_AVAILABLE` failure rather
 * than a crash.
 */
class AppContainer private constructor(private val appContext: Context) {

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BarstockDatabase = BarstockDatabase.create(appContext)

    /**
     * The notebook surface, owned here so a screen receives an interface rather than constructing a
     * Room-backed class itself: `ui/` may depend only on `domain/` and never on `data/`.
     */
    val notebookRepository: com.gexetr.barstock.domain.repo.NotebookRepository =
        com.gexetr.barstock.data.repo.NotebookRepository(database)

    val settingsStore: SettingsStore = DataStoreSettingsStore(appContext)

    val jobRepository: JobRepository = JobRepository(
        database = database,
        planSettings = { currentPlanSettings() },
    )

    val planRepository: PlanRepository = PlanRepository(database, jobRepository)

    val inventoryRepository: InventoryRepository = InventoryRepository(database)

    val executionRepository: ExecutionRepository = ExecutionRepository(database)

    val reconciliation: Reconciliation = Reconciliation(database)


    private var activityRef: WeakReference<Activity>? = null

    /**
     * Debug builds answer as a shop that already owns Pro, because the purchase flow cannot be
     * exercised on a device without a published listing and a Play product. The capability's own
     * [FakeBillingController] is the factory's established shape for this — the same class a test
     * or a preview uses — so nothing here re-implements entitlement rules, and a release build
     * (`BuildConfig.DEBUG == false`) always talks to Play.
     */
    private val billing: BillingController =
        if (BuildConfig.DEBUG) {
            FakeBillingController(
                seedEntitlements = Entitlements.EMPTY.granting(
                    EntitlementRepository.PRO_LIFETIME.key(),
                    asSubscription = false,
                ),
            )
        } else {
            PlayBillingController(
                context = appContext,
                activityProvider = { activityRef?.get() },
            )
        }

    val entitlements: EntitlementRepository =
        EntitlementRepository(billing, DataStoreEntitlementCache(appContext))

    /** One purchase flow for the whole app; every paywall reads this, none owns its own. */
    val proPurchase: ProPurchaseController = ProPurchaseController(entitlements, appScope)

    val reviewPromptStore: ReviewPromptStore = ReviewPromptStore(appContext)

    /** Called by the activity in `onCreate`/`onResume`; a stale reference is weak and self-clearing. */
    fun attachActivity(activity: Activity?) {
        activityRef = activity?.let { WeakReference(it) }
    }

    /**
     * Starts the work that must not block the first frame: the cached entitlement (a shop that
     * bought Pro sees Pro before Play is asked), then a background connect that verifies it.
     */
    fun start() {
        appScope.launch {
            entitlements.loadCachedState()
            entitlements.connect()
        }
    }

    private suspend fun currentPlanSettings(): PlanSnapshotSettings {
        val settings = settingsStore.settings.first()
        return PlanSnapshotSettings(
            kerfNm = settings.activeKerfNm,
            trimStartNm = settings.defaultTrimStartNm,
            trimEndNm = settings.defaultTrimEndNm,
            precision = settings.displayPrecision,
            objective = settings.objective,
            minReusableNm = settings.minReusableNm
        )
    }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun from(context: Context): AppContainer {
            val existing = instance
            if (existing != null) return existing
            return synchronized(this) {
                instance ?: AppContainer(context.applicationContext).also { instance = it }
            }
        }

    }
}
