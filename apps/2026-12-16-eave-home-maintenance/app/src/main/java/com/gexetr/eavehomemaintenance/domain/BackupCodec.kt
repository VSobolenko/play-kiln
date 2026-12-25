package com.gexetr.eavehomemaintenance.domain

import kotlinx.serialization.json.Json

/** Why a ledger document could not be decoded. */
enum class DecodeFailure {
    EMPTY_INPUT,
    MALFORMED_JSON,
    UNSUPPORTED_VERSION,
    VALIDATION_FAILED,
}

/**
 * Typed decode outcome so callers can distinguish corrupt input from a document written by a
 * newer app version — the latter must never be quarantined as corrupt or overwritten.
 */
sealed interface DecodeResult {
    data class Success(val ledger: Ledger) : DecodeResult

    data class Invalid(
        val reason: DecodeFailure,
        val issues: List<LedgerIssue> = emptyList(),
    ) : DecodeResult

    data class FutureVersion(val version: Int) : DecodeResult
}

/** Result of [BackupCodec.mergeResult]: the merged ledger plus typed problems for UI to report. */
data class MergeResult(
    val ledger: Ledger,
    val issues: List<LedgerIssue> = emptyList(),
)

/**
 * JSON backup encoding, decoding, validation and merge for the whole ledger.
 *
 * The payload is the raw [Ledger] JSON object (no wrapper) with schema version 2. [decodeResult]
 * distinguishes:
 * - [DecodeResult.Success] — valid v1 (migrated in memory to v2) or v2 ledger;
 * - [DecodeResult.Invalid] — malformed JSON, empty input, or a ledger failing [validate];
 * - [DecodeResult.FutureVersion] — a schema version newer than [SCHEMA_VERSION], refused rather
 *   than half-read.
 *
 * Base64 is never used: photo bytes live in their own files and are streamed by the archive layer.
 *
 * [mergeResult] (and its ledger-only wrapper [merge]) performs a union by id with incoming records
 * winning on conflict; local ordering is preserved and incoming records not present locally are
 * appended in their incoming order. Cross-references are enforced on merge:
 * - an incoming asset whose `homeId` is not present in the merged homes is dropped;
 * - an interval whose `assetId` does not match its owning asset is dropped;
 * - an incoming entry whose `assetId` is not present in the merged assets is dropped;
 * - an `intervalId` link that does not resolve to an interval on the entry's asset is cleared.
 * Each dropped/cleared cross-reference is reported in [MergeResult.issues] instead of silently
 * disappearing. Duplicate interval ids inside one asset are de-duplicated (first wins), matching
 * the original merge contract.
 */
object BackupCodec {

    const val SCHEMA_VERSION: Int = 2

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Serializes the ledger to pretty-printed JSON at the current [SCHEMA_VERSION]. */
    fun encode(ledger: Ledger): String =
        json.encodeToString(Ledger.serializer(), ledger.copy(schemaVersion = SCHEMA_VERSION))

    /**
     * Migrates a supported older ledger to the current schema in memory. v1 is a subset of v2, so
     * the serializer's default values already supply the new fields; only the version marker moves.
     */
    fun migrate(ledger: Ledger): Ledger =
        if (ledger.schemaVersion == SCHEMA_VERSION) ledger else ledger.copy(schemaVersion = SCHEMA_VERSION)

    /** Returns the decoded ledger only on [DecodeResult.Success]; null otherwise. */
    fun decode(text: String): Ledger? = when (val result = decodeResult(text)) {
        is DecodeResult.Success -> result.ledger
        else -> null
    }

    /** Typed decode: parses, checks the schema version, migrates v1 and validates integrity. */
    fun decodeResult(text: String): DecodeResult {
        if (text.isBlank()) return DecodeResult.Invalid(DecodeFailure.EMPTY_INPUT)
        val decoded = try {
            json.decodeFromString(Ledger.serializer(), text)
        } catch (_: Throwable) {
            return DecodeResult.Invalid(DecodeFailure.MALFORMED_JSON)
        }
        if (decoded.schemaVersion > SCHEMA_VERSION) {
            return DecodeResult.FutureVersion(decoded.schemaVersion)
        }
        if (decoded.schemaVersion < 1) {
            return DecodeResult.Invalid(DecodeFailure.UNSUPPORTED_VERSION)
        }
        val migrated = migrate(decoded)
        val validation = validate(migrated)
        if (!validation.isValid) {
            return DecodeResult.Invalid(DecodeFailure.VALIDATION_FAILED, validation.issues)
        }
        return DecodeResult.Success(migrated)
    }

