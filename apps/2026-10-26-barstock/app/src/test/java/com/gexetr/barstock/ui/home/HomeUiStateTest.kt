package com.gexetr.barstock.ui.home

import com.gexetr.barstock.domain.model.Entitlement
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {

    @Test
    fun aFreeShopWithEverySlotTakenIsAtItsLimit() {
        val state = HomeUiState(loading = false, activeJobCount = 3, jobLimit = 3, entitlement = Entitlement.FREE)

        assertTrue(state.atJobLimit)
        assertFalse(state.isPro)
    }

    @Test
    fun aFreeShopBelowTheLimitCanStillCreate() {
        val state = HomeUiState(loading = false, activeJobCount = 2, jobLimit = 3, entitlement = Entitlement.FREE)

        assertFalse(state.atJobLimit)
    }

    @Test
    fun proIsNeverAtTheLimitWhateverTheCountIs() {
        val state = HomeUiState(loading = false, activeJobCount = 40, jobLimit = 3, entitlement = Entitlement.PRO)

        assertTrue(state.isPro)
        assertFalse(state.atJobLimit)
    }
}
