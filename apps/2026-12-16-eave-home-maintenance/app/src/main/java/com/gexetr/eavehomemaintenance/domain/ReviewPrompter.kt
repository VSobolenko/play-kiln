package com.gexetr.eavehomemaintenance.domain

/**
 * Throttle state for soft in-app review prompts.
 *
 * The domain contract decides only whether a prompt is due and records that one was shown; the
 * data layer persists those decisions across process restarts.
 */
interface ReviewPrompter {
    /** True when a soft prompt may be shown now without wearing out the user's patience. */
    suspend fun shouldSoftPrompt(nowMillis: Long = System.currentTimeMillis()): Boolean

    /** Records that a review prompt was shown at [nowMillis]. */
    suspend fun markPrompted(nowMillis: Long = System.currentTimeMillis())

    /** Records that the user finished a review flow, suppressing future soft prompts. */
    suspend fun markCompleted()
}
