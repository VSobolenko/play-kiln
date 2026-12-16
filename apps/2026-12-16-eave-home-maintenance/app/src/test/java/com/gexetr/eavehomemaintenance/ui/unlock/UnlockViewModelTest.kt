package com.gexetr.eavehomemaintenance.ui.unlock

import com.gexetr.capability.core.CapabilityAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pure JVM contract for the unlock state holder when no billing repository is attached
 * (previews and tests): it must never claim an unlock or a success it did not observe.
 */
class UnlockViewModelTest {

    @Test
    fun withoutBillingReportsFailureAndStaysLocked() {
        val viewModel = UnlockViewModel(billing = null)

        assertFalse(viewModel.isUnlocked.value)
        assertEquals(CapabilityAvailability.UNINITIALIZED, viewModel.availability.value)
        assertNull(viewModel.priceLabel.value)

        viewModel.purchase()
        assertEquals(UnlockMessage.PurchaseFailed, viewModel.message.value)
        assertFalse(viewModel.isUnlocked.value)

        viewModel.clearMessage()
        assertNull(viewModel.message.value)

        viewModel.restore()
        assertEquals(UnlockMessage.RestoreFailed, viewModel.message.value)
        assertFalse(viewModel.isUnlocked.value)
    }
}
