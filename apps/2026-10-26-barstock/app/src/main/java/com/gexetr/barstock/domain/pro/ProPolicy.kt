package com.gexetr.barstock.domain.pro

import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.ProFeature

/**
 * Everything a gate needs to answer one question: what the shop owns, and how much of the free tier
 * is already in use.
 *
 * The job count is part of the state rather than a call-site argument because the free tier's third
 * job is a property of the *notebook*, not of the screen that happens to offer `Create job`
 * (annex A §A.10, `OD-003`). A screen that passed its own count could disagree with the count the
 * next screen passed, and only one of the two would be right.
 */
data class ProState(
    val entitlement: Entitlement,
    val activeJobCount: Int,
)

/**
 * The answer to a gate question.
 *
 * `Refused` names **which** capability was asked for and **why**, because a bare `false` leaves the
 * caller to invent wording and the wording is where a paywall starts claiming more than the build
 * does (`DEC-bill-04`, brief §9.4). The refusal reasons are a closed set: a new reason is a change to
 * this file, not a sentence somebody typed at a call site.
 */
sealed interface ProDecision {

    /** Act now. Nothing is shown, nothing is written, no sheet opens. */
    data object Allowed : ProDecision

    /**
     * The action does not happen. [reason] chooses the copy; [feature] chooses which capability the
     * sheet explains, so the same action never explains two different things on two screens.
     */
    data class Refused(val feature: ProFeature, val reason: RefusalReason) : ProDecision
}

/**
 * Why an action was refused. Four reasons, and each one has a different answer for the user.
 *
 * [PRICE_UNAVAILABLE] is produced by the purchase path, never by [ProPolicy]: it answers "may I sell
 * you this now?" when Play did not return a price for this session, and it lives in the same closed
 * set so a sheet needs one vocabulary rather than two (`DEC-bill-06`).
 */
enum class RefusalReason {

    /** The action is Pro and this device is not. The sheet names [ProFeature]. */
    NEEDS_PRO,

    /** The free tier's saved-job limit is reached. Archive a job or buy Pro; nothing is locked. */
    JOB_LIMIT_REACHED,

    /**
     * The purchase could not be re-verified and the last verified state is Pro. New Pro work waits;
     * every record stays readable, printable and shareable (`FR-BILL-005`).
     */
    OFFLINE_UNKNOWN,

    /** Play returned no price for this session, so no purchase control may be shown. */
    PRICE_UNAVAILABLE,
}

/**
 * The one place a Pro gate is decided (annex A §A.10, brief §8.7, `DEC-bill-04`).
 *
 * ## The rule this object exists to enforce
 *
 * **A gate fires when a new object is created or a Pro-only workflow starts — never when something
 * that already exists is opened, read, printed, shared as PDF or text, corrected, completed or
 * deleted.** `DEC-bill-11` and annex A §A.10's non-negotiable exist because the failure mode is
 * subtle: a shop that has data and loses access must still be able to walk to the rack with the
 * paper the app printed. So reading is not a case this object has an answer for — it has no call to
 * make, because every value of [ProFeature] is a production action
 * ([gatedFeatures] is the whole closed set, and it is the list a reviewer can audit). A refunded
 * user's ledger is readable; `Receive stock` is what asks.
 *
 * ## The two tiers, exactly as annex A §A.10 draws them
 *
 * | | Free | Pro |
 * |---|---|---|
 * | standalone calculation | unlimited within the technical limits | same engine, same rules |
 * | saved/active jobs | [FREE_ACTIVE_JOB_LIMIT], and only creating the next one is refused | unlimited |
 * | plan inspection, plan PDF/text | full result, with a footer line | full report, no footer |
 * | every other [ProFeature] | refused at the action | allowed |
 *
 * No limit here makes a free calculation less accurate, because no limit touches the engine: the
 * same snapshot, solver, validator and [com.gexetr.barstock.domain.planning.KerfModel] serve both
 * tiers (brief §9.2).
 *
 * ## Offline is its own state, and it is not Pro
 *
 * `UNKNOWN_OFFLINE` means a purchase that was verified once cannot be verified now. It is **not**
 * permission: a new Pro action is refused with [RefusalReason.OFFLINE_UNKNOWN] rather than being
 * waved through, because an unverifiable claim that grants paid work is indistinguishable from a
 * device that never bought anything. `UNKNOWN_OFFLINE` is also never a lock — the refusal is per
 * action, the refusal names the reason, and every existing record stays readable. The device that
 * never verified anything is `FREE`, so an offline first run cannot be mistaken for ownership
 * (annex A §A.5, brief `FR-BILL-005`).
 */
