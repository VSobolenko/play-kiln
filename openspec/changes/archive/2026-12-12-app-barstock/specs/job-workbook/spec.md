# Job workbook — jobs, parts and material specifications

## Purpose

Turn **one real customer job** into a part list the shop can plan against, and keep that list, its material
specification and its purchasable stock options accurate for the life of the job. This is the `before`
stage of the product's job shape (annex A §A.2), handed to cut planning (`during`) and to the stock ledger
(`after`).

Owns brief §4.2, §7.5–7.7, the §10.3 error states belonging to entry and catalogue, the §11 criteria that
touch them, and the §13.6 never-list as it constrains jobs, parts and specifications. Requirement ids, per
annex A §A.16: `FR-JOB-001…007`, `FR-JOB-009…013`, `FR-MAT-001`, `FR-MAT-002`, `FR-MAT-004…008`.

**Outside, named so nothing widens by accident.** Plan staleness, compatibility mixing (`FR-JOB-008`,
`FR-MAT-003`) and the kerf/trim model → `cut-planning`. Batches, pieces, on-hand quantity, movements,
offcuts, labels, scan → `stock-ledger`. Cut ticket, executions, shop mode, reconciliation →
`cut-ticket-execution`. PDF, CSV export, JSON backup/restore → `reports-and-backup`. Entitlement policy,
price display, purchase/restore → `pro-unlock`. Layout, navigation, identity, state chrome →
`workshop-experience`.

## Normative decisions

Cited, never restated: re-wording an annex value is how two answers start.

| Topic | Source | How it binds here |
|---|---|---|
| Length, quantity, limits | annex A §A.3 | all dimensions `Nm`; `requestedNm ∈ 396 875…18 288 000 000`; `quantity ∈ 1…999`; ≤ 500 part rows, ≤ 2 000 instances |
| Money | annex A §A.3 | integer cents (`Long`), no binary floating point, every figure labelled with its basis |
| Closed sets | annex A §A.5 | `JobStatus` is exactly `DRAFT`, `PLANNED`, `READY`, `IN_PROGRESS`, `NEEDS_REVIEW`, `COMPLETED`, `CANCELLED` — no free-form status |
| Entity and field names | annex A §A.6 | `Job`, `Part`, `MaterialSpec`, `StockOption` verbatim; **this spec invents no stored field** |
| Free / Pro | annex A §A.10 | 3 saved jobs free; CSV import and templates Pro; the limit blocks a new job only |
| Identity, locales | annex A §A.1 | `en-US` default + `ru-RU`; every user-visible string is a resource in both |

## ADDED Requirements

### Requirement: A job is created from a real customer job (FR-JOB-001)

Creating a job SHALL require only a non-blank `title` and SHALL accept optional `reference`, `customerRef`
and `notes` (annex A §A.6). No customer entity, profile or account SHALL be required or created
implicitly: `customerRef` is a plain string, so a one-off calculation is a titled job with rows. A new job
SHALL be `DRAFT` with `createdAt`, the free-tier check SHALL precede any write, and string limits
(DEC-job-10) SHALL be enforced on entry, never by silent truncation.

#### Scenario: One-off calculation needs no customer

- **WHEN** the user taps `Create job`, types `Gate frame` and saves nothing else
- **THEN** a `DRAFT` job exists with that title and no part rows, and no customer record exists anywhere

### Requirement: Auto-save with a visible draft state (FR-JOB-002)

Every valid field edit SHALL persist without a per-field Save control, with a persistent state —
`Saving…`, `Saved · <time>`, `Could not save`. An edit SHALL be durable once its value parses; leaving the
screen SHALL write it without waiting for a debounce. One invalid field SHALL block only its own row, never
the rest of the job, and a failed write SHALL be reported in place with the text kept. `updatedAt` SHALL
advance on every committed write and drive list ordering.

#### Scenario: Back navigation keeps the edit

- **WHEN** the user types a quantity and immediately presses Back
- **THEN** reopening shows that quantity and the list row shows a saved state

### Requirement: Guarded job lifecycle (FR-JOB-003)

Status SHALL change only along these edges; every other pair SHALL be refused with a readable reason, and
a same-status write SHALL be a no-op that records no event.

