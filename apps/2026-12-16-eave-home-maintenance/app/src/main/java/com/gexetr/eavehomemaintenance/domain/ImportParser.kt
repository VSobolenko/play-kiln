package com.gexetr.eavehomemaintenance.domain

import java.util.Locale
import java.util.UUID

/** Severity of an [ImportIssue]: errors reject a row/import; warnings are surfaced without blocking. */
enum class ImportIssueSeverity { ERROR, WARNING }

/**
 * Machine-readable import issue code. The parser never emits prose; the UI localizes each code
 * (with [ImportIssue.row] and [ImportIssue.detail] as placeholders/raw values).
 */
enum class ImportIssueCode {
    EMPTY_FILE,
    FILE_TOO_LARGE,
    TOO_MANY_ROWS,
    CSV_PARSE_ERROR,
    UNKNOWN_SECTION,
    UNKNOWN_COLUMN,
    DUPLICATE_COLUMN,
    MISSING_REQUIRED_COLUMN,
    MISSING_ASSET_NAME,
    MISSING_ASSET_NAME_ENTRY,
    DUPLICATE_ASSET,
    INVALID_INSTALL_DATE,
    INVALID_WARRANTY_END,
    INVALID_ARCHIVED_VALUE,
    INVALID_REMINDER_INTERVAL,
    INVALID_LAST_DONE_DATE,
    INVALID_NEXT_DUE_DATE,
    INVALID_ENABLED_VALUE,
    MISSING_SERVICE_DATE,
    INVALID_SERVICE_DATE,
    INVALID_COST,
    UNKNOWN_SERVICE_KIND,
    UNKNOWN_ASSET,
    UNSAFE_PHOTO_REF,
    PASTED_LINE_PARSE_ERROR,
}

/**
 * One typed import issue. [row] is the 1-based source record/line number when the issue belongs
 * to a row/line; [detail] holds the raw offending value or machine column identifier (never a
 * localized sentence).
 */
data class ImportIssue(
    val code: ImportIssueCode,
    val row: Int? = null,
    val detail: String? = null,
    val severity: ImportIssueSeverity = ImportIssueSeverity.ERROR,
)

/**
 * Outcome of a forgiving import. [home] is null when nothing parseable was found; [skipped] is the
 * number of row-level errors; [issues] carries every error and warning typed by [ImportIssueCode].
 */
data class ImportResult(
    val home: Home?,
    val assets: List<Asset>,
    val entries: List<ServiceEntry>,
    val skipped: Int,
    val issues: List<ImportIssue> = emptyList(),
) {
    val errors: List<ImportIssue> get() = issues.filter { it.severity == ImportIssueSeverity.ERROR }
    val warnings: List<ImportIssue> get() = issues.filter { it.severity == ImportIssueSeverity.WARNING }

    /**
     * Legacy compatibility property; new UI reads [issues] and localizes [ImportIssueCode].
     * Emits machine tokens (`CODE:row:detail`), never English prose.
     */
    @Deprecated("Use issues and localize ImportIssueCode", ReplaceWith("issues"))
    val skippedReasons: List<String>
        get() = issues.map { issue ->
            buildString {
                append(issue.code.name)
                issue.row?.let { append(':').append(it) }
                issue.detail?.takeIf { it.isNotBlank() }?.let { append(':').append(it) }
            }
        }
}

/**
 * Forgiving importer for two user entry paths: a structured CSV file (including the output of
 * [Csv.export]) and free-form pasted text.
 *
 * CSV rules:
 * - Recognises `# Assets`, `# Reminders` and `# Service entries` section markers (also Russian
 *   aliases), tolerates plain single-table text with or without a header row, and handles quoted
 *   fields/commas/newlines per RFC 4180. A UTF-8 BOM is stripped.
 * - Headers are resolved by English or Russian column aliases in any column order. Unknown columns
 *   produce an `UNKNOWN_COLUMN` warning; a missing required column produces a
 *   `MISSING_REQUIRED_COLUMN` error and skips that table's data. Data before any header in a
 *   section falls back to the legacy positional layout.
 * - All assets are attached to one freshly created [Home] (UUID id) labelled with `homeLabel`
 *   (falling back to the row's home value, then `Imported home`); no Home is created when zero
 *   assets parse.
 * - Invalid dates, invalid costs, duplicate asset names (lower-cased) and rows referencing an
 *   unknown asset are rejected with typed [ImportIssue]s rather than imported as garbage. Costs
 *   accept a decimal dot or comma; dates are ISO `yyyy-MM-dd`; an unsafe photo reference is
 *   dropped with an `UNSAFE_PHOTO_REF` warning.
 * - Reminders are linked to assets by name and restore `taskLabel`, `intervalMonths`,
 *   `lastDoneDate`, `nextDueDate` and `enabled`.
 * - Caps: [MAX_TEXT_CHARS] characters, [MAX_CSV_ROWS] CSV records and [MAX_PASTED_LINES] pasted
 *   lines; larger input is rejected with `FILE_TOO_LARGE` / `TOO_MANY_ROWS`.
 *
 * Pasted-text rules (see [parsePastedText]).
 */
object ImportParser {

