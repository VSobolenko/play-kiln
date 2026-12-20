package com.gexetr.barstock.domain.pro

import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.ProFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The gate matrix: three entitlement readings against every capability the app can gate.
 *
 * ## Why this is a matrix and not three examples
 *
 * A gate is the one place a refund or an offline device changes what a shop can do, and the failure
 * mode is a *missing* row rather than a wrong one: a feature added to [ProFeature] and forgotten by
 * [ProPolicy] is free forever, and no screen would report it. Enumerating the closed set here means a
 * new capability fails this test until it is decided, which is exactly when the decision is cheap.
 *
 * ## The rule the matrix encodes
 *
 * Every value of [ProFeature] is a *production* action — creating a job, opening the ledger, starting
 * a ticket, transferring a CSV, taking a backup. Reading, printing, sharing, correcting and completing
 * an existing record is not a feature and has no gate, which is why [ProPolicy.gatedFeatures] is the
 * whole enum and why there is no "may I read this" call to test: the absent API is the guarantee.
 */
class ProPolicyTest {

    private val freeAtZero = ProState(Entitlement.FREE, activeJobCount = 0)
    private val proAtTen = ProState(Entitlement.PRO, activeJobCount = 10)
    private val offlineAtZero = ProState(Entitlement.UNKNOWN_OFFLINE, activeJobCount = 0)

    @Test
    fun `free refuses every gated feature with NEEDS_PRO`() {
        ProFeature.entries.forEach { feature ->
            val decision = ProPolicy.decide(freeAtZero, feature)
            assertEquals("free tier must refuse $feature", ProDecision.Refused(feature, RefusalReason.NEEDS_PRO), decision)
        }
    }

    @Test
    fun `pro allows every gated feature`() {
        ProFeature.entries.forEach { feature ->
            assertEquals("pro must allow $feature", ProDecision.Allowed, ProPolicy.decide(proAtTen, feature))
        }
    }

    @Test
    fun `unknown offline refuses every gated feature and is never pro`() {
        ProFeature.entries.forEach { feature ->
            assertEquals(
                "an unverified device must not be treated as Pro for $feature",
                ProDecision.Refused(feature, RefusalReason.OFFLINE_UNKNOWN),
                ProPolicy.decide(offlineAtZero, feature),
            )
        }
    }

    @Test
    fun `every feature in the enum is gated so reading has no case`() {
        // A feature that is *not* in this set would be silently free; the assertion is the audit the
        // KDoc promises, and it fails the day a capability is added without deciding it.
        assertEquals(ProFeature.entries.toSet(), ProPolicy.gatedFeatures())
    }

    @Test
    fun `the free tier can create jobs below the limit`() {
        for (count in 0 until ProPolicy.FREE_ACTIVE_JOB_LIMIT) {
            val state = ProState(Entitlement.FREE, activeJobCount = count)
            assertEquals("job $count of the free tier", ProDecision.Allowed, ProPolicy.canCreateJob(state))
        }
    }

    @Test
    fun `the free tier refuses the fourth job and names the limit reason`() {
        val atLimit = ProState(Entitlement.FREE, activeJobCount = ProPolicy.FREE_ACTIVE_JOB_LIMIT)
        assertEquals(
            ProDecision.Refused(ProFeature.EXTRA_JOBS, RefusalReason.JOB_LIMIT_REACHED),
            ProPolicy.canCreateJob(atLimit),
        )
        val aboveLimit = ProState(Entitlement.FREE, activeJobCount = ProPolicy.FREE_ACTIVE_JOB_LIMIT + 4)
        assertEquals(
            ProDecision.Refused(ProFeature.EXTRA_JOBS, RefusalReason.JOB_LIMIT_REACHED),
            ProPolicy.canCreateJob(aboveLimit),
        )
    }

    @Test
    fun `pro can create jobs past the limit`() {
        val state = ProState(Entitlement.PRO, activeJobCount = ProPolicy.FREE_ACTIVE_JOB_LIMIT + 20)
        assertEquals(ProDecision.Allowed, ProPolicy.canCreateJob(state))
    }

    @Test
    fun `an unverified device keeps the free allowance and is refused only past it`() {
        // The asymmetry is deliberate, and it is where the two rules meet. `UNKNOWN_OFFLINE` is not
        // Pro, so it can never be waved through the ceiling — an offline device that *was* Pro is not
        // an offline device that *is* Pro. But the ceiling is three *free* jobs: refusing the first
        // one would be the gate taking away work the free tier already pays for, and the gate only
        // ever answers "may this new object be created", never "may this shop work".
        assertEquals(
            "below the ceiling the free allowance still stands",
            ProDecision.Allowed,
            ProPolicy.canCreateJob(offlineAtZero),
        )
        assertEquals(
            ProDecision.Refused(ProFeature.EXTRA_JOBS, RefusalReason.OFFLINE_UNKNOWN),
            ProPolicy.canCreateJob(offlineAtZero.copy(activeJobCount = ProPolicy.FREE_ACTIVE_JOB_LIMIT)),
        )
    }

    @Test
    fun `the limit is the three the contract states`() {
        assertEquals(3, ProPolicy.FREE_ACTIVE_JOB_LIMIT)
    }

    @Test
    fun `isAllowed is true only for Allowed`() {
        assertTrue(ProDecision.Allowed.isAllowed)
        assertFalse(ProDecision.Refused(ProFeature.CUT_TICKET, RefusalReason.NEEDS_PRO).isAllowed)
        assertFalse(ProDecision.Refused(ProFeature.CUT_TICKET, RefusalReason.OFFLINE_UNKNOWN).isAllowed)
    }
}
