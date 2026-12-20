# Annex D — Second-audit findings and binding corrections

**Status:** authored 2026-10-25 from the second strict audit of `app-barstock`. Binds every
capability spec under `specs/*/spec.md`, `design.md` and `tasks.md`.
**Audit date:** 2026-10-25.

This register is **normative at the same precedence level as annex A**. Annex A §A.0 ranks the brief's
principles, then annex A, then the capability specs; the decisions below resolve the same class of
question annex A resolves — what the brief leaves open and what this change must not leave to the
implementer — so a capability spec may add detail but may not weaken a rule here. A capability spec
cites `annex D §D23…§D39` and `§D2-a…§D2-d` by identifier and adds only what is local to that
capability; it does not restate the rule in its own words, because a second wording is a second answer.
Where a row and annex A disagree, annex A wins for a definition it already owns and the disagreement is
reported rather than resolved by preference.

---

## D.1 How to read a row

The entries in `D.2` and `D.3` are written in the four fields below: the ID is the subsection heading,
and the other three are the labelled parts beneath it.

| Column | Meaning |
| --- | --- |
| **ID** | `D23`–`D39` for the register, `D2-a`–`D2-d` for the second-pass corrections. The ID is the stable citation; a spec cites the ID, never a paraphrase of the wording. |
| **Defect removed** | What would go wrong without the rule, described as a failure the app would actually ship — a wrong balance, a lost remnant, a false claim — not as a matter of taste. |
| **Binding rule** | The obligation, in `SHALL` / `SHALL NOT` language. `MAY` states a permission and nothing weaker. A rule a program or a test could contradict is written so that it can be contradicted. |
| **Enforced by** | Where the obligation lives: an annex section, one or more exact `### Requirement:` titles in a named capability spec, and/or task ids from `tasks.md`. |

**A row whose "Enforced by" column names nothing is a defect in this change.** A rule that only this
annex asserts is a rule no gate reads; naming a requirement title or a task id is what makes it
checkable, and `node scripts/check-annex-traceability.mjs` is what proves the title named actually
exists. The register therefore cites requirement titles **exactly as the spec headings print them**,
and it renames none of them.

**Forward references are named, not disguised.** This revision reserves `annex A §A.19`–`§A.24` for the
material these decisions need (availability and reservation invariants; predicted plan versus actual
outcome; execution lifecycle and abandonment; backup isolation; the platform and dependency baseline;
audit integration and precedence), and reserves `annex E-modern-ui-acceptance-gate.md` as the holder of
the modern-UI acceptance contract. Those citations name the designated home of a rule in this change;
they are not evidence that the section has been written, and a missing section is a defect to land, not
a licence to soften the rule.

---

## D.2 Register

### D23 — Reservation-safe stock changes

**Defect.** A manual scrap, adjustment or correction can remove material that another job's execution
already reserved. The bar then exists in a reservation and not in the rack, so the batch commits in a
state where physical on-hand is below its active reserved quantity: the next cut ticket either consumes
a bar that is gone or refuses at reconciliation with no honest explanation, and the ledger has silently
taken another job's material.

**Rule.**

- The batch invariant `physicalOnHand >= activeReservedQuantity >= 0` SHALL hold in **every committed
  state**, not only at the end of a workflow. `activeReservedQuantity(batch)` is the sum of `quantity`
  over `ACTIVE` reservations for that batch (annex A §A.19) — that sum, never a UI flag.
- A manual `SCRAP`, `ADJUSTMENT` or `CORRECTION` SHALL refuse **before mutating** when it would
  undercut another job's active reservation, and the refusal SHALL name the reserving job.
- The only exception SHALL be the reconciliation transaction, which MAY reduce on-hand while closing
  precisely the reservations that the consuming execution owns, all-or-nothing in one Room transaction.
- No workflow SHALL silently take, re-purpose or "borrow" another job's reserved material, and no
  workflow SHALL release a reservation it does not own.

**Enforced by.** `annex A §A.19`; `annex A §A.8` (one transaction, reservation is not consumption); `stock-ledger` — `Reservation holds stock without consuming it` · `Movement semantics for the closed set` · `Atomic, idempotent reconciliation` · `Corrections and reversals — history is never edited` · `Stocktake mode`; `cut-ticket-execution` — `Completion is one transaction, applied once`; `tasks.md` 5.4, 5.7, 5.10, 5.11.

### D24 — Skipped and replanned bars are proposed untouched

**Defect.** A plan bar whose steps were all `SKIPPED` or all `REPLANNED`, or a mixed bar with no
`COMPLETED` and no `PROBLEM` step, has no produced piece — but a reconciliation that reads "not
completed" as "consumed" writes a consumption for a bar that never left the rack. Job A's material
disappears from inventory and job B cannot find it.

**Rule.**

- A plan bar with **no** `COMPLETED` step and **no** `PROBLEM` step SHALL be proposed as `UNTOUCHED`
  during reconciliation, including the all-`SKIPPED`, all-`REPLANNED` and mixed cases.
- The operator SHALL confirm the physical outcome of every source; no proposal SHALL commit without
  that confirmation.
- Overriding a proposed-`UNTOUCHED` bar to `CONSUMED` SHALL require a non-blank reason, persisted on
  the `ExecutionBarOutcome` row **and** on the movement the consumption writes.
- A confirmed `UNTOUCHED` source SHALL become `RELEASED` with **no** physical movement.

**Enforced by.** `annex A §A.20`; `cut-ticket-execution` — `Step status semantics — only Completed is a produced piece` · `One source bar at a time, and navigation never changes a status` · `Completion is one transaction, applied once`; `stock-ledger` — `Atomic, idempotent reconciliation` · `Reservation holds stock without consuming it`; `tasks.md` 5.7.

