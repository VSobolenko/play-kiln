package com.gexetr.barstock.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import com.gexetr.barstock.MainActivity
import com.gexetr.barstock.R
import org.junit.Rule
import org.junit.Test

/**
 * The app's navigation, driven on the real activity, one flow per test.
 *
 * The owner's job starts on the home screen and every later stage (parts, stock, plan, ticket,
 * reconcile, report) hangs off the job detail screen, so these tests prove the app is walkable:
 * a job can be created and opened, inventory and history open, and settings opens and comes back.
 * The solver's arithmetic is not this file's subject; the unit tests under `app/src/test` own it.
 */
class JourneyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int): String = composeRule.activity.getString(id)

    private fun waitFor(id: Int) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text(id)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun createAJobAndOpenItsDetailScreen() {
        composeRule.onNodeWithText(text(R.string.home_quick_actions)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.home_create_job)).assertIsDisplayed().performClick()

        composeRule.onNodeWithText(text(R.string.job_name_label)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.job_name_label))
            .performTextInput("Journey " + System.currentTimeMillis())
        composeRule.onNodeWithText(text(R.string.action_confirm)).performClick()

        waitFor(R.string.job_step_parts)
        composeRule.onNodeWithText(text(R.string.job_step_parts)).assertIsDisplayed()
    }

    @Test
    fun openInventoryAndReturnHome() {
        composeRule.onNodeWithText(text(R.string.nav_inventory)).assertIsDisplayed().performClick()
        waitFor(R.string.inventory_title)
        composeRule.onNodeWithText(text(R.string.inventory_title)).assertIsDisplayed()

        Espresso.pressBack()
        waitFor(R.string.home_quick_actions)
        composeRule.onNodeWithText(text(R.string.home_quick_actions)).assertIsDisplayed()
    }

    @Test
    fun openHistoryAndReturnHome() {
        composeRule.onNodeWithText(text(R.string.nav_history)).assertIsDisplayed().performClick()
        waitFor(R.string.history_title)
        composeRule.onNodeWithText(text(R.string.history_title)).assertIsDisplayed()

        Espresso.pressBack()
        waitFor(R.string.home_quick_actions)
        composeRule.onNodeWithText(text(R.string.home_quick_actions)).assertIsDisplayed()
    }

    @Test
    fun openSettingsAndReturnHome() {
        composeRule.onNodeWithText(text(R.string.nav_settings)).assertIsDisplayed().performClick()
        waitFor(R.string.settings_title)
        composeRule.onNodeWithText(text(R.string.settings_title)).assertIsDisplayed()

        Espresso.pressBack()
        waitFor(R.string.home_quick_actions)
        composeRule.onNodeWithText(text(R.string.home_quick_actions)).assertIsDisplayed()
    }
}