    /**
     * Pure referential/data integrity validation. Checks duplicate ids, cross-references
     * (asset -> home, entry -> asset, entry.intervalId -> interval on that asset, interval ->
     * owning asset), parseable ISO dates on every date field, and safe bare photo refs.
     */
    fun validate(ledger: Ledger): ValidationResult {
        val issues = mutableListOf<LedgerIssue>()

        duplicateIds(ledger.homes.map { it.id }).forEach {
            issues += LedgerIssue(LedgerIssueCode.DUPLICATE_HOME_ID, entityId = it)
        }
        duplicateIds(ledger.assets.map { it.id }).forEach {
            issues += LedgerIssue(LedgerIssueCode.DUPLICATE_ASSET_ID, entityId = it)
        }
        duplicateIds(ledger.entries.map { it.id }).forEach {
            issues += LedgerIssue(LedgerIssueCode.DUPLICATE_ENTRY_ID, entityId = it)
        }
        val allIntervals = ledger.assets.flatMap { it.intervals }
        duplicateIds(allIntervals.map { it.id }).forEach {
            issues += LedgerIssue(LedgerIssueCode.DUPLICATE_INTERVAL_ID, entityId = it)
        }

        val homeIds = ledger.homes.map { it.id }.toSet()
        val assetIds = ledger.assets.map { it.id }.toSet()
        val intervalsByAsset = ledger.assets.associate { asset -> asset.id to asset.intervals.map { it.id }.toSet() }

        for (asset in ledger.assets) {
            if (asset.homeId !in homeIds) {
                issues += LedgerIssue(
                    LedgerIssueCode.UNKNOWN_HOME_REFERENCE,
                    entityId = asset.id,
                    referenceId = asset.homeId,
                )
            }
            validateOptionalDate(asset.installDate, LedgerIssueCode.INVALID_INSTALL_DATE, asset.id, issues)
            validateOptionalDate(asset.warrantyEnd, LedgerIssueCode.INVALID_WARRANTY_END, asset.id, issues)
            for (ref in asset.photoRefs) {
                if (!PhotoRefs.isSafe(ref)) {
                    issues += LedgerIssue(LedgerIssueCode.UNSAFE_PHOTO_REF, entityId = asset.id, value = ref)
                }
            }
            for (interval in asset.intervals) {
                if (interval.assetId != asset.id) {
                    issues += LedgerIssue(
                        LedgerIssueCode.INTERVAL_ASSET_MISMATCH,
                        entityId = interval.id,
                        referenceId = interval.assetId,
                        value = asset.id,
                    )
                }
                validateOptionalDate(interval.lastDoneDate, LedgerIssueCode.INVALID_LAST_DONE_DATE, interval.id, issues)
                validateOptionalDate(interval.nextDueDate, LedgerIssueCode.INVALID_NEXT_DUE_DATE, interval.id, issues)
            }
        }

        for (entry in ledger.entries) {
            if (entry.assetId !in assetIds) {
                issues += LedgerIssue(
                    LedgerIssueCode.UNKNOWN_ASSET_REFERENCE,
                    entityId = entry.id,
                    referenceId = entry.assetId,
                )
            }
            if (DueDates.parseDate(entry.date) == null) {
                issues += LedgerIssue(LedgerIssueCode.INVALID_SERVICE_DATE, entityId = entry.id, value = entry.date)
            }
            val intervalId = entry.intervalId
            if (intervalId != null && intervalId !in intervalsByAsset[entry.assetId].orEmpty()) {
                issues += LedgerIssue(
                    LedgerIssueCode.UNKNOWN_INTERVAL_REFERENCE,
                    entityId = entry.id,
                    referenceId = intervalId,
                )
            }
            val receipt = entry.receiptPhotoRef
            if (receipt != null && receipt.isNotEmpty() && !PhotoRefs.isSafe(receipt)) {
                issues += LedgerIssue(LedgerIssueCode.UNSAFE_PHOTO_REF, entityId = entry.id, value = receipt)
            }
        }

        return ValidationResult(issues)
    }