    const val MAX_TEXT_CHARS: Int = 2_000_000
    const val MAX_CSV_ROWS: Int = 20_000
    const val MAX_PASTED_LINES: Int = 5_000
    const val MAX_INTERVAL_MONTHS: Int = 120
    private const val DEFAULT_HOME_LABEL: String = "Imported home"
    private const val DEFAULT_INTERVAL_LABEL: String = "Maintenance"

    /**
     * Parses CSV text. Never throws; malformed input degrades to typed issues and skipped rows.
     */
    fun parseCsv(text: String, homeLabel: String): ImportResult {
        if (text.length > MAX_TEXT_CHARS) {
            return fileFailure(ImportIssueCode.FILE_TOO_LARGE, text.length.toString())
        }
        val source = text.removePrefix("\uFEFF")
        if (source.isBlank()) {
            return ImportResult(
                home = null,
                assets = emptyList(),
                entries = emptyList(),
                skipped = 0,
                issues = listOf(ImportIssue(ImportIssueCode.EMPTY_FILE, severity = ImportIssueSeverity.WARNING)),
            )
        }
        val records = try {
            tokenizeCsv(source)
        } catch (t: Throwable) {
            return fileFailure(ImportIssueCode.CSV_PARSE_ERROR, t.message?.take(200))
        }
        if (records.isEmpty()) {
            return ImportResult(
                home = null,
                assets = emptyList(),
                entries = emptyList(),
                skipped = 0,
                issues = listOf(ImportIssue(ImportIssueCode.EMPTY_FILE, severity = ImportIssueSeverity.WARNING)),
            )
        }
        if (records.size > MAX_CSV_ROWS) {
            return fileFailure(ImportIssueCode.TOO_MANY_ROWS, records.size.toString())
        }

        val issues = mutableListOf<ImportIssue>()
        val assetRows = mutableListOf<RowWithColumns<AssetColumn>>()
        val reminderRows = mutableListOf<RowWithColumns<ReminderColumn>>()
        val entryRows = mutableListOf<RowWithColumns<EntryColumn>>()

        val hasSectionMarkers = records.any { markedSection(it) != null }
        var section: Section? = if (hasSectionMarkers) Section.ASSETS else null
        var assetCols: Map<AssetColumn, Int> = defaultAssetColumns()
        var reminderCols: Map<ReminderColumn, Int> = defaultReminderColumns()
        var entryCols: Map<EntryColumn, Int> = defaultEntryColumns()
        var assetValid = true
        var reminderValid = true
        var entryValid = true

        fun resetSection(target: Section) {
            when (target) {
                Section.ASSETS -> {
                    assetCols = defaultAssetColumns()
                    assetValid = true
                }
                Section.REMINDERS -> {
                    reminderCols = defaultReminderColumns()
                    reminderValid = true
                }
                Section.ENTRIES -> {
                    entryCols = defaultEntryColumns()
                    entryValid = true
                }
            }
        }

        for ((index, fields) in records.withIndex()) {
            val rowNumber = index + 1
            if (isBlankRecord(fields)) continue
            val marker = markedSection(fields)
            if (marker != null) {
                section = marker
                resetSection(marker)
                continue
            }
            val first = fields.firstOrNull()?.trim().orEmpty()
            if (first.startsWith("#")) {
                issues += ImportIssue(
                    code = ImportIssueCode.UNKNOWN_SECTION,
                    row = rowNumber,
                    detail = first,
                    severity = ImportIssueSeverity.WARNING,
                )
                continue
            }
            val header = headerKind(fields)
            if (header != null) {
                section = header
                when (header) {
                    Section.ASSETS -> {
                        val parsed = parseHeaderRow(
                            fields = fields,
                            aliases = ASSET_ALIASES,
                            required = listOf(AssetColumn.ASSET to "asset"),
                            rowNumber = rowNumber,
                            issues = issues,
                        )
                        assetCols = parsed.first
                        assetValid = parsed.second
                    }
                    Section.REMINDERS -> {
                        val parsed = parseHeaderRow(
                            fields = fields,
                            aliases = REMINDER_ALIASES,
                            required = listOf(
                                ReminderColumn.ASSET to "asset",
                                ReminderColumn.INTERVAL_MONTHS to "intervalMonths",
                            ),
                            rowNumber = rowNumber,
                            issues = issues,
                        )
                        reminderCols = parsed.first
                        reminderValid = parsed.second
                    }
                    Section.ENTRIES -> {
                        val parsed = parseHeaderRow(
                            fields = fields,
                            aliases = ENTRY_ALIASES,
                            required = listOf(
                                EntryColumn.ASSET to "asset",
                                EntryColumn.DATE to "date",
                            ),
                            rowNumber = rowNumber,
                            issues = issues,
                        )
                        entryCols = parsed.first
                        entryValid = parsed.second
                    }
                }
                continue
            }
            val activeSection = section ?: Section.ASSETS.also { section = it }
            when (activeSection) {
                Section.ASSETS -> if (assetValid) {
                    assetRows += RowWithColumns(rowNumber, fields, assetCols)
                }
                Section.REMINDERS -> if (reminderValid) {
                    reminderRows += RowWithColumns(rowNumber, fields, reminderCols)
                }
                Section.ENTRIES -> if (entryValid) {
                    entryRows += RowWithColumns(rowNumber, fields, entryCols)
                }
            }
        }

        val homeId = UUID.randomUUID().toString()
        val assets = mutableListOf<Asset>()
        val assetIdByName = mutableMapOf<String, String>()
        var firstHomeFromRow = ""

        for (row in assetRows) {
            val fields = row.fields
            val rowHome = row.value(AssetColumn.HOME).trim()
            if (firstHomeFromRow.isBlank() && rowHome.isNotBlank()) firstHomeFromRow = rowHome
            val assetName = row.value(AssetColumn.ASSET).trim()
            if (assetName.isBlank()) {
                issues += ImportIssue(ImportIssueCode.MISSING_ASSET_NAME, row.rowNumber)
                continue
            }
            val nameKey = assetName.lowercase(Locale.ROOT)
            if (assetIdByName.containsKey(nameKey)) {
                issues += ImportIssue(ImportIssueCode.DUPLICATE_ASSET, row.rowNumber, assetName)
                continue
            }
            val installRaw = row.value(AssetColumn.INSTALL_DATE).trim()
            val installDate = normalizeDateOrNull(installRaw)
            if (installRaw.isNotEmpty() && installDate == null) {
                issues += ImportIssue(ImportIssueCode.INVALID_INSTALL_DATE, row.rowNumber, installRaw)
                continue
            }
            val warrantyRaw = row.value(AssetColumn.WARRANTY_END).trim()
            val warrantyEnd = normalizeDateOrNull(warrantyRaw)
            if (warrantyRaw.isNotEmpty() && warrantyEnd == null) {
                issues += ImportIssue(ImportIssueCode.INVALID_WARRANTY_END, row.rowNumber, warrantyRaw)
                continue
            }
            val archivedRaw = row.value(AssetColumn.ARCHIVED).trim()
            val archived = if (archivedRaw.isEmpty()) {
                false
            } else {
                parseBoolean(archivedRaw) ?: run {
                    issues += ImportIssue(
                        code = ImportIssueCode.INVALID_ARCHIVED_VALUE,
                        row = row.rowNumber,
                        detail = archivedRaw,
                        severity = ImportIssueSeverity.WARNING,
                    )
                    false
                }
            }
            val assetId = UUID.randomUUID().toString()
            assets += Asset(
                id = assetId,
                homeId = homeId,
                name = assetName,
                typeLabel = row.value(AssetColumn.TYPE).trim(),
                make = row.value(AssetColumn.MAKE).trim(),
                model = row.value(AssetColumn.MODEL).trim(),
                serial = row.value(AssetColumn.SERIAL).trim(),
                installDate = installDate,
                warrantyEnd = warrantyEnd,
                location = row.value(AssetColumn.LOCATION).trim(),
                notes = row.value(AssetColumn.NOTES),
                archivedAt = if (archived) System.currentTimeMillis() else null,
            )
            assetIdByName[nameKey] = assetId
        }

        val intervalsByAsset = mutableMapOf<String, MutableList<ReminderInterval>>()
        for (row in reminderRows) {
            val assetNameRaw = row.value(ReminderColumn.ASSET).trim()
            if (assetNameRaw.isBlank()) {
                issues += ImportIssue(ImportIssueCode.MISSING_ASSET_NAME, row.rowNumber)
                continue
            }
            val assetId = assetIdByName[assetNameRaw.lowercase(Locale.ROOT)]
            if (assetId == null) {
                issues += ImportIssue(ImportIssueCode.UNKNOWN_ASSET, row.rowNumber, assetNameRaw)
                continue
            }
            val monthsRaw = row.value(ReminderColumn.INTERVAL_MONTHS).trim()
            val months = monthsRaw.toIntOrNull()
            if (months == null || months !in 1..MAX_INTERVAL_MONTHS) {
                issues += ImportIssue(ImportIssueCode.INVALID_REMINDER_INTERVAL, row.rowNumber, monthsRaw)
                continue
            }
            val lastDoneRaw = row.value(ReminderColumn.LAST_DONE_DATE).trim()
            val lastDone = normalizeDateOrNull(lastDoneRaw)
            if (lastDoneRaw.isNotEmpty() && lastDone == null) {
                issues += ImportIssue(ImportIssueCode.INVALID_LAST_DONE_DATE, row.rowNumber, lastDoneRaw)
                continue
            }
            val nextDueRaw = row.value(ReminderColumn.NEXT_DUE_DATE).trim()
            val nextDue = normalizeDateOrNull(nextDueRaw)
            if (nextDueRaw.isNotEmpty() && nextDue == null) {
                issues += ImportIssue(ImportIssueCode.INVALID_NEXT_DUE_DATE, row.rowNumber, nextDueRaw)
                continue
            }
            val enabledRaw = row.value(ReminderColumn.ENABLED).trim()
            val enabled = if (enabledRaw.isEmpty()) {
                true
            } else {
                parseBoolean(enabledRaw) ?: run {
                    issues += ImportIssue(
                        code = ImportIssueCode.INVALID_ENABLED_VALUE,
                        row = row.rowNumber,
                        detail = enabledRaw,
                        severity = ImportIssueSeverity.WARNING,
                    )
                    true
                }
            }
            val label = row.value(ReminderColumn.TASK_LABEL).trim().ifBlank { DEFAULT_INTERVAL_LABEL }
            intervalsByAsset.getOrPut(assetId) { mutableListOf() } += ReminderInterval(
                id = UUID.randomUUID().toString(),
                assetId = assetId,
                taskLabel = label,
                intervalMonths = months,
                lastDoneDate = lastDone,
                nextDueDate = nextDue,
                enabled = enabled,
            )
        }
        val assetsWithIntervals = assets.map { asset ->
            val intervals = intervalsByAsset[asset.id]
            if (intervals.isNullOrEmpty()) asset else asset.copy(intervals = intervals)
        }

        val entries = mutableListOf<ServiceEntry>()
        for (row in entryRows) {
            val assetNameRaw = row.value(EntryColumn.ASSET).trim()
            if (assetNameRaw.isBlank()) {
                issues += ImportIssue(ImportIssueCode.MISSING_ASSET_NAME_ENTRY, row.rowNumber)
                continue
            }
            val assetId = assetIdByName[assetNameRaw.lowercase(Locale.ROOT)]
            if (assetId == null) {
                issues += ImportIssue(ImportIssueCode.UNKNOWN_ASSET, row.rowNumber, assetNameRaw)
                continue
            }
            val dateRaw = row.value(EntryColumn.DATE).trim()
            if (dateRaw.isEmpty()) {
                issues += ImportIssue(ImportIssueCode.MISSING_SERVICE_DATE, row.rowNumber, assetNameRaw)
                continue
            }
            val date = normalizeDateOrNull(dateRaw)
            if (date == null) {
                issues += ImportIssue(ImportIssueCode.INVALID_SERVICE_DATE, row.rowNumber, dateRaw)
                continue
            }
            val kindRaw = row.value(EntryColumn.KIND).trim()
            val kind = parseServiceKind(kindRaw)
            if (kindRaw.isNotEmpty() && kind == null) {
                issues += ImportIssue(
                    code = ImportIssueCode.UNKNOWN_SERVICE_KIND,
                    row = row.rowNumber,
                    detail = kindRaw,
                    severity = ImportIssueSeverity.WARNING,
                )
            }
            val costRaw = row.value(EntryColumn.COST).trim()
            val cost = parseCost(costRaw)
            if (costRaw.isNotEmpty() && cost == null) {
                issues += ImportIssue(ImportIssueCode.INVALID_COST, row.rowNumber, costRaw)
                continue
            }
            var receipt = row.value(EntryColumn.RECEIPT_PHOTO).trim().ifEmpty { null }
            if (receipt != null && !PhotoRefs.isSafe(receipt)) {
                issues += ImportIssue(
                    code = ImportIssueCode.UNSAFE_PHOTO_REF,
                    row = row.rowNumber,
                    detail = receipt,
                    severity = ImportIssueSeverity.WARNING,
                )
                receipt = null
            }
            entries += ServiceEntry(
                id = UUID.randomUUID().toString(),
                assetId = assetId,
                date = date,
                kind = kind ?: if (kindRaw.isEmpty()) ServiceKind.SERVICE else ServiceKind.OTHER,
                cost = cost,
                vendor = row.value(EntryColumn.VENDOR).trim(),
                note = row.value(EntryColumn.NOTE),
                receiptPhotoRef = receipt,
            )
        }

        val home = if (assetsWithIntervals.isEmpty()) {
            null
        } else {
            val label = homeLabel.trim().ifBlank {
                firstHomeFromRow.ifBlank { DEFAULT_HOME_LABEL }
            }
            Home(id = homeId, label = label, createdAt = System.currentTimeMillis())
        }
        return ImportResult(
            home = home,
            assets = assetsWithIntervals,
            entries = entries,
            skipped = issues.count { it.severity == ImportIssueSeverity.ERROR && it.row != null },
            issues = issues.toList(),
        )
    }