### D25 — Modern-UI proof is a gate, not a promise

**Defect.** "The shell compiles", "a design board exists" and "the controls are clickable" are all
cheap to produce and none of them is evidence that a saw operator can use the app at arm's length.
Accepted as done, they let deep feature work proceed on a UI the owner has never seen running, and the
review that should have stopped it arrives after every screen is fixed in place.

**Rule.**

- Actual runtime screenshots and stateful flows SHALL pass the owner review gate **before** deep
  feature work, and the recorded outcome SHALL be the owner's decision in his own words.
- The evidence SHALL cover compact **and** expanded layouts, light **and** dark schemes, large text,
  accessibility semantics, system-UI integration (edge-to-edge, predictive back) and shop-floor
  usability at the saw.
- A compiling shell, a design board, a set of clickable controls, a mock dashboard or a faked success
  state SHALL NOT be recorded as a pass, and no placeholder screen or control handler SHALL be treated
  as delivered.
- While the review is outstanding the build SHALL NOT proceed past it; a failed review is resolved by
  changing the UI, never by re-describing the same screens.

**Enforced by.** `annex A §A.24`; `annex E` (modern-UI acceptance gate); `workshop-experience` — `The visual identity is declared before the UI is styled` · `Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status` · `Every screen ships empty, loading, error, stale and success states` · `The device run is the evidence, and it is recorded`; `tasks.md` 7.1–7.6, 8.3, 8.5.

### D26 — Prediction is immutable, actual output is its own record

**Defect.** Writing the measured result back into `PlanBar` rewrites the plan that was shown, made and
approved. Afterwards the report's "planned" column is whatever happened, a re-opened plan cannot be
told from its execution, the saved `inputDigest` no longer describes the revision's own bars, and a
restore cannot validate the actual data because there is no actual data.

**Rule.**

- `PlanBar` SHALL carry **predictions only**. `PlanBar.remainderNm` is an immutable predicted value and
  SHALL NOT be rewritten by execution, reconciliation, reporting or restore.
- Actual per-bar results SHALL live in `ExecutionBarOutcome`, with exactly **one row per physical
  `PlanBar`** for each reconciled execution (annex A §A.20).
- Reconciliation, reporting and restore SHALL validate outcomes **independently** from `PlanBar`; an
  outcome that disagrees with its prediction is a recorded variance (D28), never a correction of the
  prediction.
- A purchase-option bar SHALL have no outcome, because it can never execute (D2-a).

**Enforced by.** `annex A §A.6` (entity table), `annex A §A.20`; `stock-ledger` — `Atomic, idempotent reconciliation` · `Remainder disposition after a completed job`; `cut-ticket-execution` — `Actual measurement sits beside the plan, never over it`; `reports-and-backup` — `Planned and actual are two columns, never one number` · `JSON notebook backup — manifest, contents, exclusions` · `Restore validates a temporary model, then replaces in one transaction`.

### D27 — One full-source consumption, no double scrap

**Defect.** The source bar is already out of inventory: consuming it writes one `CONSUMPTION` for its
whole length. Marking the cut-off remainder `SCRAP` as a *second* negative movement decrements material
that has already been removed — a negative balance, a phantom scrap total, and a ledger in which the
bar was destroyed twice.

**Rule.**

- Consuming a source bar SHALL write **exactly one** full-source `CONSUMPTION` movement.
- A non-stock remainder marked `SCRAP` SHALL be an **outcome** (`ExecutionBarOutcome.remainderDisposition`),
  never a second negative movement. It creates no piece and carries no quantity.
- `MovementType.SCRAP` SHALL apply **only** to material that already exists in inventory and is being
  discarded from the rack.
- No path — reconciliation, a scan shortcut, a correction, a stocktake or a restore — SHALL create a
  second negative movement for a remainder of an already-consumed source bar.

**Enforced by.** `annex A §A.8` (amended), `annex A §A.20`; `stock-ledger` — `Atomic, idempotent reconciliation` · `Movement semantics for the closed set` · `Remainder disposition after a completed job`; `cut-ticket-execution` — `Completion is one transaction, applied once`.

### D28 — Measured versus predicted variance

**Defect.** A saw does not land on the prediction. If a measured remainder that exceeds or falls short
of `PlanBar.remainderNm` is rejected as invalid, the operator cannot record what is on the rack and
will enter a false number to get past the screen; if it is silently clamped, the app falsifies stock
without saying so.

**Rule.**

- A measured remainder SHALL NOT be rejected merely for exceeding or falling short of the prediction,
  and SHALL NOT be silently replaced by the predicted value.
- Exact physical balance SHALL be enforced when it is reconstructable from the complete actuals.
- Where it is not reconstructable, the operator's variance acknowledgement SHALL be persisted as
  `varianceAcknowledged` with a non-blank `varianceNote`, and the variance SHALL remain visible in the
  report and in the outcome row.
- The variance acknowledgement SHALL NOT waive any check that D34 and annex A §A.20 make mandatory.

**Enforced by.** `annex A §A.20`; `cut-ticket-execution` — `Actual measurement sits beside the plan, never over it`; `stock-ledger` — `Atomic, idempotent reconciliation`; `reports-and-backup` — `Planned and actual are two columns, never one number`.

### D29 — The inherited double-scrap acceptance test is removed

**Defect.** A surviving scenario, example, fixture or acceptance test that expects a second `SCRAP`
movement does not merely document the old bug — it makes the bug a requirement. An implementation that
satisfies the suite must violate D27, and the suite is green while the ledger is wrong.

**Rule.**

- No scenario, example, fixture or acceptance test SHALL expect a second `SCRAP` movement for a
  remainder of an already-consumed source bar.
