package com.gexetr.eavehomemaintenance.domain

import kotlinx.serialization.json.Json

/**
 * JSON backup encoding, decoding and merge for the whole ledger.
 *
 * The payload is the raw [Ledger] JSON object (no wrapper) with schemaVersion 1. Decoding is
 * strict about the version — a document declaring any other schemaVersion returns null so a file
 * from a newer app is never half-read — but ignores unknown keys so additive fields are safe.
 *
 * [merge] performs a union by id with incoming records winning on conflict; local ordering is
 * preserved and incoming records not present locally are appended in their incoming order. Each
 * asset's intervals are de-duplicated by id so a corrupted merge cannot leave duplicate reminder
 * ids on one asset.
 */
object BackupCodec {

    const val SCHEMA_VERSION: Int = 1

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Serializes the ledger to pretty-printed JSON. */
    fun encode(ledger: Ledger): String = json.encodeToString(Ledger.serializer(), ledger)

    /** Returns null on any parse error or a schemaVersion other than [SCHEMA_VERSION]. */
    fun decode(text: String): Ledger? {
        val decoded = try {
            json.decodeFromString(Ledger.serializer(), text)
        } catch (_: Throwable) {
            return null
        }
        if (decoded.schemaVersion != SCHEMA_VERSION) return null
        return decoded
    }

    /**
     * Merges [incoming] into [local] by id for homes, assets and entries. Incoming records with an
     * existing id replace the local value in place; new incoming records are appended.
     */
    fun merge(local: Ledger, incoming: Ledger): Ledger {
        val homes = mergeById(local.homes, incoming.homes) { it.id }
        val assets = mergeById(local.assets, incoming.assets) { it.id }
            .map { asset -> asset.copy(intervals = asset.intervals.distinctBy { it.id }) }
        val entries = mergeById(local.entries, incoming.entries) { it.id }
        return Ledger(
            schemaVersion = SCHEMA_VERSION,
            homes = homes,
            assets = assets,
            entries = entries,
        )
    }

    private fun <T> mergeById(
        local: List<T>,
        incoming: List<T>,
        id: (T) -> String,
    ): List<T> {
        val merged = LinkedHashMap<String, T>()
        for (item in local) merged[id(item)] = item
        for (item in incoming) merged[id(item)] = item
        return merged.values.toList()
    }
}
