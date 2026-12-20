package com.gexetr.barstock.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gexetr.barstock.R
import com.gexetr.barstock.domain.measure.DisplayPrecision
import com.gexetr.barstock.domain.measure.LengthFormatter
import com.gexetr.barstock.domain.measure.LengthUnit
import com.gexetr.barstock.domain.measure.Nm
import com.gexetr.barstock.domain.model.CutStepStatus
import com.gexetr.barstock.domain.model.Entitlement
import com.gexetr.barstock.domain.pro.PurchaseNote
import com.gexetr.barstock.domain.model.ExecutionStatus
import com.gexetr.barstock.domain.model.JobStatus
import com.gexetr.barstock.domain.model.MovementType
import com.gexetr.barstock.domain.model.PlanState
import com.gexetr.barstock.domain.model.RemainderDisposition
import com.gexetr.barstock.domain.planning.Objective
import com.gexetr.barstock.domain.planning.SolverStatus
import com.gexetr.barstock.domain.planning.SourceKind
import com.gexetr.barstock.domain.planning.UnplacedReason
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The one place a length becomes words on screen.
 *
 * Every dimension is drawn by [LengthFormatter] and then inserted through a resource that carries
 * its unit — never concatenated in a composable (annex B §B.16). A value that the selected display
 * precision cannot express exactly keeps the formatter's exact decimal and returns a marker, so a
 * rounding can never be mistaken for the stored millimetre.
 */
@Composable
fun formatLength(value: Nm, unit: LengthUnit, precision: DisplayPrecision): String {
    val formatted = LengthFormatter.format(value = value, unit = unit, precision = precision)
    return if (formatted.isExact) {
        formatted.text
    } else {
        stringResource(R.string.length_not_exact, formatted.text, precisionLabel(precision, unit))
    }
}

@Composable
fun formatLengthShort(value: Nm, unit: LengthUnit, precision: DisplayPrecision): String =
    LengthFormatter.format(value = value, unit = unit, precision = precision).text

@Composable
fun unitLabel(unit: LengthUnit): String = when (unit) {
    LengthUnit.INCH -> stringResource(R.string.label_units_inch)
    LengthUnit.MILLIMETRE -> stringResource(R.string.label_units_metric)
}

@Composable
fun precisionLabel(precision: DisplayPrecision, unit: LengthUnit): String = when (precision) {
    DisplayPrecision.SIXTEENTH -> stringResource(R.string.settings_precision_1_16)
    DisplayPrecision.THIRTY_SECOND -> stringResource(R.string.settings_precision_1_32)
    DisplayPrecision.SIXTY_FOURTH -> stringResource(R.string.settings_precision_1_64)
    DisplayPrecision.DECIMAL_3 -> if (unit.isFractional) {
        stringResource(R.string.precision_decimal_inch)
    } else {
        stringResource(R.string.precision_decimal_mm)
    }
}

/** Money from integer cents. Never a `Double`, never a stored formatted string. */
fun formatMoney(cents: Long): String =
    NumberFormat.getCurrencyInstance().format(BigDecimal.valueOf(cents, 2))

@Composable
fun costOrMissing(cents: Long?): String =
    if (cents == null) stringResource(R.string.cost_missing) else formatMoney(cents)

@Composable
fun jobStatusLabel(status: JobStatus): String = when (status) {
    JobStatus.DRAFT -> stringResource(R.string.job_status_draft)
    JobStatus.PLANNED -> stringResource(R.string.job_status_planned)
    JobStatus.READY -> stringResource(R.string.job_status_ready)
    JobStatus.IN_PROGRESS -> stringResource(R.string.job_status_in_progress)
    JobStatus.NEEDS_REVIEW -> stringResource(R.string.job_status_needs_review)
    JobStatus.COMPLETED -> stringResource(R.string.job_status_complete)
    JobStatus.CANCELLED -> stringResource(R.string.job_status_cancelled)
}

@Composable
fun planStateLabel(state: PlanState): String = when (state) {
    PlanState.CURRENT -> stringResource(R.string.plan_state_current)
    PlanState.STALE -> stringResource(R.string.plan_state_stale)
    PlanState.SUPERSEDED -> stringResource(R.string.plan_state_superseded)
}

@Composable
fun executionStatusLabel(status: ExecutionStatus): String = when (status) {
    ExecutionStatus.NOT_STARTED -> stringResource(R.string.exec_status_not_started)
    ExecutionStatus.IN_PROGRESS -> stringResource(R.string.exec_status_in_progress)
    ExecutionStatus.AWAITING_RECONCILIATION -> stringResource(R.string.exec_status_awaiting)
    ExecutionStatus.RECONCILED -> stringResource(R.string.exec_status_reconciled)
    ExecutionStatus.ABANDONED -> stringResource(R.string.exec_status_abandoned)
}

@Composable
fun stepStatusLabel(status: CutStepStatus): String = when (status) {
    CutStepStatus.NOT_STARTED -> stringResource(R.string.step_status_not_started)
    CutStepStatus.COMPLETED -> stringResource(R.string.step_status_completed)
    CutStepStatus.SKIPPED -> stringResource(R.string.step_status_skipped)
    CutStepStatus.PROBLEM -> stringResource(R.string.step_status_problem)
    CutStepStatus.REPLANNED -> stringResource(R.string.step_status_replanned)
}

