package com.gexetr.eavehomemaintenance.domain

import kotlinx.coroutines.flow.Flow

/**
 * How the app chooses between its light and dark palettes.
 *
 * [FOLLOW_SYSTEM] is deliberately the default and the first option in the settings list: the
 * platform's day/night setting is what the user has already told the device, and an app that
 * overrides it without being asked is the app that ignores that answer. The two explicit modes exist
 * for the user who wants this app dark while the device is light, which is a real and common ask.
 */
enum class ThemeMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK;

    /** Resolves the stored choice against the platform's own night-mode answer. */
    fun isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
        FOLLOW_SYSTEM -> systemInDarkTheme
        LIGHT -> false
        DARK -> true
    }
}

/** Minimum allowed "due soon" horizon (days). */
const val MIN_DUE_SOON_DAYS: Int = 7

/** Maximum allowed "due soon" horizon (days). */
const val MAX_DUE_SOON_DAYS: Int = 365

/** Default "due soon" horizon (days). */
const val DEFAULT_DUE_SOON_DAYS: Int = 30

/** Clamps a due-soon horizon into the supported 7..365 day window. */
fun clampDueSoonDays(days: Int): Int = days.coerceIn(MIN_DUE_SOON_DAYS, MAX_DUE_SOON_DAYS)

/**
 * Everything the user can change, as one immutable value.
 *
 * The default of each field is the *conservative* one — follow the system, keep feedback and
 * delete confirmation on, warn 30 days ahead — so a user who never opens Settings gets an app
 * that behaves the way the platform expects. These defaults are also what the settings screen
 * shows before the store has been read, and what a DataStore read failure falls back to.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    val hapticsEnabled: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val dueSoonDays: Int = DEFAULT_DUE_SOON_DAYS,
)

/**
 * The settings store, as a stream of values plus the writes that change them.
 *
 * An interface owned by the domain layer, so ViewModels and screens never name `DataStore` and a
 * test or preview can supply an in-memory implementation.
 */
interface SettingsStore {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setHapticsEnabled(enabled: Boolean)

    suspend fun setConfirmBeforeDelete(enabled: Boolean)

    suspend fun setDueSoonDays(days: Int)

    /** Resets every stored preference to its default (used by "Delete all local data"). */
    suspend fun clear() {}
}
