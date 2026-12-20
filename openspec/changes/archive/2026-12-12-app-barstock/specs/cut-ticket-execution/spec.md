# Cut ticket execution

## Purpose

Turn a saved, current plan revision into work an operator can perform at the saw: a numbered, one-bar-at-a-time cut ticket whose every step has a stable identity and a recorded outcome, whose interruptions cost nothing, and whose completion writes the shop's stock exactly once — or not at all.

**Brief ids this spec owns:** brief §4.4 (execute the cut ticket), §5.5 `FR-CUT-001…009`, §7.9 (shop / saw mode), carried under brief §0.5 principles 2, 4 and 9, with brief §10.3 (error states), §10.4 (recovery), §11.1 (acceptance rows) and §13.6 (never-list) enforced here.

**Not owned here:** optimizer arithmetic and plan validity (`specs/cut-planning`), movements, remnants, labels and corrections (`specs/stock-ledger`), PDF/CSV/JSON rendering (`specs/reports-and-backup`), the paywall and entitlement state (`specs/pro-unlock`), navigation and global settings (`specs/workshop-experience`). Those are cited, never restated.

## Normative decisions

| Source | Binding on this spec | Deliberately not restated here |
| --- | --- | --- |
| annex A.3 | `Nm` integer lengths, supported range, `DisplayPrecision`, one canonical representation | the parsing grammar and conversion boundaries |
| annex A.4 | the one kerf / end-trim model; steps read `PlanBar.kerfNm`, `trimStartNm`, `trimEndNm` | the balance cases and worked examples |
| annex A.5 | `CutStepStatus` and `ExecutionStatus` as closed sets; status shown as label + shape | the other enums |
| annex A.6 | entity and field names used: `CutExecution`, `CutStepExecution`, `PlanBar`, `PlanRevision`, `AppSettings.largeTypeShopMode` | the full field table |
| annex A.8 | completion is one transaction keyed on `completionKey`; preview never mutates; one full-source `CONSUMPTION`, no second scrap | the movement list and correction semantics |
| annex A.19 | reservation semantics, the batch invariant, reconciliation's own-reservation verdicts, the job-effective candidate digest | the invariant's arithmetic and the `StockReservation` field rules |
| annex A.20 | `ExecutionBarOutcome` fields, the `UNTOUCHED` proposal rule, measured-versus-predicted variance, the legal state combinations | the entity table and the restore validations (annex A §A.20.8, owned by `specs/reports-and-backup`) |
| annex A.21 | the pre-work predicate and the post-work abandonment refusal | the execution status diagram |
| annex D §D2-a, §D2-b, §D2-c, §D2-d, §D23, §D24, §D26–§D28, §D30, §D32, §D34, §D36, §D37 | the binding corrections cited requirement by requirement below — purchase-option refusal, reservation adoption, own-versus-foreign reservation, the job-effective digest, the reservation-safe completion, untouched proposals, the per-bar outcome, measured variance, missing-versus-deferred, overrides, legal combinations and pre-work abandonment | the register's own wording |
| annex A.9 | shop mode is P0, ≥ 64 dp primary controls, `7 of 12 cuts`, safe exit | the five-destination navigation |
| annex A.10 | cut ticket execution is **Pro**; the printable step sequence stays available without it | price, paywall copy, gate placement elsewhere |
| annex A.14 | **ADD-007** per-device large type; **ADD-010** close-out with recorded shortfall | the other additions |
| brief §0.5 | principles 2 (no silent loss of parts), 4 (no stock mutation on preview), 9 (readable at the saw) | — |

**Localisation is not optional.** Every operator-visible string in this capability — button labels, status labels, progress, error copy — is an Android string resource with `en-US` as default and `ru-RU` shipped (annex A.1, `DEV-002`). Counts use plural-aware resources (`cut_ticket_progress`: `%1$d of %2$d cuts`). A literal in a Compose file is a defect.

## ADDED Requirements

### Requirement: Execution starts only from a saved, current plan revision (FR-CUT-001, FR-OPT-010, FR-OPT-015)

A cut execution SHALL bind to exactly one persisted `PlanRevision` and SHALL NOT exist without one. An optimizer result that has not been saved as a revision is not executable, because a ticket whose basis can vanish is not a ticket.

Starting SHALL be refused, with no `CutExecution` row written, when: the revision's `state` is `STALE` or `SUPERSEDED`, or no revision is named (an unsaved calculation); its `solverStatus` is `FAILED` or `CANCELLED` (annex A.7); the revision has no plan bar at all; the revision carries **any** `PURCHASE_OPTION` bar, even one; the job already holds a non-terminal execution (`IN_PROGRESS`, `AWAITING_RECONCILIATION`), which is resumed instead of duplicated; or the entitlement is not `PRO` (annex A.10) — checked **at start only**, never again mid-execution.

**A purchase option is never physical and never executable** (annex A.7, annex A.19, annex D §D2-a). A `StockOption` is a supplier offer, not a bar on the rack, so a revision containing even one purchase-option bar SHALL NOT start by any path — plan, ticket, scan, stocktake or reconciliation. The refusal SHALL name each purchase-option bar by material specification and length and SHALL offer `Receive stock`; the receipt SHALL write its ledger movement and advance the stock version, and the operator SHALL recalculate the plan against the then-current physical sources and start from that new revision. There SHALL be no partial start that skips the purchase bars, no silent substitution of one source for another, and no counting of a purchase-option bar as on-hand by the start check, the review or any total.

**Availability is re-validated atomically at start** (annex A.19.6, annex D §D2-d). A version comparison alone SHALL NOT block: on any stock-version mismatch the app SHALL re-read Room consistently and compare the **job-effective candidate digest** — the candidates and the quantities this job can actually see, in a deterministic order — before deciding. An unchanged digest SHALL NOT block; the app SHALL proceed and SHALL record that it re-validated. A changed digest SHALL block before any write, naming the changed input and offering recalculation. The start transaction SHALL re-validate the same digest atomically, so a check made while the plan was reviewed and the check performed at start cannot disagree, and a purchase option is never part of either computation.

The start transaction SHALL also **adopt** the job's `ACTIVE` piece reservation atomically (`adoptedByExecutionId`), in the same transaction that creates the execution's batch reservations in the quantity the plan uses, and SHALL NOT create a second reservation for that piece (annex A.19.4, annex D §D2-b). An adoption SHALL be refused when the reservation is not `ACTIVE`, belongs to another job, or names a piece whose status or length changed since it was made.