    /**
     * Parses free-form pasted lines into assets under one new home.
     *
     * Accepted shapes (one asset per non-blank line):
     * - delimiter priority: `|`, tab, `;`, `,` (whichever character appears first in line order);
     * - field 1 is always the asset name;
     * - remaining tokens are classified:
     *   - ISO date (`yyyy-MM-dd`) -> install date (a second date becomes warranty end),
     *   - bare positive month count (`6`, `6 months`, `6mo`, 1..120) -> a maintenance interval,
     *   - everything else -> make/model (one token is split on first whitespace into make+model,
     *     two tokens are make and model, more tokens join the model).
     *
     * Blank/comment lines are ignored; errors are reported as typed [ImportIssue]s with the line
     * number and raw detail. Never throws.
     */
    fun parsePastedText(text: String, homeLabel: String): ImportResult {
        if (text.length > MAX_TEXT_CHARS) {
            return fileFailure(ImportIssueCode.FILE_TOO_LARGE, text.length.toString())
        }
        val lines = try {
            text.removePrefix("\uFEFF").split("\r\n", "\n", "\r")
        } catch (_: Throwable) {
            emptyList()
        }
        if (lines.size > MAX_PASTED_LINES) {
            return fileFailure(ImportIssueCode.TOO_MANY_ROWS, lines.size.toString())
        }
        if (lines.all { it.isBlank() }) {
            return ImportResult(
                home = null,
                assets = emptyList(),
                entries = emptyList(),
                skipped = 0,
                issues = listOf(ImportIssue(ImportIssueCode.EMPTY_FILE, severity = ImportIssueSeverity.WARNING)),
            )
        }

        val issues = mutableListOf<ImportIssue>()
        val homeId = UUID.randomUUID().toString()
        val assets = mutableListOf<Asset>()
        val seenNames = mutableSetOf<String>()

        for ((index, rawLine) in lines.withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val lineNumber = index + 1
            val parsed: Asset? = try {
                parsePastedLine(line, homeId)
            } catch (t: Throwable) {
                issues += ImportIssue(
                    code = ImportIssueCode.PASTED_LINE_PARSE_ERROR,
                    row = lineNumber,
                    detail = t.message?.take(200),
                )
                null
            }
            if (parsed == null) continue
            if (parsed.name.isBlank()) {
                issues += ImportIssue(ImportIssueCode.MISSING_ASSET_NAME, lineNumber)
                continue
            }
            val key = parsed.name.lowercase(Locale.ROOT)
            if (!seenNames.add(key)) {
                issues += ImportIssue(ImportIssueCode.DUPLICATE_ASSET, lineNumber, parsed.name)
                continue
            }
            assets += parsed
        }

        val home = if (assets.isEmpty()) {
            null
        } else {
            Home(
                id = homeId,
                label = homeLabel.trim().ifBlank { DEFAULT_HOME_LABEL },
                createdAt = System.currentTimeMillis(),
            )
        }
        return ImportResult(
            home = home,
            assets = assets,
            entries = emptyList(),
            skipped = issues.count { it.severity == ImportIssueSeverity.ERROR && it.row != null },
            issues = issues.toList(),
        )
    }

