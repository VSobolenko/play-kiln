package com.gexetr.eavehomemaintenance.ui.unlock

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Unlock screen truthfulness: free-tier copy, no hardcoded price, retry and restore actions. */
class UnlockScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    @Test
    fun lockedWithoutPlayPriceUsesNeutralCheckoutCopyAndWiresActions() {
        var purchases = 0
        var restores = 0
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                UnlockScreen(
                    isUnlocked = false,
                    availability = CapabilityAvailability.READY,
                    priceLabel = null,
                    message = null,
                    busy = false,
                    onPurchase = { purchases++ },
                    onRestore = { restores++ },
                    onDismissMessage = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(text(R.string.unlock_price_fallback)).assertExists()
        composeRule.onNodeWithText(text(R.string.unlock_feature_assets_title)).assertExists()
        composeRule.onNodeWithText(text(R.string.unlock_feature_photos_title)).assertExists()
        composeRule.onNodeWithText(text(R.string.unlock_purchase_action_no_price))
            .performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, purchases) }

        composeRule.onNodeWithText(text(R.string.unlock_restore_action))
            .performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, restores) }
    }

    @Test
    fun unavailableStoreShowsRetryWithoutUnlocking() {
        var retries = 0
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                UnlockScreen(
                    isUnlocked = false,
                    availability = CapabilityAvailability.FAILED,
                    priceLabel = null,
                    message = null,
                    busy = false,
                    onPurchase = {},
                    onRestore = {},
                    onDismissMessage = {},
                    onBack = {},
                    onRetry = { retries++ },
                )
            }
        }

        composeRule.onNodeWithText(text(R.string.unlock_status_unavailable)).assertExists()
        composeRule.onNodeWithText(text(R.string.unlock_retry_action)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun unlockedHidesPurchaseControls() {
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                UnlockScreen(
                    isUnlocked = true,
                    availability = CapabilityAvailability.READY,
                    priceLabel = "$6.99",
                    message = null,
                    busy = false,
                    onPurchase = {},
                    onRestore = {},
                    onDismissMessage = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(text(R.string.unlock_owned_title)).assertExists()
        composeRule.onNodeWithText(text(R.string.unlock_restore_action)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.unlock_purchase_action, "$6.99")).assertDoesNotExist()
    }
}
