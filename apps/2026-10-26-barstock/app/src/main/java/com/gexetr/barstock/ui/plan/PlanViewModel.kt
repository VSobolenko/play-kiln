package com.gexetr.barstock.ui.plan

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.records.PlanBarRecord
import com.gexetr.barstock.domain.repo.CurrentPlan
import com.gexetr.barstock.domain.planning.PlanBarParts
import com.gexetr.barstock.domain.repo.PlanInputBuild
import com.gexetr.barstock.domain.planning.PlanSnapshots
import com.gexetr.barstock.domain.repo.SaveRevisionResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.ui.common.ShareIntents
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.model.ProFeature
import com.gexetr.barstock.domain.planning.CostComparability
import com.gexetr.barstock.domain.planning.KerfModel
import com.gexetr.barstock.domain.planning.Optimizer
import com.gexetr.barstock.domain.planning.PlanFailure
import com.gexetr.barstock.domain.planning.PlanInput
import com.gexetr.barstock.domain.planning.PlanResult
import com.gexetr.barstock.domain.planning.PlanTotals
import com.gexetr.barstock.domain.planning.PlacedPart
import com.gexetr.barstock.domain.planning.PlannedBar
import com.gexetr.barstock.domain.planning.Progress
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.UnplacedPart
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.ProState
import com.gexetr.barstock.domain.report.PlanAssumptions
import com.gexetr.barstock.ui.report.PlanPdf
import com.gexetr.barstock.domain.report.PlanReportModel
import com.gexetr.barstock.domain.report.PlanTextReport
import com.gexetr.barstock.domain.report.ReportStrings
import com.gexetr.barstock.ui.common.NoteKind
import com.gexetr.barstock.ui.common.UiNote
import com.gexetr.barstock.ui.common.formatMoney
import com.gexetr.barstock.ui.common.formatTimestamp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlanBarUi(
    val sequence: Int,
    val sourceKind: SourceKind,
    val lengthNm: Nm,
    val trimStartNm: Nm,
    val trimEndNm: Nm,
    val kerfNm: Nm,
    val remainderNm: Nm,
    val parts: List<PlacedPart>,
)

/**
 * What the last handoff did, as one value the screen words.
 *
 * It is a result and not a message string because a [String] built in the view model freezes the
 * locale at the moment of the export, while the screen reads the same event through its own
 * resources. [Integrity] carries the three numbers because the refusal must name the field and both
 * values rather than say "the plan is inconsistent" (`specs/reports-and-backup` — DEC-report-04).
 */
sealed interface PlanExportResult {

    /** The picked document holds the whole rendered PDF. Set only after the stream closed. */
    data object PdfSaved : PlanExportResult

    /** The PDF was rendered but the document could not be written, or not written at all. */
    data object PdfFailed : PlanExportResult

    /** The saved revision cannot be read back into the report model; nothing was produced. */
    data object PlanUnreadable : PlanExportResult

    /**
     * The revision disagrees with itself. [field] is the localised name of the disagreeing figure,
     * [first] the value read from the bars and [second] the value the totals claim.
     */
    data class Integrity(val field: String, val first: Int, val second: Int) : PlanExportResult

    /** No activity on this device accepts `text/plain`. */
    data object ShareUnavailable : PlanExportResult
}

data class PlanUiState(
    val loading: Boolean = true,
    val jobTitle: String = "",
    val running: Boolean = false,
    val progress: Progress? = null,
    val revision: CurrentPlan? = null,
    val bars: List<PlanBarUi> = emptyList(),
    val totals: PlanTotals? = null,
    val unplaced: List<UnplacedPart> = emptyList(),
    val failure: PlanFailure? = null,
    val stale: Boolean = false,
    val verified: Boolean = true,
    val unit: LengthUnit = LengthUnit.INCH,
    val precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val minReusableNm: Nm = Nm.ZERO,
    val note: UiNote? = null,
    /** `true` while a document is being assembled, rendered or written. */
    val exporting: Boolean = false,
    val exportResult: PlanExportResult? = null,
) {
    val hasPlan: Boolean get() = revision != null
    val yieldPercent: Int?
        get() {
            val t = totals ?: return null
            val consumed = (t.partLengthNm.raw + t.kerfLossNm.raw + t.trimLossNm.raw).coerceAtLeast(1L)
            return ((t.partLengthNm.raw * 100) / consumed).toInt()
        }

    /**
     * `true` when the revision left parts unplaced but the rows are not in this session.
     *
     * The saved revision stores the counts and not the rows (there is no `plan_unplaced` table), so a
     * plan opened from the history has a number and no list. Both the screen and the document say so
     * instead of printing "no part was left unplaced", which would be a false statement about the
     * plan the shop is about to cut (`specs/reports-and-backup`).
     */
    val unplacedRowsMissing: Boolean
        get() = (totals?.unplacedInstances ?: 0) > 0 && unplaced.isEmpty()
}

