package com.gexetr.barstock.domain.planning

import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.Nm
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * The stored documents of a plan: one bar's `partsJson`, the plan snapshot and the totals.
 *
 * Declared by the domain because they are the domain's own values written to text - a `PlacedPart`
 * list, a `PlanInput` and a `PlanTotals` - and because both layers read them: the repository
 * encodes and decodes them around the database, the plan and report screens decode a stored
 * revision. Keeping them here is what lets `ui/` read a stored bar without naming a row type
 * (`.cursor/skills/android-architecture/SKILL.md` §1).
 */

/**
 * The `partsJson` payload of a `PlanBar`: the part instances in cut order.
 *
 * It is its own small document rather than a serialisation of the domain `PlacedPart`, because the
 * domain types are deliberately not `@Serializable` - annotating them would make the wire format of
 * a stored bar a property of the planner, and a rename in `domain/planning` would then silently
 * change what a printed ticket with a stored `partsJson` can be read back as.
 */
@Serializable
internal data class PlanBarPartDto(
    val partId: String,
    val instanceOrdinal: Int,
    val label: String,
    val lengthNm: Long,
)

/** Encode/decode of one bar's `partsJson`. */
object PlanBarParts {

    fun encode(parts: List<PlacedPart>): String {
        val dto = parts.map {
            PlanBarPartDto(
                partId = it.partId,
                instanceOrdinal = it.instanceOrdinal,
                label = it.label,
                lengthNm = it.lengthNm.raw,
            )
        }
        return PlanSnapshots.json.encodeToString(
            kotlinx.serialization.builtins.ListSerializer(PlanBarPartDto.serializer()),
            dto,
        )
    }

    /**
     * `null` when the stored text is not this document. A malformed bar is refused by the caller
     * rather than turned into an empty step list, because an execution with no steps would be a
     * ticket that claims a cut nobody can tick off.
     */
    fun decodeOrNull(json: String): List<PlacedPart>? = runCatching {
        PlanSnapshots.json
            .decodeFromString(
                kotlinx.serialization.builtins.ListSerializer(PlanBarPartDto.serializer()),
                json,
            )
            .map { PlacedPart(it.partId, it.instanceOrdinal, it.label, Nm(it.lengthNm)) }
    }.getOrNull()
}

/**
 * The plan snapshot document and the totals document.
 *
 * `kotlinx.serialization` with `encodeDefaults = true` and `ignoreUnknownKeys = true`: the first
 * makes a stored snapshot complete (a future reader never has to know which fields were implied),
 * the second lets an older revision be read by a newer app instead of crashing on a field it does
 * not recognise. Unknown **enum** names still fail the decode, which is correct - a status this
 * build does not know is not a status it may guess at.
 */
object PlanSnapshots {

    const val SNAPSHOT_SCHEMA_VERSION: Int = 1

    val json: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = false
    }

    fun encode(input: PlanInput): String =
        json.encodeToString(PlanSnapshotDto.serializer(), PlanSnapshotDto.from(input))

    fun decodeOrNull(text: String): PlanInput? = runCatching {
        json.decodeFromString(PlanSnapshotDto.serializer(), text).toPlanInput()
    }.getOrNull()

    fun encodeTotals(totals: PlanTotals): String =
        json.encodeToString(PlanTotalsDto.serializer(), PlanTotalsDto.from(totals))

    fun decodeTotals(text: String): PlanTotals? = runCatching {
        json.decodeFromString(PlanTotalsDto.serializer(), text).toTotals()
    }.getOrNull()
}