| From → To | Triggered by | Guard |
|---|---|---|
| — → `DRAFT` | user (`Create job`, duplicate, template) | title non-blank; free limit allows a new job |
| `DRAFT` → `PLANNED` | system, on saving a revision with `state = CURRENT` and `solverStatus ∈ {FEASIBLE, BEST_FOUND, PROVEN_OPTIMAL}` | revision matches the job's parts (`inputDigest`) |
| `PLANNED` → `READY` | system when the revision has zero unplaced instances; user (`Mark ready`) when the unplaced list is non-empty | a current revision exists; the acknowledgement is recorded in it (DEC-job-02) |
| `PLANNED` → `DRAFT` | system, when no revision in `CURRENT` remains | last revision deleted, or superseded with no successor |
| `READY` → `IN_PROGRESS` | user, starts the cut ticket | current revision; execution created by `cut-ticket-execution` |
| `READY` → `PLANNED` | system, when the revision becomes `STALE` | flag computed by `cut-planning`; this spec only demotes |
| `IN_PROGRESS` → `NEEDS_REVIEW` | system, when the execution is `AWAITING_RECONCILIATION` | an unreconciled execution exists (annex A §A.21; `specs/cut-ticket-execution`) |
| `IN_PROGRESS` → `READY` | system, when the execution is `ABANDONED` under annex A §A.21.1's pre-work predicate and the job's current revision is executable | the abandonment is recorded and no stock changed |
| `IN_PROGRESS` → `PLANNED` | system, when the execution is `ABANDONED` pre-work and the revision is not executable (`STALE`, or unplaced parts without an acknowledgement) | revision recalculated, or its unplaced parts acknowledged |
| `IN_PROGRESS` → `CANCELLED` | user, confirmed | `preWork` holds (annex A §A.21.1); the execution is `ABANDONED` first — `specs/cut-ticket-execution` owns that transition |
| `NEEDS_REVIEW` → `IN_PROGRESS` | user, resumes the ticket | execution not `RECONCILED` |
| `NEEDS_REVIEW` → `COMPLETED` | system after reconciliation commits; user for a close-out with recorded shortfall (ADD-010) | close-out needs a non-blank reason and leaves unresolved instances visible in History and the PDF |
| `NEEDS_REVIEW` → `PLANNED` | user replans and saves a new current revision | that revision exists |
| `DRAFT`, `PLANNED`, `READY` → `CANCELLED` | user, confirmed | — |
| `NEEDS_REVIEW` → `CANCELLED` | user, confirmed | no unreconciled physical work: every execution is `RECONCILED`, or `ABANDONED` under the pre-work predicate; otherwise refused naming reconciliation and the correction flow (annex A §A.21.3) |
| `COMPLETED`, `CANCELLED` → anything | — | **refused**: terminal; a follow-up is a new job |

**Refusals SHALL be explicit.** `DRAFT → READY`, `DRAFT → IN_PROGRESS`, `DRAFT → COMPLETED` and `PLANNED →
IN_PROGRESS` are refused because `READY` is the only executable state and requires a current revision,
which `DRAFT` has never held. A job SHALL hold at most one execution in a non-terminal state; `COMPLETED`
and `CANCELLED` jobs SHALL reject every part, spec and planning-input edit, leaving `archivedAt` as the
only permitted write. Archiving is **not** a status: it is orthogonal, changes no status, and a
`COMPLETED` job may be archived.

**Cancellation never skips reconciliation** (annex A §A.21.3, annex D §D37; `specs/cut-ticket-execution`
— `A revision that stops being current ends the execution without writing stock`). A job SHALL NOT move
to `CANCELLED` while any of its physical work is unreconciled: once a step is `COMPLETED`, a step is
`PROBLEM`, or any actual measurement is recorded, the only forward paths are reconciliation or
`specs/stock-ledger`'s correction flow, and the job stays `IN_PROGRESS` or `NEEDS_REVIEW` until one of
them finishes. The refusal SHALL be a blocking validation error with a named remedy — never a
confirmable dialog — stating the counted evidence (completed steps, problem steps, measured steps) and
the two legal paths, carrying annex A §A.21.3's `execution.abandon.blocked_physical_work` message so the
two doors cannot drift into two texts; and it SHALL NOT use wording that claims no stock changed. A
simple `ABANDONED` execution exists **only** before physical work (annex A §A.21.1), so a pre-work
abandonment still permits cancellation while a post-work ticket does not, and `NEEDS_REVIEW` is the
state of an unreconciled execution, never the residue of an abandoned one.

#### Scenario: No plan, no cutting

