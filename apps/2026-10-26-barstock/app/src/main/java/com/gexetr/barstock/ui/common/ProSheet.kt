package com.gexetr.barstock.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.pro.RefusalReason
import com.gexetr.barstock.ui.theme.Dimens

/**
 * The paywall. It opens only at an action the policy refused, never on the first-run path, and it
 * never shows an amount Play did not return this session (annex A §A.10, annex B §B.15.2).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProSheet(
    reason: RefusalReason,
    priceText: String?,
    purchasing: Boolean,
    note: String?,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.XL),
            verticalArrangement = Arrangement.spacedBy(Dimens.M),
        ) {
            Text(text = stringResource(R.string.pro_sheet_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = when (reason) {
                    RefusalReason.JOB_LIMIT_REACHED -> stringResource(
                        R.string.jobs_limit_reached_body,
                        com.gexetr.barstock.domain.pro.ProPolicy.FREE_ACTIVE_JOB_LIMIT,
                    )
                    RefusalReason.OFFLINE_UNKNOWN -> stringResource(R.string.pro_offline_body)
                    RefusalReason.PRICE_UNAVAILABLE -> stringResource(R.string.pro_unavailable)
                    RefusalReason.NEEDS_PRO -> stringResource(R.string.pro_sheet_body)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(
                R.string.pro_feature_jobs,
                R.string.pro_feature_inventory,
                R.string.pro_feature_ticket,
                R.string.pro_feature_csv,
                R.string.pro_feature_backup,
                R.string.pro_feature_qr,
                R.string.pro_feature_stocktake,
                R.string.pro_feature_branding,
            ).forEach { feature ->
                Text(text = stringResource(feature), style = MaterialTheme.typography.bodyMedium)
            }
            if (note != null) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(Dimens.XS))
            Button(
                onClick = onBuy,
                enabled = priceText != null && !purchasing,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.MinTarget),
            ) {
                Text(
                    text = if (priceText != null) {
                        stringResource(R.string.pro_buy_price, priceText)
                    } else {
                        stringResource(R.string.pro_price_unavailable)
                    },
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onRestore, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                    Text(stringResource(R.string.pro_restore))
                }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                    Text(stringResource(R.string.action_not_now))
                }
            }
            Text(
                text = stringResource(R.string.pro_free_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
