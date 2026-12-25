package com.gexetr.eavehomemaintenance.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.BillingService
import com.gexetr.eavehomemaintenance.ui.about.AboutScreen
import com.gexetr.eavehomemaintenance.ui.asset.AssetEditRoute
import com.gexetr.eavehomemaintenance.ui.asset.AssetRoute
import com.gexetr.eavehomemaintenance.ui.entry.EntryEditRoute
import com.gexetr.eavehomemaintenance.ui.export.ExportRoute
import com.gexetr.eavehomemaintenance.ui.home.HomeRoute
import com.gexetr.eavehomemaintenance.ui.reminders.RemindersRoute
import com.gexetr.eavehomemaintenance.ui.settings.SettingsRoute
import com.gexetr.eavehomemaintenance.ui.unlock.UnlockRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * The destinations, as Navigation 3 keys.
 *
 * `@Serializable` and `NavKey` are what `rememberNavBackStack` requires: it stores the back stack
 * through Navigation 3's own serializer rather than a hand-rolled `listSaver`. The host owning the
 * back stack is what keeps `NavDisplay`'s transitions, predictive-back continuity and scene
 * strategies live — see `.cursor/rules/ui-ux-baseline.mdc`.
 *
 * Note the library's exact shape, because it is not the one a hand-rolled back stack suggests:
 * `rememberNavBackStack` is **not** generic and returns `NavBackStack<NavKey>` (Navigation 3 1.1.7;
 * Google's own recipes only get a narrower element type by declaring their own overload — see
 * `recipes/conditional.md` in the vendored Navigation 3 skill). So the entries below are typed by the
 * `entryProvider` DSL rather than by a `when` over the stack: each `entry<T>` states its own key type,
 * which is what keeps a destination's payload strongly typed without an `else` branch swallowing a
 * case nobody handled.
 */
@Serializable
private data object HomeDestination : NavKey

@Serializable
private data class AssetDestination(val assetId: String) : NavKey

@Serializable
private data class AssetEditDestination(val assetId: String?) : NavKey

@Serializable
private data class EntryEditDestination(
    val assetId: String,
    val entryId: String?,
) : NavKey

@Serializable
private data object RemindersDestination : NavKey

@Serializable
private data object ExportDestination : NavKey

@Serializable
private data object UnlockDestination : NavKey

@Serializable
private data object AboutDestination : NavKey

@Serializable
private data object SettingsDestination : NavKey

