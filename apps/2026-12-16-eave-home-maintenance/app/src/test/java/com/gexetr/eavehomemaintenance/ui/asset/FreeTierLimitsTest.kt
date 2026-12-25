package com.gexetr.eavehomemaintenance.ui.asset

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeTierLimitsTest {

    @Test
    fun freeTierAllowsUpToFourAssets() {
        assertEquals(4, FreeTierLimits.MAX_FREE_ASSETS)
        assertTrue(FreeTierLimits.canAddAsset(isUnlocked = false, assetCount = 0))
        assertTrue(FreeTierLimits.canAddAsset(isUnlocked = false, assetCount = 3))
        assertFalse(FreeTierLimits.canAddAsset(isUnlocked = false, assetCount = 4))
        assertFalse(FreeTierLimits.canAddAsset(isUnlocked = false, assetCount = 9))
    }

    @Test
    fun unlockAllowsUnlimitedAssets() {
        assertTrue(FreeTierLimits.canAddAsset(isUnlocked = true, assetCount = 25))
    }

    @Test
    fun photosAreFreeOnBothTiers() {
        assertTrue(FreeTierLimits.canAddPhoto(isUnlocked = false))
        assertTrue(FreeTierLimits.canAddPhoto(isUnlocked = true))
    }

    @Test
    fun freeTierAllowsOnlyOneServiceEntry() {
        assertEquals(1, FreeTierLimits.MAX_FREE_ENTRIES)
        assertTrue(FreeTierLimits.canAddEntry(isUnlocked = false, entryCount = 0))
        assertFalse(FreeTierLimits.canAddEntry(isUnlocked = false, entryCount = 1))
        assertTrue(FreeTierLimits.canAddEntry(isUnlocked = true, entryCount = 1))
        assertTrue(FreeTierLimits.canAddEntry(isUnlocked = true, entryCount = 100))
    }

    @Test
    fun remindersAndFormattedExportsArePaidCapabilities() {
        assertFalse(FreeTierLimits.canAddReminder(isUnlocked = false))
        assertTrue(FreeTierLimits.canAddReminder(isUnlocked = true))
        assertFalse(FreeTierLimits.canExport(isUnlocked = false))
        assertTrue(FreeTierLimits.canExport(isUnlocked = true))
    }

    @Test
    fun newAssetFormIsBlockedOnlyForLockedUserAtFourAssets() {
        assertFalse(FreeTierLimits.shouldBlockNewAssetForm(assetId = null, isUnlocked = false, assetCount = 0))
        assertFalse(FreeTierLimits.shouldBlockNewAssetForm(assetId = null, isUnlocked = false, assetCount = 3))
        assertTrue(FreeTierLimits.shouldBlockNewAssetForm(assetId = null, isUnlocked = false, assetCount = 4))
        assertFalse(FreeTierLimits.shouldBlockNewAssetForm(assetId = "a1", isUnlocked = false, assetCount = 4))
        assertFalse(FreeTierLimits.shouldBlockNewAssetForm(assetId = null, isUnlocked = true, assetCount = 4))
    }

    @Test
    fun dateInputsAcceptIsoDatesAndRejectImpossibleOnes() {
        assertTrue(DateInputs.isValidIsoDate("2026-12-16"))
        assertFalse(DateInputs.isValidIsoDate("2026-02-30"))
        assertFalse(DateInputs.isValidIsoDate("16.12.2026"))
        assertFalse(DateInputs.isValidIsoDate(""))
        assertTrue(DateInputs.optionalDateIsValid(""))
        assertTrue(DateInputs.optionalDateIsValid("2026-01-31"))
        assertEquals("2026-01-31", DateInputs.normalizeOptional(" 2026-01-31 "))
    }
}
