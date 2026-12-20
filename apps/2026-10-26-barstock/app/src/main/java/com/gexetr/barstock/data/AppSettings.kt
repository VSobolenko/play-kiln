package com.gexetr.barstock.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gexetr.barstock.data.repo.PlanSnapshotSettings
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.domain.settings.BackupHealth
import com.gexetr.barstock.domain.settings.KerfProfile
import com.gexetr.barstock.domain.settings.SettingsStore
import com.gexetr.barstock.domain.settings.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The DataStore-backed implementation of the domain's [SettingsStore] (annex A §A.6).
 *
 * The values themselves are declared in `domain/settings/AppSettings.kt`; this file is the storage
 * half: the preference keys, the read mapper and the writes.
 *
 * ## A missing or corrupt file degrades, it does not crash
 *
 * The read is `catch`ed, an [IOException] becomes [emptyPreferences], and an enum name this build
 * does not know falls back to the default. A downgrade must not brick Settings.
 */
class DataStoreSettingsStore(private val context: Context) : SettingsStore {

    override val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { cause ->
            if (cause is IOException) emit(emptyPreferences()) else throw cause
        }
        .map { preferences -> preferences.toAppSettings() }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[SettingsKeys.THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[SettingsKeys.DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[SettingsKeys.HAPTICS_ENABLED] = enabled }
    }

    override suspend fun setDefaultUnit(unit: LengthUnit) {
        context.settingsDataStore.edit { it[SettingsKeys.DEFAULT_UNIT] = unit.name }
    }

    override suspend fun setDisplayPrecision(precision: DisplayPrecision) {
        context.settingsDataStore.edit { it[SettingsKeys.DISPLAY_PRECISION] = precision.name }
    }

    override suspend fun setKerfProfiles(profiles: List<KerfProfile>): Boolean {
        if (profiles.isEmpty()) return false
        val valid = profiles.all { it.kerfNm.raw >= 0L && it.kerfNm.raw <= Nm.MAX_RAW }
        if (!valid) return false
        val encoded = KerfProfiles.encode(profiles)
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsKeys.KERF_PROFILES] = encoded
            // A selection that no longer names a profile is dropped rather than left dangling: the
            // computed `activeKerfNm` would fall back anyway, and a stale id makes the UI's selected
            // row disappear while the plan uses a different blade than the screen claims.
            val current = preferences[SettingsKeys.ACTIVE_KERF_PROFILE_ID]
            if (current == null || profiles.none { it.id == current }) {
                preferences[SettingsKeys.ACTIVE_KERF_PROFILE_ID] = profiles.first().id
            }
        }
        return true
    }

    override suspend fun setActiveKerfProfile(profileId: String?) {
        context.settingsDataStore.edit { preferences ->
            if (profileId == null) {
                preferences.remove(SettingsKeys.ACTIVE_KERF_PROFILE_ID)
            } else {
                preferences[SettingsKeys.ACTIVE_KERF_PROFILE_ID] = profileId
            }
        }
    }

    override suspend fun setDefaultTrims(startNm: Nm, endNm: Nm): Boolean {
        if (!startNm.isValidAllowance() || !endNm.isValidAllowance()) return false
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsKeys.DEFAULT_TRIM_START] = startNm.raw
            preferences[SettingsKeys.DEFAULT_TRIM_END] = endNm.raw
        }
        return true
    }

    override suspend fun setMinReusable(lengthNm: Nm): Boolean {
        if (lengthNm.raw < 0L || lengthNm.raw > Nm.MAX_RAW) return false
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsKeys.MIN_REUSABLE] = lengthNm.raw
        }
        return true
    }

    override suspend fun setObjective(objective: Objective) {
        context.settingsDataStore.edit { it[SettingsKeys.OBJECTIVE] = objective.name }
    }

    override suspend fun setCostVisible(visible: Boolean) {
        context.settingsDataStore.edit { it[SettingsKeys.COST_VISIBLE] = visible }
    }

    override suspend fun setShopIdentity(shopName: String?, logoUri: String?) {
        val cleanName = shopName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanLogo = logoUri?.trim()?.takeIf { it.isNotEmpty() }
        context.settingsDataStore.edit { preferences ->
            // Clearing is `remove`, not an empty string: an empty shop name and "unnamed shop" are
            // the same screen, and one of them keeps a key that every later reader must special-case.
            if (cleanName == null) {
                preferences.remove(SettingsKeys.SHOP_NAME)
            } else {
                preferences[SettingsKeys.SHOP_NAME] = cleanName
            }
            if (cleanLogo == null) {
                preferences.remove(SettingsKeys.LOGO_URI)
            } else {
                preferences[SettingsKeys.LOGO_URI] = cleanLogo
            }
        }
    }

    override suspend fun setLargeTypeShopMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[SettingsKeys.LARGE_TYPE_SHOP_MODE] = enabled }
    }

    override suspend fun setBackupReminder(enabled: Boolean) {
        context.settingsDataStore.edit { it[SettingsKeys.BACKUP_REMINDER] = enabled }
    }

    override suspend fun recordBackupExported(exportedAtUtc: Long, schemaVersion: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsKeys.BACKUP_EXPORTED_AT] = exportedAtUtc
            preferences[SettingsKeys.BACKUP_EXPORT_SCHEMA] = schemaVersion
            // A successful export is exactly what a reminder was waiting for.
            preferences.remove(SettingsKeys.BACKUP_REMINDER_SNOOZE)
        }
    }

    override suspend fun recordBackupReminderShown(atUtc: Long, snoozeUntilUtc: Long?) {
        context.settingsDataStore.edit { preferences ->
            preferences[SettingsKeys.BACKUP_REMINDER_AT] = atUtc
            if (snoozeUntilUtc == null) {
                preferences.remove(SettingsKeys.BACKUP_REMINDER_SNOOZE)
            } else {
                preferences[SettingsKeys.BACKUP_REMINDER_SNOOZE] = snoozeUntilUtc
            }
        }
    }
}