- **WHEN** a user tries to start a cut ticket on a `DRAFT` job
- **THEN** the attempt is refused naming the missing current plan, and no execution row is created

#### Scenario: A stale plan demotes instead of lying

- **WHEN** the parts of a `READY` job change so its revision becomes `STALE`
- **THEN** the job is `PLANNED`, the ticket cannot start, and the screen says the plan must be recalculated

#### Scenario: A ticket cancelled before the first cut releases everything

- **WHEN** the operator confirms `Cancel job` on an `IN_PROGRESS` job whose steps are all `NOT_STARTED` or `SKIPPED` and none is measured
- **THEN** the execution is `ABANDONED` under annex A §A.21's pre-work predicate, its reservations are `RELEASED` with no movement, and the job is `CANCELLED` with the abandonment recorded in History

#### Scenario: A ticket with a cut on it cannot be cancelled away

- **WHEN** `Cancel job` is attempted on an `IN_PROGRESS` job whose execution has one `COMPLETED` step, a `PROBLEM` step or a recorded actual measurement
- **THEN** the transition is refused naming the counted evidence and offering reconciliation or the correction flow, and the job stays `IN_PROGRESS` with its execution and reservations intact

### Requirement: Rename and duplicate without copying history (FR-JOB-001, FR-JOB-007)

Renaming SHALL change only `title`. Duplicating SHALL create a new `Job` and new `Part` rows with **new
ids**, SHALL never alias or re-point a source id, and SHALL copy no plan revision, execution or movement.
The copy SHALL carry the source's material-spec references by id (shared), its part fields including
`sortOrder`, `priority` and `note`, and SHALL start `DRAFT` with no plan; its title SHALL be the source
title plus a localised copy marker, editable in place. The source's planning assumptions (kerf, trims,
precision, objective) SHALL be offered on the copy's settings step — from the source's latest
`PlanRevision` if any, else `AppSettings` — and become durable with the copy's first revision, because
annex A §A.6 stores them there (DEC-job-03). Duplication is free; a saved template is Pro (§A.10).

#### Scenario: The copy is independent and history-free

- **WHEN** the user duplicates a `COMPLETED` job with a reconciled execution and then deletes a part in the copy
- **THEN** the copy is `DRAFT` with only the copied parts under new ids, no plan and no execution, while the source keeps its 6 parts, its execution and its movements

### Requirement: Archive preserves reading; delete is destructive and named (FR-JOB-001)

Archiving SHALL set `archivedAt`, remove the job from the default list and the free-tier count, and keep it,
its parts, revisions and status readable and exportable; un-archiving SHALL restore the previous status
unchanged. Deleting SHALL require a confirmation that **names the records destroyed** — parts, revisions,
draft and unreconciled executions — and SHALL offer archive as the stated alternative. Delete SHALL be
refused when the job is referenced by any `StockMovement` or holds a `RECONCILED` execution, because a
physical ledger entry may not be orphaned or rewritten (brief §8.4, §13.6); the refusal names cancel and
archive. Delete SHALL also be refused while any execution of the job carries physical-work evidence that
is unreconciled — a `COMPLETED` step, a `PROBLEM` step or a recorded actual measurement (annex A §A.21.1,
annex D §D37) — because those rows are the only record of what was cut; the refusal names reconciliation
and the correction flow. A permitted delete SHALL be one transaction, idempotent, leaving no orphan row.

#### Scenario: Archive reads, delete is refused

- **WHEN** a `COMPLETED` job whose completion created stock movements is archived, and delete is then attempted
- **THEN** the archived job still opens with every part and its unchanged status, and the delete is refused naming the movements and offering cancel and archive

#### Scenario: A cut job cannot be deleted out of its reconciliation

- **WHEN** delete is attempted on a job whose execution has a completed step and has not been reconciled
- **THEN** the delete is refused naming reconciliation and the correction flow, and the execution, its steps and its reservations still exist

### Requirement: Part model, stable identity and order (FR-JOB-004, FR-JOB-013)

A `Part` SHALL carry a stable id, `label`, `materialSpecId`, `requestedNm`, `quantity`, optional `priority`
and `note`, and `sortOrder` (annex A §A.6). Ids SHALL be local and never reused; duplicating a row SHALL
insert the copy after its source with a new id; paste and import SHALL append in file order; reordering
SHALL persist. `label` SHALL be required and stored as typed. `priority` is an optional integer `1…9` used
only for display sorting and SHALL NOT enter the optimizer's objective or tie-breakers, which annex A §A.7
fixes (DEC-job-04). Notes are text on the job and per part; **photo or file attachments SHALL NOT exist in
v1** (the P2 remainder of `FR-JOB-013`).

