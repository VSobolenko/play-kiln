package com.gexetr.barstock.domain.backup

import com.gexetr.barstock.data.db.CutExecutionEntity
import com.gexetr.barstock.data.db.CutStepExecutionEntity
import com.gexetr.barstock.data.db.ExecutionBarOutcomeEntity
import com.gexetr.barstock.data.db.InventoryBatchEntity
import com.gexetr.barstock.data.db.JobEntity
import com.gexetr.barstock.data.db.MaterialSpecEntity
import com.gexetr.barstock.data.db.PartEntity
import com.gexetr.barstock.data.db.PlanBarEntity
import com.gexetr.barstock.data.db.PlanRevisionEntity
import com.gexetr.barstock.data.db.StockMovementEntity
import com.gexetr.barstock.data.db.StockOptionEntity
import com.gexetr.barstock.data.db.StockPieceEntity
import com.gexetr.barstock.data.db.StockReservationEntity
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.model.RemainderDisposition
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.SourceDisposition
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * The notebook as one JSON file: the shop's whole record, portable off the device (`ADD-003`).
 *
 * ## Why a wire format of its own, and not the Room classes
 *
 * A backup is a **contract with a future build**, not a serialisation of today's `@Entity`. Tying the
 * file to the Room classes would mean that adding a column silently changes the file format, that a
 * removed column makes every old backup undecodable, and that the shape a shop's data takes on disk
 * is decided by a migration nobody wrote for it. So the rows below mirror the tables deliberately and
 * [SCHEMA_VERSION] moves when they change, which is the only way `UnsupportedVersion` can be a
 * truthful answer instead of a guess.
 *
 * ## The entitlement is not data, and it is not in this file
 *
 * No row here carries `Entitlement`, a purchase token, an order id, a price or an acknowledgement
 * flag (`DEC-bill-10`). Two consequences, both intended: a backup handed to another shop cannot
 * grant Pro, and restoring an old notebook cannot revoke it. Ownership lives in the entitlement cache
 * (`EntitlementRepository`), which Play is the only source of.
 *
 * ## Validation happens before a single write
 *
 * [decodeOrNull] decodes **and** validates, so an `Ok` result is the only value the caller may hand
 * to the importer, and a refusal is a refusal of the whole file rather than of the rows that happened
 * to parse. A restore that wrote the tables it understood and skipped the ones it did not would leave
 * a notebook whose ledger does not add up, and no screen would say so.
 */
object NotebookBackup {

    /**
     * The file format's version.
     *
     * Bumped when a row gains, loses or renames a field. A reader that meets a newer file says so
     * (`UnsupportedVersion`) instead of trying to decode it and reporting "damaged" — a shop with a
     * backup from a newer app needs to be told to update, not to worry about corrupt data.
     */
    const val SCHEMA_VERSION: Int = 1

    /** Identifies the file as this app's, so "restore" on a random JSON says what it is. */
    const val FORMAT_MARKER: String = "barstock-notebook"

    const val FORMAT_KEY: String = "format"
    const val SCHEMA_VERSION_KEY: String = "schemaVersion"
    const val EXPORTED_AT_KEY: String = "exportedAtEpochMillis"

