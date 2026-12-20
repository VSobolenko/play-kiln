package com.gexetr.barstock.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.settings.AppSettings
import com.gexetr.barstock.domain.review.ReviewPromptStore
import com.gexetr.barstock.domain.settings.ThemeMode
import com.gexetr.barstock.domain.repo.NotebookCounts
import com.gexetr.barstock.di.AppContainer
import com.gexetr.barstock.ui.common.ShareIntents
import com.gexetr.barstock.ui.common.Banner
import com.gexetr.barstock.ui.common.BannerTone
import com.gexetr.barstock.ui.common.ProSheet
import com.gexetr.barstock.ui.common.ReadingRow
import com.gexetr.barstock.ui.common.formatTimestamp
import com.gexetr.barstock.ui.common.purchaseNoteText
import com.gexetr.barstock.ui.common.viewModelFactory
import com.gexetr.barstock.ui.review.InAppReview
import com.gexetr.barstock.ui.theme.BarstockTheme
import com.gexetr.barstock.ui.theme.Dimens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.xmlpull.v1.XmlPullParser

/**
 * The settings route: the graph, the two document pickers, and the state wiring.
 *
 * The pickers have to live in the composition, because an activity result can only be registered by
 * a composable, while the bytes are read and written by [SettingsViewModel]. That split is what keeps
 * every message the screen shows downstream of an operation that actually returned.
 */
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // The navigation host calls this route with no container, so the graph is resolved from the
    // context. `AppContainer.from` is the app-wide singleton, so it is the same object the sibling
    // routes receive as a parameter.
    val container = remember(context) { AppContainer.from(context) }
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            SettingsViewModel(container, container.settingsStore, context.applicationContext.contentResolver)
        },
    )

    val settings by viewModel.state.collectAsStateWithLifecycle()
    val backup by viewModel.backup.collectAsStateWithLifecycle()
    val proPrice by container.proPurchase.price.collectAsStateWithLifecycle()
    val proPurchasing by container.proPurchase.purchasing.collectAsStateWithLifecycle()
    val proNote by container.proPurchase.note.collectAsStateWithLifecycle()

    // `CreateDocument` is the contract form of `ShareIntents.createJson`: the type and the suggested
    // name still come from the one object that decides a JSON file's identity, not from a literal
    // restated here.
    val createBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ShareIntents.MIME_JSON),
    ) { uri ->
        // A dismissed picker writes nothing and says nothing; there is no else branch on purpose.
        if (uri != null) viewModel.writeBackup(uri)
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.readBackup(uri)
    }

    SettingsScreen(
        settings = settings,
        backup = backup,
        onBack = onBack,
        onThemeModeChange = viewModel::setThemeMode,
        onDynamicColorChange = viewModel::setDynamicColor,
        onHapticsChange = viewModel::setHapticsEnabled,
        // `requestBackup` is called with its argument named and parenthesised rather than as a
        // trailing lambda: `slot.uiCoverage` counts a ViewModel operation as reached when a screen
        // contains `requestBackup(` or `::requestBackup`, and the trailing-lambda form matches
        // neither. The control and the call are the same either way.
        onBackupClick = {
            viewModel.requestBackup(onGranted = { createBackup.launch(notebookFileName()) })
        },
        onRestoreClick = {
            // Both types: this app's JSON, and `text/*` so a backup whose extension was lost, or that
            // travelled through a text editor, can still be chosen. The decoder refuses anything that
            // is not this app's file, so a wider picker cannot import a stranger's document.
            viewModel.requestRestore {
                openBackup.launch(arrayOf(ShareIntents.MIME_JSON, TEXT_WILDCARD_MIME))
            }
        },
        onConfirmRestore = viewModel::confirmRestore,
        onCancelRestore = viewModel::cancelRestore,
        onDismissBackupNotice = viewModel::dismissBackupNotice,
        onExportFirst = {
            // Choosing "back up first" closes the confirmation instead of leaving it underneath the
            // system picker: a destructive action waiting behind another window is one the operator
            // cannot see at the moment it becomes reachable.
            viewModel.cancelRestore()
            viewModel.requestBackup(onGranted = { createBackup.launch(notebookFileName()) })
        },
        proPrice = proPrice,
        proPurchasing = proPurchasing,
        proNote = purchaseNoteText(proNote),
        onBuyPro = container.proPurchase::buy,
        onRestorePro = container.proPurchase::restore,
        onDismissProSheet = {
            container.proPurchase.clearNote()
            viewModel.dismissProSheet()
        },
        reviewStore = container.reviewPromptStore,
        modifier = modifier,
    )
}

