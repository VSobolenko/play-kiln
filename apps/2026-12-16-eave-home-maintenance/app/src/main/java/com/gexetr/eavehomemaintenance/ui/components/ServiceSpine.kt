package com.gexetr.eavehomemaintenance.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.ServiceEntry
import com.gexetr.eavehomemaintenance.domain.ServiceKind
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

/**
 * A service-history timeline: a vertical spine in the primary tonal role with a node per record and
 * a fold-out card for each entry. Entries are shown in the order given; an empty list draws nothing.
 */
@Composable
fun ServiceSpine(
    entries: List<ServiceEntry>,
    modifier: Modifier = Modifier,
    onEntryClick: (ServiceEntry) -> Unit = {},
) {
    if (entries.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        entries.forEachIndexed { index, entry ->
            key(entry.id) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    SpineRail(isLast = index == entries.lastIndex)
                    ServiceSpineItem(
                        entry = entry,
                        onClick = { onEntryClick(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SpineRail(isLast: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .width(24.dp)
            .fillMaxHeight(),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxHeight()
                .padding(bottom = if (isLast) 20.dp else 0.dp)
                .width(2.dp)
                .background(scheme.primaryContainer),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 17.dp)
                .size(14.dp)
                .background(scheme.primary, CircleShape)
                .border(2.dp, scheme.surface, CircleShape),
        )
    }
}

@Composable
private fun RowScope.ServiceSpineItem(
    entry: ServiceEntry,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val kindLabel = serviceKindLabel(entry.kind)
    val openLabel = stringResource(R.string.component_open_entry)
    val kindTone = when (entry.kind) {
        ServiceKind.SERVICE -> PillTone.OK
        ServiceKind.REPAIR -> PillTone.ACCENT
        ServiceKind.FILTER_CHANGE -> PillTone.OK
        ServiceKind.INSPECTION -> PillTone.NEUTRAL
        ServiceKind.OTHER -> PillTone.NEUTRAL
    }
    val costText = entry.cost?.let { cost ->
        stringResource(R.string.component_cost_format, formatAmount(cost))
    }
    val metaText = listOf(entry.vendor.trim(), costText.orEmpty())
        .filter { it.isNotEmpty() }
        .joinToString(" \u00B7 ")

    Surface(
        modifier = Modifier
            .weight(1f)
            .padding(start = 8.dp, bottom = 14.dp)
            .heightIn(min = 48.dp)
            .semantics { stateDescription = kindLabel }
            .clickable(
                onClickLabel = openLabel,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomEnd = 18.dp,
            bottomStart = 4.dp,
        ),
        color = scheme.surface,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.32f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatIsoDate(entry.date),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = kindLabel, tone = kindTone)
            }
            if (metaText.isNotEmpty()) {
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                )
            }
            if (entry.note.isNotBlank()) {
                Text(
                    text = entry.note.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (!entry.receiptPhotoRef.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_photo),
                        contentDescription = stringResource(R.string.component_receipt_icon),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.component_receipt_photo),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun formatAmount(value: Double): String {
    val format = DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance())
    return format.format(value)
}