/**
 * The single DataStore instance for the app.
 *
 * `preferencesDataStore` is a property delegate: declaring it twice for the same name throws at
 * runtime, so it is private to this file and the only route to the file on disk is
 * [DataStoreSettingsStore]. The name is kept from the scaffold (`app_settings`) so an existing
 * install keeps the preferences it already has.
 */
private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

/**
 * Every preference name, in one object.
 *
 * They are not a `private companion` of the store because the read path also needs them, and a
 * second copy of a key string is exactly how a setting becomes write-only: the screen saves it and
 * the mapper reads a different name that no writer ever sets.
 */
private object SettingsKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")

    val DEFAULT_UNIT = stringPreferencesKey("default_unit")
    val DISPLAY_PRECISION = stringPreferencesKey("display_precision")
    val KERF_PROFILES = stringPreferencesKey("kerf_profiles")
    val ACTIVE_KERF_PROFILE_ID = stringPreferencesKey("active_kerf_profile_id")
    val DEFAULT_TRIM_START = longPreferencesKey("default_trim_start_nm")
    val DEFAULT_TRIM_END = longPreferencesKey("default_trim_end_nm")
    val MIN_REUSABLE = longPreferencesKey("min_reusable_nm")
    val OBJECTIVE = stringPreferencesKey("objective")
    val COST_VISIBLE = booleanPreferencesKey("cost_visible")
    val SHOP_NAME = stringPreferencesKey("shop_name")
    val LOGO_URI = stringPreferencesKey("logo_uri")
    val LARGE_TYPE_SHOP_MODE = booleanPreferencesKey("large_type_shop_mode")
    val BACKUP_REMINDER = booleanPreferencesKey("backup_reminder")

    val BACKUP_EXPORTED_AT = longPreferencesKey("backup_last_exported_at_utc")
    val BACKUP_EXPORT_SCHEMA = intPreferencesKey("backup_last_export_schema_version")
    val BACKUP_REMINDER_AT = longPreferencesKey("backup_last_reminder_at_utc")
    val BACKUP_REMINDER_SNOOZE = longPreferencesKey("backup_reminder_snoozed_until_utc")
}

/**
 * Preferences to a value. Every unknown name falls back to the default rather than throwing: a
 * downgrade that cannot parse a stored enum is a screen that must still open.
 */
