package com.gexetr.barstock.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthParser
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.ui.theme.BarstockTheme
import com.gexetr.barstock.ui.theme.Dimens

/** The five workflow stages, in the order the operator walks them (annex B §B.2). */
enum class WorkflowStage { DETAILS, PARTS, STOCK, PLAN, TICKET, RECONCILE, REPORT }

/** The strip's stage list, in one place so every job screen shows the same order. */
val StageFlow: List<WorkflowStage> = WorkflowStage.entries

@Composable
fun stageLabel(stage: WorkflowStage): String = when (stage) {
    WorkflowStage.DETAILS -> stringResource(R.string.job_step_details)
    WorkflowStage.PARTS -> stringResource(R.string.job_step_parts)
    WorkflowStage.STOCK -> stringResource(R.string.job_step_stock)
    WorkflowStage.PLAN -> stringResource(R.string.job_step_plan)
    WorkflowStage.TICKET -> stringResource(R.string.job_step_ticket)
    WorkflowStage.RECONCILE -> stringResource(R.string.job_step_reconcile)
    WorkflowStage.REPORT -> stringResource(R.string.job_step_report)
}

/**
 * The section strip. The current stage always carries its label and a solid shape; inactive stages
 * carry a glyph only, so a seven-stage strip survives the longest locale without clipping
 * (annex B §B.2, §B.16). Tapping an inactive stage is optional and forward-only, which the caller
 * decides by passing a null block.
 */
@Composable
fun SectionStrip(
    stages: List<WorkflowStage>,
    currentIndex: Int,
    onSelect: ((WorkflowStage) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Dimens.Gutter, vertical = Dimens.XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.XS),
    ) {
        stages.forEachIndexed { index, stage ->
            val selected = index == currentIndex
            Row(
                modifier = Modifier
                    .clip48(onClick = if (!selected && onSelect != null) {
                        { onSelect.invoke(stage) }
                    } else {
                        null
                    })
                    .background(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = if (selected) Dimens.M else Dimens.S),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StageGlyph(index = index, selected = selected)
                if (selected) {
                    Text(
                        text = stageLabel(stage),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

/** A distinct geometry per stage: shape carries the position, so colour is never the only cue. */
@Composable
private fun StageGlyph(index: Int, selected: Boolean) {
    val ink = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Canvas(modifier = Modifier.size(10.dp)) {
        val r = size.minDimension / 2f
        when (index % 4) {
            0 -> drawCircle(color = ink, radius = r)
            1 -> drawRect(color = ink, topLeft = androidx.compose.ui.geometry.Offset(0f, 0f), size = size)
            2 -> drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                },
                color = ink,
            )
            else -> drawCircle(color = ink, radius = r, style = Stroke(width = 2.2f))
        }
    }
}

/** 48 dp minimum target on a shape that can be visually smaller. */
fun Modifier.clip48(onClick: (() -> Unit)?): Modifier =
    if (onClick == null) this else this
        .defaultMinSize(minWidth = Dimens.MinTarget, minHeight = Dimens.MinTarget)
        .clickable(role = Role.Button, onClick = onClick)

@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    val container = if (emphasis) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val ink = if (emphasis) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Row(
        modifier = modifier
            .background(container, RoundedCornerShape(50))
            .padding(horizontal = Dimens.M, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(modifier = Modifier.size(8.dp)) {
            drawCircle(color = Color(0xFF000000).copy(alpha = 1f).let { _ -> ink })
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

/** Solver status as a shape + label, never a colour alone (annex B §B.9). */
@Composable
fun SolverBadge(status: SolverStatus) {
    val emphasis = status == SolverStatus.PROVEN_OPTIMAL || status == SolverStatus.BEST_FOUND
    StatusPill(text = solverStatusLabel(status), emphasis = emphasis)
}

@Composable
fun SectionPanel(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(Dimens.PanelCorner))
            .padding(Dimens.L),
        verticalArrangement = Arrangement.spacedBy(Dimens.S),
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        content()
    }
}

/** A label over a value: the one reading layout every summary block uses. */
@Composable
fun ReadingRow(label: String, value: String, modifier: Modifier = Modifier, emphasise: Boolean = false) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(Dimens.M))
        Text(
            text = value,
            style = if (emphasise) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (emphasise) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Dimens.XXL),
        verticalArrangement = Arrangement.spacedBy(Dimens.S),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Dimens.L),
        verticalArrangement = Arrangement.spacedBy(Dimens.S),
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = onRetry, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
            Text(stringResource(R.string.error_try_again))
        }
    }
}

