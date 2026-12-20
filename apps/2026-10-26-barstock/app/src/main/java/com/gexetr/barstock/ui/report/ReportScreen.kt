package com.gexetr.barstock.ui.report

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.domain.measure.LengthFormatter
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.EmptyState
import com.gexetr.barstock.ui.common.LoadingLine
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.SectionPanel
import com.gexetr.barstock.ui.common.formatTimestamp
import com.gexetr.barstock.ui.common.stepStatusLabel
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.theme.Dimens
import java.io.File

@Composable
fun ReportRoute(
    container: AppContainer,
    jobId: String,
    onBack: () -> Unit,
) {
    val vm: ReportViewModel = viewModel(
        key = "report-$jobId",
        factory = viewModelFactory { ReportViewModel(container, jobId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    ReportScreen(
        state = state,
        settings = settings,
        onBack = onBack,
        onReload = vm::load,
        onMessage = vm::setMessage,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportScreen(
    state: ReportState,
    settings: AppSettings,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onMessage: (String?) -> Unit,
) {
    val context = LocalContext.current
    val unit = settings.defaultUnit
    val precision = settings.displayPrecision
    fun length(value: Nm): String = LengthFormatter.format(value, unit, precision).text

    val pdfDone = stringResource(R.string.report_pdf_done)
    val pdfFailed = stringResource(R.string.report_pdf_failed)
    val noShare = stringResource(R.string.report_no_share_app)
    val exportFailed = stringResource(R.string.report_export_failed)
    val csvPro = stringResource(R.string.report_csv_pro)
    val generated = stringResource(R.string.report_generated, formatTimestamp(state.generatedAtMillis))
    val jobLabel = stringResource(R.string.report_job)
    val customerLabel = stringResource(R.string.report_customer)
    val planSection = stringResource(R.string.report_plan_section)
    val actualSection = stringResource(R.string.report_actual_section)
    val remainderLabel = stringResource(R.string.plan_bar_remainder_kept, "")
    val title = stringResource(R.string.report_title)
    val barNames = state.bars.associate { it.sequence to stringResource(R.string.plan_bar, it.sequence) }
    val cutBarNames = state.cuts.map { it.sequence }.distinct()
        .associateWith { stringResource(R.string.plan_bar, it) }
    val barName: (Int) -> String = { sequence -> barNames[sequence] ?: cutBarNames[sequence] ?: sequence.toString() }

    val planned = state.bars.sumOf { it.parts.size }
    val recorded = state.cuts.count { it.status == CutStepStatus.COMPLETED }
    val headerLines = buildList {
        add(title)
        add("$jobLabel: ${state.jobTitle}")
        state.customerRef?.takeIf { it.isNotBlank() }?.let { add("$customerLabel: $it") }
        add(generated)
        add("")
        add(planSection)
        state.bars.forEach { bar ->
            add(barName(bar.sequence) + " · " + length(bar.lengthNm))
            bar.parts.forEach { part -> add("    ${part.label} · ${length(part.lengthNm)}") }
            add("  $remainderLabel ${length(bar.remainderNm)}")
        }
        add("")
        add(actualSection)
        state.cuts.forEach { cut ->
            add(
                "  ${barName(cut.sequence)} · ${cut.label} · " +
                    length(cut.actualNm ?: cut.plannedNm),
            )
        }
    }
    val lines by rememberUpdatedState(headerLines)

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val written = runCatching {
            val cache = File(context.cacheDir, "barstock-report.pdf")
            ReportPdf.write(title, lines, cache)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                cache.inputStream().use { it.copyTo(out) }
            } ?: error("no stream")
        }
        onMessage(if (written.isSuccess) pdfDone else pdfFailed)
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val written = runCatching {
            val csv = buildCsv(state, ::length)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray())
            } ?: error("no stream")
        }
        onMessage(if (written.isSuccess) pdfDone else exportFailed)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.report_title)) },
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
                    text = stringResource(R.string.report_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Dimens.M),
                )
            }
            state.message?.let { message ->
                item {
                    Banner(
                        text = message,
                        actionLabel = stringResource(R.string.action_dismiss),
                        onAction = { onMessage(null) },
                        tone = BannerTone.NEUTRAL,
                    )
                }
            }
            if (state.loading) {
                item { LoadingLine(stringResource(R.string.label_loading)) }
            } else if (!state.hasPlan) {
                item {
                    EmptyState(
                        title = stringResource(R.string.report_empty),
                        body = stringResource(R.string.plan_empty_body),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = onReload,
                    )
                }
            } else {
                item {
                    SectionPanel(title = stringResource(R.string.report_plan_section)) {
                        ReadingRow(jobLabel, state.jobTitle)
                        state.customerRef?.takeIf { it.isNotBlank() }?.let {
                            ReadingRow(customerLabel, it)
                        }
                        settings.shopName?.takeIf { it.isNotBlank() }?.let { shop ->
                            ReadingRow(stringResource(R.string.settings_shop_name), shop)
                        }
                        settings.logoUri?.takeIf { it.isNotBlank() }?.let { logo ->
                            ReadingRow(stringResource(R.string.settings_shop_logo), logo)
                        }
                        ReadingRow(
                            stringResource(R.string.report_total_parts, planned, length(Nm(sumOfParts(state)))),
                            "$planned",
                        )
                        ReadingRow(
                            stringResource(R.string.report_actual_vs_plan, planned.toString(), recorded.toString()),
                            "$recorded / $planned",
                        )
                        state.totals?.let { totals ->
                            ReadingRow(
                                stringResource(R.string.plan_bars_used),
                                totals.existingBarCount.toString() + " + " + totals.purchaseBarCount,
                            )
                        }
                    }
                }
                item {
                    SectionPanel(title = stringResource(R.string.report_plan_section)) {
                        state.bars.forEach { bar ->
                            Text(
                                text = barName(bar.sequence) + " · " + length(bar.lengthNm),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            bar.parts.forEach { part ->
                                ReadingRow(part.label, length(part.lengthNm))
                            }
                            ReadingRow(
                                stringResource(R.string.report_generated, ""),
                                length(bar.remainderNm),
                            )
                        }
                    }
                }
                item {
                    SectionPanel(title = stringResource(R.string.report_actual_section)) {
                        if (state.cuts.isEmpty()) {
                            Text(
                                text = stringResource(R.string.report_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            state.cuts.forEach { cut ->
                                ReadingRow(
                                    "${barName(cut.sequence)} · ${cut.label}",
                                    stepStatusLabel(cut.status) + " · " +
                                        length(cut.actualNm ?: cut.plannedNm),
                                )
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.S),
                    ) {
                        Button(
                            onClick = {
                                val text = lines.joinToString("\n")
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    putExtra(Intent.EXTRA_SUBJECT, state.jobTitle)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(send, title))
                                } catch (_: ActivityNotFoundException) {
                                    onMessage(noShare)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.report_share_text)) }
                        Button(
                            onClick = { pdfLauncher.launch(suggestedName(state.jobTitle, "pdf")) },
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.report_export_pdf)) }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            if (state.entitlement == Entitlement.PRO) {
                                csvLauncher.launch(suggestedName(state.jobTitle, "csv"))
                            } else {
                                onMessage(csvPro)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.report_export_csv)) }
                }
            }
            item { Text("", modifier = Modifier.padding(bottom = Dimens.XXL)) }
        }
    }
}

private fun sumOfParts(state: ReportState): Long =
    state.bars.sumOf { bar -> bar.parts.sumOf { it.lengthNm.raw } }

private fun suggestedName(base: String, extension: String): String {
    val cleaned = base.replace(Regex("""[\\/:*?"<>|]"""), " ").trim().ifBlank { "barstock" }
    return "$cleaned.$extension"
}

private fun buildCsv(state: ReportState, length: (Nm) -> String): String {
    val builder = StringBuilder()
    builder.appendLine("bar,cut,length")
    state.bars.forEach { bar ->
        bar.parts.forEachIndexed { index, part ->
            val label = part.label.replace("\"", "\"\"")
            builder.appendLine("${bar.sequence},${index + 1},\"$label\",${length(part.lengthNm)}")
        }
    }
    return builder.toString()
}
