# Cut planning

## Purpose

Turn a job's parts and the stock on hand into one auditable, executable cut plan: every part placed exactly
its requested quantity or explicitly unplaced with a reason, every bar balancing in integer nanometres,
every number traceable to one kerf model — brief §0.5 #1 and #2, under §0.4's ban on unprovable claims.
The capability is pure domain Kotlin, owning the planner, validator, versioned revision and staleness rules.

| Source | Ids / sections owned here |
|---|---|
| Brief §5.4 | `FR-OPT-001` … `FR-OPT-017` (all seventeen) |
| Brief §5.2 | `FR-MAT-003` only |
| Brief §5.1 | `FR-JOB-008` only |
| Brief §6 | §6.1–§6.7 in full, including the balance invariant |
| Brief §0.5 | principles 1–4, 8, 10 |
| Brief §10.3 | the planning-owned error states |
| Brief §11.1 | balance, compatibility, staleness, validator, unplaced rows |
| Brief §13.6 | every "never" touching planning |

Everything else belongs to `job-workbook`, `stock-ledger`, `cut-ticket-execution`,
`reports-and-backup`, `pro-unlock` or `workshop-experience` per annex A §A.16, and is cited, never
restated.

## Normative decisions

Binding inputs, not background. Where this spec and annex A differ, **annex A wins** (annex A §A.0).

| Decision | Where | Fixes here |
|---|---|---|
| Length is one exact integer `Nm`; money is `Long` cents | annex A §A.3 | the only authoritative dimension and cost types |
| One kerf/end-trim model, one balance equation | annex A §A.4 | the single definition used by solver, validator, diagram, step list, totals, PDF, reconciliation |
| Closed enums, no free-form status strings | annex A §A.5 | `SolverStatus`, `Objective`, `PlanState`; `RemainderDisposition` is not this capability's — annex A §A.5 keeps it on `ExecutionBarOutcome` only |
| Entity and field names | annex A §A.6 | `PlanRevision`, `PlanBar`, `Part`, `MaterialSpec`, `StockOption`, `InventoryBatch`, `StockPiece` |
| Optimizer contract, strategy, proof rule, determinism | annex A §A.7 | solver behaviour, labels, cancellation, validator separation |
| Parsing grammar and the four precision values | annex A §A.3 | accepted input forms and display precision |

Inherited: no `Float`/`Double` authoritative value; no duplicated kerf/trim logic in a renderer, PDF or
optimizer (brief §13.3); every user-visible string is a resource with `en-US` and `ru-RU` (annex A §A.1).

## ADDED Requirements

### Requirement: Pure planning boundary (FR-OPT-001, FR-OPT-002)

The engine SHALL be a pure Kotlin boundary with exactly the annex A §A.7 signature
(`plan(input: PlanInput, limits: SolverLimits, progress: (Progress) -> Unit): PlanResult`), and `domain/`
SHALL NOT import `android.*`, `androidx.compose.*`, Room or Billing types (annex A §A.13).

