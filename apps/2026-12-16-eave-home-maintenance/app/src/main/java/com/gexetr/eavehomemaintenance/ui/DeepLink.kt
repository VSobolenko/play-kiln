package com.gexetr.eavehomemaintenance.ui

import android.content.Intent
import com.gexetr.eavehomemaintenance.domain.LedgerRepository

/**
 * Intent extra keys stamped on reminder notifications. Mirrors the scheduler's constants so the
 * UI layer reads them without importing the data implementation; DeepLinkTest asserts they agree.
 */
internal const val EXTRA_ASSET_ID = "com.gexetr.eavehomemaintenance.extra.ASSET_ID"
internal const val EXTRA_REMINDER_ID = "com.gexetr.eavehomemaintenance.extra.REMINDER_ID"
internal const val EXTRA_INTERVAL_ID = "com.gexetr.eavehomemaintenance.extra.INTERVAL_ID"

/**
 * A reminder-notification deep link decoded from the launch/update intent.
 *
 * The scheduler always stamps the asset id; reminder/interval ids are carried for provenance and
 * to resolve an asset if a future notification omits the asset id.
 */
data class DeepLinkRequest(
    val assetId: String?,
    val reminderId: String?,
    val intervalId: String?,
)

fun Intent.toDeepLinkRequest(): DeepLinkRequest? {
    val assetId = getStringExtra(EXTRA_ASSET_ID)?.takeIf { it.isNotBlank() }
    val reminderId = getStringExtra(EXTRA_REMINDER_ID)?.takeIf { it.isNotBlank() }
    val intervalId = getStringExtra(EXTRA_INTERVAL_ID)?.takeIf { it.isNotBlank() }
    if (assetId == null && reminderId == null && intervalId == null) return null
    return DeepLinkRequest(assetId = assetId, reminderId = reminderId, intervalId = intervalId)
}

/**
 * Resolves a deep link to a live asset id, or `null` when the asset was deleted/missing so the
 * caller falls back to Home without crashing or showing a blank detail pane.
 */
suspend fun resolveDeepLinkAsset(
    request: DeepLinkRequest?,
    ledger: LedgerRepository,
): String? {
    if (request == null) return null
    val loaded = runCatching { ledger.load() }.getOrNull() ?: return null
    request.assetId?.let { id ->
        return id.takeIf { assetId -> loaded.assets.any { it.id == assetId } }
    }
    val intervalId = request.intervalId
    val reminderId = request.reminderId
    return loaded.assets.firstOrNull { asset ->
        asset.intervals.any { interval ->
            (intervalId != null && interval.id == intervalId) ||
                (reminderId != null && interval.id == reminderId)
        } ||
            loaded.entries.any { entry ->
                reminderId != null && entry.id == reminderId && entry.assetId == asset.id
            }
    }?.id
}
