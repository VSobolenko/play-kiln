package com.gexetr.eavehomemaintenance.domain

import kotlinx.serialization.Serializable

/**
 * Core home-maintenance ledger model.
 *
 * The model is intentionally flat and serializable so one file (or one backup JSON document)
 * carries the whole account: homes own assets, assets carry their own reminder intervals, and
 * service entries reference an asset by id. All dates are ISO-8601 calendar dates (`yyyy-MM-dd`)
 * stored as nullable strings for optional fields, so a corrupt or hand-edited date is a value the
 * domain can reject (`DueDates.parseDate`) rather than a crash during deserialization.
 *
 * Ids are opaque strings (UUIDs in practice). Photos are referenced by bare filename inside the
 * app-private photos directory; the actual files never live inside the ledger JSON.
 *
 * Schema history:
 * - v1: original ledger shape.
 * - v2: additive fields on [Asset] (`location`, `notes`, `archivedAt`), [ReminderInterval]
 *   (`nextDueDate`, `enabled`) and [ServiceEntry] (`intervalId`). Every added field has a default,
 *   so a v1 document decodes and migrates in memory via [BackupCodec.migrate].
 */
@Serializable
data class Home(
    val id: String,
    val label: String,
    val address: String = "",
    val createdAt: Long = 0L,
)

/**
 * A repeating maintenance task attached to one asset.
 *
 * [lastDoneDate] is the date the task was last completed. When it is present, the next due date is
 * `lastDoneDate + intervalMonths` (see [DueDates.nextIntervalDue]) unless [nextDueDate] is set.
 *
 * [nextDueDate] is an explicit first-due anchor, used when there is no completion history. When it
 * parses as a date it takes precedence over [lastDoneDate] (see [DueDates.nextIntervalDue]).
 * Completing a task clears [nextDueDate] and sets [lastDoneDate] to the completion date.
 *
 * [enabled] allows the user to keep a task without scheduling it; a disabled interval has no due
 * date and is not scheduled for reminders.
 */
@Serializable
data class ReminderInterval(
    val id: String,
    val assetId: String,
    val taskLabel: String,
    val intervalMonths: Int,
    val lastDoneDate: String? = null,
    val nextDueDate: String? = null,
    val enabled: Boolean = true,
)

/** The kind of service event recorded in the asset's history. */
@Serializable
enum class ServiceKind {
    SERVICE,
    REPAIR,
    FILTER_CHANGE,
    INSPECTION,
    OTHER,
}

/**
 * One physical appliance or system in a home.
 *
 * [warrantyEnd] is a separate date from [installDate] so the app can surface warranty expiry as a
 * due task without inventing a service entry for it. [photoRefs] are bare filenames managed by the
 * photo store; [intervals] are owned by this asset (never shared between assets).
 *
 * [archivedAt] stores the epoch-millisecond instant an asset was archived, or null when active.
 * Archived assets stay stored, exported and restorable, but are excluded from due tasks and
 * reminder scheduling ([DueDates.tasks]).
 */
@Serializable
data class Asset(
    val id: String,
    val homeId: String,
    val name: String,
    val typeLabel: String,
    val make: String = "",
    val model: String = "",
    val serial: String = "",
    val installDate: String? = null,
    val warrantyEnd: String? = null,
    val photoRefs: List<String> = emptyList(),
    val intervals: List<ReminderInterval> = emptyList(),
    val location: String = "",
    val notes: String = "",
    val archivedAt: Long? = null,
)

/**
 * One logged service event for an asset.
 *
 * [date] is an ISO calendar date. [cost] is nullable because many home tasks (filter rinses,
 * inspections) cost nothing or the owner does not know the figure. [receiptPhotoRef] is a bare
 * filename in the app-private photo directory. [intervalId] optionally links the completion to
 * the asset's [ReminderInterval] it satisfied.
 */
@Serializable
data class ServiceEntry(
    val id: String,
    val assetId: String,
    val date: String,
    val kind: ServiceKind = ServiceKind.SERVICE,
    val cost: Double? = null,
    val vendor: String = "",
    val note: String = "",
    val receiptPhotoRef: String? = null,
    val intervalId: String? = null,
)

/**
 * The whole local ledger.
 *
 * [schemaVersion] is checked by [BackupCodec.decodeResult]; a file written by a future schema
 * version is refused rather than silently truncated or overwritten.
 */
@Serializable
data class Ledger(
    val schemaVersion: Int = BackupCodec.SCHEMA_VERSION,
    val homes: List<Home> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val entries: List<ServiceEntry> = emptyList(),
)