- A test that asserts the double decrement SHALL be **removed**, not disabled, skipped or left as a
  commented expectation, and the no-double-scrap case SHALL be asserted in its place: one full-source
  consumption, one outcome row, unchanged on-hand after the remainder is marked `SCRAP`.
- The replacement assertion SHALL live where reconciliation is tested, not only in the report.

**Enforced by.** `annex A §A.20`; `stock-ledger` — `Atomic, idempotent reconciliation`; `cut-ticket-execution` — `Completion is one transaction, applied once`; `tasks.md` 0.2, 5.7.

### D30 — AWAITING_CONFIRMATION is a post-reconciliation outcome only

**Defect.** A *predicted* remainder carrying a disposition turns a guess into a plan classification: the
plan pretends to know the physical outcome, the value looks like pending inventory, and a reader cannot
tell a prediction from a decision. Keeping `PlanBar.remainderDisposition` makes the app store two
answers to one question.

**Rule.**

- A predicted remainder SHALL have **no** disposition and SHALL **not** be inventory, in any quantity,
  by any path.
- `AWAITING_CONFIRMATION` SHALL exist only on a durable `ExecutionBarOutcome`, after reconciliation,
  when the operator explicitly deferred the decision.
- `PlanBar.remainderDisposition` SHALL be removed from the model (annex A §A.6) and SHALL NOT appear in
  a schema, a backup payload or a report.
- `AWAITING_CONFIRMATION` SHALL NOT block reconciling the job, and SHALL NOT be counted as stock.

**Enforced by.** `annex A §A.5` (enums amended), `annex A §A.6`, `annex A §A.20`; `stock-ledger` — `Remainder disposition after a completed job`; `cut-ticket-execution` — `Actual measurement sits beside the plan, never over it`.

### D31 — The inherited ledger example is corrected

**Defect.** One inherited worked example still expects a separate `SCRAP` movement for a remainder of an
already-consumed bar. Implementers copy examples over rules, so the example keeps the defect alive even
after the normative text is fixed, and a later reader cites the example as the intended behaviour.

**Rule.**

- Every worked example, ledger scenario and fixture SHALL show **one** full-source `CONSUMPTION` plus an
  outcome marked `SCRAP` for the remainder, with **no** second negative movement and no resulting
  negative balance.
- An example that contradicts D27 SHALL be **corrected in place** in this revision — not annotated as
  historical, not left beside a corrected rule, and not moved to a "legacy" section.
- Where the brief's own wording is quoted inside the example, D33's resolution SHALL be printed with the
  quote.

**Enforced by.** `annex A §A.8` (amended example), `annex A §A.20`; `stock-ledger` — `Atomic, idempotent reconciliation`; `tasks.md` 0.2.

### D32 — Audit-trail completeness

**Defect.** Two separate failures of the same record. A later remainder resolution that **appends** a
second outcome for the same plan bar breaks the one-row cardinality, so `entityCounts` disagree on
restore and a repeat resolution can create a second offcut from one remainder. An override whose reason
lives only on the outcome leaves the movement unexplained, so History shows a consumption nobody can
justify and the reason is lost the moment the outcome row is re-read from a backup.

**Rule.**

- A later remainder resolution SHALL update the **same** `ExecutionBarOutcome` row, set its
  `remainderDisposition`, `offcutPieceId`/`consumptionMovementId` as applicable, `resolvedAt` and
  `updatedAt`. It SHALL NOT append a second outcome for that `planBarId`.
- A source-disposition override SHALL persist its non-blank reason on the outcome row (`overrideReason`)
  **and** on the movement it produces (`StockMovement.reason`). Neither is optional and neither is
  derived from the other at read time.
- The previous `updatedAt` SHALL NOT be overwritten as if the row had been created at resolution time;
  `createdAt` is the reconciliation time and stays.

**Enforced by.** `annex A §A.20`; `stock-ledger` — `Atomic, idempotent reconciliation` · `Remainder disposition after a completed job` · `Corrections and reversals — history is never edited`; `reports-and-backup` — `JSON notebook backup — manifest, contents, exclusions` · `Restore validates a temporary model, then replaces in one transaction`.

### D33 — The brief's ambiguous 'scrap movement' wording is resolved

**Defect.** The brief's phrase "scrap movement" can be read two ways: a movement row of type `SCRAP`, or
the act of scrapping a remainder. Read the first way against an already-consumed bar, it produces the
double decrement D27 forbids. Any document that quotes the phrase without the resolution hands the
ambiguity to the next implementer.

**Rule.**

- Where the brief's phrase "scrap movement" is quoted, the text SHALL state the resolution in the same
  passage: a remainder of an already-consumed source bar is an **outcome**, not a movement, and
  `MovementType.SCRAP` applies only to material that already exists in inventory.
- The phrase SHALL NOT be quoted as a normative instruction without that sentence, and a spec SHALL NOT
  paraphrase it into "write a scrap movement for the remainder".
- This resolution is the brief's own intent read against annex A §A.8 and is not a reduction of it: the
  remainder is still recorded, still reported and still excluded from stock — once, not twice.

**Enforced by.** `annex A §A.8`, `annex A §A.20`, `annex A §A.24`; `stock-ledger` — `Movement semantics for the closed set` · `Remainder disposition after a completed job`.

### D34 — Variance acknowledgement is narrow

**Defect.** Read as a general override, `varianceAcknowledged` becomes a checkbox that commits a bar
whose balance does not close even when every actual was recorded and the failure was fully
reconstructable. An unbalanced bar then enters the ledger with the operator's signature on a failure the
app could have caught — and a restore accepts it, because nothing re-checks the combination.

**Rule.**

- `varianceAcknowledged` SHALL NOT waive a reconstructable physical-balance failure. When the complete
  actuals close, they SHALL close; a flag SHALL NOT stand in for arithmetic that can be done.
