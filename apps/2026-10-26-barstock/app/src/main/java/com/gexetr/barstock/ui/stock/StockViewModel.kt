package com.gexetr.barstock.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.ledger.BatchAvailability
import com.gexetr.barstock.domain.ledger.PieceAvailability
import com.gexetr.barstock.domain.repo.ReceiveResult
import com.gexetr.barstock.domain.repo.ReservationResult
import com.gexetr.barstock.domain.repo.StockAvailability
import com.gexetr.barstock.domain.repo.StockRefusal
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.ProFeature
import com.gexetr.barstock.domain.settings.KerfProfile
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.common.NoteKind
import com.gexetr.barstock.ui.common.UiNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StockIssue { LENGTH, QUANTITY, KERF, TRIM, THRESHOLD }

/** One material's shelf, as this job sees it. */
data class StockGroupUi(
    val materialId: String,
    val materialName: String,
    val batches: List<BatchAvailability>,
    val pieces: List<PieceAvailability>,
) {
    val freeBars: Int
        get() = batches.sumOf { it.quantityAvailable } + pieces.count { it.quantityAvailable > 0 }
}

data class ReservationUi(
    val reservationId: String,
    val materialName: String,
    val quantity: Int,
    val batchId: String?,
    val pieceId: String?,
)

data class StockUiState(
    val loading: Boolean = true,
    val jobTitle: String = "",
    val groups: List<StockGroupUi> = emptyList(),
    val reservations: List<ReservationUi> = emptyList(),
    val unit: LengthUnit = LengthUnit.INCH,
    val precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val kerfNm: Nm = Nm.ZERO,
    val kerfProfileId: String? = null,
    val kerfProfiles: List<KerfProfile> = emptyList(),
    val trimStartNm: Nm = Nm.ZERO,
    val trimEndNm: Nm = Nm.ZERO,
    val thresholdNm: Nm = Nm.ZERO,
    val note: UiNote? = null,
    val issue: StockIssue? = null,
    val proRefusal: RefusalReason? = null,
) {
    val isEmpty: Boolean
        get() = groups.all { it.batches.isEmpty() && it.pieces.isEmpty() }
}

data class ReceiveDraft(
    val lengthRaw: String,
    val quantityRaw: String,
    val location: String,
    val priceRaw: String,
    val lotRef: String,
)

