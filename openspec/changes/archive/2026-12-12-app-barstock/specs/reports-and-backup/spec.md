# Reports, labels and notebook backup

## Purpose

Put the shop's work on paper and the notebook in the owner's hand: a black-on-white cutting report and cut ticket rendered from a **saved plan revision** (the planned column) and its persisted `ExecutionBarOutcome` rows (the actual column), a US Letter offcut label sheet whose QR is an opaque identifier, documented CSV, and a versioned JSON notebook that restores atomically or not at all with the operating system's own backup channels explicitly closed — offline, through Android's own pickers, with no account and no storage permission.

**This spec owns** brief §4.7 (backup and restore), §7.11 (reports and PDFs), §5.6 `FR-EXP-001…009` in full, the export and restore rows of §10.3, the two export bullets of §10.4, the report and backup rows of §11.1 and §11.3, and the report-facing half of §0.5 #2/#3/#8 and §13.6.

**Not owned here, cited never restated:** optimizer arithmetic, totals and staleness (`specs/cut-planning`); movements, pieces, scan identity and remainder confirmation (`specs/stock-ledger`); ticket numbering, step statuses and actual values (`specs/cut-ticket-execution`); the Settings surface, navigation and global copy placement (`specs/workshop-experience`); the entitlement state (`specs/pro-unlock`); the live database's schema and migrations (`design.md`).

## Normative decisions

| Source | Binding on this spec | Not restated here |
| --- | --- | --- |
| annex A §A.0 | no brief P0, P1-in-v1 or invariant is weakened | the precedence list |
| annex A §A.3 | every length integer `Nm`, every amount integer cents; display at `PlanRevision.precision` through the one formatter | parsing grammar, supported range |
| annex A §A.4 | kerf and trim are **read** from the revision's bars; the report derives none | the balance cases |
| annex A §A.5 | `SolverStatus`, `PlanState`, `RemainderDisposition`, `StockPieceStatus`, `MovementType` used verbatim | the closed sets themselves |
| annex A §A.6 | `PlanRevision`, `PlanBar`, `CutStepExecution`, `StockPiece`, `StockMovement`, `AppSettings` field names | the field tables |
| annex A §A.7 | solver label printed verbatim, `engineVersion` printed, "optimal" only on `PROVEN_OPTIMAL` | strategy and proof rule |
| annex A §A.9 | Settings owns the surface; this spec defines the stored value and the trigger | screen layout |
| annex A §A.10 | Free gets the plan document with a footer; full report, CSV sets, labels and backup are Pro | price, paywall placement |
| annex A §A.12 | SAF and share only; no storage permission; nothing uploaded | the permission list |
| annex A §A.14 | **ADD-003** material summary, **ADD-008** backup health | the other additions |
| annex A §A.20 | actual per-bar results are persisted `ExecutionBarOutcome` rows and the ledger, never a rewritten `PlanBar`; the seven legal outcome tuples are re-checked on restore | the entity fields and the tuple table |
| annex A §A.22 | backup isolation: `allowBackup="false"`, `dataExtractionRules` on both channels, legacy `fullBackupContent`, merged-manifest reading | the manifest attributes and the XML rule files |
| brief §4.6 | label text list, QR payload, "identifier, not a record" | the scan flow |

Three rules are stated once and apply to everything below. **One projection:** every export is built from one immutable `ReportModel` assembled from persisted rows — no export calls the optimizer, the validator or a second formatter. **One warning source:** the warnings on paper are the warnings the plan screen shows for the same revision, produced by one domain function, because brief §10.1 forbids a PDF that omits a warning the app displayed. **Localisation:** every string below is a resource with `en-US` (default) and `ru-RU` (annex A §A.1, `DEV-002`); a dimension is a formatted value plus a unit resource, never concatenated prose; the embedded report font SHALL cover Latin **and** Cyrillic with tabular figures.

## ADDED Requirements

### Requirement: An export is a read-only projection of one saved plan revision (FR-EXP-001, FR-EXP-004)

Every plan-derived document SHALL name exactly one `PlanRevision` and SHALL render only from persisted data — the revision's fields, its `PlanBar` rows, its `CutStepExecution` rows when an execution exists, and its `snapshotJson`/`totalsJson`. Rendering SHALL NOT re-run the optimizer, re-derive a kerf or trim, re-classify a remainder or round independently: lengths are formatted by the one display formatter at `PlanRevision.precision` (annex A §A.3) and every dimension prints with its unit (brief §0.5 #3, §7.11).