@Serializable
internal data class PlanSnapshotDto(
    val schemaVersion: Int = PlanSnapshots.SNAPSHOT_SCHEMA_VERSION,
    val jobId: String,
    val parts: List<PlanPartDto>,
    val candidates: List<StockCandidateDto>,
    val kerfNm: Long,
    val trimStartNm: Long,
    val trimEndNm: Long,
    val precision: String,
    val objective: String,
    val minReusableNm: Long,
    val inventoryVersion: Long,
    val nodeBudget: Int,
    val timeCeilingMs: Long,
    val progressIntervalMs: Long,
    val engineVersion: String,
    val compatibilityGroups: List<CompatibilityGroupDto> = emptyList(),
) {
    fun toPlanInput(): PlanInput = PlanInput(
        jobId = jobId,
        parts = parts.map { PlanPart(it.partId, it.materialSpecId, it.label, Nm(it.requestedNm), it.quantity) },
        candidates = candidates.map {
            StockCandidate(
                sourceId = it.sourceId,
                sourceKind = SourceKind.valueOf(it.sourceKind),
                materialSpecId = it.materialSpecId,
                lengthNm = Nm(it.lengthNm),
                quantityAvailable = it.quantityAvailable,
                unitPriceCents = it.unitPriceCents,
                costBasisCents = it.costBasisCents,
                location = it.location,
                reservedForThisJob = it.reservedForThisJob,
            )
        },
        kerfNm = Nm(kerfNm),
        trimStartNm = Nm(trimStartNm),
        trimEndNm = Nm(trimEndNm),
        precision = DisplayPrecision.valueOf(precision),
        objective = Objective.valueOf(objective),
        minReusableNm = Nm(minReusableNm),
        compatibilityGroups = compatibilityGroups.map {
            CompatibilityGroup(
                groupId = it.groupId,
                memberMaterialSpecIds = it.memberMaterialSpecIds.toSet(),
                assertedEqualAttributes = it.assertedEqualAttributes,
                note = it.note,
            )
        },
        // Kept empty on write (see `JobRepository.buildPlanInput`), so a decoded snapshot can only
        // reproduce an empty list; an unknown non-empty list would change the digest, which is
        // exactly the disagreement a reader should see rather than have papered over.
        blockedByOtherJobs = emptyList(),
        inventoryVersion = inventoryVersion,
        limits = SolverLimits(
            nodeBudget = nodeBudget,
            timeCeilingMs = timeCeilingMs,
            progressIntervalMs = progressIntervalMs,
        ),
        engineVersion = engineVersion,
    )

    companion object {
        fun from(input: PlanInput): PlanSnapshotDto = PlanSnapshotDto(
            jobId = input.jobId,
            parts = input.parts.map {
                PlanPartDto(it.partId, it.materialSpecId, it.label, it.requestedNm.raw, it.quantity)
            },
            candidates = input.candidates.map {
                StockCandidateDto(
                    sourceId = it.sourceId,
                    sourceKind = it.sourceKind.name,
                    materialSpecId = it.materialSpecId,
                    lengthNm = it.lengthNm.raw,
                    quantityAvailable = it.quantityAvailable,
                    unitPriceCents = it.unitPriceCents,
                    costBasisCents = it.costBasisCents,
                    location = it.location,
                    reservedForThisJob = it.reservedForThisJob,
                )
            },
            kerfNm = input.kerfNm.raw,
            trimStartNm = input.trimStartNm.raw,
            trimEndNm = input.trimEndNm.raw,
            precision = input.precision.name,
            objective = input.objective.name,
            minReusableNm = input.minReusableNm.raw,
            inventoryVersion = input.inventoryVersion,
            nodeBudget = input.limits.nodeBudget,
            timeCeilingMs = input.limits.timeCeilingMs,
            progressIntervalMs = input.limits.progressIntervalMs,
            engineVersion = input.engineVersion,
            compatibilityGroups = input.compatibilityGroups.map {
                CompatibilityGroupDto(
                    groupId = it.groupId,
                    memberMaterialSpecIds = it.memberMaterialSpecIds.sorted(),
                    assertedEqualAttributes = it.assertedEqualAttributes,
                    note = it.note,
                )
            },
        )
    }
}

@Serializable
internal data class PlanPartDto(
    val partId: String,
    val materialSpecId: String,
    val label: String,
    val requestedNm: Long,
    val quantity: Int,
)

@Serializable
internal data class StockCandidateDto(
    val sourceId: String,
    val sourceKind: String,
    val materialSpecId: String,
    val lengthNm: Long,
    val quantityAvailable: Int,
    val unitPriceCents: Long? = null,
    val costBasisCents: Long? = null,
    val location: String? = null,
    val reservedForThisJob: Boolean = false,
)

