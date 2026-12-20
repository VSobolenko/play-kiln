package com.gexetr.barstock.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.model.RemainderDisposition
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.SourceDisposition
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.records.CutExecutionRecord
import com.gexetr.barstock.domain.records.CutStepExecutionRecord
import com.gexetr.barstock.domain.records.ExecutionBarOutcomeRecord
import com.gexetr.barstock.domain.records.InventoryBatchRecord
import com.gexetr.barstock.domain.records.JobRecord
import com.gexetr.barstock.domain.records.MaterialSpecRecord
import com.gexetr.barstock.domain.records.PartRecord
import com.gexetr.barstock.domain.records.PlanBarRecord
import com.gexetr.barstock.domain.records.PlanRevisionRecord
import com.gexetr.barstock.domain.records.StockMovementRecord
import com.gexetr.barstock.domain.records.StockOptionRecord
import com.gexetr.barstock.domain.records.StockPieceRecord
import com.gexetr.barstock.domain.records.StockReservationRecord
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind

/*
 * The Room schema, in one file, with annex A §A.6's field names verbatim.
 *
 * Everything here is a **value**: ids are UUID strings generated locally, timestamps are UTC epoch
 * milliseconds, every length is an exact `Long` of nanometres and every amount is `Long` cents. There
 * is no `Float`/`Double` column, because a fractional length in the database is the defect
 * `.cursor/rules/verification-discipline.mdc` describes: it survives every gate and fails at the saw.
 */

@Entity(tableName = "job")
data class JobEntity(
    @PrimaryKey override val id: String,
    override val title: String,
    override val reference: String? = null,
    override val customerRef: String? = null,
    override val notes: String? = null,
    override val status: JobStatus,
    override val activePlanRevisionId: String? = null,
    override val createdAt: Long,
    override val updatedAt: Long,
    override val archivedAt: Long? = null,
) : JobRecord

@Entity(
    tableName = "part",
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("jobId"), Index(value = ["jobId", "sortOrder"])],
)
data class PartEntity(
    @PrimaryKey override val id: String,
    override val jobId: String,
    override val materialSpecId: String,
    override val label: String,
    override val requestedNm: Long,
    override val quantity: Int,
    override val priority: Int? = null,
    override val note: String? = null,
    override val sortOrder: Int,
) : PartRecord

@Entity(tableName = "material_spec", indices = [Index(value = ["displayName"], unique = true)])
data class MaterialSpecEntity(
    @PrimaryKey override val id: String,
    override val displayName: String,
    override val family: String,
    override val profileType: String,
    override val profileDescription: String,
    override val grade: String? = null,
    override val size: String? = null,
    override val wallThickness: String? = null,
    override val finish: String? = null,
    override val archived: Boolean = false,
    override val createdAt: Long,
) : MaterialSpecRecord

@Entity(tableName = "stock_option", indices = [Index("materialSpecId")])
data class StockOptionEntity(
    @PrimaryKey override val id: String,
    override val materialSpecId: String,
    override val lengthNm: Long,
    override val unitPriceCents: Long? = null,
    override val bundleQuantity: Int? = null,
    override val supplierRef: String? = null,
    override val active: Boolean = true,
) : StockOptionRecord

@Entity(tableName = "inventory_batch", indices = [Index("materialSpecId")])
data class InventoryBatchEntity(
    @PrimaryKey override val id: String,
    override val materialSpecId: String,
    override val lengthNm: Long,
    override val quantityOnHand: Int,
    override val location: String? = null,
    override val unitCostCents: Long? = null,
    override val supplierRef: String? = null,
    override val lotRef: String? = null,
    override val receivedAt: Long,
    override val archived: Boolean = false,
) : InventoryBatchRecord

@Entity(
    tableName = "stock_piece",
    indices = [
        Index("materialSpecId"),
        Index("status"),
        Index(value = ["qrToken"], unique = true),
    ],
)
data class StockPieceEntity(
    @PrimaryKey override val id: String,
    override val materialSpecId: String,
    override val lengthNm: Long,
    override val status: StockPieceStatus,
    /** Required: a piece is a thing someone has to be able to walk to (annex A §A.6). */
    override val location: String,
    override val originJobId: String? = null,
    override val originExecutionId: String? = null,
    override val costBasisCents: Long? = null,
    override val qrToken: String,
    override val createdAt: Long,
    override val updatedAt: Long,
    override val measuredAt: Long? = null,
) : StockPieceRecord

