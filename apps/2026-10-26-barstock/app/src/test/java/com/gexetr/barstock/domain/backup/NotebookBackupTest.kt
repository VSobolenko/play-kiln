package com.gexetr.barstock.domain.backup

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.SourceDisposition
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The notebook file is the shop's only way to move its records, so these tests assert the three
 * properties a restore depends on: a round trip that loses nothing, a refusal that is *closed* (four
 * outcomes, only one of which may be written), and a payload that cannot carry an entitlement
 * (`DEC-bill-10`).
 *
 * The refusals are driven from real text, not from constructed result objects: a decoder that returns
 * `Malformed` for a file that actually decodes would pass a unit test that never fed it a file.
 */
class NotebookBackupTest {

    private val rawJson = Json { ignoreUnknownKeys = true }

    // --- round trip -----------------------------------------------------------------------------

    @Test
    fun `a notebook survives a round trip through the file`() {
        val snapshot = fullSnapshot()

        val decoded = decodeOk(NotebookBackup.encode(snapshot))

        assertEquals(snapshot, decoded)
    }

    @Test
    fun `every entity table has its own list and none is dropped`() {
        val decoded = decodeOk(NotebookBackup.encode(fullSnapshot()))

        assertEquals(1, decoded.jobs.size)
        assertEquals(1, decoded.parts.size)
        assertEquals(1, decoded.materialSpecs.size)
        assertEquals(1, decoded.stockOptions.size)
        assertEquals(1, decoded.inventoryBatches.size)
        assertEquals(1, decoded.stockPieces.size)
        assertEquals(1, decoded.planRevisions.size)
        assertEquals(1, decoded.planBars.size)
        assertEquals(1, decoded.cutExecutions.size)
        assertEquals(1, decoded.cutStepExecutions.size)
        assertEquals(1, decoded.executionBarOutcomes.size)
        assertEquals(1, decoded.stockMovements.size)
        assertEquals(1, decoded.stockReservations.size)
    }

    @Test
    fun `an empty notebook is a valid file because a new shop is not a damaged one`() {
        val empty = NotebookSnapshot(exportedAtEpochMillis = 1_700_000_000_000L)

        val decoded = decodeOk(NotebookBackup.encode(empty))

        assertEquals(empty, decoded)
    }

    @Test
    fun `the file names its format and schema version so a reader can tell what it is`() {
        val root = rawJson.parseToJsonElement(NotebookBackup.encode(fullSnapshot())).jsonObject

        assertEquals(NotebookBackup.FORMAT_MARKER, root[NotebookBackup.FORMAT_KEY]?.jsonPrimitive?.content)
        assertEquals(
            NotebookBackup.SCHEMA_VERSION.toString(),
            root[NotebookBackup.SCHEMA_VERSION_KEY]?.jsonPrimitive?.content,
        )
    }

    // --- the entitlement is not data ------------------------------------------------------------

    @Test
    fun `the payload carries no entitlement, purchase token, order id or acknowledgement`() {
        val text = NotebookBackup.encode(fullSnapshot()).lowercase()

        listOf(
            "entitlement",
            "purchasetoken",
            "purchase_token",
            "pro_lifetime",
            "acknowledgementpending",
            "orderid",
            "order_id",
        ).forEach { token ->
            assertFalse("the notebook must not carry <$token>", text.contains(token))
        }
    }

    // --- refusals -------------------------------------------------------------------------------

    @Test
    fun `a newer schema version is unsupported rather than damaged`() {
        val newer = NotebookBackup.encode(fullSnapshot().copy(schemaVersion = NotebookBackup.SCHEMA_VERSION + 1))

        val result = NotebookBackup.decodeOrNull(newer)

        assertEquals(
            BackupDecodeResult.UnsupportedVersion(NotebookBackup.SCHEMA_VERSION + 1, NotebookBackup.SCHEMA_VERSION),
            result,
        )
    }

    @Test
    fun `a file with no schema version is malformed at that field`() {
        val withoutVersion = """{"format":"${NotebookBackup.FORMAT_MARKER}","exportedAtEpochMillis":1}"""

        assertEquals(BackupDecodeResult.Malformed("schemaVersion"), NotebookBackup.decodeOrNull(withoutVersion))
    }

