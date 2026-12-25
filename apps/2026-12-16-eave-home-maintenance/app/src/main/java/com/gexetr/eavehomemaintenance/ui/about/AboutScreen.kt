package com.gexetr.eavehomemaintenance.ui.about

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gexetr.eavehomemaintenance.BuildConfig
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.ui.components.BrandWordmark
import com.gexetr.eavehomemaintenance.ui.components.EaveCardShape
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import kotlinx.coroutines.launch

/**
 * About Eave: what the app is, what it records, where the data lives, and the hosted privacy policy.
 *
 * The description is deliberately truthful: an offline ledger with no account and no server, paid
 * for once. It does not claim cloud sync, ads, or anything the build does not do. The privacy policy
 * URL is a default-locale string resource (`R.string.privacy_policy_url`) opened through the
 * platform `LocalUriHandler` (`ACTION_VIEW`) from this file — the in-app half of Play's requirement,
 * beside the same URL on the store listing.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val policyUrl = stringResource(R.string.privacy_policy_url)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val openFailedMessage = stringResource(R.string.about_privacy_policy_open_failed)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            EaveTopBar(
                title = stringResource(R.string.about_title),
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
            AboutHeroPanel()

            AboutSection(title = stringResource(R.string.about_what_heading)) {
                AboutFeatureRow(
                    iconRes = R.drawable.ic_wrench,
                    title = stringResource(R.string.about_feature_assets_title),
                    body = stringResource(R.string.about_feature_assets_body),
                )
                AboutFeatureRow(
                    iconRes = R.drawable.ic_history,
                    title = stringResource(R.string.about_feature_history_title),
                    body = stringResource(R.string.about_feature_history_body),
                )
                AboutFeatureRow(
                    iconRes = R.drawable.ic_reminder,
                    title = stringResource(R.string.about_feature_reminders_title),
                    body = stringResource(R.string.about_feature_reminders_body),
                )
                AboutFeatureRow(
                    iconRes = R.drawable.ic_export,
                    title = stringResource(R.string.about_feature_export_title),
                    body = stringResource(R.string.about_feature_export_body),
                )
            }

            AboutSection(title = stringResource(R.string.about_privacy_title)) {
                Text(
                    text = stringResource(R.string.about_privacy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        val opened = runCatching { uriHandler.openUri(policyUrl) }.isSuccess
                        if (!opened) {
                            scope.launch { snackbarHostState.showSnackbar(openFailedMessage) }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = EaveCardShape,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.about_privacy_policy_action),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun AboutHeroPanel() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = EaveCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BrandWordmark()
            Text(
                text = stringResource(R.string.about_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AboutSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun AboutFeatureRow(
    iconRes: Int,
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
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier
                    .padding(9.dp)
                    .size(20.dp),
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

@Preview(name = "About light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun AboutScreenLightPreview() {
    PlayKilnTheme(darkTheme = false) {
        AboutScreen(onBack = {})
    }
}

@Preview(name = "About dark", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun AboutScreenDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        AboutScreen(onBack = {})
    }
}
