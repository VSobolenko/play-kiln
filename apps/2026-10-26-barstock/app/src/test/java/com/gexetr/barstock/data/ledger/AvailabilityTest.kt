package com.gexetr.barstock.data.ledger

import com.gexetr.barstock.data.db.InventoryBatchEntity
import com.gexetr.barstock.data.db.StockMovementEntity
import com.gexetr.barstock.data.db.StockOptionEntity
import com.gexetr.barstock.data.db.StockPieceEntity
import com.gexetr.barstock.data.db.StockReservationEntity
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.ReservationStatus
import com.gexetr.barstock.domain.model.StockPieceStatus
import com.gexetr.barstock.domain.planning.SourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The availability projection, driven as values — which is the whole reason it is a pure object.
 *
 * The invariant under test is the one the ledger exists for: `physical on hand ≥ quantity a job may
 * use ≥ 0`, and a hold by **this** job is available to it while a hold by another job is not. Every
 * case below states a shelf state and the number the plan screen would draw; a regression that
 * counted a reservation as a receipt (or a release as a receipt) fails here rather than at the saw.
 */
class AvailabilityTest {

    @Test
    fun physicalOnHandSumsOnlyThatBatchesMovements() {
        val movements = listOf(
            movement(id = "m1", batchId = "b1", delta = 4, type = MovementType.RECEIPT),
            movement(id = "m2", batchId = "b2", delta = 9, type = MovementType.RECEIPT),
            movement(id = "m3", batchId = "b1", delta = -1, type = MovementType.CONSUMPTION),
        )

        assertEquals(3, Availability.physicalOnHand("b1", movements))
        assertEquals(9, Availability.physicalOnHand("b2", movements))
        assertEquals(0, Availability.physicalOnHand("missing", movements))
    }

    @Test
    fun physicalOnHandIgnoresOffcutMovementsThatNameABatch() {
        // A piece is its own row: an OFFCUT_CREATED row names a piece and carries no batch, so it
        // must never move a batch's count even if a malformed row names one.
        val movements = listOf(
            movement(id = "m1", batchId = "b1", delta = 2, type = MovementType.RECEIPT),
            movement(id = "m2", batchId = "b1", pieceId = "p1", delta = 5, type = MovementType.OFFCUT_CREATED),
        )

        assertEquals(7, Availability.physicalOnHand("b1", movements))
    }

    @Test
    fun activeReservedQuantityCountsOnlyLiveBatchHolds() {
        val reservations = listOf(
            reservation(id = "r1", jobId = "j1", quantity = 2, batchId = "b1"),
            reservation(
                id = "r2",
                jobId = "j2",
                quantity = 5,
                batchId = "b1",
                status = ReservationStatus.CONSUMED,
            ),
            reservation(
                id = "r3",
                jobId = "j3",
                quantity = 3,
                batchId = "b1",
                status = ReservationStatus.RELEASED,
            ),
            // A piece hold is not a quantity of the batch that happened to produce it.
            reservation(id = "r4", jobId = "j4", quantity = 1, pieceId = "p1"),
        )

        assertEquals(2, Availability.activeReservedQuantity("b1", reservations))
    }

    @Test
    fun anotherJobsHoldIsSubtractedWhileThisJobsHoldStaysUsable() {
        val batches = listOf(batch(id = "b1", onHand = 5))
        val reservations = listOf(
            reservation(id = "r1", jobId = "other", quantity = 2, batchId = "b1"),
            reservation(id = "r2", jobId = "mine", quantity = 1, batchId = "b1"),
        )

        val projected = Availability.projectBatches(batches, reservations, jobId = "mine").single()

        assertEquals(5, projected.physicalOnHand)
        assertEquals(2, projected.reservedByOtherJobs)
        assertEquals(1, projected.reservedByThisJob)
        assertEquals(3, projected.quantityAvailable)
        assertTrue(projected.reservedForThisJob)
    }

    @Test
    fun availabilityNeverGoesNegativeWhenTheLedgerDisagreesWithTheHolds() {
        // Five bars physically, six bars held: an integrity defect. The projection reports zero
        // availability rather than a negative number the solver would add up as "more room".
        val batches = listOf(batch(id = "b1", onHand = 5))
        val reservations = listOf(reservation(id = "r1", jobId = "other", quantity = 6, batchId = "b1"))

        val projected = Availability.projectBatches(batches, reservations, jobId = null).single()

        assertEquals(5, projected.physicalOnHand)
        assertEquals(0, projected.quantityAvailable)
    }

