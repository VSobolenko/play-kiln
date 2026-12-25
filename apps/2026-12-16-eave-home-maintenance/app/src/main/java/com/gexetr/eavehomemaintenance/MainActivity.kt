package com.gexetr.eavehomemaintenance

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.di.AppContainer
import com.gexetr.eavehomemaintenance.ui.DeepLinkRequest
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.PlayKilnApp
import com.gexetr.eavehomemaintenance.ui.settings.SettingsViewModel
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import com.gexetr.eavehomemaintenance.ui.toDeepLinkRequest
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The single activity, and the one place the persisted settings are read for the whole app.
 *
 * Extends [AppCompatActivity] rather than a bare `ComponentActivity` so the in-app language picker
 * can call `AppCompatDelegate.setApplicationLocales` — the published caution is that the call only
 * takes effect when its host is an [AppCompatActivity]. `AppCompatActivity` is a `ComponentActivity`,
 * so `enableEdgeToEdge()` and `setContent` are unaffected.
 *
 * The settings are hoisted here rather than inside the theme or the shell, because the theme is
 * applied *outside* the navigation host and cannot read a destination's state. The stored theme
 * mode decides which palette composes; the haptics flag is handed to the shell, whose screens use it
 * for feedback. The palette itself is Eave's own slate-blue/limewash/verdigris theme — never dynamic
 * wallpaper colour, which would replace the slot identity with whatever the phone happens to use.
 *
 * Reminder notifications carry the asset/reminder/interval ids as intent extras. Cold start reads
 * them once (a recreated activity with saved state keeps its own restored back stack), and
 * `onNewIntent` delivers them while the app is already alive so the shell can navigate to the asset.
 */
class MainActivity : AppCompatActivity() {

    private val deepLinkRequests = MutableStateFlow<DeepLinkRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            deepLinkRequests.value = intent?.toDeepLinkRequest()
        }
        enableEdgeToEdge()
        setContent {
            val appContext = applicationContext
            val container = remember { AppContainer(appContext) }
            val settingsViewModel: SettingsViewModel =
                viewModel(factory = SettingsViewModel.factory(container.settings))
            val settings by settingsViewModel.state.collectAsStateWithLifecycle()
            val deepLink by deepLinkRequests.collectAsStateWithLifecycle()
            val systemInDarkTheme = isSystemInDarkTheme()

            CompositionLocalProvider(LocalAppContainer provides container) {
                PlayKilnTheme(
                    darkTheme = settings.themeMode.isDark(systemInDarkTheme),
                ) {
                    PlayKilnApp(
                        hapticsEnabled = settings.hapticsEnabled,
                        deepLink = deepLink,
                        onDeepLinkHandled = { deepLinkRequests.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkRequests.value = intent.toDeepLinkRequest()
    }
}