The fields this capability names SHALL be exactly annex A §A.6's `Job` and `Part` rows, and it SHALL
NOT add a stored field to either — a field it needs is added to annex A first. A `PlanBar` prediction SHALL
NOT be part of the workbook: a bar's `lengthNm`, trims, `kerfNm`, `remainderNm` and `partsJson` belong to
the revision under `specs/cut-planning` (annex A §A.6), no job screen, parts list or import SHALL edit or
write one, and a bar's actual result is an `ExecutionBarOutcome` owned by `specs/cut-ticket-execution`
(annex A §A.20). Editing a part is the only way a job changes what a plan is computed from, and it makes
the revision `STALE` rather than rewriting it.

#### Scenario: Notes are notes

- **WHEN** a part's note is edited and the row is reordered
- **THEN** the note persists with that part and no attachment control is offered

### Requirement: Part validation, limits and the duplicate-label warning (FR-JOB-005, FR-JOB-006)

Each row SHALL be validated per annex A §A.3's grammar: `requestedNm` inside `1/64 in…60 ft`, `quantity` an
integer `1…999`, `label` non-blank, `materialSpecId` resolvable. A violating row SHALL be reported at the
row with the failing value named and SHALL NOT be clamped, rounded or auto-corrected. Exceeding 500 rows or
2 000 instances SHALL refuse the whole commit and name the limit, never truncate. Two rows sharing a label
SHALL raise a **warning** listing both, SHALL NOT be merged, renamed or dropped, and SHALL NOT block
planning once seen; identical lengths are legal, independent parts. The list SHALL summarise all errors
before proceeding (brief §7.6).

#### Scenario: Identical lengths stay two parts; the limit refuses

- **WHEN** one length is entered twice as `Left rail` and `Right rail`, and a later paste would produce 640 rows
- **THEN** both rows exist with no merge offered, and the 640-row paste commits nothing and names the 500-row limit

### Requirement: Paste list — documented format, preview, all-or-nothing (FR-JOB-009)

Paste SHALL accept one part per line as `length quantity label`, separated by spaces or tabs, the label being
the line's remainder. The length SHALL be the **longest prefix that parses** under annex A §A.3, so
`37 3/8 4 rail` is 37⅜ in × 4 labelled `rail` (DEC-job-05). Blank lines SHALL be skipped; every other
unparsable line SHALL be an error row. The preview SHALL show one row per input line with parsed `Nm`,
quantity, label and error, keeping the raw text inspectable until accepted. Committing SHALL append in file
order in **one transaction and one undoable step**: an invalid row is corrected, explicitly excluded, or the
paste is cancelled — never a partial commit, never a silent drop. Paste is free.

#### Scenario: A mixed fraction pastes, and undo restores the list

- **WHEN** the user pastes `37 3/8 4 rail` and then undoes the commit
- **THEN** the preview showed `37 3/8 in` × 4 labelled `rail`, and afterwards the list is exactly what it was before the paste

### Requirement: CSV import — mapping, preview, explicit confirmation (FR-JOB-010)

A part-list CSV import SHALL support a chosen delimiter or detection among `,`, `;` and tab, RFC 4180
quoting with `""`, CRLF and LF, and a UTF-8 BOM; a non-UTF-8 file SHALL be refused with a readable message
rather than imported as mojibake. Header mapping SHALL be shown first: `length` and `quantity` required;
`label`, `material spec`, `priority`, `note` optional; unmapped columns listed as ignored, never dropped
invisibly. The preview SHALL show every row with its parsed value and error and SHALL write nothing until
the user confirms. Confirmation SHALL append to the open job's list in one transaction, SHALL NOT replace,
clear or reorder existing rows, SHALL NOT touch another job, and SHALL NOT be offered as a restore — a
full-notebook restore is `reports-and-backup`'s, labelled differently and unreachable from this sheet. CSV
import is Pro (§A.10): `pro-unlock` owns the decision, this sheet is the moment.

#### Scenario: Nothing changes before confirm, and nothing here restores

- **WHEN** the user maps columns, previews 20 rows and leaves without confirming
- **THEN** the part list is exactly as it was, and the sheet offers no control that restores or replaces the notebook

