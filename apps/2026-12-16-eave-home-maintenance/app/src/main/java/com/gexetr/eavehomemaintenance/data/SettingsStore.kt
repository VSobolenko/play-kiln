package com.gexetr.eavehomemaintenance.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.DEFAULT_DUE_SOON_DAYS
import com.gexetr.eavehomemaintenance.domain.SettingsStore
import com.gexetr.eavehomemaintenance.domain.ThemeMode
import com.gexetr.eavehomemaintenance.domain.clampDueSoonDays
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * The single DataStore instance for the app.
 *
 * `preferencesDataStore` is a property delegate: declaring it more than once for the same name
 * throws at runtime, which is the failure the delegate exists to prevent. It is private to this
 * file so the only route to the file on disk is through [DataStoreSettingsStore].
 */
private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

/**
 * The DataStore-backed implementation of [SettingsStore].
 *
 * The published pattern is followed exactly, because each line of it is a defect that was measured
 * somewhere else:
 * - the read is `catch`ed and an [IOException] becomes [emptyPreferences], so a corrupt or
 *   unreadable file degrades to the defaults instead of throwing into the composition;
 * - only preferences the user has actually changed are written, so "never opened Settings" is
 *   distinguishable on disk from "explicitly chose the default";
 * - the enum is stored by `name`, and an unrecognised value falls back to the default rather than
 *   crashing, so a downgrade cannot brick the screen;
 * - [AppSettings.dueSoonDays] is clamped on both read and write so a corrupt preference or a bad
 *   caller cannot create a nonsensical horizon.
 */
class DataStoreSettingsStore(context: Context) : SettingsStore {

    private val appContext = context.applicationContext

    override val settings: Flow<AppSettings> = appContext.settingsDataStore.data
        .catch { cause ->
            if (cause is IOException) emit(emptyPreferences()) else throw cause
        }
        .map { preferences ->
            AppSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == preferences[THEME_MODE] }
                    ?: ThemeMode.FOLLOW_SYSTEM,
                hapticsEnabled = preferences[HAPTICS_ENABLED] ?: true,
                confirmBeforeDelete = preferences[CONFIRM_BEFORE_DELETE] ?: true,
                dueSoonDays = clampDueSoonDays(
                    preferences[DUE_SOON_DAYS] ?: DEFAULT_DUE_SOON_DAYS,
                ),
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        appContext.settingsDataStore.edit { preferences -> preferences[THEME_MODE] = mode.name }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        appContext.settingsDataStore.edit { preferences -> preferences[HAPTICS_ENABLED] = enabled }
    }

    override suspend fun setConfirmBeforeDelete(enabled: Boolean) {
        appContext.settingsDataStore.edit { preferences -> preferences[CONFIRM_BEFORE_DELETE] = enabled }
    }

    override suspend fun setDueSoonDays(days: Int) {
        appContext.settingsDataStore.edit { preferences ->
            preferences[DUE_SOON_DAYS] = clampDueSoonDays(days)
        }
    }

    override suspend fun clear() {
        appContext.settingsDataStore.edit { preferences -> preferences.clear() }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
        val DUE_SOON_DAYS = intPreferencesKey("due_soon_days")
    }
}