@Entity(
    tableName = "plan_revision",
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("jobId"), Index(value = ["jobId", "createdAt"])],
)
data class PlanRevisionEntity(
    @PrimaryKey override val id: String,
    override val jobId: String,
    override val engineVersion: String,
    override val inputDigest: String,
    override val snapshotJson: String,
    override val kerfNm: Long,
    override val trimStartNm: Long,
    override val trimEndNm: Long,
    override val precision: DisplayPrecision,
    override val objective: Objective,
    override val solverStatus: SolverStatus,
    override val totalsJson: String,
    override val state: PlanState,
    override val supersededBy: String? = null,
    override val createdAt: Long,
) : PlanRevisionRecord

/**
 * One bar of a plan — a **prediction only**.
 *
 * It carries no `remainderDisposition`, no measured value and no offcut reference: what physically
 * happened to a bar is an `ExecutionBarOutcome` (annex A §A.6, §A.20; `D26`, `D30`).
 */
@Entity(
    tableName = "plan_bar",
    foreignKeys = [
        ForeignKey(
            entity = PlanRevisionEntity::class,
            parentColumns = ["id"],
            childColumns = ["planRevisionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["planRevisionId", "sequence"], unique = true)],
)
data class PlanBarEntity(
    @PrimaryKey override val id: String,
    override val planRevisionId: String,
    override val sequence: Int,
    override val sourceKind: SourceKind,
    override val sourceId: String? = null,
    override val lengthNm: Long,
    override val trimStartNm: Long,
    override val trimEndNm: Long,
    override val kerfNm: Long,
    override val remainderNm: Long,
    override val partsJson: String,
) : PlanBarRecord

@Entity(
    tableName = "cut_execution",
    indices = [
        Index("planRevisionId"),
        Index("jobId"),
        Index(value = ["completionKey"], unique = true),
    ],
)
data class CutExecutionEntity(
    @PrimaryKey override val id: String,
    override val planRevisionId: String,
    override val jobId: String,
    override val status: ExecutionStatus,
    override val startedAt: Long,
    override val finishedAt: Long? = null,
    override val operatorNote: String? = null,
    /** Created once when the execution starts; the completion transaction is keyed on it. */
    override val completionKey: String,
) : CutExecutionRecord

@Entity(
    tableName = "cut_step_execution",
    foreignKeys = [
        ForeignKey(
            entity = CutExecutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["executionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["executionId", "sequence"], unique = true),
        Index("planBarId"),
    ],
)
data class CutStepExecutionEntity(
    @PrimaryKey override val id: String,
    override val executionId: String,
    override val planBarId: String,
    override val sequence: Int,
    override val partId: String,
    override val plannedNm: Long,
    override val actualNm: Long? = null,
    override val status: CutStepStatus,
    override val issueNote: String? = null,
    override val completedAt: Long? = null,
) : CutStepExecutionRecord

/** What physically happened to one source bar; one row per plan bar per reconciled execution. */
@Entity(
    tableName = "execution_bar_outcome",
    foreignKeys = [
        ForeignKey(
            entity = CutExecutionEntity::class,
            parentColumns = ["id"],
            childColumns = ["executionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["executionId", "planBarId"], unique = true)],
)
data class ExecutionBarOutcomeEntity(
    @PrimaryKey override val id: String,
    override val executionId: String,
    override val planBarId: String,
    override val sourceKind: SourceKind,
    override val sourceId: String? = null,
    override val sourceDisposition: SourceDisposition,
    override val plannedLengthNm: Long,
    override val actualSourceLengthNm: Long? = null,
    override val actualRemainderNm: Long? = null,
    override val remainderDisposition: RemainderDisposition? = null,
    override val offcutPieceId: String? = null,
    override val consumptionMovementId: String? = null,
    override val overrideReason: String? = null,
    override val varianceAcknowledged: Boolean = false,
    override val varianceNote: String? = null,
    override val createdAt: Long,
    override val updatedAt: Long,
    override val resolvedAt: Long? = null,
) : ExecutionBarOutcomeRecord

@Entity(
    tableName = "stock_movement",
    indices = [
        Index(value = ["createdAt"]),
        Index("materialSpecId"),
        Index("batchId"),
        Index("pieceId"),
        Index("jobId"),
        Index(value = ["idempotencyKey"], unique = true),
    ],
)
data class StockMovementEntity(
    @PrimaryKey override val id: String,
    override val type: MovementType,
    override val materialSpecId: String,
    override val batchId: String? = null,
    override val pieceId: String? = null,
    override val deltaQuantity: Int,
    override val deltaLengthNm: Long,
    override val jobId: String? = null,
    override val executionId: String? = null,
    override val planRevisionId: String? = null,
    override val reason: String? = null,
    override val reversesMovementId: String? = null,
    override val idempotencyKey: String? = null,
    override val createdAt: Long,
) : StockMovementRecord

@Entity(
    tableName = "stock_reservation",
    indices = [
        Index("jobId"),
        Index("materialSpecId"),
        Index("status"),
        Index("batchId"),
        Index("pieceId"),
        Index("adoptedByExecutionId"),
    ],
)
data class StockReservationEntity(
    @PrimaryKey override val id: String,
    override val jobId: String,
    override val executionId: String? = null,
    override val materialSpecId: String,
    /** Exactly one of `batchId` / `pieceId` is non-null; a piece reservation is exactly one piece. */
    override val batchId: String? = null,
    override val pieceId: String? = null,
    override val quantity: Int,
    override val status: ReservationStatus,
    override val createdAt: Long,
    override val closedAt: Long? = null,
    override val closingMovementId: String? = null,
    override val adoptedByExecutionId: String? = null,
) : StockReservationRecord

/**
 * One class for every enum column.
 *
 * Stored by `name`, not ordinal: an ordinal silently re-points every row when a constant is inserted
 * in the middle of an enum, and the failure appears as a *different* status rather than as an error.
 */
class StatusConverters {
    @TypeConverter fun jobStatusToString(value: JobStatus): String = value.name
    @TypeConverter fun stringToJobStatus(value: String): JobStatus = JobStatus.valueOf(value)

    @TypeConverter fun planStateToString(value: PlanState): String = value.name
    @TypeConverter fun stringToPlanState(value: String): PlanState = PlanState.valueOf(value)

    @TypeConverter fun cutStepStatusToString(value: CutStepStatus): String = value.name
    @TypeConverter fun stringToCutStepStatus(value: String): CutStepStatus = CutStepStatus.valueOf(value)

    @TypeConverter fun executionStatusToString(value: ExecutionStatus): String = value.name
    @TypeConverter fun stringToExecutionStatus(value: String): ExecutionStatus = ExecutionStatus.valueOf(value)

    @TypeConverter fun pieceStatusToString(value: StockPieceStatus): String = value.name
    @TypeConverter fun stringToPieceStatus(value: String): StockPieceStatus = StockPieceStatus.valueOf(value)

    @TypeConverter fun remainderDispositionToString(value: RemainderDisposition?): String? = value?.name
    @TypeConverter fun stringToRemainderDisposition(value: String?): RemainderDisposition? =
        value?.let(RemainderDisposition::valueOf)

    @TypeConverter fun sourceDispositionToString(value: SourceDisposition): String = value.name
    @TypeConverter fun stringToSourceDisposition(value: String): SourceDisposition = SourceDisposition.valueOf(value)

    @TypeConverter fun reservationStatusToString(value: ReservationStatus): String = value.name
    @TypeConverter fun stringToReservationStatus(value: String): ReservationStatus = ReservationStatus.valueOf(value)

    @TypeConverter fun movementTypeToString(value: MovementType): String = value.name
    @TypeConverter fun stringToMovementType(value: String): MovementType = MovementType.valueOf(value)

    @TypeConverter fun sourceKindToString(value: SourceKind): String = value.name
    @TypeConverter fun stringToSourceKind(value: String): SourceKind = SourceKind.valueOf(value)

    @TypeConverter fun objectiveToString(value: Objective): String = value.name
    @TypeConverter fun stringToObjective(value: String): Objective = Objective.valueOf(value)

    @TypeConverter fun solverStatusToString(value: SolverStatus): String = value.name
    @TypeConverter fun stringToSolverStatus(value: String): SolverStatus = SolverStatus.valueOf(value)

    @TypeConverter fun precisionToString(value: DisplayPrecision): String = value.name
    @TypeConverter fun stringToPrecision(value: String): DisplayPrecision = DisplayPrecision.valueOf(value)

    @TypeConverter fun entitlementToString(value: Entitlement): String = value.name
    @TypeConverter fun stringToEntitlement(value: String): Entitlement = Entitlement.valueOf(value)
}
