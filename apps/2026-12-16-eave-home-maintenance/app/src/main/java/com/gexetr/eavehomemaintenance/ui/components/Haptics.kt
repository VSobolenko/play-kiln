package com.gexetr.eavehomemaintenance.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import kotlinx.coroutines.flow.map

/**
 * Returns a haptic dispatcher gated by the user's stored haptics preference.
 *
 * The preference starts at `false` until the store emits so a cold start never buzzes before the
 * user's choice has been read. Screens call the returned lambda at meaningful actions (save,
 * delete confirmation, reminder completion) so the setting applies beyond Home's primary action.
 */
@Composable
fun rememberEaveHaptics(): (HapticFeedbackType) -> Unit {
    val haptics = LocalHapticFeedback.current
    val enabled by LocalAppContainer.current.settings.settings
        .map { it.hapticsEnabled }
        .collectAsStateWithLifecycle(initialValue = false)
    return remember(haptics, enabled) {
        { type -> if (enabled) haptics.performHapticFeedback(type) }
    }
}