### Requirement: Job templates capture a pattern, not a history (FR-JOB-011)

A template SHALL be a named, user-owned pattern of parts, material-spec references and planning assumptions,
and SHALL NOT carry `customerRef`, plan revisions, executions or movements. Instantiating one SHALL create a
new `DRAFT` job with new ids and SHALL never re-point a copied part at the source job or template. Editing a
template SHALL NOT alter a job already made from it, and deleting a template SHALL leave instantiated jobs
untouched. Templates require Pro (annex A §A.10, "advanced templates").

#### Scenario: Instantiate twice

- **WHEN** a template is used for two jobs
- **THEN** both are independent `DRAFT` jobs sharing no id and no row

### Requirement: Search and filtering across the workbook (FR-JOB-012)

Search SHALL query the local store over `title`, `reference`, `customerRef` and the status label, case- and
diacritic-insensitively, treating whitespace-separated tokens as AND conditions where each token matches a
word prefix. Status SHALL be filterable across the closed set (§A.5) and archived jobs SHALL be reachable
only through an explicit filter. Default order is `updatedAt` descending with a stable id tie-break. Two
empty states SHALL be distinct: **no jobs at all** explains `Create job` (and may offer the sample, brief
§4.1); **no results** states the query, offers to clear filters and SHALL NOT imply the notebook is empty.
Neither SHALL show a fabricated count. Layout belongs to `workshop-experience`; the matching rules are
this spec's.

#### Scenario: No results is not an empty notebook

- **WHEN** a 12-job notebook returns nothing for `gate 118`, while another job matches only `gate`
- **THEN** the state names the query and offers to clear it, never saying there are no jobs, and the single-token job is not listed

### Requirement: Material specification is a compatibility identity (FR-MAT-001)

A `MaterialSpec` SHALL carry `displayName`, `family`, `profileType`, `profileDescription`, optional `grade`,
`size`, `wallThickness`, `finish`, and `archived` (annex A §A.6). Its **id is the compatibility key**: the
descriptive fields are labels, so renaming changes no reference, and two specs with identical descriptive
fields SHALL remain distinct and never be merged automatically. A `displayName` equal to a live spec's
SHALL warn and still be allowed. `family` and `profileType` are user-authored short strings with editable
presets, **not** closed enums, because annex A §A.5 defines the closed sets and neither appears there
(DEC-job-07). A per-spec unit is refused: unit display is `AppSettings.defaultUnit` over a canonical `Nm`
store (DEC-job-08). A part row SHALL reference a live spec; an archived one is selectable for a new row only
with archived specs explicitly shown.

#### Scenario: Identity survives rename, and lookalikes stay apart

- **WHEN** a spec used by 9 parts is renamed, and two other specs share every descriptive field
- **THEN** all 9 parts still resolve to the renamed spec, and the two lookalikes remain separate so no plan can substitute one for the other

### Requirement: Spec lifecycle, presets and archive (FR-MAT-002, FR-MAT-005, FR-MAT-008)

Specs SHALL be creatable, renameable, duplicable and archivable; **deleting a spec SHALL NOT be offered**
(DEC-job-09). Duplicating SHALL create a new id and copy the descriptive fields, copying `StockOption` rows
only on an explicit choice and never copying inventory. Presets SHALL be editable starting examples,
labelled as templates, SHALL never be presented as a supplier standard or certified section table, and every
value SHALL be editable and resettable. Archiving SHALL remove the spec from default pickers, SHALL keep
every existing part, plan, batch and piece resolving to it, SHALL display it as archived where referenced,
and SHALL NOT cascade to jobs or inventory; an archived spec is read-only apart from un-archiving.

#### Scenario: Archived spec still reads; presets are examples

- **WHEN** a spec with completed jobs behind it is archived, and a preset is opened
- **THEN** those jobs open with its name and an `archived` label, and every preset value is editable and labelled a starting example to check against real stock

### Requirement: Stock options are purchasable options, not stock on hand (FR-MAT-004)

