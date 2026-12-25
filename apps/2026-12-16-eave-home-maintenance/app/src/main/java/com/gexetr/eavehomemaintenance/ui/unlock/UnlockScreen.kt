package com.gexetr.eavehomemaintenance.ui.unlock

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.BillingService
import com.gexetr.eavehomemaintenance.ui.components.BrandMark
import com.gexetr.eavehomemaintenance.ui.components.EaveCardShape
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme

/**
 * The one-time unlock route. The shell passes its shared [BillingService] so this screen and the
 * rest of the app observe the same entitlement.
 */
@Composable
fun UnlockRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    billing: BillingService? = null,
    viewModel: UnlockViewModel = viewModel(factory = UnlockViewModel.factory(billing)),
) {
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val priceLabel by viewModel.priceLabel.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    UnlockScreen(
        isUnlocked = isUnlocked,
        availability = availability,
        priceLabel = priceLabel,
        message = message,
        busy = busy,
        pending = pending,
        onPurchase = viewModel::purchase,
        onRestore = viewModel::restore,
        onRetry = viewModel::retry,
        onDismissMessage = viewModel::clearMessage,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * The paywall: one permanent unlock, one price, two actions (purchase and restore).
 *
 * The price shown is Play's localized label once it arrives and the string-resource fallback until
 * then. The purchase button stays disabled while the store is connecting or unavailable, and every
 * result is reported as text rather than implied — a failed or cancelled purchase never unlocks.
 */
@Composable
fun UnlockScreen(
    isUnlocked: Boolean,
    availability: CapabilityAvailability,
    priceLabel: String?,
    message: UnlockMessage?,
    busy: Boolean,
    onPurchase: () -> Unit,
    onRestore: () -> Unit,
    onDismissMessage: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    pending: Boolean = false,
) {
    val priceText = priceLabel ?: stringResource(R.string.unlock_price_fallback)
    val storeReady = availability == CapabilityAvailability.READY

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            EaveTopBar(
                title = stringResource(R.string.unlock_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UnlockHeroPanel(
                isUnlocked = isUnlocked,
                priceText = priceText,
            )

            if (isUnlocked) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = EaveCardShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.unlock_owned_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.unlock_owned_body),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            } else {
                UnlockFeatureList()

                if (pending) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = EaveCardShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.unlock_message_pending),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }

                if (message != null) {
                    UnlockMessagePanel(
                        message = message,
                        onDismiss = onDismissMessage,
                    )
                }

                if (availability == CapabilityAvailability.UNSUPPORTED ||
                    availability == CapabilityAvailability.FAILED
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = EaveCardShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.unlock_status_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = onRetry,
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = EaveCardShape,
                    ) {
                        Text(text = stringResource(R.string.unlock_retry_action))
                    }
                } else if (availability == CapabilityAvailability.UNINITIALIZED || busy) {
                    Text(
                        text = stringResource(R.string.unlock_busy),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = onPurchase,
                    enabled = !busy && storeReady,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = EaveCardShape,
                ) {
                    Text(
                        text = if (priceLabel != null) {
                            stringResource(R.string.unlock_purchase_action, priceLabel)
                        } else {
                            stringResource(R.string.unlock_purchase_action_no_price)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                OutlinedButton(
                    onClick = onRestore,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = EaveCardShape,
                ) {
                    Text(text = stringResource(R.string.unlock_restore_action))
                }

                Text(
                    text = stringResource(R.string.unlock_price_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun UnlockHeroPanel(
    isUnlocked: Boolean,
    priceText: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BrandMark(size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.unlock_hero_kicker),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.unlock_hero_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Text(
                text = stringResource(R.string.unlock_hero_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isUnlocked) {
                Surface(
                    shape = EaveCardShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.unlock_price_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = priceText,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockFeatureList() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            UnlockFeatureRow(
                title = stringResource(R.string.unlock_feature_assets_title),
                body = stringResource(R.string.unlock_feature_assets_body),
            )
            UnlockFeatureRow(
                title = stringResource(R.string.unlock_feature_photos_title),
                body = stringResource(R.string.unlock_feature_photos_body),
            )
            UnlockFeatureRow(
                title = stringResource(R.string.unlock_feature_reminders_title),
                body = stringResource(R.string.unlock_feature_reminders_body),
            )
            UnlockFeatureRow(
                title = stringResource(R.string.unlock_feature_export_title),
                body = stringResource(R.string.unlock_feature_export_body),
            )
        }
    }
}

@Composable
private fun UnlockFeatureRow(
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier
                    .padding(8.dp)
                    .size(18.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UnlockMessagePanel(
    message: UnlockMessage,
    onDismiss: () -> Unit,
) {
    val text = when (message) {
        UnlockMessage.Purchased -> stringResource(R.string.unlock_message_purchased)
        UnlockMessage.Restored -> stringResource(R.string.unlock_message_restored)
        UnlockMessage.NothingToRestore -> stringResource(R.string.unlock_message_nothing_to_restore)
        UnlockMessage.PurchaseFailed -> stringResource(R.string.unlock_message_purchase_failed)
        UnlockMessage.RestoreFailed -> stringResource(R.string.unlock_message_restore_failed)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.unlock_dismiss_action))
            }
        }
    }
}

@Preview(name = "Unlock light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun UnlockScreenLightPreview() {
    PlayKilnTheme(darkTheme = false) {
        UnlockScreen(
            isUnlocked = false,
            availability = CapabilityAvailability.READY,
            priceLabel = null,
            message = null,
            busy = false,
            onPurchase = {},
            onRestore = {},
            onDismissMessage = {},
            onBack = {},
        )
    }
}

@Preview(name = "Unlock owned dark", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun UnlockScreenDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        UnlockScreen(
            isUnlocked = true,
            availability = CapabilityAvailability.READY,
            priceLabel = null,
            message = null,
            busy = false,
            onPurchase = {},
            onRestore = {},
            onDismissMessage = {},
            onBack = {},
        )
    }
}