    /** The key named in [BackupDecodeResult.Malformed] when the payload itself will not decode. */
    private const val PAYLOAD_FIELD = "payload"

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        // Additive fields inside one schema version are tolerated: a build that writes an extra
        // report hint must not make its own file unreadable to the build before it.
        ignoreUnknownKeys = true
    }

    /** Encodes [snapshot] as the file's text. The trailing newline is part of the file, not a courtesy. */
    fun encode(snapshot: NotebookSnapshot): String = json.encodeToString(NotebookSnapshot.serializer(), snapshot) + "\n"

    /**
     * Decodes and fully validates [json] text.
     *
     * The name says `orNull` because a caller that only wants a snapshot may ask for the `Ok` case;
     * the result is a closed set so the other three outcomes cannot be mistaken for success.
     */
    fun decodeOrNull(json: String): BackupDecodeResult {
        val element = try {
            this.json.parseToJsonElement(json)
        } catch (_: IllegalArgumentException) {
            // Not JSON at all — a photo, a CSV, a truncated download. `SerializationException` is an
            // `IllegalArgumentException`, so one clause covers both and cannot be ordered wrongly.
            return BackupDecodeResult.NotABarstockFile
        }

        val root = element as? JsonObject ?: return BackupDecodeResult.NotABarstockFile
        if (root.stringField(FORMAT_KEY) != FORMAT_MARKER) {
            return BackupDecodeResult.NotABarstockFile
        }

        val versionText = root.stringField(SCHEMA_VERSION_KEY)
            ?: return BackupDecodeResult.Malformed(SCHEMA_VERSION_KEY)
        val found = versionText.toIntOrNull() ?: return BackupDecodeResult.Malformed(SCHEMA_VERSION_KEY)
        if (found != SCHEMA_VERSION) return BackupDecodeResult.UnsupportedVersion(found, SCHEMA_VERSION)

        val snapshot = try {
            this.json.decodeFromJsonElement(NotebookSnapshot.serializer(), root)
        } catch (_: IllegalArgumentException) {
            // `SerializationException` is an `IllegalArgumentException`: a missing field, a wrong
            // type and a broken enum name are all "this payload is not the shape it claims".
            return BackupDecodeResult.Malformed(PAYLOAD_FIELD)
        }

        val problems = validate(snapshot)
        if (problems.isNotEmpty()) return BackupDecodeResult.Malformed(problems.first())
        return BackupDecodeResult.Ok(snapshot)
    }

    /**
     * Every reason [snapshot] cannot be restored, as `path`-shaped findings, empty when it can.
     *
     * The findings name a field rather than a sentence: the sentence is the screen's, translated from
     * resources, while a field path is a fact a bug report can carry. Ids are checked for blank and
     * duplicate values and every foreign key must resolve, because a notebook with an orphaned part
     * is a notebook whose totals will disagree with its own rows.
     */
    fun validate(snapshot: NotebookSnapshot): List<String> {
        val problems = mutableListOf<String>()

        fun checkIds(table: String, ids: List<String>) {
            ids.forEachIndexed { index, id ->
                if (id.isBlank()) problems += "$table[$index].id"
            }
            ids.groupingBy { it }.eachCount()
                .filterValues { count -> count > 1 }
                .keys
                .forEach { duplicate -> problems += "$table.id=$duplicate" }
        }

        checkIds("job", snapshot.jobs.map { it.id })
        checkIds("part", snapshot.parts.map { it.id })
        checkIds("materialSpec", snapshot.materialSpecs.map { it.id })
        checkIds("stockOption", snapshot.stockOptions.map { it.id })
        checkIds("inventoryBatch", snapshot.inventoryBatches.map { it.id })
        checkIds("stockPiece", snapshot.stockPieces.map { it.id })
        checkIds("planRevision", snapshot.planRevisions.map { it.id })
        checkIds("planBar", snapshot.planBars.map { it.id })
        checkIds("cutExecution", snapshot.cutExecutions.map { it.id })
        checkIds("cutStepExecution", snapshot.cutStepExecutions.map { it.id })
        checkIds("executionBarOutcome", snapshot.executionBarOutcomes.map { it.id })
        checkIds("stockMovement", snapshot.stockMovements.map { it.id })
        checkIds("stockReservation", snapshot.stockReservations.map { it.id })

        val jobIds = snapshot.jobs.mapTo(mutableSetOf()) { it.id }
        val specIds = snapshot.materialSpecs.mapTo(mutableSetOf()) { it.id }
        val revisionIds = snapshot.planRevisions.mapTo(mutableSetOf()) { it.id }
        val executionIds = snapshot.cutExecutions.mapTo(mutableSetOf()) { it.id }

        snapshot.parts.forEachIndexed { index, row ->
            if (row.jobId !in jobIds) problems += "part[$index].jobId"
            if (row.requestedNm <= 0L) problems += "part[$index].requestedNm"
            if (row.quantity < 1) problems += "part[$index].quantity"
        }
        snapshot.stockOptions.forEachIndexed { index, row ->
            if (row.materialSpecId !in specIds) problems += "stockOption[$index].materialSpecId"
            if (row.lengthNm <= 0L) problems += "stockOption[$index].lengthNm"
        }
        snapshot.inventoryBatches.forEachIndexed { index, row ->
            if (row.materialSpecId !in specIds) problems += "inventoryBatch[$index].materialSpecId"
            if (row.lengthNm <= 0L) problems += "inventoryBatch[$index].lengthNm"
            if (row.quantityOnHand < 0) problems += "inventoryBatch[$index].quantityOnHand"
        }
        snapshot.stockPieces.forEachIndexed { index, row ->
            if (row.materialSpecId !in specIds) problems += "stockPiece[$index].materialSpecId"
            if (row.lengthNm <= 0L) problems += "stockPiece[$index].lengthNm"
            if (row.qrToken.isBlank()) problems += "stockPiece[$index].qrToken"
        }
        snapshot.planRevisions.forEachIndexed { index, row ->
            if (row.jobId !in jobIds) problems += "planRevision[$index].jobId"
        }
        snapshot.planBars.forEachIndexed { index, row ->
            if (row.planRevisionId !in revisionIds) problems += "planBar[$index].planRevisionId"
        }
        snapshot.cutExecutions.forEachIndexed { index, row ->
            if (row.planRevisionId !in revisionIds) problems += "cutExecution[$index].planRevisionId"
            if (row.jobId !in jobIds) problems += "cutExecution[$index].jobId"
        }
        snapshot.cutStepExecutions.forEachIndexed { index, row ->
            if (row.executionId !in executionIds) problems += "cutStepExecution[$index].executionId"
        }
        snapshot.executionBarOutcomes.forEachIndexed { index, row ->
            if (row.executionId !in executionIds) problems += "executionBarOutcome[$index].executionId"
        }
        snapshot.stockReservations.forEachIndexed { index, row ->
            if (row.jobId !in jobIds) problems += "stockReservation[$index].jobId"
            if (row.materialSpecId !in specIds) problems += "stockReservation[$index].materialSpecId"
        }
        snapshot.materialSpecs.forEachIndexed { index, row ->
            if (row.displayName.isBlank()) problems += "materialSpec[$index].displayName"
        }

        return problems
    }

    /**
     * A field's text, or `null` when the key is absent or holds a nested value.
     *
     * `{"format":{}}` is legal JSON and `jsonPrimitive` on it throws, which would turn a stranger's
     * file into a crash instead of a refusal. A nested value is simply not a marker.
     */
    private fun JsonObject.stringField(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull
}