- The legal combinations of `(consumed, actualRemainder, remainderDisposition, offcutPieceId, movements)`
  SHALL be constrained exactly as annex A §A.20 states, and any combination outside that set SHALL be
  refused naming the failing element.
- The same validation SHALL run again **on restore**, against the restored model, not only on the write
  path.
- An acknowledgement SHALL require a non-blank `varianceNote`; a bare `true` SHALL be refused.

**Enforced by.** `annex A §A.20`; `stock-ledger` — `Atomic, idempotent reconciliation`; `reports-and-backup` — `Restore validates a temporary model, then replaces in one transaction` · `Backup schema versioning and the exact refusal`.

### D35 — Traceability is 86 requirement identifiers

**Defect.** A count of 78 drops the eight `FR-BILL-*` requirements. The "not smaller than the brief"
claim is then measured against a smaller set than the brief contains, Billing loses named owners, and an
unmapped requirement looks like a requirement that never existed.

**Rule.**

- The unchanged brief SHALL contain **86** distinct `FR-*` identifiers, including all eight
  `FR-BILL-*` requirements.
- All 86 SHALL be individually mapped in `annex/C-coverage-matrix.md`'s `Brief id` column, each to an
  owning requirement or an explicit `DEFERRED`/`OUT` label.
- No requirement SHALL be inferred from the count, and no identifier SHALL be invented to reach it: the
  number is the result of the mapping, never its input.

**Enforced by.** `annex A §A.17`; `annex C` (`Brief id` column and its re-verification block); `pro-unlock` — `One non-consumable product, one permanent entitlement` · `Unlock only on a verified PURCHASED state` · `Restore from the current Play account, with no app account` · `An unverifiable entitlement never touches the notebook` · `Billing's data consequences are declared, not assumed away`; `tasks.md` 0.1.

### D36 — A missing choice is not a deferred decision

**Defect.** The review step and the model conflate two different states: the operator did not answer,
and the operator answered "I defer this". Treated as one, a bar commits with no disposition — and either
the remnant vanishes silently, or it is written as `NONE` and a real piece is declared never to have
existed.

**Rule.**

- An absent remainder choice at the review step SHALL be a **validation error that blocks confirmation**,
  naming the bar and offering the choices. It writes nothing and resolves nothing by default.
- An explicit `AWAITING_CONFIRMATION` SHALL be a **recorded operator decision** that survives
  reconciliation, is visible in the job's reconciliation summary and remains answerable later.
- The UI and the model SHALL NOT derive one state from the other: the validation error SHALL NOT be
  rendered as "pending", and the deferred decision SHALL NOT be rendered as "not yet answered".

**Enforced by.** `annex A §A.20`; `stock-ledger` — `Remainder disposition after a completed job`; `cut-ticket-execution` — `The review mutates nothing`; `workshop-experience` — `Failure is presented calmly, and nothing is destroyed by it`.

### D37 — Abandonment is pre-work only

**Defect.** Abandoning a ticket after a cut releases its reservations and states "no stock changed". The
physical bar is shorter than the ledger says, the reservations that protected the material are gone, and
the app asserts a fact that is false — the one claim a local-only ledger cannot survive making.

**Rule.**

- A simple `ABANDONED` transition, with reservation release and the claim "no stock changed", SHALL be
  allowed **only before physical work**: no `COMPLETED` step, no `PROBLEM` step and no recorded actual
  measurement.
- Once any physical-work evidence exists, the app SHALL keep the execution and its reservations and SHALL
  require reconciliation or the correction flow. It SHALL NOT offer a path that silently releases them.
- The app SHALL NOT claim "no stock changed" after physical-work evidence, and SHALL NOT use that
  wording for any state in which a measurement or a completed step exists.
- An abandonment that is allowed SHALL still be confirmed explicitly and SHALL be recorded.

**Enforced by.** `annex A §A.21`; `cut-ticket-execution` — `Interruption, process death and restart lose nothing but a half-typed field` · `History and audit — who cut what, against which revision` · `A revision that stops being current ends the execution without writing stock`; `stock-ledger` — `Reservation holds stock without consuming it`; `tasks.md` 5.6, 5.7.

### D38 — One QR scanner path

**Defect.** Two decoding paths, or a model that arrives over the network, break the app's own offline
posture: a clean install in airplane mode — the state the persona actually works in — fails to scan, and
the failure surfaces at the saw rather than in a test. A Play-services-downloaded model also adds a
runtime dependency the slot cannot verify, and a second path means the tested one is not necessarily the
shipped one.

**Rule.**

- QR decoding SHALL use **CameraX + bundled `com.google.mlkit:barcode-scanning`** (bundled model, works
  on a clean install in airplane mode). The version SHALL be pinned at version freeze from the official
  release notes and SHALL NOT be guessed here.
- The app SHALL NOT include an online-dependent scan variant, a Play-services-downloaded model, or a
  ZXing decoding path in v1.
- The dependency SHALL be verified **permission-by-permission in the merged manifest** and proven offline
  on the test device **before** the scan requirement is marked delivered.
- A single scan entry point SHALL serve Scan → act, label lookup and reconciliation alike; a second
  decoder behind a flag SHALL NOT ship.

**Enforced by.** `annex A §A.12`, `annex A §A.13`, `annex A §A.23`; `stock-ledger` — `QR identity and scanning` · `Scan → act shortcuts`; `tasks.md` 5.9.

### D39 — The 78-identifier count is corrected to 86

**Defect.** A correction applied in one document and restated wrongly in another leaves two live
numbers. An implementer reading 78 in a downstream file concludes eight requirements are unmapped or
non-existent, and a manifest that records the wrong count certifies a traceability claim nobody can
reproduce.

**Rule.**