    @Test
    fun `a schema version that is not a number is malformed at that field`() {
        val text = """{"format":"${NotebookBackup.FORMAT_MARKER}","schemaVersion":"one","exportedAtEpochMillis":1}"""

        assertEquals(BackupDecodeResult.Malformed("schemaVersion"), NotebookBackup.decodeOrNull(text))
    }

    @Test
    fun `a payload missing a required field is malformed at the payload`() {
        val text = """{"format":"${NotebookBackup.FORMAT_MARKER}","schemaVersion":1}"""

        assertEquals(BackupDecodeResult.Malformed("payload"), NotebookBackup.decodeOrNull(text))
    }

    @Test
    fun `a part whose job is absent is refused before anything is written`() {
        val dangling = fullSnapshot().copy(parts = listOf(partRow(jobId = "no-such-job")))

        val result = NotebookBackup.decodeOrNull(NotebookBackup.encode(dangling))

        assertEquals(BackupDecodeResult.Malformed("part[0].jobId"), result)
    }

    @Test
    fun `a duplicate id is refused because a restore cannot merge two rows into one`() {
        val duplicated = fullSnapshot().copy(
            parts = listOf(partRow(id = "part-1"), partRow(id = "part-1")),
        )

        val result = NotebookBackup.decodeOrNull(NotebookBackup.encode(duplicated))

        assertEquals(BackupDecodeResult.Malformed("part.id=part-1"), result)
    }

    @Test
    fun `a non-positive part length is refused because it cannot be planned or cut`() {
        val zero = fullSnapshot().copy(parts = listOf(partRow(requestedNm = 0L)))

        val result = NotebookBackup.decodeOrNull(NotebookBackup.encode(zero))

        assertEquals(BackupDecodeResult.Malformed("part[0].requestedNm"), result)
    }

    @Test
    fun `something that is not json at all is not a barstock file`() {
        assertEquals(BackupDecodeResult.NotABarstockFile, NotebookBackup.decodeOrNull("hello, this is a note"))
        assertEquals(BackupDecodeResult.NotABarstockFile, NotebookBackup.decodeOrNull("<xml/>"))
        assertEquals(BackupDecodeResult.NotABarstockFile, NotebookBackup.decodeOrNull(""))
    }

    @Test
    fun `someone else's json is not a barstock file`() {
        assertEquals(BackupDecodeResult.NotABarstockFile, NotebookBackup.decodeOrNull("""{"schemaVersion":1}"""))
        assertEquals(
            BackupDecodeResult.NotABarstockFile,
            NotebookBackup.decodeOrNull("""{"format":"other-app","schemaVersion":1,"exportedAtEpochMillis":1}"""),
        )
        assertEquals(BackupDecodeResult.NotABarstockFile, NotebookBackup.decodeOrNull("[]"))
    }

    // --- fixtures -------------------------------------------------------------------------------

    private fun decodeOk(json: String): NotebookSnapshot {
        val result = NotebookBackup.decodeOrNull(json)
        assertTrue("expected Ok but was $result", result is BackupDecodeResult.Ok)
        return (result as BackupDecodeResult.Ok).snapshot
    }

    private fun mm(value: Long): Nm = Nm(value * Nm.NM_PER_MM)