/** What reading a backup file produced. Four outcomes, and only one of them may be restored. */
sealed interface BackupDecodeResult {

    /** The file is this app's, this version, and every reference resolves. Safe to write. */
    data class Ok(val snapshot: NotebookSnapshot) : BackupDecodeResult

    /** A newer (or older) format than this build understands: update the app, do not "repair" it. */
    data class UnsupportedVersion(val found: Int, val supported: Int) : BackupDecodeResult

    /**
     * The file claims to be ours but a field is missing, unreadable or inconsistent. [field] is the
     * `path`-shaped finding — `part[3].jobId`, `payload`, `schemaVersion` — so the screen can explain
     * where it broke without this layer owning English prose.
     */
    data class Malformed(val field: String) : BackupDecodeResult

    /** Not a Barstock notebook: no marker, or not JSON at all. Nothing was changed. */
    data object NotABarstockFile : BackupDecodeResult
}

/**
 * One notebook, as the file holds it.
 *
 * @property exportedAtEpochMillis when the shop pressed export, in UTC milliseconds. Recorded rather
 *   than derived, and never used to decide which notebook wins a merge — there is no merge.
 */
@Serializable
data class NotebookSnapshot(
    val format: String = NotebookBackup.FORMAT_MARKER,
    val schemaVersion: Int = NotebookBackup.SCHEMA_VERSION,
    val exportedAtEpochMillis: Long,
    val jobs: List<JobRow> = emptyList(),
    val parts: List<PartRow> = emptyList(),
    val materialSpecs: List<MaterialSpecRow> = emptyList(),
    val stockOptions: List<StockOptionRow> = emptyList(),
    val inventoryBatches: List<InventoryBatchRow> = emptyList(),
    val stockPieces: List<StockPieceRow> = emptyList(),
    val planRevisions: List<PlanRevisionRow> = emptyList(),
    val planBars: List<PlanBarRow> = emptyList(),
    val cutExecutions: List<CutExecutionRow> = emptyList(),
    val cutStepExecutions: List<CutStepExecutionRow> = emptyList(),
    val executionBarOutcomes: List<ExecutionBarOutcomeRow> = emptyList(),
    val stockMovements: List<StockMovementRow> = emptyList(),
    val stockReservations: List<StockReservationRow> = emptyList(),
)

