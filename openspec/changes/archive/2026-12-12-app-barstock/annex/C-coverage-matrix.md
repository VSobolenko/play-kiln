# Annex C — Coverage matrix: every brief requirement to its owning spec

**Purpose.** Annex A §A.17 claims the product is not smaller than
`.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md`. This file makes that claim checkable: every `FR-*`
requirement, every acceptance criterion, every required error state and every `never` in the brief
appears here with an owner.

**How to read a row.**

| Column | Meaning |
|---|---|
| `Brief id` | The identifier printed in the brief. |
| `Prio` | The brief's own priority (`P0`, `P1`, `P2`) or `§` for a non-`FR-` obligation. |
| `Owner` | The capability spec that carries it, or `DEFERRED` / `OUT` with the brief's own reason. |
| `Where` | The `### Requirement:` in the owner spec that carries it, written as `` `spec` — Title ``. Further citations in the same cell are separated by ` · `; a trailing `(…)` is an annotation, never part of the title. |

**Why that format is fixed.** Requirement titles in these specs contain `;` and `—`
(*Archive preserves reading; delete is destructive and named*), so a comma- or semicolon-separated
list of titles cannot be parsed unambiguously — an earlier draft used `;` and a checker read one
title as two. ` · ` appears in no requirement title, which is what makes the column machine-checkable.

**How to re-verify this file.** From the repository root:

```bash
# every FR id in the brief must appear in a spec or be labelled DEFERRED/OUT here
rg -o "FR-[A-Z]+-[0-9]{3}" .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md | sort -u | wc -l   # 86
rg -c "FR-[A-Z]+-[0-9]{3}" openspec/changes/app-barstock/specs/*/spec.md

# every citation here must name a requirement that exists in the spec it credits
node scripts/check-annex-traceability.mjs              # 0 unresolved, or the drifting line is printed
node scripts/check-annex-traceability.mjs --list-skipped
```

**The brief is present and the first command was run on 2026-10-26.** It was absent when this file was
authored (annex D §D.5, measured 2026-10-25); the owner then placed it at
`.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md`, and it was read and counted in the same session:

```text
Test-Path .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md               → True (99 595 bytes)
(rg -o "FR-[A-Z]+-[0-9]{3}" <brief> | Sort-Object -Unique).Count  → 86
(… same extraction over this file …).Count                        → 86
Compare-Object over the two sets                                  → 0 entries, both directions
```

So the `86` is now **measured against the brief**, not merely attested by this file's first column:
no identifier the brief prints is missing here, and no identifier here is absent from the brief. That
closes the source gap §D.5 recorded; it does not by itself prove that a row's *summary* of a brief
sentence is faithful, which stays a reader's check (annex A §A.24.5).

The second command is the one that reads this file against the specs; the first proves the brief's
ids were not dropped. A requirement that is in the brief and absent here is a defect in this change,
not a decision.

---

## C.1 Jobs and parts (brief §5.1)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-JOB-001` | P0 | `job-workbook` | `job-workbook` — A job is created from a real customer job · Rename and duplicate without copying history · Archive preserves reading; delete is destructive and named |
| `FR-JOB-002` | P0 | `job-workbook` | `job-workbook` — Auto-save with a visible draft state |
| `FR-JOB-003` | P0 | `job-workbook` | `job-workbook` — Guarded job lifecycle (transition table, 7 states) |
| `FR-JOB-004` | P0 | `job-workbook` | `job-workbook` — Part model, stable identity and order |
| `FR-JOB-005` | P0 | `job-workbook` | `job-workbook` — Part validation, limits and the duplicate-label warning |
| `FR-JOB-006` | P0 | `job-workbook` | `job-workbook` — Part validation, limits and the duplicate-label warning (warning, never auto-merge) |
| `FR-JOB-007` | P0 | `job-workbook` | `job-workbook` — Rename and duplicate without copying history |
| `FR-JOB-008` | P0 | `cut-planning` | `cut-planning` — A plan revision is versioned and can go stale |
| `FR-JOB-009` | P1 | `job-workbook` | `job-workbook` — Paste list — documented format, preview, all-or-nothing |
| `FR-JOB-010` | P1 | `job-workbook` | `job-workbook` — CSV import — mapping, preview, explicit confirmation |
| `FR-JOB-011` | P1 | `job-workbook` | `job-workbook` — Job templates capture a pattern, not a history |
| `FR-JOB-012` | P1 | `job-workbook` | `job-workbook` — Search and filtering across the workbook |
| `FR-JOB-013` | P2 | `job-workbook` + DEFERRED | Notes ship (part/job note fields). **Photo attachment storage deferred per the brief itself** ("do not add photo attachment storage until user research confirms value"); trigger: user research. |