- **86** SHALL be the only count stated for the brief's distinct `FR-*` identifiers in this change.
- A document that states 78 SHALL be **corrected**, not annotated as superseded, so no reader has to
  decide which number is current.
- The correction SHALL keep the eight `FR-BILL-*` identifiers visible in the count's basis, because
  omitting that family is the specific mechanism that produced 78.
- D35 SHALL be read with D39: the count is a measurement of the mapping, and the mapping is the record.

**Enforced by.** `annex A §A.17`, `annex A §A.24`; `annex C` (its re-verification block and `Brief id` column); `tasks.md` 0.1.

---

## D.3 Additional binding corrections from the second pass

These four were carried out of the same pass and have no `D23…D39` number because they correct an
existing rule rather than add a domain decision. They are cited as `§D2-a`…`§D2-d`.

### D2-a — PURCHASE_OPTION is never physical and never executable

**Defect.** A `StockOption` is a supplier offer, not a bar on the rack. A plan that mixes one into its
sources looks complete, and an execution started from it either consumes material that does not exist or
substitutes a different bar for the one the plan showed — the substitution a shop-floor app must never
make silently.

**Rule.**

- A `StockOption` SHALL never be physical stock, never a consumption source and never executable, by any
  path — plan, ticket, scan, stocktake or reconciliation.
- A current plan containing **even one** purchase-option bar SHALL block `Start cutting`, naming the
  purchase bars.
- The app SHALL offer `Receive stock`; the receipt SHALL update the ledger and the stock version, and the
  operator SHALL recalculate the plan against physical sources before starting.
- No hidden substitution of one source for another SHALL occur, and a purchase bar SHALL NOT be counted
  as on-hand by the validator or the totals.

**Enforced by.** `annex A §A.7`, `annex A §A.19`; `job-workbook` — `Stock options are purchasable options, not stock on hand`; `stock-ledger` — `Inventory model — batches, pieces and purchasable stock`; `cut-planning` — `PlanValidator independently re-checks every bar`; `cut-ticket-execution` — `Execution starts only from a saved, current plan revision`; `tasks.md` 4.7, 4.9.

### D2-b — Manual QR reservation of one piece, adopted atomically at ticket start

**Defect.** The brief requires reserving a scanned offcut for a job, while a ledger in which reservations
begin only at ticket start cannot express it. Implementations resolve the contradiction one of two ways:
a scan reservation that nothing ever adopts (the bar is held forever), or a ticket start that ignores it
and reserves a second time (the job holds the same bar twice).

**Rule.**

- A job MAY reserve **one** tracked offcut from Scan → act or from Inventory, for the same job; a piece
  reservation's `quantity` SHALL be exactly 1 and the reservation SHALL be job-scoped.
- Ticket start SHALL **atomically adopt** that reservation for the same job (`adoptedByExecutionId`) in
  the same transaction that creates the execution's other reservations; it SHALL NOT create a second
  reservation for the same piece.
- Batch reservations SHALL be created **at ticket start**, in the quantity the plan uses.
- Re-planning a job SHALL release that job's own reservations **before** candidate selection, so one job
  cannot reserve the same bar twice.
- An adoption SHALL be refused when the reservation is not `ACTIVE`, belongs to another job, or names a
  piece whose status or length changed since the reservation.

**Enforced by.** `annex A §A.19`; `stock-ledger` — `Reservation holds stock without consuming it` · `Scan → act shortcuts`; `cut-ticket-execution` — `Execution starts only from a saved, current plan revision`; `tasks.md` 5.4.

### D2-c — An own reservation is not a conflict

**Defect.** Reconciliation that treats "source not `AVAILABLE`" as a conflict fails on the reservation
the ticket itself created: an execution can never reconcile its own bars. The obvious workaround —
releasing before checking — destroys the guard for genuinely conflicted material.

**Rule.**

- Reconciliation SHALL validate the physical state **and** the reservation owned by the same execution.
  A self-owned `ACTIVE` reservation SHALL be expected, and SHALL be closed by the consumption in the
  same transaction.
- Another execution's reservation, a lost reservation, or a genuine source conflict SHALL block safely
  **before any write**, naming which of the three it is.
- Reconciliation SHALL NOT release, re-create or re-point another execution's reservation, and SHALL NOT
  treat a self-owned reservation as evidence that the bar is free for anyone else.

**Enforced by.** `annex A §A.19`, `annex A §A.20`; `stock-ledger` — `Atomic, idempotent reconciliation` · `Reservation holds stock without consuming it`; `cut-ticket-execution` — `Completion is one transaction, applied once`; `tasks.md` 5.7.

### D2-d — Job-effective availability digest, not a global version alone

**Defect.** A global stock version changes when any material changes anywhere — including material this
job cannot use. Blocking on that number alone stops a valid ticket for a reason that has nothing to do
with it, and teaches the operator to dismiss the conflict, which is exactly the reflex that lets a real
one through.

**Rule.**

- On any stock version mismatch the app SHALL re-read Room consistently and compare a **job-effective
  candidate digest** — the candidates and quantities this job can actually see — before deciding.
- When the job-effective digest is unchanged, the mismatch SHALL NOT block; the app SHALL proceed and
  SHALL record that it re-validated.
- When the digest differs, the app SHALL block before any write and SHALL name the changed input and
  offer recalculation.
- Execution start SHALL re-validate atomically, so a check performed in the review and a check performed
  at start cannot disagree.

**Enforced by.** `annex A §A.19`; `cut-planning` — `A plan revision is versioned and can go stale`; `cut-ticket-execution` — `Execution starts only from a saved, current plan revision`; `stock-ledger` — `Atomic, idempotent reconciliation`; `tasks.md` 4.10, 5.7.

