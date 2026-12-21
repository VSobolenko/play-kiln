package com.gexetr.eavehomemaintenance.domain

import java.util.Locale
import java.util.UUID

/**
 * Outcome of a forgiving import. [home] is null when nothing parseable was found; [skipped] is the
 * count of candidate rows/lines rejected and [skippedReasons] explains each one in human terms.
 */
data class ImportResult(
    val home: Home?,
    val assets: List<Asset>,
    val entries: List<ServiceEntry>,
    val skipped: Int,
    val skippedReasons: List<String>,
)

/**
 * Forgiving importer for two user entry paths: a structured CSV file (including the output of
 * [Csv.export]) and free-form pasted text.
 *
 * CSV rules:
 * - Recognises `# Assets` and `# Service entries` section markers, tolerates plain single-table
 *   text with or without the matching header row, and handles quoted fields/commas/newlines per
 *   RFC 4180.
 * - All assets are attached to one freshly created [Home] (UUID id) labelled with `homeLabel`;
 *   no Home is created when zero assets parse.
 * - Invalid non-blank dates cause that row to be skipped with a reason rather than imported as
 *   garbage. Entry rows whose asset name cannot be matched are skipped too.
 *
 * Pasted-text rules (see [parsePastedText]).
 */
object ImportParser {

    /**
     * Parses CSV text. Never throws; malformed input degrades to skipped rows with reasons.
     */
    fun parseCsv(text: String, homeLabel: String): ImportResult {
        val records = try {
            tokenizeCsv(text)
        } catch (t: Throwable) {
            return ImportResult(null, emptyList(), emptyList(), 0, listOf("Could not read CSV: ${t.message ?: "parse error"}"))
        }
        if (records.isEmpty()) return ImportResult(null, emptyList(), emptyList(), 0, emptyList())

        val hasSectionMarkers = records.any { markedSection(it) != null }
        val assetRows = mutableListOf<Pair<Int, List<String>>>()
        val entryRows = mutableListOf<Pair<Int, List<String>>>()

        if (hasSectionMarkers) {
            var section: Section = Section.ASSETS
            for ((index, fields) in records.withIndex()) {
                val marker = markedSection(fields)
                if (marker != null) {
                    section = marker
                    continue
                }
                if (isBlankRecord(fields)) continue
                if (isAssetsHeader(fields)) {
                    section = Section.ASSETS
                    continue
                }
                if (isEntriesHeader(fields)) {
                    section = Section.ENTRIES
                    continue
                }
                val rowNumber = index + 1
                when (section) {
                    Section.ENTRIES -> entryRows += rowNumber to fields
                    Section.ASSETS -> assetRows += rowNumber to fields
                }
            }
        } else {
            // Plain single-table text: decide the table from the first non-blank row (or its
            // header) and allow a mid-file header to switch tables.
            var section: Section? = null
            for ((index, fields) in records.withIndex()) {
                if (isBlankRecord(fields)) continue
                when {
                    isAssetsHeader(fields) -> {
                        section = Section.ASSETS
                        continue
                    }
                    isEntriesHeader(fields) -> {
                        section = Section.ENTRIES
                        continue
                    }
                    else -> {
                        if (section == null) section = Section.ASSETS
                        val rowNumber = index + 1
                        if (section == Section.ENTRIES) entryRows += rowNumber to fields else assetRows += rowNumber to fields
                    }
                }
            }
        }

        val reasons = mutableListOf<String>()
        var skipped = 0
        val homeId = UUID.randomUUID().toString()
        val assets = mutableListOf<Asset>()
        val assetIdByName = mutableMapOf<String, String>()
        var firstHomeFromRow = ""

        for ((rowNumber, fields) in assetRows) {
            val rowHome = fields.getOrNull(0).orEmpty().trim()
            if (firstHomeFromRow.isBlank() && rowHome.isNotBlank()) firstHomeFromRow = rowHome
            val assetName = fields.getOrNull(1).orEmpty().trim()
            if (assetName.isBlank()) {
                skipped++
                reasons += "Row $rowNumber: missing asset name"
                continue
            }
            val installRaw = fields.getOrNull(6).orEmpty().trim()
            val installDate = normalizeDateOrNull(installRaw)
            if (installRaw.isNotEmpty() && installDate == null) {
                skipped++
                reasons += "Row $rowNumber: invalid install date '$installRaw' for '$assetName'"
                continue
            }
            val warrantyRaw = fields.getOrNull(7).orEmpty().trim()
            val warrantyEnd = normalizeDateOrNull(warrantyRaw)
            if (warrantyRaw.isNotEmpty() && warrantyEnd == null) {
                skipped++
                reasons += "Row $rowNumber: invalid warranty end '$warrantyRaw' for '$assetName'"
                continue
            }
            val assetId = UUID.randomUUID().toString()
            val asset = Asset(
                id = assetId,
                homeId = homeId,
                name = assetName,
                typeLabel = fields.getOrNull(2).orEmpty().trim(),
                make = fields.getOrNull(3).orEmpty().trim(),
                model = fields.getOrNull(4).orEmpty().trim(),
                serial = fields.getOrNull(5).orEmpty().trim(),
                installDate = installDate,
                warrantyEnd = warrantyEnd,
            )
            assets += asset
            assetIdByName[assetName.lowercase(Locale.ROOT)] = assetId
        }

        val entries = mutableListOf<ServiceEntry>()
        for ((rowNumber, fields) in entryRows) {
            val assetNameRaw = fields.getOrNull(0).orEmpty().trim()
            val assetName = assetNameRaw.lowercase(Locale.ROOT)
            if (assetName.isBlank()) {
                skipped++
                reasons += "Row $rowNumber: missing asset name for service entry"
                continue
            }
            if (isAssetsHeader(fields) || isEntriesHeader(fields)) continue
            val assetId = assetIdByName[assetName]
            if (assetId == null) {
                skipped++
                reasons += "Row $rowNumber: unknown asset '$assetNameRaw'"
                continue
            }
            val dateRaw = fields.getOrNull(1).orEmpty().trim()
            val date = normalizeDateOrNull(dateRaw)
            if (date == null) {
                skipped++
                reasons += "Row $rowNumber: invalid service date '$dateRaw' for '$assetNameRaw'"
                continue
            }
            val kindRaw = fields.getOrNull(2).orEmpty().trim()
            val kind = ServiceKind.entries.firstOrNull { it.name.equals(kindRaw, ignoreCase = true) }
                ?: ServiceKind.OTHER
            val costRaw = fields.getOrNull(3).orEmpty().trim()
            val cost = costRaw.toDoubleOrNull()
            val receipt = fields.getOrNull(6).orEmpty().trim().ifEmpty { null }
            entries += ServiceEntry(
                id = UUID.randomUUID().toString(),
                assetId = assetId,
                date = date,
                kind = kind,
                cost = cost,
                vendor = fields.getOrNull(4).orEmpty().trim(),
                note = fields.getOrNull(5).orEmpty(),
                receiptPhotoRef = receipt,
            )
        }

        val home = if (assets.isEmpty()) {
            null
        } else {
            val label = homeLabel.trim().ifBlank { firstHomeFromRow.ifBlank { "Imported home" } }
            Home(id = homeId, label = label, createdAt = System.currentTimeMillis())
        }
        return ImportResult(
            home = home,
            assets = assets,
            entries = entries,
            skipped = skipped,
            skippedReasons = reasons,
        )
    }

