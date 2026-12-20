package com.gexetr.barstock.data.pro

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.pro.CachedEntitlement
import com.gexetr.barstock.domain.pro.EntitlementCache
import java.io.IOException
import kotlinx.coroutines.flow.first

/**
 * The single DataStore instance for the entitlement cache.
 *
 * Its own file (`pro_entitlement`), deliberately not `app_settings`: preferences are the shop's to
 * change and the entitlement is not, and a separate file is what keeps a `Clear preferences` gesture
 * from erasing a purchase record (`DEC-bill-10`). `preferencesDataStore` is a property delegate and
 * throws when declared twice for one name, so it stays private to this file.
 */
private val Context.entitlementDataStore by preferencesDataStore(name = "pro_entitlement")

/**
 * The shipped [EntitlementCache].
 *
 * An unreadable file degrades to `FREE` rather than throwing — the spec's own answer to a corrupt
 * entitlement cache is "no new Pro work, everything readable, re-check promised" — and a value this
 * build does not understand is likewise `FREE`, never a guessed `PRO`.
 */
class DataStoreEntitlementCache(private val context: Context) : EntitlementCache {

    override suspend fun read(): CachedEntitlement {
        val preferences = try {
            context.entitlementDataStore.data.first()
        } catch (_: IOException) {
            emptyPreferences()
        }

        val entitlement = when (preferences[EntitlementKeys.VERIFIED_ENTITLEMENT]) {
            Entitlement.PRO.name -> Entitlement.PRO
            Entitlement.FREE.name -> Entitlement.FREE
            // Anything else — an older value, `UNKNOWN_OFFLINE`, a corruption — is not ownership.
            else -> Entitlement.FREE
        }
        return CachedEntitlement(
            verifiedEntitlement = entitlement,
            verifiedAtMillis = preferences[EntitlementKeys.VERIFIED_AT],
            acknowledgementPending = preferences[EntitlementKeys.ACKNOWLEDGEMENT_PENDING] ?: false,
        )
    }

    override suspend fun write(cached: CachedEntitlement) {
        context.entitlementDataStore.edit { preferences ->
            preferences[EntitlementKeys.VERIFIED_ENTITLEMENT] = cached.verifiedEntitlement.name
            val at = cached.verifiedAtMillis
            if (at == null) {
                preferences.remove(EntitlementKeys.VERIFIED_AT)
            } else {
                preferences[EntitlementKeys.VERIFIED_AT] = at
            }
            preferences[EntitlementKeys.ACKNOWLEDGEMENT_PENDING] = cached.acknowledgementPending
        }
    }
}

/**
 * The three keys, in one object, named by what they mean and not by what wrote them.
 *
 * They are private to this file because a second reader of an entitlement key is a second writer of
 * the entitlement, which is what `DEC-bill-04` forbids.
 */
private object EntitlementKeys {
    val VERIFIED_ENTITLEMENT = stringPreferencesKey("verified_entitlement")
    val VERIFIED_AT = longPreferencesKey("verified_at_utc_millis")
    val ACKNOWLEDGEMENT_PENDING = booleanPreferencesKey("acknowledgement_pending")
}
