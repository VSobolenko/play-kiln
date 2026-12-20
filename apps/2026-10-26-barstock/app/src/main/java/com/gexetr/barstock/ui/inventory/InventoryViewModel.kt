package com.gexetr.barstock.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.records.InventoryBatchRecord
import com.gexetr.barstock.domain.records.MaterialSpecRecord
import com.gexetr.barstock.domain.records.StockMovementRecord
import com.gexetr.barstock.domain.records.StockPieceRecord
import com.gexetr.barstock.domain.repo.StockChangeResult
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.model.ProFeature
import com.gexetr.barstock.domain.pro.ProDecision
import com.gexetr.barstock.domain.pro.ProPolicy
import com.gexetr.barstock.domain.pro.ProState
import com.gexetr.barstock.domain.settings.AppSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The inventory screen: the rack's bars, its offcuts and the movements that changed them.
 *
 * The offcut rack is **filtered in the database**, not over a list already in memory. The filter
 * state below is the input to `StockPieceDao.observeMatchingPieces` through
 * [com.gexetr.barstock.data.repo.InventoryRepository.observeMatchingPieces], so what the screen
 * shows and what the query returns cannot disagree, and the cost of a filter is one indexed read
 * rather than the whole rack loaded to be discarded.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InventoryViewModel(private val container: AppContainer) : ViewModel() {

    private val mutableState = MutableStateFlow(InventoryState())

    val state: StateFlow<InventoryState> = mutableState.asStateFlow()

    /** What the operator typed into the rack search. */
    private val searchQuery = MutableStateFlow("")

    /** The material the rack is narrowed to, or null for every material. */
    private val materialFilter = MutableStateFlow<String?>(null)

    /** The shortest and longest offcut the rack shows, as raw field text (empty = no bound). */
    private val minLengthRaw = MutableStateFlow("")
    private val maxLengthRaw = MutableStateFlow("")

    private val settings: Flow<AppSettings> = container.settingsStore.settings

    /**
     * The pieces the rack shows: one DAO query per filter change, re-run by Room whenever the
     * `stock_piece` table changes, because the query observes the table it reads.
     */
    private val matchingPieces: Flow<List<StockPieceRecord>> = combine(
        searchQuery,
        materialFilter,
        minLengthRaw,
        maxLengthRaw,
        settings.map { it.defaultUnit },
    ) { query, material, minRaw, maxRaw, unit ->
        PieceFilter(
            query = query,
            materialSpecId = material,
            minLengthNm = LengthParser.parseOrNull(minRaw, unit)?.raw,
            maxLengthNm = LengthParser.parseOrNull(maxRaw, unit)?.raw,
        )
    }
        .distinctUntilChanged()
        .flatMapLatest { filter ->
            container.inventoryRepository.observeMatchingPieces(
                query = filter.query,
                materialSpecId = filter.materialSpecId,
                minLengthNm = filter.minLengthNm,
                maxLengthNm = filter.maxLengthNm,
            )
        }

    /**
     * Everything the screen reads, as three typed groups: the rack's rows, the filter row as the
     * operator sees it, and the settings that decide how a length is written and read.
     *
     * The tab, the open stocktake dialog and the last message are deliberately **not** inputs:
     * they are the screen's own transient state in [mutableState], and feeding it back into the
     * flow that writes it would make every write a new emission.
     */
    private val rendered: Flow<InventoryState> = combine(
        combine(
            container.inventoryRepository.observeBatches(),
            matchingPieces,
            container.inventoryRepository.observeRecentMovements(),
            container.inventoryRepository.observeMaterials(),
            container.entitlements.entitlement,
        ) { batches, pieces, movements, materials, entitlement ->
            RackRows(batches, pieces, movements, materials, entitlement)
        },
        combine(searchQuery, materialFilter, minLengthRaw, maxLengthRaw) { query, material, min, max ->
            FilterFields(query, material, min, max)
        },
        settings,
    ) { rack, filter, current ->
        InventoryState(
            loading = false,
            query = filter.query,
            materialFilter = filter.materialSpecId,
            minLengthRaw = filter.minLengthRaw,
            maxLengthRaw = filter.maxLengthRaw,
            unit = current.defaultUnit,
            precision = current.displayPrecision,
            // A typed bound the grammar cannot read narrows nothing; saying so beside the field
            // is what keeps the list from silently disagreeing with the text above it.
            minLengthRefused = filter.minLengthRaw.isNotBlank() &&
                LengthParser.parseOrNull(filter.minLengthRaw, current.defaultUnit) == null,
            maxLengthRefused = filter.maxLengthRaw.isNotBlank() &&
                LengthParser.parseOrNull(filter.maxLengthRaw, current.defaultUnit) == null,
            batches = rack.batches,
            pieces = rack.pieces,
            movements = rack.movements,
            materials = rack.materials,
            entitlement = rack.entitlement,
        )
    }

    init {
        viewModelScope.launch {
            rendered.collect { next ->
                mutableState.value = next.copy(
                    tab = mutableState.value.tab,
                    dialogBatchId = mutableState.value.dialogBatchId,
                    message = mutableState.value.message,
                )
            }
        }
    }

    // ---------------------------------------------------------------- the rack filter

    fun setSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun setMaterialFilter(specId: String?) {
        materialFilter.value = specId
    }

    fun setMinLengthRaw(value: String) {
        minLengthRaw.value = value
    }

    fun setMaxLengthRaw(value: String) {
        maxLengthRaw.value = value
    }

    /** Clears every filter axis at once: what the rack's one clear control does. */
    fun clearPieceFilters() {
        searchQuery.value = ""
        materialFilter.value = null
        minLengthRaw.value = ""
        maxLengthRaw.value = ""
    }

    // ---------------------------------------------------------------- tabs and dialogs

    fun setTab(tab: InventoryTab) {
        mutableState.value = mutableState.value.copy(tab = tab)
    }

    fun openStocktake(batchId: String) {
        mutableState.value = mutableState.value.copy(dialogBatchId = batchId)
    }

    fun dismissDialog() {
        mutableState.value = mutableState.value.copy(dialogBatchId = null)
    }

    fun confirmStocktake(counted: Int, reason: String) {
        val batchId = mutableState.value.dialogBatchId ?: return
        if (!canUse(ProFeature.STOCKTAKE)) {
            mutableState.value = mutableState.value.copy(message = InventoryMessage.NeedsPro)
            return
        }
        viewModelScope.launch {
            val result = container.inventoryRepository.stocktakeApply(
                batchId = batchId,
                countedQuantity = counted,
                reason = reason,
            )
            mutableState.value = mutableState.value.copy(
                dialogBatchId = null,
                message = when (result) {
                    is StockChangeResult.Written -> InventoryMessage.StocktakeSaved
                    is StockChangeResult.Refused -> InventoryMessage.Refused(result.refusal)
                },
            )
        }
    }

    fun dismissMessage() {
        mutableState.value = mutableState.value.copy(message = null)
    }

    fun canUse(feature: ProFeature): Boolean =
        ProPolicy.decide(ProState(mutableState.value.entitlement, 0), feature) is ProDecision.Allowed

    /** The filter axes as the DAO query receives them: one value, so one change re-runs one query. */
    private data class PieceFilter(
        val query: String,
        val materialSpecId: String?,
        val minLengthNm: Long?,
        val maxLengthNm: Long?,
    )

    private data class FilterFields(
        val query: String,
        val materialSpecId: String?,
        val minLengthRaw: String,
        val maxLengthRaw: String,
    )

    private data class RackRows(
        val batches: List<InventoryBatchRecord>,
        val pieces: List<StockPieceRecord>,
        val movements: List<StockMovementRecord>,
        val materials: List<MaterialSpecRecord>,
        val entitlement: Entitlement,
    )
}