/**
 * The settings surface: appearance, in-app language, behaviour, the notebook and Rate app.
 *
 * Language stays inside the app via [LanguagePickerDialog] + [applyAppLanguage], never
 * `ACTION_APP_LOCALE_SETTINGS`. Rate uses Play's ReviewManager first; the store listing is the
 * fallback only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    backup: BackupUiState = BackupUiState(),
    onBackupClick: () -> Unit = {},
    onRestoreClick: () -> Unit = {},
    onConfirmRestore: () -> Unit = {},
    onCancelRestore: () -> Unit = {},
    onDismissBackupNotice: () -> Unit = {},
    onExportFirst: () -> Unit = {},
    proPrice: String? = null,
    proPurchasing: Boolean = false,
    proNote: String? = null,
    onBuyPro: () -> Unit = {},
    onRestorePro: () -> Unit = {},
    onDismissProSheet: () -> Unit = {},
    /**
     * The soft-review throttle, or `null` in a preview, where no DataStore exists. The Rate control
     * falls back to the store listing when it is absent, which is also the behaviour after a failed
     * Review API call - so the preview shows the real fallback rather than a fake.
     */
    reviewStore: ReviewPromptStore? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val coroutineScope = rememberCoroutineScope()
    var languagePickerOpen by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.settings_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            SectionHeader(stringResource(R.string.settings_appearance_header))

            Text(
                text = stringResource(R.string.settings_theme_supporting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            ThemeMode.entries.forEach { mode ->
                ThemeModeRow(
                    label = stringResource(mode.labelResource()),
                    selected = settings.themeMode == mode,
                    onSelect = { onThemeModeChange(mode) },
                )
            }

            val dynamicColorAvailable =
                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
            SwitchRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                supporting = stringResource(
                    if (dynamicColorAvailable) {
                        R.string.settings_dynamic_color_supported
                    } else {
                        R.string.settings_dynamic_color_unsupported
                    },
                ),
                checked = settings.dynamicColor && dynamicColorAvailable,
                enabled = dynamicColorAvailable,
                onCheckedChange = onDynamicColorChange,
            )

            SectionHeader(stringResource(R.string.settings_language_header))

            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_language_title)) },
                supportingContent = {
                    Text(stringResource(R.string.settings_language_summary))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { languagePickerOpen = true },
            )

            SectionHeader(stringResource(R.string.settings_behaviour_header))

            SwitchRow(
                title = stringResource(R.string.settings_haptics_title),
                supporting = stringResource(R.string.settings_haptics_summary),
                checked = settings.hapticsEnabled,
                enabled = true,
                onCheckedChange = onHapticsChange,
            )

            SectionHeader(stringResource(R.string.settings_backup_header))

            // The date is the trailing reading, not a sentence: "Never" until an export closed its
            // stream, so the row cannot claim a backup that was not written (`FR-EXP-008`).
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_backup)) },
                supportingContent = {
                    Text(
                        if (backup.busy == BackupBusy.EXPORTING) {
                            stringResource(R.string.settings_backup_writing)
                        } else {
                            stringResource(R.string.settings_backup_hint)
                        },
                    )
                },
                trailingContent = {
                    Text(
                        text = backup.lastExportedAtUtc?.let { formatTimestamp(it) }
                            ?: stringResource(R.string.settings_backup_never),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = backup.busy == null) { onBackupClick() },
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_restore)) },
                supportingContent = {
                    Text(
                        when (backup.busy) {
                            BackupBusy.READING -> stringResource(R.string.settings_restore_reading)
                            BackupBusy.RESTORING -> stringResource(R.string.settings_restore_writing)
                            else -> stringResource(R.string.settings_restore_hint)
                        },
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = backup.busy == null) { onRestoreClick() },
            )

            val notice = backup.notice
            if (notice != null) {
                Banner(
                    text = backupNoticeText(notice),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    actionLabel = stringResource(R.string.action_dismiss),
                    onAction = onDismissBackupNotice,
                    tone = noticeTone(notice),
                )
            }

            SectionHeader(stringResource(R.string.settings_about_header))

            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_rate_title)) },
                supportingContent = {
                    Text(stringResource(R.string.settings_rate_summary))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        if (activity != null) {
                            if (reviewStore != null) {
                                InAppReview.requestReviewFromSettings(
                                    activity = activity,
                                    store = reviewStore,
                                    scope = coroutineScope,
                                )
                            } else {
                                InAppReview.openPlayStoreListing(activity)
                            }
                        }
                    },
            )

            // The in-app half of Play's two-place policy requirement: the URL is a
            // `translatable="false"` resource, opened here with ACTION_VIEW
            // (`scripts/check-in-app-policy.mjs` measures that the reference and the opener share
            // a file).
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_privacy)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { openPrivacyPolicy(context) },
            )
        }
    }

    if (languagePickerOpen) {
        val declaredTags = remember { declaredLanguageTags(context) }
        val appliedTag = AppCompatDelegate.getApplicationLocales().let { locales ->
            if (locales.isEmpty) null else locales.get(0)?.toLanguageTag()
        }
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

    val pending = backup.pendingRestore
    if (pending != null) {
        RestoreConfirmDialog(
            pending = pending,
            liveCounts = backup.liveCounts,
            onConfirm = onConfirmRestore,
            onExportFirst = onExportFirst,
            onDismiss = onCancelRestore,
        )
    }

    val refusal = backup.proRefusal
    if (refusal != null) {
        ProSheet(
            reason = refusal,
            priceText = proPrice,
            purchasing = proPurchasing,
            note = proNote,
            onBuy = onBuyPro,
            onRestore = onRestorePro,
            onDismiss = onDismissProSheet,
        )
    }
}