A refusal SHALL state the reason and the remedy, and SHALL leave the plan, the job and the stock untouched. `solverStatus: INFEASIBLE` MAY still carry plan bars for the parts it could place; those bars are executable and the unplaced parts stay unresolved for the shortfall rule below (DEC-cut-ticket-07).

#### Scenario: Stale revision is refused

- **WHEN** the operator taps `Start cutting` on a revision whose `state` is `STALE`
- **THEN** the ticket does not open, no execution row exists, and the screen says the plan is out of date because the stock list changed and must be recalculated before cutting

#### Scenario: Double-tap Start creates one ticket

- **WHEN** `Start cutting` is tapped twice on a job with no execution
- **THEN** exactly one execution and one set of step rows exist, and both taps land on the same ticket

#### Scenario: One purchase-option bar blocks the whole start

- **WHEN** a current revision carries nineteen on-hand bars and one purchase-option bar, and the operator taps `Start cutting`
- **THEN** no execution or step row is written, the refusal names that purchase bar by material specification and length, and the offered remedy is `Receive stock`

#### Scenario: Receipt, recalculation, then a start that is legal

- **WHEN** the operator receives the material so the option's bars now exist as stock, the stock version advances, the plan is recalculated to a new current revision with no purchase-option bar, and `Start cutting` is tapped
- **THEN** the ticket starts from the recalculated revision, and the earlier revision remains `SUPERSEDED`

#### Scenario: An irrelevant stock change does not block the start

- **WHEN** the global stock version advanced because material this job cannot use was received, while the job-effective candidate digest is unchanged, and the operator starts the ticket
- **THEN** the ticket opens from the same revision, and the execution records that availability was re-validated rather than blocked

### Requirement: The step model — stable identity, plan order, integer Nm (FR-CUT-001, FR-CUT-003)

At start, in the same transaction that creates `CutExecution`, the system SHALL create one `CutStepExecution` per plan step, copied from the revision in plan order. A step SHALL carry its own stable `id`; `planBarId` and `sequence`; the `partId` it produces; `plannedNm` as an integer `Nm` copied from the revision; and `status: NOT_STARTED`.

Kerf and trim SHALL NOT be copied onto the step. A step reads them from its `PlanBar`, so the ticket, the plan screen and the report cannot disagree about the same number (brief §13.3, annex A.4). The displayed cut number and total (`7 of 12 cuts`) SHALL be derived from the order `(PlanBar.sequence, step sequence)` and SHALL NOT be stored, so no renumbering is possible and no printed number can drift from the ticket (DEC-cut-ticket-02). A step SHALL never be deleted, re-identified or re-used; a re-plan produces a new revision and a new execution with its own numbers. Dimensions render from stored `Nm` at the revision's `precision`, always with their unit visible (annex A.3, brief §6.2, §10.1).

#### Scenario: Steps survive a UI rebuild

- **WHEN** the ticket is closed and reopened
- **THEN** every step has the same id, sequence, `plannedNm` and status it had before, and the total reading is unchanged

#### Scenario: Kerf is read, not copied

- **WHEN** a step's bar shows its kerf assumption
- **THEN** the value is the `PlanBar.kerfNm` of the revision, and no step-local kerf field exists

### Requirement: Step status semantics — only Completed is a produced piece (FR-CUT-002)

`CutStepStatus` SHALL be exactly `NOT_STARTED`, `COMPLETED`, `SKIPPED`, `PROBLEM`, `REPLANNED` (annex A.5). The operator sets `COMPLETED`, `SKIPPED` and `PROBLEM`; `REPLANNED` is written by the system only, for a step that was not performed and whose work moved into a newer revision (DEC-cut-ticket-03). `SKIPPED`, `PROBLEM` and `REPLANNED` SHALL NOT count as fulfilled pieces anywhere — not in progress, not in completed part quantities, not in the review, not in the report. Every status renders as a localised label plus a distinct shape or icon, never colour alone (brief §7.2, §11.3).

`Done` is one tap, because the saw is used repeatedly. `Skipped` and `Problem` SHALL require an explicit confirmation that names the consequence, and `PROBLEM` SHALL require a non-empty `issueNote`. While the execution is `IN_PROGRESS` a status MAY be re-marked — including back to `NOT_STARTED` — and the stored status and timestamp reflect the latest transition only (DEC-cut-ticket-04).

#### Scenario: Skipped is not output

- **WHEN** eleven steps are `COMPLETED` and one is `SKIPPED`
- **THEN** progress reads `11 of 12 cuts`, and the produced quantity for that part excludes the skipped piece

#### Scenario: Problem needs words

- **WHEN** the operator taps `Problem` and confirms without a note
- **THEN** the status is not saved and the note field is named as required

### Requirement: One source bar at a time, and navigation never changes a status (FR-CUT-003)

The ticket SHALL present the plan's bars in plan order, one current bar at a time, with the header identifying the job and the selected piece or batch. The current step's part label and cut length are the main content; the bar's other steps remain visible with their statuses.