class PlanViewModel(
    private val container: AppContainer,
    private val jobId: String,
    private val default: CoroutineDispatcher = Dispatchers.Default,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val loaded = MutableStateFlow<LoadState>(LoadState())
    private val running = MutableStateFlow(false)
    private val progress = MutableStateFlow<Progress?>(null)
    private val unplaced = MutableStateFlow<List<UnplacedPart>>(emptyList())
    private val failure = MutableStateFlow<PlanFailure?>(null)
    private val note = MutableStateFlow<UiNote?>(null)
    private val handoff = MutableStateFlow(HandoffState())

    private val messages = combine(running, progress, unplaced, failure, note) { r, p, u, f, n ->
        Messages(running = r, progress = p, unplaced = u, failure = f, note = n)
    }

    val state: StateFlow<PlanUiState> = combine(
        loaded,
        container.jobRepository.observeJob(jobId),
        container.settingsStore.settings,
        messages,
        handoff,
    ) { load, jobWithParts, settings, message, export ->
        PlanUiState(
            loading = false,
            jobTitle = jobWithParts?.job?.title.orEmpty(),
            running = message.running,
            progress = message.progress,
            revision = load.plan,
            bars = load.bars,
            totals = load.plan?.totals,
            unplaced = message.unplaced,
            failure = message.failure,
            stale = load.plan?.state == PlanState.STALE,
            verified = load.plan?.verified ?: true,
            unit = settings.defaultUnit,
            precision = settings.displayPrecision,
            minReusableNm = settings.minReusableNm,
            note = message.note,
            exporting = export.exporting,
            exportResult = export.result,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanUiState())

    init {
        reload()
    }

    private fun reload() {
        viewModelScope.launch {
            container.planRepository.sweepStale(jobId)
            val plan = container.planRepository.currentPlan(jobId)
            loaded.value = LoadState(plan = plan, bars = plan?.bars.orEmpty().map { it.toUi() })
        }
    }

    fun calculate() {
        if (running.value) return
        failure.value = null
        note.value = null
        viewModelScope.launch {
            val built = container.jobRepository.buildPlanInput(jobId)
            if (built !is PlanInputBuild.Ready) {
                note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                return@launch
            }
            running.value = true
            progress.value = null
            val result = withContext(default) {
                Optimizer.plan(
                    input = built.input,
                    progress = { p -> progress.value = p },
                )
            }
            running.value = false
            progress.value = null
            when (result) {
                is PlanResult.Success -> {
                    unplaced.value = result.unplaced
                    when (container.planRepository.saveRevision(jobId, built.input, result)) {
                        is SaveRevisionResult.Saved -> {
                            note.value = UiNote(NoteKind.RECORD_UPDATED)
                            reload()
                        }
                        is SaveRevisionResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, true)
                    }
                }
                is PlanResult.Failed -> {
                    failure.value = result.failure
                    note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                }
                PlanResult.Cancelled -> note.value = null
            }
        }
    }

    fun dismissNote() {
        note.value = null
        failure.value = null
    }

    // ---------------------------------------------------------------------------------------------
    // The handoff: the plan's PDF and its plain-text report
    // ---------------------------------------------------------------------------------------------

    /** Dismisses the last handoff's outcome; the plan itself is untouched by an export. */
    fun dismissExportResult() {
        handoff.value = handoff.value.copy(result = null)
    }

    /**
     * The name the document picker is offered.
     *
     * Built from a resource, not from a literal, because the picker shows it to the operator; the
     * job title and a timestamp make two exports of the same job distinguishable in a downloads
     * folder, and [ShareIntents.suggestedName] is what strips the characters a provider rejects.
     */
    fun planDocumentName(context: Context): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH-mm", Locale.ROOT).format(Date())
        return ShareIntents.suggestedName(
            context.getString(R.string.plan_export_pdf_file_name, stamp),
            "pdf",
        )
    }

    /**
     * Renders the plan into the document the operator picked and writes it through that URI.
     *
     * The outcome is published only after the write returned: a share sheet or a picker that kept a
     * zero-byte file is a worse lie than an error, so [PlanExportResult.PdfSaved] is unreachable
     * until `copyTo` completed and the stream closed (`specs/reports-and-backup`, brief §10.4).
     */
    fun savePlanPdf(context: Context, uri: Uri) {
        if (handoff.value.exporting) return
        val appContext = context.applicationContext
        handoff.value = HandoffState(exporting = true)
        viewModelScope.launch {
            val result = withContext(io) {
                try {
                    when (val built = buildDocument(appContext)) {
                        is DocumentBuild.Failed -> built.reason
                        is DocumentBuild.Ready -> writePdf(appContext, built.model, uri)
                    }
                } catch (cancellation: CancellationException) {
                    // A cleared screen is not a failed export: rethrow so the coroutine ends normally
                    // instead of reporting a write that never started.
                    throw cancellation
                } catch (_: Exception) {
                    // A revision that cannot be read back is a refusal, never a half-written file
                    // (brief §10.4).
                    PlanExportResult.PlanUnreadable
                }
            }
            handoff.value = HandoffState(exporting = false, result = result)
        }
    }

    /**
     * Renders the same model as text and hands it to the system's share sheet.
     *
     * The text is the full report — assumptions, every bar with its ordered cuts and every total —
     * because [PlanTextReport] and [PlanPdf] are two projections of one [PlanReportModel]. Reachable
     * for every tier: the only difference a paid tier makes is the one footer line (`DEC-report-12`).
     */
    fun sharePlanText(context: Context) {
        if (handoff.value.exporting) return
        val appContext = context.applicationContext
        handoff.value = HandoffState(exporting = true)
        viewModelScope.launch {
            val built = withContext(io) {
                try {
                    buildDocument(appContext)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    DocumentBuild.Failed(PlanExportResult.PlanUnreadable)
                }
            }
            if (built is DocumentBuild.Failed) {
                handoff.value = HandoffState(result = built.reason)
                return@launch
            }
            val model = (built as DocumentBuild.Ready).model
            val text = withContext(io) { PlanTextReport.render(model) }
            val intent = ShareIntents.shareText(
                text = text,
                subject = model.jobTitle,
                chooserTitle = context.getString(R.string.plan_export_share_chooser),
            )
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val result = try {
                context.startActivity(intent)
                null
            } catch (_: ActivityNotFoundException) {
                PlanExportResult.ShareUnavailable
            }
            handoff.value = HandoffState(result = result)
        }
    }

    /** Renders the PDF into the app's cache, then copies those bytes into the picked document. */
    private fun writePdf(context: Context, model: PlanReportModel, uri: Uri): PlanExportResult {
        val rendered = File(context.cacheDir, PDF_CACHE_NAME)
        return try {
            PlanPdf.render(model, rendered)
            val sink = context.contentResolver.openOutputStream(uri) ?: return PlanExportResult.PdfFailed
            sink.use { out -> rendered.inputStream().use { it.copyTo(out) } }
            PlanExportResult.PdfSaved
        } catch (_: Exception) {
            // Nothing here suspends, so a `CancellationException` cannot arrive; every failure that
            // does — a renderer that threw, a provider that refused the URI, a full disk — means the
            // document is not there, and the report says exactly that rather than "saved".
            PlanExportResult.PdfFailed
        }
    }

    /**
     * Rebuilds the revision the shop is looking at as one [PlanReportModel].
     *
     * Nothing here plans, re-derives a kerf or re-classifies a remainder: the bars come from the
     * revision's rows, their arithmetic from [KerfModel], the totals from `totalsJson` and the
     * material-use note from [Optimizer.costComparability] over the stored snapshot — the engine's
     * own functions over the recorded input, never a second implementation
     * (`specs/reports-and-backup` § "An export is a read-only projection of one saved plan revision").
     */
    private suspend fun buildDocument(context: Context): DocumentBuild {
        val strings = planReportStrings(context)
        val current = container.planRepository.currentPlan(jobId)
            ?: return DocumentBuild.Failed(PlanExportResult.PlanUnreadable)
        val revision = current.revision
        val totals = current.totals ?: return DocumentBuild.Failed(PlanExportResult.PlanUnreadable)
        val input = PlanSnapshots.decodeOrNull(revision.snapshotJson)
            ?: return DocumentBuild.Failed(PlanExportResult.PlanUnreadable)

        val bars = ArrayList<PlannedBar>(current.bars.size)
        for (entity in current.bars.sortedBy { it.sequence }) {
            val bar = rebuildBar(entity, input)
                ?: return DocumentBuild.Failed(PlanExportResult.PlanUnreadable)
            bars += bar
        }

        val rows = unplaced.value
        val assembled = PlanDocument.assemble(
            status = revision.solverStatus,
            costComparability = Optimizer.costComparability(input),
            bars = bars,
            unplaced = rows,
            totals = totals,
            inputDigest = revision.inputDigest,
            engineVersion = revision.engineVersion,
            inventoryVersion = input.inventoryVersion,
        )
        val plan = when (assembled) {
            is PlanDocument.Result.Ready -> assembled.plan
            is PlanDocument.Result.Mismatch -> return DocumentBuild.Failed(
                PlanExportResult.Integrity(
                    field = assembled.field.label(context),
                    first = assembled.first,
                    second = assembled.second,
                ),
            )
        }

        val settings = container.settingsStore.settings.first()
        val job = container.jobRepository.loadJob(jobId)?.job
        val entitlement = container.entitlements.entitlement.first()
        val proState = ProState(entitlement, container.jobRepository.countActiveJobs())
        val branded = ProPolicy.decide(proState, ProFeature.SHOP_BRANDING) is ProDecision.Allowed
        val specNames = container.database.materialSpecDao().all()
            .associate { it.id to it.displayName }

        return DocumentBuild.Ready(
            PlanReportModel(
                jobTitle = job?.title.orEmpty(),
                generatedAt = formatTimestamp(System.currentTimeMillis()),
                revisionLabel = formatTimestamp(revision.createdAt),
                plan = plan,
                unit = settings.defaultUnit,
                // The revision's own precision, not the current setting: a plan printed twice must
                // read the same both times (`specs/reports-and-backup`, FR-EXP-001).
                precision = revision.precision,
                assumptions = PlanAssumptions(
                    kerfNm = Nm(revision.kerfNm),
                    trimStartNm = Nm(revision.trimStartNm),
                    trimEndNm = Nm(revision.trimEndNm),
                    minReusableNm = input.minReusableNm,
                ),
                objective = revision.objective,
                entitlement = entitlement,
                strings = if (rows.isEmpty() && totals.unplacedInstances > 0) {
                    // A count without a list is not "nothing was left unplaced" (brief §13.6).
                    strings.copy(
                        noUnplacedLabel = context.getString(
                            R.string.plan_export_unplaced_not_stored,
                            totals.unplacedInstances,
                        ),
                    )
                } else {
                    strings
                },
                jobReference = job?.reference,
                customerRef = job?.customerRef,
                shopName = if (branded) settings.shopName else null,
                materialSpecNames = specNames,
                purchaseCostText = if (settings.costVisible) {
                    totals.purchaseCostCents?.let(::formatMoney)
                } else {
                    null
                },
            ),
        )
    }

    /**
     * One stored bar back into the domain value the renderers read.
     *
     * `null` when the row cannot be explained exactly — an undecodable part list, a balance that no
     * longer holds, or a source that is not in the snapshot. A document that guessed here would
     * print a bar the shop cannot cut, so the export refuses instead.
     */
    private fun rebuildBar(entity: PlanBarRecord, input: PlanInput): PlannedBar? {
        val parts = PlanBarParts.decodeOrNull(entity.partsJson) ?: return null
        val balance = KerfModel.evaluate(
            sourceLengthNm = Nm(entity.lengthNm),
            trimStartNm = Nm(entity.trimStartNm),
            trimEndNm = Nm(entity.trimEndNm),
            kerfNm = Nm(entity.kerfNm),
            partsNm = parts.map { it.lengthNm },
        ) ?: return null
        val candidate = input.candidates.firstOrNull {
            it.sourceId == entity.sourceId && it.sourceKind == entity.sourceKind
        } ?: return null
        val partSpecs = parts.map { part ->
            input.parts.firstOrNull { it.partId == part.partId }?.materialSpecId ?: return null
        }
        return PlannedBar(
            sequence = entity.sequence,
            sourceKind = entity.sourceKind,
            sourceId = entity.sourceId,
            lengthNm = Nm(entity.lengthNm),
            trimStartNm = Nm(entity.trimStartNm),
            trimEndNm = Nm(entity.trimEndNm),
            kerfNm = Nm(entity.kerfNm),
            balance = balance,
            // The engine's own admission rule over the recorded snapshot, so the document states the
            // rule the solver used instead of a second guess at it.
            compatibilityRule = Optimizer.ruleForBar(
                candidateSpec = candidate.materialSpecId,
                partSpecs = partSpecs,
                groups = input.compatibilityGroups,
            ),
            parts = parts,
            reservedForThisJob = candidate.reservedForThisJob,
        )
    }

    private fun PlanBarRecord.toUi(): PlanBarUi = PlanBarUi(
        sequence = sequence,
        sourceKind = sourceKind,
        lengthNm = Nm(lengthNm),
        trimStartNm = Nm(trimStartNm),
        trimEndNm = Nm(trimEndNm),
        kerfNm = Nm(kerfNm),
        remainderNm = Nm(remainderNm),
        parts = PlanBarParts.decodeOrNull(partsJson).orEmpty(),
    )

    private data class LoadState(
        val plan: CurrentPlan? = null,
        val bars: List<PlanBarUi> = emptyList(),
    )

    private data class Messages(
        val running: Boolean,
        val progress: Progress?,
        val unplaced: List<UnplacedPart>,
        val failure: PlanFailure?,
        val note: UiNote?,
    )

    private data class HandoffState(
        val exporting: Boolean = false,
        val result: PlanExportResult? = null,
    )

    private sealed interface DocumentBuild {
        data class Ready(val model: PlanReportModel) : DocumentBuild
        data class Failed(val reason: PlanExportResult) : DocumentBuild
    }

    private companion object {
        /** One cache file: the bytes only ever travel from it into the document the shop picked. */
        const val PDF_CACHE_NAME: String = "barstock-plan.pdf"
    }
}

