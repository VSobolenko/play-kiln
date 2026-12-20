package com.gexetr.eavehomemaintenance.ui.asset

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeTierLimitsTest {

    @Test
    fun freeTierAllowsOnlyOneAsset() {
        assertTrue(FreeTierLimits.canAddAsset(isUnlocked = false, assetCount = 0))
        assertFalse(FreeTierLimits.canAddAsset(isUnlocked = false, assetCount = 1))
        assertFalse(FreeTierLimits.canAddAsset(isUnlocked = false, assetCount = 4))
    }

    @Test
    fun unlockAllowsUnlimitedAssets() {
        assertTrue(FreeTierLimits.canAddAsset(isUnlocked = true, assetCount = 25))
    }

    @Test
    fun photosAreLockedOnTheFreeTier() {
        assertFalse(FreeTierLimits.canAddPhoto(isUnlocked = false))
        assertTrue(FreeTierLimits.canAddPhoto(isUnlocked = true))
    }

    @Test
    fun newAssetFormIsBlockedOnlyForLockedUserWithAnExistingAsset() {
        assertFalse(FreeTierLimits.shouldBlockNewAssetForm(assetId = null, isUnlocked = false, assetCount = 0))
        assertTrue(FreeTierLimits.shouldBlockNewAssetForm(assetId = null, isUnlocked = false, assetCount = 1))
        assertFalse(FreeTierLimits.shouldBlockNewAssetForm(assetId = "a1", isUnlocked = false, assetCount = 3))
        assertFalse(FreeTierLimits.shouldBlockNewAssetForm(assetId = null, isUnlocked = true, assetCount = 3))
    }

    @Test
    fun dateInputsAcceptIsoDatesAndRejectImpossibleOnes() {
        assertTrue(DateInputs.isValidIsoDate("2026-12-16"))
        assertFalse(DateInputs.isValidIsoDate("2026-02-30"))
        assertFalse(DateInputs.isValidIsoDate("16.12.2026"))
        assertFalse(DateInputs.isValidIsoDate(""))
        assertTrue(DateInputs.optionalDateIsValid(""))
        assertTrue(DateInputs.optionalDateIsValid("2026-01-31"))
    }
}
