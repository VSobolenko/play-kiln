package com.gexetr.barstock.domain.planning

import java.security.MessageDigest

/**
 * The deterministic digest over a [PlanInput] (spec § "A plan revision is versioned and can go
 * stale", DEC-cut-12).
 *
 * It covers every field that can change a cut — parts and quantities, material assignments, the
 * **job-effective candidate set** with its usable quantities, kerf, both trims, precision,
 * objective, `minReusableNm`, compatibility groups, the engine version and the solver limits — and
 * it deliberately excludes anything that cannot: timestamps, durations, progress samples and the
 * global `inventoryVersion`.
 *
 * Excluding the global version is the point of DEC-cut-12. A version bump is evidence about the
 * *shelf*, not about this job: if material this job cannot use was received, its own candidate set
 * is unchanged, the digest is unchanged, and the revision stays `CURRENT`. Blocking on the global
 * counter would teach the operator to dismiss the conflict reflexively — the reflex that lets a
 * real one through.
 *
 * The serialisation is written by hand rather than through a reflection-based encoder so that the
 * field order and the separators are visible here, in one place, and cannot change under a library
 * upgrade without this file changing.
 */
object PlanInputDigest {

    private const val FIELD = "\u001F"
    private const val ROW = "\u001E"

    fun compute(input: PlanInput): String {
        val canonical = buildString {
            appendField("engine", input.engineVersion)
            appendField("objective", input.objective.name)
            appendField("precision", input.precision.name)
            appendField("kerf", input.kerfNm.raw.toString())
            appendField("trimStart", input.trimStartNm.raw.toString())
            appendField("trimEnd", input.trimEndNm.raw.toString())
            appendField("minReusable", input.minReusableNm.raw.toString())
            appendField("nodeBudget", input.limits.nodeBudget.toString())
            appendField("timeCeilingMs", input.limits.timeCeilingMs.toString())
            appendField("progressIntervalMs", input.limits.progressIntervalMs.toString())

            // Parts: sorted by id so the digest does not depend on the order a query returned them.
            input.parts
                .sortedWith(compareBy({ it.partId }, { it.materialSpecId }))
                .forEach { part ->
                    appendRow(
                        "part",
                        part.partId,
                        part.materialSpecId,
                        part.requestedNm.raw.toString(),
                        part.quantity.toString(),
                    )
                }

            // The job-effective candidate set: ids, kinds and usable quantities, in a fixed order.
            input.candidates
                .sortedWith(
                    compareBy(
                        { it.sourceKind.ordinal },
                        { -it.lengthNm.raw },
                        { it.sourceId },
                    ),
                )
                .forEach { candidate ->
                    appendRow(
                        "candidate",
                        candidate.sourceId,
                        candidate.sourceKind.name,
                        candidate.materialSpecId,
                        candidate.lengthNm.raw.toString(),
                        candidate.quantityAvailable.toString(),
                        candidate.unitPriceCents?.toString() ?: "-",
                        candidate.costBasisCents?.toString() ?: "-",
                    )
                }

            input.compatibilityGroups
                .sortedBy { it.groupId }
                .forEach { group ->
                    appendRow(
                        "group",
                        group.groupId,
                        group.memberMaterialSpecIds.sorted().joinToString(","),
                        group.assertedEqualAttributes.joinToString(","),
                    )
                }

            input.blockedByOtherJobs
                .sortedWith(compareBy({ it.materialSpecId }, { it.note }))
                .forEach { blockage ->
                    appendRow("blocked", blockage.materialSpecId, blockage.note)
                }
        }
        return sha256(canonical)
    }

    private fun StringBuilder.appendField(name: String, value: String) {
        append(name).append('=').append(value).append(FIELD)
    }

    private fun StringBuilder.appendRow(vararg cells: String) {
        cells.forEach { append(it).append(FIELD) }
        append(ROW)
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