**Not given an identifier.** The same pass also reaffirms that restore is atomic **within** the Room
notebook transaction, not across Room, DataStore and files. That rule already has an owner and needs no
new citation: `reports-and-backup` — `Restore validates a temporary model, then replaces in one transaction`.

---

## D.4 What this register does not prove

- **The audit validated documents, not an Android build.** The audited input was a specification bundle;
  it contained no application source. No Gradle resolution, no Room/KSP compile, no Compose runtime, no
  screenshot test, no device run, no Billing transaction and no AAB inspection was performed. Every
  build, runtime, screenshot, Billing and AAB claim in this change therefore remains `NOT RUN` — or
  `BLOCKED` where it waits on an implementation and a release environment that do not exist yet.
- **A register of decisions cannot prove an implementation honours them.** This annex records what the
  app must do and where the obligation lives. Whether the shipped code does it is answered only by the
  requirement scenarios, the task ids named beside each rule, and the recorded on-device evidence — none
  of which this document contains.
- **Static text checks prove presence, links and uniqueness, not compatibility or correctness.** A green
  consistency pass says the documents agree with each other; it cannot say the pinned toolchain compiles
  together, that a screen is usable at the saw, or that a purchase completes and is acknowledged.
- **The identifier count cannot be proved from this workspace** (D.5). It is asserted as 86 by D35 and
  D39 and reproduced only through annex C's first column, because the brief the count would be measured
  against is absent.
- **Version numbers are dated candidates, not compatibility proof.** Every version this change names is a
  reading from an official page on a date. A coherent graph of AGP, Gradle, JDK, Kotlin strategy,
  compiler, KSP, BOM, navigation and Billing is proven by a clean build and a test, not by a table.
- **The audit cannot claim it found every defect of a class it named.** Each row records one defect it
  removed; an unread path may hold another instance of the same class. The mitigation is the requirement
  title and task id beside each rule, which a later reader can check independently — not this register's
  completeness.

---

## D.5 Source inventory and the missing brief

Annex A §A.0 names `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md` as the product source of truth, and
annex A §A.15 DEV-004 records that the brief is promoted to
`docs/ideation/2026-10-23-barstock-cut-planner.md` before the recon contracts are authored. Both paths
were measured in this workspace on 2026-10-25.

**Observed output, verbatim.**

```text
PS> Test-Path .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md
False

PS> Test-Path docs/ideation/2026-10-23-barstock-cut-planner.md
False

PS> (rg -o "FR-[A-Z]+-[0-9]{3}" openspec/changes/app-barstock/annex/C-coverage-matrix.md | Sort-Object -Unique).Count
86
```

A supporting reading, from the same session:

```text
PS> node scripts/check-annex-traceability.mjs
change:   app-barstock
specs:    7 (cut-planning, cut-ticket-execution, job-workbook, pro-unlock, reports-and-backup, stock-ledger, workshop-experience)
citations checked: 235
unresolved: 0
```

**What follows, labelled.**

- **MEASURED** — `Test-Path .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md` printed `False`: the brief that
  annex A §A.0 names as the product source of truth **is absent from this workspace**.
- **MEASURED** — `Test-Path docs/ideation/2026-10-23-barstock-cut-planner.md` printed `False`: the
  promoted copy that annex A §A.15 DEV-004 promises is also absent, so the brief cannot be read here
  under either name.
- **MEASURED** — the third command in the verbatim block above printed `86`: annex C carries 86 distinct
  identifiers, and annex C is the only place in this workspace where that set can be counted.
- **MEASURED** — `node scripts/check-annex-traceability.mjs` printed `citations checked: 235` and
  `unresolved: 0`: every requirement title annex C cites exists in the spec it credits.
- **UNVERIFIED** — that the 86 identifiers in annex C are exactly the 86 in the brief. Deciding it needs
  the brief itself: the third command above, with its path changed to the brief, compared with the
  matrix's first column — run by whoever holds the brief.

```text
PS> (rg -o "FR-[A-Z]+-[0-9]{3}" .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md | Sort-Object -Unique).Count
```

**Therefore.** The 86 identifiers survive only through annex C's first column. The matrix is internally
consistent — its citations resolve — but its completeness against the brief is unproven here, because
the document it claims to cover is not present. **Before any claim of full traceability is made**, an
implementer MUST obtain the brief, or the owner MUST confirm in his own words that
`annex/C-coverage-matrix.md` is the complete record of the brief's requirements. Until one of those
happens, this change states a traced mapping of 86 identifiers, not a proven one. This is a recorded gap
in the source inventory, not a decision that the brief may be dropped: annex A §A.0's precedence order
keeps the brief's principles above every document in this change, and a missing copy does not lower
them.

### D.5.1 Closure — 2026-10-26, measured

The gap above is closed, and it is closed by a reading rather than by the owner attesting the matrix.
The brief was placed at `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md` by the owner and read in the
2026-10-26 session. The audit's own `UNVERIFIED` row is now `MEASURED`:

```text
PS> Test-Path .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md
True
PS> Get-Item .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md | % Length
99595
PS> (rg -o "FR-[A-Z]+-[0-9]{3}" .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md | Sort-Object -Unique).Count
86
PS> Compare-Object <brief ids> <matrix ids>          # both directions
(no output — the sets are equal)
```

- **MEASURED** — the brief exists at the path §A.0 names, at 99 595 bytes.
- **MEASURED** — it prints **86** distinct `FR-*` identifiers, the same number annex C carries.
- **MEASURED** — the two sets are equal in both directions: nothing in the brief is missing from the
  matrix, and nothing in the matrix is absent from the brief.
- **MEASURED** — annex C has 86 `FR-` rows, each with a non-empty owner and a non-empty `Where` cell.
- **MEASURED** — `node scripts/check-annex-traceability.mjs` still prints `citations checked: 235`,
  `unresolved: 0`.