/**
 * The document-level consistency rule of the reports spec, as a pure function.
 *
 * Per-bar values come from the bars and the counts from `totalsJson`; a disagreement refuses the
 * export naming the field and both values rather than resolving it by choosing one
 * (`specs/reports-and-backup` — DEC-report-04). It is pure and takes domain values only, so the rule
 * is exercised by a JVM test with no database, no device and no renderer.
 */
internal object PlanDocument {

    /** Which figure disagreed, so the refusal can name it in the shop's language. */
    enum class Field { PLACED, BARS, UNPLACED }

    sealed interface Result {
        data class Ready(val plan: PlanResult.Success) : Result
        data class Mismatch(val field: Field, val first: Int, val second: Int) : Result
    }

    fun assemble(
        status: SolverStatus,
        costComparability: CostComparability,
        bars: List<PlannedBar>,
        unplaced: List<UnplacedPart>,
        totals: PlanTotals,
        inputDigest: String,
        engineVersion: String,
        inventoryVersion: Long,
    ): Result {
        val placedInBars = bars.sumOf { it.parts.size }
        if (placedInBars != totals.placedInstances) {
            return Result.Mismatch(Field.PLACED, placedInBars, totals.placedInstances)
        }
        if (bars.size != totals.perBar.size) {
            return Result.Mismatch(Field.BARS, bars.size, totals.perBar.size)
        }
        val countedByTotals = totals.placedInstances + totals.unplacedInstances
        if (countedByTotals != totals.requestedInstances) {
            return Result.Mismatch(Field.UNPLACED, countedByTotals, totals.requestedInstances)
        }
        if (unplaced.isNotEmpty()) {
            val rowQuantity = unplaced.sumOf { it.unplacedQuantity }
            if (rowQuantity != totals.unplacedInstances) {
                return Result.Mismatch(Field.UNPLACED, rowQuantity, totals.unplacedInstances)
            }
        }
        return Result.Ready(
            PlanResult.Success(
                status = status,
                costComparability = costComparability,
                bars = bars,
                unplaced = unplaced,
                totals = totals,
                inputDigest = inputDigest,
                engineVersion = engineVersion,
                inventoryVersion = inventoryVersion,
            ),
        )
    }
}

