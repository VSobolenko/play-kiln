package com.gexetr.barstock.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.formatTimestamp
import com.gexetr.barstock.ui.common.jobStatusLabel
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens

@Composable
fun HistoryRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenReport: (String) -> Unit,
) {
    val vm: HistoryViewModel = viewModel(factory = viewModelFactory { HistoryViewModel(container) })
    val state by vm.state.collectAsStateWithLifecycle()
    HistoryScreen(
        state = state,
        onBack = onBack,
        onFilter = vm::setFilter,
        onOpenReport = onOpenReport,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryScreen(
    state: HistoryState,
    onBack: () -> Unit,
    onFilter: (HistoryFilter) -> Unit,
    onOpenReport: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Dimens.Gutter),
            verticalArrangement = Arrangement.spacedBy(Dimens.M),
        ) {
            item {
                Text(
                    text = stringResource(R.string.history_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Dimens.M),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.S)) {
                    FilterChip(
                        selected = state.filter == HistoryFilter.ALL,
                        onClick = { onFilter(HistoryFilter.ALL) },
                        label = { Text(stringResource(R.string.history_filter_all)) },
                    )
                    FilterChip(
                        selected = state.filter == HistoryFilter.COMPLETE,
                        onClick = { onFilter(HistoryFilter.COMPLETE) },
                        label = { Text(stringResource(R.string.history_filter_complete)) },
                    )
                    FilterChip(
                        selected = state.filter == HistoryFilter.ARCHIVED,
                        onClick = { onFilter(HistoryFilter.ARCHIVED) },
                        label = { Text(stringResource(R.string.history_filter_archived)) },
                    )
                }
            }
            if (state.loading) {
                item { LoadingLine(stringResource(R.string.label_loading)) }
            } else if (state.visible.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.history_empty_title),
                        body = stringResource(R.string.history_empty_body),
                    )
                }
            } else {
                items(state.visible, key = { it.id }) { job ->
                    SectionPanel(title = job.title) {
                        job.reference?.takeIf { it.isNotBlank() }?.let {
                            ReadingRow(stringResource(R.string.report_job), it)
                        }
                        job.customerRef?.takeIf { it.isNotBlank() }?.let {
                            ReadingRow(stringResource(R.string.report_customer), it)
                        }
                        ReadingRow(stringResource(R.string.report_generated, ""), formatTimestamp(job.updatedAt))
                        ReadingRow(stringResource(R.string.job_step_details), jobStatusLabel(job.status))
                        Button(
                            onClick = { onOpenReport(job.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.history_open_report)) }
                    }
                }
            }
            item { Text("", modifier = Modifier.padding(bottom = Dimens.XXL)) }
        }
    }
}
