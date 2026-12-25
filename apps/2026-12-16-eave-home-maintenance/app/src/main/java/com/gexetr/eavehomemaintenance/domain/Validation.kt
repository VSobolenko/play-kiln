package com.gexetr.eavehomemaintenance.domain

/** Machine-readable referential/data integrity problems found in a [Ledger]. */
enum class LedgerIssueCode {
    DUPLICATE_HOME_ID,
    DUPLICATE_ASSET_ID,
    DUPLICATE_ENTRY_ID,
    DUPLICATE_INTERVAL_ID,
    UNKNOWN_HOME_REFERENCE,
    UNKNOWN_ASSET_REFERENCE,
    UNKNOWN_INTERVAL_REFERENCE,
    INTERVAL_ASSET_MISMATCH,
    INVALID_INSTALL_DATE,
    INVALID_WARRANTY_END,
    INVALID_SERVICE_DATE,
    INVALID_LAST_DONE_DATE,
    INVALID_NEXT_DUE_DATE,
    UNSAFE_PHOTO_REF,
}

/** One integrity problem in a ledger. All fields are machine-readable; UI localizes by [code]. */
data class LedgerIssue(
    val code: LedgerIssueCode,
    val entityId: String? = null,
    val referenceId: String? = null,
    val value: String? = null,
)

/** Result of [BackupCodec.validate]: empty [issues] means the ledger passes integrity checks. */
data class ValidationResult(
    val issues: List<LedgerIssue> = emptyList(),
) {
    val isValid: Boolean get() = issues.isEmpty()
}