Navigation SHALL move one step forward or back in the derived order, cross bar boundaries without losing anything, and offer an explicit jump to a bar's first unresolved step. Navigation SHALL NOT change any step's status, actual value or note, and SHALL NOT hide resolved steps — a hidden skipped step is a silent loss of parts (brief §0.5 #2).

#### Scenario: Crossing a bar boundary

- **WHEN** the operator taps `Next` on the last step of bar 1
- **THEN** bar 2 becomes current, its header shows bar 2's stock identity, and bar 1's statuses are unchanged

### Requirement: Actual measurement sits beside the plan, never over it (FR-CUT-005)

The operator SHALL be able to record the measured result of a step. `actualNm` is stored beside `plannedNm` as an integer `Nm` parsed under annex A.3; `plannedNm` SHALL NOT be overwritten, recomputed or cleared. An ambiguous or out-of-range entry is a parse error with examples, never a guess and never a clamp (brief §6.2, annex A.3).

Recording an actual SHALL trigger a re-validation of the rest of that bar with the actual substituted, using `specs/cut-planning`'s validator — this spec owns the trigger and the consequence, not the arithmetic. Exactly two outcomes exist: the bar still balances against its remaining steps, so the deviation is retained and the ticket continues; or the balance cannot hold, so the execution enters a derived **blocked** state in which no further step may be resolved and completion is refused until the actual is corrected or the job is replanned, and the screen states that the plan can no longer be treated as valid, naming the bar and the term (brief §4.4.5). The blocked state SHALL be derived on read, not stored (DEC-cut-ticket-06).

**A measured value is accepted where it differs from the prediction** (annex A.20.4, annex D §D28, §D34). A measured remainder or measured source length SHALL NOT be rejected merely for exceeding or falling short of `PlanBar.remainderNm` or `PlanBar.lengthNm`, and SHALL NOT be silently replaced by the predicted value: the prediction stays immutable and the actual is stored beside it. Exactly one condition blocks a settled outcome — a **reconstructable** physical-balance failure, measurable from the complete actuals as annex A §A.20.4 defines it — and it SHALL block naming the failing term. Where the balance is not reconstructable because an actual was not recorded and the operator nonetheless settles the bar's outcome, the variance SHALL be persisted as `varianceAcknowledged` with a **non-blank** `varianceNote`, and a bare `true` with a blank note SHALL be refused. `varianceAcknowledged` SHALL NOT waive a reconstructable failure and SHALL NOT waive any combination check annex A §A.20.6 makes mandatory. A remainder the operator did not measure is a **deferral**, not a variance, and SHALL be recorded as `AWAITING_CONFIRMATION` rather than as an acknowledgement. The variance SHALL remain visible on the `ExecutionBarOutcome` row and in the report.

#### Scenario: Short part is recorded, not hidden

- **WHEN** a planned 1200 mm part measures 1197 mm
- **THEN** `plannedNm` still holds 1200 mm, `actualNm` holds 1197 mm, and both are visible on that step and in the report

#### Scenario: Deviation invalidates the remaining cuts

- **WHEN** the recorded actual leaves a bar unable to yield its remaining planned parts
- **THEN** the ticket blocks, names the bar and the failing term, and offers `Recalculate plan` instead of `Confirm`

#### Scenario: A measured remainder differs from the prediction

- **WHEN** a bar was predicted to leave 59 5/8 in, every actual on that bar is recorded so the balance closes, and the operator measures 58 3/4 in
- **THEN** the actual remainder is stored on the outcome, `PlanBar.remainderNm` still reads 59 5/8 in, and no variance acknowledgement is asked for

#### Scenario: The acknowledgement cannot stand in for arithmetic

- **WHEN** every actual on a bar is recorded, the balance does not close, and the operator ticks the variance acknowledgement with a note
- **THEN** the completion is refused naming the failing term, and the note does not make the bar pass

### Requirement: A job is not complete while requested parts are unresolved (FR-CUT-004, ADD-010)

Completion without a shortfall SHALL require zero steps in `NOT_STARTED`, `SKIPPED`, `PROBLEM` or `REPLANNED`, and zero unplaced parts on the revision.

When either condition fails, `Confirm and update stock` SHALL be unavailable and SHALL say why in plain counts — never a disabled control with no reason (brief §7.12). The operator MAY instead close the job **with a recorded shortfall**: a deliberate second action that requires a non-empty reason, is stored as the execution's `operatorNote`, and is reconstructable from the unresolved steps and the revision's unplaced list (DEC-cut-ticket-11). A shortfall close SHALL appear in History and in the job's report with the unresolved counts and the reason, and SHALL never drop unplaced parts from the record (brief §13.6).

#### Scenario: Shortfall needs a reason

- **WHEN** two steps are `SKIPPED` and the operator chooses to close the job
- **THEN** a non-empty reason is required, and the History entry and the report carry it with `10 of 12 produced`

#### Scenario: Silent completion is impossible

- **WHEN** any requested part is unresolved and no shortfall was recorded
- **THEN** no completion call is issued and the job does not reach `COMPLETED`

### Requirement: Interruption, process death and restart lose nothing but a half-typed field (FR-CUT-006, brief §8.8)

The execution SHALL survive process death and device restart at every stage this capability owns: saw mode, step resolution, actual entry, and the reconciliation review. The state is persisted in Room as each event happens, never batched in UI state:

| Persisted | Recomputed on read |
| --- | --- |
| `CutExecution`: `status`, `startedAt`, `finishedAt?`, `operatorNote?`, `completionKey` | the derived cut number and total |
| every `CutStepExecution`: `status`, `actualNm?`, `issueNote?`, `completedAt?` | per-bar and per-part progress |
| `AppSettings.largeTypeShopMode` (device preference) | the next unresolved step, whether completion is possible, the review's proposed movements and shortfall counts before the completion commits, and whether the revision is still `CURRENT` |
| `ExecutionBarOutcome` rows, written by the completion transaction | nothing: a reconciled ticket reads them as recorded and never re-proposes them |

On resume the ticket SHALL open at the **first unresolved step** in derived order; the step cursor is transient and is not persisted (DEC-cut-ticket-05). A field being typed at the moment of death may be lost; no status, recorded actual or note may be. `Resume cutting` SHALL appear on Home and on the job while an execution is non-terminal, and SHALL NOT appear for a reconciled one.

#### Scenario: Killed at the saw

- **WHEN** steps 1–6 are `COMPLETED`, step 7 has `actualNm` recorded, and the process is killed
- **THEN** reopening resumes at the first unresolved step with all six statuses and the recorded actual intact

#### Scenario: Killed inside the review

- **WHEN** the process dies while the reconciliation review is open
- **THEN** reopening returns to the review with the same derived content and no stock movement written

### Requirement: The review mutates nothing (FR-CUT-007, brief §4.4.7, annex A.8)

Before any stock changes, the ticket SHALL show a reconciliation review containing the pieces and batches proposed as consumed with their quantities, completed versus requested quantity per part, each bar's **predicted** remainder with the operator's not-yet-recorded choice, the kerf and trim totals read from the `PlanBar`s, unresolved steps, unplaced parts, and the sentence that no inventory has changed yet (brief §7.12). A predicted remainder SHALL be shown with no disposition of its own: a disposition exists only on a durable `ExecutionBarOutcome` written by the completion transaction (annex A.5, annex A.20, annex D §D30).

The review SHALL write no stock movement, no `StockPiece` status, no plan state and no job status (brief §0.5 #4, `FR-STK-007`, annex A.8). It is a projection of recorded step outcomes, not a draft ledger.

**A bar with no physical work is proposed untouched** (annex A.20.3, annex D §D24). A plan bar with **no** `COMPLETED` step and **no** `PROBLEM` step SHALL be proposed as `UNTOUCHED` — including the all-`NOT_STARTED`, all-`SKIPPED`, all-`REPLANNED` and mixed cases — because "not completed" is not "consumed". A bar carrying at least one `COMPLETED` or `PROBLEM` step SHALL be proposed as `CONSUMED`. The operator SHALL confirm the physical outcome of **every** source, and no proposal SHALL commit without that confirmation. Overriding a proposed-`UNTOUCHED` bar to `CONSUMED` SHALL require a non-blank reason, persisted on the `ExecutionBarOutcome` row (`overrideReason`) **and** on the movement that consumption writes (`StockMovement.reason`), because a justification that survives only on one of the two is unexplained history (annex D §D32). A confirmed `UNTOUCHED` source SHALL close its reservation as `RELEASED` and SHALL write **no** physical movement.

**Every consumed source needs a remainder decision, and a missing choice is not a deferred one** (annex A.20.5, annex D §D30, §D36). Confirmation SHALL be allowed only when every source proposed or confirmed `CONSUMED` carries an explicit decision — `REUSABLE` with a measured length, `SCRAP`, `NONE`, or an explicit `AWAITING_CONFIRMATION`. An absent choice SHALL be a validation error that blocks the confirm control, names the bar and its source, and says what is missing and which choices exist; it SHALL write nothing and SHALL resolve nothing by default. An explicit `AWAITING_CONFIRMATION` SHALL be a recorded operator decision that survives the completion transaction on the `ExecutionBarOutcome` row, appears in the job's reconciliation summary and stays answerable later. The two states SHALL be distinct in the UI and in the model: an unanswered source is the blocking validation state `UI-INCOMPLETE`, which has no stored value, while a deferred decision is the recorded state `UI-PENDING`, backed by a persisted `AWAITING_CONFIRMATION`. Neither SHALL be rendered or derived as the other, and an absent value SHALL NEVER be stored, rendered or reported as a deferred decision. A `REUSABLE` choice below `AppSettings.minReusableNm` SHALL still prompt "save anyway or scrap?" and SHALL NEVER be auto-scrapped or auto-added to stock (brief §13.6, `ADD-004`). A remainder marked `SCRAP` SHALL be an outcome that writes **no** movement, because its source bar has already left inventory in full through its one `CONSUMPTION` (annex A.8, annex A.20.6, annex D §D27).

#### Scenario: Review is not a write

- **WHEN** the review is opened, scrolled and abandoned
- **THEN** the movement count, piece statuses and job status are unchanged

#### Scenario: Untouched bar is not consumed

- **WHEN** a bar's steps were never resolved
- **THEN** it is proposed untouched and confirmation does not consume it without a recorded override

#### Scenario: Every step skipped is still untouched

- **WHEN** a bar's three steps are all `SKIPPED` and no step on it is `COMPLETED` or `PROBLEM`
- **THEN** the review proposes that bar `UNTOUCHED`, and confirming releases its reservation without writing a consumption

#### Scenario: A mixed bar with no completed or problem step is untouched

- **WHEN** one bar carries two `SKIPPED` steps and one `REPLANNED` step, and another bar carries a `COMPLETED` step
- **THEN** the first bar is proposed `UNTOUCHED` and the second `CONSUMED`, and the operator confirms each one separately

#### Scenario: Unanswered remainder blocks the confirmation

- **WHEN** a consumed source has no remainder decision and the operator presses `Confirm and update stock`
- **THEN** the confirmation is refused, the bar is named with the missing choice and the available choices, and nothing is written

#### Scenario: An explicit deferral is a recorded decision

- **WHEN** the operator chooses `AWAITING_CONFIRMATION` for one remainder and confirms
- **THEN** the bar commits with that decision recorded on its outcome row, the reconciliation summary shows it as answerable later, and it is not counted as stock

#### Scenario: An override is explained twice

- **WHEN** a proposed-`UNTOUCHED` bar is overridden to `CONSUMED` with a non-blank reason
- **THEN** the reason is stored on the outcome row and on the consumption movement, and an empty reason blocks the override

### Requirement: Completion is one transaction, applied once (FR-CUT-007, FR-STK-008, annex A.8)

Confirmation SHALL apply exactly one atomic completion transaction, keyed on the `CutExecution.completionKey` created at start. The movement set, the ledger rules and the rollback semantics are annex A.8 and `specs/stock-ledger`; this spec owns the trigger and the identity.

**One consumption per consumed source, and no second negative movement** (annex A.8, annex A.20.6, annex D §D27). For each source the operator confirmed as `CONSUMED` the transaction SHALL write **exactly one** full-source `CONSUMPTION`, which takes the whole bar out of inventory. A `REUSABLE` remainder MAY add its single `OFFCUT_CREATED`; a remainder marked `SCRAP` SHALL write **no** movement at all — it is `ExecutionBarOutcome.remainderDisposition`, it creates no piece and it carries no quantity. `MovementType.SCRAP` SHALL be used only for material that already exists in inventory and is being discarded from the rack, never for a remainder of an already-consumed source bar. This is where the brief's phrase "scrap movement" is resolved, and the resolution is stated with the quotation rather than left to the reader: a remainder of an already-consumed source bar is an **outcome**, not a movement (annex A §A.24.4, annex D §D33). No path in this capability — reconciliation, a scan shortcut, a correction or a resume — SHALL write a second negative movement for such a remainder, and the ledger's half of the contract is `specs/stock-ledger` — `Atomic, idempotent reconciliation` and `Remainder disposition after a completed job` — cited, never restated.

The same transaction SHALL write one `ExecutionBarOutcome` row per physical plan bar and close the execution's own reservations — `CONSUMED` for a consumed source, `RELEASED` for a confirmed-`UNTOUCHED` one — or write none of these at all (annex A.8, annex A.19.3, annex A.20.1; `One durable outcome per physical bar, and the prediction is never rewritten`). This is the one place annex A §A.19 permits a committed state in which on-hand falls below an active reserved quantity, and this capability SHALL use it only by closing precisely the reservations the consuming execution owns, in the same all-or-nothing transaction; it SHALL NOT release, re-point, re-create or borrow a reservation it does not own (`D23`, `D2-c`), and no manual `SCRAP`, `ADJUSTMENT` or `CORRECTION` in `specs/stock-ledger` may undercut another job's hold.

`completionKey` is a UUID created once when the execution starts. The transaction is keyed on it and a unique constraint makes a second apply a **no-op that returns the first result**, not an error and not a second set of movements. On success the execution becomes `RECONCILED`, `finishedAt` is set, and the ticket becomes read-only. A double tap, a re-open of a completed ticket, and a crash after commit but before the screen updated SHALL all end in the committed result displayed once, with no second confirmation offered. Re-opening a reconciled ticket SHALL display the persisted `ExecutionBarOutcome` rows and their movements as recorded, and SHALL NOT re-propose any source for confirmation: the write path is not reachable again, so a resolved remainder can be answered later but a committed decision can never be re-taken.

#### Scenario: Double tap Confirm

- **WHEN** `Confirm` is tapped twice in quick succession
- **THEN** one set of movements exists, the execution is `RECONCILED` once, and the operator sees the summary rather than an error

#### Scenario: Crash after commit

- **WHEN** the process dies between the commit and the success screen
- **THEN** the next launch shows the reconciled summary, and `Resume cutting` is not offered for that job

#### Scenario: Reopened ticket is read-only

- **WHEN** a reconciled execution is opened from History
- **THEN** it shows the persisted outcomes and movements as recorded and offers no `Done`, `Skipped`, `Problem` or `Confirm` control

#### Scenario: The remainder is an outcome, not a second movement

- **WHEN** a consumed bar leaves a 12 in remainder that the operator marks `SCRAP`
- **THEN** exactly one full-source `CONSUMPTION` and one outcome row exist, no `SCRAP` movement exists, and the batch on-hand is unchanged by the disposition

#### Scenario: A reconciled ticket never re-proposes its sources

- **WHEN** a reconciled ticket carrying one `UNTOUCHED`, one `CONSUMED` and one `AWAITING_CONFIRMATION` outcome is re-opened
- **THEN** all three are shown as recorded, none is offered for confirmation again, and only the deferred remainder stays answerable in place

### Requirement: One durable outcome per physical bar, and the prediction is never rewritten (FR-CUT-005, FR-CUT-007, annex A §A.20)

Actual per-bar results SHALL live in `ExecutionBarOutcome`, never in `PlanBar` (annex A.6, annex A.20.1, annex D §D26). The completion transaction SHALL create **exactly one** row per **physical** plan bar of the reconciled execution — unique on `(executionId, planBarId)`, with no row for a bar that does not exist and no second row for the same bar — in the same Room transaction as the ledger effects it records, so a movement and its outcome are written together or not at all. A `PURCHASE_OPTION` bar SHALL have no outcome, because it can never execute (annex A.7, annex D §D2-a).

Each row SHALL carry `executionId`, `planBarId`, `sourceKind`, `sourceId?`, `sourceDisposition`, `plannedLengthNm`, `actualSourceLengthNm?`, `actualRemainderNm?`, `remainderDisposition?`, `offcutPieceId?`, `consumptionMovementId?`, `overrideReason?`, `varianceAcknowledged`, `varianceNote?`, `createdAt`, `updatedAt` and `resolvedAt?`, with annex A §A.20.1's meanings and constraints. `plannedLengthNm` SHALL be copied from `PlanBar.lengthNm` at reconciliation so a variance can be displayed, and SHALL NEVER be re-derived from the actual.

`PlanBar` SHALL NOT be updated by execution, reconciliation, reporting or resume. It carries predictions only — `lengthNm`, `remainderNm`, trims, kerf, parts — and no disposition, no measured value and no offcut reference; `PlanBar.remainderDisposition` SHALL NOT exist in the schema, a backup payload or a report (annex A.6, annex A.20.2, annex D §D26, §D30).

A later remainder resolution SHALL **update the same row** — its `remainderDisposition`, `offcutPieceId` / `consumptionMovementId` as applicable, `resolvedAt` and `updatedAt` — and SHALL NOT append a second outcome for that `planBarId`; `createdAt` stays the reconciliation time (annex A.20.7, annex D §D32). Each row's `(sourceDisposition, actualRemainderNm, remainderDisposition, offcutPieceId, movements)` tuple SHALL be one of annex A §A.20.6's legal combinations, and a tuple outside that set SHALL be refused naming the failing element (annex D §D34). An override's non-blank reason SHALL be persisted on this row and on the movement it produced, and neither copy SHALL be derived from the other at read time.

#### Scenario: One outcome per physical bar, and none for a purchase bar

- **WHEN** a reconciled execution covers three on-hand bars and one purchase-option bar
- **THEN** three `ExecutionBarOutcome` rows exist, the purchase bar has none, and the whole set was committed with the movements

#### Scenario: A later resolution updates, never appends

- **WHEN** a deferred remainder is measured the next day and its outcome is resolved twice
- **THEN** one row exists for that plan bar, it carries the later disposition, `resolvedAt` and a later `updatedAt`, and `createdAt` is still the reconciliation time

#### Scenario: Reconciliation leaves the prediction alone

- **WHEN** a bar whose `remainderNm` predicted 40 in closes with a measured 38 in remainder
- **THEN** `PlanBar.remainderNm` still reads 40 in, the outcome carries 38 in, and no code path rewrote the plan bar

### Requirement: A failed completion changes nothing and says so calmly (FR-CUT-007, brief §10.3, §10.4)

Any failure inside the completion — a persistence error, a refusal by the ledger's checks, an interrupted transaction — SHALL leave stock, movements, piece statuses, job status and every step row exactly as they were before the attempt, and SHALL report an actionable error with a retry. No raw stack trace, no partial write, no silent retry loop (brief §10.3). The retry SHALL reuse the same `completionKey`, so a transaction that actually committed is never applied again.

**An own reservation is not a conflict** (annex A.19.5, annex D §D2-c). Reconciliation SHALL validate the physical state **and** the reservation owned by the same execution, deciding all four verdicts before any write: a bar held by an `ACTIVE` reservation this execution owns or adopted is **expected**, and the consumption SHALL close that reservation in the same transaction; a bar held by **another** execution's `ACTIVE` reservation SHALL block, naming that execution and its job; a reservation the plan relied on that is missing or already closed SHALL block, naming the lost reservation; and a bar that is gone, shorter than the plan's length or of a different material SHALL block, naming the source conflict and the term that failed. Those four verdicts are annex A §A.19.5's table, cited rather than reconstructed here. A source reading `RESERVED` because of this execution's own reservation SHALL NOT be treated as unavailable, and reconciliation SHALL NOT release, re-create or re-point another execution's reservation. Each refusal SHALL name the piece or batch and its recorded state, SHALL write nothing, and SHALL leave the execution `AWAITING_RECONCILIATION` with all step data intact; the only non-destructive remedies are recalculating the plan or correcting inventory in `specs/stock-ledger`, and this spec SHALL NOT resolve it by writing stock.

#### Scenario: Inventory moved under the plan

- **WHEN** a planned offcut was scrapped in Inventory after the plan was saved, and the operator confirms
- **THEN** the completion is refused naming that offcut, and nothing is consumed

#### Scenario: Persistence error keeps the ticket

- **WHEN** the transaction fails on a storage error
- **THEN** the operator is told the stock was not changed and can retry, and every step status is still there

#### Scenario: The ticket's own reservation is not a conflict

- **WHEN** a source bar reads `RESERVED` because the reservation this execution created at start holds it, and the operator confirms that bar as consumed
- **THEN** the consumption is written, the reservation closes `CONSUMED` with the same transaction, and no conflict is reported

#### Scenario: Another execution's reservation blocks before any write

- **WHEN** a source bar the plan named is held by a different execution's `ACTIVE` reservation
- **THEN** reconciliation is refused before any write, naming that execution and its job, and every other bar's reservation and status is left exactly as it was

### Requirement: Shop / saw mode — high contrast, one step, no delay (FR-CUT-008, ADD-007, brief §7.9)

Shop mode is a mode of the execution, entered from the ticket, and it is **Pro** under annex A.10; entitlement is checked at start only, so an execution that already exists stays resumable and completable when entitlement is `FREE` or `UNKNOWN_OFFLINE` (DEC-cut-ticket-08).

In shop mode the app SHALL: render the slot's declared palette in its highest-contrast surface/on-surface pairing and raise the type scale — a mode of the one theme, never a second palette (annex A.11, DEC-cut-ticket-09); show the job and the current stock piece in a compact header and **one current step** in the main area, with step number, part label, cut length at the largest type, tabular numerals and the unit visible; show progress as a count, `7 of 12 cuts`, from a plural resource, where a percentage MAY accompany it and SHALL NEVER replace it; size primary controls at **≥ 64 dp** with ≥ 8 dp separation, easily hit by a thumb at arm's length; distinguish `Done` (primary, one tap), `Skipped` and `Problem` by label, position and confirmation as well as colour (annex A.5, brief §11.3); omit global navigation and non-essential chrome, keeping only the step, the progress reading, the three actions and the bar switcher; change step without a transition animation whose completion gates the next action, reflecting a resolved status immediately; exit safely on Back, keeping the execution `IN_PROGRESS` and clearing nothing (DEC-cut-ticket-12); and honour a **large-type toggle** persisted per device in `AppSettings.largeTypeShopMode`, independent of the system font scale, applied to shop mode only and surviving restart (`ADD-007`, annex A.6, annex A.14). Shop mode SHALL remain legible at 360 dp width and at the largest system font scale (brief §11.3).

#### Scenario: Progress is a count

- **WHEN** six of twelve steps are `COMPLETED`
- **THEN** the persistent reading is `6 of 12 cuts` in the active locale, not `50%` alone

#### Scenario: Back is a safe exit

- **WHEN** the operator taps Back mid-ticket
- **THEN** shop mode closes, the execution stays `IN_PROGRESS`, no dialog blocks the exit, and Home offers `Resume cutting`

#### Scenario: Large type survives restart

- **WHEN** the large-type toggle was turned on and the app is restarted
- **THEN** shop mode opens large on that device while the rest of the app is unaffected

### Requirement: The printable step sequence is the same revision, the same numbers (FR-CUT-009)

An operator SHALL be able to view and print the step sequence of the revision the ticket uses, without starting an execution and without a Pro entitlement (annex A.10 keeps the plan document free).

The sequence SHALL name the `PlanRevision` it came from by id and creation time, so a printed sheet can be matched to a ticket; number its steps exactly as the ticket does, from one derivation `(PlanBar.sequence, step sequence)`, so a sheet and a screen never disagree; read lengths, kerf, trim and remainders from the persisted revision at its `precision`, with no recomputation and no second rounding rule (brief §6.3, `FR-EXP-004`); and carry the kerf and trim assumptions of each bar, and the unplaced parts, where the ticket carries them. Page layout, typography and the renderer are `specs/reports-and-backup`; this spec owns only identity, numbering, source and the no-recompute rule.

#### Scenario: Sheet matches the screen

- **WHEN** the printed sequence for a revision is compared with shop mode for the same revision
- **THEN** every cut carries the same number, part label and length

#### Scenario: Printing creates no execution

- **WHEN** the sequence is viewed or printed for a revision with no execution
- **THEN** no `CutExecution` row appears and the job status is unchanged

### Requirement: History and audit — who cut what, against which revision (FR-CUT-001, FR-CUT-003, FR-CUT-006)

Every execution SHALL be listed in the job's history and in History with job, `planRevisionId`, `startedAt`, `finishedAt?`, `status`, counts by step status, the operator note or shortfall reason, and whether the plan revision is still current. Each step SHALL retain its recorded status, `plannedNm`, `actualNm?`, `issueNote?` and the time of its latest transition (`completedAt?`), so a later reader can reconstruct what was done.

A `RECONCILED` execution SHALL be immutable in this capability: no edit control, no way to re-open it for changes, and no path that rewrites its steps. A mistake after reconciliation is corrected only through `specs/stock-ledger`'s correction flow with a reason, and the original movements stay visible. An `ABANDONED` execution — a state reachable only before physical work (`A revision that stops being current ends the execution without writing stock`) — SHALL be listed with its recorded steps and the explicit statement that no stock was changed.

#### Scenario: Reconciled entry cannot be edited

- **WHEN** a reconciled execution is opened
- **THEN** the only actions are view and share, and the correction remedy points to the ledger's correction flow

#### Scenario: Abandoned entry is honest

- **WHEN** an execution abandoned before any physical work appears in History
- **THEN** it shows its steps and states that no stock movement was written

### Requirement: A revision that stops being current ends the execution without writing stock (FR-OPT-010, FR-CUT-006)

If the execution's revision becomes `STALE` or `SUPERSEDED` while the execution is non-terminal, no further step may be resolved and completion is refused, whatever the step statuses say. The ticket shows the plan-stale state naming the revision and the remedy (`Recalculate plan`, owned by `specs/cut-planning`).

**Ending an execution without writing stock is legal only before physical work** (annex A.21.1, annex A.21.2, annex D §D37). The predicate is annex A §A.21.1's, cited rather than re-derived: the execution is `NOT_STARTED` or `IN_PROGRESS`, **no** step is `COMPLETED`, **no** step is `PROBLEM`, and **no** step carries a recorded `actualNm`. A `SKIPPED` step alone SHALL NOT make an execution post-work, because nothing physical happened; one `COMPLETED` step, one `PROBLEM` step or one recorded actual measurement does.

When a newer revision for the job exists **and the predicate holds**, the system SHALL mark the execution's unresolved steps `REPLANNED` and set the execution `ABANDONED`, preserving every recorded step, releasing the execution's own `ACTIVE` reservations as `RELEASED` with no movement, and writing no stock movement (DEC-cut-ticket-03, annex A.21.2). The abandonment SHALL still be confirmed explicitly and SHALL be recorded, and only then MAY the app state that no stock changed — because in that state the statement is true.

When the predicate does **not** hold, the app SHALL keep the execution **and its reservations** and SHALL require **reconciliation** or `specs/stock-ledger`'s correction flow (annex A.21.3). It SHALL NOT offer a path that marks the steps `REPLANNED`, releases the reservations, deletes the ticket or closes the job around it, and it SHALL NOT state or imply that no stock changed. The refusal SHALL be a blocking validation error with a remedy — resource key `execution.abandon.blocked_physical_work` — that states the counted evidence (completed steps, problem steps, measured steps) and names the two legal paths. Cuts already made under the invalidated revision are corrected through `specs/stock-ledger`'s correction flow; this spec SHALL NOT complete them. A new execution starts from the new revision with its own numbering, and the earlier printed sheet remains identifiable by its revision id.

#### Scenario: A bar that was cut cannot be abandoned

- **WHEN** the revision is superseded after two steps are `COMPLETED`, and the operator chooses to end the execution
- **THEN** the request is refused naming the two completed steps, the execution stays non-terminal with its reservations intact, and no wording claims that no stock changed

#### Scenario: Pre-work abandonment releases cleanly

- **WHEN** the revision is superseded while every step is `NOT_STARTED` or `SKIPPED` and none is measured, and the operator confirms the abandonment
- **THEN** the unresolved steps become `REPLANNED`, the execution becomes `ABANDONED`, its reservations are `RELEASED`, and no stock movement exists

#### Scenario: Parts edited mid-ticket

- **WHEN** the part list is edited while an execution is `IN_PROGRESS` and no step has been completed, reported as a problem or measured
- **THEN** the ticket blocks, the execution is abandoned once a new revision exists, and no stock movement was written

## Error states

Every state below is a required, localised screen state with calm, actionable copy and no raw diagnostics (brief §10.3). None of them writes stock.

| State | Trigger | Operator sees | Guaranteed |
| --- | --- | --- | --- |
| Plan stale at start | revision `STALE` / `SUPERSEDED` | why the plan is out of date and that it must be recalculated before cutting | no execution row |
| Plan stops being current mid-execution | edit after the plan was saved | the ticket is blocked, revision named, `Recalculate plan` offered | steps preserved, no movement |
| Purchase option in the revision at start | the revision carries any `PURCHASE_OPTION` bar | every purchase bar named by specification and length, with `Receive stock` and recalculation | no execution row, no substitution |
| Remainder decision missing | a `CONSUMED` source has no remainder choice in the review | the bar, the missing choice and the choices available | confirmation blocked, nothing written |
| Abandonment after physical work | stale or superseded revision once a step is completed, reported as a problem or measured | the counted evidence and the two legal paths, reconciliation or correction | execution and reservations kept, no "no stock changed" claim |
| Unplaced parts remain | revision carries unplaced parts | the count and the parts that could not be placed, with the plan's reasons | completion refused without a shortfall |
| Unresolved steps at completion | any `NOT_STARTED` / `SKIPPED` / `PROBLEM` / `REPLANNED` | which cuts are unresolved and the shortfall route | no completion call |
| Inventory changed since the snapshot | the job-effective candidate digest changed, another execution's reservation, a lost reservation, or a real source conflict | the named changed input, reservation or failing term, with recalculate / correct-inventory remedies | no movement, execution still `AWAITING_RECONCILIATION` |
| Deviation invalidates the plan | actual breaks the bar balance | the bar and failing term, and that the plan can no longer be treated as valid | no completion, no movement |
| Persistence error | any failed write or transaction | the operation did not apply, stock is unchanged, retry offered | nothing partial |
| Double apply | second confirm on the same `completionKey` | the first, committed result — not an error | one movement set |
| Resume failure | execution row present but its revision or bars unreadable | the execution is listed with the damage named and no resume action | no stock change, no silent delete |
| Invalid actual | unparsable or out-of-range measurement | a parse error with examples and the field named | `plannedNm` untouched, step status unchanged |
| Free tier start | entitlement not `PRO` at start | the Pro explanation at the action that needs it | plan, job and stock untouched |

## Decisions taken in this spec

- **DEC-cut-ticket-01** — One non-terminal execution per job; a second `Start` resumes instead of creating one. Rejected: parallel tickets per revision — multi-station cutting is `FR-STK-015` P2, and two open tickets are the shape that lets two operators double-consume the same bar.
- **DEC-cut-ticket-02** — The global cut number and total are derived from `(PlanBar.sequence, step sequence)`, never stored. Rejected: a stored `cutNumber` — a second copy of an ordering that a re-read can change, and exactly the field a printed sheet can disagree with.
- **DEC-cut-ticket-03** — `REPLANNED` is written only by the system, and only for a step that was not performed when a newer revision supersedes its execution. Rejected: a fourth operator button — brief §4.4.4 names three operator outcomes, and a button meaning "someone else will cut this" invites a resolution the operator did not perform.
- **DEC-cut-ticket-04** — `Done` is one tap; `Skipped` and `Problem` require a confirmation, and `Problem` requires a note. Rejected: confirming every action — the saw is used dozens of times per bar, and a confirm on the happy path is the delay brief §7.9 forbids.
- **DEC-cut-ticket-05** — On resume the ticket opens at the first unresolved step; the step cursor is not persisted. Rejected: persisting a cursor — annex A.6 fixes the field list, and a cursor is transient navigation rather than truthful work state; the resolution state is what must survive.
- **DEC-cut-ticket-06** — A deviation is judged by re-running `specs/cut-planning`'s validator over the bar's remaining steps; the resulting blocked state is derived, not stored. Rejected: a tolerance threshold owned here — a second arithmetic rule beside the one engine is the drift brief §13.3 forbids.
- **DEC-cut-ticket-07** — `INFEASIBLE` may carry plan bars, and those bars are executable. This is an interpretation of annex A.7 point 4, recorded so a later reader can overturn it deliberately. Rejected: refusing every `INFEASIBLE` plan — it would block the real case where a shop cuts what the material allows and closes with a shortfall, which `FR-CUT-004` exists to permit.
- **DEC-cut-ticket-08** — The Pro gate is checked when an execution starts and never again on that execution. Rejected: gating each step or the confirmation — it would strand recorded work behind a purchase and contradict annex A.10's rule that Pro never locks data the user already created.
- **DEC-cut-ticket-09** — Shop mode is a mode of the declared palette at its highest-contrast pairing, not a second theme. Rejected: a separate high-contrast palette — two palettes for one slot is the drift `scripts/core/palette.mjs` exists to catch.
- **DEC-cut-ticket-10** — The review's *draft* operator choices (consumption overrides, disposition picks) are not persisted; they are re-derived on return. This bounds only the uncommitted draft: once the completion transaction commits, the confirmed result is durable as `ExecutionBarOutcome` and is read back as recorded, never re-derived (`DEC-cut-ticket-13`). Rejected: draft movement rows — a second source of truth about stock that another screen could read by mistake.
- **DEC-cut-ticket-11** — The shortfall record is a required `operatorNote` plus derivable counts, not a new column. Rejected: a `shortfallJson` field — annex A.6 fixes the entity fields, and the counts are reconstructable from steps and the revision; a dedicated field is a candidate for a later schema change with a migration.
- **DEC-cut-ticket-12** — Back exits shop mode immediately, without a confirmation dialog. Rejected: an "are you sure?" on exit — it is a mis-trigger between repeated cuts and it treats a safe, state-preserving action as destructive.
- **DEC-cut-ticket-13** — Actual results live only in `ExecutionBarOutcome`, written by the completion transaction, one row per physical plan bar, updated in place by a later remainder resolution. Rejected: writing the measured remainder and disposition back into `PlanBar` — it rewrites the plan the operator was shown and approved, makes `inputDigest` describe a revision whose own bars changed, and leaves a restore nothing to validate (`D26`, `D32`).
- **DEC-cut-ticket-14** — The start guard refuses **any** purchase-option bar, and decides a version mismatch on the job-effective candidate digest rather than the global stock version. Rejected: silently skipping purchase bars or substituting an on-hand bar — the substitution a shop-floor app must never make; rejected: blocking on any global version change — it stops valid tickets for material this job cannot use and trains the operator to dismiss the conflict (`D2-a`, `D2-d`).
- **DEC-cut-ticket-15** — Ending an execution without stock is gated on annex A §A.21.1's pre-work predicate, and `actualNm` is part of that predicate. Rejected: a status-only check (`IN_PROGRESS`) — an execution whose bar was already cut would release its reservations and claim nothing changed (`D37`).
- **DEC-cut-ticket-16** — An unanswered remainder is the blocking state `UI-INCOMPLETE` with no stored value; a deferred decision is the recorded state `UI-PENDING` backed by a persisted `AWAITING_CONFIRMATION`. Rejected: one "pending" rendering for both — it either writes a decision the operator never made or hides a decision the operator did make (`D30`, `D36`).

## Honest limits

- **This spec describes records, not physics.** A fabricated step status, actual value or shortfall reason passes every check here. The record is what a later reader can contradict; the gates can only prove it is complete, ordered and consistent with the revision it names.
- **Only the latest transition is kept.** `CutStepExecution` stores one status, one timestamp and one note, so "Done, then Skipped, then Done again" is not reconstructable; `DEC-cut-ticket-04` says so rather than implying a transition log exists.
- **The review's unconfirmed choices are lost on process death** (`DEC-cut-ticket-10`). Defaults are derived from the statuses the operator just recorded, so only overrides need re-entry; once the completion transaction commits, the confirmed outcomes are durable and read back as recorded.
- **A half-typed measurement is not persisted.** Every saved status, actual and note is; the character being typed at the moment of death is not.
- **`DEC-cut-ticket-07` is an interpretation** of annex A.7, not a quotation of it. It is recorded so it can be reversed on evidence.
- **The shortfall has no dedicated field** (`DEC-cut-ticket-11`): its visibility in History and the report depends on readers deriving counts from steps and the revision — exact for counts, free text for the reason.
- **Cuts made under a revision that was invalidated are corrected outside this capability.** This spec can refuse to complete them; it cannot decide whether the ledger correction that follows was the right one.
- **Timestamps are the device's wall clock**, stored as UTC epoch milliseconds (annex A.6). A phone with a wrong clock produces an order a later reader cannot trust, and nothing here detects that.
- **`≥ 64 dp` and legibility are measured from layout values and the declared palette**, not from a device at 200 % font scale; that reading is a device test item, not a program in this capability.
- **The printed sequence's equality is a contract on identity, numbering and source**, not a guarantee about the renderer's output; the PDF itself is `specs/reports-and-backup`'s artifact and is verified there.
- **The start guard proves what this job can see, not what the rack holds.** The job-effective digest and the atomic re-validation prove the candidate set and quantities are the ones the plan was reviewed against; a bar that is physically shorter than every record says passes, because nothing here measures material.
- **A variance acknowledgement is the operator's signature, not arithmetic.** The app can refuse a bare `true` and refuse to waive a reconstructable failure, but it cannot tell a real measurement from a typed one, so an unrecorded actual plus an acknowledged variance is an honest-looking record of an unverified one (`D28`, `D34`).
- **The outcome row proves a confirmation, not a cut.** `ExecutionBarOutcome` and its one `CONSUMPTION` are internally consistent by construction; whether the bar was cut as recorded, and whether the measured remainder is true, is answered by the operator and by the ledger's correction flow, never by this ability to validate itself.
