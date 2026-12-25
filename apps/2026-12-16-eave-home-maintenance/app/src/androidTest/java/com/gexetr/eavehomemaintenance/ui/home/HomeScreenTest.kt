package com.gexetr.eavehomemaintenance.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.DueTask
import com.gexetr.eavehomemaintenance.domain.StoreRecovery
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(
        assetCount: Int = 1,
        assetLimitReached: Boolean = false,
    ): HomeUiState {
        val assets = (1..assetCount).map { index ->
            HomeAssetUi(
                id = "a$index",
                name = if (index == 1) "Kitchen fridge" else "Asset $index",
                typeLabel = "Appliance",
                make = "Nordic",
                model = "Fresh 400",
                serial = "FR-2291-88413",
                warrantyEnd = "2027-04-18",
                nextDueDate = LocalDate.now().plusDays(5),
                nextTaskLabel = "Replace water filter",
                nextDueStatus = DueStatus.DUE_SOON,
                entryCount = 1,
            )
        }
        return HomeUiState(
            isLoaded = true,
            homeLabel = "Maple Street House",
            assets = assets,
            dueTasks = listOf(
                DueTask(
                    id = "i1",
                    assetId = "a1",
                    assetName = "Kitchen fridge",
                    taskLabel = "Replace water filter",
                    dueDate = LocalDate.now().plusDays(5),
                ),
            ),
            overdueCount = 0,
            dueSoonCount = 1,
            entriesCount = 1,
            dueSoonDays = 30,
            assetLimitReached = assetLimitReached,
        )
    }

    @Test
    fun homeShowsSectionsAndRoutesAddAndAssetClicks() {
        var addClicked = false
        var openedAsset: String? = null
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = sampleState(),
                    isUnlocked = true,
                    hapticsEnabled = false,
                    onOpenAsset = { openedAsset = it },
                    onAddAsset = { addClicked = true },
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithTag("home_root").assertExists()
        composeRule.onNodeWithTag("due_task_i1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("asset_card_a1").performScrollTo().assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals("a1", openedAsset) }

        composeRule.onNodeWithTag("add_asset").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(addClicked) }
    }

    @Test
    fun freeLimitRoutesAddToUnlockAndShowsNotice() {
        var addClicked = false
        var unlockClicked = false
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = sampleState(assetCount = 1, assetLimitReached = true),
                    isUnlocked = false,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = { addClicked = true },
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = { unlockClicked = true },
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithTag("free_limit_notice").performScrollTo().assertExists()
        composeRule.onNodeWithTag("add_asset").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertTrue(unlockClicked)
            assertFalse(addClicked)
        }
    }

    @Test
    fun emptyAssetsStateIsShownWithAddAction() {
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(isLoaded = true),
                    isUnlocked = false,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = {},
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithTag("home_empty_state").assertExists()
    }

    private fun text(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun corruptRecoveryOffersRestoreAndConfirmedStartFresh() {
        var restored = false
        var startedFresh = false
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = sampleState().copy(
                        recovery = StoreRecovery.CorruptQuarantined("ledger-corrupt-1.json"),
                    ),
                    isUnlocked = true,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = {},
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                    onRestoreFromQuarantine = { restored = true },
                    onStartFresh = { startedFresh = true },
                )
            }
        }

        composeRule.onNodeWithTag("recovery_panel").performScrollTo().assertExists()
        composeRule.onNodeWithTag("recovery_restore").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(restored) }

        composeRule.onNodeWithTag("recovery_start_fresh").performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.home_recovery_start_fresh_confirm_title)).assertExists()
        composeRule.runOnIdle { assertFalse(startedFresh) }
        composeRule.onNode(
            hasText(text(R.string.home_recovery_start_fresh)) and hasAnyAncestor(isDialog()),
        ).performClick()
        composeRule.runOnIdle { assertTrue(startedFresh) }
    }

    @Test
    fun futureSchemaRecoveryBlocksResetAndAllowsDismiss() {
        var dismissed = false
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = sampleState().copy(
                        recovery = StoreRecovery.FutureSchemaVersion(
                            version = 99,
                            preservedFileName = "ledger-v99.json",
                        ),
                    ),
                    isUnlocked = true,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = {},
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                    onDismissRecovery = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("recovery_panel").performScrollTo().assertExists()
        composeRule.onNodeWithTag("recovery_restore").assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.home_recovery_dismiss)).performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue(dismissed) }
    }

    @Test
    fun searchFilterAndSortCallbacksAreWired() {
        var query: String? = null
        var filter: HomeFilter? = null
        var sort: HomeSort? = null
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = sampleState(),
                    isUnlocked = true,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = {},
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                    onQueryChange = { query = it },
                    onFilterChange = { filter = it },
                    onSortChange = { sort = it },
                )
            }
        }

        composeRule.onNodeWithTag("home_search").performScrollTo().performTextInput("fridge")
        composeRule.runOnIdle { assertEquals("fridge", query) }

        composeRule.onNodeWithText(text(R.string.home_filter_overdue)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(HomeFilter.OVERDUE, filter) }

        composeRule.onNodeWithTag("home_sort").performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.home_sort_warranty)).performClick()
        composeRule.runOnIdle { assertEquals(HomeSort.WARRANTY, sort) }
    }

    @Test
    fun filteredEmptyStateReplacesFirstRunEmptyState() {
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = HomeUiState(isLoaded = true, query = "no-match"),
                    isUnlocked = false,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = {},
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithTag("home_filtered_empty_state").performScrollTo().assertExists()
        composeRule.onNodeWithTag("home_empty_state").assertDoesNotExist()
    }

    @Test
    fun logServicePickerRoutesSelectedAsset() {
        var loggedAsset: String? = null
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = sampleState(),
                    isUnlocked = true,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = {},
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                    onLogService = { loggedAsset = it },
                )
            }
        }

        composeRule.onNodeWithTag("home_log_service").performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.home_log_service_pick_asset)).assertExists()
        composeRule.onNode(
            hasText("Kitchen fridge") and hasAnyAncestor(isDialog()),
        ).performClick()
        composeRule.runOnIdle { assertEquals("a1", loggedAsset) }
    }

    @Test
    fun startFreshDialogSurvivesStateRestoration() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            PlayKilnTheme(darkTheme = false) {
                HomeScreen(
                    state = sampleState().copy(
                        recovery = StoreRecovery.CorruptQuarantined("ledger-corrupt-1.json"),
                    ),
                    isUnlocked = true,
                    hapticsEnabled = false,
                    onOpenAsset = {},
                    onAddAsset = {},
                    onOpenReminders = {},
                    onOpenExport = {},
                    onOpenUnlock = {},
                    onSettingsClick = {},
                    onAboutClick = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithTag("recovery_start_fresh").performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.home_recovery_start_fresh_confirm_title)).assertExists()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText(text(R.string.home_recovery_start_fresh_confirm_title)).assertExists()
    }
}
