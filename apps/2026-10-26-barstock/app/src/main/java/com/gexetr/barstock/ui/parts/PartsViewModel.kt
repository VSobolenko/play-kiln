package com.gexetr.barstock.ui.parts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.gexetr.barstock.domain.records.MaterialSpecRecord
import com.gexetr.barstock.domain.records.PartRecord
import com.gexetr.barstock.domain.repo.JobRefusal
import com.gexetr.barstock.domain.repo.PartWriteResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.backup.CsvImportResult
import com.gexetr.barstock.domain.backup.CsvRefusalReason
import com.gexetr.barstock.domain.backup.CsvTransfer
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.ProFeature
import com.gexetr.barstock.domain.planning.PlanInput
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.common.NoteKind
import com.gexetr.barstock.ui.common.UiNote
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the parts editor refused, as a key the screen resolves into the shop's language. */
enum class PartIssue { LABEL, MATERIAL, LENGTH, QUANTITY }

/** One row of the parts list, with its material's display name resolved once. */
data class PartRowUi(
    val part: PartRecord,
    val materialName: String,
    val isFirst: Boolean,
    val isLast: Boolean,
)

/** The bulk-paste outcome, kept as numbers so the screen can build its own sentence. */
data class ImportReport(val imported: Int, val skipped: Int, val skippedLines: List<Int>)

/**
 * A CSV file that never reached the preview at all.
 *
 * These are the refusals the spec puts *before* parsing (`job_error_csv_encoding`): a file the picker
 * handed back unreadable, or bytes that are not UTF-8 and would arrive as mojibake. They are a closed
 * set so the screen translates each one and no failure is reported as a raw exception.
 */
enum class PartImportProblem {
    /** The content resolver stream could not be read. */
    FILE_UNREADABLE,

    /** The bytes are not valid UTF-8. */
    NOT_UTF8,

    /** The transaction threw, so the whole import was rolled back and nothing was appended. */
    WRITE_FAILED,
}

/** Which bulk action a report is about, so the sentence the user reads names it. */
enum class PartBulkAction { QUANTITY, MATERIAL, DELETE }

/** One pass of a bulk edit: how many rows took the change, and how many were refused. */
data class PartBulkReport(val action: PartBulkAction, val applied: Int, val failed: Int) {
    val total: Int get() = applied + failed
}

/** What the confirmed import wrote, after the preview's rows went through the repository. */
data class PartImportCommit(
    val appended: Int,
    val refused: Int,
    val firstRefusal: PartImportRefusal?,
) {
    val total: Int get() = appended + refused
}

data class PartsUiState(
    val loading: Boolean = true,
    val jobTitle: String = "",
    val rows: List<PartRowUi> = emptyList(),
    val materials: List<MaterialSpecRecord> = emptyList(),
    val unit: LengthUnit = LengthUnit.INCH,
    val precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val note: UiNote? = null,
    val issue: PartIssue? = null,
    val importReport: ImportReport? = null,
    /** The entitlement policy's refusal, shown as the shared paywall (never as a second one). */
    val proRefusal: RefusalReason? = null,
    /** The CSV preview: every row that would be appended and every row that would not. */
    val importPreview: PartImportPreview? = null,
    val importProblem: PartImportProblem? = null,
    val importCommit: PartImportCommit? = null,
    val bulkReport: PartBulkReport? = null,
    /** The parts the operator ticked, by id. */
    val selection: Set<String> = emptySet(),
    /**
     * `true` from the moment selection mode is entered, even with nothing ticked yet.
     *
     * Separate from [selection] because the `Select` action enters an *empty* mode: a mode inferred
     * from a non-empty set could never be entered without guessing which row the operator meant.
     */
    val selectionOpen: Boolean = false,
) {
    val pieces: Int get() = rows.sumOf { it.part.quantity }
    val totalLengthNm: Nm get() = Nm(rows.sumOf { it.part.requestedNm * it.part.quantity.coerceAtLeast(1) })
    val hasMaterials: Boolean get() = materials.isNotEmpty()
    val selectionMode: Boolean get() = selectionOpen
    val selectedCount: Int get() = selection.size
    val allSelected: Boolean get() = rows.isNotEmpty() && selection.size == rows.size
}

