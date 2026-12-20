package com.gexetr.barstock.ui.materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.records.MaterialSpecRecord
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.ui.common.DecimalField
import com.gexetr.barstock.ui.common.LengthField
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.TextEntry
import com.gexetr.barstock.ui.common.formatLength
import com.gexetr.barstock.ui.common.formatMoney
import com.gexetr.barstock.ui.common.noteText
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens
import com.gexetr.barstock.domain.measure.Nm

@Composable
fun MaterialsRoute(container: AppContainer, onBack: () -> Unit) {
    val vm: MaterialsViewModel = viewModel(factory = viewModelFactory { MaterialsViewModel(container) })
    val state by vm.state.collectAsStateWithLifecycle()
    MaterialsScreen(
        state = state,
        onBack = onBack,
        onSaveSpec = vm::saveSpec,
        onArchiveSpec = vm::archiveSpec,
        onSaveOption = vm::saveOption,
        onDeleteOption = vm::deleteOption,
        onDismissNote = vm::dismissNote,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialsScreen(
    state: MaterialsUiState,
    onBack: () -> Unit,
    onSaveSpec: (String?, MaterialDraft, () -> Unit) -> Unit,
    onArchiveSpec: (String) -> Unit,
    onSaveOption: (OptionDraft, () -> Unit) -> Unit,
    onDeleteOption: (String) -> Unit,
    onDismissNote: () -> Unit,
) {
    var editingSpec by remember { mutableStateOf<MaterialSpecRecord?>(null) }
    var specEditorOpen by remember { mutableStateOf(false) }
    var archiving by remember { mutableStateOf<MaterialSpecRecord?>(null) }
    var optionFor by remember { mutableStateOf<MaterialSpecRecord?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.materials_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        if (state.loading) {
            LoadingLine(stringResource(R.string.label_loading), Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Dimens.Gutter,
                end = Dimens.Gutter,
                top = Dimens.S,
                bottom = Dimens.XXL,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.S),
        ) {
            item {
                Text(
                    text = stringResource(R.string.materials_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.note?.let { note ->
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = noteText(note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (note.isError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onDismissNote,
                            modifier = Modifier.heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(stringResource(R.string.action_dismiss))
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.materials_specs),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (state.specs.isEmpty()) {
                item {
                    SectionPanel {
                        Text(
                            text = stringResource(R.string.materials_empty_specs),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            items(state.specs, key = { it.id }) { spec ->
                MaterialCard(
                    spec = spec,
                    onEdit = {
                        editingSpec = spec
                        specEditorOpen = true
                    },
                    onArchive = { archiving = spec },
                    onAddOption = { optionFor = spec },
                )
            }

            item {
                Button(
                    onClick = {
                        editingSpec = null
                        specEditorOpen = true
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.materials_add_spec))
                }
            }

            item {
                Text(
                    text = stringResource(R.string.materials_options),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = Dimens.M),
                )
            }
            if (state.options.isEmpty()) {
                item {
                    SectionPanel {
                        Text(
                            text = stringResource(R.string.materials_empty_options),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            items(state.options, key = { it.option.id }) { row ->
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.materialName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append(formatLength(Nm(row.option.lengthNm), state.unit, state.precision))
                                    row.option.unitPriceCents?.let {
                                        append(" · ")
                                        append(formatMoney(it))
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { onDeleteOption(row.option.id) },
                            modifier = Modifier.heightIn(min = Dimens.MinTarget),
                        ) {
                            Text(
                                text = stringResource(R.string.action_remove),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    if (specEditorOpen) {
        SpecEditorDialog(
            spec = editingSpec,
            issue = state.issue,
            onDismiss = {
                specEditorOpen = false
                editingSpec = null
            },
            onSave = { draft ->
                onSaveSpec(editingSpec?.id, draft) {
                    specEditorOpen = false
                    editingSpec = null
                }
            },
        )
    }

    archiving?.let { spec ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { archiving = null },
            title = { Text(stringResource(R.string.materials_delete_spec_title)) },
            text = { Text(stringResource(R.string.materials_delete_spec_body, spec.displayName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onArchiveSpec(spec.id)
                        archiving = null
                    },
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(
                        text = stringResource(R.string.action_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { archiving = null },
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    optionFor?.let { spec ->
        OptionEditorDialog(
            spec = spec,
            state = state,
            onDismiss = { optionFor = null },
            onSave = { draft ->
                onSaveOption(draft) { optionFor = null }
            },
        )
    }
}

@Composable
private fun MaterialCard(
    spec: MaterialSpecRecord,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onAddOption: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.XS)) {
        Text(
            text = spec.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = listOfNotNull(spec.family, spec.grade, spec.size, spec.wallThickness)
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = spec.profileDescription,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.XS)) {
            TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_edit))
            }
            TextButton(onClick = onAddOption, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.materials_add_option))
            }
            TextButton(onClick = onArchive, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(
                    text = stringResource(R.string.action_remove),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SpecEditorDialog(
    spec: MaterialSpecRecord?,
    issue: MaterialIssue?,
    onDismiss: () -> Unit,
    onSave: (MaterialDraft) -> Unit,
) {
    var name by remember(spec?.id) { mutableStateOf(spec?.displayName.orEmpty()) }
    var family by remember(spec?.id) { mutableStateOf(spec?.family.orEmpty()) }
    var profileType by remember(spec?.id) { mutableStateOf(spec?.profileType.orEmpty()) }
    var profileDescription by remember(spec?.id) { mutableStateOf(spec?.profileDescription.orEmpty()) }
    var grade by remember(spec?.id) { mutableStateOf(spec?.grade.orEmpty()) }
    var size by remember(spec?.id) { mutableStateOf(spec?.size.orEmpty()) }
    var wall by remember(spec?.id) { mutableStateOf(spec?.wallThickness.orEmpty()) }
    var finish by remember(spec?.id) { mutableStateOf(spec?.finish.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (spec == null) R.string.materials_add_spec else R.string.action_edit,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                TextEntry(
                    label = stringResource(R.string.materials_spec_name),
                    value = name,
                    onValueChange = { name = it },
                    hint = stringResource(R.string.materials_spec_name_hint),
                    error = if (issue == MaterialIssue.NAME) {
                        stringResource(R.string.materials_error_name)
                    } else {
                        null
                    },
                )
                TextEntry(
                    label = stringResource(R.string.materials_spec_alloy),
                    value = family,
                    onValueChange = { family = it },
                    hint = stringResource(R.string.materials_error_family),
                    error = if (issue == MaterialIssue.FAMILY) {
                        stringResource(R.string.materials_error_family)
                    } else {
                        null
                    },
                )
                TextEntry(
                    label = stringResource(R.string.materials_spec_profile),
                    value = profileType,
                    onValueChange = { profileType = it },
                    error = if (issue == MaterialIssue.PROFILE) {
                        stringResource(R.string.materials_error_profile)
                    } else {
                        null
                    },
                )
                TextEntry(
                    label = stringResource(R.string.materials_spec_notes),
                    value = profileDescription,
                    onValueChange = { profileDescription = it },
                )
                TextEntry(
                    label = stringResource(R.string.materials_spec_dimension),
                    value = size,
                    onValueChange = { size = it },
                )
                TextEntry(
                    label = stringResource(R.string.materials_spec_wall),
                    value = wall,
                    onValueChange = { wall = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        MaterialDraft(
                            displayName = name,
                            family = family,
                            profileType = profileType.ifBlank { family },
                            profileDescription = profileDescription.ifBlank { name },
                            grade = grade,
                            size = size,
                            wall = wall,
                            finish = finish,
                        ),
                    )
                },
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun OptionEditorDialog(
    spec: MaterialSpecRecord,
    state: MaterialsUiState,
    onDismiss: () -> Unit,
    onSave: (OptionDraft) -> Unit,
) {
    var lengthRaw by remember { mutableStateOf("") }
    var priceRaw by remember { mutableStateOf("") }
    var bundleRaw by remember { mutableStateOf("") }
    var supplier by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.materials_add_option)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(
                    text = spec.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LengthField(
                    label = stringResource(R.string.materials_option_length),
                    raw = lengthRaw,
                    onRawChange = { lengthRaw = it },
                    unit = state.unit,
                    precision = state.precision,
                    error = if (state.issue == MaterialIssue.LENGTH) {
                        stringResource(R.string.materials_error_length)
                    } else {
                        null
                    },
                )
                DecimalField(
                    label = stringResource(R.string.materials_option_price),
                    raw = priceRaw,
                    onRawChange = { priceRaw = it },
                    error = if (state.issue == MaterialIssue.PRICE) {
                        stringResource(R.string.materials_error_price)
                    } else {
                        null
                    },
                )
                DecimalField(
                    label = stringResource(R.string.materials_option_pack),
                    raw = bundleRaw,
                    onRawChange = { bundleRaw = it.filter(Char::isDigit) },
                )
                TextEntry(
                    label = stringResource(R.string.materials_option_supplier),
                    value = supplier,
                    onValueChange = { supplier = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        OptionDraft(
                            materialSpecId = spec.id,
                            lengthRaw = lengthRaw,
                            priceRaw = priceRaw,
                            bundleRaw = bundleRaw,
                            supplierRef = supplier,
                        ),
                    )
                },
                enabled = lengthRaw.isNotBlank(),
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
