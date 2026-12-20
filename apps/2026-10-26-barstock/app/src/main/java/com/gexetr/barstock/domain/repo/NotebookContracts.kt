package com.gexetr.barstock.domain.repo

import com.gexetr.barstock.domain.backup.NotebookSnapshot

/*
 * What a notebook export or restore is asked for and what it answers, declared by the domain.
 *
 * `ui/` may depend only on `domain/` (`.cursor/skills/android-architecture/SKILL.md` §1), so the
 * settings screen cannot name a repository's own result type.
 * `data/repo/NotebookRepository.kt` implements the restore and returns these values.
 */

/** What a restore did, or why it did nothing. Four outcomes, and only one of them changed a row. */
sealed interface RestoreResult {

    /**
     * The notebook is now the file's. [counts] is what was written, [replaced] what was there before
     * - both measured inside the same transaction, so the numbers describe the swap itself.
     */
    data class Restored(val counts: NotebookCounts, val replaced: NotebookCounts) : RestoreResult

    /** The file was refused before anything was written. [reason] chooses the copy. */
    data class Refused(val reason: RestoreRefusal) : RestoreResult

    /** The transaction opened and could not commit; Room rolled it back and nothing changed. */
    data object Failed : RestoreResult
}

/** Why a restore was refused, in the same closed-set spirit as the decode result. */
sealed interface RestoreRefusal {

    /** No format marker: not this app's file. */
    data object NotABarstockFile : RestoreRefusal

    /** A format this build does not read; the shop is told to update rather than to "repair" it. */
    data class UnsupportedVersion(val found: Int, val supported: Int) : RestoreRefusal

    /**
     * The candidate does not hold together. [finding] is the first `path`-shaped problem and
     * [findingCount] how many were found, so the screen can name the field without owning prose.
     */
    data class Invalid(val finding: String, val findingCount: Int) : RestoreRefusal
}

/**
 * The notebook operations a screen may ask for, declared by the domain.
 *
 * `ui/` may depend only on `domain/`, so the settings screen names this interface instead of the
 * Room-backed `data/repo/NotebookRepository.kt` that implements it; the container decides which
 * implementation a ViewModel receives.
 */
interface NotebookRepository {

    /** The notebook as a portable snapshot, timestamped with the moment of the export. */
    suspend fun exportSnapshot(): NotebookSnapshot

    /** How much the live notebook holds, for the restore confirmation's "what will be replaced". */
    suspend fun liveCounts(): NotebookCounts

    /** Replace the whole notebook with [snapshot], or change nothing at all. */
    suspend fun restoreSnapshot(snapshot: NotebookSnapshot): RestoreResult
}

/** How many rows each table holds. The dialog and the success message both read this one shape. */
data class NotebookCounts(
    val jobs: Int = 0,
    val parts: Int = 0,
    val materialSpecs: Int = 0,
    val stockOptions: Int = 0,
    val inventoryBatches: Int = 0,
    val stockPieces: Int = 0,
    val planRevisions: Int = 0,
    val planBars: Int = 0,
    val cutExecutions: Int = 0,
    val cutStepExecutions: Int = 0,
    val executionBarOutcomes: Int = 0,
    val stockMovements: Int = 0,
    val stockReservations: Int = 0,
) {

    /** Rows in all thirteen tables - the one number a "nothing to back up" reading needs. */
    val total: Int
        get() = jobs + parts + materialSpecs + stockOptions + inventoryBatches + stockPieces +
            planRevisions + planBars + cutExecutions + cutStepExecutions + executionBarOutcomes +
            stockMovements + stockReservations

    companion object {

        fun of(snapshot: NotebookSnapshot): NotebookCounts = NotebookCounts(
            jobs = snapshot.jobs.size,
            parts = snapshot.parts.size,
            materialSpecs = snapshot.materialSpecs.size,
            stockOptions = snapshot.stockOptions.size,
            inventoryBatches = snapshot.inventoryBatches.size,
            stockPieces = snapshot.stockPieces.size,
            planRevisions = snapshot.planRevisions.size,
            planBars = snapshot.planBars.size,
            cutExecutions = snapshot.cutExecutions.size,
            cutStepExecutions = snapshot.cutStepExecutions.size,
            executionBarOutcomes = snapshot.executionBarOutcomes.size,
            stockMovements = snapshot.stockMovements.size,
            stockReservations = snapshot.stockReservations.size,
        )
    }
}