/**
 * One row the confirmed import will hand to `JobRepository.addPart`, with its material already
 * resolved to a spec.
 *
 * The material is resolved **here** and never defaulted: a name that matches nothing is a refusal,
 * because a part cut from the wrong stock is the failure `job_error_spec_unresolved` exists to stop.
 */
data class PartImportRow(
    val label: String,
    val materialSpecId: String,
    val materialName: String,
    val lengthNm: Nm,
    val quantity: Int,
)

/** One row the import will not append, with the file's own words kept beside the reason. */
data class PartImportRefusal(
    /** The file's line, 1-based, when the importer refused the record; `null` when this screen did. */
    val line: Int?,
    /** The part's label, when the screen refused a row the importer had accepted. */
    val label: String?,
    val reason: PartImportRefusalReason,
    /** The record as the file wrote it, so the operator can find the line in their spreadsheet. */
    val rawText: String? = null,
    /** The material name a resolution refusal is about. */
    val detail: String? = null,
)

/** Why a CSV row will not be appended: the importer's own reasons, plus the two this screen adds. */
enum class PartImportRefusalReason {
    EMPTY_FILE,
    HEADER_MISMATCH,
    WRONG_COLUMN_COUNT,
    EMPTY_LABEL,
    EMPTY_MATERIAL,
    EMPTY_LENGTH,
    UNPARSEABLE_LENGTH,
    LENGTH_NOT_POSITIVE,
    LENGTH_EXCEEDS_MAX,
    /** A length the repository refused at write time; the preview cannot produce this one. */
    LENGTH_OUT_OF_RANGE,
    INVALID_QUANTITY,
    QUANTITY_OUT_OF_RANGE,

    /** The material's display name matches no usable spec, so no spec is guessed. */
    MATERIAL_UNKNOWN,

    /** The name matches more than one spec; the row is refused rather than picking one. */
    MATERIAL_AMBIGUOUS,

    /** The repository refused the write at commit time. */
    SAVE_REFUSED,
}

/**
 * Where the job stands against the two limits the spec fixes (annex A §A.3): 500 part rows and
 * 2 000 instances. Both counts are **projected** — what the list would hold after the import —
 * because a limit that is only checked per row lets the 501st row through.
 */
data class PartImportTotals(
    val rows: Int,
    val instances: Int,
    val rowLimit: Int,
    val instanceLimit: Int,
) {
    val rowsExceeded: Boolean get() = rows > rowLimit
    val instancesExceeded: Boolean get() = instances > instanceLimit
    val blocked: Boolean get() = rowsExceeded || instancesExceeded
}

/** Everything the preview shows, computed before a single row is written. */
data class PartImportPreview(
    val rows: List<PartImportRow>,
    val refusals: List<PartImportRefusal>,
    /** Labels already on this job or repeated in the file — a warning, never a merge. */
    val duplicateLabels: List<String>,
    /** How many rows repeat an earlier row's label, material, length and quantity. */
    val duplicateRows: Int,
    val totals: PartImportTotals,
    val hasHeader: Boolean,
    /** The header's own cells after the fourth: named here, never read by the importer. */
    val ignoredColumns: List<String>,
) {
    /** `false` blocks the confirm button: nothing appendable, or a limit would be broken. */
    val appendable: Boolean get() = rows.isNotEmpty() && !totals.blocked
}

