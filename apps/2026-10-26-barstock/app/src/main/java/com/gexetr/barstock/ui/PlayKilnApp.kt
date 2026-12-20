package com.gexetr.barstock.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.gexetr.barstock.R
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.ui.about.AboutScreen
import com.gexetr.barstock.ui.common.WorkflowStage
import com.gexetr.barstock.ui.history.HistoryRoute
import com.gexetr.barstock.ui.home.HomeRoute
import com.gexetr.barstock.ui.inventory.InventoryRoute
import com.gexetr.barstock.ui.jobdetail.JobDetailRoute
import com.gexetr.barstock.ui.jobs.JobsRoute
import com.gexetr.barstock.ui.materials.MaterialsRoute
import com.gexetr.barstock.ui.parts.PartsRoute
import com.gexetr.barstock.ui.plan.PlanRoute
import com.gexetr.barstock.ui.reconcile.ReconcileRoute
import com.gexetr.barstock.ui.report.ReportRoute
import com.gexetr.barstock.ui.settings.SettingsRoute
import com.gexetr.barstock.ui.stock.StockRoute
import com.gexetr.barstock.ui.ticket.TicketRoute
import kotlinx.serialization.Serializable

@Serializable
private data object HomeDestination : NavKey

@Serializable
private data object AboutDestination : NavKey

@Serializable
private data object SettingsDestination : NavKey

@Serializable
private data object JobsDestination : NavKey

@Serializable
private data object InventoryDestination : NavKey

@Serializable
private data object HistoryDestination : NavKey

@Serializable
private data object MaterialsDestination : NavKey

@Serializable
private data class JobDestination(val jobId: String) : NavKey

@Serializable
private data class PartsDestination(val jobId: String) : NavKey

@Serializable
private data class StockDestination(val jobId: String) : NavKey

@Serializable
private data class PlanDestination(val jobId: String) : NavKey

@Serializable
private data class TicketDestination(val jobId: String) : NavKey

@Serializable
private data class ReconcileDestination(val jobId: String) : NavKey

@Serializable
private data class ReportDestination(val jobId: String) : NavKey

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun PlayKilnApp(container: AppContainer, hapticsEnabled: Boolean = true) {
    val backStack: NavBackStack<NavKey> = rememberNavBackStack(HomeDestination)
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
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
                        container = container,
                        onOpenJob = { backStack.push(JobDestination(it)) },
                        onOpenTicket = { backStack.push(TicketDestination(it)) },
                        onOpenInventory = { backStack.push(InventoryDestination) },
                        onOpenHistory = { backStack.push(HistoryDestination) },
                        onOpenSettings = { backStack.push(SettingsDestination) },
                        onOpenNewJob = { backStack.push(JobDestination(it)) },
                    )
                }
                entry<JobsDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    JobsRoute(
                        container = container,
                        onOpenJob = { backStack.push(JobDestination(it)) },
                        onCreateJob = { newJobId -> backStack.push(JobDestination(newJobId)) },
                    )
                }
                entry<JobDestination>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                    JobDetailRoute(
                        container = container,
                        jobId = key.jobId,
                        onBack = { backStack.pop() },
                        onOpenStage = { stage -> backStack.openStage(key.jobId, stage) },
                        onDeleted = { backStack.pop() },
                        onDuplicated = { backStack.push(JobDestination(it)) },
                    )
                }
                entry<PartsDestination>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                    PartsRoute(
                        container = container,
                        jobId = key.jobId,
                        onBack = { backStack.pop() },
                        onContinue = { backStack.push(StockDestination(key.jobId)) },
                        onOpenMaterials = { backStack.push(MaterialsDestination) },
                    )
                }
                entry<StockDestination>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                    StockRoute(
                        container = container,
                        jobId = key.jobId,
                        onBack = { backStack.pop() },
                        onNext = { backStack.push(PlanDestination(key.jobId)) },
                        onOpenInventory = { backStack.push(InventoryDestination) },
                    )
                }
                entry<PlanDestination>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                    PlanRoute(
                        container = container,
                        jobId = key.jobId,
                        onBack = { backStack.pop() },
                        onNext = { backStack.push(TicketDestination(key.jobId)) },
                    )
                }
                entry<TicketDestination>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                    TicketRoute(
                        container = container,
                        jobId = key.jobId,
                        onBack = { backStack.pop() },
                        onOpenReconcile = { backStack.push(ReconcileDestination(key.jobId)) },
                        onOpenReport = { backStack.push(ReportDestination(key.jobId)) },
                        onFinished = { backStack.push(ReconcileDestination(key.jobId)) },
                        onAbandoned = { backStack.pop() },
                    )
                }
                entry<ReconcileDestination>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                    ReconcileRoute(
                        container = container,
                        jobId = key.jobId,
                        onBack = { backStack.pop() },
                        onDone = {
                            // The report is what follows a reconciliation; leaving the reconcile
                            // destination under it put a "nothing to reconcile" screen on the path
                            // back, so it is replaced instead of pushed.
                            backStack.replace(ReportDestination(key.jobId))
                        },
                    )
                }
                entry<ReportDestination>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                    ReportRoute(container = container, jobId = key.jobId, onBack = { backStack.pop() })
                }
                entry<InventoryDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    InventoryRoute(container = container, onBack = { backStack.pop() })
                }
                entry<HistoryDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    HistoryRoute(
                        container = container,
                        onBack = { backStack.pop() },
                        onOpenReport = { backStack.push(ReportDestination(it)) },
                    )
                }
                entry<MaterialsDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    MaterialsRoute(container = container, onBack = { backStack.pop() })
                }
                entry<AboutDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    AboutScreen(onBack = { backStack.pop() })
                }
                entry<SettingsDestination>(metadata = ListDetailSceneStrategy.detailPane()) {
                    SettingsRoute(onBack = { backStack.pop() })
                }
            },
        )
    }
}

private fun NavBackStack<NavKey>.openStage(jobId: String, stage: WorkflowStage) {
    when (stage) {
        WorkflowStage.DETAILS -> pop()
        WorkflowStage.PARTS -> push(PartsDestination(jobId))
        WorkflowStage.STOCK -> push(StockDestination(jobId))
        WorkflowStage.PLAN -> push(PlanDestination(jobId))
        WorkflowStage.TICKET -> push(TicketDestination(jobId))
        WorkflowStage.RECONCILE -> push(ReconcileDestination(jobId))
        WorkflowStage.REPORT -> push(ReportDestination(jobId))
    }
}

private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeLastOrNull()
}

private fun NavBackStack<NavKey>.push(destination: NavKey) {
    if (lastOrNull() != destination) add(destination)
}

/** Swaps the current destination for [destination], so "back" never returns to the stage it replaced. */
private fun NavBackStack<NavKey>.replace(destination: NavKey) {
    if (lastOrNull() == destination) return
    if (size > 1) removeLastOrNull()
    if (lastOrNull() != destination) add(destination)
}

@Composable
private fun DetailPlaceholder() {
    Text(
        text = stringResource(R.string.home_pick_section),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