/**
 * The app shell.
 *
 * One shared [BillingService] is created from the composition root and owned by the shell, so every
 * screen observes the same entitlement and the Play connection is opened once for the process's
 * composition. The service is shut down when the shell leaves composition; `initialize` is itself
 * idempotent, so a configuration-change recreation reconnects safely and refreshes the localized
 * price.
 *
 * The list-detail strategy is what makes the form factor matter. Below its own breakpoint a
 * destination fills the window exactly as it always did; above it, Home stays in the leading pane
 * while the opened section appears beside it instead of replacing it. Without a strategy the same
 * back stack renders one stretched column on a tablet, which is the defect this rule exists for.
 *
 * [hapticsEnabled] is passed down rather than read here: the preference is owned by the settings
 * store and hoisted by the activity, so the shell stays a function of its arguments and its previews
 * need no DataStore.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun PlayKilnApp(
    hapticsEnabled: Boolean = false,
    deepLink: DeepLinkRequest? = null,
    onDeepLinkHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val appContainer = LocalAppContainer.current
    val billing: BillingService = remember(appContainer, context) {
        appContainer.newBilling { context.findActivity() }
    }
    val isUnlocked by billing.isUnlocked.collectAsStateWithLifecycle()

    LaunchedEffect(billing) {
        billing.initialize()
    }
    LaunchedEffect(appContainer) {
        withContext(Dispatchers.IO) {
            runCatching { appContainer.photos.cleanupOrphans(appContainer.ledger.load()) }
        }
    }
    DisposableEffect(billing) {
        onDispose { billing.shutdown() }
    }

    val backStack: NavBackStack<NavKey> = rememberNavBackStack(HomeDestination)
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()

    // A tapped reminder notification opens the owning asset with Home beneath it. A deleted or
    // unknown asset resolves to Home rather than a blank detail pane.
    LaunchedEffect(deepLink) {
        val request = deepLink ?: return@LaunchedEffect
        val assetId = resolveDeepLinkAsset(request, appContainer.ledger)
        while (backStack.isNotEmpty()) backStack.removeLastOrNull()
        backStack.add(HomeDestination)
        if (assetId != null) backStack.add(AssetDestination(assetId))
        onDeepLinkHandled()
    }

    // Without this Surface nothing between the window and `NavDisplay` provides a content colour, so
    // `LocalContentColor` keeps Compose's default `Color.Black` and every default-coloured Text/Icon
    // is invisible when the window background is dark. `Surface` sets
    // `contentColor = contentColorFor(containerColor)`, and this `background` yields `onBackground`.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.pop() },
            sceneStrategies = listOf(listDetailStrategy),
            entryProvider = entryProvider {
                entry<HomeDestination>(
                    metadata = ListDetailSceneStrategy.listPane(
                        detailPlaceholder = { DetailPlaceholder() },
                    ),
                ) {
                    HomeRoute(
                        onOpenAsset = { assetId ->
                            backStack.push(AssetDestination(assetId))
                        },
                        onAddAsset = {
                            backStack.push(AssetEditDestination(assetId = null))
                        },
                        onOpenReminders = {
                            backStack.push(RemindersDestination)
                        },
                        onOpenExport = {
                            backStack.push(ExportDestination)
                        },
                        onOpenUnlock = {
                            backStack.push(UnlockDestination)
                        },
                        onNavigateToSettings = {
                            backStack.push(SettingsDestination)
                        },
                        onNavigateToAbout = {
                            backStack.push(AboutDestination)
                        },
                        isUnlocked = isUnlocked,
                        hapticsEnabled = hapticsEnabled,
                    )
                }

                entry<AssetDestination>(metadata = ListDetailSceneStrategy.detailPane()) { destination ->
                    AssetRoute(
                        assetId = destination.assetId,
                        isUnlocked = isUnlocked,
                        onBack = { backStack.pop() },
                        onEditAsset = { assetId ->
                            backStack.push(AssetEditDestination(assetId = assetId))
                        },
                        onAddEntry = { assetId ->
                            backStack.push(EntryEditDestination(assetId = assetId, entryId = null))
                        },
                        onEditEntry = { assetId, entryId ->
                            backStack.push(EntryEditDestination(assetId = assetId, entryId = entryId))
                        },
                        onOpenUnlock = {
                            backStack.push(UnlockDestination)
                        },
                    )
                }

                entry<AssetEditDestination>(metadata = ListDetailSceneStrategy.detailPane()) { destination ->
                    AssetEditRoute(
                        assetId = destination.assetId,
                        isUnlocked = isUnlocked,
                        onBack = { backStack.pop() },
                        onSaved = { savedId ->
                            backStack.removeAll {
                                it is AssetEditDestination || it is EntryEditDestination
                            }
                            if (backStack.none { it is AssetDestination && it.assetId == savedId }) {
                                backStack.add(AssetDestination(savedId))
                            }
                        },
                        onOpenUnlock = {
                            backStack.push(UnlockDestination)
                        },
                    )
                }

                entry<EntryEditDestination>(metadata = ListDetailSceneStrategy.detailPane()) { destination ->
                    EntryEditRoute(
                        assetId = destination.assetId,
                        entryId = destination.entryId,
                        isUnlocked = isUnlocked,
                        onOpenUnlock = {
                            backStack.push(UnlockDestination)
                        },
                        onBack = { backStack.pop() },
                    )
                }

                entry<RemindersDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    RemindersRoute(
                        isUnlocked = isUnlocked,
                        onBack = { backStack.pop() },
                        onOpenAsset = { assetId ->
                            backStack.push(AssetDestination(assetId))
                        },
                        onOpenUnlock = {
                            backStack.push(UnlockDestination)
                        },
                    )
                }

                entry<ExportDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    ExportRoute(
                        onBack = { backStack.pop() },
                        isUnlocked = isUnlocked,
                        onOpenUnlock = {
                            backStack.push(UnlockDestination)
                        },
                        entitlement = { billing.isUnlocked.value },
                    )
                }

                entry<UnlockDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    UnlockRoute(
                        onBack = { backStack.pop() },
                        billing = billing,
                    )
                }

                entry<AboutDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    AboutScreen(onBack = { backStack.pop() })
                }

                entry<SettingsDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    SettingsRoute(
                        onBack = { backStack.pop() },
                        billing = billing,
                        onOpenUnlock = {
                            backStack.push(UnlockDestination)
                        },
                        onOpenAbout = {
                            backStack.push(AboutDestination)
                        },
                        onDeletedAllData = {
                            while (backStack.isNotEmpty()) backStack.removeLastOrNull()
                            backStack.add(HomeDestination)
                        },
                    )
                }
            },
        )
    }
}

/** One pop, and only when there is something to pop. */
private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeLastOrNull()
}

/** One push, and never a duplicate of the destination already on top. */
private fun NavBackStack<NavKey>.push(destination: NavKey) {
    if (lastOrNull() != destination) add(destination)
}

/** Resolves the hosting Activity so Play Billing and In-App Review can use the live window. */
internal fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/** The leading pane's own words for "nothing is open yet", shown only on a wide window. */
@Composable
private fun DetailPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.eave_detail_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
