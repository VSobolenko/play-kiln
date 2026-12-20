package com.gexetr.barstock.data

import com.gexetr.barstock.data.repo.PlanSnapshotSettings
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.planning.Objective
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The settings value's defaults and its derived readings.
 *
 * The defaults matter more than they look: they are what a user who never opens Settings gets, what
 * the screen shows before the file is read, and what a corrupt file falls back to. The annex fixes
 * two of them numerically — a 12 in reusable floor and a 1/8 in blade — and those are asserted
 * against exact nanometres, because a "12 inches" that is merely close is a different shelf.
 */
class AppSettingsDefaultsTest {

    @Test
    fun theDefaultReusableFloorIsExactlyTwelveInches() {
        assertEquals(304_800_000L, AppSettings().minReusableNm.raw)
        assertEquals(PlanSnapshotSettings.DEFAULT_MIN_REUSABLE, AppSettings().minReusableNm)
    }

    @Test
    fun theDefaultBladeIsExactlyOneEighthOfAnInch() {
        val expected = Nm(Nm.NM_PER_INCH / 8L)

        assertEquals(3_175_000L, expected.raw)
        assertEquals(expected, AppSettings().activeKerfNm)
        assertEquals(expected, KerfProfile.UNNAMED.kerfNm)
        assertEquals(KerfProfile.DEFAULT_ID, AppSettings().activeKerfProfileId)
    }

    @Test
    fun theDefaultTrimIsZeroAtBothEnds() {
        // Zero is a real setting — a saw that needs no lead-in — not a missing value.
        assertEquals(Nm.ZERO, AppSettings().defaultTrimStartNm)
        assertEquals(Nm.ZERO, AppSettings().defaultTrimEndNm)
    }

    @Test
    fun theDefaultMoneyAndBackupChoicesAreTheVisibleOnes() {
        val defaults = AppSettings()

        assertTrue(defaults.costVisible)
        assertTrue(defaults.backupReminder)
        assertEquals(Objective.MINIMIZE_NEW_PURCHASE, defaults.objective)
        assertNull(defaults.shopName)
        assertNull(defaults.logoUri)
        assertEquals(BackupHealth(), defaults.backup)
    }

    @Test
    fun theActiveKerfFallsBackToTheFirstProfileThenToTheFactoryBlade() {
        // A shop that renamed or deleted profiles still has to be able to plan; the fallback is
        // ordered so the number comes from somewhere real rather than from a second constant.
        val profiles = listOf(
            KerfProfile(id = "thin", name = "Thin", kerfNm = Nm(2_000_000L)),
            KerfProfile(id = "wide", name = "Wide", kerfNm = Nm(4_000_000L)),
        )

        assertEquals(
            Nm(4_000_000L),
            AppSettings(kerfProfiles = profiles, activeKerfProfileId = "wide").activeKerfNm,
        )
        // A selection naming a profile that no longer exists falls back to the first.
        assertEquals(
            Nm(2_000_000L),
            AppSettings(kerfProfiles = profiles, activeKerfProfileId = "gone").activeKerfNm,
        )
        assertEquals("thin", AppSettings(kerfProfiles = profiles, activeKerfProfileId = "gone").activeKerfProfile?.id)
        // An empty list can only fall back to the factory default.
        assertEquals(
            PlanSnapshotSettings.DEFAULT_KERF,
            AppSettings(kerfProfiles = emptyList(), activeKerfProfileId = null).activeKerfNm,
        )
    }

    @Test
    fun followingTheSystemIsTheDefaultAndTheOtherTwoModesOverrideIt() {
        assertTrue(ThemeMode.FOLLOW_SYSTEM.isDark(systemInDarkTheme = true))
        assertFalse(ThemeMode.FOLLOW_SYSTEM.isDark(systemInDarkTheme = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemInDarkTheme = true))
        assertTrue(ThemeMode.DARK.isDark(systemInDarkTheme = false))
    }

    @Test
    fun aBackupSnoozeExpiresAtItsOwnInstantNotAfterIt() {
        val health = BackupHealth(reminderSnoozedUntilUtc = 1_000L)

        assertTrue(health.isSnoozed(nowUtc = 999L))
        // At the moment it expires it has expired: a snooze is not a permanent dismissal.
        assertFalse(health.isSnoozed(nowUtc = 1_000L))
        assertFalse(health.isSnoozed(nowUtc = 1_001L))
        // No recorded snooze is never a snooze, whatever the clock says.
        assertFalse(BackupHealth().isSnoozed(nowUtc = 0L))
    }
}