enum class InventoryTab { BATCHES, PIECES, MOVEMENTS }

data class InventoryState(
    val loading: Boolean = true,
    val tab: InventoryTab = InventoryTab.BATCHES,
    // ---- the offcut rack's filter row, and the pieces it selects
    val query: String = "",
    val materialFilter: String? = null,
    val minLengthRaw: String = "",
    val maxLengthRaw: String = "",
    val unit: LengthUnit = LengthUnit.INCH,
    val precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val minLengthRefused: Boolean = false,
    val maxLengthRefused: Boolean = false,
    // ---- the rack itself
    val batches: List<InventoryBatchRecord> = emptyList(),
    val pieces: List<StockPieceRecord> = emptyList(),
    val movements: List<StockMovementRecord> = emptyList(),
    val materials: List<MaterialSpecRecord> = emptyList(),
    val entitlement: Entitlement = Entitlement.FREE,
    val dialogBatchId: String? = null,
    val message: InventoryMessage? = null,
) {
    val materialNames: Map<String, String> get() = materials.associate { it.id to it.displayName }

    val dialogBatch: InventoryBatchRecord? get() = batches.firstOrNull { it.id == dialogBatchId }

    /** True when any filter axis is set, so an empty list can say which emptiness it is. */
    val pieceFilterActive: Boolean
        get() = query.isNotBlank() || materialFilter != null ||
            minLengthRaw.isNotBlank() || maxLengthRaw.isNotBlank()
}

sealed interface InventoryMessage {
    data object StocktakeSaved : InventoryMessage
    data object NeedsPro : InventoryMessage
    data class Refused(val refusal: com.gexetr.barstock.domain.repo.StockRefusal) : InventoryMessage
}
