package com.gexetr.eavehomemaintenance.ui.settings

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.ThemeMode
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Settings wiring: theme toggle, purchase restore/retry, notification settings, delete-all confirm. */
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun settingsRoutesThemePurchaseNotificationsAndConfirmedDeleteAll() {
        var theme: ThemeMode? = null
        var restores = 0
        var retries = 0
        var openedNotificationSettings = 0
        var deletedAll = 0
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                SettingsScreen(
                    settings = AppSettings(),
                    onBack = {},
                    onThemeModeChange = { theme = it },
                    onHapticsChange = {},
                    onConfirmBeforeDeleteChange = {},
                    onDueSoonDaysChange = {},
                    onRateApp = {},
                    isUnlocked = false,
                    billingUnavailable = true,
                    priceLabel = null,
                    onRestorePurchase = { restores++ },
                    onRetryBilling = { retries++ },
                    onOpenUnlock = {},
                    notificationsAllowed = false,
                    onOpenNotificationSettings = { openedNotificationSettings++ },
                    onDeleteAllLocalData = { deletedAll++ },
                    onOpenAbout = {},
                )
            }
        }

        composeRule.onNodeWithText(text(R.string.settings_theme_dark)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(ThemeMode.DARK, theme) }

        composeRule.onNodeWithText(text(R.string.settings_purchase_status_free))
            .performScrollTo().assertExists()
        composeRule.onNodeWithText(text(R.string.settings_purchase_restore_title))
            .performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, restores) }

        composeRule.onNodeWithText(text(R.string.settings_purchase_retry_title))
            .performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }

        composeRule.onNodeWithText(text(R.string.settings_notifications_open_title))
            .performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, openedNotificationSettings) }

        composeRule.onNodeWithText(text(R.string.settings_delete_all_title))
            .performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.settings_delete_all_confirm_title)).assertExists()
        composeRule.onNode(
            hasText(text(R.string.settings_delete_all_confirm_action)) and hasAnyAncestor(isDialog()),
        ).performClick()
        composeRule.runOnIdle { assertEquals(1, deletedAll) }
    }
}