private fun androidx.datastore.preferences.core.Preferences.toAppSettings(): AppSettings {
    val defaults = AppSettings()
    val profiles = this[SettingsKeys.KERF_PROFILES]?.let(KerfProfiles::decodeOrNull)
        ?: defaults.kerfProfiles
    return AppSettings(
        themeMode = enumOrDefault(this[SettingsKeys.THEME_MODE], defaults.themeMode),
        dynamicColor = this[SettingsKeys.DYNAMIC_COLOR] ?: defaults.dynamicColor,
        hapticsEnabled = this[SettingsKeys.HAPTICS_ENABLED] ?: defaults.hapticsEnabled,
        defaultUnit = enumOrDefault(this[SettingsKeys.DEFAULT_UNIT], defaults.defaultUnit),
        displayPrecision = enumOrDefault(
            this[SettingsKeys.DISPLAY_PRECISION],
            defaults.displayPrecision,
        ),
        kerfProfiles = profiles,
        activeKerfProfileId = this[SettingsKeys.ACTIVE_KERF_PROFILE_ID]
            ?: defaults.activeKerfProfileId,
        defaultTrimStartNm = Nm(
            this[SettingsKeys.DEFAULT_TRIM_START] ?: defaults.defaultTrimStartNm.raw,
        ),
        defaultTrimEndNm = Nm(
            this[SettingsKeys.DEFAULT_TRIM_END] ?: defaults.defaultTrimEndNm.raw,
        ),
        minReusableNm = Nm(this[SettingsKeys.MIN_REUSABLE] ?: defaults.minReusableNm.raw),
        objective = enumOrDefault(this[SettingsKeys.OBJECTIVE], defaults.objective),
        costVisible = this[SettingsKeys.COST_VISIBLE] ?: defaults.costVisible,
        shopName = this[SettingsKeys.SHOP_NAME],
        logoUri = this[SettingsKeys.LOGO_URI],
        largeTypeShopMode = this[SettingsKeys.LARGE_TYPE_SHOP_MODE]
            ?: defaults.largeTypeShopMode,
        backupReminder = this[SettingsKeys.BACKUP_REMINDER] ?: defaults.backupReminder,
        backup = BackupHealth(
            lastExportedAtUtc = this[SettingsKeys.BACKUP_EXPORTED_AT],
            lastExportSchemaVersion = this[SettingsKeys.BACKUP_EXPORT_SCHEMA],
            lastReminderAtUtc = this[SettingsKeys.BACKUP_REMINDER_AT],
            reminderSnoozedUntilUtc = this[SettingsKeys.BACKUP_REMINDER_SNOOZE],
        ),
    )
}

private inline fun <reified T : Enum<T>> enumOrDefault(stored: String?, default: T): T =
    stored?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

/** A trim is an allowance at one end of a bar: never negative, never longer than a supported bar. */
private fun Nm.isValidAllowance(): Boolean = raw >= 0L && raw <= Nm.MAX_RAW

/**
 * The kerf-profile list as one stored string.
 *
 * DataStore's preference types are primitives and `StringSet`; a set of encoded profiles would lose
 * their order and their duplicate-free guarantee, so the list is one JSON document. The document is
 * `internal` to this file's DTOs, and a stored document this build cannot read is discarded in favour
 * of the default rather than half-applied.
 */
private object KerfProfiles {

    private val json: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(profiles: List<KerfProfile>): String =
        json.encodeToString(
            kotlinx.serialization.builtins.ListSerializer(KerfProfileDto.serializer()),
            profiles.map { KerfProfileDto(it.id, it.name, it.kerfNm.raw) },
        )

    fun decodeOrNull(text: String): List<KerfProfile>? = runCatching {
        json.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(KerfProfileDto.serializer()),
            text,
        ).map { KerfProfile(it.id, it.name, Nm(it.kerfNm)) }
    }.getOrNull()?.takeIf { it.isNotEmpty() }
}

/** The stored shape of one profile: nanometres as `Long`, exactly like the column it becomes. */
@Serializable
private data class KerfProfileDto(
    val id: String,
    val name: String,
    val kerfNm: Long,
)