    private fun fileFailure(code: ImportIssueCode, detail: String?): ImportResult =
        ImportResult(
            home = null,
            assets = emptyList(),
            entries = emptyList(),
            skipped = 0,
            issues = listOf(ImportIssue(code = code, row = null, detail = detail)),
        )

    private fun parsePastedLine(line: String, homeId: String): Asset {
        val separator = when {
            line.contains('|') -> '|'
            line.contains('\t') -> '\t'
            line.contains(';') -> ';'
            line.contains(',') -> ','
            else -> null
        }
        val fields = if (separator == null) {
            listOf(line.trim())
        } else {
            line.split(separator).map { it.trim() }
        }
        val name = fields.firstOrNull().orEmpty().trim()
        if (name.isBlank()) return Asset(id = UUID.randomUUID().toString(), homeId = homeId, name = "", typeLabel = "")

        var installDate: String? = null
        var warrantyEnd: String? = null
        var intervalMonths: Int? = null
        val leftover = mutableListOf<String>()
        for (token in fields.drop(1).map { it.trim() }.filter { it.isNotEmpty() }) {
            val date = normalizeDateOrNull(token)
            if (date != null) {
                if (installDate == null) installDate = date else if (warrantyEnd == null) warrantyEnd = date
                continue
            }
            val months = parseMonthsToken(token)
            if (months != null && intervalMonths == null) {
                intervalMonths = months
                continue
            }
            leftover += token
        }

        val make: String
        val model: String
        when {
            leftover.isEmpty() -> {
                make = ""
                model = ""
            }
            leftover.size == 1 -> {
                val parts = leftover[0].split(Regex("\\s+"), limit = 2)
                make = parts.getOrNull(0).orEmpty()
                model = parts.getOrNull(1).orEmpty()
            }
            else -> {
                make = leftover[0]
                model = leftover.drop(1).joinToString(" ")
            }
        }

        val assetId = UUID.randomUUID().toString()
        val months = intervalMonths
        val intervals = if (months != null) {
            listOf(
                ReminderInterval(
                    id = UUID.randomUUID().toString(),
                    assetId = assetId,
                    taskLabel = DEFAULT_INTERVAL_LABEL,
                    intervalMonths = months,
                    lastDoneDate = null,
                ),
            )
        } else {
            emptyList()
        }
        return Asset(
            id = assetId,
            homeId = homeId,
            name = name,
            typeLabel = "",
            make = make,
            model = model,
            installDate = installDate,
            warrantyEnd = warrantyEnd,
            intervals = intervals,
        )
    }