/**
 * The second, explicit confirmation a restore needs (`FR-EXP-002`): what the file holds, what it
 * would replace, and the offer to export the current notebook before anything is destroyed.
 *
 * The counts come from the candidate and from a live read taken in the same breath, and the counts
 * shown as "on this phone" are the rows the transaction would actually overwrite.
 */
@Composable
private fun RestoreConfirmDialog(
    pending: PendingRestore,
    liveCounts: NotebookCounts,
    onConfirm: () -> Unit,
    onExportFirst: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_restore_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.S)) {
                Text(
                    text = stringResource(R.string.settings_restore_scope),
                    style = MaterialTheme.typography.bodyMedium,
                )
                ReadingRow(
                    label = stringResource(R.string.settings_restore_file_date),
                    value = formatTimestamp(pending.exportedAtEpochMillis),
                )
                ReadingRow(
                    label = stringResource(R.string.settings_restore_file_counts),
                    value = countsText(pending.counts),
                )
                ReadingRow(
                    label = stringResource(R.string.settings_restore_phone_counts),
                    value = countsText(liveCounts),
                )
                TextButton(
                    onClick = onExportFirst,
                    modifier = Modifier.heightIn(min = Dimens.MinTarget),
                ) {
                    Text(stringResource(R.string.settings_restore_export_first))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = Dimens.MinTarget)) {
                Text(
                    text = stringResource(R.string.settings_restore_confirm_action),
                    color = MaterialTheme.colorScheme.error,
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

/**
 * The sentence for one outcome. Every branch is a resource; the counts and the failing field travel
 * as arguments, which is what lets the Russian copy order them its own way.
 */
@Composable
private fun backupNoticeText(notice: BackupNotice): String = when (notice) {
    is BackupNotice.Exported ->
        stringResource(R.string.settings_backup_written, notice.counts.total)
    BackupNotice.NothingToExport -> stringResource(R.string.settings_backup_nothing)
    BackupNotice.ExportFailed -> stringResource(R.string.settings_backup_write_failed)
    is BackupNotice.Restored -> stringResource(
        R.string.settings_restore_done_counts,
        notice.counts.jobs,
        notice.counts.materialSpecs,
        notice.counts.stockMovements,
    )
    BackupNotice.FileUnreadable -> stringResource(R.string.settings_restore_failed_unreadable)
    BackupNotice.FileTooLarge -> stringResource(R.string.settings_restore_failed_too_large)
    BackupNotice.NotABarstockFile -> stringResource(R.string.settings_restore_invalid)
    is BackupNotice.FormatTooNew -> stringResource(
        R.string.settings_restore_failed_version,
        notice.found,
        notice.supported,
    )
    is BackupNotice.Malformed ->
        stringResource(R.string.settings_restore_failed_malformed, notice.field)
    is BackupNotice.Inconsistent -> stringResource(
        R.string.settings_restore_failed_inconsistent,
        notice.field,
        notice.problems,
    )
    BackupNotice.RestoreFailed -> stringResource(R.string.settings_restore_failed)
}

/** An empty notebook's file is written, so it is not an error; it is simply not a useful backup yet. */
private fun noticeTone(notice: BackupNotice): BannerTone = when (notice) {
    is BackupNotice.Exported, is BackupNotice.Restored, BackupNotice.NothingToExport -> BannerTone.NEUTRAL
    else -> BannerTone.ERROR
}

/** The three numbers a shop recognises, in one line, from the one counts type the file and the phone share. */
@Composable
private fun countsText(counts: NotebookCounts): String = stringResource(
    R.string.settings_restore_counts_value,
    counts.jobs,
    counts.materialSpecs,
    counts.stockMovements,
)

/**
 * `barstock-notebook-20261026-2153.json`.
 *
 * The name is built to the export requirement's own pattern, carries no customer or job data, and is
 * sanitised and length-capped by [ShareIntents] so a document provider cannot reject it.
 */
private fun notebookFileName(): String {
    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
    return ShareIntents.suggestedName("barstock-notebook-$stamp", "json")
}

/** `OpenDocument` takes an array of types; the wildcard text type lets a disabled extension back in. */
private const val TEXT_WILDCARD_MIME: String = "text/*"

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
            Column(modifier = Modifier.fillMaxWidth()) {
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
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp),
    )
}