// --- rows --------------------------------------------------------------------------------------
//
// Field names are the column names, `Long` is nanometres and `Long` is cents. A row has no `@Entity`
// and no Room annotation: the file format must be able to keep a column the database has dropped, and
// must not inherit a migration the database needs.

@Serializable
data class JobRow(
    val id: String,
    val title: String,
    val reference: String? = null,
    val customerRef: String? = null,
    val notes: String? = null,
    val status: JobStatus,
    val activePlanRevisionId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val archivedAt: Long? = null,
)

@Serializable
data class PartRow(
    val id: String,
    val jobId: String,
    val materialSpecId: String,
    val label: String,
    val requestedNm: Long,
    val quantity: Int,
    val priority: Int? = null,
    val note: String? = null,
    val sortOrder: Int,
)

@Serializable
data class MaterialSpecRow(
    val id: String,
    val displayName: String,
    val family: String,
    val profileType: String,
    val profileDescription: String,
    val grade: String? = null,
    val size: String? = null,
    val wallThickness: String? = null,
    val finish: String? = null,
    val archived: Boolean = false,
    val createdAt: Long,
)

@Serializable
data class StockOptionRow(
    val id: String,
    val materialSpecId: String,
    val lengthNm: Long,
    val unitPriceCents: Long? = null,
    val bundleQuantity: Int? = null,
    val supplierRef: String? = null,
    val active: Boolean = true,
)

@Serializable
data class InventoryBatchRow(
    val id: String,
    val materialSpecId: String,
    val lengthNm: Long,
    val quantityOnHand: Int,
    val location: String? = null,
    val unitCostCents: Long? = null,
    val supplierRef: String? = null,
    val lotRef: String? = null,
    val receivedAt: Long,
    val archived: Boolean = false,
)

@Serializable
data class StockPieceRow(
    val id: String,
    val materialSpecId: String,
    val lengthNm: Long,
    val status: StockPieceStatus,
    val location: String,
    val originJobId: String? = null,
    val originExecutionId: String? = null,
    val costBasisCents: Long? = null,
    val qrToken: String,
    val createdAt: Long,
    val updatedAt: Long,
    val measuredAt: Long? = null,
)

@Serializable
data class PlanRevisionRow(
    val id: String,
    val jobId: String,
    val engineVersion: String,
    val inputDigest: String,
    val snapshotJson: String,
    val kerfNm: Long,
    val trimStartNm: Long,
    val trimEndNm: Long,
    val precision: DisplayPrecision,
    val objective: Objective,
    val solverStatus: SolverStatus,
    val totalsJson: String,
    val state: PlanState,
    val supersededBy: String? = null,
    val createdAt: Long,
)

@Serializable
data class PlanBarRow(
    val id: String,
    val planRevisionId: String,
    val sequence: Int,
    val sourceKind: SourceKind,
    val sourceId: String? = null,
    val lengthNm: Long,
    val trimStartNm: Long,
    val trimEndNm: Long,
    val kerfNm: Long,
    val remainderNm: Long,
    val partsJson: String,
)

@Serializable
data class CutExecutionRow(
    val id: String,
    val planRevisionId: String,
    val jobId: String,
    val status: ExecutionStatus,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val operatorNote: String? = null,
    val completionKey: String,
)

@Serializable
data class CutStepExecutionRow(
    val id: String,
    val executionId: String,
    val planBarId: String,
    val sequence: Int,
    val partId: String,
    val plannedNm: Long,
    val actualNm: Long? = null,
    val status: CutStepStatus,
    val issueNote: String? = null,
    val completedAt: Long? = null,
)

@Serializable
data class ExecutionBarOutcomeRow(
    val id: String,
    val executionId: String,
    val planBarId: String,
    val sourceKind: SourceKind,
    val sourceId: String? = null,
    val sourceDisposition: SourceDisposition,
    val plannedLengthNm: Long,
    val actualSourceLengthNm: Long? = null,
    val actualRemainderNm: Long? = null,
    val remainderDisposition: RemainderDisposition? = null,
    val offcutPieceId: String? = null,
    val consumptionMovementId: String? = null,
    val overrideReason: String? = null,
    val varianceAcknowledged: Boolean = false,
    val varianceNote: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val resolvedAt: Long? = null,
)