`PlanInput` SHALL be a **consistent snapshot only**: job id; parts (`partId`, `materialSpecId`, `label`,
`requestedNm`, `quantity`); stock candidates typed as on-hand batch, on-hand piece/offcut or purchase
option (`sourceId`, `materialSpecId`, `lengthNm`, `quantityAvailable`, optional `unitPriceCents` /
`costBasisCents`, location); `kerfNm`; `trimStartNm`; `trimEndNm`; `precision`; `objective`;
`minReusableNm`; the compatibility groups in force; and an opaque `inventoryVersion` token. It SHALL NOT
read the database, a clock, a locale or a device during a run. Planning SHALL NOT write — no stock
movement, no `quantityOnHand`, no revision, no file (brief §0.5 #4, `FR-STK-007`); a `PlanResult` is a
value computation whose only effect is the progress callback.

**Purchase options are planning candidates, never executable stock** (annex A §A.7, annex D §D2-a). A
`StockOption` SHALL be admitted to the snapshot as a candidate whose `sourceKind` is `PURCHASE_OPTION`,
and a `PlanResult` MAY carry bars sourced from one; every such bar SHALL be labelled `to buy` on the
plan screen, in the step summary and in the PDF. A purchase-option candidate SHALL NOT be on-hand
stock: it SHALL NOT count towards `existingBarCount`, `existingLengthConsumedNm`, any availability
projection or any on-hand total, and it SHALL NOT be reserved or consumed by any path. A revision
carrying **even one** `PURCHASE_OPTION` bar SHALL block execution start; that refusal, its
`Receive stock` remedy and the recalculation that follows are `specs/cut-ticket-execution`'s
`Execution starts only from a saved, current plan revision`. The engine SHALL NOT substitute another
source for a purchase bar, drop a purchase bar silently, or present a purchase plan as executable.

**The candidate set is this job's, not the shelf's** (annex A §A.19.1, §A.19.4, §A.19.6, annex D
§D2-b, §D2-d). The snapshot SHALL be **one consistent Room read**: the candidate rows, their usable
quantities and the `inventoryVersion` token SHALL belong to the same committed state. Candidate
eligibility SHALL be computed for **this** job — a batch's usable quantity is its physical on-hand
minus `activeReservedQuantity` (annex A §A.19.1), so a batch with none left is not a candidate; a
tracked piece held by an `ACTIVE` reservation belonging to **another** job is not a candidate; and a
piece held by **this** job's own manual reservation (annex D §D2-b) **is** a candidate, labelled
`reserved for this job` on the plan screen and in the PDF. The snapshot SHALL be taken for the run and
SHALL NOT be a snapshot carried over from an earlier preview: a snapshot that cannot be tied to a single
committed state SHALL be re-read before solving and never solved, and no result SHALL be validated
against a snapshot other than the one it solved.

#### Scenario: No write on preview
- **WHEN** the engine plans a job that consumes three on-hand bars
- **THEN** no stock movement exists, no persisted balance changed, and only a `PlanResult` was returned

#### Scenario: Snapshot is the only truth
- **WHEN** the database inventory changes during a run
- **THEN** the run continues against its snapshot and the result names the `inventoryVersion` it used

#### Scenario: A purchase bar appears in the result, labelled to buy
- **WHEN** two requested parts have no on-hand candidate and an active `StockOption` covers them
- **THEN** the result places them on a `PURCHASE_OPTION` bar labelled `to buy`, no on-hand total counts that bar, and the revision is not executable until the material is received

#### Scenario: Receipt and recalculation plan the same parts from physical stock
- **WHEN** the operator receives that material, the receipt advances the stock version, and the job is re-planned against the then-current physical candidates
- **THEN** the same parts plan from on-hand sources, the new revision carries no purchase bar, and only that revision can start a ticket

#### Scenario: Another job's reservation is not a candidate
- **WHEN** the only compatible piece is held by another job's `ACTIVE` reservation and this job is planned
- **THEN** that piece is absent from the snapshot, no bar is built on it, and the part is unplaced with `NO_COMPATIBLE_STOCK` naming that reservation

#### Scenario: This job's own reservation is a candidate, and it says so
- **WHEN** the operator reserved one tracked offcut for this job from a scan and then plans the job
- **THEN** the piece is a candidate labelled `reserved for this job`, and the bar using it starts without a second reservation

#### Scenario: A snapshot that is not one read is refused
- **WHEN** the candidate rows and the `inventoryVersion` token cannot be tied to a single committed state
- **THEN** the run is refused before solving, the snapshot is re-read, and no revision is saved from the inconsistent read

### Requirement: One exact integer measurement profile, with limits that refuse (brief §6.1, §6.2)

Every dimension the capability stores, compares, sums or returns SHALL be `Nm`, using annex A §A.3's
constants imported from one place — never restated in a second module. Conversion SHALL occur at exactly
two boundaries, the parser and the display formatter, never inside solver, validator or totals.
`Float`/`Double` SHALL NOT be authoritative for any length, kerf, trim, remainder, threshold or cost;
floating point MAY appear only in rendering and test oracles, and a test SHALL fail if a non-integer
length type reaches the engine's public API. Annex A §A.3's limits SHALL be enforced before solving
(quantity `1…999`, ≤ 500 part rows, ≤ 2000 part instances, ≤ 500 candidate pieces, the supported range),
and an exceeded limit SHALL be a readable refusal naming the limit and observed count — never a clamp, a
truncated row set or a silent partial solve (brief §0.5 #2).
#### Scenario: Fraction is exact
- **WHEN** the user enters `37 3/8`
- **THEN** the stored value is the exact annex A integer and re-formatting at `SIXTY_FOURTH` reproduces `37 3/8`

#### Scenario: Bounds refuse instead of clamping
- **WHEN** a length parses above 60 ft, or a job carries 2001 instances or 501 candidate pieces
- **THEN** the refusal names the bound and no clamped value or partial solve is produced

### Requirement: Length parsing preserves the user's text until accepted (brief §6.2)

The parser SHALL accept exactly the annex A §A.3 v1 grammar — `37.375`, `37 3/8`, `37-3/8`, `3/8`,
`3' 1-1/2"`, `3ft 1.5in`, `950 mm`, `95 cm`, `9.5 m` — with whitespace variation accepted and the active
unit always visible (brief §0.5 #3). It SHALL return `Accepted(Nm, normalisedText)` or
`Rejected(ParseError)`, where `ParseError` names the field, the raw text unchanged, and one reason:
`EMPTY`, `UNPARSABLE`, `ZERO_OR_NEGATIVE`, `EXCEEDS_MAX`, `AMBIGUOUS_UNIT`. The raw text SHALL remain until
the user accepts normalisation; a rejection SHALL NOT replace, coerce or guess a value (brief §6.2). A
unit change SHALL convert the stored physical value, never the dimension. Display precision is a display
property (annex A §A.3): a value not representable at the selected precision SHALL show as the exact
decimal with a `not exact at 1/16"` marker, never rounded to a different physical length.
#### Scenario: Raw text survives a rejection
- **WHEN** the user types `3/0` and the parser rejects it
- **THEN** the field still shows `3/0`, the error names the field, and nothing was stored

#### Scenario: Ambiguity is never guessed
- **WHEN** the input's unit cannot be determined from its text and the active unit
- **THEN** the result is `AMBIGUOUS_UNIT` with the supported examples, and no `Nm` value is produced

### Requirement: One kerf and end-trim model for every consumer (FR-OPT-004, FR-OPT-005)

There SHALL be exactly one `KerfModel` implementing annex A §A.4; solver, `PlanValidator`, diagram, step
list, totals, PDF and reconciliation SHALL each consume it, and none SHALL compute a kerf, trim or cut
count of its own (brief §6.3, §13.3). Kerf SHALL be per cut and visible; trim SHALL be per end
(`trimStartNm`, `trimEndNm`), "disabled" shown as zero rather than hidden, and a non-zero trim is one cut
consuming one kerf. Zero kerf is legal only as an explicit assumption printed as `Kerf: 0` with the brief
§7.12 sentence; there is no universal default kerf (annex A §A.4). The balance invariant is annex A
§A.4's, quoted only so a test can name it:

```
L = tS + tE + Σpᵢ + (cutCount · k) + r        (all in Nm, all terms ≥ 0)
```

`cutCount` SHALL be re-derived from the **ordered** step list by the annex A §A.4 rules
(`trimCuts + max(0, n − 1)` when `r = 0`, `trimCuts + n` when `r > 0`), never from a stored solver value,
and the remainder case SHALL win when both cases hold. **The number and model are stated per bar, not left
to inference** (`FR-OPT-004`): each `PlanBar` SHALL expose its re-derived `cutCount`, and the plan screen,
the cut ticket and the PDF SHALL each state that bar's cut count and kerf arithmetic in one line — e.g.
`3 cuts × 0.125 in = 0.375 in` — beside the trim and the remainder, so an operator can check the saw
setup against a number instead of counting the drawn segments. A bar whose `cutCount` is `0` SHALL say so
(`no cut — part equals the stock length`) rather than printing `0 × kerf`.
#### Scenario: The annex worked example reproduces exactly
- **WHEN** `L = 240 in`, `k = 0.125 in`, no trim, parts `60 + 60 + 60` are planned
- **THEN** the bar charges `0.375 in` of kerf and yields a `59 5/8 in` remainder, exact at `SIXTY_FOURTH`

#### Scenario: A full-length part needs no cut
- **WHEN** one part equals the stock length exactly with no trim and non-zero kerf
- **THEN** the exact case holds with `cutCount = 0` and zero kerf is charged

#### Scenario: Zero kerf is stated, not implied
- **WHEN** the job's kerf is zero
- **THEN** the plan screen, cut ticket and PDF each print `Kerf: 0` with the brief §7.12 sentence

### Requirement: Compatibility is a material specification identity (FR-OPT-003, FR-MAT-003)

A stock candidate SHALL be assignable to a part only when its `materialSpecId` equals the part's, or when
an explicit shared compatibility group contains both, with the group's asserted equal attributes
recorded. Length, a free-form display name, a supplier string or a matching profile description SHALL NOT
establish compatibility (brief §6.4). Every `PlanBar` SHALL record the admitting rule — `SAME_SPEC` or
`SHARED_GROUP(<groupId>)` — and the plan screen and PDF SHALL show it per bar, so no assignment is
silently cross-spec (brief §6.4: the rule must be "explicit and visible in the job"). A shared group
SHALL be a persisted record (id, members, asserted equal attributes, createdAt, note), never inferred
from field equality.
#### Scenario: Same dimensions, different material, never mixed
- **WHEN** a job needs 1.5-inch aluminium tube and the only on-hand 1.5-inch stock is steel pipe
- **THEN** no steel bar is assigned and the aluminium parts are unplaced with a compatibility reason

#### Scenario: An explicit group admits the assignment
- **WHEN** the user creates a shared group containing both specs and re-plans
- **THEN** the bar validates, its `PlanBar` records `SHARED_GROUP(<groupId>)`, and plan and PDF show that rule

### Requirement: Deterministic solver strategy and honest status labels (FR-OPT-009, FR-OPT-011)

The solver SHALL run off the main thread, report progress and honour cancellation. Strategy, proof rule
and determinism duty are annex A §A.7's; this requirement fixes only what the annex leaves to engine
configuration:

1. **Exact search** — branch and bound, attempted only at ≤ 5 distinct part lengths, ≤ 3 candidate bars
   and ≤ 12 part instances (`DEC-cut-01`), still subject to the node budget; pruning SHALL occur **only**
   on a proven admissible lower bound (remaining part length plus the minimum mandatory kerf and trim the
   annex A §A.4 model requires), never on a heuristic estimate.
2. **Best-fit-decreasing** otherwise, over source bars ordered by the annex A §A.7 tie-breakers (existing
   shop stock before purchase; longer offcuts before shorter; fewer distinct source bars; stable stock
   id), with part ordering from `DEC-cut-03`.
3. **Budgets** — `SolverLimits(nodeBudget, timeCeilingMs, progressIntervalMs)` is recorded in the snapshot
   and hashed into `inputDigest` (`DEC-cut-02`); exceeding the node budget during exact search yields
   `FEASIBLE`, a completed best-fit run yields `BEST_FOUND`, and neither may claim proof.
4. **Statuses** — `SolverStatus` is annex A §A.5's closed set; `PROVEN_OPTIMAL` SHALL be returned only when
   the search space was exhausted, or every pruned branch's bound provably cannot beat the returned plan,
   under a totally ordered objective. "Optimal" wording appears only on that status (brief §6.6, §13.6).
5. **Cancellation** — a cancelled run returns `CANCELLED`, writes **no** revision, leaves the active
   revision untouched, and is never presented as a result (brief §4.3).
6. **Determinism** — identical snapshot, engine version, objective and limits SHALL produce an identical
   result summary; no hash-ordered collection, wall-clock value or progress sample may influence it, and
   `elapsedMs`/samples are excluded from the compared summary.

`FAILED` is returned only for an engine or validation failure naming the bar and term — never as a silent
fallback to a "good enough" plan.
#### Scenario: Cancellation leaves nothing behind
- **WHEN** the user cancels a run in progress
- **THEN** the status is `CANCELLED`, no revision was created, and the previous revision is still current

#### Scenario: Heuristic output is never called optimal
- **WHEN** the exact-search condition is not met and best-fit produces a plan
- **THEN** the label is `Best plan found` and no localised "optimal" string appears on screen or in the PDF

### Requirement: Objectives compare cost only when cost is comparable (FR-OPT-012, FR-OPT-013)

`Objective` SHALL be annex A §A.5's closed set, with `MINIMIZE_NEW_PURCHASE` the default. Purchase cost
SHALL be compared only when every usable purchase candidate has a known `unitPriceCents` in one currency;
otherwise the result SHALL be labelled a **material-use plan** and the UI SHALL state that cost comparison
was unavailable (annex A §A.7, brief §6.6). A missing cost SHALL NOT be treated as zero, and the result
SHALL record `costComparability` (`COMPARABLE | MISSING | INCOMPARABLE`, `DEC-cut-11`) with the label
driven by that field. Ordering SHALL be lexicographic: purchase cost when comparable, otherwise purchase
total length then purchase bar count, then the annex A §A.7 tie-breakers (`DEC-cut-04`).
`MINIMIZE_WASTE` SHALL be exposed only once its definition — trim plus kerf plus unusable remainder,
excluding reusable remnants (annex A §A.7) — and its tie-breakers are implemented and covered by the
corpus; until then the objective chip SHALL be **absent**, not disabled-and-lying, with the reusable
threshold taken from the snapshot's `minReusableNm` (`DEC-cut-05`).
#### Scenario: Missing prices are not a cost optimum
- **WHEN** one purchase option has no recorded price and `MINIMIZE_NEW_PURCHASE` runs
- **THEN** `costComparability` is `MISSING`, the result is a material-use plan, and the screen says so

#### Scenario: Waste objective is absent until proven
- **WHEN** `MINIMIZE_WASTE` is not implemented and tested
- **THEN** the objective selector does not offer it

### Requirement: PlanValidator independently re-checks every bar (FR-OPT-006, FR-OPT-007, FR-OPT-008)

`PlanValidator` SHALL be a component separate from the solver, invoked on every produced plan before it is
displayed, saved or used to start an execution (annex A §A.7). It SHALL re-check, failing with the bar,
rule and term named:

1. every requested part placed exactly `quantity` times, or in the unplaced list with a reason — never
   both, never neither;
2. no duplicate part instance (`partId` + instance ordinal) in two places;
3. every bar's balance re-derived from its **ordered** part list per annex A §A.4 and equal to
   `L = tS + tE + Σpᵢ + cutCount·k + r`, every term ≥ 0;
4. exactly one annex A §A.4 case holds for the bar; a bar satisfying neither is rejected;
5. every source bar's specification admissible for every part it carries under the recorded rule;
6. no over-allocation — no source consumed beyond its snapshot quantity, no length used twice;
7. no purchase bar counted as on-hand and no on-hand bar counted as purchase;
8. no unplaced entry that is placeable in the returned plan, and no placed part missing from the step list.

A plan failing any rule SHALL be `FAILED`, and each rule SHALL carry a fixture that builds a deliberately
invalid plan and observes the rejection — a validator that cannot fail is not a validator.
#### Scenario: Missing part cannot pass
- **WHEN** one requested instance is neither placed nor listed as unplaced
- **THEN** the validator rejects the plan and names the part id

### Requirement: Every unplaced part carries one closed-set reason (FR-OPT-006)

The unplaced list SHALL hold one entry per unplaced part, with `partId`, `label`, `unplacedQuantity`,
`requestedNm`, `materialSpecId` and a `reason` from exactly:

| `UnplacedReason` | Meaning |
|---|---|
| `NO_COMPATIBLE_STOCK` | no candidate stock of the part's specification (or shared group) is **available to this job** at all — none owned, or every compatible bar held by another job's `ACTIVE` reservation; the unplaced detail names which |
| `EXCEEDS_ALL_STOCK_LENGTHS` | compatible stock exists, but no candidate's usable length holds one part plus mandatory kerf and trim |
| `INSUFFICIENT_STOCK_QUANTITY` | compatible, long-enough candidates exist, but the quantity available to this job is exhausted — the rest is reserved or consumed |
| `EXCEEDS_JOB_LIMIT` | placing the part would exceed a declared job or solver limit |

When several apply the reason SHALL be chosen deterministically: `EXCEEDS_JOB_LIMIT` →
`NO_COMPATIBLE_STOCK` → `EXCEEDS_ALL_STOCK_LENGTHS` → `INSUFFICIENT_STOCK_QUANTITY` (`DEC-cut-06`); adding
a reason requires an annex or spec change. The plan screen, the cut ticket's closing summary and the PDF
SHALL print the reason for every unplaced part, and unplaced parts SHALL NOT become a bare count, move out
of view, or be omitted from a report (brief §0.5 #2, §13.6).
#### Scenario: Unplaced is not an error state
- **WHEN** one part exceeds every stock length
- **THEN** the result is `INFEASIBLE` with that part listed as `EXCEEDS_ALL_STOCK_LENGTHS`, and the rest of the plan is still shown

#### Scenario: One reason per part, and it reaches the paper
- **WHEN** a plan with an unplaced part is exported to PDF
- **THEN** the PDF lists the part, its quantity and exactly one localised reason chosen by the documented order

### Requirement: A plan revision is versioned and can go stale (FR-OPT-010, FR-OPT-015, FR-JOB-008)

Every accepted result SHALL be saved as a `PlanRevision` carrying `jobId`, `engineVersion`, `inputDigest`,
`snapshotJson`, `kerfNm`, `trimStartNm`, `trimEndNm`, `precision`, `objective`, `solverStatus`,
`totalsJson`, `state`, `createdAt` (annex A §A.6), numbered monotonically per job. `inputDigest` SHALL be
a deterministic digest over the canonical `PlanInput` and `SolverLimits`, covering every field that can
change a cut: parts and quantities, material specification assignments, the **job-effective candidate
set** (source ids, kinds and usable quantities in a deterministic order), `kerfNm`, both trims,
`precision`, `objective`, `minReusableNm`, compatibility groups, `engineVersion` and the limits —
timestamps, durations and progress samples excluded. The global `inventoryVersion` SHALL be recorded in
the revision's canonical `PlanInput` as the basis of its snapshot, and SHALL NOT decide staleness on its
own.

**A bar is a prediction and carries nothing actual** (annex A §A.6, annex A §A.20, annex D §D26,
§D30). Each saved bar SHALL carry exactly annex A §A.6's `PlanBar` fields — `planRevisionId`,
`sequence`, `sourceKind`, `sourceId?`, `lengthNm`, `trimStartNm`, `trimEndNm`, `kerfNm`,
`remainderNm`, `partsJson` — where `remainderNm` is the predicted remainder and is immutable. A bar
SHALL NOT carry `remainderDisposition`, any offcut or stock-piece reference, or any actual value
(`actualNm`, `actualSourceLengthNm`, `actualRemainderNm`): a predicted remainder is a number in `Nm`,
never a disposition and never inventory. The actual result of a physical bar is an
`ExecutionBarOutcome` row owned by `specs/cut-ticket-execution`
(`One durable outcome per physical bar, and the prediction is never rewritten`, annex A §A.20); this
capability SHALL NOT write one, and execution, reconciliation, reporting and restore SHALL NOT rewrite
a prediction to match what happened. A revision whose bar carries an outcome field SHALL be rejected
as a schema defect naming the bar and the field.

`PlanState` SHALL be annex A §A.5's `CURRENT | STALE | SUPERSEDED`, re-checked on every read by
recomputing the digest against the **job-effective candidate set** rather than the global version
(annex A §A.19.6, annex D §D2-d): any change to a field the digest covers makes the revision `STALE`
and blocks execution until recalculation (`FR-JOB-008`, `FR-OPT-010`; brief §4.3 #9). On any
`inventoryVersion` mismatch the app SHALL re-read Room consistently, recompute the job-effective
candidate digest, and set `STALE` only when that digest differs; a `STALE` verdict SHALL name the
changed input, not merely report a conflict (annex D §D2-d). An advanced version whose effect on
this job's candidates is nil SHALL leave the revision `CURRENT`, and the re-validation SHALL be
recorded; execution start repeats the same comparison atomically (`specs/cut-ticket-execution` —
`Execution starts only from a saved, current plan revision`). A `STALE` revision SHALL remain readable
and exportable **as history** and SHALL NOT start a cut ticket. Saving a newer revision SHALL make the
previous `CURRENT` one `SUPERSEDED`; only one revision per job is `CURRENT`, and a superseded revision
is never restored to current.
#### Scenario: Editing a part blocks the saw
- **WHEN** a part length changes after planning and the cut ticket is opened
- **THEN** the plan reads `STALE`, the ticket refuses to start, and the message names recalculation

#### Scenario: Recalculation supersedes exactly once
- **WHEN** a job with revision 4 current is re-planned successfully
- **THEN** revision 5 is `CURRENT`, revision 4 is `SUPERSEDED`, and no earlier revision changes state

#### Scenario: A global change this job cannot see leaves the plan current
- **WHEN** the stock version advances because material this job cannot use was received, while the job-effective candidates are unchanged
- **THEN** the revision stays `CURRENT`, the ticket can start from it, and the re-validation is recorded instead of being reported as a conflict

#### Scenario: A candidate in this job's plan set changes, and the plan goes stale
- **WHEN** a candidate the current revision uses is consumed, scrapped or reserved by another job after the revision was saved
- **THEN** the recomputed job-effective digest differs, the revision reads `STALE`, and execution is refused until recalculation

#### Scenario: A plan bar carrying an outcome field is a schema defect
- **WHEN** a saved or restored revision is read whose `PlanBar` carries `remainderDisposition`, an offcut reference or an actual value
- **THEN** the revision is rejected as a schema defect naming that bar and field, and it is never shown as a current plan

### Requirement: Totals are integer and derived from the validated bars (FR-OPT-014)

The `PlanResult` and every saved revision SHALL carry the following, in `Nm` or cents, derived from the
validated bars rather than solver internals (`FR-EXP-004`):

| Field | Type | Meaning |
|---|---|---|
| `requestedInstances` / `placedInstances` / `unplacedInstances` | `Int` | instance counts summing to the request |
| `existingBarCount` / `existingLengthConsumedNm` | `Int` / `Nm` | on-hand batches and pieces actually used |
| `purchaseBarCount` / `purchaseLengthNm` / `purchaseCostCents?` | `Int` / `Nm` / `Long?` | new stock to buy; cost null when not comparable |
| `partLengthNm` | `Nm` | sum of placed part lengths |
| `kerfLossNm` / `trimLossNm` | `Nm` | annex A §A.4 losses, from the same `KerfModel` |
| `remainderNm` | `Nm` | sum of bar remainders |
| `predictedReusableCount` / `predictedReusableNm` / `predictedScrapNm` | `Int` / `Nm` / `Nm` | classified against `minReusableNm`, predicted only |
| `perBar[]` | list | `barId`, `sourceKind`, `sourceId?`, `lengthNm`, `trimNm`, `kerfNm`, `partNm`, `remainderNm` — predictions only: no disposition, no offcut reference, no actual value |

Predicted remainders are advisory: a bar's `remainderNm` is a number with **no** disposition, is never
inventory and is not an offcut (annex A §A.20, annex D §D30). A remainder enters inventory only
through an operator-confirmed `OFFCUT_CREATED` movement written at reconciliation (annex A §A.8), and
its disposition lives on the `ExecutionBarOutcome` row owned by `specs/cut-ticket-execution`. Totals
SHALL NOT present a remainder as available stock (brief §13.6), and kerf loss, trim loss, reusable
remnants, scrap and unplaced parts SHALL each be reported separately, never summed into one "waste"
figure (brief §3, §7.8).
#### Scenario: Part conservation
- **WHEN** any plan is validated
- **THEN** `placedInstances + unplacedInstances = requestedInstances`, and the same identity holds in the PDF

#### Scenario: Remnant is not stock
- **WHEN** a plan ends with a 40 in remainder above the minimum
- **THEN** it is reported as a predicted remainder above `minReusableNm`, with no disposition and no piece created, and inventory is unchanged

### Requirement: Plan vocabulary is localised, never hardcoded (brief §6.6, annex A §A.5)

Every user-visible planning string SHALL be a resource with an `en-US` and a `ru-RU` value, including
status labels, objective names, unplaced reasons, errors, the "not exact" marker and the kerf-zero
sentence; numbers SHALL be inserted through the resource with unit and precision, never concatenated as
prose. The `en-US` status values SHALL be exactly `Feasible plan`, `Best plan found` and
`Proven optimal for these inputs` (annex A §A.7), and status SHALL be conveyed by label plus shape/icon,
never colour alone (annex A §A.5, brief §11.3).
#### Scenario: A Russian plan screen has no English leakage
- **WHEN** the locale is `ru-RU` and a plan with an unplaced part is shown
- **THEN** status, objective, reason and errors are Russian resources, and dimensions keep their unit labels

### Requirement: Claim discipline and deferred scope (FR-OPT-016, FR-OPT-017, brief §13.6)

The capability SHALL NOT, in code, copy, PDF or any report: call a heuristic or budget-limited result
optimal, exact or guaranteed least waste; delete, merge, hide or summarise away an unplaced part; subtract
kerf differently in optimizer, diagram, totals or report; assign stock across material specifications
without an explicit visible rule; mutate inventory as a side effect of planning, previewing or sharing;
round a cut invisibly or clamp an out-of-range value; present a cancelled or failed run as a plan; or claim
a cost saving without a comparable cost basis.

Angled or miter cuts SHALL NOT ship in v1 (brief §2.2; annex A §A.15 `DEV-007`) — the engine models
straight cuts only and SHALL NOT accept an angle field that keeps straight-cut arithmetic. `FR-OPT-017`'s
setup minimisation, bundle cutting, optimization comparison and larger exact solving are
`DEFERRED (brief P2)` in the brief's own words — *"candidates after core correctness and user value are
demonstrated"* — recorded in the coverage matrix, never shipped as a stub.
#### Scenario: Never-list audit
- **WHEN** the shipped plan screen, cut ticket summary and PDF are compared to the list above
- **THEN** none of the behaviours appears, and any one observed blocks checkpoint 1.5

### Requirement: The engine test corpus is a required fixture list (brief §6.7)

Every row below SHALL exist as a named fixture and the suite SHALL fail if a row is missing.

| Id | Case | Expected |
|---|---|---|
| `CT-01` | empty job | refused before solving; no revision |
| `CT-02` | part length `0` | `ZERO_OR_NEGATIVE` |
| `CT-03` | part length negative | `ZERO_OR_NEGATIVE` |
| `CT-04` | quantity `0` | `QUANTITY_OUT_OF_RANGE` |
| `CT-05` | quantity negative | `QUANTITY_OUT_OF_RANGE` |
| `CT-06` | one part equal to stock length, zero trim, `k > 0` | exact case, `cutCount = 0`, zero kerf |
| `CT-07` | one part equal to stock length, non-zero head and tail trim | balance holds, both trim cuts charged |
| `CT-08` | one part longer than every stock option | `INFEASIBLE`, `EXCEEDS_ALL_STOCK_LENGTHS` |
| `CT-09` | many identical parts | each instance placed once; count conserved |
| `CT-10` | identical lengths, different labels | distinct parts, no merge by equality |
| `CT-11` | kerf > 0 (annex A §A.4 example 1) | kerf `0.375 in`, remainder `59 5/8 in` |
| `CT-12` | kerf = 0, explicit | prints `Kerf: 0`; the exact case holds and the remainder case is unreachable |
| `CT-13` | multiple stock lengths | arbitrary mix; every bar balances |
| `CT-14` | limited stock quantities | exhaustion yields `INSUFFICIENT_STOCK_QUANTITY` |
| `CT-15` | offcuts mixed with standard bars | both consumed, kinds kept distinct |
| `CT-16` | two incompatible specs, identical dimensions | no cross-assignment; reason printed |
| `CT-17` | infeasible job, at least one part unplaced | `INFEASIBLE` with the full unplaced list |
| `CT-18` | maximum length and quantities, and one over each limit | maximum accepted; over-limit refused naming the limit |
| `CT-19` | parse edges: whitespace, `3' 1-1/2"`, `3ft 1.5in`, `37-3/8`, decimal separator policy | exact `Nm`, or rejection without coercion |
| `CT-20` | pasted row (`length quantity label`) with one bad row | good rows parsed; bad row reported with its raw text |
| `CT-21` | remainder at `minReusableNm`, just below, just above | reusable only at ≥ threshold; scrap below |
| `CT-22` | randomized small jobs vs a brute-force oracle | same optimum objective value, or the oracle proves infeasibility |
| `CT-23` | plan → execute → reconcile → remnant → next job | the remnant is a candidate and is placed, without re-entry |
| `CT-24` | same snapshot twice | identical result summary |
| `CT-25` | cancel mid-run | `CANCELLED`, no revision, previous state intact |

The `CT-22` oracle SHALL enumerate candidate assignments for small inputs and compare the objective value,
not the plan's shape — two different plans may both be optimal. The suite SHALL run as a JVM unit test with
no device.
#### Scenario: Every brief row is present
- **WHEN** the engine test suite is listed
- **THEN** fixtures `CT-01`…`CT-25` exist and the corpus test fails if any is missing

#### Scenario: Remnant round trip closes the loop
- **WHEN** job A is planned, executed and reconciled with a confirmed reusable remainder and job B needs that length
- **THEN** job B's plan uses the created remnant as an on-hand candidate

## Error states

Owned here (brief §10.3): each is a named state with calm, localised copy, and none destroys input or a
saved revision (brief §10.4).

| Code | Trigger | Behaviour |
|---|---|---|
| `LENGTH_UNPARSABLE` | text outside the annex A §A.3 grammar | field rejection with examples; raw text kept |
| `LENGTH_OUT_OF_RANGE` | parser `ZERO_OR_NEGATIVE` or `EXCEEDS_MAX` (≤ 0 or > 60 ft) | field rejection naming the bound; raw text kept; nothing clamped |
| `QUANTITY_OUT_OF_RANGE` | missing, 0, negative or > 999 | refusal naming `1…999` |
| `NO_COMPATIBLE_STOCK` | no compatible candidate is available to this job — none owned, or all of it held by another job | unplaced entry naming the reservation when one is the cause; plan still shown |
| `EXCEEDS_ALL_STOCK_LENGTHS` | compatible stock present, none long enough | unplaced entry with the stock shown |
| `INSUFFICIENT_STOCK_QUANTITY` | compatible, long-enough candidates exist, but the quantity available to this job is exhausted | unplaced entry naming the shortfall |
| `UNPLACED_PARTS_REMAIN` | any unplaced entry | plan shown; execution blocked until resolved or a shortfall is recorded |
| `MATERIAL_SPEC_MISMATCH` | a candidate refused by validator rule 5 | rejection naming bar and both specs |
| `LIMIT_EXCEEDED` | row, instance, bar or quantity limit | refusal naming the limit and observed count |
| `OPTIMIZATION_CANCELLED` / `OPTIMIZATION_FAILED` | user cancel; engine or validation failure | `CANCELLED` writes no revision; `FAILED` names bar and rule, never a partial plan |
| `PLAN_STALE` | the job-effective candidate digest or another digest field changed | banner naming the changed input, execution blocked, recompute offered |

Not owned here and cited, not duplicated: CSV/import validation (`job-workbook`), export and restore
failures (`reports-and-backup`), unknown QR and reconciliation (`stock-ledger`), camera and screen states
(`workshop-experience`), billing (`pro-unlock`), migration (data layer). Stack traces never reach users;
diagnostics are debug-only and carry no job, customer or stock data (brief §10.3, `FR-SET-002`).

## Decisions taken in this spec

- **DEC-cut-01 — exact-search entry.** ≤ 5 distinct part lengths, ≤ 3 candidate bars **and** ≤ 12 part
  instances. *Reason:* annex A §A.7 bounds lengths and bars, but instances drive node count; the extra bound keeps proof real.
- **DEC-cut-02 — `SolverLimits` is an input**, recorded in `snapshotJson` and hashed into `inputDigest`.
  *Reason:* different budgets are not the same input, or "same input" could honestly mean two statuses.
- **DEC-cut-03 — best-fit part order.** Descending `requestedNm`, then ascending `partId`. *Reason:* annex
  A §A.7 orders bars, not parts, and an unspecified order makes determinism untestable.
- **DEC-cut-04 — ordering when cost is unavailable.** Purchase total length, then bar count, then the annex
  A §A.7 tie-breakers. *Reason:* a material-use plan must still rank, and quantity is the honest measure left.
- **DEC-cut-05 — waste threshold source.** `MINIMIZE_WASTE` classifies against the snapshot's
  `minReusableNm`, not the live setting. *Reason:* the revision must stay reproducible afterwards.
- **DEC-cut-06 — unplaced reason precedence.** `EXCEEDS_JOB_LIMIT` → `NO_COMPATIBLE_STOCK` →
  `EXCEEDS_ALL_STOCK_LENGTHS` → `INSUFFICIENT_STOCK_QUANTITY`. *Reason:* a limit is not fixed by buying and
  material identity outranks length, so no printed reason suggests an impossible remedy.
- **DEC-cut-07 — progress and cancellation cadence.** The token is checked at least once per expanded node
  and per bar; progress is emitted no more often than `progressIntervalMs`. *Reason:* bounds cancellation
  latency without flooding the UI or the compared summary.
- **DEC-cut-08 — numbering and supersede moment.** Revisions are monotonic per job, and a new revision
  supersedes the old only when saved, never when merely computed. *Reason:* a cancelled run must not
  invalidate an executable plan.
- **DEC-cut-09 — precision is a staleness input.** A `DisplayPrecision` change marks the revision `STALE`;
  *reason:* annex A §A.3 makes precision display-only, yet ticket and PDF print at it, so block.
- **DEC-cut-10 — `PlanBar.compatibilityRule` is recorded** (`SAME_SPEC` | `SHARED_GROUP(<groupId>)`),
  extending annex A §A.6; brief §6.4 requires the rule visible, and unrecorded it can only be re-inferred.
- **DEC-cut-11 — `PlanResult.costComparability`** (`COMPARABLE | MISSING | INCOMPARABLE`) drives the
  material-use-plan label. *Reason:* the wording must follow data, not a screen's guess.
- **DEC-cut-12 — staleness compares a job-effective candidate digest, not the global
  `inventoryVersion`.** `inputDigest` carries the candidates this job can see and their usable
  quantities; the global version is recorded as the snapshot's basis, and a mismatch triggers one
  consistent re-read and a recomputed comparison (annex A §A.19.6, annex D §D2-d). *Reason:* a version
  bump is evidence about the shelf, not about this job, and blocking on it teaches the operator to
  dismiss the conflict reflexively — the reflex that lets a real one through.

## Honest limits

- **The validator proves well-formedness, not physical truth.** It proves every part is accounted for once
  and every bar balances exactly in `Nm`, and no annex A §A.4 rule is broken. It cannot prove the recorded
  stock exists, is straight or truly that length, nor that the saw's real kerf matches; brief §10.1 makes
  the plan a planning aid, and screen, ticket and PDF must say so.
- **"Proven optimal" is proof inside this model only** — straight cuts, one kerf per cut, no defects, grain,
  miter or machine behaviour. It says nothing about the shop.
- **Exact search is tiny by design.** With the annex entry condition plus `DEC-cut-01` real jobs are
  `BEST_FOUND`; no quality guarantee exists for them.
- **Cost arithmetic excludes tax, shipping, currency conversion, refunds and price changes.**
  `unitPriceCents` is a human-typed snapshot, which is why "material-use plan" exists.
- **Determinism is scoped** to identical snapshot, engine version, objective and `SolverLimits`; if the
  wall-clock ceiling binds on a slow device the run records it and may differ, since nodes are the intended limit.
- **The parser is a closed grammar.** Notation it does not list is an error, not an interpretation — the
  safe failure, and some users will reformat an input their shop uses.
- **The corpus is a floor.** `CT-22` checks small randomised jobs against brute force; it cannot certify
  large-job quality, and a passing suite is evidence about arithmetic, never about earnings.
- **The engine is pure and testable; a plan a saw can follow is a different claim.** Purity is what makes
  every fixture runnable without a device, and it proves nothing about the operator: bar order at the
  rack, how a part is marked, the shop's real kerf and whether the numbers are readable at arm's length
  are the checkpoint-1.5 review's judgement, not a test result.
- **A complete `BEST_FOUND` placement is not an optimality claim.** `BEST_FOUND` records that a full
  best-fit-decreasing run finished with every placeable part placed; it is a heuristic with no lower
  bound behind it, so a better plan may exist. Only `PROVEN_OPTIMAL`, inside the tiny exact-search
  condition, says no better plan exists in the model.
