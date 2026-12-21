package com.gexetr.eavehomemaintenance.data

import com.gexetr.eavehomemaintenance.domain.MAX_DUE_SOON_DAYS
import com.gexetr.eavehomemaintenance.domain.MIN_DUE_SOON_DAYS
import com.gexetr.eavehomemaintenance.domain.ThemeMode
import com.gexetr.eavehomemaintenance.domain.clampDueSoonDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataHelpersTest {

    @Test
    fun dueSoonDaysClampedToSupportedWindow() {
        assertEquals(7, clampDueSoonDays(0))
        assertEquals(7, clampDueSoonDays(-100))
        assertEquals(7, clampDueSoonDays(7))
        assertEquals(30, clampDueSoonDays(30))
        assertEquals(365, clampDueSoonDays(365))
        assertEquals(365, clampDueSoonDays(9999))
        assertEquals(MIN_DUE_SOON_DAYS, clampDueSoonDays(Int.MIN_VALUE))
        assertEquals(MAX_DUE_SOON_DAYS, clampDueSoonDays(Int.MAX_VALUE))
    }

    @Test
    fun themeModeResolvesAgainstSystem() {
        assertTrue(ThemeMode.FOLLOW_SYSTEM.isDark(true))
        assertFalse(ThemeMode.FOLLOW_SYSTEM.isDark(false))
        assertFalse(ThemeMode.LIGHT.isDark(true))
        assertTrue(ThemeMode.DARK.isDark(false))
    }

    @Test
    fun photoRefSanitizerRejectsPathTraversalAndSeparators() {
        assertTrue(isSafePhotoRef("photo_1234.jpg"))
        assertFalse(isSafePhotoRef(""))
        assertFalse(isSafePhotoRef("   "))
        assertFalse(isSafePhotoRef("a/b.jpg"))
        assertFalse(isSafePhotoRef("a\\b.jpg"))
        assertFalse(isSafePhotoRef("../photo.jpg"))
        assertFalse(isSafePhotoRef(".."))
        assertFalse(isSafePhotoRef("sub..file.jpg"))
        assertFalse(isSafePhotoRef("bad\u0000name.jpg"))
    }
}