    /**
     * Merges [incoming] into [local] by id for homes, assets and entries, enforcing valid
     * cross-references and reporting any dropped links in [MergeResult.issues].
     */
    fun mergeResult(local: Ledger, incoming: Ledger): MergeResult {
        val issues = mutableListOf<LedgerIssue>()
        val homes = mergeById(local.homes, incoming.homes) { it.id }
        val homeIds = homes.map { it.id }.toSet()

        val validIncomingAssets = mutableListOf<Asset>()
        for (asset in incoming.assets) {
            if (asset.homeId !in homeIds) {
                issues += LedgerIssue(
                    LedgerIssueCode.UNKNOWN_HOME_REFERENCE,
                    entityId = asset.id,
                    referenceId = asset.homeId,
                )
                continue
            }
            val cleanedIntervals = mutableListOf<ReminderInterval>()
            for (interval in asset.intervals) {
                if (interval.assetId != asset.id) {
                    issues += LedgerIssue(
                        LedgerIssueCode.INTERVAL_ASSET_MISMATCH,
                        entityId = interval.id,
                        referenceId = interval.assetId,
                        value = asset.id,
                    )
                    continue
                }
                cleanedIntervals += interval
            }
            val deduped = cleanedIntervals.distinctBy { it.id }
            validIncomingAssets += asset.copy(intervals = deduped)
        }

        val assets = mergeById(local.assets, validIncomingAssets) { it.id }
        val assetIds = assets.map { it.id }.toSet()
        val intervalsByAsset = assets.associate { asset -> asset.id to asset.intervals.map { it.id }.toSet() }

        val validIncomingEntries = mutableListOf<ServiceEntry>()
        for (entry in incoming.entries) {
            if (entry.assetId !in assetIds) {
                issues += LedgerIssue(
                    LedgerIssueCode.UNKNOWN_ASSET_REFERENCE,
                    entityId = entry.id,
                    referenceId = entry.assetId,
                )
                continue
            }
            validIncomingEntries += entry
        }

        val mergedEntries = mergeById(local.entries, validIncomingEntries) { it.id }.map { entry ->
            val intervalId = entry.intervalId
            if (intervalId != null && intervalId !in intervalsByAsset[entry.assetId].orEmpty()) {
                issues += LedgerIssue(
                    LedgerIssueCode.UNKNOWN_INTERVAL_REFERENCE,
                    entityId = entry.id,
                    referenceId = intervalId,
                )
                entry.copy(intervalId = null)
            } else {
                entry
            }
        }

        return MergeResult(
            ledger = Ledger(
                schemaVersion = SCHEMA_VERSION,
                homes = homes,
                assets = assets,
                entries = mergedEntries,
            ),
            issues = issues,
        )
    }

    /**
     * Ledger-only merge wrapper over [mergeResult]. Invalid incoming cross-references are dropped;
     * use [mergeResult] when the caller wants to warn the user about what was dropped.
     */
    fun merge(local: Ledger, incoming: Ledger): Ledger = mergeResult(local, incoming).ledger

    private fun validateOptionalDate(
        raw: String?,
        code: LedgerIssueCode,
        entityId: String?,
        issues: MutableList<LedgerIssue>,
    ) {
        if (raw == null || raw.isBlank()) return
        if (DueDates.parseDate(raw) == null) {
            issues += LedgerIssue(code, entityId = entityId, value = raw)
        }
    }

    private fun duplicateIds(ids: List<String>): List<String> {
        val seen = mutableSetOf<String>()
        val duplicates = LinkedHashSet<String>()
        for (id in ids) {
            if (!seen.add(id)) duplicates += id
        }
        return duplicates.toList()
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
