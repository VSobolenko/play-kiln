package com.gexetr.barstock

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.ui.PlayKilnApp
import com.gexetr.barstock.ui.theme.BarstockTheme

/**
 * The single activity, and the one place the persisted settings are read for the whole app.
 *
 * Extends [AppCompatActivity] rather than a bare `ComponentActivity` so the in-app language picker
 * can call `AppCompatDelegate.setApplicationLocales` — the published caution is that the call only
 * takes effect when its host is an `AppCompatActivity`. `AppCompatActivity` is a `ComponentActivity`,
 * so `enableEdgeToEdge()` and `setContent` are unaffected.
 *
 * The settings are hoisted here rather than inside the theme or the shell because the theme is
 * applied *outside* the navigation host and cannot read a destination's state: the theme mode
 * decides which scheme composes, and every screen below inherits it.
 */
class MainActivity : AppCompatActivity() {

    private val container: AppContainer by lazy { AppContainer.from(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container.attachActivity(this)
        container.start()

        setContent {
            val settings by container.settingsStore.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            val systemInDarkTheme = isSystemInDarkTheme()

            BarstockTheme(
                darkTheme = settings.themeMode.isDark(systemInDarkTheme),
                dynamicColor = settings.dynamicColor,
            ) {
                PlayKilnApp(container = container, hapticsEnabled = settings.hapticsEnabled)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        container.attachActivity(this)
    }
}