    private fun fullSnapshot(): NotebookSnapshot = NotebookSnapshot(
        exportedAtEpochMillis = 1_700_000_000_000L,
        jobs = listOf(
            JobRow(
                id = "job-1",
                title = "Job 12A",
                reference = "PO-7",
                customerRef = "Henderson",
                status = JobStatus.PLANNED,
                activePlanRevisionId = "rev-1",
                createdAt = 1L,
                updatedAt = 2L,
            ),
        ),
        parts = listOf(partRow()),
        materialSpecs = listOf(
            MaterialSpecRow(
                id = "spec-1",
                displayName = "Steel 40x40",
                family = "steel",
                profileType = "square-tube",
                profileDescription = "40x40x2",
                grade = "S235",
                size = "40",
                wallThickness = "2",
                createdAt = 1L,
            ),
        ),
        stockOptions = listOf(
            StockOptionRow(
                id = "opt-1",
                materialSpecId = "spec-1",
                lengthNm = mm(6000).raw,
                unitPriceCents = 4_500L,
                bundleQuantity = 10,
                supplierRef = "SUP-1",
            ),
        ),
        inventoryBatches = listOf(
            InventoryBatchRow(
                id = "batch-1",
                materialSpecId = "spec-1",
                lengthNm = mm(6000).raw,
                quantityOnHand = 4,
                location = "Rack A",
                unitCostCents = 4_300L,
                lotRef = "LOT-9",
                receivedAt = 1L,
            ),
        ),
        stockPieces = listOf(
            StockPieceRow(
                id = "piece-1",
                materialSpecId = "spec-1",
                lengthNm = mm(1200).raw,
                status = StockPieceStatus.AVAILABLE,
                location = "Rack B",
                costBasisCents = 900L,
                qrToken = "qr-piece-1",
                createdAt = 1L,
                updatedAt = 2L,
            ),
        ),
        planRevisions = listOf(
            PlanRevisionRow(
                id = "rev-1",
                jobId = "job-1",
                engineVersion = "barstock-engine-1.0.0",
                inputDigest = "0123456789abcdef",
                snapshotJson = "{}",
                kerfNm = mm(3).raw,
                trimStartNm = 0L,
                trimEndNm = 0L,
                precision = DisplayPrecision.SIXTEENTH,
                objective = Objective.MINIMIZE_NEW_PURCHASE,
                solverStatus = SolverStatus.BEST_FOUND,
                totalsJson = "{}",
                state = PlanState.CURRENT,
                createdAt = 1L,
            ),
        ),
        planBars = listOf(
            PlanBarRow(
                id = "bar-1",
                planRevisionId = "rev-1",
                sequence = 1,
                sourceKind = SourceKind.BATCH_BAR,
                sourceId = "batch-1",
                lengthNm = mm(6000).raw,
                trimStartNm = 0L,
                trimEndNm = 0L,
                kerfNm = mm(3).raw,
                remainderNm = mm(991).raw,
                partsJson = "[]",
            ),
        ),
        cutExecutions = listOf(
            CutExecutionRow(
                id = "exec-1",
                planRevisionId = "rev-1",
                jobId = "job-1",
                status = ExecutionStatus.IN_PROGRESS,
                startedAt = 1L,
                completionKey = "key-1",
            ),
        ),
        cutStepExecutions = listOf(
            CutStepExecutionRow(
                id = "step-1",
                executionId = "exec-1",
                planBarId = "bar-1",
                sequence = 1,
                partId = "part-1",
                plannedNm = mm(2000).raw,
                status = CutStepStatus.COMPLETED,
                completedAt = 2L,
            ),
        ),
        executionBarOutcomes = listOf(
            ExecutionBarOutcomeRow(
                id = "outcome-1",
                executionId = "exec-1",
                planBarId = "bar-1",
                sourceKind = SourceKind.BATCH_BAR,
                sourceId = "batch-1",
                sourceDisposition = SourceDisposition.CONSUMED,
                plannedLengthNm = mm(6000).raw,
                createdAt = 1L,
                updatedAt = 2L,
            ),
        ),
        stockMovements = listOf(
            StockMovementRow(
                id = "mv-1",
                type = MovementType.RECEIPT,
                materialSpecId = "spec-1",
                batchId = "batch-1",
                deltaQuantity = 4,
                deltaLengthNm = 0L,
                idempotencyKey = "recv-1",
                createdAt = 1L,
            ),
        ),
        stockReservations = listOf(
            StockReservationRow(
                id = "res-1",
                jobId = "job-1",
                materialSpecId = "spec-1",
                batchId = "batch-1",
                quantity = 2,
                status = ReservationStatus.ACTIVE,
                createdAt = 1L,
            ),
        ),
    )

    private fun partRow(
        id: String = "part-1",
        jobId: String = "job-1",
        requestedNm: Long = mm(2000).raw,
    ): PartRow = PartRow(
        id = id,
        jobId = jobId,
        materialSpecId = "spec-1",
        label = "Leg",
        requestedNm = requestedNm,
        quantity = 2,
        note = "cut square",
        sortOrder = 0,
    )
}
