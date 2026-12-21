package com.gexetr.eavehomemaintenance.domain

/**
 * CSV export for the service ledger.
 *
 * The output has two sections — `# Assets` and `# Service entries` — each with a fixed header
 * row so a spreadsheet or a later [ImportParser.parseCsv] round trip can read it back. Fields are
 * quoted per RFC 4180 using CRLF line endings; embedded quotes are doubled and commas/quotes or
 * line breaks trigger quoting.
 *
 * When [homeId] is non-null only assets of that home (and entries referencing those assets) are
 * exported. Orphan entries whose asset no longer exists are omitted because the entry section keys
 * assets by name, not by id.
 */
object Csv {

    private const val CRLF = "\r\n"
    private const val ASSETS_HEADER = "home,asset,type,make,model,serial,installDate,warrantyEnd"
    private const val ENTRIES_HEADER = "asset,date,kind,cost,vendor,note,receiptPhoto"

    /** Serializes the ledger (or one home's slice of it) to RFC 4180 CSV. */
    fun export(ledger: Ledger, homeId: String? = null): String {
        val homesById = ledger.homes.associateBy { it.id }
        val assets = if (homeId == null) {
            ledger.assets
        } else {
            ledger.assets.filter { it.homeId == homeId }
        }
        val assetsById = assets.associateBy { it.id }

        val out = StringBuilder()
        out.append("# Assets").append(CRLF)
        out.append(ASSETS_HEADER).append(CRLF)
        for (asset in assets) {
            val homeLabel = homesById[asset.homeId]?.label.orEmpty()
            appendRow(
                out,
                listOf(
                    homeLabel,
                    asset.name,
                    asset.typeLabel,
                    asset.make,
                    asset.model,
                    asset.serial,
                    asset.installDate.orEmpty(),
                    asset.warrantyEnd.orEmpty(),
                ),
            )
        }
        out.append(CRLF)
        out.append("# Service entries").append(CRLF)
        out.append(ENTRIES_HEADER).append(CRLF)
        for (entry in ledger.entries) {
            val asset = assetsById[entry.assetId] ?: continue
            appendRow(
                out,
                listOf(
                    asset.name,
                    entry.date,
                    entry.kind.name,
                    entry.cost?.toString().orEmpty(),
                    entry.vendor,
                    entry.note,
                    entry.receiptPhotoRef.orEmpty(),
                ),
            )
        }
        return out.toString()
    }

    private fun appendRow(out: StringBuilder, fields: List<String>) {
        out.append(fields.joinToString(",") { escape(it) })
        out.append(CRLF)
    }

    /** RFC 4180 field escaping: quote when the field contains comma, quote or line break. */
    /** Quotes a value only when RFC 4180 requires it (comma, quote or line break). */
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