class PartsViewModel(
    private val container: AppContainer,
    private val jobId: String,
) : ViewModel() {

    private val note = MutableStateFlow<UiNote?>(null)
    private val issue = MutableStateFlow<PartIssue?>(null)
    private val importReport = MutableStateFlow<ImportReport?>(null)
    private val proRefusal = MutableStateFlow<RefusalReason?>(null)
    private val importPreview = MutableStateFlow<PartImportPreview?>(null)
    private val importProblem = MutableStateFlow<PartImportProblem?>(null)
    private val importCommit = MutableStateFlow<PartImportCommit?>(null)
    private val bulkReport = MutableStateFlow<PartBulkReport?>(null)
    private val selection = MutableStateFlow<Set<String>>(emptySet())
    private val selecting = MutableStateFlow(false)

    private val content = combine(
        container.jobRepository.observeJob(jobId),
        container.inventoryRepository.observeUsableMaterials(),
        container.settingsStore.settings,
    ) { jobWithParts, materials, settings ->
        Triple(jobWithParts, materials, settings)
    }

    private val chrome = combine(
        combine(note, issue, importProblem) { n, i, p -> Triple(n, i, p) },
        combine(proRefusal, importCommit, bulkReport) { pro, commit, bulk -> Triple(pro, commit, bulk) },
    ) { message, panel ->
        ScreenChrome(
            note = message.first,
            issue = message.second,
            importProblem = message.third,
            proRefusal = panel.first,
            importCommit = panel.second,
            bulkReport = panel.third,
        )
    }

    private val importSurface = combine(importPreview, importReport) { preview, report ->
        ImportSurface(preview = preview, report = report)
    }

    private val selectionState = combine(selection, selecting) { ids, modeOpen -> ids to modeOpen }

    val state: StateFlow<PartsUiState> = combine(content, chrome, importSurface, selectionState) { source, ui, imported, picking ->
        val (jobWithParts, materials, settings) = source
        val (selected, modeOpen) = picking
        val names = materials.associate { it.id to it.displayName }
        val parts = jobWithParts?.parts.orEmpty()
        val ids = parts.map { it.id }.toSet()
        PartsUiState(
            loading = false,
            jobTitle = jobWithParts?.job?.title.orEmpty(),
            rows = parts.mapIndexed { index, part ->
                PartRowUi(
                    part = part,
                    materialName = names[part.materialSpecId] ?: part.materialSpecId,
                    isFirst = index == 0,
                    isLast = index == parts.lastIndex,
                )
            },
            materials = materials,
            unit = settings.defaultUnit,
            precision = settings.displayPrecision,
            note = ui.note,
            issue = ui.issue,
            importReport = imported.report,
            proRefusal = ui.proRefusal,
            importPreview = imported.preview,
            importProblem = ui.importProblem,
            importCommit = ui.importCommit,
            bulkReport = ui.bulkReport,
            // A selected id whose row is gone must not linger: a bulk pass would then count a
            // part that is not on the list, and the count in the bar would be a lie.
            selection = selected intersect ids,
            selectionOpen = modeOpen && parts.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PartsUiState())

    fun dismissNote() {
        note.value = null
        issue.value = null
    }

    fun dismissImport() {
        importReport.value = null
    }

    fun dismissProSheet() {
        proRefusal.value = null
    }

    fun dismissImportProblem() {
        importProblem.value = null
    }

    fun dismissImportCommit() {
        importCommit.value = null
    }

    fun dismissBulkReport() {
        bulkReport.value = null
    }

    /** Adds a part, or updates it when [existingId] names one. */
    fun save(existingId: String?, draft: PartDraft, onSaved: () -> Unit) {
        issue.value = null
        val materialId = draft.materialSpecId
        if (materialId == null) {
            issue.value = PartIssue.MATERIAL
            return
        }
        if (draft.label.isBlank()) {
            issue.value = PartIssue.LABEL
            return
        }
        val state = state.value
        val length = LengthParser.parseOrNull(draft.lengthRaw, state.unit)
        if (length == null) {
            issue.value = PartIssue.LENGTH
            return
        }
        val quantity = draft.quantityRaw.trim().toIntOrNull()
        if (quantity == null || quantity < 1 || quantity > 999) {
            issue.value = PartIssue.QUANTITY
            return
        }
        viewModelScope.launch {
            val result = if (existingId == null) {
                container.jobRepository.addPart(
                    jobId = jobId,
                    materialSpecId = materialId,
                    label = draft.label,
                    requestedNm = length,
                    quantity = quantity,
                    priority = if (draft.cutFirst) 1 else null,
                    note = draft.note,
                )
            } else {
                container.jobRepository.updatePart(
                    partId = existingId,
                    materialSpecId = materialId,
                    label = draft.label,
                    requestedNm = length,
                    quantity = quantity,
                    priority = if (draft.cutFirst) 1 else null,
                    note = draft.note,
                )
            }
            when (result) {
                is PartWriteResult.Saved -> {
                    note.value = UiNote(if (existingId == null) NoteKind.RECORD_ADDED else NoteKind.RECORD_UPDATED)
                    onSaved()
                }
                is PartWriteResult.Refused -> {
                    issue.value = when (val refusal = result.refusal) {
                        is JobRefusal.PartLabelRequired -> PartIssue.LABEL
                        is JobRefusal.MaterialMissing -> PartIssue.MATERIAL
                        is JobRefusal.InvalidLength -> PartIssue.LENGTH
                        is JobRefusal.InvalidQuantity -> PartIssue.QUANTITY
                        else -> null
                    }
                    if (issue.value == null) note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                }
            }
        }
    }

    fun delete(partId: String) {
        viewModelScope.launch {
            val removed = container.jobRepository.deletePart(partId)
            if (removed) selection.value = selection.value - partId
            note.value = if (removed) {
                UiNote(NoteKind.RECORD_REMOVED)
            } else {
                UiNote(NoteKind.SAVE_FAILED, isError = true)
            }
        }
    }

    /** Moves one row one place; the repository refuses anything but the job's full id list. */
    fun move(partId: String, up: Boolean) {
        val rows = state.value.rows
        val index = rows.indexOfFirst { it.part.id == partId }
        if (index < 0) return
        val target = if (up) index - 1 else index + 1
        if (target !in rows.indices) return
        val ids = rows.map { it.part.id }.toMutableList()
        val moved = ids.removeAt(index)
        ids.add(target, moved)
        viewModelScope.launch {
            if (container.jobRepository.reorderParts(jobId, ids) is com.gexetr.barstock.domain.repo.JobWriteResult.Saved) {
                note.value = UiNote(NoteKind.RECORD_UPDATED)
            } else {
                note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
            }
        }
    }

    /**
     * The bulk paste path (annex B §B.6). One part per line as `label, length, quantity` or
     * tab-separated from a spreadsheet; a rejected line is reported by its number and never
     * silently dropped, and the rest of the lines still land.
     */
    fun importRows(text: String) {
        val state = state.value
        val material = state.materials.firstOrNull()
        if (material == null) {
            issue.value = PartIssue.MATERIAL
            return
        }
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return
        viewModelScope.launch {
            var imported = 0
            val skipped = mutableListOf<Int>()
            lines.forEachIndexed { index, line ->
                val cells = line.split('\t', ';', ',').map { it.trim() }
                if (cells.size < 2) {
                    skipped += index + 1
                    return@forEachIndexed
                }
                val label = cells[0]
                val length = LengthParser.parseOrNull(cells[1], state.unit)
                val quantity = cells.getOrNull(2)?.toIntOrNull() ?: 1
                if (label.isBlank() || length == null || quantity < 1 || quantity > 999) {
                    skipped += index + 1
                    return@forEachIndexed
                }
                val result = container.jobRepository.addPart(
                    jobId = jobId,
                    materialSpecId = material.id,
                    label = label,
                    requestedNm = length,
                    quantity = quantity,
                )
                if (result is PartWriteResult.Saved) imported++ else skipped += index + 1
            }
            importReport.value = ImportReport(imported, skipped.size, skipped)
        }
    }

    /**
     * The CSV import is a Pro tool (annex A §A.10, `CSV_TRANSFER`), and the gate fires here — at the
     * action, before the picker opens — so a free tier never sees a sheet it cannot use
     * (`DEC-bill-11`: the gate fires on production, never on reading).
     */
    fun requestCsvImport(onProceed: () -> Unit) {
        viewModelScope.launch {
            val decision = ProPolicy.decide(
                container.entitlements.snapshot(container.jobRepository.countActiveJobs()),
                ProFeature.CSV_TRANSFER,
            )
            if (decision is ProDecision.Refused) {
                proRefusal.value = decision.reason
                container.proPurchase.open()
            } else {
                onProceed()
            }
        }
    }

    /**
     * Turns the picked file into a preview and writes nothing.
     *
     * The bytes are decoded strictly, because a non-UTF-8 file read leniently is a list of corrupted
     * labels (`job_error_csv_encoding`), and `CsvTransfer.importParts` is the only parser: every
     * accepted row and every refusal below is its verdict, not a second reading of the file.
     */
    fun onCsvFile(bytes: ByteArray?) {
        importProblem.value = null
        importCommit.value = null
        if (bytes == null) {
            importPreview.value = null
            importProblem.value = PartImportProblem.FILE_UNREADABLE
            return
        }
        val text = decodeCsvUtf8(bytes)
        if (text == null) {
            importPreview.value = null
            importProblem.value = PartImportProblem.NOT_UTF8
            return
        }
        val state = state.value
        val result = CsvTransfer.importParts(text, state.unit)
        importPreview.value = buildPartImportPreview(
            result = result,
            text = text,
            materials = state.materials,
            existingLabels = state.rows.map { it.part.label },
            existingRows = state.rows.size,
            existingInstances = state.pieces,
        )
    }

    fun dismissCsvPreview() {
        importPreview.value = null
    }

    /**
     * Appends the previewed rows in file order, in **one transaction** (FR-JOB-010): a failure in
     * the middle leaves the list as it was, never half-imported.
     *
     * `addPart` validates each row again, and its refusal is counted and reported — a guard that
     * swallowed it would import a part the repository does not hold.
     */
    fun commitCsvImport() {
        val preview = importPreview.value ?: return
        if (!preview.appendable) return
        viewModelScope.launch {
            var appended = 0
            var refused = 0
            var first: PartImportRefusal? = null
            try {
                container.database.withTransaction {
                    preview.rows.forEach { row ->
                        when (
                            val result = container.jobRepository.addPart(
                                jobId = jobId,
                                materialSpecId = row.materialSpecId,
                                label = row.label,
                                requestedNm = row.lengthNm,
                                quantity = row.quantity,
                            )
                        ) {
                            is PartWriteResult.Saved -> appended++
                            is PartWriteResult.Refused -> {
                                refused++
                                if (first == null) {
                                    first = PartImportRefusal(
                                        line = null,
                                        label = row.label,
                                        reason = result.refusal.toPartImportReason(),
                                    )
                                }
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The transaction rolled back, so nothing was written whatever the counter says.
                importPreview.value = null
                importProblem.value = PartImportProblem.WRITE_FAILED
                return@launch
            }
            importPreview.value = null
            importCommit.value = PartImportCommit(appended, refused, first)
            if (appended > 0) clearSelection()
        }
    }

    // --- selection -------------------------------------------------------------------------------

    fun enterSelection(partId: String) {
        selecting.value = true
        selection.value = selection.value + partId
    }

    /** Enters selection mode with nothing ticked, for the `Select` action in the top bar. */
    fun startSelection() {
        if (state.value.rows.isEmpty()) return
        selecting.value = true
    }

    fun toggleSelection(partId: String) {
        selection.value = if (partId in selection.value) selection.value - partId else selection.value + partId
    }

    fun selectAll() {
        selection.value = state.value.rows.map { it.part.id }.toSet()
    }

    fun clearSelection() {
        selecting.value = false
        selection.value = emptySet()
    }

    // --- bulk edit -------------------------------------------------------------------------------

    /**
     * Sets one quantity on every selected part, keeping each row's label, material, length, priority
     * and note. One pass, and a refusal is counted instead of stopping the pass
     * (`FR-JOB-004`: a partial failure is reported, never hidden behind a success).
     */
    fun bulkQuantity(quantity: Int) {
        if (quantity < PlanInput.MIN_QUANTITY || quantity > PlanInput.MAX_QUANTITY) {
            issue.value = PartIssue.QUANTITY
            return
        }
        val snapshot = state.value
        val targets = snapshot.rows.filter { it.part.id in snapshot.selection }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            var applied = 0
            var failed = 0
            targets.forEach { row ->
                val part = row.part
                val result = container.jobRepository.updatePart(
                    partId = part.id,
                    materialSpecId = part.materialSpecId,
                    label = part.label,
                    requestedNm = Nm(part.requestedNm),
                    quantity = quantity,
                    priority = part.priority,
                    note = part.note,
                )
                if (result is PartWriteResult.Saved) applied++ else failed++
            }
            bulkReport.value = PartBulkReport(PartBulkAction.QUANTITY, applied, failed)
            clearSelection()
        }
    }

    /** Sets one material on every selected part, keeping its length, quantity, priority and note. */
    fun bulkMaterial(materialSpecId: String) {
        val snapshot = state.value
        if (snapshot.materials.none { it.id == materialSpecId }) return
        val targets = snapshot.rows.filter { it.part.id in snapshot.selection }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            var applied = 0
            var failed = 0
            targets.forEach { row ->
                val part = row.part
                val result = container.jobRepository.updatePart(
                    partId = part.id,
                    materialSpecId = materialSpecId,
                    label = part.label,
                    requestedNm = Nm(part.requestedNm),
                    quantity = part.quantity,
                    priority = part.priority,
                    note = part.note,
                )
                if (result is PartWriteResult.Saved) applied++ else failed++
            }
            bulkReport.value = PartBulkReport(PartBulkAction.MATERIAL, applied, failed)
            clearSelection()
        }
    }

    /** Removes every selected part in one pass, counting what was already gone as a failure. */
    fun bulkDelete() {
        val snapshot = state.value
        val targets = snapshot.rows.filter { it.part.id in snapshot.selection }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            var applied = 0
            var failed = 0
            targets.forEach { row ->
                if (container.jobRepository.deletePart(row.part.id)) applied++ else failed++
            }
            bulkReport.value = PartBulkReport(PartBulkAction.DELETE, applied, failed)
            clearSelection()
        }
    }
}

private data class ScreenChrome(
    val note: UiNote?,
    val issue: PartIssue?,
    val importProblem: PartImportProblem?,
    val proRefusal: RefusalReason?,
    val importCommit: PartImportCommit?,
    val bulkReport: PartBulkReport?,
)

private data class ImportSurface(
    val preview: PartImportPreview?,
    val report: ImportReport?,
)

// --- the import's pure core, testable without Android --------------------------------------------

/**
 * Decodes CSV bytes as **strict** UTF-8 and drops a leading byte-order mark.
 *
 * `null` means the bytes are not UTF-8. Reading them leniently would replace every non-ASCII
 * character with `?` and import a list whose labels are no longer the shop's labels, which is the
 * mojibake `job_error_csv_encoding` refuses outright.
 */
internal fun decodeCsvUtf8(bytes: ByteArray): String? {
    val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
    val text = try {
        decoder.decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        return null
    }
    return text.removePrefix("\uFEFF")
}

/** One physical line of [text] (1-based), with the CRLF tail removed; `null` past the end. */
internal fun lineTextAt(text: String, line: Int): String? {
    if (line < 1) return null
    // A text ending with a newline yields one extra, empty sequence from `lineSequence()`: the tail
    // after the last terminator. It is not a line the file has, and a refusal attributed to it would
    // quote nothing, so it is answered as absent. A genuinely blank line inside the file is still
    // returned as "".
    val lines = text.split('\n')
    val count = if (text.endsWith('\n')) lines.size - 1 else lines.size
    if (line > count) return null
    return lines[line - 1].trimEnd('\r')
}

/** Whether the file opens with a header, and the trailing header cells the importer will not read. */
internal data class CsvHeaderInfo(val present: Boolean, val ignoredColumns: List<String>)

/**
 * The header's own trailing cells, for the preview only.
 *
 * `CsvTransfer` decides whether the first record is a header by testing its fourth cell for an
 * integer (its `looksLikeData`), and it reads four columns. This mirrors that one test in order to
 * *name* the cells the importer will not read; it decides nothing about the import — the preview's
 * rows and refusals come from `importParts` either way. Splitting the header on commas is enough
 * here because a quoted comma in a header cell can only misname an ignored column, never change a
 * row that is written or refused.
 */
internal fun csvHeaderInfo(text: String): CsvHeaderInfo {
    val first = lineTextAt(text, 1) ?: return CsvHeaderInfo(false, emptyList())
    val cells = first.split(',')
    val present = cells.size < CsvTransfer.PART_COLUMN_COUNT || cells[3].trim().toIntOrNull() == null
    if (!present) return CsvHeaderInfo(false, emptyList())
    val ignored = cells.drop(CsvTransfer.PART_COLUMN_COUNT)
        .map { it.trim().trim('"').trim() }
        .filter { it.isNotEmpty() }
    return CsvHeaderInfo(true, ignored)
}

/**
 * Builds the preview: the importer's accepted rows with their materials resolved by name, the
 * importer's refusals with the file's own text beside them, the duplicate-label warning, and the
 * projected row and instance counts.
 *
 * Nothing here writes, and nothing guesses: an unresolved material is a refusal, so the confirm
 * button cannot append a part whose spec is unknown (`job_error_spec_unresolved`).
 */
internal fun buildPartImportPreview(
    result: CsvImportResult,
    text: String,
    materials: List<MaterialSpecRecord>,
    existingLabels: List<String>,
    existingRows: Int,
    existingInstances: Int,
): PartImportPreview {
    val byExactName = materials.associateBy { it.displayName.trim() }
    val byFoldedName = materials.groupBy { it.displayName.trim().lowercase() }

    val refusals = result.refused.map { refusal ->
        PartImportRefusal(
            line = refusal.line,
            label = null,
            reason = refusal.reason.toPartImportReason(),
            rawText = lineTextAt(text, refusal.line),
        )
    }.toMutableList()

    val rows = mutableListOf<PartImportRow>()
    result.accepted.forEach { part ->
        val name = part.material.trim()
        val matches = byFoldedName[name.lowercase()].orEmpty()
        val resolved = byExactName[name] ?: matches.singleOrNull()
        if (resolved == null) {
            refusals += PartImportRefusal(
                line = null,
                label = part.label,
                reason = if (matches.size > 1) {
                    PartImportRefusalReason.MATERIAL_AMBIGUOUS
                } else {
                    PartImportRefusalReason.MATERIAL_UNKNOWN
                },
                detail = name,
            )
        } else {
            rows += PartImportRow(
                label = part.label,
                materialSpecId = resolved.id,
                materialName = resolved.displayName,
                lengthNm = part.lengthNm,
                quantity = part.quantity,
            )
        }
    }

    val labelsInFile = rows.map { it.label }
    val labelsOnJob = existingLabels.toSet()
    val duplicateLabels = labelsInFile.distinct().filter { label ->
        labelsInFile.count { it == label } > 1 || label in labelsOnJob
    }

    val keys = rows.map { row ->
        listOf(row.label, row.materialSpecId, row.lengthNm.raw.toString(), row.quantity.toString())
    }

    val header = csvHeaderInfo(text)

    return PartImportPreview(
        rows = rows,
        refusals = refusals,
        duplicateLabels = duplicateLabels,
        duplicateRows = keys.size - keys.distinct().size,
        totals = PartImportTotals(
            rows = existingRows + rows.size,
            instances = existingInstances + rows.sumOf { it.quantity },
            rowLimit = PlanInput.MAX_PART_ROWS,
            instanceLimit = PlanInput.MAX_PART_INSTANCES,
        ),
        hasHeader = header.present,
        ignoredColumns = header.ignoredColumns,
    )
}

/** The importer's closed set, mapped one to one: a new reason there is a compile error here. */
internal fun CsvRefusalReason.toPartImportReason(): PartImportRefusalReason = when (this) {
    CsvRefusalReason.EMPTY_FILE -> PartImportRefusalReason.EMPTY_FILE
    CsvRefusalReason.HEADER_MISMATCH -> PartImportRefusalReason.HEADER_MISMATCH
    CsvRefusalReason.WRONG_COLUMN_COUNT -> PartImportRefusalReason.WRONG_COLUMN_COUNT
    CsvRefusalReason.EMPTY_LABEL -> PartImportRefusalReason.EMPTY_LABEL
    CsvRefusalReason.EMPTY_MATERIAL -> PartImportRefusalReason.EMPTY_MATERIAL
    CsvRefusalReason.EMPTY_LENGTH -> PartImportRefusalReason.EMPTY_LENGTH
    CsvRefusalReason.UNPARSEABLE_LENGTH -> PartImportRefusalReason.UNPARSEABLE_LENGTH
    CsvRefusalReason.LENGTH_NOT_POSITIVE -> PartImportRefusalReason.LENGTH_NOT_POSITIVE
    CsvRefusalReason.LENGTH_EXCEEDS_MAX -> PartImportRefusalReason.LENGTH_EXCEEDS_MAX
    CsvRefusalReason.INVALID_QUANTITY -> PartImportRefusalReason.INVALID_QUANTITY
    CsvRefusalReason.QUANTITY_OUT_OF_RANGE -> PartImportRefusalReason.QUANTITY_OUT_OF_RANGE
}

/**
 * The repository's closed set, mapped to the sentence the preview already has for that failure.
 *
 * The preview validates every row through `CsvTransfer`, so a refusal here means the job or the spec
 * changed between the preview and the confirm; it is reported, never swallowed.
 */
internal fun JobRefusal.toPartImportReason(): PartImportRefusalReason = when (this) {
    JobRefusal.PartLabelRequired -> PartImportRefusalReason.EMPTY_LABEL
    is JobRefusal.MaterialMissing -> PartImportRefusalReason.MATERIAL_UNKNOWN
    is JobRefusal.InvalidLength -> PartImportRefusalReason.LENGTH_OUT_OF_RANGE
    is JobRefusal.InvalidQuantity -> PartImportRefusalReason.QUANTITY_OUT_OF_RANGE
    is JobRefusal.JobMissing -> PartImportRefusalReason.SAVE_REFUSED
    is JobRefusal.PartMissing -> PartImportRefusalReason.SAVE_REFUSED
    JobRefusal.TitleRequired -> PartImportRefusalReason.SAVE_REFUSED
    is JobRefusal.ReorderMismatch -> PartImportRefusalReason.SAVE_REFUSED
}

/** A part as the editor collected it, before the grammar decides whether it is a length. */
data class PartDraft(
    val label: String,
    val materialSpecId: String?,
    val lengthRaw: String,
    val quantityRaw: String,
    val cutFirst: Boolean,
    val note: String,
)
