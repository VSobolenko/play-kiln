package com.gexetr.eavehomemaintenance.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gexetr.capability.core.CapabilityAvailability
import com.gexetr.eavehomemaintenance.domain.BillingService
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.AppSettings
import com.gexetr.eavehomemaintenance.domain.ThemeMode
import com.gexetr.eavehomemaintenance.ui.LocalAppContainer
import com.gexetr.eavehomemaintenance.ui.components.EaveTopBar
import com.gexetr.eavehomemaintenance.ui.review.InAppReview
import com.gexetr.eavehomemaintenance.ui.theme.PlayKilnTheme
import java.util.Locale
import org.xmlpull.v1.XmlPullParser

/**
 * The settings route: state wiring only, so the screen below stays a pure function of its arguments.
 */
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    billing: BillingService? = null,
    onOpenUnlock: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onDeletedAllData: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            store = LocalAppContainer.current.settings,
            billing = billing,
            ledger = LocalAppContainer.current.ledger,
            photos = LocalAppContainer.current.photos,
            reminders = LocalAppContainer.current.reminders,
        ),
    ),
) {
    val settings by viewModel.state.collectAsStateWithLifecycle()
    val billingBusy by viewModel.billingBusy.collectAsStateWithLifecycle()
    val billingMessage by viewModel.billingMessage.collectAsStateWithLifecycle()
    val deleting by viewModel.deleting.collectAsStateWithLifecycle()
    val fallbackUnlocked = remember { kotlinx.coroutines.flow.MutableStateFlow(false) }
    val fallbackAvailability = remember {
        kotlinx.coroutines.flow.MutableStateFlow(CapabilityAvailability.UNINITIALIZED)
    }
    val fallbackPrice = remember { kotlinx.coroutines.flow.MutableStateFlow<String?>(null) }
    val isUnlocked by (billing?.isUnlocked ?: fallbackUnlocked)
        .collectAsStateWithLifecycle(initialValue = false)
    val availability by (billing?.availability ?: fallbackAvailability)
        .collectAsStateWithLifecycle(initialValue = CapabilityAvailability.UNINITIALIZED)
    val priceLabel by (billing?.priceLabel ?: fallbackPrice)
        .collectAsStateWithLifecycle(initialValue = null)
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val reviewPrompter = LocalAppContainer.current.reviewPrompter
    var notificationsAllowed by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onThemeModeChange = viewModel::setThemeMode,
        onHapticsChange = viewModel::setHapticsEnabled,
        onConfirmBeforeDeleteChange = viewModel::setConfirmBeforeDelete,
        onDueSoonDaysChange = viewModel::setDueSoonDays,
        onRateApp = {
            if (activity != null) {
                InAppReview.requestReviewFromSettings(
                    activity = activity,
                    prompter = reviewPrompter,
                    scope = coroutineScope,
                )
            }
        },
        isUnlocked = isUnlocked,
        billingUnavailable = availability == CapabilityAvailability.FAILED ||
            availability == CapabilityAvailability.UNSUPPORTED,
        priceLabel = priceLabel,
        billingBusy = billingBusy,
        billingMessage = billingMessage,
        onRestorePurchase = viewModel::restorePurchase,
        onRetryBilling = viewModel::retryBilling,
        onOpenUnlock = onOpenUnlock,
        notificationsAllowed = notificationsAllowed,
        onOpenNotificationSettings = { openAppNotificationSettings(context) },
        deleting = deleting,
        onDeleteAllLocalData = {
            viewModel.deleteAllLocalData(onDone = onDeletedAllData)
        },
        onOpenAbout = onOpenAbout,
        modifier = modifier,
    )
}

