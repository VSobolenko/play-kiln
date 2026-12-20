package com.gexetr.laneset.ui.pace

import org.junit.Assert.assertNull
import org.junit.Test

class PaceTestUiStateTest {
    @Test
    fun parserRejectsNonFiniteBareAndClockValues() {
        assertNull(parsePaceTime("Infinity"))
        assertNull(parsePaceTime("NaN"))
        assertNull(parsePaceTime("1:Infinity"))
    }
}