@Serializable
data class StockMovementRow(
    val id: String,
    val type: MovementType,
    val materialSpecId: String,
    val batchId: String? = null,
    val pieceId: String? = null,
    val deltaQuantity: Int,
    val deltaLengthNm: Long,
    val jobId: String? = null,
    val executionId: String? = null,
    val planRevisionId: String? = null,
    val reason: String? = null,
    val reversesMovementId: String? = null,
    val idempotencyKey: String? = null,
    val createdAt: Long,
)

@Serializable
data class StockReservationRow(
    val id: String,
    val jobId: String,
    val executionId: String? = null,
    val materialSpecId: String,
    val batchId: String? = null,
    val pieceId: String? = null,
    val quantity: Int,
    val status: ReservationStatus,
    val createdAt: Long,
    val closedAt: Long? = null,
    val closingMovementId: String? = null,
    val adoptedByExecutionId: String? = null,
)

// --- entity ↔ row ------------------------------------------------------------------------------
//
// Mechanical, and deliberately exhaustive: a column added to an entity and forgotten here is a column
// the backup silently loses, so the mapping is written field by field rather than by reflection.

fun JobEntity.toRow(): JobRow = JobRow(
    id = id,
    title = title,
    reference = reference,
    customerRef = customerRef,
    notes = notes,
    status = status,
    activePlanRevisionId = activePlanRevisionId,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt,
)

fun JobRow.toEntity(): JobEntity = JobEntity(
    id = id,
    title = title,
    reference = reference,
    customerRef = customerRef,
    notes = notes,
    status = status,
    activePlanRevisionId = activePlanRevisionId,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt,
)

fun PartEntity.toRow(): PartRow = PartRow(
    id = id,
    jobId = jobId,
    materialSpecId = materialSpecId,
    label = label,
    requestedNm = requestedNm,
    quantity = quantity,
    priority = priority,
    note = note,
    sortOrder = sortOrder,
)

fun PartRow.toEntity(): PartEntity = PartEntity(
    id = id,
    jobId = jobId,
    materialSpecId = materialSpecId,
    label = label,
    requestedNm = requestedNm,
    quantity = quantity,
    priority = priority,
    note = note,
    sortOrder = sortOrder,
)

fun MaterialSpecEntity.toRow(): MaterialSpecRow = MaterialSpecRow(
    id = id,
    displayName = displayName,
    family = family,
    profileType = profileType,
    profileDescription = profileDescription,
    grade = grade,
    size = size,
    wallThickness = wallThickness,
    finish = finish,
    archived = archived,
    createdAt = createdAt,
)

fun MaterialSpecRow.toEntity(): MaterialSpecEntity = MaterialSpecEntity(
    id = id,
    displayName = displayName,
    family = family,
    profileType = profileType,
    profileDescription = profileDescription,
    grade = grade,
    size = size,
    wallThickness = wallThickness,
    finish = finish,
    archived = archived,
    createdAt = createdAt,
)

fun StockOptionEntity.toRow(): StockOptionRow = StockOptionRow(
    id = id,
    materialSpecId = materialSpecId,
    lengthNm = lengthNm,
    unitPriceCents = unitPriceCents,
    bundleQuantity = bundleQuantity,
    supplierRef = supplierRef,
    active = active,
)

fun StockOptionRow.toEntity(): StockOptionEntity = StockOptionEntity(
    id = id,
    materialSpecId = materialSpecId,
    lengthNm = lengthNm,
    unitPriceCents = unitPriceCents,
    bundleQuantity = bundleQuantity,
    supplierRef = supplierRef,
    active = active,
)

fun InventoryBatchEntity.toRow(): InventoryBatchRow = InventoryBatchRow(
    id = id,
    materialSpecId = materialSpecId,
    lengthNm = lengthNm,
    quantityOnHand = quantityOnHand,
    location = location,
    unitCostCents = unitCostCents,
    supplierRef = supplierRef,
    lotRef = lotRef,
    receivedAt = receivedAt,
    archived = archived,
)