@Composable
fun LoadingLine(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(Dimens.L),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.M),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** A banner is for content that is readable while the next action is not (annex B §B.15.1). */
@Composable
fun Banner(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    tone: BannerTone = BannerTone.NEUTRAL,
) {
    val tokens = BarstockTheme.tokens
    val container = when (tone) {
        BannerTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHigh
        BannerTone.WARNING -> tokens.warningContainer
        BannerTone.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val ink = when (tone) {
        BannerTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
        BannerTone.WARNING -> tokens.onWarningContainer
        BannerTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(container, RoundedCornerShape(Dimens.PanelCorner))
            .padding(Dimens.M),
        verticalArrangement = Arrangement.spacedBy(Dimens.XS),
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = ink)
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(actionLabel, color = ink, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

enum class BannerTone { NEUTRAL, WARNING, ERROR }

/** The fixed-position save line (annex B §B.5): it never moves the content it describes. */
@Composable
fun SaveLine(text: String?, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().heightIn(min = 24.dp)) {
        if (text != null) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A length field that accepts the closed grammar, keeps the operator's raw text on refusal and
 * shows the parsed value beside it (annex B §B.6, annex A §A.3).
 */
@Composable
fun LengthField(
    label: String,
    raw: String,
    onRawChange: (String) -> Unit,
    unit: LengthUnit,
    precision: DisplayPrecision,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
) {
    val parsed = LengthParser.parse(raw, unit)
    val support = when {
        error != null -> error
        raw.isBlank() -> stringResource(R.string.parts_length_hint)
        parsed is LengthParser.Result.Rejected -> stringResource(
            R.string.length_refused,
            parsed.acceptedExamples.joinToString("  "),
        )
        parsed is LengthParser.Result.Accepted ->
            stringResource(R.string.length_parsed_as, parsed.normalisedText)
        else -> null
    }
    OutlinedTextField(
        value = raw,
        onValueChange = onRawChange,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
        label = { Text(label) },
        suffix = { Text(unitLabel(unit)) },
        singleLine = true,
        enabled = enabled,
        isError = error != null || parsed is LengthParser.Result.Rejected,
        supportingText = support?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = imeAction,
        ),
    )
}

@Composable
fun DecimalField(
    label: String,
    raw: String,
    onRawChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = raw,
        onValueChange = onRawChange,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            autoCorrectEnabled = false,
            imeAction = imeAction,
        ),
    )
}

@Composable
fun TextEntry(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    minLines: Int = 1,
    maxLines: Int = if (minLines == 1) 1 else 5,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
        label = { Text(label) },
        placeholder = hint?.let { { Text(it) } },
        singleLine = minLines == 1,
        minLines = minLines,
        maxLines = maxLines,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction,
        ),
    )
}

/** A labelled control row: label, value, and a whole-surface target (annex B §B.14). */
@Composable
fun PreferencesRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(Dimens.M))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(
                    text = confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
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
fun ChoiceDialog(
    title: String,
    options: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.XS)) {
                options.forEach { (label, action) ->
                    TextButton(
                        onClick = action,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
                    ) {
                        Text(label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * A dialog that asks for one short piece of text — a job title, a reason, a note.
 *
 * [confirm] is disabled while the field is blank: a name or a reason of zero characters is not a
 * record, and letting one through would create a row no later reader can identify.
 */
@Composable
fun ReasonDialog(
    title: String,
    label: String,
    hint: String? = null,
    initial: String = "",
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.take(120) },
                label = { Text(label) },
                placeholder = hint?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                enabled = value.isNotBlank(),
                modifier = Modifier.heightIn(min = Dimens.MinTarget),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * One bar, drawn to scale: trim, then parts separated by kerf, then the remainder hatched.
 *
 * The diagram is a reading of the same integers the plan holds — it never recomputes a term. Its
 * content description carries the full measurement so the drawing is never the only source.
 */
@Composable
fun BarDiagram(
    lengthNm: Nm,
    trimStartNm: Nm,
    trimEndNm: Nm,
    kerfNm: Nm,
    parts: List<Pair<String, Nm>>,
    remainderNm: Nm,
    modifier: Modifier = Modifier,
) {
    val tokens = BarstockTheme.tokens
    val description = stringResource(
        R.string.cd_bar_diagram,
        parts.joinToString(", ") { (label, length) -> "$label ${LengthFormatterText(length)}" },
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .semantics { contentDescription = description },
    ) {
        val total = lengthNm.raw.toFloat().coerceAtLeast(1f)
        var x = 0f
        fun width(term: Nm): Float = (term.raw.toFloat() / total) * size.width
        drawRect(
            color = tokens.diagramBar,
            topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
            size = size,
        )
        x += width(trimStartNm)
        parts.forEachIndexed { index, (_, partLength) ->
            drawRect(
                color = tokens.diagramPart,
                topLeft = androidx.compose.ui.geometry.Offset(x, size.height * 0.15f),
                size = androidx.compose.ui.geometry.Size(width(partLength), size.height * 0.7f),
            )
            x += width(partLength)
            if (index < parts.lastIndex) {
                drawRect(
                    color = tokens.diagramKerf,
                    topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                    size = androidx.compose.ui.geometry.Size(width(kerfNm).coerceAtLeast(1f), size.height),
                )
                x += width(kerfNm)
            }
        }
        if (remainderNm.isPositive) {
            drawRect(
                color = tokens.diagramTrim,
                topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                size = androidx.compose.ui.geometry.Size(width(remainderNm), size.height),
                style = Stroke(
                    width = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)),
                ),
            )
        }
    }
}

/** A text-only length for a content description, without a composable context. */
private fun LengthFormatterText(value: Nm): String =
    com.gexetr.barstock.domain.measure.LengthFormatter.format(value).text

/** The group header used by Stock & Settings and Inventory's selection surfaces, in fixed order. */
@Composable
fun GroupHeader(text: String, count: Int? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = Dimens.M, bottom = Dimens.XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun ProChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .heightIn(min = Dimens.MinTarget)
            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = stringResource(R.string.action_upgrade),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = Dimens.M, vertical = 10.dp),
        )
    }
}

/** A big action for the saw: never smaller than 64 dp (annex B §B.11). */
@Composable
fun ShopAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primary,
    ink: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Dimens.ShopTarget),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = ink),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun CircleDot(color: Color, modifier: Modifier = Modifier, filled: Boolean = true) {
    if (filled) {
        Box(modifier = modifier.size(10.dp).background(color, CircleShape))
    } else {
        Box(modifier = modifier.size(10.dp).border(2.dp, color, CircleShape))
    }
}