    /**
     * Parses free-form pasted lines into assets under one new home.
     *
     * Accepted shapes (one asset per non-blank line):
     * - delimiter priority: `|`, tab, `;`, `,` (whichever character appears first in line order);
     * - field 1 is always the asset name;
     * - remaining tokens are classified:
     *   - ISO date (`yyyy-MM-dd`) → install date (a second date becomes warranty end),
     *   - bare positive month count (`6`, `6 months`, `6mo`, 1..120) → a maintenance interval,
     *   - everything else → make/model (one token is split on first whitespace into make+model,
     *     two tokens are make and model, more tokens join the model).
     *
     * Blank lines are ignored; a line with no name or that fails unexpectedly is skipped with a
     * clean reason. Never throws.
     */
    fun parsePastedText(text: String, homeLabel: String): ImportResult {
        val lines = try {
            text.split("\r\n", "\n", "\r")
        } catch (_: Throwable) {
            emptyList()
        }
        val reasons = mutableListOf<String>()
        var skipped = 0
        val homeId = UUID.randomUUID().toString()
        val assets = mutableListOf<Asset>()

        for ((index, rawLine) in lines.withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val lineNumber = index + 1
            val parsed: Asset? = try {
                parsePastedLine(line, homeId)
            } catch (t: Throwable) {
                skipped++
                reasons += "Line $lineNumber: could not parse (${t.message ?: "unexpected input"})"
                null
            }
            if (parsed == null) continue
            if (parsed.name.isBlank()) {
                skipped++
                reasons += "Line $lineNumber: missing asset name"
                continue
            }
            assets += parsed
        }

        val home = if (assets.isEmpty()) {
            null
        } else {
            Home(
                id = homeId,
                label = homeLabel.trim().ifBlank { "Imported home" },
                createdAt = System.currentTimeMillis(),
            )
        }
        return ImportResult(
            home = home,
            assets = assets,
            entries = emptyList(),
            skipped = skipped,
            skippedReasons = reasons,
        )
    }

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
        val intervals = if (intervalMonths != null) {
            listOf(
                ReminderInterval(
                    id = UUID.randomUUID().toString(),
                    assetId = assetId,
                    taskLabel = DEFAULT_INTERVAL_LABEL,
                    intervalMonths = intervalMonths!!,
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
        return value.takeIf { it in 1..120 }
    }

    private fun normalizeDateOrNull(raw: String): String? = DueDates.parseDate(raw)?.toString()

    private enum class Section { ASSETS, ENTRIES }

    private fun markedSection(fields: List<String>): Section? {
        val first = fields.firstOrNull()?.trim()?.lowercase() ?: return null
        return when (first) {
            "# assets" -> Section.ASSETS
            "# service entries" -> Section.ENTRIES
            else -> null
        }
    }

    private fun isAssetsHeader(fields: List<String>): Boolean =
        fields.size >= 2 &&
            fields[0].trim().equals("home", ignoreCase = true) &&
            fields[1].trim().equals("asset", ignoreCase = true)

    private fun isEntriesHeader(fields: List<String>): Boolean =
        fields.size >= 2 &&
            fields[0].trim().equals("asset", ignoreCase = true) &&
            fields[1].trim().equals("date", ignoreCase = true)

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

    private val MONTHS_REGEX = Regex("""^(\d{1,3})\s*(?:months?|mos?|m)?$""", RegexOption.IGNORE_CASE)
    private const val DEFAULT_INTERVAL_LABEL: String = "Maintenance"
}