fun InventoryBatchRow.toEntity(): InventoryBatchEntity = InventoryBatchEntity(
    id = id,
    materialSpecId = materialSpecId,
    lengthNm = lengthNm,
    quantityOnHand = quantityOnHand,
    location = location,
    unitCostCents = unitCostCents,
    supplierRef = supplierRef,
    lotRef = lotRef,
    receivedAt = receivedAt,
    archived = archived,
)

fun StockPieceEntity.toRow(): StockPieceRow = StockPieceRow(
    id = id,
    materialSpecId = materialSpecId,
    lengthNm = lengthNm,
    status = status,
    location = location,
    originJobId = originJobId,
    originExecutionId = originExecutionId,
    costBasisCents = costBasisCents,
    qrToken = qrToken,
    createdAt = createdAt,
    updatedAt = updatedAt,
    measuredAt = measuredAt,
)

fun StockPieceRow.toEntity(): StockPieceEntity = StockPieceEntity(
    id = id,
    materialSpecId = materialSpecId,
    lengthNm = lengthNm,
    status = status,
    location = location,
    originJobId = originJobId,
    originExecutionId = originExecutionId,
    costBasisCents = costBasisCents,
    qrToken = qrToken,
    createdAt = createdAt,
    updatedAt = updatedAt,
    measuredAt = measuredAt,
)

fun PlanRevisionEntity.toRow(): PlanRevisionRow = PlanRevisionRow(
    id = id,
    jobId = jobId,
    engineVersion = engineVersion,
    inputDigest = inputDigest,
    snapshotJson = snapshotJson,
    kerfNm = kerfNm,
    trimStartNm = trimStartNm,
    trimEndNm = trimEndNm,
    precision = precision,
    objective = objective,
    solverStatus = solverStatus,
    totalsJson = totalsJson,
    state = state,
    supersededBy = supersededBy,
    createdAt = createdAt,
)

fun PlanRevisionRow.toEntity(): PlanRevisionEntity = PlanRevisionEntity(
    id = id,
    jobId = jobId,
    engineVersion = engineVersion,
    inputDigest = inputDigest,
    snapshotJson = snapshotJson,
    kerfNm = kerfNm,
    trimStartNm = trimStartNm,
    trimEndNm = trimEndNm,
    precision = precision,
    objective = objective,
    solverStatus = solverStatus,
    totalsJson = totalsJson,
    state = state,
    supersededBy = supersededBy,
    createdAt = createdAt,
)

fun PlanBarEntity.toRow(): PlanBarRow = PlanBarRow(
    id = id,
    planRevisionId = planRevisionId,
    sequence = sequence,
    sourceKind = sourceKind,
    sourceId = sourceId,
    lengthNm = lengthNm,
    trimStartNm = trimStartNm,
    trimEndNm = trimEndNm,
    kerfNm = kerfNm,
    remainderNm = remainderNm,
    partsJson = partsJson,
)

fun PlanBarRow.toEntity(): PlanBarEntity = PlanBarEntity(
    id = id,
    planRevisionId = planRevisionId,
    sequence = sequence,
    sourceKind = sourceKind,
    sourceId = sourceId,
    lengthNm = lengthNm,
    trimStartNm = trimStartNm,
    trimEndNm = trimEndNm,
    kerfNm = kerfNm,
    remainderNm = remainderNm,
    partsJson = partsJson,
)

fun CutExecutionEntity.toRow(): CutExecutionRow = CutExecutionRow(
    id = id,
    planRevisionId = planRevisionId,
    jobId = jobId,
    status = status,
    startedAt = startedAt,
    finishedAt = finishedAt,
    operatorNote = operatorNote,
    completionKey = completionKey,
)

fun CutExecutionRow.toEntity(): CutExecutionEntity = CutExecutionEntity(
    id = id,
    planRevisionId = planRevisionId,
    jobId = jobId,
    status = status,
    startedAt = startedAt,
    finishedAt = finishedAt,
    operatorNote = operatorNote,
    completionKey = completionKey,
)

fun CutStepExecutionEntity.toRow(): CutStepExecutionRow = CutStepExecutionRow(
    id = id,
    executionId = executionId,
    planBarId = planBarId,
    sequence = sequence,
    partId = partId,
    plannedNm = plannedNm,
    actualNm = actualNm,
    status = status,
    issueNote = issueNote,
    completedAt = completedAt,
)