    @Test
    fun availabilityNeverExceedsThePhysicalCount() {
        val batches = listOf(batch(id = "b1", onHand = 2))
        val reservations = listOf(
            reservation(
                id = "r1",
                jobId = "other",
                quantity = 4,
                batchId = "b1",
                status = ReservationStatus.RELEASED,
            ),
        )

        assertEquals(2, Availability.projectBatches(batches, reservations, jobId = "mine").single().quantityAvailable)
    }

    @Test
    fun aPieceIsUsableOnlyWhenItIsAvailableOrHeldByThisJob() {
        val pieces = listOf(
            piece(id = "free"),
            piece(id = "mine", status = StockPieceStatus.RESERVED),
            piece(id = "theirs", status = StockPieceStatus.RESERVED),
            piece(id = "cut", status = StockPieceStatus.CONSUMED),
            piece(id = "scrap", status = StockPieceStatus.SCRAPPED),
            piece(id = "stored", status = StockPieceStatus.ARCHIVED),
        )
        val reservations = listOf(
            reservation(id = "r1", jobId = "mine", quantity = 1, pieceId = "mine"),
            reservation(id = "r2", jobId = "other", quantity = 1, pieceId = "theirs"),
        )

        val byId = Availability.projectPieces(pieces, reservations, jobId = "mine").associateBy { it.pieceId }

        assertEquals(1, byId.getValue("free").quantityAvailable)
        assertFalse(byId.getValue("free").reservedForThisJob)
        assertEquals(1, byId.getValue("mine").quantityAvailable)
        assertTrue(byId.getValue("mine").reservedForThisJob)
        assertEquals(0, byId.getValue("theirs").quantityAvailable)
        assertEquals("other", byId.getValue("theirs").heldByJobId)
        assertEquals(0, byId.getValue("cut").quantityAvailable)
        assertEquals(0, byId.getValue("scrap").quantityAvailable)
        assertEquals(0, byId.getValue("stored").quantityAvailable)
    }

    @Test
    fun anAvailablePieceHeldByAnotherJobIsNotOffered() {
        // Status and hold are two different facts: a piece whose status was never advanced out of
        // AVAILABLE but which another job reserved is still not this job's to cut.
        val pieces = listOf(piece(id = "p1"))
        val reservations = listOf(reservation(id = "r1", jobId = "other", quantity = 1, pieceId = "p1"))

        val projected = Availability.projectPieces(pieces, reservations, jobId = "mine").single()

        assertEquals(0, projected.quantityAvailable)
        assertEquals("other", projected.heldByJobId)
    }

    @Test
    fun candidatesOmitWhatThisJobCannotUseAndKeepADeterministicOrder() {
        val batches = listOf(
            batch(id = "b-short", onHand = 1, lengthNm = ft(12)),
            batch(id = "b-long", onHand = 1, lengthNm = ft(24)),
            batch(id = "b-held", onHand = 1, lengthNm = ft(20)),
        )
        val pieces = listOf(piece(id = "p-8ft", lengthNm = ft(8)))
        val reservations = listOf(
            reservation(id = "r1", jobId = "other", quantity = 1, batchId = "b-held"),
            reservation(id = "r2", jobId = "other", quantity = 1, pieceId = "p-held"),
        )
        val options = listOf(
            option(id = "o-active", lengthNm = ft(24), bundle = 5),
            option(id = "o-inactive", lengthNm = ft(24), bundle = 5, active = false),
        )

        val projection = Availability.candidates(batches, pieces, reservations, options, jobId = "mine")

        assertEquals(
            listOf("b-long", "b-short", "p-8ft", "o-active"),
            projection.candidates.map { it.sourceId },
        )
        assertEquals(SourceKind.PURCHASE_OPTION, projection.candidates.last().sourceKind)
        assertEquals(5, projection.candidates.last().quantityAvailable)
        assertNull(projection.candidates.last().costBasisCents)
        assertFalse(projection.isEmpty)
    }

    @Test
    fun aHeldMaterialIsReportedAsBlockedForTheJobThatCannotUseIt() {
        val batches = listOf(batch(id = "b1", onHand = 2, material = "STEEL-40"))
        val reservations = listOf(
            reservation(id = "r1", jobId = "job-a", quantity = 1, batchId = "b1"),
            reservation(id = "r2", jobId = "job-b", quantity = 1, batchId = "b1"),
        )

        val blocked = Availability.blockedMaterials(batches, emptyList(), reservations, jobId = "job-c")

        assertEquals(1, blocked.size)
        assertEquals("STEEL-40", blocked.single().materialSpecId)
        assertEquals(2, blocked.single().reservedQuantity)
        assertEquals(listOf("job-a", "job-b"), blocked.single().holdingJobIds)
    }

