package com.gexetr.barstock.domain.review

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/**
 * The soft In-App Review throttle, as the domain declares it.
 *
 * Policy (also in `.cursor/rules/in-app-review.mdc`): soft-prompt after the first successful
 * primary action when the user has not completed a review flow and was not prompted in the last
 * [SOFT_PROMPT_COOLDOWN]. Settings "Rate app" always attempts the Review API and records a prompt
 * even inside the cooldown.
 *
 * `ui/` may depend only on `domain/`, so a screen names this interface; the DataStore-backed
 * implementation is `data/ReviewPromptStore.kt`.
 */
interface ReviewPromptStore {

    suspend fun shouldSoftPrompt(nowMillis: Long = System.currentTimeMillis()): Boolean

    suspend fun markPrompted(nowMillis: Long = System.currentTimeMillis())

    suspend fun markCompleted()

    companion object {
        /** Soft prompts at most once per 90 days unless the user already completed a flow. */
        val SOFT_PROMPT_COOLDOWN: Duration = 90.days
    }
}