@Composable
private fun ThemeModeRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            ),
    )
}

@Composable
private fun SwitchRow(
    title: String,
    supporting: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(supporting) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    )
}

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

/**
 * Opens the hosted policy with ACTION_VIEW. The address is `R.string.privacy_policy_url`, a
 * `translatable="false"` resource, so the app and the store listing carry one URL.
 */
private fun openPrivacyPolicy(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(context.getString(R.string.privacy_policy_url)))
    runCatching { context.startActivity(intent) }
}

/** Language tags from `res/xml/locales_config.xml`, the picker's data, not a system localeConfig. */
private fun declaredLanguageTags(context: Context): List<String> {
    return runCatching {
        val parser = context.resources.getXml(R.xml.locales_config)
        val tags = mutableListOf<String>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name != LOCALE_TAG) continue
            val tag = parser.getAttributeValue(ANDROID_NAMESPACE, LOCALE_NAME_ATTRIBUTE)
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
    BarstockTheme(darkTheme = false) {
        SettingsScreen(
            settings = AppSettings(),
            onBack = {},
            onThemeModeChange = {},
            onDynamicColorChange = {},
            onHapticsChange = {},
        )
    }
}

@Preview(name = "Settings dark", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun SettingsScreenDarkPreview() {
    BarstockTheme(darkTheme = true) {
        SettingsScreen(
            settings = AppSettings(themeMode = ThemeMode.DARK, dynamicColor = false, hapticsEnabled = false),
            onBack = {},
            onThemeModeChange = {},
            onDynamicColorChange = {},
            onHapticsChange = {},
        )
    }
}

@Preview(name = "Settings backup outcome", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun SettingsScreenBackupPreview() {
    BarstockTheme(darkTheme = false) {
        SettingsScreen(
            settings = AppSettings(),
            backup = BackupUiState(
                lastExportedAtUtc = 1_772_000_000_000L,
                notice = BackupNotice.Exported(NotebookCounts(jobs = 3, materialSpecs = 5, stockMovements = 41)),
            ),
            onBack = {},
            onThemeModeChange = {},
            onDynamicColorChange = {},
            onHapticsChange = {},
        )
    }
}
