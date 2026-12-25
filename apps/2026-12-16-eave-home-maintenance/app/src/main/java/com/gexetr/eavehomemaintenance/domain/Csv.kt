package com.gexetr.eavehomemaintenance.domain

/**
 * CSV export for the service ledger.
 *
 * Format (schema v2, documented here because [ImportParser.parseCsv] round-trips it):
 *
 * ```
 * \uFEFF# Assets
 * home,asset,type,make,model,serial,installDate,warrantyEnd,location,notes,archived
 * ...
 * # Reminders
 * asset,taskLabel,intervalMonths,lastDoneDate,nextDueDate,enabled
 * ...
 * # Service entries
 * asset,date,kind,cost,vendor,note,receiptPhoto
 * ...
 * ```
 *
 * - The file begins with a UTF-8 BOM (`\uFEFF`) by default so Excel detects UTF-8 Cyrillic text;
 *   pass `includeBom = false` for consumers that reject a BOM. [ImportParser] accepts either.
 * - Rows/fields follow RFC 4180: CRLF record endings, fields containing comma, quote, CR or LF are
 *   quoted, and embedded quotes are doubled.
 * - Text cells are neutralized against spreadsheet formula injection: a value whose first
 *   character is `=`, `+`, `-`, `@`, tab or CR is prefixed with an apostrophe (`'`). Cost cells are
 *   numeric and are never prefixed; dates are ISO `yyyy-MM-dd` and costs use a decimal dot.
 * - Reminders are linked to assets by asset name (lower-cased on import); archived assets export
 *   `archived = true` and still carry their reminders and entries.
 * - When [homeId] is non-null only assets of that home (plus their reminders and entries) are
 *   exported. Orphan entries/reminders whose asset is not in the exported set are omitted.
 */
object Csv {

    private const val CRLF = "\r\n"
    private const val BOM = "\uFEFF"
    const val ASSETS_HEADER: String =
        "home,asset,type,make,model,serial,installDate,warrantyEnd,location,notes,archived"
    const val REMINDERS_HEADER: String =
        "asset,taskLabel,intervalMonths,lastDoneDate,nextDueDate,enabled"
    const val ENTRIES_HEADER: String = "asset,date,kind,cost,vendor,note,receiptPhoto"

    private val FORMULA_TRIGGERS: Set<Char> = setOf('=', '+', '-', '@', '\t', '\r')

    /**
     * Serializes the ledger (or one home's slice of it) to RFC 4180 CSV with a UTF-8 BOM at the
     * start unless [includeBom] is false.
     */
    @JvmOverloads
    fun export(ledger: Ledger, homeId: String? = null, includeBom: Boolean = true): String {
        val homesById = ledger.homes.associateBy { it.id }
        val assets = if (homeId == null) {
            ledger.assets
        } else {
            ledger.assets.filter { it.homeId == homeId }
        }
        val assetsById = assets.associateBy { it.id }

        val out = StringBuilder()
        if (includeBom) out.append(BOM)
        out.append("# Assets").append(CRLF)
        out.append(ASSETS_HEADER).append(CRLF)
        for (asset in assets) {
            val homeLabel = homesById[asset.homeId]?.label.orEmpty()
            appendRow(
                out,
                listOf(
                    sanitizeText(homeLabel),
                    sanitizeText(asset.name),
                    sanitizeText(asset.typeLabel),
                    sanitizeText(asset.make),
                    sanitizeText(asset.model),
                    sanitizeText(asset.serial),
                    asset.installDate.orEmpty(),
                    asset.warrantyEnd.orEmpty(),
                    sanitizeText(asset.location),
                    sanitizeText(asset.notes),
                    if (asset.archivedAt != null) "true" else "false",
                ),
            )
        }
        out.append(CRLF)
        out.append("# Reminders").append(CRLF)
        out.append(REMINDERS_HEADER).append(CRLF)
        for (asset in assets) {
            for (interval in asset.intervals) {
                appendRow(
                    out,
                    listOf(
                        sanitizeText(asset.name),
                        sanitizeText(interval.taskLabel),
                        interval.intervalMonths.toString(),
                        interval.lastDoneDate.orEmpty(),
                        interval.nextDueDate.orEmpty(),
                        if (interval.enabled) "true" else "false",
                    ),
                )
            }
        }
        out.append(CRLF)
        out.append("# Service entries").append(CRLF)
        out.append(ENTRIES_HEADER).append(CRLF)
        for (entry in ledger.entries) {
            val asset = assetsById[entry.assetId] ?: continue
            appendRow(
                out,
                listOf(
                    sanitizeText(asset.name),
                    entry.date,
                    entry.kind.name,
                    entry.cost?.toString().orEmpty(),
                    sanitizeText(entry.vendor),
                    sanitizeText(entry.note),
                    entry.receiptPhotoRef?.let(::sanitizeText).orEmpty(),
                ),
                numericColumns = setOf(3),
            )
        }
        return out.toString()
    }

    /**
     * Neutralizes spreadsheet formula injection for a text cell: first characters `=`, `+`, `-`,
     * `@`, tab or CR get a leading apostrophe. Applied once before RFC 4180 quoting so an imported
     * spreadsheet displays the original text as plain text.
     */
    fun neutralizeFormula(value: String): String =
        if (value.isNotEmpty() && value.first() in FORMULA_TRIGGERS) "'$value" else value

    private fun sanitizeText(value: String): String = neutralizeFormula(value)

    private fun appendRow(
        out: StringBuilder,
        fields: List<String>,
        numericColumns: Set<Int> = emptySet(),
    ) {
        fields.forEachIndexed { index, raw ->
            if (index > 0) out.append(',')
            val value = if (index in numericColumns) raw else neutralizeFormula(raw)
            out.append(escape(value))
        }
        out.append(CRLF)
    }

    /** RFC 4180 field escaping: quote when the field contains comma, quote or line break. */
    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }
        if (!needsQuotes) return value
        return buildString(value.length + 2) {
            append('"')
            for (ch in value) {
                if (ch == '"') append('"')
                append(ch)
            }
            append('"')
        }
    }
}