@Serializable
internal data class CompatibilityGroupDto(
    val groupId: String,
    val memberMaterialSpecIds: List<String>,
    val assertedEqualAttributes: List<String>,
    val note: String? = null,
)

/** `PlanTotals` as stored text. Written from the totals, read back into them for the plan header. */
@Serializable
internal data class PlanTotalsDto(
    val requestedInstances: Int,
    val placedInstances: Int,
    val unplacedInstances: Int,
    val existingBarCount: Int,
    val existingLengthConsumedNm: Long,
    val purchaseBarCount: Int,
    val purchaseLengthNm: Long,
    val purchaseCostCents: Long?,
    val partLengthNm: Long,
    val kerfLossNm: Long,
    val trimLossNm: Long,
    val remainderNm: Long,
    val predictedReusableCount: Int,
    val predictedReusableNm: Long,
    val predictedScrapNm: Long,
    val kerfZero: Boolean,
    val perBar: List<BarTotalDto>,
) {
    fun toTotals(): PlanTotals = PlanTotals(
        requestedInstances = requestedInstances,
        placedInstances = placedInstances,
        unplacedInstances = unplacedInstances,
        existingBarCount = existingBarCount,
        existingLengthConsumedNm = Nm(existingLengthConsumedNm),
        purchaseBarCount = purchaseBarCount,
        purchaseLengthNm = Nm(purchaseLengthNm),
        purchaseCostCents = purchaseCostCents,
        partLengthNm = Nm(partLengthNm),
        kerfLossNm = Nm(kerfLossNm),
        trimLossNm = Nm(trimLossNm),
        remainderNm = Nm(remainderNm),
        predictedReusableCount = predictedReusableCount,
        predictedReusableNm = Nm(predictedReusableNm),
        predictedScrapNm = Nm(predictedScrapNm),
        kerfZero = kerfZero,
        perBar = perBar.map {
            PlanTotals.BarTotal(
                barId = it.barId,
                sourceKind = SourceKind.valueOf(it.sourceKind),
                sourceId = it.sourceId,
                lengthNm = Nm(it.lengthNm),
                trimNm = Nm(it.trimNm),
                kerfNm = Nm(it.kerfNm),
                partNm = Nm(it.partNm),
                remainderNm = Nm(it.remainderNm),
            )
        },
    )

    companion object {
        fun from(totals: PlanTotals): PlanTotalsDto = PlanTotalsDto(
            requestedInstances = totals.requestedInstances,
            placedInstances = totals.placedInstances,
            unplacedInstances = totals.unplacedInstances,
            existingBarCount = totals.existingBarCount,
            existingLengthConsumedNm = totals.existingLengthConsumedNm.raw,
            purchaseBarCount = totals.purchaseBarCount,
            purchaseLengthNm = totals.purchaseLengthNm.raw,
            purchaseCostCents = totals.purchaseCostCents,
            partLengthNm = totals.partLengthNm.raw,
            kerfLossNm = totals.kerfLossNm.raw,
            trimLossNm = totals.trimLossNm.raw,
            remainderNm = totals.remainderNm.raw,
            predictedReusableCount = totals.predictedReusableCount,
            predictedReusableNm = totals.predictedReusableNm.raw,
            predictedScrapNm = totals.predictedScrapNm.raw,
            kerfZero = totals.kerfZero,
            perBar = totals.perBar.map {
                BarTotalDto(
                    // The engine's own positional id (`bar-<sequence>`), not the persisted row id:
                    // it names a bar within this result, and joining on it would be wrong.
                    barId = it.barId,
                    sourceKind = it.sourceKind.name,
                    sourceId = it.sourceId,
                    lengthNm = it.lengthNm.raw,
                    trimNm = it.trimNm.raw,
                    kerfNm = it.kerfNm.raw,
                    partNm = it.partNm.raw,
                    remainderNm = it.remainderNm.raw,
                )
            },
        )
    }
}

@Serializable
internal data class BarTotalDto(
    val barId: String,
    val sourceKind: String,
    val sourceId: String? = null,
    val lengthNm: Long,
    val trimNm: Long,
    val kerfNm: Long,
    val partNm: Long,
    val remainderNm: Long,
)