fun CutStepExecutionRow.toEntity(): CutStepExecutionEntity = CutStepExecutionEntity(
    id = id,
    executionId = executionId,
    planBarId = planBarId,
    sequence = sequence,
    partId = partId,
    plannedNm = plannedNm,
    actualNm = actualNm,
    status = status,
    issueNote = issueNote,
    completedAt = completedAt,
)

fun ExecutionBarOutcomeEntity.toRow(): ExecutionBarOutcomeRow = ExecutionBarOutcomeRow(
    id = id,
    executionId = executionId,
    planBarId = planBarId,
    sourceKind = sourceKind,
    sourceId = sourceId,
    sourceDisposition = sourceDisposition,
    plannedLengthNm = plannedLengthNm,
    actualSourceLengthNm = actualSourceLengthNm,
    actualRemainderNm = actualRemainderNm,
    remainderDisposition = remainderDisposition,
    offcutPieceId = offcutPieceId,
    consumptionMovementId = consumptionMovementId,
    overrideReason = overrideReason,
    varianceAcknowledged = varianceAcknowledged,
    varianceNote = varianceNote,
    createdAt = createdAt,
    updatedAt = updatedAt,
    resolvedAt = resolvedAt,
)

fun ExecutionBarOutcomeRow.toEntity(): ExecutionBarOutcomeEntity = ExecutionBarOutcomeEntity(
    id = id,
    executionId = executionId,
    planBarId = planBarId,
    sourceKind = sourceKind,
    sourceId = sourceId,
    sourceDisposition = sourceDisposition,
    plannedLengthNm = plannedLengthNm,
    actualSourceLengthNm = actualSourceLengthNm,
    actualRemainderNm = actualRemainderNm,
    remainderDisposition = remainderDisposition,
    offcutPieceId = offcutPieceId,
    consumptionMovementId = consumptionMovementId,
    overrideReason = overrideReason,
    varianceAcknowledged = varianceAcknowledged,
    varianceNote = varianceNote,
    createdAt = createdAt,
    updatedAt = updatedAt,
    resolvedAt = resolvedAt,
)

fun StockMovementEntity.toRow(): StockMovementRow = StockMovementRow(
    id = id,
    type = type,
    materialSpecId = materialSpecId,
    batchId = batchId,
    pieceId = pieceId,
    deltaQuantity = deltaQuantity,
    deltaLengthNm = deltaLengthNm,
    jobId = jobId,
    executionId = executionId,
    planRevisionId = planRevisionId,
    reason = reason,
    reversesMovementId = reversesMovementId,
    idempotencyKey = idempotencyKey,
    createdAt = createdAt,
)

fun StockMovementRow.toEntity(): StockMovementEntity = StockMovementEntity(
    id = id,
    type = type,
    materialSpecId = materialSpecId,
    batchId = batchId,
    pieceId = pieceId,
    deltaQuantity = deltaQuantity,
    deltaLengthNm = deltaLengthNm,
    jobId = jobId,
    executionId = executionId,
    planRevisionId = planRevisionId,
    reason = reason,
    reversesMovementId = reversesMovementId,
    idempotencyKey = idempotencyKey,
    createdAt = createdAt,
)

fun StockReservationEntity.toRow(): StockReservationRow = StockReservationRow(
    id = id,
    jobId = jobId,
    executionId = executionId,
    materialSpecId = materialSpecId,
    batchId = batchId,
    pieceId = pieceId,
    quantity = quantity,
    status = status,
    createdAt = createdAt,
    closedAt = closedAt,
    closingMovementId = closingMovementId,
    adoptedByExecutionId = adoptedByExecutionId,
)

fun StockReservationRow.toEntity(): StockReservationEntity = StockReservationEntity(
    id = id,
    jobId = jobId,
    executionId = executionId,
    materialSpecId = materialSpecId,
    batchId = batchId,
    pieceId = pieceId,
    quantity = quantity,
    status = status,
    createdAt = createdAt,
    closedAt = closedAt,
    closingMovementId = closingMovementId,
    adoptedByExecutionId = adoptedByExecutionId,
)
