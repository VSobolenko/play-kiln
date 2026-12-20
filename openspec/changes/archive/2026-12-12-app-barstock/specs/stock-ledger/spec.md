# Stock ledger — inventory, offcuts, movements and reconciliation

## Purpose

This capability is the app's record of **real material**: what is on the rack, what changed and why, and which physical piece a finished job consumed — offline, without an account. It owns brief §4.5 (reconcile the result to inventory), §4.6 (offcut label and reuse), §5.3 — **FR-STK-001 … FR-STK-015** — the stock rows of brief §10.3 and the three stock bullets of brief §11.1: "Confirming reconciliation updates the correct stock once; double-tapping does not consume it twice"; "A real measured offcut can be created, labelled, found by QR scan, then used in a second job"; "Scrap is not available for planning unless the user explicitly restores/reclassifies it." It carries annex A's **ADD-001** (stocktake), **ADD-004** (minimum reusable length) and **ADD-006** (scan → act), owns the Inventory destination (annex A §A.9), and is the `after` stage of annex A §A.2 — the handoff that makes a job finishable, which is never refused.

**Not owned here, cited instead.** Optimizer arithmetic and the balance equation are `specs/cut-planning`; cut-ticket step statuses are `specs/cut-ticket-execution`; the **QR label PDF layout** (`FR-EXP-001…009`, brief §4.6 #3) is `specs/reports-and-backup`. This spec owns the identity a label encodes and every ledger effect, never the page it is printed on.

## Normative decisions

Shared decisions live **only** in annex A; this spec cites them and restates none. Where a requirement needs a definition it names the section below and adds a local decision only where the annex is silent.

| Subject | Binding source | What this spec takes |
| --- | --- | --- |
| Precedence | annex A §A.0 | no brief P0, P1-in-v1 or invariant is weakened here |
| Units, money | annex A §A.3 | every dimension integer `Nm`; every cost integer cents |
| Closed sets | annex A §A.5 | `MovementType`, `StockPieceStatus`, `ReservationStatus`, `SourceDisposition`, `RemainderDisposition` used verbatim |
| Entities, fields | annex A §A.6 | `InventoryBatch`, `StockPiece`, `StockMovement`, `StockReservation`, `ExecutionBarOutcome`, `CutExecution.completionKey`; `PlanBar` carries predictions only |
| Inventory contract | annex A §A.8 | preview immutability, movement-only change, one transaction, idempotency, correction |
| Availability and reservations | annex A §A.19 | the batch invariant, refusal before mutation, the reconciliation-only exception, adoption of a pre-ticket reservation, the four reconciliation verdicts, the job-effective digest (`D23`, `D2-b`, `D2-c`, `D2-d`) |
| Predicted versus actual | annex A §A.20 | one outcome row per physical bar, the measured-versus-predicted rule, the seven legal state combinations, the audit trail (`D26`–`D34`, `D36`) |
| Second-audit register | annex D §D23…§D39, §D2-a…§D2-d | the binding corrections, cited by identifier and never paraphrased |
| QR dependency | annex A §A.12, §A.13, §A.23 | CameraX plus the bundled barcode model as the only decoding path; version pinned at freeze (`D38`) |
| Screens | annex A §A.9 | Inventory and History destinations; empty, loading, error and stale states |
| Permissions | annex A §A.12 | `CAMERA` requested only on Scan; manual-ID fallback |
| Additions | annex A §A.14 | ADD-001, ADD-004, ADD-006 |
| Ownership | annex A §A.16 | this spec owns `FR-STK-001…015`, brief §4.5 and §4.6 |

Two consequences are stated once. **Localisation:** every visible string is a resource with an `en-US` default and a `ru-RU` value, never a dimension concatenated with a unit, and a status is shown as label + shape/icon, never colour alone (annex A §A.5). **Entitlement:** the ledger, offcuts, QR labels and stocktake are Pro workflows (annex A §A.10); this spec asks the single entitlement policy, never a local flag, and never blocks opening or exporting records the user already owns.

**Citation discipline.** The batch invariant, the reservation lifecycle, the outcome schema and the legal state combinations are stated **once**, in annex A §A.19 and §A.20, and the second audit's corrections are registered in annex D. This spec cites the section and adds only the ledger-local consequence — which path refuses, which row is written, which row is not — and never a second wording of the same rule (annex A §A.0, §A.24.1).

## ADDED Requirements

### Requirement: Inventory model — batches, pieces and purchasable stock (FR-STK-001, FR-STK-002)

On-hand stock SHALL be exactly two things: an `InventoryBatch` — a counted quantity of **identical** bars, one `materialSpecId` at one `lengthNm` — and a `StockPiece` — one individually tracked bar or offcut with its own UUID `id`, `lengthNm`, `status` and `qrToken` (annex A §A.6).

A `StockOption` is a purchasable catalogue entry, and receipt is the only path from an option to physical material: a `RECEIPT` for delivered bars produces a batch, and no calculation, suggestion or reconciliation converts an option by itself.

A `StockOption` SHALL never be physical stock and never a ledger source: it cannot be consumed, reserved, scrapped, adjusted or corrected, and no `StockReservation` SHALL name one (annex A §A.7, §A.19.4, `D2-a`). Receipt is the only path from an option to material, and it produces a batch. `specs/cut-planning` owns the plan-side guard and `specs/cut-ticket-execution` owns the refusal at `Start cutting` when a current revision contains a purchase-option bar; this spec adds no second wording of either, and no path here may treat an option as a candidate, a balance or a reservation target.

Receiving a quantity of identical bars SHALL be **one operation**: one `RECEIPT` with `deltaQuantity = n`, creating one batch or incrementing one matching batch — never `n` movements or `n` piece rows. A single receipt SHALL be an integer `1…9,999`; exceeding it is a readable refusal, never a truncation. A batch is a merge target only when `materialSpecId`, `lengthNm`, `location`, `unitCostCents`, `supplierRef` and `lotRef` all match and it is not archived; otherwise a new row. Singling one bar out of a batch SHALL write one `RECLASSIFICATION` — batch `deltaQuantity = −1` plus a new piece at that batch's length, location and cost basis. Material found without a delivery SHALL enter by the same receipt flow, never by inventing a batch in a stocktake.

#### Scenario: Twenty identical bars in one receipt

- **WHEN** the operator receives 20 bars of one material spec at one length and confirms
- **THEN** inventory shows one batch with `quantityOnHand = 20` and History shows one `RECEIPT`

#### Scenario: A catalogue option is not stock

- **WHEN** a plan names a `StockOption` as a source to buy
- **THEN** no batch or piece is created, the plan labels it "to buy", and inventory counts are unchanged

#### Scenario: An option cannot be reserved, consumed or scrapped

- **WHEN** an operator attempts to reserve, consume, scrap, adjust or correct a `StockOption`
- **THEN** the action is refused naming the option, no movement and no reservation row is written, and the app offers `Receive stock` instead

### Requirement: Ledger-only mutation and derived balances (FR-STK-005, FR-STK-006)

Every change to a stock quantity, length or status SHALL be one `StockMovement` of the closed `MovementType` set (annex A §A.5), written in the same transaction as the cache it updates. No screen, use case or DAO SHALL write `InventoryBatch.quantityOnHand`, `StockPiece.lengthNm` or `StockPiece.status` without inserting its movement, and the data layer SHALL expose no update or delete path for `StockMovement`.

`quantityOnHand` and `StockPiece.status` SHALL be **caches of a projection**: a derivation recomputes each balance from the movements alone, and the two SHALL agree. A disagreement is a ledger-integrity failure, never a silent repair.

`deltaQuantity` SHALL count batch bars and `deltaLengthNm` SHALL carry piece length; a length is never expressed as a quantity. Every movement carries `createdAt`, `materialSpecId`, `type`, a `reason` where the type requires one, and the `jobId` / `executionId` / `planRevisionId` links the occasion has (brief `FR-STK-006`). The capability SHALL NOT delete, merge, renumber or silently change a physical stock record, and SHALL NOT edit or delete historic movements (brief §13.6): the remedy for a mistake is a `CORRECTION`.

An `ExecutionBarOutcome` SHALL NOT be a stock change. Writing or later resolving one SHALL NOT alter any balance, total or candidate set, and its `SCRAP` or `NONE` value SHALL NOT decrement, archive or create anything — the row records what an already-written movement meant, and only a `REUSABLE` answer produces the single `OFFCUT_CREATED` that does change stock (annex A §A.20.1, §A.20.6; `An actual outcome is not an inventory mutation`).

#### Scenario: A balance is provable from history

- **WHEN** a batch has one receipt of 20 and one consumption of 3
- **THEN** the derived balance is 17, the stored cache is 17, and History explains both rows

#### Scenario: No direct write exists

- **WHEN** the data layer is inspected for writes to `quantityOnHand`, piece `lengthNm` or piece `status`
- **THEN** the only ones are inside ledger use cases that insert their movement in the same transaction

### Requirement: Movement semantics for the closed set (FR-STK-005, FR-STK-006, annex A §A.5)

Each type SHALL have exactly the effect, precondition and reversal route below; an effect outside this table SHALL be refused naming the current status.

| Type | Effect on stock | Requires | Reversible by |
| --- | --- | --- | --- |
| `RECEIPT` | batch `deltaQuantity = +n`; or creates one piece at `deltaLengthNm = +length` | stock identity; non-blank location for a piece; `n ≥ 1` for a batch, `length > 0` for a piece | `CORRECTION` |
| `RESERVATION` | piece → `RESERVED`; batch reserved quantity `+n`; **physical balance unchanged** | `jobId`; piece `AVAILABLE` or batch quantity available | `RESERVATION_RELEASE` |
| `RESERVATION_RELEASE` | exact inverse of one reservation, whole reservation only | `reversesMovementId` = that reservation | a new explicit `RESERVATION` |
| `CONSUMPTION` | batch `deltaQuantity = −n`; piece → `CONSUMED`, `deltaLengthNm = −length` | piece `AVAILABLE`/`RESERVED` or batch quantity available; `executionId` + `planRevisionId` when reconciling, a reason when not | `CORRECTION`, refused if the effect was re-used |
| `OFFCUT_CREATED` | creates a piece in `AVAILABLE` at the confirmed length | confirmed `lengthNm > 0`, non-blank location, `originJobId`/`originExecutionId`; one per plan bar | `CORRECTION`, which archives the piece |
| `SCRAP` | batch `deltaQuantity = −n`; piece → `SCRAPPED`, `deltaLengthNm = −length` | reason; `AVAILABLE` or `RESERVED` | `CORRECTION` while the piece row exists |
| `ADJUSTMENT` | batch `deltaQuantity = ±n` from a confirmed count | reason naming the count sheet | `CORRECTION` |
| `RETURN` | batch `deltaQuantity = +n`; or a consumed piece returns to `AVAILABLE` | `jobId`; the consumption it answers; quantity within what was consumed | `CORRECTION` |
| `CORRECTION` | exact inverse of one referenced movement | `reversesMovementId`, non-blank `reason` | never; correct the original again |
| `RECLASSIFICATION` | status change only, or the bar singled out of a batch | non-blank `reason`; a legal transition | the inverse movement while it is the latest status change |

`SCRAP` SHALL record only material that already exists in inventory and is being discarded from the rack. A remainder of an already-consumed source bar SHALL NOT be recorded as a movement of type `SCRAP`, in any quantity and by any path; that remainder is an outcome on `ExecutionBarOutcome`, and `Atomic, idempotent reconciliation` and `Remainder disposition after a completed job` state it (annex A §A.8, §A.20.6, `D27`, `D33`). Every type in this table SHALL also pass the reservation-safe refusal of `Reservation-safe stock changes`, so a `SCRAP`, `ADJUSTMENT`, `CORRECTION` or `RECLASSIFICATION` that would undercut another job's active reservation is refused before it writes (annex A §A.19.2, `D23`).

A batch SHALL be archived rather than deleted, SHALL keep its history, and SHALL never be offered as a source. `SCRAP` SHALL never be read as stock for planning; a scrapped piece returns only through an explicit `RECLASSIFICATION` with a reason (annex A §A.8).

#### Scenario: Receipt then scrap

- **WHEN** a bar is received and later scrapped
- **THEN** it is absent from every candidate list and on-hand total, and its history shows `RECEIPT` then `SCRAP`

#### Scenario: Consuming a reserved piece

- **WHEN** a piece reserved by the job being reconciled is confirmed consumed
- **THEN** one `CONSUMPTION` sets it to `CONSUMED`, and that consumption closes the reservation without a second quantity change

#### Scenario: Return is not a correction

- **WHEN** material issued to a job comes back unused and is recorded as `RETURN`
- **THEN** the quantity returns to the source with `jobId`, and no historic movement is edited

### Requirement: Reservation holds stock without consuming it (FR-STK-005, annex A §A.8)

Reservation SHALL make stock unavailable to other plans without changing the physical balance. A `RESERVED` piece SHALL NOT be a candidate for any plan; for a batch, `available` is the derived physical balance minus its outstanding reserved quantity.

Reservations SHALL be job-scoped: a `StockReservation` always names its `jobId`, and a reservation without a job SHALL NOT exist (annex A §A.19.4). Field names are annex A §A.6's `StockReservation` row and are not restated here.

**Batch reservations are created at ticket start**, for every on-hand source in the plan, in the quantity the plan uses. **A piece reservation MAY exist before the ticket.** A job MAY reserve **one** tracked offcut — a `StockPiece`, `quantity` exactly `1` — from Scan → act or from Inventory, naming that job; a piece already reserved by another job SHALL NOT be reservable again, and a job already holding it SHALL NOT gain a second reservation (annex A §A.19.4, `D2-b`).

**Ticket start SHALL adopt** that piece reservation for the same job (`adoptedByExecutionId`), in the same transaction that creates the batch reservations, and SHALL NOT create a second reservation for the same piece. Adoption SHALL be refused when the reservation is not `ACTIVE`, belongs to another job, or names a piece whose status or length changed after it was made; the refusal SHALL name the condition and write nothing (annex A §A.19.4, `D2-b`).

**Release SHALL close one whole reservation**: the `RESERVATION_RELEASE` row references it through `reversesMovementId` and `closedAt` is set; partial release is out of scope in v1. Reservations SHALL be released when the execution is `ABANDONED` under the pre-work guard of annex A §A.21, when a revision stops being current before any physical work, when the job is cancelled before any physical work, or when the operator releases them. **Re-planning SHALL release the job's own `ACTIVE` reservations before candidate selection**, so one job cannot reserve the same bar twice.

**Reconciliation validates the reservation it owns.** A self-owned `ACTIVE` reservation is the expected state for a source the plan named, and the consumption closes it in the same transaction; it is never evidence that the bar is free for another job. Another execution's `ACTIVE` reservation, a reservation the plan relied on that is missing or already closed, and a genuine physical source conflict each SHALL block before any write, naming which of the three it is (annex A §A.19.5, `D2-c`). Reconciliation SHALL NOT release, re-create or re-point another execution's reservation.

#### Scenario: A reserved piece is invisible to the next job

- **WHEN** job A holds a piece reserved and job B is optimized
- **THEN** the piece is not offered to job B, and job B's available count excludes it

#### Scenario: Abandoning a ticket releases stock

- **WHEN** an execution with no completed step, no `PROBLEM` step and no recorded actual is abandoned
- **THEN** its reservations are released, the physical balance is unchanged, and the pieces are `AVAILABLE`

#### Scenario: A scanned offcut is adopted, not reserved twice

- **WHEN** the operator reserves a scanned offcut for job A and job A's ticket is then started
- **THEN** the same reservation carries `adoptedByExecutionId`, exactly one reservation exists for that piece, and no second `RESERVATION` row is written

#### Scenario: Re-planning releases the job's own holds first

- **WHEN** job A is re-planned while holding two active reservations
- **THEN** both are closed as `RELEASED` before candidate selection, and the new ticket start creates fresh reservations

#### Scenario: Another execution's reservation blocks reconciliation

- **WHEN** a source the plan named is held by another execution's `ACTIVE` reservation
- **THEN** reconciliation is refused before any write, naming that execution and its job, and nothing is consumed or released

#### Scenario: A lost reservation blocks instead of being bypassed

- **WHEN** the reservation the plan relied on is missing or already closed
- **THEN** reconciliation is refused before any write, naming the lost reservation, and the app offers recalculation rather than consuming the bar

### Requirement: Reservation-safe stock changes (annex A §A.19, annex D §D23)

For every `InventoryBatch` the invariant `physicalOnHand >= activeReservedQuantity >= 0` SHALL hold in **every committed state**, not only at the end of a workflow; both sides are derived on read, and neither a stored balance nor a reserved counter is the authority (annex A §A.19.1). `activeReservedQuantity` is the sum of `quantity` over the batch's `ACTIVE` reservations — that sum, never a UI flag and never a count of pieces whose status happens to read `RESERVED` (annex A §A.6 `StockReservation`, §A.19.1). A piece reservation reduces that piece's candidacy and does not enter a batch's reserved sum.

A manual `SCRAP`, `ADJUSTMENT` or `CORRECTION` — and every `RECLASSIFICATION` and every stocktake-applied adjustment — SHALL evaluate the post-state it would commit **before writing anything**, and SHALL refuse when that post-state would undercut another job's active reservation. A refusal SHALL name the reserving job and the shortfall, and SHALL write nothing: no movement row, no zero-effect row, no reservation change. It is a blocking validation error with a remedy, never a warning and never a "proceed anyway", and splitting one over-large removal into smaller ones SHALL NOT bypass it, because each is evaluated against the post-state it would create (annex A §A.19.2). No workflow SHALL release, re-purpose or borrow a reservation it does not own.

The **reconciliation transaction is the only exception**: it MAY reduce on-hand while closing precisely the reservations the consuming execution owns, all-or-nothing in one Room transaction, and the state it commits SHALL still satisfy the invariant above (annex A §A.19.3). It is an exception to how the invariant is reached, never to the invariant itself.

#### Scenario: A scrap that would undercut another job is refused

- **WHEN** a batch holds 6 bars, job A holds an `ACTIVE` reservation for 2, and the operator scraps 5
- **THEN** the refusal names job A and a shortfall of 1 bar, no movement row is written, and the batch still reads 6 on hand with 2 reserved

#### Scenario: The guard is evaluated on the post-state

- **WHEN** the operator scraps 4 bars successfully and then scraps 1 more
- **THEN** the second attempt is refused for the same reservation, so the guard cannot be walked past one bar at a time

#### Scenario: Reconciliation may reduce on-hand while closing its own reservations

- **WHEN** job A's execution consumes one of the two bars it reserved and leaves the other untouched
- **THEN** one transaction consumes the cut bar, closes that reservation `CONSUMED` and the other `RELEASED`, and commits with 1 bar on hand and 0 reserved

### Requirement: Offcut lifecycle, required fields and minimum reusable length (FR-STK-003, FR-STK-004, FR-STK-014, ADD-004)

Every `StockPiece` SHALL carry `id`, `materialSpecId`, `lengthNm`, `status`, a non-blank `location`, `createdAt` and `qrToken`, plus `originJobId` / `originExecutionId` / `costBasisCents` / `measuredAt` where they exist (annex A §A.6). Status SHALL be one of `AVAILABLE | RESERVED | CONSUMED | SCRAPPED | ARCHIVED`, and the only legal transitions are:

| From | To | Movement |
| --- | --- | --- |
| `AVAILABLE` | `RESERVED` | `RESERVATION` |
| `RESERVED` | `AVAILABLE` | `RESERVATION_RELEASE` |
| `AVAILABLE`, `RESERVED` | `CONSUMED` | `CONSUMPTION` |
| `AVAILABLE`, `RESERVED` | `SCRAPPED` | `SCRAP` |
| `AVAILABLE`, `RESERVED` | `ARCHIVED` | `RECLASSIFICATION` |
| `SCRAPPED`, `ARCHIVED` | `AVAILABLE` | `RECLASSIFICATION`, reason required |
| `CONSUMED` | `AVAILABLE` | `CORRECTION` of the consumption only, never `RECLASSIFICATION` |

`CONSUMED`, `SCRAPPED` and `ARCHIVED` pieces SHALL NOT appear as available, SHALL NOT be candidates, and SHALL NOT be counted in any on-hand total offered to planning (brief `FR-STK-004`). When a piece is created from a source carrying a cost basis, `costBasisCents` SHALL be carried proportionally as `floor(sourceCents × newNm / sourceNm)`; when the source has no cost it SHALL be `null` and shown as "no cost recorded", never as zero.

The app SHALL keep a shop setting `minReusableNm` (annex A §A.6), defaulting to **12 in** (`304,800,000 nm`) as a labelled starting value the operator edits in Settings. When a remainder shorter than `minReusableNm` is confirmed reusable, the app SHALL ask the brief §7.12 question — *"This remnant is shorter than your minimum reusable length. Save anyway or mark as scrap?"* — with neither answer preselected; dismissing SHALL leave the choice unresolved at the review, so confirmation stays blocked until the operator answers or explicitly records the deferral, and a deferred remainder is never stock (`An actual outcome is not an inventory mutation`).

A measured-length edit SHALL require a non-blank reason and SHALL be recorded as a `CORRECTION` with `deltaLengthNm` equal to the difference (brief `FR-STK-014`). It SHALL be allowed only on an `AVAILABLE` or `ARCHIVED` piece; a `RESERVED` piece SHALL be released first, and the refusal SHALL say so. A `CONSUMED` or `SCRAPPED` piece's length is historic and SHALL NOT be editable.

#### Scenario: Consumed and scrapped are never offered

- **WHEN** inventory is opened after one piece was consumed and one was scrapped
- **THEN** neither appears in the available list or any plan's candidate set, and both appear only under the inactive filter

#### Scenario: Below the minimum asks, and destroys nothing

- **WHEN** a 6 in remainder is confirmed reusable while `minReusableNm` is 12 in
- **THEN** the prompt appears, "Save anyway" creates the piece, "Mark as scrap" records the remainder's outcome as `SCRAP` and writes no movement, and dismissing leaves the choice unresolved with no stock change

#### Scenario: A measured edit is a correction

- **WHEN** an operator corrects an available piece from 47 in to 46 3/4 in with a reason
- **THEN** one `CORRECTION` records `−6,350,000 nm`, the piece shows 46 3/4 in, and the reason is in its history

### Requirement: Atomic, idempotent reconciliation (FR-STK-008, brief §4.5, annex A §A.8)

Confirming a cut ticket SHALL apply **one transaction** that writes together: **exactly one full-source `CONSUMPTION` per source bar the operator confirmed consumed, and none for any other bar** — `deltaQuantity = −1` for one bar of a batch, or the piece's whole `lengthNm` as `deltaLengthNm` with the piece set `CONSUMED`; `OFFCUT_CREATED` for every remainder confirmed `REUSABLE` at its measured length; **one `ExecutionBarOutcome` row per physical plan bar** of the execution; the closing of the reservations that execution owns (`CONSUMED`, or `RELEASED` for a confirmed-untouched source with no movement); the actual completed and failed quantities against the job and parts; `CutExecution.status = RECONCILED` with `finishedAt`; and `jobId`, `executionId`, `planRevisionId` on every movement it writes (annex A §A.8, §A.19.3, §A.20.1).

**No second negative movement for a remainder.** A remainder of an already-consumed source bar SHALL NOT produce a movement of type `SCRAP`, in any quantity and by any path — reconciliation, a scan shortcut, a correction, a stocktake or a restore. It is recorded once, as the bar's `ExecutionBarOutcome.remainderDisposition`, and that row creates no piece and carries no quantity (annex A §A.8, §A.20.6, `D27`, `D29`). A movement of type `SCRAP` exists only for material that is already inventory and is being discarded from the rack, which is a different act on different material (`Movement semantics for the closed set`). No scenario, example, fixture or acceptance test in this spec SHALL expect a second negative movement for a remainder; the assertion that replaces an older expectation is one full-source consumption, one outcome row, and unchanged on-hand after the remainder is marked `SCRAP` (`D29`, `D31`).

**The consumption set comes from confirmed physical outcomes, not from step statuses.** A plan bar with no `COMPLETED` and no `PROBLEM` step SHALL be proposed `UNTOUCHED` — including the all-`SKIPPED`, all-`REPLANNED` and mixed cases — and a confirmed `UNTOUCHED` source SHALL write no consumption movement and close its reservation `RELEASED` (annex A §A.20.3, `D24`). The operator SHALL confirm the physical outcome of every source; no proposal commits without that confirmation. Overriding a proposed-`UNTOUCHED` bar to `CONSUMED` SHALL require a non-blank reason, persisted on the outcome row's `overrideReason` **and** on the produced movement's `reason` (annex A §A.20.3, §A.20.7, `D24`, `D32`). `specs/cut-ticket-execution` owns the proposal, the review and who writes the row; this spec owns what the ledger accepts.

**A measured remainder is never rejected for differing from the prediction.** A measured value SHALL NOT be refused merely for exceeding or falling short of `PlanBar.remainderNm`, and SHALL NOT be silently replaced by the predicted value. Exact physical balance SHALL be enforced when it is reconstructable from the complete actuals — actual source length, every actual part length, kerf and trims — and a non-zero difference SHALL block, naming the failing term. Where the balance is not reconstructable because an actual was not recorded, settling the bar's outcome SHALL persist `varianceAcknowledged = true` with a non-blank `varianceNote`; a bare `true` SHALL be refused, and the acknowledgement SHALL NOT waive a reconstructable balance failure (annex A §A.20.4, `D28`, `D34`). The tuple `(sourceDisposition, actualRemainderNm, remainderDisposition, offcutPieceId, movements)` SHALL be one of the seven legal combinations of annex A §A.20.6 on the write path, and the same validation SHALL run again on restore against the restored model; any other combination SHALL be refused naming the failing element (annex A §A.20.6, §A.20.8, `D34`).

**The precondition is a source and reservation check, not a global version number.** Before any write the transaction SHALL verify that the plan revision is `CURRENT`, that every on-hand source it names still has the length and status in the plan's saved snapshot, and that each source's reservation stands as `Reservation holds stock without consuming it` requires — its own `ACTIVE` reservation expected, another execution's reservation, a lost reservation or a genuine source conflict blocking before any write (annex A §A.19.5, `D2-c`). A stock-version mismatch SHALL NOT by itself refuse reconciliation: the decision is the job-effective candidate digest of annex A §A.19.6 (`D2-d`), applied here to the sources this transaction is about to consume. If a source changed, reconciliation SHALL be refused **before any write** with the inventory-changed message (brief §10.3), and the remedy SHALL be recalculation — never substituting the current bar.

`CutExecution.completionKey` (a UUID created when the execution starts, unique) SHALL key the transaction. A second apply — double tap, process death after commit, reopening a completed ticket — SHALL be a no-op returning the first result, never a second consumption. Every movement it writes SHALL additionally carry a deterministic `idempotencyKey` (`<completionKey>:<type>:<planBarId>:<partId|bar>`) under a unique index.

Any failure — validation, constraint, persistence — SHALL roll back every effect listed above; the execution SHALL remain `AWAITING_RECONCILIATION` and the app SHALL state that no inventory changed.

#### Scenario: Double tap consumes once

- **WHEN** the operator taps Complete twice in quick succession
- **THEN** one set of movements exists, the second call returns the first result, and the balance reflects one consumption

#### Scenario: Inventory changed since the snapshot

- **WHEN** another action consumed a source bar after the plan was saved
- **THEN** reconciliation is refused before any write, names the changed source, and offers Recalculate

#### Scenario: An own reservation is expected, not a conflict

- **WHEN** a source the plan named is held by an `ACTIVE` reservation this execution owns
- **THEN** reconciliation proceeds, the consumption closes that reservation in the same transaction, and no conflict is reported

#### Scenario: A bar with no completed or problem step is not consumed

- **WHEN** every step of one bar is `SKIPPED` and another bar's steps are all `REPLANNED`
- **THEN** both are proposed `UNTOUCHED`, confirmation writes no consumption for either, and both reservations close `RELEASED`

#### Scenario: Overriding an untouched bar needs a reason on both rows

- **WHEN** the operator overrides a proposed-`UNTOUCHED` bar to `CONSUMED` with a blank reason
- **THEN** the write is refused; with a non-blank reason it proceeds, the reason appears on the outcome's `overrideReason` and on the `CONSUMPTION`'s `reason`, and both are stored rather than derived

#### Scenario: A scrapped remainder moves nothing

- **WHEN** one source bar is consumed and its measured remainder is marked `SCRAP`
- **THEN** exactly one `CONSUMPTION` exists for that bar, no `SCRAP` row exists, on-hand equals what the single consumption left, and the outcome row alone records the scrap

#### Scenario: A measured remainder may differ from the prediction

- **WHEN** the plan predicted a 40 in remainder and the operator measures 39 1/2 in
- **THEN** the measured value is accepted, both values remain visible, and neither is replaced by the other

#### Scenario: A reconstructable imbalance blocks, acknowledgement or not

- **WHEN** the actuals are complete and the balance leaves a non-zero difference
- **THEN** confirmation is refused naming the failing term even though `varianceAcknowledged` is true, and nothing is written

#### Scenario: An unreconstructable variance needs a note

- **WHEN** a part's actual was not recorded and the operator settles the bar's outcome
- **THEN** `varianceAcknowledged` is persisted with a non-blank `varianceNote`, a bare `true` is refused, and the variance stays visible in the outcome and the report

#### Scenario: A failed write leaves nothing behind

- **WHEN** the transaction fails part-way
- **THEN** no consumption, offcut or outcome exists, the execution still awaits reconciliation, and the message says no stock changed

### Requirement: An actual outcome is not an inventory mutation (annex A §A.20, annex D §D26, D30, D36)

Actual per-bar results SHALL live in `ExecutionBarOutcome`, never in `PlanBar` (annex A §A.6, §A.20.1). The ledger SHALL NOT derive on-hand, availability, a candidate set or a stock total from a predicted remainder, in any quantity and by any path: `PlanBar.remainderNm` is an immutable prediction, and a `PlanBar` SHALL NOT carry a `remainderDisposition` (annex A §A.20.2, `D26`, `D30`). A predicted remainder has no disposition and is not inventory until an operator-confirmed actual creates one.

The row's fields are annex A §A.6's `ExecutionBarOutcome`: `executionId` and `planBarId` (**unique together**), `sourceKind`, `sourceId?`, `sourceDisposition` (`CONSUMED | UNTOUCHED`), `plannedLengthNm`, `actualSourceLengthNm?`, `actualRemainderNm?`, `remainderDisposition?` (`AWAITING_CONFIRMATION | REUSABLE | SCRAP | NONE`; null until decided), `offcutPieceId?`, `consumptionMovementId?`, `overrideReason?`, `varianceAcknowledged`, `varianceNote?`, `createdAt`, `updatedAt`, `resolvedAt?`. Their constraints are annex A §A.20's and are not restated here; `specs/cut-ticket-execution` owns who writes the row (`The review mutates nothing`, `Completion is one transaction, applied once`). A purchase-option bar SHALL have no outcome, because it can never execute (annex A §A.7, `D2-a`).

**A non-stock remainder marked `SCRAP` SHALL write no movement.** It is a value on this row: it creates no piece, carries no quantity, and leaves the on-hand balance exactly as the single `CONSUMPTION` left it (annex A §A.20.6, `D27`). The same holds for `NONE`; only `REUSABLE` produces an `OFFCUT_CREATED` and an `offcutPieceId`.

**`AWAITING_CONFIRMATION` is a durable post-reconciliation outcome only.** It SHALL exist solely on a committed `ExecutionBarOutcome`, only when the operator explicitly deferred the decision, and it SHALL NOT be counted as stock, as availability or as a reservation (annex A §A.20.5, `D30`). It SHALL NOT block reconciling the job, and the bar SHALL stay answerable later from the job's reconciliation summary.

**A missing choice is not a deferral.** An absent remainder choice at the review step SHALL be a validation error that blocks confirmation, names the bar and offers the choices; it SHALL write nothing and resolve nothing by default. An explicit `AWAITING_CONFIRMATION` is a recorded operator decision that survives reconciliation and stays visible in the summary. Neither state SHALL be derived, rendered or stored as the other (annex A §A.20.5, `D36`).

#### Scenario: A predicted remainder never becomes stock

- **WHEN** a plan bar predicts a 40 in remainder and reconciliation has not run
- **THEN** on-hand, availability and the candidate set are unchanged, the bar carries no disposition, and inventory lists no 40 in piece

#### Scenario: One outcome per physical plan bar

- **WHEN** a second outcome is written for a `planBarId` an execution already recorded
- **THEN** the write is refused on the unique `(executionId, planBarId)` pair, and no second row exists

#### Scenario: A deferred remainder is a decision, not an absence

- **WHEN** the operator explicitly defers a remainder and the job reconciles
- **THEN** the outcome carries `AWAITING_CONFIRMATION`, nothing is counted as stock, and the bar remains answerable from the reconciliation summary

#### Scenario: An unanswered remainder blocks confirmation

- **WHEN** confirmation is attempted while one bar's remainder choice is absent
- **THEN** it is refused naming that bar with its choices, nothing is written, and the state is not presented as a deferral

### Requirement: Corrections and reversals — history is never edited (FR-STK-005, annex A §A.8)

A mistake SHALL be corrected by a new `CORRECTION` referencing the movement it reverses (`reversesMovementId`) with a non-blank reason; no historic movement is edited or deleted. A `CORRECTION` SHALL also pass `Reservation-safe stock changes`: when the post-state it would commit would leave a batch's `physicalOnHand` below another job's `activeReservedQuantity`, it is refused before it writes, naming the reserving job (annex A §A.19.2, `D23`). Only these reversal pairs are allowed, and anything else SHALL be refused naming the type and the reason:

| Target | Correction effect | Refused when |
| --- | --- | --- |
| `RECEIPT` | removes the received quantity, or archives the received piece | the quantity was consumed beyond what remains, or the piece is not intact |
| `CONSUMPTION` | restores batch quantity or piece length and sets the piece `AVAILABLE` | the piece row is gone, or the restore would exceed the source |
| `OFFCUT_CREATED` | archives the piece and removes its length from stock | the piece has been consumed or reserved |
| `SCRAP` | restores the quantity or the piece's prior status | the batch or piece cannot support the restore |
| `ADJUSTMENT` | inverse quantity | the inverse would make the balance negative |
| `RETURN` | removes the returned quantity | that quantity has since been consumed |
| `RECLASSIFICATION` | inverse status | another status movement happened since |
| `RESERVATION`, `RESERVATION_RELEASE` | none — use `RESERVATION_RELEASE` | always refused as corrections |
| `CORRECTION` | none | always refused; correct the original again |

One movement SHALL be reversible at most once (unique `reversesMovementId`), and a correction whose target was already reversed SHALL be refused. Correcting a `CONSUMPTION` SHALL return the piece to `AVAILABLE`, never to `RESERVED`, because the reservation it answered is closed.

#### Scenario: Undoing a consumption

- **WHEN** a consumption was recorded against the wrong job and is corrected with a reason
- **THEN** one `CORRECTION` restores the quantity, the piece is `AVAILABLE`, and both rows remain visible

#### Scenario: No correction of a correction

- **WHEN** the operator tries to reverse a `CORRECTION`
- **THEN** the request is refused and the app points to the original movement instead

#### Scenario: A second reversal is refused

- **WHEN** a movement already carries a reversal and another is attempted
- **THEN** the request is refused and the existing correction is shown

### Requirement: Preview, open and share never mutate (FR-STK-007, brief §0.5 #4)

Optimizing, displaying, expanding, re-opening, exporting or sharing a plan SHALL write no stock movement, no reservation, no status change and no `PlanRevision` state change. Only these actions write: an explicit ledger action (receive, reserve, release, consume, scrap, adjust, reclassify, correct), a location edit, a stocktake apply, the reconciliation transaction, and a later resolution of an already-reconciled bar's remainder — which updates that one outcome row and, for a `REUSABLE` answer only, creates its single `OFFCUT_CREATED`.

#### Scenario: Preview leaves the ledger untouched

- **WHEN** a plan is optimized, viewed on three screens and shared as text
- **THEN** the movement count and every balance are unchanged, and no piece is `RESERVED`

#### Scenario: A later remainder resolution writes only its own bar

- **WHEN** a deferred remainder is resolved as `REUSABLE` a week after reconciliation
- **THEN** one `OFFCUT_CREATED` exists for that bar, no other bar's movements or balances change, and no second outcome row is appended

#### Scenario: Opening an old plan reserves nothing

- **WHEN** a `CURRENT` plan saved 30 days ago is opened
- **THEN** it shows its saved snapshot and no reservation or consumption is written

### Requirement: Remainder disposition after a completed job (FR-STK-013, FR-STK-014, ADD-004)

A remainder's disposition SHALL be carried by the bar's `ExecutionBarOutcome` row and never by a `PlanBar` (annex A §A.5, §A.6, §A.20.1). Before reconciliation commits, the app SHALL ask, per plan bar remainder, which disposition applies; an absent answer SHALL block confirmation and resolve nothing by default (`An actual outcome is not an inventory mutation`).

| Operator answer | `ExecutionBarOutcome` | Movement **for the remainder** |
| --- | --- | --- |
| Reusable, with a confirmed measured length | `remainderDisposition = REUSABLE`, `offcutPieceId` set | one `OFFCUT_CREATED` at that length |
| Scrap | `remainderDisposition = SCRAP`, no piece | **no movement**; the remainder is recorded once, on the outcome row |
| Deferred, explicitly | `remainderDisposition = AWAITING_CONFIRMATION`, `resolvedAt` null | none; the length is not stock |
| No physical remainder | `remainderDisposition = NONE`, `actualRemainderNm = 0` | none |

The third column is the remainder's **additional** movement and nothing else. Every source the operator
confirmed as `CONSUMED` writes its **single full-source `CONSUMPTION`** in the same transaction
whatever the remainder answer is — annex A §A.20.6 rows 1–5 all carry it, including the deferred rows
4 and 5. "None" in this table therefore never means "no movement at all"; a row that skipped the
consumption because its remainder was deferred or scrapped would leave the cut material on the books,
which is the inverse of the §A.19.1 shortfall the ledger guard refuses.

The brief's phrase "scrap movement" is quoted once here, and resolved in the same passage (annex A §A.24.4, `D33`): **a remainder of an already-consumed source bar is an outcome, not a movement**, and `MovementType.SCRAP` applies only to material that already exists in inventory — so the Scrap answer in this table writes no movement at all, and no scenario, example or fixture in this spec may expect one. The remainder is still recorded, still reported and still excluded from stock, once rather than twice (`D27`, `D29`, `D31`).

At most one `OFFCUT_CREATED` SHALL exist per plan bar, keyed on execution and bar; a deferred remainder measured later SHALL reuse that key, so it cannot be created twice. A remainder SHALL never be moved into inventory automatically, in any quantity, by any path (brief §13.6). `AWAITING_CONFIRMATION` SHALL NOT block reconciling the job and SHALL NOT be counted as stock; a deferred remainder SHALL stay answerable later from the job's reconciliation summary.

**A later resolution updates the same row, never a second one.** It SHALL set that row's `remainderDisposition`, `offcutPieceId` / `consumptionMovementId` as applicable, `resolvedAt` and `updatedAt`; `createdAt` keeps the reconciliation time and SHALL NOT be rewritten. It SHALL NOT append a second outcome for that `planBarId` (annex A §A.20.7, `D32`). Only a `REUSABLE` answer writes a movement — its single `OFFCUT_CREATED`; a `SCRAP` or `NONE` answer writes none, and the row is the only record of it.

#### Scenario: Three bars, three remainders, three answers

- **WHEN** a plan leaves three remainders and the operator marks one reusable, one scrap and one deferred for later measurement
- **THEN** one piece is created, the scrapped remainder exists only as an outcome and moves nothing, the third is a recorded deferral and not stock, and the job reconciles

#### Scenario: Nothing is auto-placed

- **WHEN** confirmation is attempted with an absent remainder answer for one bar
- **THEN** it is refused naming that bar, nothing is written, and no piece or quantity appears in inventory

#### Scenario: A later measurement creates the piece once

- **WHEN** the deferred remainder is measured the next day and saved twice
- **THEN** exactly one piece exists, with its origin job and execution recorded, and the same outcome row carries one `resolvedAt`

#### Scenario: Resolution never appends an outcome

- **WHEN** a reconciled bar's remainder is resolved a week later as reusable
- **THEN** its existing outcome row gains `REUSABLE`, `offcutPieceId`, `resolvedAt` and a new `updatedAt`, `createdAt` is unchanged, and the outcome count for that execution is unchanged

### Requirement: QR identity and scanning (FR-STK-012, FR-EXP-006, FR-EXP-007)

`StockPiece.qrToken` SHALL be an opaque UUID generated at creation, immutable and distinct from `id`. The QR payload SHALL be exactly `barstock:<uuid>?v=1` and SHALL contain no job, customer, material, length, price or date data (brief §4.6 #2). The scanner SHALL accept only that scheme and version and SHALL reject anything else with a calm explanation.

Scanning SHALL resolve only an existing record in the local database: it SHALL NOT create a piece, call a network service, or guess. An unknown token, another app's payload, or a deleted record SHALL show a plain explanation plus manual ID lookup and Receive stock — never a crash and never a silent new record.

Manual lookup SHALL accept the full UUID or the label's display code (the first 8 hex characters of `id`, uppercase); a code matching more than one piece SHALL list the candidates rather than choose one. The label's human-readable text SHALL carry the material/profile short name, the length with its unit, the piece's display code and, when set, the storage location and creation date, and SHALL state that the QR is a local identifier not recoverable without the app's data or a backup (brief §4.6 #4, #7). The PDF that renders it is owned by `specs/reports-and-backup`.

`android.permission.CAMERA` SHALL be requested only when the operator taps Scan (annex A §A.12). A denial SHALL explain that manual ID lookup remains available; a permanent denial SHALL offer the system app-settings path and SHALL NOT re-prompt in a loop. No camera request SHALL occur at launch, on Home or during reconciliation.

**The scanner SHALL have exactly one decoding path**: CameraX as the capture surface plus the **bundled** `com.google.mlkit:barcode-scanning` model, decoding locally so that a **clean install in airplane mode** can scan. The dependency version SHALL be *pinned at version freeze from the official release notes* and SHALL NOT be guessed here. The app SHALL NOT ship an online-dependent scan variant, a Play-services-downloaded model, a ZXing decoding path, or a single decoder behind a flag; one entry point SHALL serve Scan → act, label lookup and reconciliation alike (annex A §A.12, §A.13, §A.23, `D38`). The dependency's **merged permissions and components** SHALL be read permission-by-permission from the merged manifest and **disclosed** in Data safety and the pack — not denied and not waved through as the library's business — and both that merged-manifest reading and a successful offline scan SHALL be recorded before this requirement is marked delivered.

#### Scenario: The payload carries no job data

- **WHEN** a label's QR content is decoded
- **THEN** it is `barstock:<uuid>?v=1`, the UUID resolves to the piece, and nothing about the job or customer is present

#### Scenario: Scanning works with no network

- **WHEN** the app is installed clean, put in airplane mode, and a label is scanned
- **THEN** the payload resolves to its local piece with no network call, because the model ships inside the app

#### Scenario: One decoder ships

- **WHEN** the dependencies and the scan call sites are inspected
- **THEN** there is exactly one decoding path — CameraX capture plus the bundled barcode model — with no second decoder and no downloaded-model variant

#### Scenario: A merged permission is disclosed

- **WHEN** the dependency's merged manifest declares an extra permission or component
- **THEN** Data safety and the pack carry it explicitly, and the app neither denies it exists nor claims it does not

#### Scenario: An unknown code is explained

- **WHEN** a scanned token matches no local record
- **THEN** the app says the record is not in this notebook and offers manual lookup, creating nothing

#### Scenario: Camera denied

- **WHEN** the operator denies the camera permission
- **THEN** Scan explains the denial, manual ID lookup still works, and scanning is not attempted again until asked

### Requirement: Scan → act shortcuts (ADD-006)

From a resolved piece the app SHALL offer Open, Consume, Move, Reserve and Scrap. Each SHALL call the same use case and validation as the manual path — status, available quantity, job link, reason and confirmation are identical, and the resulting movement is identical. A shortcut SHALL NOT have a weaker precondition than the screen it mirrors.

Consume SHALL consume the **whole** piece after a confirmation naming its length, material and a reason (prefilled and editable); partial use outside a plan is not a ledger action, and the app SHALL point the operator at a one-part job. Move SHALL change `location` only — location is metadata, not a movement — and SHALL be refused for a consumed or scrapped piece. Reserve SHALL require choosing a job, and SHALL create one job-scoped piece reservation with `quantity = 1` that ticket start adopts rather than duplicates (`Reservation holds stock without consuming it`, annex A §A.19.4, `D2-b`). Scrap SHALL require a reason, prefilled and editable, and SHALL confirm. Consume and Scrap SHALL both be refused when another job holds an active reservation on that material, because no workflow may take reserved material (annex A §A.19.2).

#### Scenario: Consuming the wrong piece is impossible

- **WHEN** the operator scans a piece already consumed and chooses Consume
- **THEN** the action is refused, naming its current status, and no movement is written

#### Scenario: Reserve from a label

- **WHEN** the operator scans a piece and reserves it for job B
- **THEN** the piece is `RESERVED` for job B and is no longer offered to any other plan

#### Scenario: A reserved piece is not consumed by another action

- **WHEN** another job holds an active reservation on a material and the operator opens Consume or Scrap for a piece of it
- **THEN** the action is refused before anything changes, naming the holding job, and no movement or outcome is written (annex A §A.19.2)

#### Scenario: Move is not a stock movement

- **WHEN** a piece is moved from Rack A to Rack C
- **THEN** its location changes, no quantity or length changes, and History shows no `StockMovement`

### Requirement: Stocktake mode (ADD-001)

The app SHALL provide a count sheet scoped to one material specification and optionally one location, listing every batch expected quantity and every active piece (`AVAILABLE` or `RESERVED`) expected presence, with an actual count per line. Lengths SHALL NOT be counted or overwritten in a stocktake.

Before applying, the app SHALL show a variance summary — expected, counted and difference per line and in total — and SHALL require confirmation. Applying SHALL write one `ADJUSTMENT` with a reason naming the sheet and its date per non-zero quantity variance; a zero variance SHALL write nothing. A piece counted missing SHALL become `ARCHIVED` through `RECLASSIFICATION` with a reason, never `SCRAPPED`, because it may sit on another rack; a `RESERVED` piece SHALL be released first, so a count cannot silently break a job's reservation. An unrecorded piece found on the rack SHALL be added through the receipt flow, never invented by the count sheet.

A count sheet SHALL be a draft until applied and SHALL never overwrite a quantity silently. If the ledger changed after the sheet was opened, applying SHALL re-read the expected values, show the recomputed variance and require fresh confirmation; it SHALL NOT apply against stale expectations. Applying the same sheet twice SHALL write its movements once, keyed per line.

#### Scenario: Counting twenty and finding eighteen

- **WHEN** the expected quantity is 20 and the operator counts 18
- **THEN** the summary shows `−2`, applying writes one `ADJUSTMENT` of `−2` with the sheet reason, and on-hand becomes 18

#### Scenario: A missing piece is archived, not scrapped

- **WHEN** a piece on the sheet is not found
- **THEN** it becomes `ARCHIVED` with a reason and can be reclassified back when found

#### Scenario: A stale count sheet

- **WHEN** stock changes after the sheet is opened and Apply is pressed
- **THEN** expected values are refreshed, the new variance is shown, and nothing is written until the operator confirms again

### Requirement: Inventory list, filters, history and shortfall (FR-STK-009, FR-STK-010, FR-STK-011)

The Inventory destination SHALL list batches and pieces together, searchable and filterable by material specification, length range (minimum and maximum `Nm`), status — pieces by `StockPieceStatus`, batches by active or archived — and location (brief `FR-STK-010`). A row SHALL show material spec, length, quantity or ID, location and status; the default view SHALL hide `CONSUMED`, `SCRAPPED` and `ARCHIVED`, which stay reachable through the status filter.

The app SHALL show a movement history for each batch and each piece, and a global activity history, newest first and paginated, with type, delta, job reference, reason and timestamp (`FR-STK-011`). These views are read-only.

When required stock is unavailable, the app SHALL show the shortfall explicitly — required against available, per material spec and length — and SHALL list purchasable `StockOption` entries as "to buy". It SHALL NOT invent a source bar, silently substitute a different material or length, or report a placed part with no source (`FR-STK-009`, brief §10.3).

#### Scenario: Filter by length and status

- **WHEN** the operator filters to 40–60 in and `AVAILABLE`
- **THEN** only batches and pieces inside that range with that status are listed, with counts matching the filter

#### Scenario: History explains a balance

- **WHEN** the operator opens a batch showing 17
- **THEN** its history shows the receipt of 20, the consumption of 3 and their job links

#### Scenario: A shortfall names no imaginary bar

- **WHEN** a job needs 3 bars and only 1 is available
- **THEN** the app shows a shortfall of 2, offers purchase options as "to buy", and creates no batch

### Requirement: Deferred — batch cutting and multiple saw stations (FR-STK-015)

Batch/bundle cutting and multiple saw stations are brief P2 and SHALL NOT ship in v1 (annex A §A.15 DEV-006). The app SHALL NOT expose a bundle, nesting or station concept in navigation, settings, plans or the ledger. Adding one requires a new OpenSpec delta and the owner's approval.

#### Scenario: No station concept in v1

- **WHEN** the Inventory and plan surfaces are inspected
- **THEN** there is no station selector, bundle group or multi-station field

## Error states

Every message below is a localised resource pair (`en-US`, `ru-RU`) stating what happened and what the operator can do; none shows a stack trace, and none logs job, customer or stock data (brief §10.3, §8.8). A refusal SHALL write nothing.

| State | Where | Behaviour |
| --- | --- | --- |
| Stock too short / no compatible stock | Plan result, Inventory | names required length and material, shows the shortfall and "to buy" options, invents no bar (`FR-STK-009`) |
| Inventory changed since the plan snapshot | Reconcile | refuses before writing, names the changed source, offers Recalculate (`FR-STK-008`) |
| Unknown QR payload or deleted record | Scan, manual lookup | says the record is not in this notebook, offers manual lookup and Receive stock, creates nothing |
| Camera permission denied | Scan | states that manual ID lookup still works; permanent denial offers app settings; no repeat prompt |
| Remainder below `minReusableNm` | Reconcile review | the brief §7.12 question, neither answer preselected; a **missing** answer blocks confirmation and writes nothing, while an explicit "measure later" is what records `AWAITING_CONFIRMATION` on the outcome — the two are never rendered as each other (annex A §A.20.5; ADD-004) |
| Reservation held by another job or execution | Reconcile, manual Scrap / Adjustment / Correction | refuses before mutating, names the holding job and reservation, and writes nothing; only the consuming execution's reconciliation may close its own reservations (annex A §A.19) |
| Measured variance cannot be balanced | Reconcile review | refuses confirmation and names the bars and the missing actuals; `varianceAcknowledged` with a blank `varianceNote` is refused, and the flag never waives a reconstructable balance failure (annex A §A.20.4) |
| Reconciliation failed and rolled back | Reconcile | says explicitly that no inventory changed and the ticket still awaits reconciliation |
| Ledger integrity mismatch | Inventory, History | reports the affected stock, blocks its mutation, offers a reason-bearing correction; never self-repairs |
| Reversal refused | Correction sheet | names why: target missing, already reversed, or effect already re-used |
| Invalid status transition | Inventory, Scan | names the current status and the legal next action (for example, release before re-measure) |
| Measured length invalid | Measure sheet | rejects zero, negative or above the `Nm` maximum, keeps the entered text, names the field |
| Receipt quantity invalid | Receive stock | rejects zero, negative or above the receipt limit, keeps the form, names the field |
| Stocktake expectations changed | Stocktake apply | refreshes expected values, shows the new variance, requires confirmation again |
| Duplicate completion or stocktake line | Reconcile, Stocktake | silent no-op returning the first result; never shown as an error the operator must fix |
| Cost cannot be derived | Inventory, piece detail | shows "no cost recorded" rather than zero or an estimate |

## Decisions taken in this spec

- **DEC-stock-01 — Delta fields.** `deltaQuantity` counts batch bars; `deltaLengthNm` carries piece length. Rejected: one scalar field, which lets a three-bar receipt and a three-nanometre edit collide.
- **DEC-stock-02 — One stock reference per movement**, except the `RECLASSIFICATION` that singles a bar out of a batch, which names source batch and destination piece. Rejected: permitting both on every type, which has no single validated balance.
- **DEC-stock-03 — Availability is derived** as `physical balance − outstanding reservations`; a reservation never changes the physical balance. Rejected: decrementing on hand at reservation, which makes the physical count wrong.
- **DEC-stock-04 — Location is required on every piece and is metadata, not a movement.** Rejected: a nullable location, which defeats `FR-STK-003` and the rack; rejected: a zero-delta `ADJUSTMENT` per move, which dresses a metadata edit as a stock correction.
- **DEC-stock-05 — Batch reservations are created at ticket start, and end on reconcile, abandon, supersede, cancel or explicit release; re-planning releases the job's own reservations before candidates are chosen.** One exception is a job-scoped **one-piece** reservation made from Scan → act or Inventory before any ticket exists, which ticket start **adopts** rather than duplicates. Rejected: reserving when a plan is saved, which strands stock behind abandoned plans; rejected: a second reservation created at ticket start beside the pre-ticket one, which would double-count the same piece.
- **DEC-stock-06 — Release is whole-reservation.** Rejected: partial release, which needs a reservation line model the brief does not require.
- **DEC-stock-07 — One reversal per movement; a correction never targets a correction.** Rejected: correction chains, which make history unreadable; rejected: automatic compensation, which hides the defect.
- **DEC-stock-08 — Idempotency is enforced twice**, by `completionKey` and a deterministic per-movement key. Rejected: a disabled button, which cannot survive a double tap or process death.
- **DEC-stock-09 — Reconciliation checks the plan's source snapshot.** Rejected: applying against current stock, which would consume a different bar than the plan showed.
- **DEC-stock-10 — One `OFFCUT_CREATED` per plan bar**, keyed on execution and bar, reused when a pending remainder is measured later. Rejected: keying on the piece, which allows two pieces from one remainder.
- **DEC-stock-11 — Scan → Consume takes the whole piece**; partial use outside a plan routes to a one-part job. Rejected: ad-hoc partial consumption, which would move length outside the plan and the ticket.
- **DEC-stock-12 — Stocktake never edits a length**; missing pieces are `ARCHIVED`, not `SCRAPPED`. Rejected: scrap-on-missing, which destroys a piece that may sit on another rack.
- **DEC-stock-13 — Cost basis propagates in integer cents, floored, `null` when unknown.** Rejected: binary floating point; rejected: defaulting to zero, which fabricates a cost.
- **DEC-stock-14 — `qrToken` is a UUID distinct from `id`**, and the printed display code is the first 8 characters of `id` with an ambiguity list. Rejected: sequential human IDs, which need a counter that can collide after a restore.
- **DEC-stock-15 — `minReusableNm` starts at 12 in**, labelled as an editable starting value rather than shop truth. Rejected: `0`, which would make the brief §7.12 prompt never fire; rejected: a mandatory first-run question, which blocks the first cut for a setting the operator can change later.
- **DEC-stock-16 — One full-source `CONSUMPTION` per consumed source bar, and a remainder marked `SCRAP` writes no second movement.** The scrap answer is recorded on `ExecutionBarOutcome`; `MovementType.SCRAP` stays reserved for material that is still inventory and is discarded from the rack. Rejected: a `SCRAP` beside the `CONSUMPTION`, which would take the same material out of inventory twice and leave a balance no count can reproduce (`D27`, `D29`, `D31`, `D33`).
- **DEC-stock-17 — A measured remainder is recorded, never corrected toward the prediction.** Variance is acknowledged on the outcome row with a non-blank note when complete actuals cannot be reconstructed, and that acknowledgement never waives a balance that *can* be reconstructed. Rejected: silently replacing the measurement with `PlanBar.remainderNm`, which hides the variance the shop needs to see (`D28`, `D34`).
- **DEC-stock-18 — A deferred remainder is a decision, a missing choice is an error.** `AWAITING_CONFIRMATION` exists only on a durable `ExecutionBarOutcome`, is answerable later, and never counts as stock; an unanswered review step blocks confirmation. Rejected: one "pending" state for both, which a reader cannot tell apart from an unfinished form (`D30`, `D36`).
- **DEC-stock-19 — One barcode decoding path: CameraX plus the bundled ML Kit barcode model, offline on a clean install.** The merged permissions are disclosed, and the version is pinned at version freeze from the official release notes. Rejected: a Play-services-downloaded model or a ZXing path, which adds a second decoder and an online dependency a workshop cannot rely on (`D38`).

## Honest limits

- **The ledger records confirmations, not the physical world.** Reconciliation proves internal consistency — every movement applied once, every balance derivable — and cannot prove a bar was cut, a count was honest or a location is correct. A wrong confirmation is corrected by a reason-bearing movement, never by the app detecting it.
- **Idempotency protects this notebook on this device.** A restore replaces later movements with the backup's state, so a backup taken before a reconciliation does not know it happened; the ledger is only as current as the last backup (brief `FR-SET-004`).
- **A QR code is an identifier, not a record.** Without the local database or a backup it resolves to nothing, on this device or any other; the label's human-readable text is the only fallback.
- **Location history is not audited.** Only the current location and `updatedAt` survive a move; the movement ledger records quantity, length and status.
- **Stocktake cannot distinguish a miscount from a real change.** It shows a variance and records an operator-confirmed adjustment; the judgement stays with the operator.
- **The optimizer's math and the label's layout are out of this spec.** They are owned by `specs/cut-planning` and `specs/reports-and-backup`; this spec can be satisfied while those are wrong, which is why each has its own gate.
- **A token match is textual.** The depth and reservation rules this spec states are checked by reading named APIs in the slot's sources (`ACTION_SEND`, `FileProvider`, `SavedStateHandle` and the like). A source that contains `ACTION_SEND` and never offers it to the operator, or that declares an invariant and reaches it by another path, can still pass a textual check; only the owner's review and a run on the phone decide whether the handoff exists.
- **A ledger that balances in a test is not a shop that reconciles.** Arithmetic consistency is provable in a fixture; whether the physical count matched, whether the operator's answers were honest, and whether the movement history explains what is on the rack are not. The reconciliation transaction proves the notebook agrees with itself, never with the timber.
- **No runtime evidence exists yet.** This is a specification, not a built app: no scan has been taken, no reconciliation committed, no invariant observed on a device. Every `SHALL` here is a requirement on the build, and anything a reader wants to call verified is `UNVERIFIED` until a slot exists and a recorded run on the phone contradicts or confirms it.