/**
 * The localised name of the figure a [PlanDocument.Result.Mismatch] refused on.
 *
 * A top-level extension and not a member of [PlanDocument], because a member extension function is
 * only callable inside that object's scope — the refusal is worded by the view model, which is not.
 */
private fun PlanDocument.Field.label(context: Context): String = context.getString(
    when (this) {
        PlanDocument.Field.PLACED -> R.string.plan_export_report_placed
        PlanDocument.Field.BARS -> R.string.plan_export_report_bars
        PlanDocument.Field.UNPLACED -> R.string.plan_export_report_unplaced_count
    },
)

/**
 * Every character the PDF and the text report print, filled from the app's resources.
 *
 * `internal` rather than private so the report screen — the other place a `ReportStrings` is
 * needed — can read this one mapping instead of restating ninety-two field assignments, which is
 * how two documents drift into two vocabularies. It takes the value from the **current**
 * configuration, which is what makes a `ru-RU` shop print a Russian document; the renderers own
 * layout and arithmetic and take no `Context`, so this is the one boundary where resource ids
 * become strings.
 */
internal fun planReportStrings(context: Context): ReportStrings {
    fun s(id: Int): String = context.getString(id)
    return ReportStrings(
        documentTitle = s(R.string.plan_export_report_title),
        shopNameHeading = s(R.string.plan_export_report_shop),
        jobLabel = s(R.string.plan_export_report_job),
        referenceLabel = s(R.string.plan_export_report_reference),
        customerLabel = s(R.string.plan_export_report_customer),
        generatedLabel = s(R.string.plan_export_report_generated),
        revisionLabel = s(R.string.plan_export_report_revision),
        engineLabel = s(R.string.plan_export_report_engine),
        inputDigestLabel = s(R.string.plan_export_report_input),
        solverLabel = s(R.string.plan_export_report_solver),
        objectiveLabel = s(R.string.plan_export_report_objective),
        unitsLineTemplate = s(R.string.plan_export_report_units),
        unitInch = s(R.string.plan_export_report_unit_inch),
        unitMillimetre = s(R.string.plan_export_report_unit_millimetre),
        precisionSixteenth = s(R.string.settings_precision_1_16),
        precisionThirtySecond = s(R.string.settings_precision_1_32),
        precisionSixtyFourth = s(R.string.settings_precision_1_64),
        precisionDecimalInch = s(R.string.plan_export_report_precision_decimal_inch),
        precisionDecimalMillimetre = s(R.string.plan_export_report_precision_decimal_millimetre),
        notExactSuffixTemplate = s(R.string.plan_export_report_not_exact),
        solverInfeasible = s(R.string.solver_infeasible),
        solverFeasible = s(R.string.solver_feasible),
        solverBestFound = s(R.string.solver_best_found),
        solverProvenOptimal = s(R.string.solver_proven_optimal),
        solverCancelled = s(R.string.solver_cancelled),
        solverFailed = s(R.string.solver_failed),
        objectiveMinimizeNewPurchase = s(R.string.objective_minimize_new_purchase),
        objectiveMinimizeWaste = s(R.string.objective_minimize_waste),
        costComparable = s(R.string.plan_export_report_cost_comparable),
        costMissing = s(R.string.plan_export_report_cost_missing),
        costIncomparable = s(R.string.plan_export_report_cost_incomparable),
        assumptionsHeading = s(R.string.plan_export_report_assumptions),
        kerfLabel = s(R.string.stock_kerf_label),
        trimStartLabel = s(R.string.stock_trim_start_label),
        trimEndLabel = s(R.string.stock_trim_label),
        minReusableLabel = s(R.string.stock_threshold_label),
        zeroKerfNote = s(R.string.plan_export_report_zero_kerf),
        notExactNoteTemplate = s(R.string.plan_export_report_not_exact_note),
        totalsHeading = s(R.string.plan_export_report_totals),
        requestedLabel = s(R.string.plan_export_report_requested),
        placedLabel = s(R.string.plan_export_report_placed),
        unplacedCountLabel = s(R.string.plan_export_report_unplaced_count),
        existingBarsLabel = s(R.string.plan_export_report_existing_bars),
        existingLengthLabel = s(R.string.plan_export_report_existing_length),
        purchaseBarsLabel = s(R.string.plan_export_report_purchase_bars),
        purchaseLengthLabel = s(R.string.plan_export_report_purchase_length),
        purchaseCostLabel = s(R.string.plan_export_report_purchase_cost),
        partLengthLabel = s(R.string.plan_export_report_part_length),
        kerfLossLabel = s(R.string.plan_export_report_kerf_loss),
        trimLossLabel = s(R.string.plan_export_report_trim_loss),
        predictedRemainderLabel = s(R.string.plan_export_report_predicted_remainder),
        predictedReusableCountLabel = s(R.string.plan_export_report_reusable_count),
        predictedReusableLengthLabel = s(R.string.plan_export_report_reusable_length),
        predictedScrapLabel = s(R.string.plan_export_report_scrap),
        unplacedHeading = s(R.string.plan_unplaced_title),
        noUnplacedLabel = s(R.string.plan_export_report_no_unplaced),
        unplacedColumnsHeader = s(R.string.plan_export_report_unplaced_columns),
        unplacedPartLineTemplate = s(R.string.plan_export_report_unplaced_line),
        blockingReservationTemplate = s(R.string.plan_export_report_blocked_by),
        unplacedReasonNoCompatibleStock = s(R.string.plan_unplaced_reason_no_stock),
        unplacedReasonExceedsAllStockLengths = s(R.string.plan_unplaced_reason_too_long),
        // The screen's own sentence for this reason is a template needing a shortfall the engine does
        // not record, so the document has an argument-free sentence of its own rather than printing
        // an empty slot where a number belongs.
        unplacedReasonInsufficientStockQuantity = s(R.string.plan_export_report_reason_short),
        unplacedReasonExceedsJobLimit = s(R.string.plan_unplaced_reason_limit),
        barsHeading = s(R.string.plan_export_report_bars),
        noBarsLabel = s(R.string.plan_export_report_no_bars),
        barHeadingTemplate = s(R.string.plan_bar),
        sourceBatchLabel = s(R.string.plan_bar_source_owned),
        sourceOffcutLabel = s(R.string.plan_bar_source_offcut),
        sourcePurchaseLabel = s(R.string.plan_bar_source_requested),
        compatibilitySameSpecLabel = s(R.string.plan_export_report_same_spec),
        compatibilityGroupTemplate = s(R.string.plan_export_report_shared_group),
        cutNumberHeader = s(R.string.plan_export_report_cut_number),
        cutPartHeader = s(R.string.plan_export_report_cut_part),
        cutLengthHeader = s(R.string.plan_export_report_cut_length),
        barSummaryTemplate = s(R.string.plan_export_report_bar_summary),
        barRemainderLabel = s(R.string.plan_export_report_bar_remainder),
        barLengthLabel = s(R.string.plan_export_report_bar_length),
        barTrimLabel = s(R.string.plan_export_report_bar_trim),
        barKerfLabel = s(R.string.plan_export_report_bar_kerf),
        closingHeading = s(R.string.plan_export_report_closing),
        nonCertificationNote = s(R.string.plan_export_report_note),
        freeFooter = s(R.string.plan_export_report_free_footer),
        pageNumberTemplate = s(R.string.plan_export_report_page),
        engineLineTemplate = s(R.string.plan_export_report_engine_line),
        digestLineTemplate = s(R.string.plan_export_report_input_line),
    )
}
