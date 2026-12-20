package com.gexetr.barstock.domain.records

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

/*
 * The shape of the records the UI reads, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so a
 * screen cannot name a Room entity. These interfaces are the contract: the entities in
 * `data/db/Entities.kt` implement them, `data/` returns them, and a mapper in `data/` narrows a
 * row to its domain half before `ui/` ever sees it.
 *
 * They are interfaces rather than a second set of data classes on purpose: a parallel model
 * would have to be copied field by field at every boundary and would drift from the schema the
 * first time a column moved. An entity that implements the interface satisfies it by
 * construction, and a screen reads exactly the fields the interface names.
 */

/** The `job` row as a screen reads it. */
interface JobRecord {
    val id: String
    val title: String
    val reference: String?
    val customerRef: String?
    val notes: String?
    val status: JobStatus
    val activePlanRevisionId: String?
    val createdAt: Long
    val updatedAt: Long
    val archivedAt: Long?
}

/** The `part` row as a screen reads it. */
interface PartRecord {
    val id: String
    val jobId: String
    val materialSpecId: String
    val label: String
    val requestedNm: Long
    val quantity: Int
    val priority: Int?
    val note: String?
    val sortOrder: Int
}

/** The `material_spec` row as a screen reads it. */
interface MaterialSpecRecord {
    val id: String
    val displayName: String
    val family: String
    val profileType: String
    val profileDescription: String
    val grade: String?
    val size: String?
    val wallThickness: String?
    val finish: String?
    val archived: Boolean
    val createdAt: Long
}

/** The `stock_option` row as a screen reads it. */
interface StockOptionRecord {
    val id: String
    val materialSpecId: String
    val lengthNm: Long
    val unitPriceCents: Long?
    val bundleQuantity: Int?
    val supplierRef: String?
    val active: Boolean
}

/** The `inventory_batch` row as a screen reads it. */
interface InventoryBatchRecord {
    val id: String
    val materialSpecId: String
    val lengthNm: Long
    val quantityOnHand: Int
    val location: String?
    val unitCostCents: Long?
    val supplierRef: String?
    val lotRef: String?
    val receivedAt: Long
    val archived: Boolean
}

/** The `stock_piece` row as a screen reads it. */
interface StockPieceRecord {
    val id: String
    val materialSpecId: String
    val lengthNm: Long
    val status: StockPieceStatus
    val location: String
    val originJobId: String?
    val originExecutionId: String?
    val costBasisCents: Long?
    val qrToken: String
    val createdAt: Long
    val updatedAt: Long
    val measuredAt: Long?
}

/** The `plan_bar` row as a screen reads it: a prediction, never a physical fact. */
interface PlanBarRecord {
    val id: String
    val planRevisionId: String
    val sequence: Int
    val sourceKind: SourceKind
    val sourceId: String?
    val lengthNm: Long
    val trimStartNm: Long
    val trimEndNm: Long
    val kerfNm: Long
    val remainderNm: Long
    val partsJson: String
}

/** The `cut_execution` row as a screen reads it. */
interface CutExecutionRecord {
    val id: String
    val planRevisionId: String
    val jobId: String
    val status: ExecutionStatus
    val startedAt: Long
    val finishedAt: Long?
    val operatorNote: String?
    val completionKey: String
}

/** The `cut_step_execution` row as a screen reads it. */
interface CutStepExecutionRecord {
    val id: String
    val executionId: String
    val planBarId: String
    val sequence: Int
    val partId: String
    val plannedNm: Long
    val actualNm: Long?
    val status: CutStepStatus
    val issueNote: String?
    val completedAt: Long?
}

/** The `stock_movement` row as a screen reads it. */
interface StockMovementRecord {
    val id: String
    val type: MovementType
    val materialSpecId: String
    val batchId: String?
    val pieceId: String?
    val deltaQuantity: Int
    val deltaLengthNm: Long
    val jobId: String?
    val executionId: String?
    val planRevisionId: String?
    val reason: String?
    val reversesMovementId: String?
    val idempotencyKey: String?
    val createdAt: Long
}

/** The `stock_reservation` row as the ledger reads it. */
interface StockReservationRecord {
    val id: String
    val jobId: String
    val executionId: String?
    val materialSpecId: String
    val batchId: String?
    val pieceId: String?
    val quantity: Int
    val status: ReservationStatus
    val createdAt: Long
    val closedAt: Long?
    val closingMovementId: String?
    val adoptedByExecutionId: String?
}

/** The `execution_bar_outcome` row as a screen reads it: what physically happened to one source bar. */
interface ExecutionBarOutcomeRecord {
    val id: String
    val executionId: String
    val planBarId: String
    val sourceKind: SourceKind
    val sourceId: String?
    val sourceDisposition: SourceDisposition
    val plannedLengthNm: Long
    val actualSourceLengthNm: Long?
    val actualRemainderNm: Long?
    val remainderDisposition: RemainderDisposition?
    val offcutPieceId: String?
    val consumptionMovementId: String?
    val overrideReason: String?
    val varianceAcknowledged: Boolean
    val varianceNote: String?
    val createdAt: Long
    val updatedAt: Long
    val resolvedAt: Long?
}

/**
 * The `plan_revision` row as the UI reads it.
 *
 * [totalsJson] and [snapshotJson] stay strings here because the domain already owns their parsing
 * (`PlanTotals`, `PlanSnapshotSettings`); a second decoded shape would be a second truth.
 */
interface PlanRevisionRecord {
    val id: String
    val jobId: String
    val engineVersion: String
    val inputDigest: String
    val snapshotJson: String
    val kerfNm: Long
    val trimStartNm: Long
    val trimEndNm: Long
    val precision: DisplayPrecision
    val objective: Objective
    val solverStatus: SolverStatus
    val totalsJson: String
    val state: PlanState
    val supersededBy: String?
    val createdAt: Long
}
