package com.gexetr.eavehomemaintenance.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.gexetr.eavehomemaintenance.di.AppContainer

/**
 * The app's composition root, provided once by [PlayKilnApp].
 *
 * Routes read their domain dependencies from this container, which keeps every screen and
 * ViewModel free of concrete data-layer imports.
 */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("LocalAppContainer was read outside PlayKilnApp's provider")
}
