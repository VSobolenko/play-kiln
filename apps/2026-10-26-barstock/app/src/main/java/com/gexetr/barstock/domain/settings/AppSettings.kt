package com.gexetr.barstock.domain.settings

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.planning.Objective
import kotlinx.coroutines.flow.Flow

/*
 * The shop's preferences, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so a
 * screen or a view model cannot name a DataStore type. These values are what the UI reads; the
 * DataStore-backed implementation lives in `data/AppSettings.kt` and implements [SettingsStore].
 *
 * Every length is [Nm], and the stored rows hold nanometres as `Long`. Storing a formatted string
 * would make the setting depend on the display precision stored beside it, and a shop that switched
 * inches to millimetres would silently change its own reusable-remainder floor.
 */

/** What the operator chose, plus the backup bookkeeping of annex A §A.6. */
data class AppSettings(
    // --- composition and feel (the scaffold's own preferences; not in annex A's table) ----------
    val themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    val dynamicColor: Boolean = true,
    val hapticsEnabled: Boolean = true,

    // --- annex A §A.6's AppSettings block ------------------------------------------------
    val defaultUnit: LengthUnit = LengthUnit.INCH,
    val displayPrecision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val kerfProfiles: List<KerfProfile> = listOf(KerfProfile.UNNAMED),
    val activeKerfProfileId: String? = KerfProfile.UNNAMED.id,
    /** Trim is a per-bar allowance at each end; zero means "the saw needs no lead-in". */
    val defaultTrimStartNm: Nm = Nm.ZERO,
    val defaultTrimEndNm: Nm = Nm.ZERO,
    /** 12 in by default — a *starting value*, labelled as such in the UI, never shop truth. */
    val minReusableNm: Nm = Nm(Nm.NM_PER_INCH * 12L),
    val objective: Objective = Objective.MINIMIZE_NEW_PURCHASE,
    /** Whether money is shown at all. Default visible: a price the shop cannot see cannot be checked. */
    val costVisible: Boolean = true,
    val shopName: String? = null,
    val logoUri: String? = null,
    val largeTypeShopMode: Boolean = false,
    val backupReminder: Boolean = true,

    // --- annex A §A.6's BackupHealth block -------------------------------------------------
    val backup: BackupHealth = BackupHealth(),
) {

    /**
     * The kerf a plan is built with: the selected profile's, or the first one's, or the factory
     * default when the shop has deleted every profile.
     *
     * The fallbacks are ordered so a plan can always be built. The last one is one value rather
     * than a restated constant, because two copies of "1/8 in" are two values that can drift and
     * only one of them would be the saw's.
     */
    val activeKerfNm: Nm
        get() = kerfProfiles.firstOrNull { it.id == activeKerfProfileId }?.kerfNm
            ?: kerfProfiles.firstOrNull()?.kerfNm
            ?: KerfProfile.UNNAMED.kerfNm

    /** The kerf profile the shop is on, when the selection still names one. */
    val activeKerfProfile: KerfProfile?
        get() = kerfProfiles.firstOrNull { it.id == activeKerfProfileId } ?: kerfProfiles.firstOrNull()
}

/**
 * One blade's kerf.
 *
 * Profiles exist because a shop changes blades: the kerf is part of every plan's arithmetic, and a
 * single editable number would silently re-plan history the moment the blade changed. A plan
 * revision stores the kerf it used, so switching the active profile never rewrites a past plan.
 *
 * [name] may be empty when the shop has not named the blade; the UI shows its own localised label
 * for that case rather than this layer inventing English text.
 */
data class KerfProfile(
    val id: String,
    val name: String,
    val kerfNm: Nm,
) {
    companion object {
        const val DEFAULT_ID: String = "default"

        /** 1/8 in, unnamed. */
        val UNNAMED: KerfProfile = KerfProfile(
            id = DEFAULT_ID,
            name = "",
            kerfNm = Nm(Nm.NM_PER_INCH / 8L),
        )
    }
}

/**
 * The export bookkeeping annex A §A.6 keeps beside the preferences.
 *
 * `lastExportedAtUtc` is written **only** after an export closed its stream successfully and never
 * by a restore (`FR-EXP-008`, `ADD-008`). The count of unexported jobs is derived from
 * `Job.updatedAt` on read and is deliberately not stored here: a stored counter survives a restore
 * and then lies about work that is no longer on the device.
 */
data class BackupHealth(
    val lastExportedAtUtc: Long? = null,
    val lastExportSchemaVersion: Int? = null,
    val lastReminderAtUtc: Long? = null,
    val reminderSnoozedUntilUtc: Long? = null,
) {
    /** Whether a reminder is currently snoozed at [nowUtc]; a null snooze never is. */
    fun isSnoozed(nowUtc: Long): Boolean = reminderSnoozedUntilUtc?.let { nowUtc < it } ?: false
}

/**
 * How the app chooses between its light and dark palettes.
 *
 * [FOLLOW_SYSTEM] is the default and the first option: the platform's day/night answer is what the
 * user already told the device, and an app that overrides it without being asked is the app that
 * ignores that answer.
 */
enum class ThemeMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK,
    ;

    /** Resolves the stored choice against the platform's own night-mode answer. */
    fun isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
        FOLLOW_SYSTEM -> systemInDarkTheme
        LIGHT -> false
        DARK -> true
    }
}

/**
 * The settings store, as a stream of values plus the writes that change them.
 *
 * An interface rather than the DataStore type, so a ViewModel, a preview or a test never names
 * `DataStore`. The length setters return `false` when a value is outside the supported range: a
 * blade with a negative kerf, or a trim longer than any bar, would corrupt every later plan, and
 * silently clamping it would be a number the operator did not enter.
 */
interface SettingsStore {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setHapticsEnabled(enabled: Boolean)

    suspend fun setDefaultUnit(unit: LengthUnit)

    suspend fun setDisplayPrecision(precision: DisplayPrecision)

    /** Replaces the profile list; refuses (and writes nothing) when any kerf is out of range. */
    suspend fun setKerfProfiles(profiles: List<KerfProfile>): Boolean

    suspend fun setActiveKerfProfile(profileId: String?)

    suspend fun setDefaultTrims(startNm: Nm, endNm: Nm): Boolean

    suspend fun setMinReusable(lengthNm: Nm): Boolean

    suspend fun setObjective(objective: Objective)

    suspend fun setCostVisible(visible: Boolean)

    suspend fun setShopIdentity(shopName: String?, logoUri: String?)

    suspend fun setLargeTypeShopMode(enabled: Boolean)

    suspend fun setBackupReminder(enabled: Boolean)

    /** Called by the export path once the stream closed successfully — never by a restore. */
    suspend fun recordBackupExported(exportedAtUtc: Long, schemaVersion: Int)

    suspend fun recordBackupReminderShown(atUtc: Long, snoozeUntilUtc: Long?)
}