## C.2 Material specifications and stock catalogue (brief §5.2)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-MAT-001` | P0 | `job-workbook` | `job-workbook` — Material specification is a compatibility identity |
| `FR-MAT-002` | P0 | `job-workbook` | `job-workbook` — Spec lifecycle, presets and archive |
| `FR-MAT-003` | P0 | `cut-planning` | `cut-planning` — Compatibility is a material specification identity |
| `FR-MAT-004` | P0 | `job-workbook` | `job-workbook` — Stock options are purchasable options, not stock on hand |
| `FR-MAT-005` | P1 | `job-workbook` | `job-workbook` — Spec lifecycle, presets and archive (presets labelled editable examples) |
| `FR-MAT-006` | P1 | `job-workbook` | `job-workbook` — Optional provenance stays optional; location is a string |
| `FR-MAT-007` | P1 | `job-workbook` | `job-workbook` — Optional provenance stays optional; location is a string |
| `FR-MAT-008` | P1 | `job-workbook` | `job-workbook` — Spec lifecycle, presets and archive (archived specs keep history readable) |

## C.3 Inventory and offcuts (brief §5.3)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-STK-001` | P0 | `stock-ledger` | `stock-ledger` — Inventory model — batches, pieces and purchasable stock |
| `FR-STK-002` | P0 | `stock-ledger` | `stock-ledger` — Inventory model — batches, pieces and purchasable stock (one-operation receipt) |
| `FR-STK-003` | P0 | `stock-ledger` | `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length |
| `FR-STK-004` | P0 | `stock-ledger` | `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length (5 statuses) |
| `FR-STK-005` | P0 | `stock-ledger` | `stock-ledger` — Ledger-only mutation and derived balances · Movement semantics for the closed set |
| `FR-STK-006` | P0 | `stock-ledger` | `stock-ledger` — Movement semantics for the closed set (timestamp, delta, reason, job link) |
| `FR-STK-007` | P0 | `stock-ledger` | `stock-ledger` — Preview, open and share never mutate |
| `FR-STK-008` | P0 | `stock-ledger` | `stock-ledger` — Atomic, idempotent reconciliation |
| `FR-STK-009` | P0 | `stock-ledger` | `stock-ledger` — Inventory list, filters, history and shortfall |
| `FR-STK-010` | P1 | `stock-ledger` | `stock-ledger` — Inventory list, filters, history and shortfall |
| `FR-STK-011` | P1 | `stock-ledger` | `stock-ledger` — Inventory list, filters, history and shortfall (per-piece + global) |
| `FR-STK-012` | P1 | `stock-ledger` | `stock-ledger` — QR identity and scanning |
| `FR-STK-013` | P1 | `stock-ledger` | `stock-ledger` — Remainder disposition after a completed job |
| `FR-STK-014` | P1 | `stock-ledger` | `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length · Remainder disposition after a completed job |
| `FR-STK-015` | P2 | DEFERRED | "Batch/batch cutting and multiple saw stations are future candidates, not assumed requirements." Trigger: evidence from a multi-station shop. |

## C.4 Cutting optimizer (brief §5.4)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-OPT-001` | P0 | `cut-planning` | `cut-planning` — Pure planning boundary |
| `FR-OPT-002` | P0 | `cut-planning` | `cut-planning` — Pure planning boundary (input contract) |
| `FR-OPT-003` | P0 | `cut-planning` | `cut-planning` — Compatibility is a material specification identity |
| `FR-OPT-004` | P0 | `cut-planning` | `cut-planning` — One kerf and end-trim model for every consumer |
| `FR-OPT-005` | P0 | `cut-planning` | `cut-planning` — One kerf and end-trim model for every consumer (trim per end) |
| `FR-OPT-006` | P0 | `cut-planning` | `cut-planning` — Every unplaced part carries one closed-set reason |
| `FR-OPT-007` | P0 | `cut-planning` | `cut-planning` — PlanValidator independently re-checks every bar |
| `FR-OPT-008` | P0 | `cut-planning` | `cut-planning` — PlanValidator independently re-checks every bar (negative/duplicate/over-allocation) |
| `FR-OPT-009` | P0 | `cut-planning` | `cut-planning` — Deterministic solver strategy and honest status labels |
| `FR-OPT-010` | P0 | `cut-planning` + `cut-ticket-execution` | A plan revision is versioned and can go stale; Execution starts only from a saved, current plan revision |
| `FR-OPT-011` | P0 | `cut-planning` | `cut-planning` — Deterministic solver strategy and honest status labels (off-thread, cancellable) |
| `FR-OPT-012` | P1 | `cut-planning` | `cut-planning` — Objectives compare cost only when cost is comparable |
| `FR-OPT-013` | P1 | `cut-planning` | `cut-planning` — Objectives compare cost only when cost is comparable (waste objective gated) |
| `FR-OPT-014` | P1 | `cut-planning` | `cut-planning` — Totals are integer and derived from the validated bars |
| `FR-OPT-015` | P1 | `cut-planning` | `cut-planning` — A plan revision is versioned and can go stale (snapshot, engine version) |
| `FR-OPT-016` | P2 | DEFERRED | "45-degree or arbitrary miter cuts require their own geometry model, tests and UI." Trigger: a new change that adds geometry + tests + UI together. |
| `FR-OPT-017` | P2 | DEFERRED | "Minimize setups, bundle cutting, optimization comparison and larger exact solving should be candidates after core correctness." Trigger: after correctness gates. |