What this does **not** settle, and the reason the closure is narrow: set equality is not semantic
equality. A row could name the right identifier and summarise its sentence wrongly, and every command
above would still pass. That half was and remains a reader's check, which is exactly why §A.24.5 lists
it among the things this change cannot prove. The earlier `traced` label is upgraded to **proven for
the identifier set**, and no further.

**One consequence for the build.** `docs/ideation/2026-10-23-barstock-cut-planner.md` (the promoted
copy `DEV-004` requires) is now creatable from the brief, and task 1.1 is unblocked.

---

## D.6 Cross-reference to the specs

The table below is what the capability-spec writers work from. **Primary** is the spec whose
requirements must carry the rule; **also** names a spec that must cite it where the rule crosses its
boundary. A spec that lists an ID here and does not carry it is a defect in that spec. D35 and D39 name
`annex C` as primary because the obligation sits on the matrix itself — the capability half is that every
spec carries the identifiers the matrix maps to it, which is why `pro-unlock` appears beside them.

| ID | Primary spec | Also | What the spec must own |
| --- | --- | --- | --- |
| D23 | `stock-ledger` | `cut-ticket-execution` | The batch invariant, refusal-before-mutation on manual scrap/adjustment/correction, and the reconciliation-only exception |
| D24 | `cut-ticket-execution` | `stock-ledger` | The `UNTOUCHED` proposal for bars with no `COMPLETED`/`PROBLEM` step, operator confirmation, the reason on an override |
| D25 | `workshop-experience` | `annex E`; `tasks.md` | The owner-review gate before deep feature work, and the six kinds of evidence that constitute it |
| D26 | `stock-ledger` | `cut-ticket-execution`, `reports-and-backup` | `ExecutionBarOutcome` cardinality; `PlanBar` predictions never rewritten; independent validation |
| D27 | `stock-ledger` | `cut-ticket-execution`, `reports-and-backup` | One full-source `CONSUMPTION`; `SCRAP` remainder as outcome, never a movement; `MovementType.SCRAP` scope |
| D28 | `cut-ticket-execution` | `stock-ledger`, `reports-and-backup` | Measured remainder never rejected for variance; reconstructable balance enforced; persisted acknowledgement |
| D29 | `stock-ledger` | `cut-ticket-execution`; `tasks.md` 0.2, 5.7 | The removed double-scrap acceptance test and the assertion that replaces it |
| D30 | `stock-ledger` | `cut-ticket-execution` | `AWAITING_CONFIRMATION` only as a post-reconciliation outcome; `PlanBar.remainderDisposition` removed |
| D31 | `stock-ledger` | `annex A §A.8`, §A.20 | The corrected worked example: one consumption plus an outcome, no second movement |
| D32 | `stock-ledger` | `reports-and-backup` | The same outcome row updated on later resolution; override reason on outcome **and** movement |
| D33 | `stock-ledger` | `annex A §A.24` | The resolution printed wherever the brief's "scrap movement" phrase is quoted |
| D34 | `stock-ledger` | `reports-and-backup` | The acknowledgement never waiving a reconstructable failure; legal combinations; re-check on restore |
| D35 | `annex C` | `pro-unlock`; `tasks.md` 0.1 | All 86 identifiers individually mapped, including the eight `FR-BILL-*` |
| D36 | `cut-ticket-execution` | `stock-ledger`, `workshop-experience` | Missing choice blocks confirmation; explicit deferral is a recorded decision; the two are never conflated |
| D37 | `cut-ticket-execution` | `stock-ledger` | Pre-work-only abandonment; retention and reconciliation after physical-work evidence; no false "no stock changed" |
| D38 | `stock-ledger` | `annex A §A.23`; `tasks.md` 5.9 | CameraX + bundled ML Kit as the only path; merged-manifest and airplane-mode proof before delivery |
| D39 | `annex C` | `annex A §A.17`, §A.24 | 86 as the only stated count, with the `FR-BILL-*` family visible in its basis |
| D2-a | `stock-ledger` | `cut-planning`, `cut-ticket-execution`, `job-workbook` | `StockOption` never physical or executable; `Start cutting` blocked; receive-then-recalculate; no substitution |
| D2-b | `stock-ledger` | `cut-ticket-execution` | One-piece job reservation, atomic adoption at ticket start, batch reservations at start, release before re-plan |
| D2-c | `stock-ledger` | `cut-ticket-execution` | Self-owned reservation expected and consumed; other-execution, lost and genuine conflicts block before write |
| D2-d | `cut-ticket-execution` | `cut-planning`, `stock-ledger` | Job-effective candidate digest on version mismatch; atomic re-validation at start; no block on an irrelevant global version |

**Two consequences for the writers, and the second is now carried rather than owed.** First, D27, D29,
D31 and D33 are one rule seen from four angles — one full-source consumption, the removed test, the
corrected example, the resolved wording — and a spec that carries one and not the others leaves the
defect reachable. Second, this annex's earlier draft recorded that `stock-ledger`'s reconciliation
requirement still listed `SCRAP` among the movements the transaction writes for a confirmed scrap.
**That is no longer true, measured on 2026-10-26:** the requirement now enumerates exactly one
full-source `CONSUMPTION` per consumed bar, `OFFCUT_CREATED` for `REUSABLE`, the outcome rows, the
closing reservations, the job quantities, the execution state and the movement links — and states in
the same section that a remainder marked `SCRAP` writes **no** movement. `MovementType.SCRAP` remains
available for material that is already inventory and is being discarded from the rack. The finding is
kept here as the record of what was owed; the owning spec has paid it.


---

## D.7 Third pass — 2026-10-26, after the brief was restored

