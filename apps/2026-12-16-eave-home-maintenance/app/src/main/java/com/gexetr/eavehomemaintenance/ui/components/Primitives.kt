package com.gexetr.eavehomemaintenance.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.DueStatus
import com.gexetr.eavehomemaintenance.domain.ServiceKind

/** The slot's shingle-like corner treatment: generous top corners, a tight bottom-left heel. */
internal val EaveCardShape: RoundedCornerShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomEnd = 20.dp,
    bottomStart = 6.dp,
)

/** A compact tonal label with a clipped lower-left corner, so it never reads as a stock chip. */
private val EavePillShape: RoundedCornerShape = RoundedCornerShape(
    topStart = 12.dp,
    topEnd = 12.dp,
    bottomStart = 3.dp,
    bottomEnd = 12.dp,
)

/** The slot's brand mark, drawn from the identity worker's adaptive-icon-consistent vector. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Image(
        painter = painterResource(R.drawable.ic_brand_mark),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

/** Brand mark plus the localized wordmark, used on the home hero and the About screen. */
@Composable
fun BrandWordmark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandMark(size = 32.dp)
        Text(
            text = stringResource(R.string.component_brand_wordmark),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

enum class PillTone { NEUTRAL, OK, SOON, OVERDUE, ACCENT }

private data class PillColors(
    val container: Color,
    val content: Color,
    val border: Color,
)

@Composable
private fun pillColors(tone: PillTone): PillColors {
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        PillTone.NEUTRAL -> PillColors(
            container = scheme.surfaceVariant,
            content = scheme.onSurfaceVariant,
            border = scheme.outline,
        )
        PillTone.OK -> PillColors(
            container = scheme.secondaryContainer,
            content = scheme.onSecondaryContainer,
            border = scheme.secondary,
        )
        PillTone.ACCENT -> PillColors(
            container = scheme.primaryContainer,
            content = scheme.onPrimaryContainer,
            border = scheme.primary,
        )
        PillTone.SOON -> PillColors(
            container = scheme.tertiaryContainer,
            content = scheme.onTertiaryContainer,
            border = scheme.tertiary,
        )
        PillTone.OVERDUE -> PillColors(
            container = scheme.errorContainer,
            content = scheme.onErrorContainer,
            border = scheme.error,
        )
    }
}

/**
 * A status label that always carries words as well as tone, so status is never conveyed by colour
 * alone. The label is also exposed as the semantic state description for screen readers.
 */
@Composable
fun StatusPill(
    text: String,
    tone: PillTone = PillTone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val colors = pillColors(tone)
    Surface(
        modifier = modifier.semantics { stateDescription = text },
        shape = EavePillShape,
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.40f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(colors.content, CircleShape),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = colors.content,
            )
        }
    }
}

/** A tonal stat panel with a large value and a short label; flexible width, 48 dp minimum tall. */
@Composable
fun StatTile(
    value: String,
    label: String,
    tone: PillTone = PillTone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val colors = pillColors(tone)
    Surface(
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomEnd = 18.dp,
            bottomStart = 4.dp,
        ),
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.38f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.content,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.content,
            )
        }
    }
}

/**
 * The slot's own top bar: a surface-backed [TopAppBar] with a verdigris-to-ember rule along its
 * bottom edge. Back navigation is an icon button with a localized name and a 48 dp target.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EaveTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = scheme.surface,
        contentColor = scheme.onSurface,
    ) {
        Column {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_back),
                                contentDescription = stringResource(R.string.component_back),
                            )
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = scheme.onSurface,
                    navigationIconContentColor = scheme.onSurface,
                    actionIconContentColor = scheme.onSurface,
                ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(scheme.primary, scheme.secondary, scheme.tertiary),
                        ),
                    ),
            )
        }
    }
}

/** A tonal empty-state panel with a round glyph disc, title, body and optional 48 dp action. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_home,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomEnd = 24.dp,
            bottomStart = 8.dp,
        ),
        color = scheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(32.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = EaveCardShape,
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun dueStatusLabel(status: DueStatus): String = when (status) {
    DueStatus.NONE -> stringResource(R.string.component_due_none)
    DueStatus.SCHEDULED -> stringResource(R.string.component_due_scheduled)
    DueStatus.DUE_SOON -> stringResource(R.string.component_due_soon)
    DueStatus.OVERDUE -> stringResource(R.string.component_due_overdue)
}

@Composable
fun DueStatusPill(status: DueStatus, modifier: Modifier = Modifier) {
    val tone = when (status) {
        DueStatus.NONE -> PillTone.NEUTRAL
        DueStatus.SCHEDULED -> PillTone.NEUTRAL
        DueStatus.DUE_SOON -> PillTone.SOON
        DueStatus.OVERDUE -> PillTone.OVERDUE
    }
    StatusPill(text = dueStatusLabel(status), tone = tone, modifier = modifier)
}

@Composable
fun serviceKindLabel(kind: ServiceKind): String = when (kind) {
    ServiceKind.SERVICE -> stringResource(R.string.service_kind_service)
    ServiceKind.REPAIR -> stringResource(R.string.service_kind_repair)
    ServiceKind.FILTER_CHANGE -> stringResource(R.string.service_kind_filter_change)
    ServiceKind.INSPECTION -> stringResource(R.string.service_kind_inspection)
    ServiceKind.OTHER -> stringResource(R.string.service_kind_other)
}

/** Formats an optional ISO date for display, or an em dash when absent. */
fun formatIsoDate(iso: String?): String {
    val trimmed = iso?.trim().orEmpty()
    return if (trimmed.isEmpty()) "\u2014" else trimmed
}
