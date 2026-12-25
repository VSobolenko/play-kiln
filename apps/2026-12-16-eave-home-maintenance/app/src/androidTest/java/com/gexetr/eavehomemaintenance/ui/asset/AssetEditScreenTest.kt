package com.gexetr.eavehomemaintenance.ui.asset

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Unsaved-changes guard on the asset editor's Up/Back action. */
class AssetEditScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun setDirtyEditor(onBack: () -> Unit = {}, onDiscard: () -> Unit = {}) {
        composeRule.setContent {
            PlayKilnTheme(darkTheme = false) {
                AssetEditScreen(
                    state = AssetEditUiState(
                        loaded = true,
                        isNew = true,
                        name = "Fridge",
                        hasUnsavedChanges = true,
                    ),
                    isUnlocked = true,
                    onBack = onBack,
                    onNameChange = {},
                    onTypeChange = {},
                    onMakeChange = {},
                    onModelChange = {},
                    onSerialChange = {},
                    onInstallDateChange = {},
                    onWarrantyEndChange = {},
                    onTakePhoto = {},
                    onPickGallery = {},
                    onRemovePhoto = {},
                    onAddInterval = {},
                    onRemoveInterval = {},
                    onIntervalTaskChange = { _, _ -> },
                    onIntervalMonthsChange = { _, _ -> },
                    onIntervalMonthsPreset = { _, _ -> },
                    onIntervalLastDoneChange = { _, _ -> },
                    onSave = {},
                    onOpenUnlock = {},
                    onDiscardAndLeave = onDiscard,
                )
            }
        }
    }

    @Test
    fun dirtyBackAsksBeforeDiscardingAndKeepEditingStays() {
        var backCalled = false
        var discarded = false
        setDirtyEditor(onBack = { backCalled = true }, onDiscard = { discarded = true })

        composeRule.onNodeWithContentDescription(text(R.string.component_back)).performClick()
        composeRule.onNodeWithText(text(R.string.unsaved_changes_title)).assertExists()
        composeRule.runOnIdle {
            assertFalse(backCalled)
            assertFalse(discarded)
        }

        composeRule.onNodeWithText(text(R.string.action_keep_editing)).performClick()
        composeRule.onNodeWithText(text(R.string.unsaved_changes_title)).assertDoesNotExist()
        composeRule.runOnIdle { assertFalse(discarded) }
    }

    @Test
    fun discardLeavesTheEditor() {
        var discarded = false
        setDirtyEditor(onDiscard = { discarded = true })

        composeRule.onNodeWithContentDescription(text(R.string.component_back)).performClick()
        composeRule.onNodeWithText(text(R.string.action_discard)).performClick()
        composeRule.runOnIdle { assertTrue(discarded) }
    }
}