    private fun parseMonthsToken(token: String): Int? {
        val match = MONTHS_REGEX.matchEntire(token.trim()) ?: return null
        val value = match.groupValues[1].toIntOrNull() ?: return null
        return value.takeIf { it in 1..MAX_INTERVAL_MONTHS }
    }

    private fun normalizeDateOrNull(raw: String): String? = DueDates.parseDate(raw)?.toString()

    /**
     * Locale-neutral cost parsing: accepts a decimal dot or comma (and spaces/NBSP grouping),
     * rejects non-finite, negative or non-numeric values. Returns null for blank or invalid input.
     */
    private fun parseCost(raw: String): Double? {
        if (raw.isBlank()) return null
        val cleaned = raw.replace("\u00A0", "").replace(" ", "")
        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> cleaned.replace(",", "")
            cleaned.contains(',') -> cleaned.replace(',', '.')
            else -> cleaned
        }
        val value = normalized.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value < 0.0) return null
        return value
    }

    private fun parseBoolean(raw: String): Boolean? =
        when (normalizeHeader(raw)) {
            "true", "1", "yes", "y", "да", "истина", "вкл", "включено" -> true
            "false", "0", "no", "n", "нет", "ложь", "выкл", "выключено" -> false
            else -> null
        }

    private fun parseServiceKind(raw: String): ServiceKind? {
        if (raw.isBlank()) return null
        val normalized = normalizeHeader(raw)
        ServiceKind.entries.firstOrNull { it.name.lowercase(Locale.ROOT) == normalized }?.let { return it }
        return when (normalized) {
            "обслуживание", "сервис" -> ServiceKind.SERVICE
            "ремонт" -> ServiceKind.REPAIR
            "заменафильтра", "фильтр", "замена фильтра" -> ServiceKind.FILTER_CHANGE
            "осмотр", "проверка", "инспекция" -> ServiceKind.INSPECTION
            "другое", "прочее" -> ServiceKind.OTHER
            else -> null
        }
    }

    private enum class Section { ASSETS, REMINDERS, ENTRIES }

    private enum class AssetColumn {
        HOME, ASSET, TYPE, MAKE, MODEL, SERIAL, INSTALL_DATE, WARRANTY_END, LOCATION, NOTES, ARCHIVED
    }

    private enum class ReminderColumn {
        ASSET, TASK_LABEL, INTERVAL_MONTHS, LAST_DONE_DATE, NEXT_DUE_DATE, ENABLED
    }

    private enum class EntryColumn {
        ASSET, DATE, KIND, COST, VENDOR, NOTE, RECEIPT_PHOTO
    }

    private data class RowWithColumns<T>(
        val rowNumber: Int,
        val fields: List<String>,
        val columns: Map<T, Int>,
    ) {
        fun value(column: T): String = columns[column]?.let { fields.getOrNull(it) }.orEmpty()
    }

    private fun defaultAssetColumns(): Map<AssetColumn, Int> = mapOf(
        AssetColumn.HOME to 0,
        AssetColumn.ASSET to 1,
        AssetColumn.TYPE to 2,
        AssetColumn.MAKE to 3,
        AssetColumn.MODEL to 4,
        AssetColumn.SERIAL to 5,
        AssetColumn.INSTALL_DATE to 6,
        AssetColumn.WARRANTY_END to 7,
        AssetColumn.LOCATION to 8,
        AssetColumn.NOTES to 9,
        AssetColumn.ARCHIVED to 10,
    )

    private fun defaultReminderColumns(): Map<ReminderColumn, Int> = mapOf(
        ReminderColumn.ASSET to 0,
        ReminderColumn.TASK_LABEL to 1,
        ReminderColumn.INTERVAL_MONTHS to 2,
        ReminderColumn.LAST_DONE_DATE to 3,
        ReminderColumn.NEXT_DUE_DATE to 4,
        ReminderColumn.ENABLED to 5,
    )

    private fun defaultEntryColumns(): Map<EntryColumn, Int> = mapOf(
        EntryColumn.ASSET to 0,
        EntryColumn.DATE to 1,
        EntryColumn.KIND to 2,
        EntryColumn.COST to 3,
        EntryColumn.VENDOR to 4,
        EntryColumn.NOTE to 5,
        EntryColumn.RECEIPT_PHOTO to 6,
    )

    private fun markedSection(fields: List<String>): Section? {
        val first = normalizeHeader(fields.firstOrNull().orEmpty())
        return when (first) {
            "#assets", "#активы", "#имущество" -> Section.ASSETS
            "#reminders", "#напоминания" -> Section.REMINDERS
            "#serviceentries", "#обслуживание", "#записиобслуживания" -> Section.ENTRIES
            else -> null
        }
    }

    private fun headerKind(fields: List<String>): Section? {
        val normalized = fields.map { normalizeHeader(it) }.filter { it.isNotEmpty() }
        if (normalized.size < 2) return null
        val known = normalized.count { key ->
            key in ASSET_ALIASES || key in REMINDER_ALIASES || key in ENTRY_ALIASES
        }
        if (known < 2) return null
        val hasAssetCore = normalized.any { it in ASSET_CORE_KEYS }
        val hasReminderCore = normalized.any { it in REMINDER_CORE_KEYS }
        val hasEntryCore = normalized.any { it in ENTRY_CORE_KEYS }
        return when {
            hasEntryCore && !hasAssetCore && !hasReminderCore -> Section.ENTRIES
            hasReminderCore && !hasAssetCore && !hasEntryCore -> Section.REMINDERS
            hasAssetCore && !hasEntryCore && !hasReminderCore -> Section.ASSETS
            hasEntryCore && !hasAssetCore -> Section.ENTRIES
            hasReminderCore && !hasAssetCore -> Section.REMINDERS
            hasAssetCore -> Section.ASSETS
            hasEntryCore -> Section.ENTRIES
            hasReminderCore -> Section.REMINDERS
            else -> Section.ASSETS
        }
    }

    private val ASSET_CORE_KEYS: Set<String> = normalizeAll(
        "home", "дом", "type", "make", "марка", "производитель", "model", "модель",
        "serial", "серийный номер", "серийный", "installDate", "install date", "дата установки",
        "warrantyEnd", "warranty end", "конец гарантии", "гарантия до", "гарантия", "location",
        "расположение", "место", "notes", "заметки", "примечания", "archived", "архив",
        "в архиве", "архивный",
    )

    private val REMINDER_CORE_KEYS: Set<String> = normalizeAll(
        "taskLabel", "task label", "задача", "метка", "название", "наименование",
        "intervalMonths", "interval months", "интервал", "месяцы", "интервал месяцы",
        "периодичность", "lastDoneDate", "last done date", "последнее обслуживание",
        "последняя дата", "дата выполнения", "выполнено", "nextDueDate", "next due date",
        "следующая дата", "следующий срок", "следующее обслуживание", "enabled", "включено",
        "активно", "активен", "действует",
    )

    private val ENTRY_CORE_KEYS: Set<String> = normalizeAll(
        "date", "дата", "kind", "вид", "cost", "стоимость", "цена", "сумма", "vendor",
        "поставщик", "исполнитель", "сервис", "мастер", "receiptPhoto", "receipt photo", "чек",
        "фото", "фото чека", "квитанция",
    )

    private fun normalizeAll(vararg aliases: String): Set<String> =
        aliases.map { alias -> normalizeHeader(alias) }.toSet()

    private fun <T> parseHeaderRow(
        fields: List<String>,
        aliases: Map<String, T>,
        required: List<Pair<T, String>>,
        rowNumber: Int,
        issues: MutableList<ImportIssue>,
    ): Pair<Map<T, Int>, Boolean> {
        val map = LinkedHashMap<T, Int>()
        for ((index, raw) in fields.withIndex()) {
            val normalized = normalizeHeader(raw)
            if (normalized.isEmpty()) continue
            val column = aliases[normalized]
            if (column == null) {
                issues += ImportIssue(
                    code = ImportIssueCode.UNKNOWN_COLUMN,
                    row = rowNumber,
                    detail = raw.trim(),
                    severity = ImportIssueSeverity.WARNING,
                )
            } else if (map.containsKey(column)) {
                issues += ImportIssue(
                    code = ImportIssueCode.DUPLICATE_COLUMN,
                    row = rowNumber,
                    detail = raw.trim(),
                    severity = ImportIssueSeverity.WARNING,
                )
            } else {
                map[column] = index
            }
        }
        var valid = true
        for ((column, label) in required) {
            if (!map.containsKey(column)) {
                issues += ImportIssue(ImportIssueCode.MISSING_REQUIRED_COLUMN, rowNumber, label)
                valid = false
            }
        }
        return map to valid
    }

    /**
     * Lower-cases, normalizes `ё` to `е`, and removes whitespace/underscore/hyphen separators so
     * `installDate`, `install date` and `install_date` all match the same alias.
     */
    private fun normalizeHeader(raw: String): String =
        raw.trim()
            .removePrefix("\uFEFF")
            .lowercase(Locale.ROOT)
            .replace('ё', 'е')
            .replace(Regex("[\\s_\\-]+"), "")

    private fun <T> buildAliases(entries: List<Pair<String, T>>): Map<String, T> =
        entries.associate { (alias, value) -> normalizeHeader(alias) to value }

    private val ASSET_ALIASES: Map<String, AssetColumn> = buildAliases(
        listOf(
            "home" to AssetColumn.HOME,
            "дом" to AssetColumn.HOME,
            "asset" to AssetColumn.ASSET,
            "актив" to AssetColumn.ASSET,
            "объект" to AssetColumn.ASSET,
            "оборудование" to AssetColumn.ASSET,
            "type" to AssetColumn.TYPE,
            "тип" to AssetColumn.TYPE,
            "make" to AssetColumn.MAKE,
            "марка" to AssetColumn.MAKE,
            "производитель" to AssetColumn.MAKE,
            "model" to AssetColumn.MODEL,
            "модель" to AssetColumn.MODEL,
            "serial" to AssetColumn.SERIAL,
            "серийный номер" to AssetColumn.SERIAL,
            "серийный" to AssetColumn.SERIAL,
            "installDate" to AssetColumn.INSTALL_DATE,
            "install date" to AssetColumn.INSTALL_DATE,
            "дата установки" to AssetColumn.INSTALL_DATE,
            "warrantyEnd" to AssetColumn.WARRANTY_END,
            "warranty end" to AssetColumn.WARRANTY_END,
            "конец гарантии" to AssetColumn.WARRANTY_END,
            "гарантия до" to AssetColumn.WARRANTY_END,
            "гарантия" to AssetColumn.WARRANTY_END,
            "location" to AssetColumn.LOCATION,
            "расположение" to AssetColumn.LOCATION,
            "место" to AssetColumn.LOCATION,
            "notes" to AssetColumn.NOTES,
            "заметки" to AssetColumn.NOTES,
            "примечания" to AssetColumn.NOTES,
            "archived" to AssetColumn.ARCHIVED,
            "архив" to AssetColumn.ARCHIVED,
            "в архиве" to AssetColumn.ARCHIVED,
            "архивный" to AssetColumn.ARCHIVED,
        ),
    )

    private val REMINDER_ALIASES: Map<String, ReminderColumn> = buildAliases(
        listOf(
            "asset" to ReminderColumn.ASSET,
            "актив" to ReminderColumn.ASSET,
            "объект" to ReminderColumn.ASSET,
            "оборудование" to ReminderColumn.ASSET,
            "taskLabel" to ReminderColumn.TASK_LABEL,
            "task label" to ReminderColumn.TASK_LABEL,
            "задача" to ReminderColumn.TASK_LABEL,
            "метка" to ReminderColumn.TASK_LABEL,
            "название" to ReminderColumn.TASK_LABEL,
            "наименование" to ReminderColumn.TASK_LABEL,
            "intervalMonths" to ReminderColumn.INTERVAL_MONTHS,
            "interval months" to ReminderColumn.INTERVAL_MONTHS,
            "интервал" to ReminderColumn.INTERVAL_MONTHS,
            "месяцы" to ReminderColumn.INTERVAL_MONTHS,
            "интервал месяцы" to ReminderColumn.INTERVAL_MONTHS,
            "периодичность" to ReminderColumn.INTERVAL_MONTHS,
            "lastDoneDate" to ReminderColumn.LAST_DONE_DATE,
            "last done date" to ReminderColumn.LAST_DONE_DATE,
            "последнее обслуживание" to ReminderColumn.LAST_DONE_DATE,
            "последняя дата" to ReminderColumn.LAST_DONE_DATE,
            "дата выполнения" to ReminderColumn.LAST_DONE_DATE,
            "выполнено" to ReminderColumn.LAST_DONE_DATE,
            "nextDueDate" to ReminderColumn.NEXT_DUE_DATE,
            "next due date" to ReminderColumn.NEXT_DUE_DATE,
            "следующая дата" to ReminderColumn.NEXT_DUE_DATE,
            "следующий срок" to ReminderColumn.NEXT_DUE_DATE,
            "следующее обслуживание" to ReminderColumn.NEXT_DUE_DATE,
            "enabled" to ReminderColumn.ENABLED,
            "включено" to ReminderColumn.ENABLED,
            "активно" to ReminderColumn.ENABLED,
            "активен" to ReminderColumn.ENABLED,
            "действует" to ReminderColumn.ENABLED,
        ),
    )

    private val ENTRY_ALIASES: Map<String, EntryColumn> = buildAliases(
        listOf(
            "asset" to EntryColumn.ASSET,
            "актив" to EntryColumn.ASSET,
            "объект" to EntryColumn.ASSET,
            "оборудование" to EntryColumn.ASSET,
            "date" to EntryColumn.DATE,
            "дата" to EntryColumn.DATE,
            "kind" to EntryColumn.KIND,
            "вид" to EntryColumn.KIND,
            "тип" to EntryColumn.KIND,
            "cost" to EntryColumn.COST,
            "стоимость" to EntryColumn.COST,
            "цена" to EntryColumn.COST,
            "сумма" to EntryColumn.COST,
            "vendor" to EntryColumn.VENDOR,
            "поставщик" to EntryColumn.VENDOR,
            "исполнитель" to EntryColumn.VENDOR,
            "сервис" to EntryColumn.VENDOR,
            "мастер" to EntryColumn.VENDOR,
            "note" to EntryColumn.NOTE,
            "заметка" to EntryColumn.NOTE,
            "примечание" to EntryColumn.NOTE,
            "комментарий" to EntryColumn.NOTE,
            "receiptPhoto" to EntryColumn.RECEIPT_PHOTO,
            "receipt photo" to EntryColumn.RECEIPT_PHOTO,
            "чек" to EntryColumn.RECEIPT_PHOTO,
            "фото" to EntryColumn.RECEIPT_PHOTO,
            "фото чека" to EntryColumn.RECEIPT_PHOTO,
            "квитанция" to EntryColumn.RECEIPT_PHOTO,
        ),
    )

    private fun isBlankRecord(fields: List<String>): Boolean = fields.all { it.isBlank() }

    /**
     * Splits RFC 4180 CSV text into logical records. Quoted fields may contain commas, doubled
     * quotes and line breaks. An unterminated quote is tolerated by treating the remainder as the
     * field's content rather than throwing.
     */
    private fun tokenizeCsv(text: String): List<List<String>> {
        val source = if (text.startsWith("\uFEFF")) text.substring(1) else text
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var fieldStart = false
        var i = 0

        fun endRecord() {
            if (fieldStart || field.isNotEmpty() || fields.isNotEmpty()) {
                fields.add(field.toString())
                records.add(fields)
            }
            fields = mutableListOf()
            field.setLength(0)
            fieldStart = false
        }

        while (i < source.length) {
            val ch = source[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < source.length && source[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    }
                    inQuotes = false
                    i++
                    continue
                }
                field.append(ch)
                i++
                continue
            }
            when (ch) {
                '"' -> {
                    // Only a quote at the very start of a field opens a quoted field. A quote
                    // appearing later in an unquoted field is literal data, not syntax; treating
                    // it as an opening quote would swallow the rest of the file.
                    if (field.isEmpty() && !fieldStart) {
                        inQuotes = true
                        fieldStart = true
                    } else {
                        field.append(ch)
                        fieldStart = true
                    }
                    i++
                }
                ',' -> {
                    fields.add(field.toString())
                    field.setLength(0)
                    fieldStart = false
                    i++
                }
                '\r' -> {
                    if (i + 1 < source.length && source[i + 1] == '\n') i++
                    endRecord()
                    i++
                }
                '\n' -> {
                    endRecord()
                    i++
                }
                else -> {
                    field.append(ch)
                    fieldStart = true
                    i++
                }
            }
        }
        endRecord()
        return records
    }

    private val MONTHS_REGEX = Regex("""^(\d{1,3})\s*(?:months?|mos?|m|мес\.?|месяц(?:а|ев)?)?$""", RegexOption.IGNORE_CASE)
}