Per-bar values come from the bars and totals from `totalsJson`; a disagreement SHALL refuse the export as an integrity failure naming the field and both values, never be resolved by choosing one (DEC-report-04). A `STALE` or `SUPERSEDED` revision stays exportable **as history** and carries the out-of-date banner from the warning set; a revision that no longer exists is a refusal, not an empty report. Export writes no stock movement, no plan state, no job field (brief §0.5 #4), and a failed, repeated or cancelled export changes nothing (brief §10.4).

The **actual** side of any export SHALL be derived only from persisted `ExecutionBarOutcome` rows for that execution, joined to the ledger movements they name (`consumptionMovementId`, and the `OFFCUT_CREATED` movement behind `offcutPieceId`) and to the revision's `PlanBar` rows for the planned side (annex A §A.20.1). It SHALL NOT be read from a mutable UI summary, a view-model cache, a session tally or any value the renderer recomputes, and no reporting path SHALL write `PlanBar` (annex A §A.20.2, annex D §D26). A job with **no** reconciled execution SHALL print planned values only, under a heading that says planned, and SHALL NOT render an empty actual column, a placeholder zero or a predicted value labelled actual.

#### Scenario: Live data cannot change a printed number

- **WHEN** a report is exported for revision 4 after parts and stock were edited
- **THEN** it shows revision 4's lengths, counts and bar assignments, with the out-of-date banner, and the plan is still executable

#### Scenario: Actuals come from the outcomes, not from the screen

- **WHEN** a report is exported for a reconciled execution while the reconciliation screen still holds an unsaved edited summary
- **THEN** every actual value equals the persisted `ExecutionBarOutcome` and ledger rows, the unsaved summary appears nowhere in the document, and no `PlanBar` row changed

#### Scenario: No reconciliation means no actual column

- **WHEN** a report is exported for a job whose execution has not been reconciled
- **THEN** the document prints planned values only under a planned heading, with no actual column, no zero-filled actuals and no predicted value presented as measured

#### Scenario: Numbers are copied, not recomputed

- **WHEN** the renderer runs with the optimizer and validator stubbed to throw
- **THEN** the report still renders, proving neither was called

### Requirement: Cutting report — content and fixed order (FR-EXP-001, brief §7.11)

The report SHALL contain the following in this order, paginating rather than truncating, and SHALL NOT drop an item because a page is full:

1. **Header** — localised title; optional shop name/logo (Pro, bounded below); job title, `reference`, `customerRef` when set. The Pro brand block SHALL be ≤ 14 mm, page 1 only, and SHALL shrink or drop before it displaces a dimension, a warning or a summary line (DEC-report-05).
2. **Generated timestamp** — local date and time with the device's UTC offset, from the moment of generation; the revision's own `createdAt` is shown separately in item 4.
3. **Units** — one prominent line stating unit system and display precision (`All dimensions in inches, shown to 1/16 in`), in addition to the unit beside every dimension.
4. **Revision identity** — revision number and `createdAt`, `engineVersion`, the `SolverStatus` label verbatim (`Feasible plan` / `Best plan found` / `Proven optimal for these inputs`), `Objective`, and the material-use-plan note when `costComparability` is not comparable (annex A §A.7).
5. **Assumptions** — `kerfNm` per cut, `trimStartNm`, `trimEndNm`, `minReusableNm`; zero kerf printed as `Kerf: 0` with the brief §7.12 sentence, never omitted (annex A §A.4).
6. **Requested / placed / unplaced** — instance counts from `totalsJson`, summing exactly.
7. **Warnings and unplaced parts** — before any bar detail (see the dedicated requirement).
8. **Stock** — existing stock to be consumed (batch or piece, display code, location) and stock to buy (`StockOption`) as two visibly separate groups.
9. **Losses and leftovers, each on its own line and never summed** — kerf loss, trim loss, predicted-remainder count and length (marked *predicted*, never stock), each reconciled remainder outcome counted once by its outcome (kept as stock / not kept — scrap / awaiting confirmation), and unplaced parts (brief §3, §7.8; annex A §A.20.6). No figure here is a second decrement of material already reported as consumed.
10. **One section per plan bar**, in plan order with the ticket's bar numbering: material specification (display name plus family/profile), source identity or "to buy", `lengthNm`, trim and kerf, the admitting compatibility rule, the ordered cut table (cut number, part label, target length, status when an execution exists), the predicted remainder, and the reconciled outcome when one exists (annex A §A.20.6).
11. **Planned vs actual**, when an execution exists and any value differs (dedicated requirement).
12. **Closing** — the material-used estimate when costs are recorded (ADD-003, labelled an estimate, no savings claim), the non-certification note, the revision identity repeated, `Page x of y`.

A per-part line SHALL show requested, placed and unplaced quantities, and for an unplaced part exactly one localised `UnplacedReason` (owned by `specs/cut-planning`) — never a bare count (brief §0.5 #2, §13.6).

#### Scenario: A short job prints its whole truth

- **WHEN** a plan places 8 of 10 instances and leaves 2 unplaced for `EXCEEDS_ALL_STOCK_LENGTHS`
- **THEN** the header reads 10 / 8 / 2, the unplaced table names the part with that reason and its length, and kerf, trim, the predicted remainder and the reconciled remainder outcome each stay on their own line — the scrap outcome appears once, with no scrap quantity beside it

#### Scenario: An empty figure is printed as zero

- **WHEN** a plan has kerf 0 and no unplaced parts
- **THEN** the report prints `Kerf: 0` with the assumption sentence and an explicit `0` unplaced line, not a missing row

### Requirement: Report page format — US Letter, monochrome, greyscale-legible (brief §7.11, §11.3)

The page SHALL be **US Letter, 612 × 792 pt (8.5 × 11 in)**, portrait, with 0.75 in margins on all sides; content SHALL NOT bleed to an edge. Ink SHALL be black text and rules on white — no colour, no gradient, no full-bleed fill, no image background — so the file prints legibly on a monochrome laser printer and reads correctly in greyscale (brief §7.11, §11.3). Tonal emphasis is flat grey no darker than 15 %, and grey SHALL never be the only way a row is distinguished.

Type: body ≥ 9 pt, a critical dimension ≥ 10 pt and larger than its surrounding metadata, headings ≥ 13 pt, nothing below 8 pt, tabular figures for numbers, contrast ≥ 4.5:1. A long part label SHALL wrap and grow its row — never truncate with an ellipsis, overlap a dimension or shrink a column below 8 pt. Continuing tables repeat their header row, a bar heading is never orphaned from its first step, no table leaves a single row alone on a page, and every page is numbered.

An optional segmented bar diagram SHALL never be the only place a number appears, and a segment too narrow for its label at 8 pt SHALL be left unlabeled rather than shrunk or overlapped. The Pro brand block (shop name, logo) SHALL occupy at most **14 mm** of page 1's header, appear on page 1 only, and be reduced to the shop name as text when it would push any item of the fixed order to a later page, when the logo cannot be decoded, or when it would exceed the block — a logo is decoration, a dimension is the document (brief §7.11).

Every page of the report and of the cut ticket SHALL carry the non-certification note in its footer at ≥ 7.5 pt, unabbreviated, never displaced by the brand block or the Free line: `report_note_non_certification` — **en-US:** “Planning record. Verify physical stock, dimensions, kerf and machine setup before cutting.” — **ru-RU:** «Запись планирования. Перед резкой проверьте фактический материал, размеры, ширину пропила и настройку станка.» A render whose footer lacks it SHALL fail its self-check and SHALL NOT be offered for sharing (brief §7.11, §10.1).

#### Scenario: Greyscale at 100 %

- **WHEN** the exported PDF is printed in greyscale and read
- **THEN** every number, status and warning is distinguishable by text, weight or rule, with no meaning carried by hue

#### Scenario: A large logo cannot eat a dimension

- **WHEN** a 40 mm logo is set and a 120-character part label is present
- **THEN** the block is reduced or dropped, page 1 still carries the summary and first bar, and no dimension is broken mid-value

#### Scenario: A missing note blocks the share

- **WHEN** the rendered bytes fail the footer self-check
- **THEN** the file is discarded, the export reports failure, and no share sheet opens

### Requirement: Warnings and unplaced parts precede every bar; nothing hides below the fold (FR-EXP-001, brief §0.5 #2, §10.1)

The warning block SHALL appear on page 1 immediately after the summary counts and **before** the first bar, and SHALL be repeated in the closing block. It SHALL list, when true: plan out of date or superseded; unplaced parts; zero kerf; any dimension not exactly representable at the chosen precision (`not exact at 1/16"`); remainders awaiting confirmation; cost comparison unavailable; a recorded shortfall with its reason; and every warning the plan screen shows for the same revision. The set SHALL come from the one shared warning function and SHALL NOT be assembled by the renderer.

Unplaced parts SHALL NEVER be collapsed to a count, moved to an appendix, pushed behind later pages, or omitted because the plan is `INFEASIBLE` — an infeasible plan still prints its bars and its unplaced list (brief §13.6).

#### Scenario: Warning set equals the screen

- **WHEN** the plan screen shows three warnings for revision 4
- **THEN** the report shows at least those three, in the same wording, on page 1 and again at the end

#### Scenario: Unplaced cannot be demoted

- **WHEN** the only unplaced part belongs to a bar with a long section
- **THEN** it still appears in the page-1 block and in the closing block, with its reason

### Requirement: Planned and actual are two columns, never one number (FR-EXP-001, FR-CUT-005, brief §7.11)

When an execution exists the report SHALL render actual values beside planned values and SHALL NEVER overwrite, recompute or replace a planned value. The actual side SHALL come from the persisted `ExecutionBarOutcome` rows of that reconciled execution and the ledger movements they name — the single full-source `CONSUMPTION` and any `OFFCUT_CREATED` — never from a mutable UI summary and never by restating the plan (annex A §A.20.1–A.20.2, annex D §D26). Per differing step it SHALL print planned length, actual length, the signed difference, the `CutStepStatus` label and the step's `issueNote`; a resolved step with no actual prints the planned value and states that no measurement was recorded; unresolved steps appear as unresolved; a shortfall close prints its reason and `n of m produced`.

Per bar the report SHALL show the **predicted** remainder from `PlanBar.remainderNm` and, when reconciliation happened, the **actual** outcome from its single `ExecutionBarOutcome`, as two labelled rows, never merged, because a remainder is not stock until confirmed (brief §13.6, annex A §A.20.2). The outcome row SHALL print as exactly one of four outcomes, using the vocabulary of annex A §A.20.6: **remainder kept as stock** (with the created piece's display code and measured length), **remainder not kept — scrap** (no piece and no quantity), **awaiting confirmation** (a recorded deferral, never stock and never a variance claim), or **no remainder**.

The report SHALL NOT print a scrap quantity for a remainder of a consumed bar as an inventory movement, a negative stock line, a second loss row beside the remainder, or an entry in a scrap total; such a remainder is reported **once**, as the outcome above (annex A §A.8, §A.20.6; annex D §D27, §D33). `MovementType.SCRAP` SHALL appear in a report only for material that already existed in inventory and was discarded from the rack, and a remainder of an already-consumed source bar SHALL never produce one. Where the brief's phrase "scrap movement" is quoted, this resolution SHALL be printed in the same passage, as annex A §A.24.4 states it: a remainder of an already-consumed source bar is an **outcome, not a movement**, and `MovementType.SCRAP` applies only to material that already exists in inventory.

#### Scenario: A short cut is visible on paper

- **WHEN** a planned 1200 mm part measured 1197 mm and is `COMPLETED`
- **THEN** the report shows 1200 mm planned, 1197 mm actual, −3 mm, with the planned value unchanged

#### Scenario: Predicted remnant is not printed as stock

- **WHEN** a bar's predicted remainder is 40 in and no piece was created
- **THEN** the report shows 40 in as predicted and states the remnant was not confirmed into inventory

#### Scenario: A scrapped remainder is one outcome, not a second movement

- **WHEN** a 240 in bar is consumed and its 40 in remainder is recorded as not kept — scrap
- **THEN** the report shows one 240 in consumption, one "remainder not kept — scrap" outcome with no quantity, and no scrap movement, negative stock line, scrap total or second loss row for that remainder

### Requirement: The printable cut ticket is the ticket's own numbering (FR-CUT-009, FR-EXP-004)

The app SHALL render a printable step-sequence document from the same `PlanRevision` the ticket uses, without starting an execution and without a Pro entitlement, numbering steps from the single derivation owned by `specs/cut-ticket-execution` — never its own counter. It SHALL carry the bar identity, the bar's kerf and trim, one line per step with part label and target length, the `n of m cuts` reading, the unplaced list, the warning block, and a blank `Done / Skipped / Problem` mark column for the hand that cuts (brief §15: a PDF ticket is how work passes to another person on one device). It SHALL NOT print a status as if recorded and SHALL accept no input — it is paper.

#### Scenario: Sheet and screen agree

- **WHEN** the printed sequence and shop mode are compared for one revision
- **THEN** every cut has the same number, label and length, and the count reading is identical

#### Scenario: Printing starts nothing

- **WHEN** the sequence is printed for a revision with no execution
- **THEN** no `CutExecution` exists afterwards and the job status is unchanged

### Requirement: Offcut QR labels — sheet layout, fallback text, opaque payload (FR-EXP-006, FR-EXP-007, brief §4.6)

Label output SHALL be a **US Letter** PDF in two layouts: a **sheet of ten** (2 × 5 cells of 3.4 × 1.75 in with 0.1 in gutters and 0.75 in side margins) and a **single label** (3.5 × 2 in, top-left of the same page). Cells SHALL be separated by 0.5 pt cut guides, the page SHALL state `Print at 100% — do not fit to page`, and a printed **1 in calibration bar** SHALL appear once per sheet so scale can be checked with a rule.

Each label SHALL carry, human-readable and never optional: the material specification's short name and profile; the length with its unit at the piece's stored `Nm`; the piece's display code (first 8 hex characters of `id`, uppercase, per `specs/stock-ledger`); and, when set, its `location` and `createdAt` date. The QR SHALL encode **exactly** `barstock:<uuid>?v=1` — the `qrToken` and nothing else — at ≥ 20 mm square with a ≥ 4-module quiet zone, error correction M, black on white, no logo overlay and no inverted colours. Payload and printed text SHALL contain no job reference, customer, job title, price or note (brief §4.6 #2).

Selection SHALL offer `AVAILABLE` and `RESERVED` pieces individually or filtered by material specification and location, with a `copies` count of `1…10` because one piece may need two labels. Reprint is always allowed, including from a `CONSUMED` or `SCRAPPED` piece's detail, because identity never expires. Output SHALL paginate rather than shrink, and a selection above 500 labels SHALL be refused with the limit named rather than partly printed.

The PDF SHALL be the v1 label output, and the app SHALL NOT claim in UI, help or listing that a thermal, Bluetooth or any specific printer is supported, nor ship a driver, a Bluetooth permission or a direct-print path (brief §2.2). The label, the sheet and the app SHALL state that the QR is a **local identifier** — without this notebook or a backup it resolves to nothing, on this device or another, and the printed text is the only fallback (brief §4.6 #7).

#### Scenario: Ten labels, one page

- **WHEN** ten pieces are selected in the sheet layout
- **THEN** one page carries ten labels, each with readable text, its own QR and no overlapping ink

#### Scenario: The label says nothing about the customer

- **WHEN** a label for a piece created by a named customer's job is decoded and read
- **THEN** neither the payload nor the printed text names the job or the customer

#### Scenario: No printer is promised

- **WHEN** label surfaces and help copy are searched for a compatibility claim
- **THEN** none exists, and the only stated output is a PDF

### Requirement: CSV export — two documented sets, integer Nm and integer cents (FR-EXP-003, brief §4.7.5)

The app SHALL export two documented CSV sets, UTF-8, comma-delimited, RFC 4180 quoting, header row first: **(a) job parts** — one row per `Part` of the selected job or jobs, with job identity, part identity, material specification, requested quantity, placed and unplaced instances and the plan revision named; and **(b) inventory and movements** — one file of batches and pieces and one file of `StockMovement` rows, because a stock record and a movement are different shapes (DEC-report-08). Both are `CSV_TRANSFER` (annex A §A.10): the **moment** of that gate is owned here, at the export action, and a `FREE` entitlement reaches the Pro explanation there and produces no file — the free export of the same job is the PDF with its footer line and the text share, which this spec requires above and never gates.

Every length SHALL appear as an integer `Nm` column **and** a display string, every amount as an integer cents column, and every row SHALL carry `unit_system`. The required columns are fixed; any additional column SHALL be documented in the in-app reference before it is emitted:

| File | Required columns |
| --- | --- |
| parts | `unit_system, job_id, job_reference, job_title, job_status, part_id, part_label, material_spec_id, material_spec_name, requested_length_nm, requested_length_display, quantity, placed_instances, unplaced_instances, plan_revision_id` |
| stock | `unit_system, record_kind, record_id, material_spec_id, material_spec_name, length_nm, length_display, quantity_on_hand, status, location, cost_cents, created_at_utc` |
| movements | `unit_system, movement_id, movement_type, material_spec_id, batch_id, piece_id, delta_quantity, delta_length_nm, job_id, execution_id, plan_revision_id, reason, created_at_utc` |

Column names carry their unit because a brief §4.7.5 file must document its columns and units and the same file is what a spreadsheet user re-imports; a `#` preamble was rejected for exactly that reason (DEC-report-08). An unknown value — an unpriced stock record — SHALL be an **empty field, never `0`**, and the reference SHALL say so (annex A §A.3). The app SHALL show the column reference for the file being exported before the share, keep it reachable from Help, and state in the export sheet and afterwards that **CSV is not a backup**: it carries a table, not relationships, movements or plan history (brief §4.7.5). Calling a CSV a backup anywhere is a defect, and no CSV set SHALL be offered, described or accepted as a restore source (annex A §A.10, §A.22).

A CSV of inventory SHALL be **derived from the ledger** — the persisted `StockMovement` rows and the batches and pieces they explain — and SHALL NOT read a cached `quantityOnHand`, a UI total or any separately maintained stock figure; when a stored quantity and its movements disagree, the export SHALL refuse as an integrity failure naming the record and both values rather than print either alone (annex A §A.6, §A.8). The columns below are unchanged by this revision; adding one remains subject to the documentation rule above.

#### Scenario: A column name states its unit

- **WHEN** the parts CSV is opened in a spreadsheet
- **THEN** each header names its unit or identity, and lengths are integers in nm beside a display string

#### Scenario: Unknown cost is empty

- **WHEN** a batch with no recorded cost is exported
- **THEN** its cost field is empty and the reference states that empty means unknown, not zero

#### Scenario: The inventory CSV is the ledger, not a second truth

- **WHEN** a batch's stored quantity no longer matches the rows derived from its movements
- **THEN** the export is refused naming the batch and both values, and no CSV states a stock figure the ledger cannot reproduce

### Requirement: JSON notebook backup — manifest, contents, exclusions (FR-EXP-002, brief §4.7.1, §8.6)

The backup SHALL be one UTF-8 JSON document whose top level carries the manifest and one `data` object:

```json
{
  "formatName": "barstock-notebook",
  "schemaVersion": 1,
  "appVersion": "1.0.0 (1)",
  "exportedAt": "2026-10-23T20:14:05.123Z",
  "unitsPolicy": { "length": "nm", "money": "minorUnits" },
  "entityCounts": { "jobs": 3, "parts": 41, "stockMovements": 128, "executionBarOutcomes": 12, "stockReservations": 4 },
  "checksum": { "algorithm": "sha256", "value": "<64 lowercase hex>" },
  "data": { "materialSpecs": [], "jobs": [], "executionBarOutcomes": [], "stockReservations": [] }
}
```

`exportedAt` SHALL be UTC ISO-8601 with milliseconds. `entityCounts` SHALL carry one key per `data` array and equal its length exactly. `checksum.value` SHALL be SHA-256 over the UTF-8 bytes of the canonical JSON serialisation of `data` (sorted keys, no insignificant whitespace) — the same serialiser the exporter writes and the restorer re-applies, one implementation imported rather than restated (DEC-report-09).

`data` SHALL contain every user record and relationship: `materialSpecs`, `sharedCompatibilityGroups`, `stockOptions`, `jobs`, `parts`, `planRevisions`, `planBars`, `cutExecutions`, `cutStepExecutions`, `executionBarOutcomes`, `inventoryBatches`, `stockPieces`, `stockMovements`, `stockReservations`, the single `settings` object, and an optional `assets` block holding the shop logo (PNG or JPEG, ≤ 256 KiB decoded, with MIME type and its own sha256) so a restore does not silently lose the report identity. `PlanRevision.snapshotJson` and `totalsJson` SHALL be carried verbatim as strings and SHALL parse as JSON after restore. Every `Nm` and cent value SHALL be a JSON integer. `executionBarOutcomes` and `stockReservations` are **first-class arrays** with their own `entityCounts` key, not fields folded into another array.

`PlanBar` SHALL be exported as a **prediction only**: its `remainderNm` is carried as the predicted value, the payload SHALL NOT carry a `PlanBar.remainderDisposition` field, and a predicted remainder SHALL NOT be exported as an `ExecutionBarOutcome` row (annex A §A.6, §A.20.2; annex D §D26, §D30). `executionBarOutcomes` SHALL carry exactly the durable rows that exist, one per physical plan bar of each reconciled execution, with `remainderDisposition`, `offcutPieceId`, `consumptionMovementId`, `overrideReason`, `varianceAcknowledged`, `varianceNote`, `createdAt`, `updatedAt` and `resolvedAt` as stored; the exporter SHALL NOT synthesise an outcome for an unreconciled execution or for a purchase-option bar. `stockReservations` SHALL carry every reservation with its `status`, `quantity`, `closingMovementId` and `adoptedByExecutionId`, so a restored notebook can re-derive each batch's active reserved quantity from rows rather than trusting a cached counter (annex A §A.19.1).

The manifest SHALL stay at **`schemaVersion: 1`**. This is a pre-release specification: the two added arrays belong to format 1 as first published, so no migration is owed and no reader of this build ever sees a format-0 file (annex A §A.20.8, annex D §D26, §D32).

The backup SHALL NOT contain billing state or purchase payloads (purchase token, order id, signature, acknowledgement, `EntitlementState`), device identifiers (Android ID, advertising ID, serial, install id), any file URI other than the logo the exporter re-materialises, or transient UI state (brief §4.7.1, §8.6). `applicationId` SHALL NOT be required, so the same notebook stays readable by the same app on a new device.

#### Scenario: Round trip preserves relationships

- **WHEN** a notebook with jobs, two revisions, an execution, created remnants and their movements is exported and restored
- **THEN** every count, id and reference matches, and job A shows the same plan and the same remnants

#### Scenario: Nothing portable leaks

- **WHEN** the file is searched for a purchase token, an Android ID or an `EntitlementState` key
- **THEN** none is present

#### Scenario: Predictions stay predictions in the file

- **WHEN** a notebook with a reconciled execution is exported and its `planBars` and `executionBarOutcomes` are read
- **THEN** every `PlanBar` carries `remainderNm` as a prediction with no disposition field, every reconciled physical bar has exactly one outcome row in the separate array, and `entityCounts` matches both arrays' lengths

#### Scenario: Reservations are rows, not a cached number

- **WHEN** a notebook with two `ACTIVE` batch reservations is exported and read back
- **THEN** both reservations appear in `stockReservations` with their `status`, and no field anywhere carries a pre-summed reserved quantity

### Requirement: Restore validates a temporary model, then replaces in one transaction (FR-EXP-002, brief §4.7.2–4, §8.6)

Restore SHALL read the chosen document through `OpenDocument`, parse it into an **in-memory candidate model**, and validate it completely before any write; nothing in this phase touches Room, app storage or settings.

Validation SHALL refuse at the first failure and name its path (for example `data.parts[12].materialSpecId`), in this order: `formatName` exact; `schemaVersion` supported (next requirement); `unitsPolicy` exactly `{length: "nm", money: "minorUnits"}` — an unknown policy is refused, never converted; `exportedAt` parseable; `entityCounts` equal to the arrays; no unknown top-level, `data` or entity key (any shape change requires a version bump, so an unknown field at a known version is corruption); `checksum` recomputed and equal; every `id`, `qrToken` and foreign key a canonical UUID or an existing record; every enum inside its annex A §A.5 set; every length `Nm > 0` within annex A §A.3's range, every quantity `1…999`, every amount an integer, every `kerfNm` and trim `≥ 0`; no duplicate id and no duplicate `CutExecution.completionKey`; `Job.activePlanRevisionId` belongs to its job and `supersededBy` chains are acyclic; ledger balances recomputed from `stockMovements` equal the stored `quantityOnHand` and piece status caches. Limits SHALL refuse with the observed count: file ≤ 256 MiB, jobs ≤ 10 000, parts ≤ 200 000, movement rows ≤ 500 000.

Before the commit, the candidate SHALL also pass these cross-record legs, each one refused at its own path and each re-checked against the **candidate** model rather than the live database (annex A §A.20.8, annex D §D26, §D34):

1. **Outcome cardinality** — exactly one `ExecutionBarOutcome` per **physical** `PlanBar` of every execution the file records as `RECONCILED`, unique on `(executionId, planBarId)`, and **no** outcome for a purchase-option bar. A reconciled execution whose outcomes are absent, duplicated or attached to a bar of another execution is refused, never restored as an execution with no actuals.
2. **Offcut link** — every `offcutPieceId` names a `stockPieces` record present in the file and belonging to that same execution; an outcome outside the `REUSABLE` combination carries no `offcutPieceId`.
3. **Consumption link** — every `consumptionMovementId` names a `stockMovements` record present in the file whose `type` is `CONSUMPTION`, and a `CONSUMED` outcome names exactly one; any other movement type is refused by name.
4. **No double scrap** — no outcome with `remainderDisposition = SCRAP` references a `SCRAP` movement, or any negative movement, for a source that is already consumed; such a remainder is an outcome and produces no movement (annex A §A.8, §A.20.6).
5. **Variance note** — `varianceAcknowledged = true` implies a non-blank `varianceNote`; a bare `true` is refused, and the acknowledgement never waives a reconstructable balance failure (annex A §A.20.4).
6. **Legal combination** — every outcome's `(sourceDisposition, actualRemainderNm, remainderDisposition, offcutPieceId)` tuple is one of annex A §A.20.6's seven legal rows: an `UNTOUCHED` row carries no movement, no disposition and no offcut; an unmeasured remainder carries `AWAITING_CONFIRMATION` rather than a settled disposition; a measured remainder above zero is never `NONE`; and `REUSABLE`/`SCRAP` never pair with a zero or unmeasured remainder.
7. **Reservation state** — every referenced reservation exists, its `status` agrees with the outcome it closes (`CONSUMED` or `RELEASED`), `closingMovementId` resolves when set, and for every batch the sum of `quantity` over its `ACTIVE` reservations does not exceed that batch's `quantityOnHand` — the stored value the ledger legs above have already required to equal the movement-derived on-hand (annex A §A.19.1). An `ACTIVE` reservation naming a purchase option, an `ARCHIVED`/`SCRAPPED`/`CONSUMED` piece, a missing source or a non-existent job is refused.

A failed leg SHALL refuse the whole file with the failing row's path named and the live notebook untouched; it SHALL NOT be downgraded to a warning, skipped for a version, or repaired by dropping the offending row.

Only a fully valid candidate SHALL be committed, in **one** Room transaction: delete the notebook's rows in reverse dependency order, insert the candidate in dependency order, write `settings`, re-materialise the logo into app-private storage, record the summary. Any failure — validation, constraint, storage, process death — SHALL leave the live notebook exactly as it was and report that nothing changed; an uncommitted transaction is never retried automatically (brief §10.4).

Restore SHALL offer **only REPLACE**. The confirmation SHALL name the file's `exportedAt`, `appVersion` and counts, state that every current job, plan, piece and movement will be replaced, offer "Export the current notebook first" inline before the destructive action, and require a second explicit confirmation. No merge, partial import or "keep both" path SHALL exist in v1.

#### Scenario: A bad reference writes nothing

- **WHEN** a part names a `materialSpecId` the file does not contain
- **THEN** the restore is refused with that path and every existing job, plan, piece and movement is unchanged

#### Scenario: Restore is replace, and it says so

- **WHEN** the user confirms a restore over a notebook with 12 jobs
- **THEN** the confirmation named the counts being replaced, the export-first action was offered, and exactly the file's 3 jobs exist afterwards

#### Scenario: An outcome too many or too few is refused

- **WHEN** a reconciled execution in the file has two outcomes for one physical plan bar, or none for another, or an outcome for a purchase-option bar
- **THEN** the restore is refused naming the `(executionId, planBarId)` pair and the live notebook is unchanged

#### Scenario: A file with no outcome array never restores

- **WHEN** a file records a `RECONCILED` execution and its `data` object has no `executionBarOutcomes` array
- **THEN** the restore is refused for the missing array rather than silently restoring the execution with no actuals, and the live notebook is unchanged

#### Scenario: An offcut from another execution is refused

- **WHEN** an outcome names an `offcutPieceId` that exists in the file but belongs to a different execution
- **THEN** the restore is refused with that outcome's path, and no piece or movement is written

#### Scenario: A consumption link that is not a consumption is refused

- **WHEN** a `CONSUMED` outcome's `consumptionMovementId` resolves to a movement whose `type` is not `CONSUMPTION`
- **THEN** the restore is refused naming the movement and the outcome, and the live notebook is unchanged

#### Scenario: A scrapped remainder cannot point at a scrap movement

- **WHEN** an outcome with `remainderDisposition = SCRAP` references a `SCRAP` movement for a source that is already consumed
- **THEN** the restore is refused as the double-scrap combination annex A §A.20.6 forbids, and nothing is imported

#### Scenario: A bare variance acknowledgement is refused

- **WHEN** an outcome carries `varianceAcknowledged = true` with a blank or absent `varianceNote`
- **THEN** the restore is refused naming the outcome, and the live notebook is unchanged

#### Scenario: An illegal outcome combination is refused

- **WHEN** an outcome pairs `UNTOUCHED` with a movement, or a measured remainder above zero with `NONE`, or `REUSABLE` with no offcut
- **THEN** the restore is refused naming the failing element and the legal combinations, and nothing is replaced

#### Scenario: Reservations beyond on-hand are refused

- **WHEN** the file's `ACTIVE` reservations for one batch sum above that batch's on-hand quantity, or an `ACTIVE` reservation names a consumed piece or a purchase option
- **THEN** the restore is refused naming the batch or reservation and the two quantities, and the live notebook is unchanged

### Requirement: Backup schema versioning and the exact refusal (FR-EXP-002, brief §8.6)

`schemaVersion` SHALL be an integer identifying the **backup format only** — independent of the Room schema version — and SHALL be incremented by any release that changes the shape, meaning or units of `data`. Version `1` is the only version this release writes; the supported table is:

| `schemaVersion` | This build | Behaviour |
| --- | --- | --- |
| absent, or `formatName` ≠ `barstock-notebook` | — | refuse `RESTORE_FORMAT_UNRECOGNISED` |
| `0`, negative, or non-integer | unsupported | refuse `RESTORE_SCHEMA_UNSUPPORTED` |
| `1` | **supported** | validate and restore |
| `2` or greater | too new | refuse `RESTORE_SCHEMA_TOO_NEW`, naming both versions |

The future-version refusal SHALL read, **en-US:** “This backup was made by a newer version of BarStock (format 2; this app reads format 1). Update BarStock, then restore. Your notebook has not been changed.” — **ru-RU:** «Эта копия создана более новой версией BarStock (формат 2; это приложение читает формат 1). Обновите BarStock и повторите восстановление. Ваш блокнот не изменён.»

Forward compatibility SHALL be migration, not tolerance: each later format ships a pure `BackupMigration(from → from+1)` over the candidate model, registered in one ordered list; restore runs the chain from the file's version to the current one **in memory** before validation, and a missing or failing step is a refusal with nothing written. The exporter SHALL NEVER write an older version and no path SHALL downgrade a newer file. The version actually read SHALL be recorded in the restore summary. Live-database upgrades are the data layer's concern and SHALL NOT be coupled to this number: restore writes through current DAOs, never raw SQL.

#### Scenario: A newer file is refused, not guessed

- **WHEN** a file declares `schemaVersion: 3` on this build
- **THEN** the refusal names format 3 and format 1, states the notebook is unchanged, and no table was touched

#### Scenario: A migration is a step, not a branch

- **WHEN** a format-2 reader is added
- **THEN** a format-1 file runs the registered 1→2 migration and then the same validation, with no second parsing path

### Requirement: Backup isolation — the operating system copies nothing (annex A §A.22)

The notebook is local, and "local" SHALL mean that the operating system does not silently copy it (annex A §A.22). The release artifact SHALL carry all three declarations, and the **merged** manifest — not this slot's own manifest — SHALL be what is read:

1. `android:allowBackup="false"` on `<application>`;
2. `android:dataExtractionRules="@xml/data_extraction_rules"` with **both** a `<cloud-backup>` section and a `<device-transfer>` section, each excluding the Room database **and its `-wal` and `-shm` files**, the DataStore files and the notebook exports under `filesDir`;
3. the legacy `android:fullBackupContent="@xml/backup_rules"` with the same exclusions, for devices below API 31.

`allowBackup="false"` **alone SHALL NOT** be treated as isolation: on some devices device-to-device transfer still moves app-private data, and Auto Backup otherwise includes databases and shared preferences by default. That is why the two rule files are separate obligations from the attribute, and why a build that carries only the attribute fails this requirement. A rule file that omits `-wal`/`-shm`, excludes the database only from one of the two channels, or leaves DataStore or `filesDir` exports copyable SHALL fail it as well.

The merged manifest of the release artifact SHALL be read and its final attribute values, both rule resources and their exclusions recorded in the verification record; a source-level declaration SHALL NOT be accepted as evidence of the shipped one. Until that reading exists the isolation claim is `UNVERIFIED`, never a pass. The only portable notebook backup in v1 remains the user-initiated JSON export; there is no cloud sync, no account and no restore path that reads the system backup.

Copy that says the notebook is local — including the shared local-data warning — SHALL NOT imply that the operating system keeps a copy of it, and SHALL NOT describe the device as backed up because `allowBackup` is off. The consequence is the opposite, and the copy states it: an uninstall or a lost device without an export loses the notebook (annex A §A.12, §A.22).

#### Scenario: The merged manifest, not the source, is the evidence

- **WHEN** the release artifact's merged manifest declares `android:allowBackup="true"` although the slot's own manifest declares `false`
- **THEN** verification fails on the merged value and the artifact is not reported as isolated

#### Scenario: One backup channel is not enough

- **WHEN** `data_extraction_rules.xml` excludes the Room database from `<cloud-backup>` but omits or fails to exclude it from `<device-transfer>`
- **THEN** verification fails and names the uncovered channel

#### Scenario: A writable journal is still the database

- **WHEN** the rule files exclude the Room database but not its `-wal` and `-shm` files, or leave a `filesDir` notebook export copyable
- **THEN** the check fails and names the omitted path

#### Scenario: The copy never promises a system backup

- **WHEN** the local-data warning and Settings copy are searched for a claim that Android keeps a copy of the notebook
- **THEN** no such claim exists, and the copy states that losing the device without an export loses the notebook

### Requirement: Backup health and the local-data warning (FR-EXP-008, ADD-008, FR-SET-004)

The app SHALL persist a **`backupHealth`** record in DataStore beside `AppSettings`: `lastExportedAtUtc: Long?`, `lastExportSchemaVersion: Int?`, `lastReminderAtUtc: Long?`, `reminderSnoozedUntilUtc: Long?`. The batch is **derived, never stored**: `unexportedJobs` is the count of `COMPLETED` jobs whose `updatedAt` is after `lastExportedAtUtc` (all completed jobs when it is null), so a restore or notebook swap cannot leave a stale counter (DEC-report-11).

`lastExportedAtUtc` SHALL be written **only** after a backup export completed and its stream closed successfully; a cancelled or failed export leaves it untouched, and a **restore SHALL NOT update it** — a restore is not an export. This holds for every outcome: a successful replace leaves the export date exactly as it was, a refused or rolled-back restore writes nothing at all, and a cancelled `CreateDocument` picker writes nothing. No path other than a closed export stream SHALL advance the date, because a date moved by any other act would tell the user a backup exists that was never written (annex A §A.6, §A.22). Settings SHALL show that date (localised, or "Never") beside the export action and the local-data warning; the surface is `specs/workshop-experience`'s, the value is this spec's.

The reminder SHALL fire when `unexportedJobs ≥ 5`, `AppSettings.backupReminder` is true, at least **7 days** have passed since `lastReminderAtUtc`, the snooze has expired, at least one job has completed since `lastReminderAtUtc`, and the user is not inside a cut ticket or a reconciliation review. It SHALL be one dismissible card on Home or History — never a dialog, never blocking, never on every launch, never during saw work — and showing it SHALL write `lastReminderAtUtc`. Dismissal snoozes it for **14 days**; only the Settings preference turns it off permanently, and turning it off SHALL NOT hide the date. The card SHALL offer `Export notebook now` and SHALL NOT imply the data is already lost.

The local-data warning SHALL be one shared string used by first-run copy and Settings, never reworded per screen: `settings_local_data_warning` — **en-US:** “Your jobs and stock records are stored only on this device. Uninstalling the app or losing the device without a backup loses them. Android's own backup is not a substitute for exporting your notebook.” — **ru-RU:** «Ваши работы и записи о материале хранятся только на этом устройстве. Удаление приложения или потеря устройства без резервной копии означает их потерю. Резервное копирование Android не заменяет экспорт блокнота.»

#### Scenario: A batch of five jobs nudges once

- **WHEN** the fifth job completes and no export has ever been made
- **THEN** one dismissible card appears after the completion, Settings still reads "Never", and a relaunch shows no second card

#### Scenario: A failed export is not a backup

- **WHEN** the destination picker is cancelled or the provider write throws
- **THEN** `lastExportedAtUtc` is unchanged, the count still includes the job, and nothing claims a backup exists

#### Scenario: Neither a cancelled picker nor a restore writes the date

- **WHEN** a cancelled export picker is followed by a successful restore of a notebook exported a week earlier
- **THEN** `lastExportedAtUtc` still holds its previous value or "Never", and the restore summary does not present itself as an export

### Requirement: File naming, the system pickers, and a failed destination (FR-EXP-005, brief §4.7.6, §8.5)

Exports SHALL go through Android's own surfaces only — `ActivityResultContracts.CreateDocument` for a chosen destination, and `ACTION_SEND` with a `FileProvider` content URI, correct MIME type, `EXTRA_STREAM` and `FLAG_GRANT_READ_URI_PERMISSION` for a share — and the app SHALL declare no storage permission and no `file://` URI (annex A §A.12, brief §8.5). Generated bytes SHALL be written into app-private cache, pruned when older than 24 hours, never into a shared or system temp directory.

Names SHALL be ASCII, space-free and privacy-safe: `barstock-<kind>[-<job>]-<yyyyMMdd-HHmm>.<ext>` with `kind ∈ report | ticket | labels | parts | stock | movements | notebook`, `<job>` a `[a-z0-9-]` slug of `Job.reference` or `Job.title` capped at 24 characters and omitted when empty, other characters transliterated or dropped. A filename SHALL NOT carry a customer name, a full job title or a dimension — brief §4.6 #2's privacy reason applies to metadata travelling with the file.

Success SHALL mean the destination stream closed without error and the written document is non-empty — for a PDF ending in `%%EOF`, for JSON parsing with a matching manifest. A **cancelled** picker is not an error and changes nothing. A **failed** destination (provider exception, provider process death, disk full, zero-byte or truncated write) SHALL keep the generated bytes in cache, report that the file was not saved, and offer Retry, Share instead or another destination — never a success message, never a deleted source record, never a silent retry loop (brief §10.3). If `ACTION_SEND` resolves to no activity the app SHALL say so and fall back to the document picker rather than crash.

#### Scenario: The provider dies mid-write

- **WHEN** the provider throws during the report write
- **THEN** the app says the file was not saved, offers another destination, and job, plan and stock are unchanged

#### Scenario: Cancel is silent

- **WHEN** the user dismisses the create-document picker
- **THEN** no error is shown, no file is claimed, and `lastExportedAtUtc` is unchanged

#### Scenario: No app can receive a share

- **WHEN** the share chooser has no target for `application/pdf`
- **THEN** the app explains it and offers the document picker, without a crash and without a false claim

### Requirement: Free exports are usable; Pro exports are complete (annex A §A.10, brief §9.2)

A **Free** user SHALL be able to export, for a job they own: the plan PDF with every item of the fixed order — header, counts, warnings, unplaced parts with reasons, assumptions, bar sections, cut sequence, predicted remainders, non-certification note — carrying one additional footer line (`export_free_footer` — **en-US:** “Made with BarStock Free. Full report, labels and notebook backup are Pro.” — **ru-RU:** «Сделано в BarStock Free. Полный отчёт, этикетки и резервная копия блокнота — в Pro.»); the printable cut ticket for that revision (`specs/cut-ticket-execution` FR-CUT-009 prints the plan document, which annex A §A.10 keeps free — execution and reconciliation stay Pro); and the ticket as text (ADD-002). **That is the whole free export set, and it is deliberate:** brief §9.2 puts the basic PDF-with-footer and the copyable text result on the Free list and "CSV import/export" on the Pro list, so a free user's job leaves the device as a human-readable document and never as a machine-readable file. The free tier has **no** CSV of any kind, in either direction; an earlier draft of this requirement granted "one CSV of own records" in the free tier, which contradicted brief §9.2 and `CSV_TRANSFER`, and it is withdrawn (annex A §A.10).

The Free PDF SHALL NOT be degraded in a way that stops a buyer evaluating it: no watermark across content, no removed warning, no removed unplaced part, no shortened bar section, no extra page caused by the footer. **Pro** (one-time) adds the report without the footer line, CSV import and export in both directions, offcut QR labels, JSON export and restore, advanced templates and the shop name and logo (brief §9.2, annex A §A.10). No gate SHALL lock a record the user already created: an existing job stays openable, readable, printable and shareable as PDF or text, and the Pro explanation appears at the action that needs it.

**Restore is the one exception to the gate** (DEC-report-07): a backup SHALL be restorable when entitlement is `PRO` **or** `UNKNOWN_OFFLINE`, because refusing a data rescue behind a network check would strand a notebook the user may have paid for; a `FREE` entitlement reaching restore is offered the purchase, and after any successful restore the notebook is fully readable whatever the entitlement.

#### Scenario: A Free plan PDF is a real document

- **WHEN** a Free user exports the PDF for a job with one unplaced part
- **THEN** the unplaced part, its reason, all warnings and the full bar sections are present, and only the single footer line differs from Pro

#### Scenario: Free data is never trapped

- **WHEN** a Free user at the 3-job limit opens an existing job
- **THEN** it opens, its full plan PDF (with the footer line) exports, its ticket prints and its text share works, and no purchase is required to read any of it

### Requirement: Deferred — thermal printing, merge, and cloud (FR-EXP-009, brief §2.2, §4.7.4)

Direct thermal or Bluetooth printing, printer profiles, merge restore, cloud sync and any developer backend SHALL NOT ship in v1. The app SHALL contain no merge code path, no merge flag and no partially specified merge option (brief §4.7.4, §8.6): adding merge requires a delta spec defining duplicate-id handling and conflicting-record resolution and testing both, and adding a printer requires a chosen, tested printer family (brief §2.2, `FR-EXP-009` P2). Each addition requires a new OpenSpec delta and the owner's approval.

#### Scenario: No merge is reachable

- **WHEN** the restore flow and Settings are inspected
- **THEN** the only restore shape offered is Replace, with no hidden or disabled Merge entry

## Error states

Each state is a localised resource pair (`en-US`, `ru-RU`) saying what happened and what the user can do; none shows a stack trace or logs job, customer or stock data (brief §10.3, §8.8). Every refusal writes nothing.

| State | Key | Trigger | User sees | Guaranteed |
| --- | --- | --- | --- | --- |
| Export could not be created | `export_create_failed` | rendering or encoding failed | the document was not produced; retry offered | no record changed |
| Destination provider failed | `export_destination_failed` | provider exception, disk full, zero-byte write | the file was not saved; retry, share instead, another destination | cached bytes kept; nothing written |
| Destination cancelled | — (no error) | picker dismissed | nothing; previous screen | `lastExportedAtUtc` unchanged |
| Truncated export | `export_truncated` | PDF lacks `%%EOF`; JSON does not parse | the file is incomplete and was not offered | no share sheet, no success claim |
| No app can receive the share | `share_no_target` | `ACTION_SEND` has no target | manual path offered | picker fallback; no crash |
| Revision no longer exists | `export_revision_missing` | the revision or its bars are gone | cannot be exported; recalculation offered | no empty or invented report |
| Totals disagree with bars | `export_integrity_mismatch` | `totalsJson` ≠ sum of bars | the numbers disagree and the export is blocked | no silent choice between values |
| Restore failed validation | `restore_validation_failed` | any rule in the restore requirement, including the outcome, offcut, consumption, variance and reservation legs | the first failing path and that nothing changed | live notebook untouched |
| Checksum mismatch | `restore_checksum_mismatch` | recomputed digest ≠ declared | the file is damaged; export again from the source device | live notebook untouched |
| Truncated or corrupt backup | `restore_corrupt` | unparsable JSON, wrong encoding, unreadable stream, over the size cap | the file could not be read, with the reason | live notebook untouched |
| Unsupported schema | `restore_schema_unsupported` | `0`, negative, non-integer | the format is not supported | live notebook untouched |
| Future schema | `restore_schema_too_new` | version above supported | the exact sentence of the versioning requirement | live notebook untouched |
| Unrecognised format | `restore_format_unrecognised` | `formatName` absent or different | this is not a BarStock notebook backup | live notebook untouched |
| Restore commit failed | `restore_commit_failed` | constraint or storage failure in the transaction | the notebook was not replaced; retry or restart | full rollback |
| Restore over limit | `restore_limit_exceeded` | entity count or file size above the cap | the limit and the observed count | nothing parsed into the live database |
| Label selection over limit | `labels_limit_exceeded` | more than 500 labels selected | the limit and the count | no partial sheet |

## Decisions taken in this spec

- **DEC-report-01 — One `ReportModel`, built once per export.** Rendering reads only persisted rows. Rejected: a renderer re-reading live tables, which lets a printed number differ from the plan the operator reviewed.
- **DEC-report-02 — US Letter portrait, 612 × 792 pt, 0.75 in margins.** From brief §11.3 (*"legible … on a normal letter page"*), §4.6 #3 and `D-010`. Rejected: A4 — the launch market is the United States (annex A §A.1) and a mixed default doubles every layout test.
- **DEC-report-03 — The document is monochrome, not merely greyscale-safe.** Rejected: a light palette accent, because a colour that fails on a mono laser is a defect no gate would catch, and ink is not the app's identity.
- **DEC-report-04 — Totals read from `totalsJson`, cross-checked against bars; a disagreement blocks the export.** Rejected: re-summing silently, which hides an integrity failure inside a printed number.
- **DEC-report-05 — The Pro brand block is 14 mm, page 1 only, and is dropped before it displaces content.** Rejected: a scalable logo band, which makes page 1's content area depend on an image's aspect ratio.
- **DEC-report-06 — Label sheets are 10-up and single, with a 1 in calibration bar.** Rejected: a 30-up sticker grid, whose cell size presumes a die-cut sheet the brief does not name and whose promise brief §2.2 forbids.
- **DEC-report-07 — Restore is allowed at `UNKNOWN_OFFLINE`.** Rejected: gating restore on a network check, which strands a user's notebook on a new device and contradicts `FR-BILL-005` and annex A §A.10's "Pro never locks data the user already created".
- **DEC-report-08 — Two CSV sets, three files, unit-bearing headers, no `#` preamble.** Rejected: one file with a `record_kind` discriminator, because three shapes in one table cannot describe their own columns; rejected: a comment preamble, which breaks the spreadsheet re-import the file exists for.
- **DEC-report-09 — Checksum over the canonical serialisation of `data`, one serialiser for write and verify.** Rejected: a checksum over the whole file, since a re-export with a new timestamp could never verify; rejected: signing, because there is no key or server and a signature is not a promise this format can keep. Brief §8.6 calls the checksum *optional*; v1 always writes it and refuses a file without one, because restore replaces the whole notebook and an unverifiable file cannot be told apart from a damaged one.
- **DEC-report-10 — Strict unknown-key refusal at a known `schemaVersion`.** Rejected: ignoring unknown fields, which turns a shape change into silent data loss; the version number is what makes strictness honest.
- **DEC-report-11 — Backup health derives its batch from job timestamps and stores only instants.** Rejected: a persisted counter, which drifts across restore and becomes a second truth about the notebook's history. The threshold — 5 unexported jobs, 7 days between reminders — is this spec's own number; annex A §A.14 says "a batch" and names no count.
- **DEC-report-12 — The Free footer is one line in the footer, never a watermark.** Rejected: diagonal watermarking, which degrades the warnings and dimensions the free tier must show to be evaluable.
- **DEC-report-13 — Restore commits by replacing rows through current DAOs, not by copying a database file.** Rejected: a file-level copy, which bypasses migrations, Room's schema and every integrity check.
- **DEC-report-14 — A printed cut ticket carries blank Done/Skipped/Problem marks.** Rejected: an unmarked list, because the brief's risk table makes a PDF ticket the way work is handed to another person.
- **DEC-report-15 — The printable cut ticket is a free document; execution and reconciliation are not.** Annex A §A.10 refuses "cut ticket execution + reconciliation" to Free and gives it "plan PDF / text share", and `specs/cut-ticket-execution` FR-CUT-009 prints the plan document without an execution; so a Free user may view, print and share that document while any `CutExecution` row, saw mode and completion stay Pro. Rejected: gating the printed ticket, which would hide the plan's own cut sequence from the tier that must be evaluable; rejected: calling the ticket free without saying which part is gated, which would let the two readings drift.
- **DEC-report-16 — Actuals are read from `ExecutionBarOutcome`, and a remainder is reported as an outcome.** Rejected: rendering actuals from the reconciliation screen's mutable summary or writing the measured value back into `PlanBar`, either of which makes the "planned" column whatever happened and destroys the revision a report exists to reproduce; rejected: printing a scrap quantity for a remainder of a consumed bar, which counts the same material as destroyed twice (annex A §A.20.2, §A.24.4; annex D §D26, §D27, §D33).
- **DEC-report-17 — Backup isolation is three declarations plus a merged-manifest reading.** Rejected: `android:allowBackup="false"` alone, because device-to-device transfer can still move app-private data and Auto Backup otherwise includes databases by default; rejected: trusting this slot's own manifest, because the merged attributes are the shipped ones (annex A §A.22).
- **DEC-report-18 — Format 1 carries the outcome and reservation arrays; no migration is owed.** Rejected: bumping to format 2 for arrays that ship before any file exists, which would add an empty migration step and a reader that can never see a format-1 file without them (annex D §D26, §D32).

## Honest limits

- **A report proves what the revision said, not what the saw did.** The renderer reproduces persisted values exactly and cannot verify that a cut was made, a measurement was honest or a stock record exists.
- **Greyscale legibility is a design and device test, not a program.** Contrast and font sizes are measurable from the produced file; "reads on a workshop printer" is a human reading of a printed page.
- **The checksum detects damage, not intent.** It proves the model matches its digest; it cannot prove the file came from this app, because there is no key and no signature.
- **A backup is plaintext.** Job and customer data in it is readable by anyone the user shares it with; v1 offers no encryption and no copy here may claim otherwise.
- **`unexportedJobs` is approximate.** It uses `Job.updatedAt`, because annex A §A.6 has no completion timestamp; an edit to a completed job re-counts it, which over-reminds rather than under-reminds.
- **A label resolves only against local data or a restore.** The app cannot make a printed code outlive the notebook, and the printed text is the only fallback.
- **Print scale is the user's act.** The calibration bar makes a wrong scale visible; nothing can force a printer driver to honour 100 %.
- **Restore cannot prove the notebook it replaces was worse.** It is a destructive, owner-confirmed act with the export-first offer, and the file's own manifest is the only evidence of its origin.
- **No merge exists.** A user with two notebooks must choose one; the other survives only as the file they still hold.
- **A report that balances is not a report a shop accepts.** A golden test can prove that the two columns agree, that a remainder is counted once and that no second scrap appears — the arithmetic this specification obliges. Whether an operator trusts the sheet, or a customer accepts it as the record of the job, is a human reading that no test produces.
- **Restore validation proves internal consistency, not provenance.** Every leg checks the candidate against itself and against annex A §A.20.6's legal combinations; a file assembled to satisfy all of them would pass. With no signature, no key and no server, the validator cannot tell a notebook this app exported from a coherently fabricated one — the manifest, the checksum and the counts are all the file says about itself.
- **No build, print or restore has been run.** No Android source exists for this change, so every rendering, manifest, print and restore claim above is `NOT RUN`; `node scripts/check-annex-traceability.mjs` proves only that requirement citations resolve, never that a document prints or a notebook restores.
