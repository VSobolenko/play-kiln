package com.gexetr.barstock.ui.materials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gexetr.barstock.domain.records.MaterialSpecRecord
import com.gexetr.barstock.domain.records.StockOptionRecord
import com.gexetr.barstock.domain.repo.MaterialResult
import com.gexetr.barstock.domain.repo.StockRefusal
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.ui.common.NoteKind
import com.gexetr.barstock.ui.common.UiNote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MaterialIssue { NAME, FAMILY, PROFILE, LENGTH, PRICE }

data class OptionRowUi(val option: StockOptionRecord, val materialName: String)

data class MaterialsUiState(
    val loading: Boolean = true,
    val specs: List<MaterialSpecRecord> = emptyList(),
    val options: List<OptionRowUi> = emptyList(),
    val unit: LengthUnit = LengthUnit.INCH,
    val precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    val note: UiNote? = null,
    val issue: MaterialIssue? = null,
)

data class MaterialDraft(
    val displayName: String,
    val family: String,
    val profileType: String,
    val profileDescription: String,
    val grade: String,
    val size: String,
    val wall: String,
    val finish: String,
)

data class OptionDraft(
    val materialSpecId: String,
    val lengthRaw: String,
    val priceRaw: String,
    val bundleRaw: String,
    val supplierRef: String,
)

class MaterialsViewModel(private val container: AppContainer) : ViewModel() {

    private val note = MutableStateFlow<UiNote?>(null)
    private val issue = MutableStateFlow<MaterialIssue?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val options = container.inventoryRepository.observeMaterials()
        .flatMapLatest { specs ->
            if (specs.isEmpty()) {
                kotlinx.coroutines.flow.flowOf(specs to emptyList<List<StockOptionRecord>>())
            } else {
                combine(specs.map { spec ->
                    container.inventoryRepository.observeOptions(spec.id)
                }) { lists -> specs to lists.toList() }
            }
        }

    val state: StateFlow<MaterialsUiState> = combine(
        container.inventoryRepository.observeMaterials(),
        options,
        container.settingsStore.settings,
        combine(note, issue) { n, i -> n to i },
    ) { specs, optionRows, settings, message ->
        val names = specs.associate { it.id to it.displayName }
        MaterialsUiState(
            loading = false,
            specs = specs,
            options = optionRows.second.flatten().map {
                OptionRowUi(it, names[it.materialSpecId] ?: it.materialSpecId)
            },
            unit = settings.defaultUnit,
            precision = settings.displayPrecision,
            note = message.first,
            issue = message.second,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MaterialsUiState())

    fun dismissNote() {
        note.value = null
        issue.value = null
    }

    fun saveSpec(existingId: String?, draft: MaterialDraft, onSaved: () -> Unit) {
        issue.value = null
        if (draft.displayName.isBlank()) { issue.value = MaterialIssue.NAME; return }
        if (draft.family.isBlank()) { issue.value = MaterialIssue.FAMILY; return }
        if (draft.profileType.isBlank()) { issue.value = MaterialIssue.PROFILE; return }
        viewModelScope.launch {
            val result = if (existingId == null) {
                container.inventoryRepository.createMaterial(
                    displayName = draft.displayName,
                    family = draft.family,
                    profileType = draft.profileType,
                    profileDescription = draft.profileDescription,
                    grade = draft.grade,
                    size = draft.size,
                    wallThickness = draft.wall,
                    finish = draft.finish,
                )
            } else {
                container.inventoryRepository.updateMaterial(
                    specId = existingId,
                    displayName = draft.displayName,
                    family = draft.family,
                    profileType = draft.profileType,
                    profileDescription = draft.profileDescription,
                    grade = draft.grade,
                    size = draft.size,
                    wallThickness = draft.wall,
                    finish = draft.finish,
                )
            }
            when (result) {
                is MaterialResult.Saved, is MaterialResult.SavedOption -> {
                    note.value = UiNote(
                        if (existingId == null) NoteKind.RECORD_ADDED else NoteKind.RECORD_UPDATED,
                    )
                    onSaved()
                }
                is MaterialResult.Refused -> {
                    issue.value = when (result.refusal) {
                        StockRefusal.MaterialNameRequired, is StockRefusal.DuplicateMaterialName ->
                            MaterialIssue.NAME
                        StockRefusal.MaterialFamilyRequired -> MaterialIssue.FAMILY
                        StockRefusal.ProfileTypeRequired, StockRefusal.ProfileDescriptionRequired ->
                            MaterialIssue.PROFILE
                        else -> null
                    }
                    if (issue.value == null) note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                }
            }
        }
    }

    fun archiveSpec(specId: String) {
        viewModelScope.launch {
            val archived = container.inventoryRepository.archiveMaterial(specId)
            note.value = if (archived) UiNote(NoteKind.RECORD_REMOVED) else UiNote(NoteKind.SAVE_FAILED, true)
        }
    }

    fun saveOption(draft: OptionDraft, onSaved: () -> Unit) {
        issue.value = null
        val length = LengthParser.parseOrNull(draft.lengthRaw, state.value.unit)
        if (length == null) { issue.value = MaterialIssue.LENGTH; return }
        val price = draft.priceRaw.trim().let { raw ->
            if (raw.isEmpty()) null else raw.replace(',', '.').toBigDecimalOrNull()
                ?.movePointRight(2)?.toLong()
        }
        if (draft.priceRaw.isNotBlank() && (price == null || price < 0L)) {
            issue.value = MaterialIssue.PRICE
            return
        }
        val bundle = draft.bundleRaw.trim().toIntOrNull()
        viewModelScope.launch {
            when (val result = container.inventoryRepository.upsertOption(
                materialSpecId = draft.materialSpecId,
                lengthNm = length,
                unitPriceCents = price,
                bundleQuantity = bundle?.takeIf { it > 0 },
                supplierRef = draft.supplierRef,
            )) {
                is MaterialResult.SavedOption -> {
                    note.value = UiNote(NoteKind.RECORD_ADDED)
                    onSaved()
                }
                is MaterialResult.Refused -> note.value = UiNote(NoteKind.SAVE_FAILED, isError = true)
                is MaterialResult.Saved -> Unit
            }
        }
    }

    fun deleteOption(optionId: String) {
        viewModelScope.launch {
            val removed = container.inventoryRepository.deleteOption(optionId)
            note.value = if (removed) UiNote(NoteKind.RECORD_REMOVED) else UiNote(NoteKind.SAVE_FAILED, true)
        }
    }
}