    @Test
    fun nothingIsBlockedWhenTheJobHoldsTheWholeShelfItself() {
        val batches = listOf(batch(id = "b1", onHand = 1))
        val reservations = listOf(reservation(id = "r1", jobId = "mine", quantity = 1, batchId = "b1"))

        assertTrue(
            Availability.blockedMaterials(batches, emptyList(), reservations, jobId = "mine").isEmpty(),
        )
        // ...and no job means no "for whom", so no blockage claim either.
        assertTrue(
            Availability.blockedMaterials(batches, emptyList(), reservations, jobId = null).isEmpty(),
        )
    }

    @Test
    fun closingAHoldMapsThePieceToTheFactThatHappened() {
        // Consumed: a bar that was cut is not available again, and a bar already gone stays gone.
        assertEquals(
            StockPieceStatus.CONSUMED,
            pieceStatusWhenHoldClosed(StockPieceStatus.AVAILABLE, consumed = true),
        )
        assertEquals(
            StockPieceStatus.CONSUMED,
            pieceStatusWhenHoldClosed(StockPieceStatus.RESERVED, consumed = true),
        )
        assertEquals(null, pieceStatusWhenHoldClosed(StockPieceStatus.CONSUMED, consumed = true))
        assertEquals(null, pieceStatusWhenHoldClosed(StockPieceStatus.SCRAPPED, consumed = true))
        assertEquals(null, pieceStatusWhenHoldClosed(StockPieceStatus.ARCHIVED, consumed = true))

        // Released: only a held piece goes back on the shelf, and nothing is ever resurrected.
        assertEquals(
            StockPieceStatus.AVAILABLE,
            pieceStatusWhenHoldClosed(StockPieceStatus.RESERVED, consumed = false),
        )
        assertEquals(null, pieceStatusWhenHoldClosed(StockPieceStatus.AVAILABLE, consumed = false))
        assertEquals(null, pieceStatusWhenHoldClosed(StockPieceStatus.CONSUMED, consumed = false))
        assertEquals(null, pieceStatusWhenHoldClosed(StockPieceStatus.SCRAPPED, consumed = false))
        assertEquals(null, pieceStatusWhenHoldClosed(StockPieceStatus.ARCHIVED, consumed = false))
    }

    // --- fixtures ---------------------------------------------------------------------------

    private fun ft(count: Long): Long = Nm.NM_PER_FOOT * count

    private fun batch(
        id: String,
        onHand: Int,
        lengthNm: Long = ft(20),
        material: String = "STEEL-40",
    ): InventoryBatchEntity = InventoryBatchEntity(
        id = id,
        materialSpecId = material,
        lengthNm = lengthNm,
        quantityOnHand = onHand,
        location = "Rack A",
        unitCostCents = 2_500L,
        supplierRef = "SUP-1",
        lotRef = "LOT-1",
        receivedAt = 1L,
    )

    private fun piece(
        id: String,
        lengthNm: Long = ft(8),
        status: StockPieceStatus = StockPieceStatus.AVAILABLE,
        material: String = "STEEL-40",
    ): StockPieceEntity = StockPieceEntity(
        id = id,
        materialSpecId = material,
        lengthNm = lengthNm,
        status = status,
        location = "Bin 3",
        originJobId = "job-0",
        originExecutionId = "exec-0",
        costBasisCents = 900L,
        qrToken = "qr-$id",
        createdAt = 1L,
        updatedAt = 1L,
        measuredAt = 1L,
    )

    private fun reservation(
        id: String,
        jobId: String,
        quantity: Int,
        batchId: String? = null,
        pieceId: String? = null,
        status: ReservationStatus = ReservationStatus.ACTIVE,
    ): StockReservationEntity = StockReservationEntity(
        id = id,
        jobId = jobId,
        executionId = null,
        materialSpecId = "STEEL-40",
        batchId = batchId,
        pieceId = pieceId,
        quantity = quantity,
        status = status,
        createdAt = 1L,
    )

    private fun movement(
        id: String,
        batchId: String?,
        delta: Int,
        type: MovementType,
        pieceId: String? = null,
    ): StockMovementEntity = StockMovementEntity(
        id = id,
        type = type,
        materialSpecId = "STEEL-40",
        batchId = batchId,
        pieceId = pieceId,
        deltaQuantity = delta,
        deltaLengthNm = 0L,
        createdAt = 1L,
    )

    private fun option(
        id: String,
        lengthNm: Long,
        bundle: Int?,
        active: Boolean = true,
    ): StockOptionEntity = StockOptionEntity(
        id = id,
        materialSpecId = "STEEL-40",
        lengthNm = lengthNm,
        unitPriceCents = 4_800L,
        bundleQuantity = bundle,
        supplierRef = "SUP-1",
        active = active,
    )
}