The second pass could not read the brief. This pass could, so it asked the question the identifier
check cannot answer: **does a spec say the same thing the brief's sentence says?** Five defects were
found, and each is closed in the same session, before any application source exists — which is the
cheapest moment to close one.

They are labelled `F1`…`F5` rather than `D40`…, deliberately: §A.24's index maps every `D` number to
the annex section that carries the rule, and these five are carried directly by the documents named
below, so no index row and no dangling reference is created.

| # | Symptom | Root cause | Fixed in |
|---|---|---|---|
| **F1** | The Free/Pro boundary contradicted itself one line apart: `annex A §A.10` said Free has no `CSV import/export` and, on the next row, parenthesised Free's notebook row as "export of own data as CSV only". `pro-unlock`'s table repeated the same contradiction; `reports-and-backup` **required** a free CSV of own records; `workshop-experience`'s Settings row named an export with no gate. Brief §9.2 puts CSV on the **Pro** list and the PDF-with-footer and copyable text on the Free list, so the free CSV was a paid feature leaking out of the paywall. | The free tier's `FR-SET-006` "export their own data" was solved with the nearest file format instead of the one the brief actually grants a free user, and the parenthetical was written to justify it rather than checked against the row above it. | `annex A §A.10` (CSV row marked machine-readable and Pro in both directions, notebook row corrected, templates row added, non-negotiable restated); `pro-unlock` (table rows and the "never blocks" sentence); `reports-and-backup` (free export set is PDF + printed ticket + text share; the free CSV is withdrawn in writing; the CSV requirement now names its `CSV_TRANSFER` moment) |
| **F2** | Two acceptance tests could not both pass: `stock-ledger` requires a **non-blank** `location` on every `StockPiece` and explicitly rejects a nullable column, while `job-workbook` carried a scenario asserting that stock saves with no location and that no location is *ever* required. `FR-STK-003` puts location in an offcut's **required** field list; `FR-MAT-006` only forbids a mandatory *hierarchy*. | The two brief sentences were merged into one rule instead of being applied to the two different records they describe. | `job-workbook` (the requirement now states location **optional on a batch, required and non-blank on a piece**; the scenario is renamed and asserts both halves) |
| **F3** | `job-workbook` gated job templates on Pro and cited "annex A §A.10, advanced templates", and `pro-unlock` declared `ADVANCED_TEMPLATES` — but `annex A §A.10` had **no** templates row at all, and no `OD` recorded the decision. Brief §9.2's Pro list does name "advanced templates", so the gate was right and its boundary row was missing. | A row was added to the enforcing spec and forgotten in the annex the spec cites as the boundary's single source. | `annex A §A.10` (new row: Advanced templates `FR-JOB-011` — Free **no**, Pro yes) |
| **F4** | `FR-OPT-004` requires the engine to "explain the number/model of cuts used in a stock layout". The model was explained (per-cut kerf, ordered numbered cuts, kerf totals); a per-bar **cut count** was only re-derived internally and never shown, so an operator could not check a saw setup against a number. | The requirement was read as "kerf is visible" and its second noun — *the number of cuts* — was not carried. | `cut-planning` (`One kerf and end-trim model for every consumer` now requires each `PlanBar` to expose its re-derived `cutCount` and the screen, ticket and PDF to state `N cuts × k` per bar, with a stated form for `cutCount = 0`) |
| **F5** | `annex A §A.0` still told a reader the brief was absent and that no full-traceability claim could be made, while `annex D §D.5.1` recorded it present with the sets equal — a contradiction between the precedence document and its own audit annex, in the section a builder reads first. | §D.5.1 closed the gap and the note that opened it was not revisited. | `annex A §A.0` (the note now records the closure and points at §A.24.3 and §D.5.1) |

**What this pass does not prove.** It read the brief and the seven specs and compared sentences; it ran
no build, no gate and no device. A defect that needs three documents read together and still disagrees
with all of them would survive it, and the brief's own §1.5 competitive benchmark remains unrun
(`DEV-003`), so no competitor claim is available to any of these documents yet.

**Claim ledger.**

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| The brief was present and printed 86 distinct ids | MEASURED | `Test-Path` → `True`; `(rg -o "FR-[A-Z]+-[0-9]{3}" … | Sort-Object -Unique).Count` → `86`; `Compare-Object` against the matrix → no output |
| Brief §9.2 lists CSV under Pro and PDF/text under Free | MEASURED | `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md:796-811` |
| Annex A §A.10 contradicted itself on CSV before F1 | MEASURED | `annex/A:460` vs `annex/A:461` as read before the edit |
| `reports-and-backup` required a free own-records CSV before F1 | MEASURED | `specs/reports-and-backup/spec.md:452` as read before the edit |
| `stock-ledger` requires a non-blank location on a piece and rejects a nullable column | MEASURED | `specs/stock-ledger/spec.md:185`, `:563` |
| `job-workbook` asserted location is never required before F2 | MEASURED | `specs/job-workbook/spec.md:327-330` as read before the edit |
| Annex A had no templates row before F3 | MEASURED | `rg -n "template" annex/A-normative-decisions.md` → no match (exit 1) before the edit |
| No requirement displayed a per-bar cut count before F4 | MEASURED | `rg -n "cutCount" specs/cut-planning/spec.md` → derivation, balance and tests only |
| Annex A §A.0 said the brief was absent before F5 | MEASURED | `annex/A:9-14` as read before the edit |
| Each of the five is closed in the documents named in the table | MEASURED | the edits above; re-read after applying, and `node scripts/check-annex-traceability.mjs` still reports `unresolved: 0` |
| The app is correct, or the specs now describe a correct app | UNVERIFIED | no Gradle build, no test run and no device exist in this workspace; this annex proves documents agree, never that code works |