## C.5 Cut execution / saw mode (brief §5.5)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-CUT-001` | P0 | `cut-ticket-execution` | `cut-ticket-execution` — The step model — stable identity, plan order, integer Nm · History and audit — who cut what, against which revision |
| `FR-CUT-002` | P0 | `cut-ticket-execution` | `cut-ticket-execution` — Step status semantics — only Completed is a produced piece |
| `FR-CUT-003` | P0 | `cut-ticket-execution` | `cut-ticket-execution` — One source bar at a time, and navigation never changes a status |
| `FR-CUT-004` | P0 | `cut-ticket-execution` | `cut-ticket-execution` — A job is not complete while requested parts are unresolved |
| `FR-CUT-005` | P0 | `cut-ticket-execution` | `cut-ticket-execution` — Actual measurement sits beside the plan, never over it |
| `FR-CUT-006` | P0 | `cut-ticket-execution` | `cut-ticket-execution` — Interruption, process death and restart lose nothing but a half-typed field |
| `FR-CUT-007` | P0 | `cut-ticket-execution` + `stock-ledger` | Completion is one transaction, applied once; Atomic, idempotent reconciliation |
| `FR-CUT-008` | P1 | `cut-ticket-execution` | `cut-ticket-execution` — Shop / saw mode — high contrast, one step, no delay |
| `FR-CUT-009` | P1 | `cut-ticket-execution` | `cut-ticket-execution` — The printable step sequence is the same revision, the same numbers |