/**
 * The settings surface: appearance, in-app language, behaviour, and Rate app (In-App Review).
 *
 * Language stays inside the app via [LanguagePickerDialog] + [applyAppLanguage] — never
 * `ACTION_APP_LOCALE_SETTINGS`. Rate uses Play's ReviewManager first; store listing is fallback only.
 *
 * Every preference here is read by app code outside this screen:
 * - `themeMode` drives the palette host in `MainActivity`;
 * - `hapticsEnabled` is hoisted to the shell and used for action feedback;
 * - `confirmBeforeDelete` gates destructive confirmations in asset, entry and reminder screens;
 * - `dueSoonDays` is the horizon those screens use to mark a service task due soon.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onConfirmBeforeDeleteChange: (Boolean) -> Unit,
    onDueSoonDaysChange: (Int) -> Unit,
    onRateApp: () -> Unit,
    modifier: Modifier = Modifier,
    isUnlocked: Boolean = false,
    billingUnavailable: Boolean = false,
    priceLabel: String? = null,
    billingBusy: Boolean = false,
    billingMessage: SettingsBillingMessage? = null,
    onRestorePurchase: () -> Unit = {},
    onRetryBilling: () -> Unit = {},
    onOpenUnlock: () -> Unit = {},
    notificationsAllowed: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
    deleting: Boolean = false,
    onDeleteAllLocalData: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
) {
    val context = LocalContext.current
    var languagePickerOpen by rememberSaveable { mutableStateOf(false) }
    var dueSoonPickerOpen by rememberSaveable { mutableStateOf(false) }
    var deleteAllDialogOpen by rememberSaveable { mutableStateOf(false) }

    val appliedTag = remember {
        AppCompatDelegate.getApplicationLocales().let { locales ->
            if (locales.isEmpty()) null else locales[0]?.toLanguageTag()
        }
    }
    val languageValue = appliedTag?.let { languageDisplayName(it) }
        ?: stringResource(R.string.settings_language_system)
    val dueSoonValue = dueSoonDaysLabel(settings.dueSoonDays)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            EaveTopBar(
                title = stringResource(R.string.settings_title),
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsPanel(title = stringResource(R.string.settings_appearance_header)) {
                Text(
                    text = stringResource(R.string.settings_theme_supporting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ThemeMode.entries.forEach { mode ->
                    ChoiceRow(
                        label = stringResource(mode.labelResource()),
                        selected = settings.themeMode == mode,
                        onSelect = { onThemeModeChange(mode) },
                    )
                }
            }

            SettingsPanel(title = stringResource(R.string.settings_language_header)) {
                ActionRow(
                    title = stringResource(R.string.settings_language_title),
                    supporting = stringResource(R.string.settings_language_summary),
                    value = languageValue,
                    onClick = { languagePickerOpen = true },
                )
            }

            SettingsPanel(title = stringResource(R.string.settings_behaviour_header)) {
                ToggleRow(
                    title = stringResource(R.string.settings_haptics_title),
                    supporting = stringResource(R.string.settings_haptics_summary),
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                )
                ToggleRow(
                    title = stringResource(R.string.settings_confirm_delete_title),
                    supporting = stringResource(R.string.settings_confirm_delete_summary),
                    checked = settings.confirmBeforeDelete,
                    onCheckedChange = onConfirmBeforeDeleteChange,
                )
                ActionRow(
                    title = stringResource(R.string.settings_due_soon_title),
                    supporting = stringResource(R.string.settings_due_soon_summary),
                    value = dueSoonValue,
                    onClick = { dueSoonPickerOpen = true },
                )
            }

            SettingsPanel(title = stringResource(R.string.settings_purchase_header)) {
                Text(
                    text = stringResource(
                        if (isUnlocked) {
                            R.string.settings_purchase_status_unlocked
                        } else {
                            R.string.settings_purchase_status_free
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!isUnlocked) {
                    Text(
                        text = priceLabel ?: stringResource(R.string.settings_purchase_price_unknown),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                billingMessage?.let { message ->
                    Text(
                        text = stringResource(message.labelResource()),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (
                            message == SettingsBillingMessage.RESTORE_FAILED ||
                            message == SettingsBillingMessage.RETRY_FAILED
                        ) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
                ActionRow(
                    title = stringResource(R.string.settings_purchase_restore_title),
                    supporting = stringResource(R.string.settings_purchase_restore_summary),
                    onClick = onRestorePurchase,
                    enabled = !billingBusy,
                )
                ActionRow(
                    title = stringResource(R.string.settings_purchase_retry_title),
                    supporting = stringResource(R.string.settings_purchase_retry_summary),
                    onClick = onRetryBilling,
                    enabled = !billingBusy,
                )
                if (!isUnlocked) {
                    ActionRow(
                        title = stringResource(R.string.settings_purchase_unlock_title),
                        supporting = stringResource(R.string.settings_purchase_unlock_summary),
                        onClick = onOpenUnlock,
                    )
                }
                if (billingUnavailable) {
                    Text(
                        text = stringResource(R.string.settings_purchase_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SettingsPanel(title = stringResource(R.string.settings_notifications_header)) {
                ActionRow(
                    title = stringResource(R.string.settings_notifications_open_title),
                    supporting = stringResource(
                        if (notificationsAllowed) {
                            R.string.settings_notifications_status_on
                        } else {
                            R.string.settings_notifications_status_off
                        },
                    ),
                    onClick = onOpenNotificationSettings,
                )
            }

            SettingsPanel(title = stringResource(R.string.settings_data_header)) {
                ActionRow(
                    title = stringResource(R.string.settings_delete_all_title),
                    supporting = stringResource(R.string.settings_delete_all_summary),
                    onClick = { if (!deleting) deleteAllDialogOpen = true },
                    enabled = !deleting,
                    destructive = true,
                )
            }

            SettingsPanel(title = stringResource(R.string.settings_about_header)) {
                ActionRow(
                    title = stringResource(R.string.settings_rate_title),
                    supporting = stringResource(R.string.settings_rate_summary),
                    onClick = onRateApp,
                )
                ActionRow(
                    title = stringResource(R.string.settings_about_row_title),
                    supporting = stringResource(R.string.settings_about_row_summary),
                    onClick = onOpenAbout,
                )
            }
        }
    }

    if (deleteAllDialogOpen) {
        DeleteAllLocalDataDialog(
            deleting = deleting,
            onConfirm = {
                deleteAllDialogOpen = false
                onDeleteAllLocalData()
            },
            onDismiss = { deleteAllDialogOpen = false },
        )
    }

    if (languagePickerOpen) {
        val declaredTags = remember(context) { declaredLanguageTags(context) }
        LanguagePickerDialog(
            declaredTags = declaredTags,
            appliedTag = appliedTag,
            onSelect = { tag ->
                languagePickerOpen = false
                applyAppLanguage(tag)
            },
            onDismiss = { languagePickerOpen = false },
        )
    }

    if (dueSoonPickerOpen) {
        DueSoonPickerDialog(
            selectedDays = settings.dueSoonDays,
            onSelect = { days ->
                dueSoonPickerOpen = false
                onDueSoonDaysChange(days)
            },
            onDismiss = { dueSoonPickerOpen = false },
        )
    }
}

@Composable
private fun SettingsPanel(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            content()
        }
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    supporting: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    supporting: String,
    onClick: () -> Unit,
    value: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = if (destructive) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DeleteAllLocalDataDialog(
    deleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!deleting) onDismiss() },
        title = { Text(text = stringResource(R.string.settings_delete_all_confirm_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_delete_all_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !deleting,
            ) {
                Text(
                    text = stringResource(R.string.settings_delete_all_confirm_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deleting) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun SettingsBillingMessage.labelResource(): Int = when (this) {
    SettingsBillingMessage.RESTORED -> R.string.settings_purchase_message_restored
    SettingsBillingMessage.NOTHING_TO_RESTORE -> R.string.settings_purchase_message_none
    SettingsBillingMessage.RESTORE_FAILED -> R.string.settings_purchase_message_failed
    SettingsBillingMessage.RETRY_FAILED -> R.string.settings_purchase_message_retry_failed
}

/** Opens this app's system notification settings page (API 26+ supports the app-specific page). */
internal fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
private fun LanguagePickerDialog(
    declaredTags: List<String>,
    appliedTag: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.settings_language_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                LanguageOptionRow(
                    label = stringResource(R.string.settings_language_system),
                    selected = appliedTag == null,
                    onClick = { onSelect(null) },
                )
                for (tag in declaredTags) {
                    LanguageOptionRow(
                        label = languageDisplayName(tag),
                        selected = appliedTag == tag,
                        onClick = { onSelect(tag) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun DueSoonPickerDialog(
    selectedDays: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.settings_due_soon_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                for (days in DueSoonOptions) {
                    LanguageOptionRow(
                        label = stringResource(dueSoonOptionResource(days)),
                        selected = selectedDays == days,
                        onClick = { onSelect(days) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun LanguageOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun dueSoonDaysLabel(days: Int): String = when (days) {
    in DueSoonOptions -> stringResource(dueSoonOptionResource(days))
    else -> stringResource(R.string.settings_due_soon_days_value, days)
}

private fun dueSoonOptionResource(days: Int): Int = when (days) {
    7 -> R.string.settings_due_soon_option_7
    14 -> R.string.settings_due_soon_option_14
    else -> R.string.settings_due_soon_option_30
}

private val DueSoonOptions: List<Int> = listOf(7, 14, 30)

private fun ThemeMode.labelResource(): Int = when (this) {
    ThemeMode.FOLLOW_SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

/**
 * Switches the app's own language without leaving the app.
 *
 * Null means follow the phone. AppCompat is the published backport; on Android 13+ it writes the
 * same framework store the system would. The system settings screen is deliberately not opened.
 */
internal fun applyAppLanguage(languageTag: String?) {
    val locales = if (languageTag == null) {
        LocaleListCompat.getEmptyLocaleList()
    } else {
        LocaleListCompat.forLanguageTags(languageTag)
    }
    AppCompatDelegate.setApplicationLocales(locales)
}

/** Language tags from `res/xml/locales_config.xml` — the picker's data, not a system localeConfig. */
private fun declaredLanguageTags(context: Context): List<String> {
    return runCatching {
        val parser = context.resources.getXml(R.xml.locales_config)
        val tags = mutableListOf<String>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name != LOCALE_TAG) continue
            val tag = parser.getAttributeValue(ANDROID_NAMESPACE, LOCALE_NAME_ATTRIBUTE)
                ?: parser.getAttributeValue(null, LOCALE_NAME_ATTRIBUTE)
            if (!tag.isNullOrBlank()) tags.add(tag)
        }
        parser.close()
        tags
    }.getOrDefault(emptyList())
}

private fun languageDisplayName(tag: String): String {
    val locale = Locale.forLanguageTag(tag)
    return locale.getDisplayName(locale).replaceFirstChar { first -> first.titlecase(locale) }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is android.content.ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private const val ANDROID_NAMESPACE: String = "http://schemas.android.com/apk/res/android"
private const val LOCALE_TAG: String = "locale"
private const val LOCALE_NAME_ATTRIBUTE: String = "name"

@Preview(name = "Settings light", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun SettingsScreenLightPreview() {
    PlayKilnTheme(darkTheme = false) {
        SettingsScreen(
            settings = AppSettings(),
            onBack = {},
            onThemeModeChange = {},
            onHapticsChange = {},
            onConfirmBeforeDeleteChange = {},
            onDueSoonDaysChange = {},
            onRateApp = {},
        )
    }
}

@Preview(name = "Settings dark", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun SettingsScreenDarkPreview() {
    PlayKilnTheme(darkTheme = true) {
        SettingsScreen(
            settings = AppSettings(
                themeMode = ThemeMode.DARK,
                hapticsEnabled = false,
                confirmBeforeDelete = false,
                dueSoonDays = 14,
            ),
            onBack = {},
            onThemeModeChange = {},
            onHapticsChange = {},
            onConfirmBeforeDeleteChange = {},
            onDueSoonDaysChange = {},
            onRateApp = {},
        )
    }
}
