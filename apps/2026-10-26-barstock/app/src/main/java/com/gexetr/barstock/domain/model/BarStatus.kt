package com.gexetr.barstock.domain.model

/**
 * Every status in this app is a **closed set** (annex A §A.5). Nothing is a free-form string, and no
 * screen may invent a value the enum does not carry: a status that the code and the database spell
 * differently is a row nobody can query and a label nobody can translate.
 *
 * Each value is persisted by name (`StatusConverters`), so renaming a constant is a migration, not a
 * rename.
 */
enum class JobStatus {
    DRAFT,
    PLANNED,
    READY,
    IN_PROGRESS,
    NEEDS_REVIEW,
    COMPLETED,
    CANCELLED,
    ;

    /** A job that still holds a slot in the Free tier's three saved jobs. */
    val isActive: Boolean get() = this != COMPLETED && this != CANCELLED
}

enum class PlanState {
    CURRENT,
    STALE,
    SUPERSEDED,
}

enum class CutStepStatus {
    NOT_STARTED,
    COMPLETED,
    SKIPPED,
    PROBLEM,
    REPLANNED,
}

enum class ExecutionStatus {
    NOT_STARTED,
    IN_PROGRESS,
    AWAITING_RECONCILIATION,
    RECONCILED,
    ABANDONED,
}

enum class StockPieceStatus {
    AVAILABLE,
    RESERVED,
    CONSUMED,
    SCRAPPED,
    ARCHIVED,
    ;

    /** Only an available piece may be offered to a job (annex A §A.8, §A.19). */
    val isPlannable: Boolean get() = this == AVAILABLE
}

/** Where a predicted remainder of a consumed bar actually went — an outcome field, never a `PlanBar`. */
enum class RemainderDisposition {
    AWAITING_CONFIRMATION,
    REUSABLE,
    SCRAP,
    NONE,
}

/** What happened to the **source** of one plan bar during reconciliation (annex A §A.5, §A.20). */
enum class SourceDisposition {
    CONSUMED,
    UNTOUCHED,
}

enum class ReservationStatus {
    ACTIVE,
    CONSUMED,
    RELEASED,
}

/**
 * Every ledger movement type (annex A §A.5). Append-only: a correction is a new `CORRECTION` row that
 * references what it reverses, never an edit of history (annex A §A.8).
 */
enum class MovementType {
    RECEIPT,
    RESERVATION,
    RESERVATION_RELEASE,
    CONSUMPTION,
    OFFCUT_CREATED,
    SCRAP,
    ADJUSTMENT,
    RETURN,
    CORRECTION,
    RECLASSIFICATION,
}

/** The three entitlement readings. `UNKNOWN_OFFLINE` is a state, never silently treated as `PRO`. */
enum class Entitlement {
    FREE,
    PRO,
    UNKNOWN_OFFLINE,
}

/** Which Pro capability is being asked for, so a refusal can name it (annex A §A.10). */
enum class ProFeature {
    EXTRA_JOBS,
    INVENTORY_LEDGER,
    CUT_TICKET,
    OFFCUT_QR,
    CSV_TRANSFER,
    NOTEBOOK_BACKUP,
    SHOP_BRANDING,
    STOCKTAKE,
    ADVANCED_TEMPLATES,
}