## C.6 Exports, labels and data transfer (brief §5.6)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-EXP-001` | P0 | `reports-and-backup` | `reports-and-backup` — An export is a read-only projection of one saved plan revision · Cutting report — content and fixed order · Warnings and unplaced parts precede every bar; nothing hides below the fold |
| `FR-EXP-002` | P0 | `reports-and-backup` | `reports-and-backup` — JSON notebook backup — manifest, contents, exclusions · Restore validates a temporary model, then replaces in one transaction · Backup schema versioning and the exact refusal |
| `FR-EXP-003` | P1 | `reports-and-backup` | `reports-and-backup` — CSV export — two documented sets, integer Nm and integer cents |
| `FR-EXP-004` | P1 | `reports-and-backup` | `reports-and-backup` — An export is a read-only projection of one saved plan revision · The printable cut ticket is the ticket's own numbering |
| `FR-EXP-005` | P1 | `reports-and-backup` | `reports-and-backup` — File naming, the system pickers, and a failed destination |
| `FR-EXP-006` | P1 | `reports-and-backup` + `stock-ledger` | Offcut QR labels — sheet layout, fallback text, opaque payload; QR identity and scanning |
| `FR-EXP-007` | P1 | `reports-and-backup` | `reports-and-backup` — Offcut QR labels — sheet layout, fallback text, opaque payload |
| `FR-EXP-008` | P1 | `reports-and-backup` + `workshop-experience` | Backup health and the local-data warning; Every settings preference changes something observable |
| `FR-EXP-009` | P2 | `reports-and-backup` | Deferred — thermal printing, merge, and cloud (the *direct driver* half is refused, per the brief's own §2.2) |

## C.7 Monetization and entitlements (brief §5.7)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-BILL-001` | P0 | `pro-unlock` | `pro-unlock` — One non-consumable product, one permanent entitlement |
| `FR-BILL-002` | P0 | `pro-unlock` | `pro-unlock` — Unlock only on a verified PURCHASED state |
| `FR-BILL-003` | P0 | `pro-unlock` | `pro-unlock` — Unlock only on a verified PURCHASED state (the full state matrix) |
| `FR-BILL-004` | P0 | `pro-unlock` | `pro-unlock` — Restore from the current Play account, with no app account |
| `FR-BILL-005` | P0 | `pro-unlock` | `pro-unlock` — An unverifiable entitlement never touches the notebook |
| `FR-BILL-006` | P0 | `pro-unlock` | `pro-unlock` — Unlock only on a verified PURCHASED state (acknowledgement lifecycle) |
| `FR-BILL-007` | P1 | `pro-unlock` | `pro-unlock` — The price on screen is the store's localised price |
| `FR-BILL-008` | P1 | `pro-unlock` | `pro-unlock` — Payment is asked for after the first useful result · The paywall sells the workflow, never a saving |

## C.8 Privacy, reliability and settings (brief §5.8)

| Brief id | Prio | Owner | Where |
|---|---|---|---|
| `FR-SET-001` | P0 | `workshop-experience` | `workshop-experience` — The notebook is local, and the app says so everywhere it matters |
| `FR-SET-002` | P0 | `workshop-experience` | `workshop-experience` — The notebook is local, and the app says so everywhere it matters (no analytics, ads or telemetry) |
| `FR-SET-003` | P0 | `workshop-experience` + `pro-unlock` | The notebook is local…; An unverifiable entitlement never touches the notebook |
| `FR-SET-004` | P0 | `workshop-experience` | `workshop-experience` — The notebook is local, and the app says so everywhere it matters · First launch opens on a useful shop, not a wizard |
| `FR-SET-005` | P0 | `workshop-experience` | `workshop-experience` — Every settings preference changes something observable |
| `FR-SET-006` | P1 | `workshop-experience` | `workshop-experience` — Data export and delete are guarded, and delete is never one tap |
| `FR-SET-007` | P1 | `workshop-experience` + `pro-unlock` | The privacy policy is reachable inside the app; Billing's data consequences are declared, not assumed away |

---

## C.9 Measurement and arithmetic (brief §6.1–6.7)

These are not `FR-*` ids; they are the arithmetic laws. All are owned by `cut-planning` and stated
once in annex A §A.3–A.4.

| Brief section | Obligation | Where |
|---|---|---|
| §6.1 | integer arithmetic authoritative; no Float/Double; exact inch⇄nm; no silent overflow | `cut-planning` — One exact integer measurement profile, with limits that refuse |
| §6.2 | all input formats; ambiguous input refused; raw text preserved; unit change converts value not dimension; precision is display-only | `cut-planning` — Length parsing preserves the user's text until accepted |
| §6.3 | kerf modelled as a real cost; one convention for optimizer/validator/diagram/steps/totals/PDF/reconciliation; trim per end; no hidden default kerf; zero kerf explicit | `cut-planning` — One kerf and end-trim model for every consumer · annex A §A.4 |
| §6.4 | compatibility by spec id, not length or free-form name | `cut-planning` — Compatibility is a material specification identity |
| §6.5 | balance equation, non-negative, no float epsilon | annex A §A.4 (equation + two cases + two worked examples) |
| §6.6 | truthful solution labels; deterministic order; unplaced explanation; progress/cancel; cost only when comparable; no overpromised savings | `cut-planning` — Deterministic solver strategy and honest status labels · Objectives compare cost only when cost is comparable |
| §6.7 | the 14-bullet test corpus | `cut-planning` — The engine test corpus is a required fixture list (`CT-01`…`CT-25`) |

## C.10 Architecture, performance, platform (brief §8)

| Brief section | Obligation | Where |
|---|---|---|
| §8.1–8.2 | Kotlin/Compose/Room/DataStore/ViewModel; layered responsibilities; domain has no Android dependency | annex A §A.13; `design.md` § Architecture (package layers + `verifyDomainPurity`); `cut-planning` — Pure planning boundary |
| §8.3 | required entities | annex A §A.6 (field-level) |
| §8.4 | Room source of truth; one transaction; FK integrity; schema versioning + migrations; snapshot reads; ledger not counters; correction semantics | `stock-ledger` — Ledger-only mutation and derived balances · Corrections and reversals — history is never edited · annex A §A.8 |
| §8.5 | offline-first; camera only on Scan; SAF for files; merged-manifest audit; truthful Data safety | `workshop-experience` — The notebook is local, and the app says so everywhere it matters · `reports-and-backup` — File naming, the system pickers, and a failed destination · annex A §A.12 |
| §8.6 | backup format as a product feature; manifest; no tokens/identifiers; temp model then one transaction; future schema refused; merge not implemented unless specified; system pickers | `reports-and-backup` — JSON notebook backup — manifest, contents, exclusions · Restore validates a temporary model, then replaces in one transaction · Backup schema versioning and the exact refusal |
| §8.7 | one-time product; store price; every state; acknowledge per lifecycle; reinstall/restore/offline/account-mismatch tests; single `isPro` policy; no fake billing or always-Pro | `pro-unlock` — One entitlement policy answers every Pro question · Unlock only on a verified PURCHASED state · Release criteria are a billed test matrix |
| §8.8 | off-thread; progress + cancel; mid-range device; no re-optimize on recomposition; debounce; stable keys; process death at every stage; no analytics SDK | `workshop-experience` — Performance and reliability are promised behaviour, measured on a mid-range phone · `cut-ticket-execution` — Interruption, process death and restart lose nothing but a half-typed field · `cut-planning` — Deterministic solver strategy and honest status labels |
| §8.9 | target API verified live before submission | `workshop-experience` — Platform targets are declared and re-verified before submission · `tasks.md` §8.6 |

## C.11 User interface (brief §7)

**Ownership rule** (annex A §A.16): `workshop-experience` owns the *presentation* of every §7 section;
the capability that owns the *behaviour* behind a section owns that behaviour. Two rows below are
therefore single-owner by exception: §7.9 (shop mode) belongs to `cut-ticket-execution` in full,
because it is a whole surface with its own theme overlay rather than a re-skin; and §7.5–7.7 split —
`job-workbook` owns the rules, `workshop-experience` owns the rendering. Every row names the half it
means, so a reader cannot cite this table as a reason to implement a rule in a composable.

| Brief section | Obligation | Where |
|---|---|---|
| §7.1 | workshop-instrument feel; listed avoid-list | `workshop-experience` — The visual identity is declared before the UI is styled · annex A §A.11 |
| §7.2 | tokens: surfaces, accent, semantic colours, dividers, typography, 4/8/12/16/24 rhythm, 48 dp, dark mode, never colour alone | annex A §A.11 (declared values); `workshop-experience` — The visual identity is declared before the UI is styled · Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status |
| §7.3 | exactly five primary destinations; job workflow contextual; primary actions per screen; shop mode prioritisation | `workshop-experience` — Exactly five primary destinations, hosted by Navigation 3 · The job workflow is contextual and Back never destroys work · annex A §A.9 |
| §7.4 | Home order and empty-database honesty | `workshop-experience` — Home is a status board with no invented numbers |
| §7.5 | compact job list rows, filters, actions, delete secondary, empty/no-results | `workshop-experience` — The jobs list is compact, searchable and slow to destroy |
| §7.6 | parts entry layout, expansion, inline validation, keyboard that accepts fractions | `workshop-experience` — Parts entry keeps rows readable, and the keyboard accepts fractions |
| §7.7 | three visually distinct stock groups | `workshop-experience` — Stock and material selection makes three groups impossible to confuse |
| §7.8 | plan summary + per-bar sections + warnings | `workshop-experience` — The plan screen presents the computed plan and never recomputes it |
| §7.9 | shop mode behaviour | `cut-ticket-execution` — Shop / saw mode — high contrast, one step, no delay |
| §7.10 | inventory list first, filters, scan first-class, batch vs single forms | `workshop-experience` — Inventory presents the ledger as a searchable list · `stock-ledger` — Stocktake mode |
| §7.11 | PDF as a work document; content order; greyscale; non-certification note | `reports-and-backup` — Cutting report — content and fixed order · Report page format — US Letter, monochrome, greyscale-legible |
| §7.12 | microcopy: literal workshop terms; the four good and four bad examples | `workshop-experience` — Microcopy states only what is true (the exact examples become fixture copy) |

## C.12 Acceptance criteria (brief §11) — every checkbox

### C.12.1 Core workflow (11.1)

| # | Criterion | Owner |
|---:|---|---|
| 1 | No account, can create a job | `workshop-experience` — First launch opens on a useful shop, not a wizard · `job-workbook` — A job is created from a real customer job |
| 2 | Save/close/reopen/edit without losing input | `job-workbook` — Auto-save with a visible draft state · `cut-ticket-execution` — Interruption, process death and restart lose nothing but a half-typed field |
| 3 | Multiple lengths/quantities with fractional inches | `cut-planning` — Length parsing preserves the user's text until accepted · `workshop-experience` — Parts entry keeps rows readable, and the keyboard accepts fractions |
| 4 | Kerf and trim visible before calculating | `cut-planning` — One kerf and end-trim model for every consumer · `workshop-experience` — Every settings preference changes something observable |
| 5 | Feasible plan or explicit unplaced; validator checks | `cut-planning` — PlanValidator independently re-checks every bar · Every unplaced part carries one closed-set reason |
| 6 | Every bar balances exactly in internal units | annex A §A.4; `cut-planning` — PlanValidator independently re-checks every bar · The engine test corpus is a required fixture list |
| 7 | Incompatible stock never auto-assigned | `cut-planning` — Compatibility is a material specification identity |
| 8 | Editing parts/stock/settings makes the plan stale and blocks execution | `cut-planning` — A plan revision is versioned and can go stale · `cut-ticket-execution` — Execution starts only from a saved, current plan revision |
| 9 | Start a ticket, complete steps, resume after process death | `cut-ticket-execution` — Interruption, process death and restart lose nothing but a half-typed field |
| 10 | Skipped/problem unresolved and not counted | `cut-ticket-execution` — Step status semantics — only Completed is a produced piece |
| 11 | Reconciliation updates stock once; double tap not twice | `stock-ledger` — Atomic, idempotent reconciliation |
| 12 | Measured offcut created, labelled, found by QR, used in a second job | `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length · QR identity and scanning · `reports-and-backup` — Offcut QR labels — sheet layout, fallback text, opaque payload · `tasks.md` §7.3 |
| 13 | Scrap not plannable unless reclassified | `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length · Movement semantics for the closed set (reclassification) |
| 14 | PDF and in-app plan agree on dimensions, sequence, warnings | `reports-and-backup` — An export is a read-only projection of one saved plan revision |
| 15 | JSON backup round trip preserves everything | `reports-and-backup` — JSON notebook backup — manifest, contents, exclusions |
| 16 | Invalid restore/import never partially overwrites | `reports-and-backup` — Restore validates a temporary model, then replaces in one transaction · `job-workbook` — Paste list — documented format, preview, all-or-nothing · CSV import — mapping, preview, explicit confirmation |
| 17 | All core workflows in airplane mode | `workshop-experience` — The notebook is local, and the app says so everywhere it matters · `tasks.md` §7.3 |

### C.12.2 Monetization (11.2)

| # | Criterion | Owner |
|---:|---|---|
| 1 | Free user executes and inspects a complete calculation before purchase | `pro-unlock` — The free / Pro boundary is annex A §A.10, expressed as policy calls · Payment is asked for after the first useful result |
| 2 | Price read from Play | `pro-unlock` — The price on screen is the store's localised price |
| 3 | Pending does not unlock | `pro-unlock` — Unlock only on a verified PURCHASED state |
| 4 | Completed purchase unlocks after required acknowledgement | `pro-unlock` — Unlock only on a verified PURCHASED state (acknowledge requirement) |
| 5 | Restore works after reinstall | `pro-unlock` — Restore from the current Play account, with no app account |
| 6 | No subscription product exists | `pro-unlock` — One non-consumable product, one permanent entitlement · `tasks.md` §8.7 |
| 7 | Billing failure does not block jobs or offline use | `pro-unlock` — An unverifiable entitlement never touches the notebook |

### C.12.3 UI/UX (11.3)

| # | Criterion | Owner |
|---:|---|---|
| 1 | Main actions one-handed on a common phone | `workshop-experience` — Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status |
| 2 | 48 dp targets | same |
| 3 | Dimensions legible at standard and increased font size | same (≥ 200 % type) |
| 4 | Status not by colour alone | annex A §A.5; `workshop-experience` — Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status |
| 5 | Every screen has loading/empty/error/stale states | `workshop-experience` — Every screen ships empty, loading, error, stale and success states |
| 6 | Destructive actions guarded | `workshop-experience` — Data export and delete are guarded, and delete is never one tap · `job-workbook` — Archive preserves reading; delete is destructive and named |
| 7 | Keyboard entry and paste/import without focus jumps or lost values | `workshop-experience` — Parts entry keeps rows readable, and the keyboard accepts fractions · `job-workbook` — Paste list — documented format, preview, all-or-nothing · CSV import — mapping, preview, explicit confirmation |
| 8 | PDF legible in greyscale on a letter page | `reports-and-backup` — Report page format — US Letter, monochrome, greyscale-legible |

### C.12.4 Performance and reliability (11.4)

| # | Criterion | Owner |
|---:|---|---|
| 1 | Long optimization never freezes the UI thread | `cut-planning` — Deterministic solver strategy and honest status labels · `workshop-experience` — Performance and reliability are promised behaviour, measured on a mid-range phone |
| 2 | Cancellation respected; partial result not presented as complete | `cut-planning` — Deterministic solver strategy and honest status labels |
| 3 | Baseline corpus: small exact + larger realistic | `cut-planning` — The engine test corpus is a required fixture list |
| 4 | Migrations tested from each released schema fixture | `tasks.md` §4.1; `reports-and-backup` — Backup schema versioning and the exact refusal |
| 5 | No critical crash, data loss, double deduction or dimension mismatch open | `tasks.md` §7.5 release-gate checklist; `workshop-experience` — Failure is presented calmly, and nothing is destroyed by it |

## C.13 Required error states (brief §10.3) — every row

| # | Error | Owner |
|---:|---|---|
| 1 | Part length invalid or unparsable | `cut-planning` — Length parsing preserves the user's text until accepted |
| 2 | Quantity missing/out of range | `job-workbook` — Part validation, limits and the duplicate-label warning |
| 3 | Stock too short or no compatible stock | `cut-planning` — Every unplaced part carries one closed-set reason · `stock-ledger` — Inventory list, filters, history and shortfall |
| 4 | Unplaced parts remain | `cut-planning`; `cut-ticket-execution` — A job is not complete while requested parts are unresolved |
| 5 | Optimization cancelled or failed | `cut-planning` — Deterministic solver strategy and honest status labels |
| 6 | Plan stale after job/inventory/settings edit | `cut-planning` — A plan revision is versioned and can go stale · `cut-ticket-execution` — A revision that stops being current ends the execution without writing stock |
| 7 | Material spec mismatch | `cut-planning` — Compatibility is a material specification identity |
| 8 | Duplicate import rows / invalid CSV columns | `job-workbook` — Paste list — documented format, preview, all-or-nothing · CSV import — mapping, preview, explicit confirmation |
| 9 | Export could not be created or destination failed | `reports-and-backup` — File naming, the system pickers, and a failed destination |
| 10 | Restore backup failed validation | `reports-and-backup` — Restore validates a temporary model, then replaces in one transaction |
| 11 | Unknown QR code or record no longer exists | `stock-ledger` — QR identity and scanning |
| 12 | Camera permission denied | `stock-ledger` — QR identity and scanning (manual-ID fallback, no repeat prompt) |
| 13 | Billing unavailable / pending / cancelled / already owned / not restored | `pro-unlock` — Unlock only on a verified PURCHASED state · An unverifiable entitlement never touches the notebook |
| 14 | Reconciliation prevented because inventory changed since snapshot | `stock-ledger` — Atomic, idempotent reconciliation · `cut-ticket-execution` — A failed completion changes nothing and says so calmly |
| 15 | Database migration or persistence error | `workshop-experience` — Failure is presented calmly, and nothing is destroyed by it · `tasks.md` §4.1 |

**Plus** the brief's own rule above the list: no raw stack traces to users, no private data in logs
– `workshop-experience` — Failure is presented calmly, and nothing is destroyed by it.

## C.14 Recovery requirements (brief §10.4)

| Obligation | Owner |
|---|---|
| An optimization exception must not destroy the input job | `cut-planning` — Pure planning boundary (a pure function writes nothing) |
| A failed PDF/export must not affect job or inventory | `reports-and-backup` — File naming, the system pickers, and a failed destination |
| A failed reconciliation rolls back all inventory changes | `stock-ledger` — Atomic, idempotent reconciliation · `cut-ticket-execution` — A failed completion changes nothing and says so calmly |
| An invalid backup does not alter current data | `reports-and-backup` — Restore validates a temporary model, then replaces in one transaction |
| A failed restore does not erase jobs or show a destructive paywall | `pro-unlock` — An unverifiable entitlement never touches the notebook |
| Destructive actions confirm; history is archived/reversed, not hard-deleted | `job-workbook` — Archive preserves reading; delete is destructive and named · `workshop-experience` — Data export and delete are guarded, and delete is never one tap |

## C.15 The never-list (brief §13.6)

| # | Never | Enforced by |
|---:|---|---|
| 1 | Claim exact/proven-optimal unless proven | `cut-planning` — Deterministic solver strategy and honest status labels · Claim discipline and deferred scope |
| 2 | Make up performance or revenue metrics | `workshop-experience` — Microcopy states only what is true · `pro-unlock` — The free / Pro boundary is annex A §A.10, expressed as policy calls · `tasks.md` copy review |
| 3 | Assume a competitor lacks a feature without hands-on verification | annex A §DEV-003; `tasks.md` benchmark task |
| 4 | Auto-delete, merge or change stock records silently | `stock-ledger` — Ledger-only mutation and derived balances · Corrections and reversals — history is never edited |
| 5 | Turn lifetime into subscriptions | `pro-unlock` — One non-consumable product, one permanent entitlement · `tasks.md` console check |
| 6 | Mark generated remnants available without operator confirmation | `stock-ledger` — Remainder disposition after a completed job |
| 7 | Round measurements invisibly | `cut-planning` — One exact integer measurement profile, with limits that refuse |
| 8 | Silently drop unplaced parts from a result or report | `cut-planning` — Every unplaced part carries one closed-set reason · `reports-and-backup` — Warnings and unplaced parts precede every bar; nothing hides below the fold |
| 9 | Change public naming without a collision check | annex A §A.1; `tasks.md` naming gate |

## C.16 Additions this change makes (annex A §A.14)

Not in the brief. Each is additive, and each has an owner so it cannot quietly disappear.

| Id | Addition | Owner |
|---|---|---|
| `ADD-001` | Stocktake mode | `stock-ledger` — Stocktake mode |
| `ADD-002` | Share cut ticket as plain text | `reports-and-backup` — Free exports are usable; Pro exports are complete |
| `ADD-003` | Job material summary with labelled cost basis | `reports-and-backup` — Cutting report — content and fixed order |
| `ADD-004` | Minimum reusable length + scrap prompt | `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length |
| `ADD-005` | Global search | `workshop-experience` — Home is a status board with no invented numbers (the global-search entry is specified there without its `ADD-005` id; see §C.18.5) |
| `ADD-006` | Scan → act shortcuts | `stock-ledger` — Scan → act shortcuts |
| `ADD-007` | Persisted large-type shop mode | `cut-ticket-execution` — Shop / saw mode — high contrast, one step, no delay · `workshop-experience` — Every settings preference changes something observable |
| `ADD-008` | Backup health | `reports-and-backup` — Backup health and the local-data warning |
| `ADD-009` | Offcut measured-entry flow, text-only (no photo) | `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length (the id is not cited in the spec text — §C.18.5) |
| `ADD-010` | Close-out with recorded shortfall | `cut-ticket-execution` — A job is not complete while requested parts are unresolved |

`ADD-009` is an active addition, not a withdrawn one: it adds the offcut measured-entry flow (numeric
keypad + explicit confirmation) and **explicitly refuses** photographing stock, which the brief's
out-of-scope list and `FR-JOB-013` both refuse. It is carried by `stock-ledger` — Offcut lifecycle,
required fields and minimum reusable length — without the id in the spec text, the same
traceability gap as `ADD-005`.

## C.17 The brief's own out-of-scope list (brief §2.2)

Every bullet, and the requirement that makes it a refusal rather than an omission:

| Out of scope | Enforced as |
|---|---|
| 2D sheet nesting / plywood / glass / CNC polygon nesting | `cut-planning` — Claim discipline and deferred scope (no 2D geometry, no such UI noun) |
| CAD, CAM, G-code, machine control, certified output | `cut-planning` — Claim discipline and deferred scope · `reports-and-backup` — Cutting report — content and fixed order (the non-certification note) |
| ERP/MRP, accounting, tax, invoicing, payroll, time tracking, CRM | `job-workbook` — A job is created from a real customer job (the customer is a text reference, not a CRM record) |
| Supplier ordering, price sync, online catalogues, customer payment collection | `job-workbook` — Stock options are purchasable options, not stock on hand (local prices only) |
| Multi-user realtime, cloud sync, web dashboard, server backend | `workshop-experience` — The notebook is local, and the app says so everywhere it matters |
| AI measurements, image-to-cut-list, chatbot | `cut-planning` — Claim discipline and deferred scope (no such capability in any spec) |
| Bluetooth thermal printers, drivers, universal printer guarantee | `reports-and-backup` — Deferred — thermal printing, merge, and cloud (PDF only; brief §2.2 forbids the promise) |
| Non-configurable material engineering allowances | `cut-planning` — One kerf and end-trim model for every consumer (kerf and trim are user values only) |
| Arbitrary angled/miter cuts | `cut-planning` — Claim discipline and deferred scope (`FR-OPT-016` deferred) |

## C.18 Gaps and honest limits of this matrix

1. **A row proves an owner exists, not that the code does.** This file is a specification
   traceability record. `node scripts/verify.mjs --slot barstock` and the device run are what prove
   the build; `tasks.md` names both.
2. **`DEFERRED` rows are the brief's own P2 items**, labelled with the brief's words and a trigger.
   A later change that advances one must cite this row.
3. **`OUT` rows are the brief's §2.2 list**, not a scope decision made here.
4. **Requirement titles in this file are the specs' own.** When a spec is renamed, this matrix must
   be renamed with it, and the check is not a reading but a program:
   `node scripts/check-annex-traceability.mjs` reads every citation in every row against the
   `### Requirement:` lines of the spec it names and exits non-zero on a title that no longer exists.
   It checked 235 citations in this file on 2026-10-23. Its honest limit: it proves a citation names
   a requirement that exists, not that the requirement covers the brief sentence citing it — a
   wrong-but-real title passes, and that judgement stays human.
5. **The seven specs are reconciled as of this pass**: every requirement title in this file was read
   back from the spec it names by the check above, and the `FR-*` sweep returns 86 of 86. Two
   additions are specified without their id in the spec text — `ADD-005` (global search, a Home
   element in `workshop-experience`) and `ADD-009` (text-only offcut measured entry, in
   `stock-ledger`). Both are labelled here so the gap is visible rather than implied.
6. **An ownership conflict was found by a spec author and resolved in annex A §A.16, not here.** That
   table listed §7.9 under both `cut-ticket-execution` and `workshop-experience`, and §7.5–7.7 under
   both `job-workbook` and `workshop-experience`. The fix states the presentation/behaviour split as a
   rule and adds a "does not own" column, because two specs each citing the same brief section is how a
   domain rule ends up implemented inside a composable with no gate noticing.
7. **`FR-EXP-009` is split deliberately**: the *printer-driver* half is refused (`reports-and-backup` —
   Deferred — thermal printing, merge, and cloud) while the *thermal output* half stays deferred.
   The "QR is a local identifier, not a printer contract" half is carried by `reports-and-backup` —
   Offcut QR labels — sheet layout, fallback text, opaque payload. The brief's P2 item is about
   drivers, not about PDF labels, so this is not a scope reduction.