class StockViewModel(
    private val container: AppContainer,
    private val jobId: String,
) : ViewModel() {

    private val availability = MutableStateFlow(StockAvailability(emptyList(), emptyList()))
    private val refresh = MutableStateFlow(0L)
    private val note = MutableStateFlow<UiNote?>(null)
    private val issue = MutableStateFlow<StockIssue?>(null)
    private val proRefusal = MutableStateFlow<RefusalReason?>(null)

    private val shelf = combine(
        container.jobRepository.observeJob(jobId),
        container.inventoryRepository.observeMaterials(),
        container.inventoryRepository.observeActiveReservations(jobId),
        availability,
        refresh,
    ) { jobWithParts, materials, reservations, shelfState, _ ->
        Shelf(jobTitle = jobWithParts?.job?.title.orEmpty(), materials = materials, reservations = reservations, availability = shelfState)
    }

    private val messages = combine(note, issue, proRefusal) { n, i, p -> Triple(n, i, p) }

    val state: StateFlow<StockUiState> = combine(
        shelf,
        container.settingsStore.settings,
        messages,
    ) { source, settings, message ->
        StockUiState(
            loading = false,
            jobTitle = source.jobTitle,
            groups = source.materials.map { spec ->
                StockGroupUi(
                    materialId = spec.id,
                    materialName = spec.displayName,
                    batches = source.availability.batches.filter { it.materialSpecId == spec.id },
                    pieces = source.availability.pieces.filter { it.materialSpecId == spec.id },
                )
            },
            reservations = source.reservations.map { reservation ->
                ReservationUi(
                    reservationId = reservation.id,
                    materialName = source.materials.firstOrNull { it.id == reservation.materialSpecId }
                        ?.displayName ?: reservation.materialSpecId,
                    quantity = reservation.quantity,
                    batchId = reservation.batchId,
                    pieceId = reservation.pieceId,
                )
            },
            unit = settings.defaultUnit,
            precision = settings.displayPrecision,
            kerfNm = settings.activeKerfNm,
            kerfProfileId = settings.kerfProfiles.firstOrNull { it.id == settings.activeKerfProfileId }?.id
                ?: settings.kerfProfiles.firstOrNull()?.id,
            kerfProfiles = settings.kerfProfiles,
            trimStartNm = settings.defaultTrimStartNm,
            trimEndNm = settings.defaultTrimEndNm,
            thresholdNm = settings.minReusableNm,
            note = message.first,
            issue = message.second,
            proRefusal = message.third,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StockUiState())

    init {
        reloadShelf()
    }

    private fun reloadShelf() {
        viewModelScope.launch {
            availability.value = container.inventoryRepository.availability(jobId)
        }
    }

    fun refresh() {
        refresh.value++
        reloadShelf()
    }

    fun dismissNote() {
        note.value = null
        issue.value = null
    }

    /** Switches the blade the next plan is computed with; every past revision keeps the kerf it used. */
    fun selectKerfProfile(profileId: String) {
        viewModelScope.launch {
            container.settingsStore.setActiveKerfProfile(profileId)
            refresh()
        }
    }

    fun dismissProSheet() {
        proRefusal.value = null
    }

    private suspend fun ensurePro(feature: ProFeature): Boolean {
        val decision = ProPolicy.decide(
            container.entitlements.snapshot(container.jobRepository.countActiveJobs()),
            feature,
        )
        if (decision is ProDecision.Refused) {
            proRefusal.value = decision.reason
            container.proPurchase.open()
            return false
        }
        return true
    }

    fun receive(materialSpecId: String, draft: ReceiveDraft, onSaved: () -> Unit) {
        issue.value = null
        val length = LengthParser.parseOrNull(draft.lengthRaw, state.value.unit)
        if (length == null || !length.isPositive) {
            issue.value = StockIssue.LENGTH
            return
        }
        val quantity = draft.quantityRaw.trim().toIntOrNull()
        if (quantity == null || quantity < 1 || quantity > 999) {
            issue.value = StockIssue.QUANTITY
            return
        }
        val price = draft.priceRaw.trim().takeIf { it.isNotEmpty() }
            ?.replace(',', '.')?.toBigDecimalOrNull()?.movePointRight(2)?.toLong()
        viewModelScope.launch {
            if (!ensurePro(ProFeature.INVENTORY_LEDGER)) return@launch
            val result = container.inventoryRepository.receiveStock(
                materialSpecId = materialSpecId,
                lengthNm = length,
                quantity = quantity,
                location = draft.location,
                unitCostCents = price,
                lotRef = draft.lotRef,
            )
            when (result) {
                is ReceiveResult.Received -> {
                    note.value = UiNote(NoteKind.STOCK_RECEIVED)
                    onSaved()
                    refresh()
                }
                is ReceiveResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
            }
        }
    }

    fun holdBatch(batchId: String, quantity: Int) {
        if (quantity < 1) return
        viewModelScope.launch {
            if (!ensurePro(ProFeature.INVENTORY_LEDGER)) return@launch
            when (val result = container.inventoryRepository.reserveBatchForJob(jobId, batchId, quantity)) {
                is ReservationResult.Reserved -> {
                    note.value = UiNote(NoteKind.STOCK_CHANGED)
                    refresh()
                }
                is ReservationResult.Refused -> {
                    note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                    if (result.refusal is StockRefusal.InsufficientAvailable) refresh()
                }
                is ReservationResult.Released -> Unit
            }
        }
    }

    fun holdPiece(pieceId: String) {
        viewModelScope.launch {
            if (!ensurePro(ProFeature.INVENTORY_LEDGER)) return@launch
            when (container.inventoryRepository.reservePieceForJob(jobId, pieceId)) {
                is ReservationResult.Reserved -> {
                    note.value = UiNote(NoteKind.STOCK_CHANGED)
                    refresh()
                }
                is ReservationResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                is ReservationResult.Released -> Unit
            }
        }
    }

    fun release(reservationId: String) {
        viewModelScope.launch {
            when (container.inventoryRepository.releaseReservation(reservationId)) {
                is ReservationResult.Released -> {
                    note.value = UiNote(NoteKind.STOCK_CHANGED)
                    refresh()
                }
                is ReservationResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                is ReservationResult.Reserved -> Unit
            }
        }
    }

    /** The saw's own numbers, edited here because they change the plan this step is preparing. */
    fun saveSawSettings(
        kerfRaw: String,
        trimStartRaw: String,
        trimEndRaw: String,
        thresholdRaw: String,
        onSaved: () -> Unit,
    ) {
        issue.value = null
        val current = state.value
        val kerf = LengthParser.parseOrNull(kerfRaw, current.unit) ?: run {
            issue.value = StockIssue.KERF
            return
        }
        if (!kerf.isPositive) {
            issue.value = StockIssue.KERF
            return
        }
        val trimStart = LengthParser.parseOrNull(trimStartRaw.ifBlank { "0" }, current.unit) ?: run {
            issue.value = StockIssue.TRIM
            return
        }
        val trimEnd = LengthParser.parseOrNull(trimEndRaw.ifBlank { "0" }, current.unit) ?: run {
            issue.value = StockIssue.TRIM
            return
        }
        val threshold = LengthParser.parseOrNull(thresholdRaw, current.unit) ?: run {
            issue.value = StockIssue.THRESHOLD
            return
        }
        viewModelScope.launch {
            val settings = container.settingsStore.settings.first()
            val profiles = settings.kerfProfiles.mapIndexed { index, profile ->
                if (index == 0) profile.copy(kerfNm = kerf) else profile
            }.ifEmpty { listOf(KerfProfile.UNNAMED.copy(kerfNm = kerf)) }
            val kerfOk = container.settingsStore.setKerfProfiles(profiles)
            val trimOk = container.settingsStore.setDefaultTrims(trimStart, trimEnd)
            val thresholdOk = container.settingsStore.setMinReusable(threshold)
            if (kerfOk && trimOk && thresholdOk) {
                note.value = UiNote(NoteKind.RECORD_UPDATED)
                refresh()
                onSaved()
            } else {
                note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
            }
        }
    }

    private data class Shelf(
        val jobTitle: String,
        val materials: List<com.gexetr.barstock.domain.records.MaterialSpecRecord>,
        val reservations: List<com.gexetr.barstock.domain.records.StockReservationRecord>,
        val availability: StockAvailability,
    )
}