object ProPolicy {

    /**
     * The free tier's saved-job limit (`OD-003`): **3**. It is one constant because three places
     * want the number — this gate, the copy that formats it as a parameter, and the test — and a
     * literal `3` in a screen is a limit nobody can find when it changes.
     */
    const val FREE_ACTIVE_JOB_LIMIT: Int = 3

    /**
     * May this device use [feature] now?
     *
     * Call this at the moment a new object is created or a Pro workflow starts. Do **not** call it to
     * decide whether an existing job, ticket, ledger row, label or report may be opened: that answer
     * is always yes and has no reason to ask.
     */
    fun decide(state: ProState, feature: ProFeature): ProDecision = when (state.entitlement) {
        Entitlement.PRO -> ProDecision.Allowed
        Entitlement.FREE -> ProDecision.Refused(feature, RefusalReason.NEEDS_PRO)
        Entitlement.UNKNOWN_OFFLINE ->
            ProDecision.Refused(feature, RefusalReason.OFFLINE_UNKNOWN)
    }

    /**
     * May a **new** job be created?
     *
     * The free count is a ceiling on creating, not a fence around what exists: at the limit the
     * refusal is [RefusalReason.JOB_LIMIT_REACHED] (so the sheet can say "3 of 3" from
     * [FREE_ACTIVE_JOB_LIMIT]), and the three jobs already on the device stay open, editable,
     * plannable and exportable (annex A §A.10).
     *
     * Archiving a job is the free escape, and it is deliberately not modelled here: archiving is not
     * something a gate may refuse, so it never comes through this object at all.
     *
     * `UNKNOWN_OFFLINE` is refused **at** the ceiling and allowed **below** it, because the two halves
     * are different claims. Above the ceiling the question is ownership, and an unverifiable claim is
     * not ownership. Below it the question is the free tier, and the free tier is three jobs whether
     * Play answered or not — refusing the first one would be this gate taking away work nobody was
     * ever asked to pay for.
     */
    fun canCreateJob(state: ProState): ProDecision {
        if (state.activeJobCount < FREE_ACTIVE_JOB_LIMIT) return ProDecision.Allowed
        return when (state.entitlement) {
            Entitlement.PRO -> ProDecision.Allowed
            Entitlement.FREE ->
                ProDecision.Refused(ProFeature.EXTRA_JOBS, RefusalReason.JOB_LIMIT_REACHED)
            Entitlement.UNKNOWN_OFFLINE ->
                ProDecision.Refused(ProFeature.EXTRA_JOBS, RefusalReason.OFFLINE_UNKNOWN)
        }
    }

    /**
     * Every capability a gate may ever fire on — and therefore the complete list of things a
     * refusal can be about.
     *
     * It is derived from the closed enum rather than hand-written, so a feature added to
     * [ProFeature] is gated by this object the day it is added instead of the day somebody remembers
     * to add a second list. A capability that is *not* in this set is not gated at all, which is the
     * only shape in which "reading is never gated" stays true as the app grows.
     */
    fun gatedFeatures(): Set<ProFeature> = ProFeature.entries.toSet()
}

/** `true` for [ProDecision.Allowed]. Convenience for a caller that does not need the refusal. */
val ProDecision.isAllowed: Boolean get() = this is ProDecision.Allowed