@Composable
fun solverStatusLabel(status: SolverStatus): String = when (status) {
    SolverStatus.INFEASIBLE -> stringResource(R.string.solver_infeasible)
    SolverStatus.FEASIBLE -> stringResource(R.string.solver_feasible)
    SolverStatus.BEST_FOUND -> stringResource(R.string.solver_best_found)
    SolverStatus.PROVEN_OPTIMAL -> stringResource(R.string.solver_proven_optimal)
    SolverStatus.CANCELLED -> stringResource(R.string.solver_cancelled)
    SolverStatus.FAILED -> stringResource(R.string.solver_failed)
}

@Composable
fun objectiveLabel(objective: Objective): String = when (objective) {
    Objective.MINIMIZE_NEW_PURCHASE -> stringResource(R.string.objective_minimize_new_purchase)
    Objective.MINIMIZE_WASTE -> stringResource(R.string.objective_minimize_waste)
}

@Composable
fun sourceKindLabel(kind: SourceKind): String = when (kind) {
    SourceKind.BATCH_BAR -> stringResource(R.string.plan_bar_source_owned)
    SourceKind.STOCK_OFFCUT -> stringResource(R.string.plan_bar_source_offcut)
    SourceKind.PURCHASE_OPTION -> stringResource(R.string.plan_bar_source_requested)
}

@Composable
fun unplacedReasonLabel(reason: UnplacedReason): String = when (reason) {
    UnplacedReason.NO_COMPATIBLE_STOCK -> stringResource(R.string.plan_unplaced_reason_no_spec)
    UnplacedReason.EXCEEDS_ALL_STOCK_LENGTHS -> stringResource(R.string.plan_unplaced_reason_too_long)
    UnplacedReason.INSUFFICIENT_STOCK_QUANTITY -> stringResource(R.string.plan_unplaced_reason_short)
    UnplacedReason.EXCEEDS_JOB_LIMIT -> stringResource(R.string.plan_unplaced_reason_limit)
}

@Composable
fun movementTypeLabel(type: MovementType): String = when (type) {
    MovementType.RECEIPT -> stringResource(R.string.inventory_movement_receipt)
    MovementType.RESERVATION -> stringResource(R.string.inventory_movement_reserve)
    MovementType.RESERVATION_RELEASE -> stringResource(R.string.inventory_movement_release)
    MovementType.CONSUMPTION -> stringResource(R.string.inventory_movement_consume)
    MovementType.OFFCUT_CREATED -> stringResource(R.string.inventory_movement_offcut)
    MovementType.SCRAP -> stringResource(R.string.inventory_movement_scrap)
    MovementType.ADJUSTMENT -> stringResource(R.string.inventory_movement_adjust)
    MovementType.RETURN -> stringResource(R.string.inventory_movement_return)
    MovementType.CORRECTION -> stringResource(R.string.inventory_movement_correction)
    MovementType.RECLASSIFICATION -> stringResource(R.string.inventory_movement_reclassify)
}

@Composable
fun remainderDispositionLabel(disposition: RemainderDisposition?): String = when (disposition) {
    null -> stringResource(R.string.reconcile_none)
    RemainderDisposition.AWAITING_CONFIRMATION -> stringResource(R.string.reconcile_awaiting)
    RemainderDisposition.REUSABLE -> stringResource(R.string.reconcile_keep)
    RemainderDisposition.SCRAP -> stringResource(R.string.reconcile_discard)
    RemainderDisposition.NONE -> stringResource(R.string.reconcile_none)
}

@Composable
fun entitlementLabel(entitlement: Entitlement): String = when (entitlement) {
    Entitlement.PRO -> stringResource(R.string.settings_pro_owned)
    Entitlement.FREE -> stringResource(R.string.settings_pro_not_owned)
    Entitlement.UNKNOWN_OFFLINE -> stringResource(R.string.settings_pro_unknown)
}

/** `12 Aug 2026, 18:40` — a local reading of a UTC instant, never a raw epoch. */
fun formatTimestamp(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))

/** Compact relative reading for list rows, localised: no English leaks out of a screenshot. */
@Composable
fun formatRelative(epochMillis: Long, now: Long): String {
    val delta = now - epochMillis
    val minutes = delta / 60_000L
    val hours = delta / 3_600_000L
    val days = delta / 86_400_000L
    return when {
        minutes < 1L -> stringResource(R.string.time_just_now)
        hours < 1L -> stringResource(R.string.time_minutes_ago, minutes.toInt())
        days < 1L -> stringResource(R.string.time_hours_ago, hours.toInt())
        days < 7L -> stringResource(R.string.time_days_ago, days.toInt())
        else -> formatTimestamp(epochMillis)
    }
}

/** The sentence a purchase outcome says out loud, or `null` when there is nothing to say. */
@Composable
fun purchaseNoteText(note: PurchaseNote?): String? = when (note) {
    null -> null
    PurchaseNote.PURCHASED -> stringResource(R.string.pro_owned)
    PurchaseNote.PENDING_ACK -> stringResource(R.string.pro_ack_pending)
    PurchaseNote.NOT_COMPLETED -> stringResource(R.string.pro_cancelled)
    PurchaseNote.PRICE_UNAVAILABLE -> stringResource(R.string.pro_unavailable)
    PurchaseNote.RESTORED -> stringResource(R.string.pro_restored)
    PurchaseNote.NOTHING_OWNED -> stringResource(R.string.pro_nothing_owned)
    PurchaseNote.UNREACHABLE -> stringResource(R.string.pro_unreachable)
}