`StockOption` SHALL record `materialSpecId`, `lengthNm`, optional `unitPriceCents`, optional
`bundleQuantity`, optional `supplierRef` and `active`, with several options per spec (annex A §A.6). It is a
**purchasable offer** — what a supplier sells and at what price — and SHALL NOT be counted, displayed or
summed as material the shop owns: on-hand quantity is `stock-ledger`'s (`FR-STK-001` cited, not redefined).
`lengthNm` SHALL respect §A.3's range, `unitPriceCents` be a non-negative integer, `bundleQuantity` an
integer `1…999`, and two active options MAY share a length while remaining distinct by id. Only `active`
options appear in the "stock to buy" group (brief §7.7). Price is stored **per unit**; a bundle total is its
exact cents multiple and a bundle-basis entry is accepted only when it divides exactly by `bundleQuantity`
(DEC-job-06). A stock option SHALL NOT place an order, contact a supplier or sync a price (brief §2.2).

A `StockOption` SHALL NOT be a reservation, consumption or execution source by any path, and it SHALL NOT
be counted as on-hand by a plan, a total or the validator (annex A §A.7, annex A §A.19, annex D §D2-a);
the execution refusal is `specs/cut-ticket-execution`'s `Execution starts only from a saved, current plan
revision`.

#### Scenario: The catalogue is not inventory, and inactive leaves the buy group

- **WHEN** a spec has one active 6 m option, the shop owns none, and the option is then deactivated
- **THEN** on-hand stays unchanged, the option appeared only under stock to buy, and after deactivation it is gone from that group while jobs referencing it stay readable

### Requirement: Optional provenance stays optional; location is a string (FR-MAT-006, FR-MAT-007)

Stock location SHALL be a single free-text string (trimmed, ≤ 64 characters, single line, DEC-job-10) with
**no** mandatory warehouse, zone, bin or hierarchy entity. Supplier, lot/heat number, cost basis and purchase
date SHALL be optional everywhere — `StockOption.supplierRef` here, `InventoryBatch`'s supplier/lot/cost/
received fields in `stock-ledger` (cited, not restated) — and a part list SHALL be created and planned with
none of them present. Missing cost SHALL read `no cost recorded`, never as zero; hiding costs SHALL hide
display and never delete a value. **Location's own requiredness differs by record, and the difference is the
whole of `FR-STK-003`:** it is **optional on an `InventoryBatch`**, because the bars of one batch may sit in
more than one place, and **required and non-blank on a `StockPiece`**, because the brief lists location among
an offcut's required fields and a piece is a thing someone must be able to walk to (`stock-ledger` owns that
rule and its write preconditions; annex A §A.6). Requiring a plain string is not requiring a hierarchy.

#### Scenario: A batch may carry no location; a piece may not

- **WHEN** a batch of standard bars is received with no location recorded
- **THEN** it saves, and no location is required to create or plan a job
- **AND** an individually tracked piece — an offcut or a singled-out bar — SHALL NOT be saved with a blank location, because `FR-STK-003` lists it among a piece's required fields

### Requirement: The free limit blocks a new job, never existing data (FR-JOB-001)

The free tier SHALL allow at most the plan's active-job count (annex A §A.10, `OD-003`: 3) and SHALL refuse
creating, duplicating or instantiating beyond it with a message stating the limit from the entitlement policy
(parameterised, never hardcoded), offering to archive an existing job and offering the Pro unlock. The count
SHALL include every job with `archivedAt = null` whatever its status and SHALL exclude archived jobs, which
stay readable and exportable (DEC-job-05). The limit SHALL NOT block opening, editing, planning, exporting or
correcting an existing job, SHALL NOT hide a row, and SHALL NOT apply when entitlement is `UNKNOWN_OFFLINE`
to data already on the device (brief `FR-BILL-005`).

**The Home demo job is not a job** (annex A §A.9; the surface and its `Sample` labelling are
`specs/workshop-experience`'s `First launch opens on a useful shop, not a wizard`, and its `DEC-ux-02` —
the sample is a demo record set outside the notebook). The demo SHALL be labelled as demo everywhere it
appears, SHALL NOT be counted against this limit or in any History count, and SHALL NOT exist as a `Job`
row in the notebook: it is copied into a real job only on an explicit user action, and that copy is an
ordinary `DRAFT` job with new ids that the free-limit check precedes like any other creation. Nothing
SHALL promote the demo, count it, or list it as a record the shop owns.

#### Scenario: Fourth job refused, archive frees a slot

- **WHEN** a free user with 3 jobs taps `Create job`, then archives one and taps it again
- **THEN** the first attempt creates nothing and names the limit and its alternatives, and the second succeeds while the archived job stays readable and exportable

#### Scenario: The demo is never a slot and never a record

- **WHEN** a free user with two saved jobs views the Home demo job and then taps `Copy sample to my jobs`
- **THEN** a `DRAFT` job with new ids is created and the saved-job count reads three — the copy and the two real jobs, never the demo — while every sample surface still reads `Sample` and History lists no sample row

### Requirement: Workbook strings, units and money are the factory's (FR-JOB-004, FR-MAT-004)

Every user-visible string SHALL be a resource in both shipped locales (`en-US` default, `ru-RU`; annex A
§A.1) — validation messages, status labels, warnings, empty states, buttons — with no prose hardcoded in
Kotlin or Compose, and a missing translation SHALL fail the build rather than ship as English. Lengths SHALL
be stored, compared and summed only as `Nm`; prices, costs and totals only as integer cents; no
`Float`/`Double` SHALL be authoritative. A displayed dimension SHALL state its unit, and changing the project
unit SHALL convert the stored value, never the physical dimension.

#### Scenario: Display precision never edits the value

- **WHEN** a stored length is shown at a precision it cannot represent exactly
- **THEN** the exact value is shown with a `not exact at <precision>` marker and the stored `Nm` is unchanged

## Error states

Owned here, appearing where the failure happens (brief §10.3), naming the field or row, offering a remedy,
and never showing a raw exception. Every key exists in both locales.

| Failure | Where | Rule and remedy | Key |
|---|---|---|---|
| Length unparsable, zero, or out of range | part row, paste/CSV preview | keep the raw text, name the range, offer parse examples | `job_error_length_invalid` |
| Quantity missing or outside `1…999` | row, previews | keep the row, state the range, never substitute `1` | `job_error_quantity_range` |
| Row or instance limit exceeded | add row, paste, CSV | refuse the commit, name 500 rows / 2 000 instances | `job_error_part_limit` |
| Duplicate labels | parts list | warning listing both rows; continuing is allowed | `job_warn_duplicate_labels` |
| Duplicate import rows | preview | flag them; keep both or exclude one explicitly | `job_error_import_duplicate` |
| Invalid or missing CSV columns | CSV mapping | name the missing required column, keep the preview open | `job_error_csv_columns` |
| CSV not UTF-8 or malformed quoting | CSV import | refuse before parsing; suggest a UTF-8 export | `job_error_csv_encoding` |
| Material spec mismatch or unresolvable reference | row, preview | mark the row and require a chosen spec; never default silently | `job_error_spec_unresolved` |
| Archived spec chosen for a new row | spec picker | say it is archived and offer to show archived specs | `job_warn_spec_archived` |
| Illegal status transition | lifecycle action | state current state, requested state, missing precondition | `job_error_transition_refused` |
| Cancellation after physical work | cancel action on an `IN_PROGRESS` or `NEEDS_REVIEW` job | name the counted evidence and the two legal paths, reconciliation or the correction flow; release nothing, claim nothing, and reuse annex A §A.21.3's message rather than a second wording | `execution.abandon.blocked_physical_work` |
| Write to a terminal job | parts/settings | refuse; name duplicate/template as the continuation | `job_error_terminal_readonly` |
| Delete blocked by the ledger | delete sheet | name the movements; offer cancel and archive | `job_error_delete_has_ledger` |
| Free job limit reached | create/duplicate/template | name the limit; offer archive and Pro; existing data untouched | `job_limit_free_reached` |
| Pro-only import or template | CSV sheet, template sheet | name what Pro adds, offer purchase/restore, no dead control | `job_gate_pro_feature` |
| Save failed | save indicator | `Could not save` in place, keep the text, allow retry | `job_error_save_failed` |

The shape is the same everywhere: the failure is scoped to the field, row or action that caused it, the rest
of the notebook keeps working, and no failure path deletes or rewrites a stored record.

## Decisions taken in this spec

- **DEC-job-01 — demotion is this spec's, staleness detection is not.** `READY → PLANNED` consumes
  `cut-planning`'s `PlanState`; without it a `READY` job would advertise an unexecutable plan.
- **DEC-job-02 — unplaced parts are acknowledged inside the revision.** §A.6 adds no acknowledgement field,
  so it is written into that revision's `totalsJson` and lapses with it; asking before `READY` stops unplaced
  parts hiding behind a green status (brief §13.6).
- **DEC-job-03 — a duplicate inherits assumptions, not a plan.** §A.6 keeps kerf/trim/precision/objective on
  `PlanRevision`, so inherited values are offered at the settings step and become durable with the copy's
  first revision; parts are durable immediately.
- **DEC-job-04 — `priority` is `1…9`, display-and-sort only.** Solver weight would change §A.7's fixed
  tie-breakers; free text would duplicate `note`.
- **DEC-job-05 — paste parses the longest valid length prefix.** §A.3 admits `37 3/8` as a length, so fixed
  columns would misread mixed fractions; one rule covers `37-3/8`, `37 3/8` and `3/8`.
- **DEC-job-06 — one stored price, per unit.** §A.6 names only `unitPriceCents`, so a bundle total is its
  exact cents multiple; an entry that does not divide exactly is refused rather than rounded, because §A.3
  forbids floating-point money and silent rounding.
- **DEC-job-07 — `family` and `profileType` are not enums.** §A.5 is the closed-set list and carries
  neither; closing them here would refuse a real shop's material. Presets carry the common vocabulary.
- **DEC-job-08 — a spec has no unit column.** `FR-MAT-001`'s "unit system" is met by canonical `Nm` plus the
  one declared display unit; a per-spec unit would convert a physical value on the way into a plan, which
  brief §0.5 #3 forbids.
- **DEC-job-09 — specs are archived, never deleted.** Deletion would orphan parts, plans and movements;
  `FR-MAT-002` asks for archive, and brief §10.4 prefers archive where history matters.
- **DEC-job-10 — string limits, declared once.** `title` 200, `reference` 40, `customerRef` 80, `label` 120,
  `note` 2 000, `displayName` 120, `supplierRef` 80, `location` 64 (trimmed, single line). The brief sets
  none; stating them keeps validation and the import mapper from disagreeing.
- **DEC-job-11 — delete exists only where nothing physical depends on it.** `FR-JOB-001` requires delete;
  brief §8.4 and §13.6 forbid rewriting stock records, so a ledger-backed job can only be cancelled and
  archived.
- **DEC-job-12 — CSV and templates are Pro, paste and duplicate are free.** Taken from §A.10's table; the
  entitlement decision stays `pro-unlock`'s, only the moment and wording are here.
- **DEC-job-13 — archived jobs leave the free count.** Otherwise the limit would either lock data the user
  made (§A.10 forbids it) or make `Cancel` a rotation trick; archive is the one explicit, reversible exit.

## Honest limits

- **The lifecycle is a state machine on paper until a build enforces it.** The transition table, its
  guards and the abandonment rule are obligations for code that does not exist; no program in this
  repository refuses a transition today, and none of the scenarios here has been executed.
- **No build exists.** This capability has no Kotlin, no Room schema and no device run behind it; every
  scenario in this spec is a requirement a future build must satisfy, not an observation.
- **A part list is a claim about a drawing, not a drawing.** This spec proves every row parses, sits in range
  and references a live spec; that it matches the customer's requirement stays the operator's check (§10.1).
- **Compatibility is only as good as the user's labelling.** Two specs a shop names identically are two
  materials here, and nothing detects a wrong description; safety rests on identity being an id, not a string
  (brief §6.4).
- **Parsing is greedy and refuses rather than guesses.** A string a human reads correctly, such as `40 x
  rail`, becomes an error row — safer than a silent interpretation, and it costs a correction.
- **Duplicate detection is label equality after trimming and case folding.** It cannot tell that `Rail L` and
  `Left rail` mean one physical part, and it deliberately never merges rows.
- **Search is prefix matching over stored fields.** No stemming, no typo tolerance, no search across part
  labels or notes; a misspelt stored title is not found by a correctly spelt query.
- **The free limit is counted on this device.** With no account and no server there is no way to know about a
  second device, so the count is local and honest rather than enforceable.
- **Inherited assumptions can be re-presented.** If the process dies between duplicating a job and its first
  plan, the copy shows `AppSettings` values instead of the source revision's; parts and specs are unaffected.
- **A restored backup may reference a spec this build no longer holds.** Such a row shows as an unknown
  specification and cannot be planned; validating a restore is `reports-and-backup`'s job.
- **Nothing here proves a template is a good pattern.** It stores what the user chose; whether it suits the
  next customer is their judgement.
- **The DEC-job-10 string limits are this spec's invention.** Deliberately generous, but a real label over 120
  characters is refused, and that refusal is a product decision, not a measured finding.
