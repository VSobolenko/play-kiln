package com.gexetr.barstock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gexetr.barstock.domain.review.ReviewPromptStore as DomainReviewPromptStore
import kotlinx.coroutines.flow.first

private val Context.reviewPromptStore by preferencesDataStore(name = "review_prompts")

/**
 * Persists soft In-App Review throttle state so prompts stay moderate.
 *
 * The contract is `domain.review.ReviewPromptStore`; this class is its DataStore implementation, kept
 * in `data/` because a screen may not name a DataStore type. Policy (also in
 * `.cursor/rules/in-app-review.mdc`): soft-prompt after the first successful primary action when the
 * user has not completed a review flow and was not prompted in the last
 * [DomainReviewPromptStore.SOFT_PROMPT_COOLDOWN]. Settings "Rate app" always attempts the Review API
 * and records a prompt even inside the cooldown.
 */
class ReviewPromptStore(
    private val dataStore: DataStore<Preferences>,
) : DomainReviewPromptStore {
    constructor(context: Context) : this(context.applicationContext.reviewPromptStore)

    override suspend fun shouldSoftPrompt(nowMillis: Long): Boolean {
        val prefs = dataStore.data.first()
        if (prefs[REVIEW_COMPLETED] == true) return false
        val last = prefs[LAST_PROMPTED_AT] ?: 0L
        if (last == 0L) return true
        return nowMillis - last >= DomainReviewPromptStore.SOFT_PROMPT_COOLDOWN.inWholeMilliseconds
    }

    override suspend fun markPrompted(nowMillis: Long) {
        dataStore.edit { prefs ->
            prefs[LAST_PROMPTED_AT] = nowMillis
        }
    }

    override suspend fun markCompleted() {
        dataStore.edit { prefs ->
            prefs[REVIEW_COMPLETED] = true
        }
    }

    private companion object {
        private val LAST_PROMPTED_AT = longPreferencesKey("last_prompted_at")
        private val REVIEW_COMPLETED = booleanPreferencesKey("review_completed")
    }
}
