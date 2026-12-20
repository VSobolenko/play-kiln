# Annex A — Normative decisions for `app-barstock`

**Status:** authored 2026-10-23 with the change; **revised 2026-10-25 against the second strict
audit**. Binds every capability spec, `design.md` and `tasks.md`. `annex/D-second-audit-findings.md`
is **normative beside this annex** (§A.0): it resolves the same class of question this annex
resolves, and a capability spec may add detail to either but may not weaken a rule in either.
**Product source of truth:** `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md` v1.0, research snapshot
2026-10-23 (referred to below as **the brief**).
**Honest note on the brief's availability, with its closure.** The brief was **absent from this
workspace** when the second audit ran on 2026-10-25 (recorded in `annex/D-second-audit-findings.md`
§D.5), so at that moment the 86 `FR-*` identifiers this change tracks were traceable **only** through
`annex/C-coverage-matrix.md`. The owner then placed the brief at the path above and it was read and
counted on 2026-10-26: `Test-Path` → `True` (99 595 bytes), its distinct `FR-*` ids → **86**, the
matrix's → **86**, and `Compare-Object` over the two sets printed nothing in either direction
(§A.24.3, annex D §D.5.1). The identifier set is therefore proven in both directions; what remained
unproven — whether a mapping row *summarises* its brief sentence faithfully — is the reader's check
§A.24.5 states.

---

## A.0 Precedence and the owner's instruction

The owner's instruction for this slot, recorded 2026-10-23: *the specification must take the whole
brief into account; the build may be changed a little inside the specification where that is
required, but it can never be smaller — more functionality may be added, nothing may be dropped.*

That gives the following precedence order, highest first:

1. The brief's **product principles** (brief §0.5), its **out-of-scope list** (brief §2.2) and its
   **never-do list** (brief §13.6). These are invariants, not defaults.
2. This annex **and** `annex/D-second-audit-findings.md`. The two are normative at the same level:
   this annex owns the definitions (units, money, closed sets, entities, the ledger contract) and
   annex D owns the second audit's binding corrections (`D23`–`D39`, `D2-a`–`D2-d`). Annex A wins for
   a definition it already owns; where the two disagree the disagreement is reported, never resolved
   by preference. Together they resolve what the brief leaves open (brief §17 `D-001…D-013`) and fix
   the factory-side choices the brief does not make: identity, stack, packages, file layout, free/Pro
   boundary, test and device plan.
3. The capability specs under `specs/*/spec.md`. They are the normative behaviour contract.
4. `design.md` — architecture and trade-offs.
5. `tasks.md` — the ordered execution plan.

**Two binding gates sit beside that order, and neither is a preference.** `annex/E-modern-ui-acceptance-gate.md`
governs **UI acceptance only** — whether a screen may be accepted as delivered, and what runtime
evidence that decision requires — and it does not decide domain behaviour, so it never outranks a
rule in this annex or in annex D about what the app computes or writes.
`annex/D-second-audit-findings.md` is normative for the corrections it registers, at the same level
as this annex, as stated above. A capability spec that contradicts either gate is defective even when
it satisfies the brief.

A capability spec may add behaviour. It may not weaken a brief P0 requirement, a brief P1
requirement that this annex places in v1, or an invariant from levels 1–2. Where this annex
conflicts with the brief, the conflict is listed in **A.15** with its reason, and in every case the
conflict is either a platform constraint (Play's 30-character title) or an addition.

**Traceability is not optional.** `annex/C-coverage-matrix.md` maps every `FR-*` requirement and
every §11 acceptance criterion in the brief to the spec requirement that owns it. A row that maps to
nothing is a defect in this change, not a decision.

---

## A.1 Identity: brand, title, slug, package

| Field | Value | Note |
|---|---|---|
| Working brand | **BarStock** | Supplied by the owner 2026-10-23. |
| Product descriptor (owner's words) | *BarStock — Cut Planner & Inventory* | 34 characters. |
| **Play store title** (`en-US`) | **`BarStock: Cut Planner`** | 21 characters; 9 characters of slack under Play's 30 cap. Decided by the owner 2026-10-26 (`OD-001`). |
| **Play store title** (`ru-RU`) | **`BarStock: Раскрой и склад`** | 25 characters; 5 characters of slack under the same 30 cap, counted in code points. Decided by the owner 2026-10-26. |
| Short description | `Plan every cut. Track every offcut.` | 35 characters, within Play's 80 cap. |
| Slug | `barstock` | Directory `apps/<date>-barstock/`. |
| applicationId | `com.gexetr.barstock` | Permanent after first upload; derived per `scripts/lib/namespaces.mjs`. |
| Default locale | `en-US` | Launch market is the United States (brief §0). |
| Shipped locales | `en-US` (default) + `ru-RU` | Factory baseline requires more than one shipped language; `ru-RU` is an addition, not a replacement. |
| Target device class | Android phones and tablets | For a cutting station, phone-first at 360–420 dp, tablet two-pane above 840 dp. |

**Measured conflict, stated rather than hidden.** The owner's full name is **34** characters; Play's
App name cap is **30** (`TITLE_MAX` in `scripts/lib/slot-naming.mjs`, measured in
`docs/research/2026-10-01-play-title-policy-and-aso.md`). The full string therefore **cannot** be the
store title. The title is shortened to `BarStock: Cut Planner` and the inventory half is carried by
the short description and the listing copy. The alternative `BarStock: Cut & Stock` (21 characters)
was rejected by the owner on 2026-10-26 in favour of the matching pair above; all three are under the
cap, and the title stays editable until the first upload.

**The `ru-RU` title is a measured choice, not a translation.** `Планировщик раскроя` reads better in
isolation but measures **29** characters — one character of slack, which fails the naming contract's
five-character floor and would leave a later Play edit no room. The declared pair is measured in both
locales by `scripts/check-naming.mjs`, and the Russian string is authored, never machine-translated
(`.cursor/rules/app-naming.mdc`).

**Naming contract still required.** The factory requires
`docs/ideation/plans/barstock.naming.json` with a scored field of ≥5 candidates across ≥3
archetypes, the chosen name at ≥70/100 with no dimension below 2.5, at least one rejected
alternative, a negative control, and measured per-locale title lengths. The owner's name enters the
field as candidate #1; if it loses to a hard check (a live collision, an unfortunate meaning in
`ru`), the field decides and the owner is told — the bar is not lowered for a favourite. The brief's
own prohibition stands: **do not publish under StockCut or CutLedger** (brief §16).

**Store collision is unverified until screened.** Nothing in this change claims `BarStock` is free
of an existing app, domain or trademark. Brief §16 steps 1–4 are a release-gate task.

---

## A.2 Persona, job and the one-sentence wedge

**Primary persona:** owner/operator or saw operator in a small independent U.S. fabrication shop —
tube and pipe, railings, structural components, aluminium extrusion, general linear stock — with one
Android device at or near the cutting station (brief §0.3).

**Job shape (the factory's depth contract, brief §0.1):**

| Stage | What the user brings / does | Where it lives |
|---|---|---|
| **before** | an existing customer job, a part list from a drawing, last job's offcut rack, stock received last week | parts entry, paste/CSV import, material specs, stock receipt |
| **during** | plan against **real** stock, then perform the numbered cuts at the saw | optimizer, plan screen, cut ticket / shop mode |
| **after** | stock is corrected, remnants exist and are labelled, the next job can use them, the customer gets a document | reconciliation, offcut QR labels + scan, PDF/CSV export, backup |

**Wedge sentence (one sentence, functionality — not naming or colour):**

> BarStock closes the loop between the plan, the physical bar, the cuts that were actually made and
> the stock that remains: the app keeps a movement ledger of real material, so a remnant created by
> job A is findable, labelled and reusable in job B without re-entering it — offline, with no
> account and one purchase.

This sentence is what the paywall and the listing may claim, and `check-differentiators.mjs` must see
it delivered as shipped claims, not as prose.

**What is deliberately not claimed:** "optimal" (except where A.7 proves it), "zero waste",
"never lose stock", "industry certified", any guaranteed saving, and any statement about a
competitor's features that was not observed hands-on (brief §0.4, §1.4, §13.6).

---

## A.3 Canonical measurement and money representation

**Length.** One canonical type, integer, exact:

```kotlin
@JvmInline value class Nm(val raw: Long)   // signed 64-bit integer nanometres
const val NM_PER_INCH = 25_400_000L        // exact
const val NM_PER_MM   = 1_000_000L         // exact
```

- Every stored dimension — stock length, part length, kerf, trim, remainder, threshold — is `Nm`.
- **No `Float`/`Double` is authoritative anywhere** (brief §6.1). Floating point may exist only in
  rendering and in test oracles, never in a value that is stored, compared or summed.
- Conversions happen at exactly two boundaries: the input parser and the display formatter. One
  project uses one canonical representation.
- **Supported range:** `1/64 in` ≤ length ≤ **60 ft** (`18,288,000,000 nm`). A value at or below
  zero, or above the maximum, is rejected with the field named — never clamped silently.
- **Quantity:** part quantity is an integer `1…999`; a job holds ≤ 500 part rows and ≤ 2000 part
  instances; one optimization considers ≤ 500 candidate stock pieces. Exceeding a limit is a
  readable refusal naming the limit, never a quiet truncation.

**Money.** Integer minor units (`Long` cents), per brief §6.1. No binary floating point for price,
cost or totals. Cost figures are always labelled with their basis (unit price, batch cost basis, or
"no cost recorded").

**Precision of display.** `DisplayPrecision = { SIXTEENTH, THIRTY_SECOND, SIXTY_FOURTH, DECIMAL_3 }`,
default `SIXTEENTH`. Precision is a **display** property. It never changes a stored value, and it
never silently rounds a stored length to a different physical length: if the stored value is not
representable at the selected precision, the UI shows the exact decimal and a `not exact at 1/16"`
marker (brief §6.2).

**Parsing grammar (v1, US customary default; metric alternate).** All of: `37.375`, `37 3/8`,
`37-3/8`, `3/8`, `3' 1-1/2"`, `3ft 1.5in`, `950 mm`, `95 cm`, `9.5 m`. Rules: the active unit is
always visible on the field; whitespace variations are accepted; anything ambiguous or unsupported
is a parse error with examples, never a guess; the raw text is preserved until the user accepts
normalisation; changing the project unit converts the physical value, never the physical dimension.

**One decimal separator, and it is a period — in every locale (brief §6.7 "decimal separator policy").**
The parser SHALL accept `.` as the decimal mark and SHALL **reject `,`** with a parse error and the
accepted forms, including in `ru-RU` where a comma is the conventional mark. The reason is measured
arithmetic, not taste: `1,000` typed by a metric user means one thousand millimetres, and a
comma-as-decimal grammar reads it as `1.000 mm` — an exact integer, so it parses cleanly, passes the
range check and cuts a part 1000× too short. The same reading is recorded in the field's helper text
(`Use . for decimals — 1,000 is a thousand`), and a comma-bearing entry never reaches the model. This
is the one place where a localisation convention is deliberately refused: the unit label is localised,
the numeric grammar is not.

---

## A.4 One kerf and end-trim model, defined once

This is the single definition the engine, validator, plan screen, cut ticket, PDF, totals and
reconciliation all consume. Duplicating it is a defect (brief §6.3, §13.3).

**Symbols per source bar:** raw length `L`; head trim `tS ≥ 0`; tail trim `tE ≥ 0`; kerf per cut
`k ≥ 0`; parts `p₁…pₙ` in cut order (`n ≥ 1`); remainder `r ≥ 0`.

**Definition.**

1. A **trim** is a length removed to obtain a square or clean end. A non-zero trim is **one cut**
   and consumes one kerf.
2. A **cut** is made to separate a part from the bar. There is a kerf between any two adjacent
   separated segments.
3. **No cut is charged where a part terminates the bar exactly**: if the remainder is zero and
   `tE = 0`, the bar's own end is the part's end.
4. `trimCuts = (tS > 0 ? 1 : 0) + (tE > 0 ? 1 : 0)`, `usable = L − tS − tE`.

**Balance, solved in two cases:**

| Case | Cut count | Required relation |
|---|---|---|
| **Exact** (`r = 0`) | `trimCuts + max(0, n − 1)` | `usable − Σpᵢ − cutCount·k = 0` |
| **Remainder** (`r > 0`) | `trimCuts + n` | `r = usable − Σpᵢ − cutCount·k > 0` |

A bar is feasible when exactly one case holds. **The two are mutually exclusive by construction** —
the exact case requires `r = 0` and the remainder case requires `r > 0` — so there is no tie to break
and no code path may treat one as a fallback for the other: a bar whose numbers satisfy neither is
invalid and the validator rejects the plan, naming the failing term.

**Invariant the validator re-derives** (brief §6.5):

```
L = tS + tE + Σpᵢ + (cutCount · k) + r          (all in Nm, all terms ≥ 0)
```

**Worked example 1.** `L = 240 in`, `k = 0.125 in`, `tS = tE = 0`, parts `60 + 60 + 60`.
`usable = 240`; remainder case: `cutCount = 3`, `r = 240 − 180 − 0.375 = 59.625 in`. The exact case
would need `240 − 180 − 0.25 = 59.75 ≠ 0`, so it does not apply. The plan bar charges **0.375 in**
of kerf and produces a **59 5/8 in** remainder (exact at 1/64).

**Worked example 2.** `L = 120 in`, one part of `120 in`, no trim, `k = 0.125`.
Exact case: `cutCount = 0`, `120 − 120 = 0` ✓. A full-length part is producible with no cut, which
is the case brief §6.7 requires to pass.

**Zero kerf** is legal only as an explicit, visible assumption: the plan screen, cut ticket and PDF
print `Kerf: 0` with the sentence from brief §7.12. There is no universal default kerf, and the
value is asked for **at the first real optimisation**, not at launch — the brief §4.1 rule that a
first launch opens to a useful Home screen and the "no wizard" decision (`DEC-ux-01`) both bind here,
so a launch-time kerf setup is not permitted; the gate opens at `Calculate`, offers a labelled
*example* profile for demonstration only, and shows the applied value before the plan is computed
(brief §6.3, §6.6).

**End trim** is configurable per end (`tS`, `tE`), independently; "disabled" means zero, and it is
shown as zero rather than hidden.

---

## A.5 Closed sets (no free-form status strings)

```
JobStatus            DRAFT | PLANNED | READY | IN_PROGRESS | NEEDS_REVIEW | COMPLETED | CANCELLED
PlanState            CURRENT | STALE | SUPERSEDED
SolverStatus         INFEASIBLE | FEASIBLE | BEST_FOUND | PROVEN_OPTIMAL | CANCELLED | FAILED
Objective            MINIMIZE_NEW_PURCHASE | MINIMIZE_WASTE
CutStepStatus        NOT_STARTED | COMPLETED | SKIPPED | PROBLEM | REPLANNED
ExecutionStatus      NOT_STARTED | IN_PROGRESS | AWAITING_RECONCILIATION | RECONCILED | ABANDONED
StockPieceStatus     AVAILABLE | RESERVED | CONSUMED | SCRAPPED | ARCHIVED
RemainderDisposition AWAITING_CONFIRMATION | REUSABLE | SCRAP | NONE
SourceDisposition    CONSUMED | UNTOUCHED
ReservationStatus    ACTIVE | CONSUMED | RELEASED
MovementType         RECEIPT | RESERVATION | RESERVATION_RELEASE | CONSUMPTION |
                     OFFCUT_CREATED | SCRAP | ADJUSTMENT | RETURN | CORRECTION |
                     RECLASSIFICATION
Entitlement          FREE | PRO | UNKNOWN_OFFLINE
```

Every string is a resource; every status is shown as **label + shape/icon**, never colour alone
(brief §7.2, §11.3).

**The three status entries this revision adds or constrains, and the one it leaves untouched:**

- `RemainderDisposition` is carried by an **`ExecutionBarOutcome` row only**, never by a `PlanBar`.
  A predicted remainder has no disposition at all: the value exists only after reconciliation, when
  the operator decided what the physical remnant is (`AWAITING_CONFIRMATION` is a recorded deferred
  decision, not a placeholder — §A.20, `D30`, `D36`). A schema, backup payload or report that carries
  a `PlanBar.remainderDisposition` is defective.
- `SourceDisposition` states what happened to the **source** of one plan bar during reconciliation:
  `CONSUMED` (physical material was used, one full-source `CONSUMPTION` was written) or `UNTOUCHED`
  (the bar never left the rack, no movement, its reservation is `RELEASED` — §A.20, `D24`).
- `ReservationStatus` states the life of one `StockReservation`: `ACTIVE` (holding material for a
  job), `CONSUMED` (closed by the consumption that used the reserved material) or `RELEASED`
  (closed without any physical movement). Only `ACTIVE` rows contribute to
  `activeReservedQuantity` (§A.19).
- `MovementType` is **not changed by this revision**: no value was added and no value was renamed.
  `SCRAP` keeps its meaning — material that is already inventory discarded from the rack — and is
  **not** the path by which a remainder of an already-consumed source bar is recorded (`D27`, `D33`).

---

## A.6 Authoritative entity and field names

The brief's §8.3 list is adopted; these field names bind the specs, `design.md` and the Room schema.
IDs are UUID strings generated locally (stable, non-sequential, safe in a QR payload). Timestamps are
UTC epoch milliseconds. A field marked `?` is optional; every other field is required, and a required
user-entered string is trimmed and rejected when empty.

| Entity | Fields (beyond `id`) |
|---|---|
| `Job` | `title`, `reference?`, `customerRef?`, `notes?`, `status`, `activePlanRevisionId?`, `createdAt`, `updatedAt`, `archivedAt?` |
| `Part` | `jobId`, `materialSpecId`, `label`, `requestedNm`, `quantity`, `priority?`, `note?`, `sortOrder` |
| `MaterialSpec` | `displayName`, `family`, `profileType`, `profileDescription`, `grade?`, `size?`, `wallThickness?`, `finish?`, `archived`, `createdAt` |
| `StockOption` | `materialSpecId`, `lengthNm`, `unitPriceCents?`, `bundleQuantity?`, `supplierRef?`, `active` |
| `InventoryBatch` | `materialSpecId`, `lengthNm`, `quantityOnHand`, `location?`, `unitCostCents?`, `supplierRef?`, `lotRef?`, `receivedAt`, `archived` |
| `StockPiece` | `materialSpecId`, `lengthNm`, `status`, `location`, `originJobId?`, `originExecutionId?`, `costBasisCents?`, `qrToken`, `createdAt`, `updatedAt`, `measuredAt?` — **`location` is required on a piece** because the brief's `FR-STK-003` lists it among an offcut's required fields and a piece is a thing someone must be able to walk to; it is a plain user string (`FR-MAT-006`), not a warehouse hierarchy. It is optional on a batch, whose individual bars may be in more than one place |
| `PlanRevision` | `jobId`, `engineVersion`, `inputDigest`, `snapshotJson`, `kerfNm`, `trimStartNm`, `trimEndNm`, `precision`, `objective`, `solverStatus`, `totalsJson`, `state`, `supersededBy?`, `createdAt` |
| `PlanBar` | `planRevisionId`, `sequence`, `sourceKind`, `sourceId?`, `lengthNm`, `trimStartNm`, `trimEndNm`, `kerfNm`, `remainderNm`, `partsJson` — **predictions only.** `remainderNm` is the predicted remainder, and the bar carries no disposition, no measured value and no offcut reference: `remainderDisposition` is removed from this entity by the 2026-10-25 revision (`D30`) |
| `CutExecution` | `planRevisionId`, `jobId`, `status`, `startedAt`, `finishedAt?`, `operatorNote?`, `completionKey` (unique) |
| `CutStepExecution` | `executionId`, `planBarId`, `sequence`, `partId`, `plannedNm`, `actualNm?`, `status`, `issueNote?`, `completedAt?` |
| `ExecutionBarOutcome` | `executionId`, `planBarId` (**unique together with `executionId`**), `sourceKind` (`STOCK_OFFCUT \| BATCH_BAR`), `sourceId?`, `sourceDisposition` (`CONSUMED \| UNTOUCHED`), `plannedLengthNm`, `actualSourceLengthNm?`, `actualRemainderNm?`, `remainderDisposition?` (`AWAITING_CONFIRMATION \| REUSABLE \| SCRAP \| NONE`; null until decided), `offcutPieceId?`, `consumptionMovementId?`, `overrideReason?`, `varianceAcknowledged` (bool, default `false`), `varianceNote?`, `createdAt`, `updatedAt`, `resolvedAt?` |
| `StockMovement` | `type`, `materialSpecId`, `batchId?`, `pieceId?`, `deltaQuantity`, `deltaLengthNm`, `jobId?`, `executionId?`, `planRevisionId?`, `reason?`, `reversesMovementId?`, `idempotencyKey?`, `createdAt` |
| `StockReservation` | `jobId`, `executionId?`, `materialSpecId`, `batchId?`, `pieceId?` (**exactly one of the two**), `quantity` (integer ≥ 1; a piece reservation is exactly `1`), `status` (`ACTIVE \| CONSUMED \| RELEASED`), `createdAt`, `closedAt?`, `closingMovementId?`, `adoptedByExecutionId?` |
| `AppSettings` (DataStore) | `defaultUnit`, `displayPrecision`, `kerfProfiles[]`, `activeKerfProfileId`, `defaultTrimStartNm`, `defaultTrimEndNm`, `minReusableNm`, `objective`, `costVisible`, `shopName?`, `logoUri?`, `largeTypeShopMode`, `backupReminder` |
| `BackupHealth` (DataStore, beside `AppSettings`) | `lastExportedAtUtc: Long?`, `lastExportSchemaVersion: Int?`, `lastReminderAtUtc: Long?`, `reminderSnoozedUntilUtc: Long?` — **the export date is not an `AppSettings` preference and not a Room column.** It is written only after a backup export closed its stream successfully, never by a restore (`FR-EXP-008`, `ADD-008`); the count of unexported jobs is derived from `Job.updatedAt` on read, never stored, so a restore cannot leave a stale counter |

**`PlanBar` is immutable prediction; actual results are `ExecutionBarOutcome`.** One row per physical
`PlanBar` per reconciled execution, never a rewrite of the prediction (`D26`, §A.20). A
purchase-option bar has no outcome at all, because it can never execute (§A.7, `D2-a`).

**`minReusableNm` starts at 12 in (`304,800,000 nm`)** and is stored as an editable setting, labelled
a starting value rather than shop truth. Reasons: the brief's `FR-STK-013` and §7.12 require the
"shorter than your minimum" prompt, which a default of `0` would make unreachable; and the value is
read by three capabilities (plan totals, reconciliation, the cut ticket), so it is recorded here
once instead of being re-derived in each.

**Derived, never stored as truth:** on-hand quantity is derivable from `StockMovement`; a stored
balance is a cache that must reconcile with the ledger (brief §8.4). Every movement is append-only;
a correction is a new movement, never an edit in place.

---

## A.7 Optimizer contract

**Interface.** One pure-Kotlin boundary:

```kotlin
fun plan(input: PlanInput, limits: SolverLimits, progress: (Progress) -> Unit): PlanResult
```

No `Context`, no Room, no Compose, no Billing inside it. It receives a **consistent snapshot** —
parts, candidate stock pieces (on-hand and offcuts), purchase options, kerf, trims, precision,
objective — and returns a result. It never writes.

**Strategy (v1, deterministic).**

1. **Exact search** for small inputs (≤ 5 distinct part lengths and ≤ 3 candidate source bars, or
   within a documented node budget) using branch-and-bound that only prunes on a proven lower
   bound. If the search completes without pruning a potentially better branch, the result may be
   labelled `PROVEN_OPTIMAL` for those inputs.
2. Otherwise **best-fit-decreasing** over source bars with documented tie-breakers:
   (a) existing shop stock before purchase options, (b) longer offcuts before shorter, (c) fewer
   distinct source bars, (d) stable ordering by stock id. Result is labelled `BEST_FOUND`.
3. `FEASIBLE` is the label when a plan was produced but neither proof nor a full search was
   completed (for example a constrained node budget was reached).
4. `INFEASIBLE` carries an explicit unplaced list with a reason per unplaced part. It is not an
   error and not a partial success.

**Purchase options are candidates for buying, never for cutting (`D2-a`).** A `StockOption` is a
supplier offer: it is never a bar on the rack and never an executable source. The optimizer MAY place
a purchase option in a plan and SHALL label it `to buy`. A revision containing **even one**
purchase-option bar SHALL block `Start cutting`, naming those bars, and execution SHALL NOT begin from
such a revision by any path — plan, ticket, scan, stocktake or reconciliation. The only path from a
purchase option into a plan is physical: the app SHALL offer `Receive stock`, the receipt SHALL write
the ledger movement and advance the stock version, and the operator SHALL recalculate the plan against
the then-current physical sources before starting. No hidden substitution of one source for another
SHALL occur, and a purchase option SHALL NOT be counted as on-hand by the solver, the validator, the
totals or the availability projection. This rule narrows what may be executed, not what may be
planned: the solver strategy above is unchanged.

**Proof rule.** The string "optimal" (localised) appears **only** on a `PROVEN_OPTIMAL` result. The
plan UI shows `Feasible plan` / `Best plan found` / `Proven optimal for these inputs` verbatim from
the enum. Any other wording is a defect (brief §6.6, §13.6).

**Objectives.** `MINIMIZE_NEW_PURCHASE` is the default and compares purchase cost **only when the
cost basis of every purchase candidate is known and comparable**; otherwise the result is labelled
*"material-use plan"* and the UI says the cost comparison was not available (brief §6.6). The
tie-breakers above are then applied. `MINIMIZE_WASTE` is exposed only when its definition
(unusable length + kerf + trim, excluding reusable remnants) and tie-breakers are implemented and
tested; until then the objective chip is absent, not disabled-and-lying.

**Cancellation and threading.** The solver runs off the main thread, reports progress steps, and
honours cancellation. A cancelled run produces **no** plan revision and is never presented as a
result (brief §4.3/§6.6).

**Validation is separate.** `PlanValidator` re-checks a produced plan from the ordered step list
before it is displayed or saved: every requested part placed exactly `quantity` times or explicitly
unplaced; no duplicate instance; every bar's balance equation holds exactly; every source bar's
material spec equals the part's; no negative term; no over-allocation; a purchase bar not also
counted as on-hand. A plan that fails validation is `FAILED`, with the failing bar and term named
(brief §5.4 `FR-OPT-007/008`).

**Determinism.** Same input snapshot, same engine version, same objective ⇒ byte-identical result
summary. Engine version is stored on every `PlanRevision` and appears in the PDF footer.

---

## A.8 Inventory and reconciliation contract

- **Preview never mutates.** Calculating, opening, re-opening or sharing a plan writes no stock
  movement (brief §0.5 #4, `FR-STK-007`).
- **Every change is a movement.** No screen writes `quantityOnHand` or a stock length directly. The
  one exception in kind is a `StockReservation`, which is not a movement at all: it holds material
  without changing quantity or length (§A.19).
- **One transaction.** Confirming a cut ticket writes, atomically: **exactly one full-source
  `CONSUMPTION`** for each source bar the operator confirmed as consumed, `OFFCUT_CREATED` for each
  confirmed reusable remnant, the execution's `RECONCILED` state, one `ExecutionBarOutcome` row per
  physical plan bar, the job's actual quantities, the closing of the reservations that execution owns
  (`CONSUMED`, or `RELEASED` for a confirmed-untouched source with no movement), and the movement
  links. Any failure rolls back every one of them (brief §4.5, §8.4; §A.20, §A.19).
- **One consumption per source bar, and no second scrap.** Consuming a source bar writes **exactly
  one** full-source `CONSUMPTION`; that movement takes the whole bar out of inventory. A non-stock
  remainder marked `SCRAP` is an **outcome** on `ExecutionBarOutcome` (§A.20) and writes **no**
  movement — it creates no piece and carries no quantity. `MovementType.SCRAP` exists only for
  material that is already inventory and is being discarded from the rack. This is where the brief's
  phrase "scrap movement" is resolved: **a remainder of an already-consumed source bar is an outcome,
  not a movement** (annex D §D27, §D33). No path — reconciliation, a scan shortcut, a correction, a
  stocktake or a restore — SHALL write a second negative movement for such a remainder, and no
  worked example may show one (`D29`, `D31`).
- **Manual scrap, adjustment and correction refuse before mutating.** A `SCRAP`, `ADJUSTMENT` or
  `CORRECTION` that would leave a batch with `physicalOnHand < activeReservedQuantity` SHALL be
  refused **before any write**, naming the job that holds the reservation (§A.19, `D23`).
- **Idempotency.** `CutExecution.completionKey` is a UUID created once when the execution starts;
  the completion transaction is keyed on it and a unique constraint makes a second apply a no-op
  that returns the first result. Double-tap, process death after commit, and re-opening a completed
  ticket cannot consume twice (`FR-STK-008`, `FR-CUT-007`).
- **Correction, not editing.** A mistake is corrected by a `CORRECTION` movement that references the
  movement it reverses, with a required reason. Historic movements are never edited or deleted.
- **Reservation is not consumption.** `RESERVATION` makes a piece or batch quantity unavailable to
  other jobs without removing anything from stock; `RESERVATION_RELEASE` returns it and writes no
  physical change. A reservation raises the batch's reserved quantity and never lowers on-hand
  (§A.19).
- **The reconciliation transaction is the one exception to that guard.** It is the only path allowed
  to reduce on-hand while closing precisely the reservations the consuming execution owns, all-or-
  nothing in one Room transaction; it SHALL NOT release, re-point or consume a reservation owned by
  another execution (`D23`, `D2-c`, §A.19).
- **A predicted remainder is not stock and has no disposition.** `PlanBar.remainderNm` is a prediction
  and a `PlanBar` carries no disposition at all. A remainder enters inventory only through
  `OFFCUT_CREATED` with an operator-confirmed measured length; a deferred decision is recorded as
  `AWAITING_CONFIRMATION` **on the outcome row** after reconciliation, and it is never counted as
  stock (brief §4.6, `FR-STK-013`, §13.6; `D30`, `D36`, §A.20).
- **Scrap is never plannable.** `SCRAPPED` pieces are not candidates; reclassifying one back is an
  explicit `RECLASSIFICATION` movement with a reason.

---

## A.9 Screen map and navigation

Primary navigation is exactly five destinations (brief §7.3):

1. **Home** — state row, `Create job`, secondary `Receive stock` / `Scan label` / `Resume cutting`,
   recent jobs, relevant backup prompt.
2. **Jobs** — searchable, filterable job list.
3. **Inventory** — stock, offcuts, movements.
4. **History** — completed jobs and global stock activity.
5. **Settings** — units, precision, kerf profiles, trim defaults, costs, shop name/logo, backup &
   restore, purchase restore, privacy, about.

The job workflow is contextual and is **not** in bottom navigation:
`Details → Parts → Stock & Settings → Plan → Cut ticket → Reconcile → Report`.

Every screen ships its **empty, loading, error and stale** states (brief §11.3), and no screen shows
a fabricated metric on an empty database (brief §7.4). The Home sample job is explicitly marked
demo data and is copied into real jobs only on the user's action (brief §4.1).

**Shop mode** (P0 in this change, not P1): high contrast, one current step, ≥ 64 dp primary
controls, large tabular numerals, explicit `Done` / `Skipped` / `Problem`, a persistent
`7 of 12 cuts` reading, a safe exit that preserves state, and no animation that delays repeated use.
It is the screen the app exists for at the saw.

---

## A.10 Free / Pro boundary, price and kill criteria

**Archetype:** `purchase_led_single_unlock` (brief §0.5 #7, §9). **No subscription product may exist
in code or in Play Console. No ads. No account.**

| | Free | Pro (one-time) |
|---|---|---|
| Standalone calculation | unlimited, within the technical limits | same engine, same quality |
| Saved jobs | up to **3** active/saved jobs | unlimited, full history |
| Plan inspection | full result, unplaced parts, assumptions | same |
| Plan PDF / text share | yes, with a footer line | full report, no footer |
| Material specs + stock options | yes (limited to what a job needs) | full catalogue |
| Inventory ledger, batches, offcuts, movements | **no** | yes |
| Cut ticket execution + reconciliation | **no** | yes |
| Offcut QR labels + scanning | **no** | yes |
| CSV import / export (machine-readable) | **no** | yes |
| JSON notebook backup / restore | **no** (a Free job is exported as the PDF with its footer line and as shared text — never as a machine-readable file) | yes |
| Shop name/logo on reports | no | yes |
| Stocktake mode (ADD-001) | no | yes |
| Advanced templates (`FR-JOB-011`) | **no** | yes |

**CSV is entirely a Pro tool, in both directions, and that is the brief's own line, not an omission of
the free tier.** Brief §9.2's Pro list names "CSV import/export" and its Free list names "Basic
shareable plan/PDF with subtle footer, or copyable text result" — so a free user's export of a job is
the **PDF with the footer line**, the **printed cut ticket of a plan** and the **text share**, and none
of those is ever locked. An earlier draft satisfied `FR-SET-006` with "a CSV of own records" in the free
tier, which would have paid out a feature the brief puts behind the purchase and made `CSV_TRANSFER`
unenforceable; that reading is withdrawn here and the capability specs carry this one. `FR-SET-006`'s
"export their own data" is therefore delivered by the PDF/text export plus deletion, and no record a
free user created is trapped (see the non-negotiable below).

**Non-negotiable:** the free tier must be a useful calculator, not a demo; the **same engine and the
same rules** serve both tiers, and no limit may make a free calculation less accurate (brief §9.2).
Pro must never lock data the user already created: reaching a free limit blocks creating a *new*
job, never opening, reading, printing, sharing as PDF or text, correcting, completing or deleting an
existing one. The three machine-readable/automation tools — `CSV_TRANSFER` (import **and** export),
notebook backup/restore and advanced templates — are Pro, and each is refused **at the action** with
the Pro explanation rather than by hiding the record. If entitlement cannot be verified
offline, the app keeps the last known state, keeps all data readable, and says so (brief
`FR-BILL-005`).

**Price:** **US$19.99** one-time (brief §9.3 range 14.99–19.99; the top of the range is chosen for a
durable professional workflow with no ongoing server cost). The displayed price is **always** the
localised Play price; `19.99` never appears in UI text. **Decided by the owner 2026-10-26** (§A.18
`OD-002`); the naming and economics contracts record the same number, and a contract that ships a
different one is a defect rather than a later interpretation.

**Moment of payment:** after a free user has built a complete plan and seen the result, at the first
attempt to use a Pro workflow (save a fourth job, open the inventory ledger, start a cut ticket,
print a remnant label, run CSV import/export, or restore a notebook backup). There is **no**
pre-calculation paywall and no full-screen interstitial before a first useful result (brief
`FR-BILL-008`).

**Kill criteria (this change's own numbers, carried into `economics.json`):** `windowDays: 90`,
`minInstalls: 500`, `minRevenueUsd: 500`. Arithmetic: at $19.99 the store keeps 15%, so a sale nets
≈ $16.99 before tax/refund reserve; 30 sales in 90 days clears $500. `assumptionsUnverified` must
carry the missing conversion evidence honestly. The checkpoint-1 confirmation of 2026-10-26 covered
`OD-001`…`OD-005`; these thresholds were **not** put to the owner, so they are recorded as this
change's proposal and stay revisable by his word at any time — they are not presented as his decision.

**Rejected archetypes, in revenue terms** (required by the factory, brief §9):

- `ads_led_utility` — rejected: the persona is at a saw with both hands busy; a measured complaint
  theme in the category is advertising, and the brief forbids ads outright.
- `purchase_led_repeat_sales` — rejected: there is no per-use cost and nothing to re-sell; selling
  each job would be artificial.
- `purchase_only_no_ads` — rejected: the category's mature leaders are free-to-install with IAP, and
  the brief's funnel requires a free calculation before payment.
- `subscription` — banned by the owner's standing instruction; the app has no server and no
  recurring value to fund.

---

## A.11 Visual identity (declared before the UI is styled)

The brief's §7.1–7.2 direction is adopted as the **starting point**, then made slot-specific per
`.cursor/rules/visual-identity.mdc`. Declared in `store/studio.json` and the slot's `Color.kt`
**before** any screen is styled:

| Role | Direction |
|---|---|
| Surface | warm off-white paper (`#F4F1EA`-family), not pure white |
| On-surface | graphite near-black (`#1B1D1F`-family) |
| Primary accent | **industrial blue-teal** (`#0E5A6B`-family), not Material's default purple |
| Secondary / fields | iron grey-blue, low chroma |
| Success | muted workshop green — completed/validated only |
| Warning | amber — assumptions, stale plans, shortfalls |
| Error | oxide red — invalid values, destructive confirmation |
| Divider | thin neutral rules, used to organise tables rather than decorate cards |

**Complete Material 3 `ColorScheme` roles, light and dark.** Both schemes are declared in full; a role
left to an inherited default is a defect. The values below are derived from the direction above — warm
off-white paper, graphite near-black, **one** industrial blue-teal accent family, an iron grey-blue
field, muted green for validated/completed, amber for assumptions and shortfalls, oxide red for errors
— and they are the declaration that `store/studio.json` and the slot's `ui/theme/Color.kt` **must
agree on**. Two roles are declared beside the `ColorScheme` because Material 3 defines no warning or
success slot; they are slot tokens, not scheme roles.

| Role | Light | Dark |
|---|---|---|
| `primary` | `#0E5A6B` | `#86D2E2` |
| `onPrimary` | `#FFFFFF` | `#00363F` |
| `primaryContainer` | `#B3DFE8` | `#004E5C` |
| `onPrimaryContainer` | `#00202A` | `#A8E8F5` |
| `secondary` | `#4A5C63` | `#B3C8CF` |
| `onSecondary` | `#FFFFFF` | `#1D3238` |
| `secondaryContainer` | `#D3E4EB` | `#33484F` |
| `onSecondaryContainer` | `#0F1E24` | `#CFE6ED` |
| `tertiary` | `#4C6B45` | `#A8D3A0` |
| `onTertiary` | `#FFFFFF` | `#11340F` |
| `tertiaryContainer` | `#CDEBC5` | `#2C4E2A` |
| `onTertiaryContainer` | `#0A2008` | `#C4EBBE` |
| `error` | `#A83A2B` | `#FFB4A6` |
| `onError` | `#FFFFFF` | `#601408` |
| `errorContainer` | `#FFDAD3` | `#8A2A1B` |
| `onErrorContainer` | `#410E05` | `#FFDAD3` |
| `background` | `#F4F1EA` | `#121416` |
| `onBackground` | `#1B1D1F` | `#E5E1D8` |
| `surface` | `#F4F1EA` | `#121416` |
| `onSurface` | `#1B1D1F` | `#E5E1D8` |
| `surfaceVariant` | `#DBD7CD` | `#46443E` |
| `onSurfaceVariant` | `#4A4741` | `#C9C4BA` |
| `surfaceDim` | `#DCD8CE` | `#121416` |
| `surfaceBright` | `#F4F1EA` | `#383A3C` |
| `surfaceContainerLowest` | `#FFFFFF` | `#0C0E0F` |
| `surfaceContainerLow` | `#EFEBE2` | `#1A1C1E` |
| `surfaceContainer` | `#E9E5DC` | `#1E2022` |
| `surfaceContainerHigh` | `#E3DFD5` | `#282A2C` |
| `surfaceContainerHighest` | `#DDD8CE` | `#333537` |
| `outline` | `#7A766D` | `#938F85` |
| `outlineVariant` | `#CAC5BA` | `#46443E` |
| `inverseSurface` | `#303133` | `#E5E1D8` |
| `inverseOnSurface` | `#F2EFE7` | `#1B1D1F` |
| `inversePrimary` | `#8BD2DE` | `#0E5A6B` |
| `scrim` | `#000000` | `#000000` |

| Slot token (outside the `ColorScheme`) | Light | Dark |
|---|---|---|
| `warning` — assumptions, stale plans, shortfalls | `#7A5300` | `#FFC46B` |
| `warningContainer` | `#FFF3DC` | `#4A3200` |
| `onWarningContainer` | `#3D2A00` | `#FFE0B0` |

**Success is not a scheme role either.** A validated/completed state uses `tertiary` (muted green) as
its colour and a **shape and label** in addition to it; colour alone never carries a status
(brief §7.2, §11.3).

**Contrast is an obligation on the pairs the app actually draws.** Every foreground/background pair
used for text or for a meaning-carrying glyph SHALL reach **≥ 4.5:1** in **both** schemes — the
`on-X`/`X` pairs for all four colour families, `onSurface` over `surface`, `surfaceContainer*` and
`surfaceContainerLowest`, `onSurfaceVariant` over `surfaceVariant` and the container roles, and
`inverseOnSurface`/`inverseSurface`. `outline` and `outlineVariant` are stroke roles: they SHALL NOT
carry text, and their low contrast is Material 3's own construction, so they are reported rather than
gated. `scrim` is drawn only behind a modal surface at reduced opacity and never carries content.

**Measured at this revision, not asserted.** The 22 text-bearing pairs above were compared on
2026-10-25 by calling `contrastRatio` from `scripts/lib/hct.mjs` over exactly the values in these two
tables: the light scheme's minimum is **6.01:1** (`onTertiary`/`tertiary`), the dark scheme's minimum
is **5.60:1** (`onSurfaceVariant`/`surfaceVariant`), and every pair clears 4.5:1 with headroom. That
reading is about **this file's numbers only**; it is not evidence that a screen was built, rendered or
measured on a device, and `scripts/core/palette.mjs` re-measures whatever the slot actually declares.

This table is a **declaration to be measured, not a claim that it was measured in the built app**: at
slot time `scripts/core/palette.mjs` re-reads it against the slot's `Color.kt`, and a palette that
passes this file and fails the build is the defect the obligation exists to prevent.

**Mark:** a bar with a cut notch and a measured tick — drawn (vector), never a stock glyph, readable
at 48 dp, safe inside adaptive-icon masks. UI iconography comes from one licence-cleared set
vendored with `docs/icon-provenance.md`, **not** hand-rolled Canvas glyphs.

**Typography:** one highly legible sans; dimensions use tabular numerals; critical lengths are larger
than secondary metadata; nothing relies on colour alone. Light and dark themes both ship; the PDF is
always black-on-white and legible in greyscale.

**Spacing and shape are slot tokens, declared once and never hand-written at a call site.** The
scale is a 4 dp base grid, and these are the only spacing values any screen may use:

| Token | dp | Used for |
|---|---:|---|
| `spaceXs` | 4 | glyph-to-label gaps, inside a chip |
| `spaceSm` | 8 | within a row, icon-to-text, stacked metadata |
| `spaceMd` | 12 | between list rows' inner groups, chip padding |
| `spaceLg` | 16 | screen edge inset, between a field and its help text |
| `spaceXl` | 24 | between sections on a form |
| `spaceSection` | 32 | between the major groups of a screen |
| `spaceHero` | 48 | around a hero/stat panel, and the minimum touch target |

A value outside this table is a defect: it is how a screen loses the app's rhythm, and it is how an
unstyled-Material look returns one `dp` at a time. Shape roles are likewise declared, not defaulted:
`extraSmall = 4 dp`, `small = 8 dp`, `medium = 12 dp` for inputs and chips, `large = 16 dp` for panels
and sheets, and `extraLarge = 28 dp` for a hero surface. Tables, plan bars and cut tickets are
**rectangular** (`RectangleShape`) on purpose — a saw the user is about to start needs edges, not
pillows — and the rounded roles exist only for surfaces that are actually cards.

Both scales live in the slot's own `ui/theme/` (spacing as a `CompositionLocal` object beside
`MaterialTheme`, shape via `MaterialTheme.shapes`) so `scripts/core/uiux.mjs` can read the
declaration, and so a screen cannot invent `padding(13.dp)` without the number being visibly outside
the declared set.

The palette in those tables is the declaration `store/studio.json` and `Color.kt` share, and it must
not match another slot's declared palette — a catalogue of slots sharing one palette is the
near-duplicate evidence `.cursor/rules/visual-identity.mdc` forbids. `store/studio.json`
headline/kicker copy for the pack is authored at release, not before.

---

## A.12 Permissions, privacy, offline

- **Permissions in the merged manifest:** `com.android.vending.BILLING` (from the Billing
  capability) and `android.permission.CAMERA` **only** for QR scanning, requested at the moment the
  user taps `Scan label`, with a manual-ID fallback when denied. No storage, location, contacts,
  microphone, Bluetooth or `INTERNET` declared by the slot itself; if a dependency's manifest merges
  one in, it is disclosed in Data safety rather than denied (brief §8.5, §10.2).
- **No analytics, ads, crash telemetry, remote config or session replay.** Diagnostics are debug-only
  and contain no job, customer or stock data (brief `FR-SET-002`, §8.8).
- **Offline-first:** every core workflow — open, edit, optimize, execute, reconcile, label, export,
  backup/restore of local data — works in airplane mode. Only purchase and restore need the network
  (brief §0.5 #5, `FR-SET-003`).
- **Privacy policy** is published by the factory (`node scripts/publish-privacy.mjs --slot barstock`)
  and is reachable **from inside the app** (`slot.inAppPolicy`). Data safety declares the actual
  built app and its SDKs, not intentions (brief §10.2).
- **Data loss is stated, not implied:** Settings and first-run copy say the notebook is local, that
  uninstalling or losing the device without a backup loses it, and that Android system backup is not
  a substitute for the app's own export (brief `FR-SET-004`).
- **Android Auto Backup is switched off and excluded, not relied on.** `allowBackup="false"` **alone
  is insufficient**: on some devices device-to-device transfer still moves app-private data, and Auto
  Backup otherwise includes databases by default. The slot SHALL carry, and the release artifact
  SHALL be verified for, all three of: `android:allowBackup="false"` on `<application>`;
  `android:dataExtractionRules="@xml/data_extraction_rules"` with **both** `<cloud-backup>` **and**
  `<device-transfer>` excluding the notebook (the Room database and its `-wal`/`-shm` files, the
  DataStore files, and notebook exports under `filesDir`); and the legacy
  `android:fullBackupContent="@xml/backup_rules"` with the same exclusions for pre-API-31 devices. A
  **merged-manifest reading** of the release artifact SHALL be recorded, because the attributes that
  count are the merged ones and not the ones in this slot's own manifest. The full contract is §A.22;
  the copy SHALL NOT imply that the operating system keeps a copy of the notebook, and the only
  portable notebook backup in v1 is the user-initiated JSON export.
- **QR decoding is one path and one bundled dependency.** Scanning adds
  **`com.google.mlkit:barcode-scanning`**, the **bundled** model (not the Play-services-downloaded
  variant), used through **CameraX**; the version is pinned at freeze from the official release notes
  and is not guessed here (`D38`, §A.23). The dependency's **merged manifest** and every permission or
  component it merges SHALL be read and **disclosed** in Data safety and the pack, not denied and not
  waved through as "the library's business". No online-dependent scanner, no ZXing path and no second
  decoder behind a flag SHALL ship in v1, and the scan SHALL work on a clean install in airplane
  mode before the scan requirement is marked delivered.

---

## A.13 Stack, architecture and repository placement

- **Slot:** `apps/<date>-barstock/`, applicationId `com.gexetr.barstock`, Kotlin + Jetpack Compose +
  Material 3 + Gradle KTS, **one Gradle module** (`app`) with enforced package boundaries — the
  factory's default architecture, not a multi-module build (`.cursor/skills/android-architecture`,
  brief §8.2).
- **Packages** (the layer contract):

```
com.gexetr.barstock
├── domain/        pure Kotlin: Nm, LengthParser, KerfModel, Optimizer, PlanValidator,
│                  MaterialCompatibility, StockLedgerRules, entitlement policy interface
├── data/          Room entities/DAO/repositories, DataStore settings, migrations, backup IO
├── platform/      Billing, CameraX capture + bundled ML Kit barcode decoding, PDF renderer,
│                  share/SAF, haptics
└── ui/            Compose screens, navigation (Navigation 3), view models, components
```

**The `platform/` layer is not "CameraX/MLKit-free", and must not be described that way.** It owns the
CameraX capture pipeline and the bundled ML Kit barcode decoder, both behind one scan boundary that
`domain/` never sees, so the domain stays free of `android.*` while the scan path has exactly one
owner (§A.22, `D38`).

- `domain/` must compile and test **without Android**: a JVM unit-test module check fails the build
  if `domain/` imports `android.*`, `androidx.compose.*` or Room types.
- **Stack baseline, dated 2026-10-25 and re-verified at freeze.** Every value below is a reading from
  an official page on 2026-10-25, not a compatibility proof; `annex/platform-baseline.md` is the
  companion record and §A.23 states the prerequisite gate. A version this table does not give is
  written as *"pinned at version freeze from the official release notes"*, never guessed.

| Item | Value | Note |
|---|---|---|
| Compose BOM | `2026.09.00` | The live official setup page at audit time; the earlier "correction" to `2026.08.00` was a stale-cache error and is reversed |
| `compileSdk` | `37` | Required by stable Compose 1.12 |
| `targetSdk` | **`37`** project default, after the API-37 behaviour-change test gate passes | Play's current floor is `36`; both facts are recorded, never conflated |
| `minSdk` | `26` | Factory baseline |
| AGP | `9.4.1` (factory pin); **`9.1.1` is the floor** for Compose 1.12 + `compileSdk 37` | One Kotlin strategy: AGP built-in Kotlin **or** the external Kotlin plugin — never both |
| Gradle | `9.7.1` | Factory pin |
| Kotlin / Compose compiler | `2.3.21` | Must match each other and the AGP strategy |
| Navigation 3 | `1.2.0` stable, Compose-native | Navigation 2 is maintenance-only; do not introduce it |
| Material 3 Adaptive | `1.3.0` stable **plus** `androidx.compose.material3:material3-adaptive-navigation-suite` | `NavigationSuiteScaffold` does not resolve without the explicit artifact |
| Room | `2.8.5` | Dated reference; re-verify at freeze; KSP must match the Kotlin strategy |
| DataStore | `1.3.0` | Dated reference |
| Play Billing | `9.1.0` | Dated reference |
| QR | CameraX + bundled `com.google.mlkit:barcode-scanning` | Version pinned at freeze; never a Play-services-downloaded model |
| Native / 16 KB | deadline `2027-02-01` | Inspect the final AAB for `.so` files |
| Dependencies | stable only | No `+`, no alpha/beta/RC in the release graph |

**`targetSdk` 37 is a project default, and it is not the Play floor.** The two numbers answer
different questions: Play's requirement is a minimum this app must never fall below, while `37` is
this project's chosen target, and raising it SHALL be justified by the API-37 behaviour-change test
gate — edge-to-edge insets, predictive back, background work and the platform behaviours that changed
at API 37 — not by the version number alone. If that gate fails, the target stays `36` and this table
records the failure rather than the intention.

**One Kotlin strategy, deliberately chosen.** AGP 9's built-in Kotlin and the external
`org.jetbrains.kotlin.android` plugin are **one choice, never mixed**: applying both is a build that
resolves two compilers, and a KSP version that matches only one of them is a processor that silently
stops running. The slot SHALL apply exactly one of the two, SHALL record which one in
`gradle/libs.versions.toml`'s comment and in `design.md`, and SHALL pin KSP to the matching Kotlin
version. The factory default is AGP's built-in Kotlin (`AGENTS.md`).

**Dated candidates are not compatibility proof.** Room, DataStore, Billing and the QR dependency are
re-verified against their official release notes at version freeze, and the coherent graph — AGP,
Gradle, JDK, Kotlin strategy, compiler, KSP, BOM, navigation, adaptive and Billing — is proven by a
clean build plus the prerequisites in §A.23, not by this table agreeing with itself.
- **Persistence:** Room as the local source of truth, schema versioned from v1 with exported schemas
  and migration tests; DataStore for preferences; no file-based store of record.
- **Dependencies:** only what the brief needs. PDF generation and QR encoding must be locally
  rendered (no server). Every added library is checked for licence, size, merged permissions and
  offline behaviour; the client-secrets gate must stay clean (no paid API, no key).

---

## A.14 Additions beyond the brief (allowed: the app may be bigger, never smaller)

Each is additive, gated by the same quality bar, and may be cut only by the owner's words.

| ID | Addition | Why it completes the job |
|---|---|---|
| **ADD-001** | **Stocktake mode** — a cycle-count sheet that proposes count tasks, records actual counts as `ADJUSTMENT` movements and prints a variance summary. | The ledger is only credible if a shop can reconcile it against the rack without editing records. |
| **ADD-002** | **Share cut ticket as text** (`ACTION_SEND`, plain text) beside the PDF. | The person at the saw sometimes has no printer; the ticket must still reach them. |
| **ADD-003** | **Job material summary** — consumed stock at its cost basis and purchase cost, clearly labelled an estimate, with no "you saved" claim. | Answers "what did this job cost in material" without inventing a counterfactual. |
| **ADD-004** | **Minimum reusable length** setting; a remainder below it triggers the brief's "save anyway or scrap?" prompt. | Prevents a rack full of unusable stubs. |
| **ADD-005** | **Global search** across job title/reference/customer, material specs, offcut IDs and locations. | Finding the piece and the job is half the shop-floor job. |
| **ADD-006** | **Scan → act** shortcuts: from a scanned label, open the piece, consume it, move it, reserve it or scrap it. | The label exists to be acted on, not only read. |
| **ADD-007** | **Large-type toggle** that persists per device for shop mode. | Readability at arm's length without changing system settings. |
| **ADD-008** | **Backup health** — last successful export date in Settings, with a gentle reminder after a batch of completions, never on every launch. | Makes the honest "local data" warning actionable. |
| **ADD-009** | **Offcut "measure" flow** with a numeric keypad entry and an explicit confirmation, plus an optional photo of the label? **No** — no photo of stock in v1. | Keeps the measurement honest and text-only. |
| **ADD-010** | **Job close-out with recorded shortfall** — closing a job with unresolved parts requires a reason and is visible in History and the PDF. | Matches `FR-CUT-004` with an auditable trail. |

(ADD-009 deliberately stops at measured entry: image-based measurement is out of scope, brief §2.2.)

---

## A.15 Deviations and conflicts, with reasons

| ID | Conflict | Resolution | Why it is not a reduction |
|---|---|---|---|
| **DEV-001** | Owner's name is 34 characters; Play caps titles at 30. | Store title `BarStock: Cut Planner` (21); the full string is kept as the product descriptor and in listing copy. | A Play constraint, not a product cut; every word survives in the listing. |
| **DEV-002** | Brief says "Language at launch: English (United States)". | Ships `en-US` **and** `ru-RU`; `en-US` remains the default and the launch market. | An addition; the factory's born-multilingual baseline requires a second shipped language. |
| **DEV-003** | Brief's Stage 0 requires hands-on competitor benchmarking before freezing positioning. | Recorded as an owner-assisted release-gate task; phase-1 development does not wait on it, and **no competitor claim may be written before it is done**. | The brief's own rule is "do not write 'competitor does not support X' from store screenshots"; this keeps the honesty and unblocks the build. |
| **DEV-004** | The factory requires a `docs/ideation/` or `docs/research/` evidence file for `economicsRef`; the brief lives in `.kiln/`. | The brief is promoted to `docs/ideation/2026-10-23-barstock-cut-planner.md` (with its source URL register intact) before the contracts are authored; after scaffold it moves to `apps/<slot>/docs/`. | Process requirement, no product change. |
| **DEV-005** | The factory requires a derived `naming.json`; the owner supplied the name. | The owner's name enters the field as candidate #1 and must clear the same checks; a hard collision reopens the field with the owner informed. | Adds rigour; the owner's words remain decisive at checkpoint 1. |
| **DEV-006** | Brief §5 marks several requirements P2 ("later candidate"). | P2 items stay out of v1, exactly as the brief intends, and are listed in the coverage matrix as deferred with their trigger. | Following the brief, not shrinking the released product. |
| **DEV-007** | Brief §2.2 forbids angled/miter cuts in v1 unless research proves them essential. | Out of v1; a future change must add geometry, tests and UI together (`FR-OPT-016`). | Following the brief. |
| **DEV-008** | Brief §8.6 calls the JSON integrity checksum **optional**. | `reports-and-backup` always writes it and **refuses** a file without one (`DEC-report-09`). | A restore replaces the whole notebook, so an unverifiable file cannot be told apart from a damaged one; making it mandatory turns a silent risk into a named refusal. The direction is stricter than the brief, never smaller. |
| **DEV-009** | The brief sets no numeric backup limits; it only requires validation. | `reports-and-backup` refuses a file above **256 MiB**, more than **10 000** jobs, **200 000** parts or **500 000** movement rows, and an export above **500** labels per sheet run. | These are this change's own operational numbers, stated so a reader can revise them with evidence; they are labelled in `DEC-report-08` and `DEC-report-11` rather than presented as brief requirements. |

---

## A.16 Requirement ownership — which spec owns which brief IDs

**A brief section can have two owners, and that is by design.** The *behaviour* of a section and the
*presentation* of it are different jobs: "the parts screen keeps rows readable and the keyboard accepts
fractions" is a UI fact, while "a part's quantity is validated against the limits" is a domain fact.
Assigning both to one spec made this table contradict itself — §7.9 appeared under two capabilities and
§7.5–7.7 under two others — so the rule is stated instead of implied:

> **`workshop-experience` owns the presentation of every brief §7 UI section. The capability that owns
> the behaviour behind a section owns that behaviour. Where a section names both, the row below says
> which spec owns what, and neither spec may implement the other's half.**

| Capability spec | Owns | Does not own |
|---|---|---|
| `specs/cut-planning/spec.md` | brief §6.1–6.7 in full; `FR-OPT-001…017`; `FR-MAT-003`; `FR-JOB-008` (staleness); the balance invariant | any screen, any file, any stock write |
| `specs/job-workbook/spec.md` | `FR-JOB-001…007`, `009…013`; `FR-MAT-001,002,004…008`; brief §4.2; job/part/spec **rules** behind §7.5–7.7 | the layout of those screens (presentation), the import UI shell |
| `specs/stock-ledger/spec.md` | `FR-STK-001…015`; brief §4.5, §4.6; movements, offcuts, labels, scan, stocktake (ADD-001) | inventory screen layout, the label sheet's PDF (that is `reports-and-backup`) |
| `specs/cut-ticket-execution/spec.md` | `FR-CUT-001…009`; brief §4.4; **§7.9 shop mode in full** (behaviour *and* presentation — it is its own surface, not a variant of another screen); process death, idempotency | the plan it executes, any reconciliation movement |
| `specs/reports-and-backup/spec.md` | `FR-EXP-001…009`; brief §4.7, §7.11; PDF/CSV/JSON backup, share, restore validation, the **`backupHealth`** record | the Settings surface that shows the date (presentation) |
| `specs/pro-unlock/spec.md` | `FR-BILL-001…008`; brief §9; entitlement, price display, restore, the gate decision | where a gate appears on screen, the paywall's layout |
| `specs/workshop-experience/spec.md` | `FR-SET-001…007` (settings/privacy surface); brief §4.1, **§7.1–7.8 and §7.10** presentation, §7.12 microcopy, §10.3–10.4 failure presentation, §8.8–8.9 (with `cut-planning`); navigation, identity, accessibility, localization, states, performance | §7.9 (shop mode is `cut-ticket-execution`'s), any domain rule, any error *detection* (it presents the owning spec's error) |

The three overlaps this table used to create, resolved: **§7.9** belongs to `cut-ticket-execution`
alone, because saw mode is a full-surface mode with its own theme overlay, not a re-skin of the plan
screen; **§7.5–7.7** split into `job-workbook`'s rules and `workshop-experience`'s rendering; and
**§10.3–10.4** belong to `workshop-experience` as *presentation*, with each error's detection owned by
the capability named in its own specification's error table.

Shared decisions (units, kerf, entities, enums, money) live **only** in this annex; a spec cites them
and must not restate them in a way that could drift.

---

## A.17 What "not smaller than the brief" means, checkably

1. Every `FR-*` id in brief §5 appears in `annex/C-coverage-matrix.md` with either a spec requirement
   and a scenario, or a `DEFERRED (brief P2)` / `OUT (brief §2.2)` label and the brief's own words.
2. Every bullet of brief §11.1–11.4 (acceptance criteria) is a scenario or a `tasks.md` verification
   item.
3. Every required error state in brief §10.3 is a named scenario in the owning spec.
4. Every `never` in brief §13.6 is repeated as a `SHALL NOT` in at least one spec.
5. The engine test corpus of brief §6.7 is a required fixture list in `specs/cut-planning`.
6. Additions are labelled `ADD-*` (A.14) so a later reader can tell what the brief asked for from
   what this change added.
7. **Every `D23`–`D39` in `annex/D-second-audit-findings.md` is cited by at least one requirement or
   task in this change**, and a `D`-row with no enforcement home is a **defect in this change**, not a
   note about one: a rule that only the register asserts is a rule no gate reads. §A.24 enumerates
   each row against its annex home and its owning capability, and the register's own
   "Enforced by" column is the checkable half. The four `§D2-a`–`§D2-d` corrections are covered by the
   same requirement, because they correct an existing rule rather than add a domain decision.

---

## A.18 Checkpoint-1 decisions: recorded 2026-10-26

The owner reviewed this set on 2026-10-26 and answered in his own words: **«Да, всё так — записывай
мои слова как решение»**, together with an explicit choice of `BarStock: Раскрой и склад` as the
`ru-RU` title. These are therefore decisions, not proposals, and a later change to any of them needs
his words again — an agent may not re-open them by preferring another value.

| ID | Decision | **Decided** | Reversible until |
|---|---|---|---|
| OD-001 | Store title | `en-US` **`BarStock: Cut Planner`** / `ru-RU` **`BarStock: Раскрой и склад`** | first upload |
| OD-002 | Price | **$19.99** one-time | first purchase configuration |
| OD-003 | Free saved-job limit | **3** active jobs | release |
| OD-004 | Cut-ticket execution in Free | **Pro only**; the plan and its PDF stay free | release |
| OD-005 | Stocktake mode in v1 | **yes** (`ADD-001`) | release |
| OD-006 | Public-name clearance | still open — brief §16 steps 1–4 must run before the first upload | first upload |

**What this does not decide.** The owner decided the *values*; the three contracts that carry them
(`docs/ideation/plans/barstock.economics.json`, `…differentiators.json`, `…naming.json`) are authored
from this table and must agree with it field by field — `check-economics.mjs`, `check-naming.mjs` and
`check-differentiators.mjs` are what prove the agreement, and a contract that ships a different price,
count or title is a defect rather than a later interpretation. `OD-006` remains the owner's to close
because it is a search-and-clearance act, not a value: no program here can clear a name on Play.

Everything else in this annex is an engineering decision and is not put to the owner.

---

## A.19 Availability, reservation and consumption invariants

### A.19.1 The batch invariant

For every `InventoryBatch` `b`, in **every committed state** — not only at the end of a workflow:

```
physicalOnHand(b)          = Σ signed quantity effects of committed StockMovement rows for b
activeReservedQuantity(b)  = Σ r.quantity over StockReservation r
                             where r.batchId = b.id and r.status = ACTIVE
physicalOnHand(b) >= activeReservedQuantity(b) >= 0
```

- Both sides are **derived on read**; a stored balance or a reserved counter is a cache and SHALL NOT
  be the authority (§A.6, brief §8.4).
- `activeReservedQuantity(b)` is that **sum of `quantity`**, never a UI flag, never a count of pieces
  whose status happens to read `RESERVED` (`D23`).
- A **piece** reservation (`pieceId`, `quantity = 1`) reduces the candidate set for that piece and is
  not part of a batch's reserved sum; a **batch** reservation (`batchId`, `quantity ≥ 1`) is.
- `physicalOnHand` SHALL never be written directly by a screen; every change is a movement (§A.8).

### A.19.2 Refusals happen before mutation

- A manual `SCRAP`, `ADJUSTMENT` or `CORRECTION` — and a stocktake adjustment (`ADD-001`) or a
  `RECLASSIFICATION` — SHALL evaluate the **post-state** it would commit **before writing anything**,
  and SHALL refuse when that post-state breaks the invariant. A refusal SHALL name the reserving job
  and the shortfall (bars or quantity), and SHALL write nothing: no movement row, no zero-effect row,
  no reservation change.
- The refusal is a **blocking validation error with a remedy**, not a warning and not a dialog with
  "proceed anyway". Splitting one over-large removal into several smaller ones does not bypass it,
  because each is evaluated against the post-state it would create.
- No workflow SHALL take, re-purpose, "borrow" or silently release another job's reserved material,
  and no workflow SHALL release a reservation it does not own.

### A.19.3 The single exception: the reconciliation transaction

The **reconciliation transaction** is the only path allowed to reduce on-hand while closing precisely
the reservations the consuming execution owns — all-or-nothing, in one Room transaction (`D23`,
`D2-c`, §A.8, §A.20). It SHALL close only reservations whose `executionId` (or `adoptedByExecutionId`)
is that execution; everything else blocks. It is an exception to *how* the invariant is reached, never
to the invariant itself: the state it commits SHALL satisfy §A.19.1.

### A.19.4 `StockReservation` semantics

Field names are the `StockReservation` row of §A.6; the rules below are what those fields mean.

- A reservation is **job-scoped**: `jobId` is required and never null. A reservation without a job is a
  defect, because an unreservable hold is indistinguishable from lost material.
- Exactly one of `batchId` / `pieceId` is set. A piece reservation's `quantity` SHALL be exactly `1`.
- A reservation SHALL NOT be created against a purchase option (`D2-a`), an `ARCHIVED`/`SCRAPPED`/
  `CONSUMED` piece, or a quantity that would exceed availability.
- **Batch reservations are created at ticket start**, in the quantity the plan uses (`D2-b`).
- **Manual reservation of one piece**: a job MAY reserve one tracked offcut from Scan → act or from
  Inventory, for that job. A piece already reserved by a **different** job SHALL NOT be reservable
  again; a piece already reserved by the **same** job SHALL NOT gain a second reservation (`D2-b`).
- **Start adopts atomically.** The transaction that starts the ticket SHALL adopt the job's piece
  reservation (`adoptedByExecutionId`) together with creating its batch reservations; it SHALL NOT
  create a second reservation for the same piece. Adoption SHALL be refused when the reservation is
  not `ACTIVE`, belongs to another job, or names a piece whose status or length changed since the
  reservation was made.
- **Closing**: `CONSUMED` when the consumption that used the material closes it (`closingMovementId`
  set), `RELEASED` when no material was used and no movement is written. Both set `closedAt`. A closed
  reservation SHALL NOT be reopened; re-planning creates new rows.
- **Re-planning releases the job's own `ACTIVE` reservations before candidate selection**, so one job
  cannot reserve the same bar twice.
- A reservation is **not** a movement and SHALL NOT change `physicalOnHand` (§A.8).

### A.19.5 Reconciliation: an own reservation is not a conflict

Reconciliation SHALL validate **the physical state and the reservation owned by the same execution**
(`D2-c`). Four outcomes, decided before any write:

| Observed state | Verdict |
|---|---|
| The bar is held by an `ACTIVE` reservation this execution owns (or adopted) | **Expected.** Consume and close it in the same transaction. |
| The bar is held by another execution's `ACTIVE` reservation | **Block**, naming that execution and its job. |
| The reservation the plan relied on is missing or already closed | **Block**, naming the lost reservation. |
| The physical bar is gone, shorter than required, or of a different material | **Block**, naming the source conflict and the term that failed. |

Reconciliation SHALL NOT treat a self-owned reservation as evidence that the bar is free for anyone
else, and SHALL NOT release, re-create or re-point another execution's reservation.

### A.19.6 Job-effective availability, not a global version only

- On **any** stock-version mismatch the app SHALL re-read Room consistently and compare a
  **job-effective candidate digest** — the candidates and quantities this job can actually see, in a
  deterministic order — before deciding (`D2-d`).
- Digest unchanged: the mismatch SHALL **not** block; the app proceeds and records that it
  re-validated.
- Digest changed: the app SHALL block **before any write**, name the changed input, and offer
  recalculation.
- Execution start SHALL re-validate atomically, so a check made in the review and a check made at
  start cannot disagree. A purchase option is never part of either computation (`D2-a`, §A.7).

### A.19.7 Worked counter-example — a scrap refused by another job's reservation

Batch **B** holds **6** bars of 240 in. Job **A**'s execution has an `ACTIVE` batch reservation for
**2** bars. So `physicalOnHand(B) = 6`, `activeReservedQuantity(B) = 2`, and `6 >= 2 >= 0` holds.

| Operator action | Post-state it would commit | Verdict |
|---|---|---|
| Scrap **5** damaged bars (`SCRAP`) | on-hand `1`, reserved `2` → `1 < 2` | **Refused.** Nothing is written; the refusal names Job A and a shortfall of 1 bar. |
| Scrap **4** bars | on-hand `2`, reserved `2` → holds | Allowed. Job B can no longer reserve either remaining bar, because both are Job A's. |
| Scrap **1** more bar afterwards | on-hand `1`, reserved `2` → `1 < 2` | **Refused.** The guard is evaluated on the post-state, so it cannot be walked past one bar at a time. |

Job A then cuts one bar. Its reconciliation transaction consumes that bar (on-hand `1`), closes the
reservation of the cut bar as `CONSUMED`, and closes the reservation of the bar that was never used as
`RELEASED` — in **one** transaction, leaving `1 >= 0 >= 0`. If the closure were a second transaction,
the intermediate committed state would be `1` on-hand with `2` reserved, which is exactly the state
§A.19.1 forbids: that is why the exception in §A.19.3 is one transaction and not a second workflow.

---

## A.20 Predicted plan versus actual outcome

### A.20.1 `ExecutionBarOutcome` — one row per physical bar

Actual per-bar results live in `ExecutionBarOutcome`, **never** in `PlanBar` (`D26`). Field names are
the `ExecutionBarOutcome` row of §A.6; the constraints on those fields are:

| Field | Constraint |
|---|---|
| `executionId`, `planBarId` | **Unique together**: exactly one outcome per physical `PlanBar` of a reconciled execution. Re-resolving a remainder updates that row (`D32`). |
| `sourceKind` | `STOCK_OFFCUT` for a tracked piece, `BATCH_BAR` for one bar of a batch. |
| `sourceId?` | The `StockPiece.id` or `InventoryBatch.id` the plan bar named. |
| `sourceDisposition` | `CONSUMED` or `UNTOUCHED`. |
| `plannedLengthNm` | Copied from `PlanBar.lengthNm` at reconciliation, for variance display; never re-derived from the actual. |
| `actualSourceLengthNm?` | What the operator measured on the rack, when measured. |
| `actualRemainderNm?` | The measured remainder, `0` for none. Null means **not measured**, which is not the same as zero. |
| `remainderDisposition?` | `AWAITING_CONFIRMATION \| REUSABLE \| SCRAP \| NONE`, null until decided. |
| `offcutPieceId?` | The piece created for a reusable remainder; set only with `REUSABLE`. |
| `consumptionMovementId?` | The single full-source `CONSUMPTION` this outcome produced; set only with `CONSUMED`. |
| `overrideReason?` | Non-blank when `sourceDisposition` overrides a proposed `UNTOUCHED` (`D24`, `D32`). |
| `varianceAcknowledged`, `varianceNote?` | The narrow acknowledgement of §A.20.4; the note is required when the flag is `true`. |
| `createdAt`, `updatedAt`, `resolvedAt?` | `createdAt` is the reconciliation time and is never rewritten; a later resolution sets `updatedAt` and `resolvedAt` (`D32`). |

**Cardinality.** Exactly one outcome per **physical** `PlanBar` of a reconciled execution. A
purchase-option bar has **no** outcome, because it can never execute (§A.7, `D2-a`). An execution that
writes a consumption without its outcome row, or an outcome for a bar that does not exist, is
defective; the completion transaction writes both or neither (§A.8).

### A.20.2 `PlanBar` is prediction and stays prediction

- `PlanBar.remainderNm` is an immutable **predicted** value. Execution, reconciliation, reporting and
  restore SHALL NOT rewrite it, and `PlanBar` SHALL NOT carry `remainderDisposition` (`D26`, `D30`).
- Reporting SHALL present planned and actual in two columns; a single number that "is" both is the
  defect the audit found (`D26`).
- A restore SHALL validate outcomes independently from the plan: an outcome that disagrees with its
  prediction is a **recorded variance**, never a corrected prediction.

### A.20.3 What reconciliation proposes (D24)

- A plan bar with **no** `COMPLETED` step and **no** `PROBLEM` step SHALL be **proposed** as
  `UNTOUCHED` — including the all-`SKIPPED`, all-`REPLANNED` and mixed cases. "Not completed" is not
  "consumed".
- The operator SHALL confirm the physical outcome of **every** source; no proposal commits without
  that confirmation.
- Overriding a proposed-`UNTOUCHED` bar to `CONSUMED` SHALL require a non-blank reason, persisted on
  the outcome (`overrideReason`) **and** on the movement it produces (`StockMovement.reason`).
- A confirmed `UNTOUCHED` source SHALL close its reservation as `RELEASED` and SHALL write **no**
  physical movement — the bar is still on the rack, so nothing about it changed.

### A.20.4 Measured versus predicted variance (D28, D34)

- A measured remainder SHALL NOT be rejected merely for exceeding or falling short of
  `PlanBar.remainderNm`, and SHALL NOT be silently replaced by the predicted value.
- When the complete actuals are known — actual source length, every actual part length, kerf and
  trims — the balance SHALL close exactly:
  `actualSourceLength − Σ actual parts − cutCount·kerf − actualRemainder = 0`. A non-zero difference
  SHALL block, naming the failing term.
- When the balance is **not** reconstructable because a part's actual was not recorded, and the
  operator nonetheless settles the bar's outcome, the acknowledgement SHALL be persisted as
  `varianceAcknowledged = true` with a non-blank `varianceNote`, and the variance SHALL remain visible
  in the outcome row and the report. A remainder the operator did **not** measure is a deferral, not a
  variance, and is recorded as `AWAITING_CONFIRMATION` instead (§A.20.6).
- `varianceAcknowledged` SHALL NOT waive a reconstructable failure. A bare `true` with a blank note
  SHALL be refused.

### A.20.5 A missing choice is not a deferred decision (D30, D36)

- An **absent** remainder choice at the review step SHALL be a validation error that blocks
  confirmation, names the bar and offers the choices. It writes nothing and resolves nothing by
  default.
- An explicit `AWAITING_CONFIRMATION` SHALL be a **recorded operator decision** that survives
  reconciliation, is visible in the reconciliation summary, and stays answerable later. It does not
  block reconciling the job and SHALL NOT be counted as stock.
- The UI and the model SHALL NOT derive one state from the other: the blocking error SHALL NOT render
  as "pending", and the deferred decision SHALL NOT render as "not yet answered".
- `AWAITING_CONFIRMATION` SHALL exist only on a durable `ExecutionBarOutcome`, never on a prediction.

### A.20.6 Legal state combinations

The tuple `(sourceDisposition, actualRemainderNm, remainderDisposition, offcutPieceId, movements)` is
constrained to the rows below. Any other combination SHALL be refused on the write path **and** again
on restore (`D34`), naming the failing element.

| # | `sourceDisposition` | `actualRemainderNm` | `remainderDisposition` | `offcutPieceId` | Movements written |
|---|---|---|---|---|---|
| 1 | `CONSUMED` | `0` | `NONE` | null | exactly one full-source `CONSUMPTION` |
| 2 | `CONSUMED` | `> 0` | `REUSABLE` | **set** (piece length = `actualRemainderNm`) | one `CONSUMPTION` + one `OFFCUT_CREATED` |
| 3 | `CONSUMED` | `> 0` | `SCRAP` | null | one `CONSUMPTION` only — **no** `SCRAP` movement |
| 4 | `CONSUMED` | `> 0` | `AWAITING_CONFIRMATION` | null | one `CONSUMPTION`; `resolvedAt` null until resolved |
| 5 | `CONSUMED` | null (not measured) | `AWAITING_CONFIRMATION` | null | one `CONSUMPTION`; `resolvedAt` null — a **deferral**, not a variance claim |
| 6 | `UNTOUCHED` | null | null | null | **none**; reservation `RELEASED` |
| 7 | `CONSUMED` over an `UNTOUCHED` proposal | rows 1–5 as applicable | as applicable | as applicable | as applicable, **plus** non-blank `overrideReason` on outcome and movement |

**Illegal by construction**, among others: `UNTOUCHED` with any movement; `UNTOUCHED` with a
disposition or an offcut; `REUSABLE` without `offcutPieceId`; `offcutPieceId` with `SCRAP` or `NONE`;
a measured remainder `> 0` with `NONE` (that is material vanishing unaccounted); an **unmeasured**
`actualRemainderNm` with `NONE`, `REUSABLE` or `SCRAP` (a disposition asserting a physical result
nobody measured); `REUSABLE`/`SCRAP` with a zero remainder; a `SCRAP` movement from a remainder of an
already-consumed bar; a second outcome row for one `planBarId`; any outcome for a purchase-option bar.

**Deferral is not acknowledgement.** Row 5 records that the remainder is *undetermined*, which is why
it carries no variance claim and no note requirement; a variance acknowledgement belongs to a settled
outcome whose complete actuals could not be reconstructed (§A.20.4). The two SHALL NOT be rendered or
stored as each other (`D36`).

### A.20.7 Audit trail (D32)

- A later remainder resolution SHALL update the **same** outcome row — its `remainderDisposition`,
  `offcutPieceId`/`consumptionMovementId` as applicable, `resolvedAt` and `updatedAt` — and SHALL NOT
  append a second outcome for that `planBarId`.
- `createdAt` keeps the reconciliation time; a resolution SHALL NOT rewrite it as if the row had been
  created when the decision was made.
- An override's reason lives on the outcome **and** on the movement, and neither is derived from the
  other at read time: a movement whose justification exists only in another row is unexplained
  history.

### A.20.8 Restore validations

A restore SHALL re-run, against the **restored** model, every check in this section and refuse the
whole file rather than import a model it cannot validate (the refusal is
`reports-and-backup`'s `Restore validates a temporary model, then replaces in one transaction`; this
section states *what* is checked, not how the file is replaced). At minimum:

1. one outcome per physical plan bar, by the unique `(executionId, planBarId)` pair, and none for a
   purchase-option bar;
2. every row's tuple is one of the seven legal combinations above;
3. every `consumptionMovementId` resolves to a `CONSUMPTION` of the same source in the same execution,
   and there is exactly one per `CONSUMED` row;
4. every `UNTOUCHED` row has no movement and no offcut;
5. every `offcutPieceId` resolves to a piece whose length equals `actualRemainderNm`;
6. every referenced reservation exists, its `status` agrees with the outcome
   (`CONSUMED`/`RELEASED`), and its `closingMovementId` resolves when set;
7. the batch invariant of §A.19.1 holds for the restored ledger, batch by batch.

---

## A.21 Execution lifecycle and abandonment guard

`CutExecution.status` follows §A.5's closed set:
`NOT_STARTED → IN_PROGRESS → AWAITING_RECONCILIATION → RECONCILED`, with `ABANDONED` reachable **only**
through the guard below. The job's `CANCELLED` status is not an execution status and SHALL NOT be used
as a way to skip reconciliation.

### A.21.1 The exact pre-work predicate

An execution is **pre-work** if and only if all of the following hold (`D37`):

```
preWork(e) :=
      e.status ∈ { NOT_STARTED, IN_PROGRESS }
  and no CutStepExecution of e has status = COMPLETED
  and no CutStepExecution of e has status = PROBLEM
  and no CutStepExecution of e has a non-null actualNm
```

Consequences that SHALL be asserted, not assumed: a `SKIPPED` step alone does **not** make an
execution post-work (nothing physical happened); a single `COMPLETED` step, a single `PROBLEM` step or
a single recorded `actualNm` does; and an execution in `AWAITING_RECONCILIATION` or `RECONCILED` fails
the predicate by its status alone, before any step is read.

### A.21.2 Allowed abandonment

- Before physical work, a simple `ABANDONED` transition MAY run: it closes the execution's own
  `ACTIVE` reservations as `RELEASED` with **no** movement, sets `ABANDONED`, and records who did it
  and when.
- It SHALL still be confirmed explicitly by the operator, and it SHALL be recorded so History shows the
  decision rather than a ticket that quietly vanished.
- Only such an abandonment MAY say "no stock changed" — and only because, in that state, it is true.

### A.21.3 Refusal after physical-work evidence

- Once any physical-work evidence exists, the app SHALL keep the execution and its reservations and
  SHALL require **reconciliation** or the **correction flow**. It SHALL NOT offer a path that silently
  releases reservations, deletes the ticket, or closes the job around it.
- The refusal is a **blocking validation error with a remedy**, not a confirmable dialog — the text
  class this annex names is *block-with-remedy*, the same class as §A.20.4's balance refusal, so it
  cannot be satisfied by pressing "yes". Its resource key is
  `execution.abandon.blocked_physical_work`; its message SHALL state the counted evidence (completed
  steps, problem steps, measured steps) and name the two legal paths. Wording such as "no stock
  changed", "ticket discarded" or "nothing was cut" SHALL NOT be used in this state, because the claim
  would be false and the ledger is the only record the shop has.
- A stopped plan revision SHALL NOT become an abandonment path either: when a revision stops being
  current, ending the execution **without writing stock** is legal only while `preWork(e)` holds. After
  physical work, staleness SHALL route to reconciliation or correction exactly like any other
  post-work state.

---

## A.22 Backup isolation and the local-only contract

The notebook is local, and "local" SHALL mean **the operating system does not silently copy it**. The
slot SHALL carry, and the **release artifact's merged manifest** SHALL be checked for, all four of:

1. `android:allowBackup="false"` on `<application>`;
2. `android:dataExtractionRules="@xml/data_extraction_rules"` with **both** `<cloud-backup>`
   **and** `<device-transfer>` excluding the notebook — the Room database, its `-wal` and `-shm`
   files, the DataStore files, and notebook exports under `filesDir`;
3. the legacy `android:fullBackupContent="@xml/backup_rules"` with the same exclusions, for
   pre-API-31 devices;
4. a **merged-manifest reading** recorded in the verification record, proving the final attribute
   values rather than the values this slot's own manifest declares.

**`allowBackup="false"` alone is insufficient.** On some devices, device-to-device transfer still moves
app-private data, and Auto Backup otherwise includes databases and shared preferences by default. A
slot that carries only the attribute has disabled neither channel; that is why (2) and (3) are separate
obligations and why (4) reads the artifact instead of the source.

- The only **portable** notebook backup in v1 is the user-initiated JSON export
  (`reports-and-backup` owns its manifest, checksum, limits and restore validation). There is no cloud
  sync, no account, and no dependency on the system backup as a restore source.
- Device-only settings are excluded from notebook transfer deliberately: a restored notebook SHALL NOT
  import another device's preferences, unit display or shop branding.
- Copy that says the notebook is local SHALL NOT imply that the operating system keeps a copy of it.
  Settings and first-run text state the consequence plainly (§A.12): uninstalling or losing the device
  without an export loses the notebook.
- **Honest limit.** Reading the merged manifest proves the declared flags; it does not prove each
  manufacturer honours them. That last reading is a device test (a second device or a factory-reset
  cycle), and until it is run the claim is `UNVERIFIED`, never a pass.

---

## A.23 Platform, toolchain and dependency baseline

`annex/platform-baseline.md` is the dated companion record; the values and their notes are §A.13's
table. In summary: Compose BOM `2026.09.00`; `compileSdk 37`; `targetSdk 37` as this project's default
after the API-37 behaviour-change gate (Play's floor of `36` recorded separately, never conflated);
`minSdk 26`; AGP `9.4.1` pinned with `9.1.1` as the floor for Compose 1.12 + `compileSdk 37`; Gradle
`9.7.1`; Kotlin / Compose compiler `2.3.21`; Navigation 3 `1.2.0`; Material 3 Adaptive `1.3.0` plus
the explicit `androidx.compose.material3:material3-adaptive-navigation-suite` artifact; Room `2.8.5`,
DataStore `1.3.0` and Play Billing `9.1.0` as dated references to re-verify at freeze; CameraX plus
**bundled** `com.google.mlkit:barcode-scanning` as the only QR path (`D38`); the 16 KB native-page
deadline `2027-02-01`; and a stable-only release graph.

**Prerequisites before any feature code.** Three things SHALL pass, in this order, before an agent
writes a business feature:

1. a **clean debug build** of the scaffold (`assembleDebug`) with no warnings promoted to silence;
2. **Room / KSP processing** — the schema exported to `schemas/`, a migration test present from v1, and
   the processor running under the chosen Kotlin strategy rather than silently skipped;
3. **one minimal Compose UI test** that renders a screen and asserts one semantic node — the smallest
   proof that the Compose compiler, the BOM and the test wiring agree.

**This is a prerequisite gate, not proof of compatibility.** The three checks show the documented graph
compiles and one screen renders; they cannot show that every later dependency resolves against it, that
a device honours API-37 behaviour, or that a screen is usable at the saw. A version table is evidence of
a **checked date**, not of a working product, and a worker SHALL NOT report "toolchain verified" on the
strength of the table.

**One Kotlin strategy.** AGP's built-in Kotlin and the external Kotlin plugin are one deliberate
choice, never mixed, and KSP SHALL match whichever is chosen (§A.13). KSP drift is silent: the build
succeeds, the processor does not run, and the failure appears later as a missing generated class.

---

## A.24 Audit integration, precedence and the honest limits of this specification

### A.24.1 Precedence

§A.0 states the order; this section states what the 2026-10-25 revision added to it.
`annex/D-second-audit-findings.md` is normative **at the same level as this annex** — annex A owns
definitions, annex D owns the second audit's corrections, and a disagreement between them is reported
rather than settled by preference. `annex/E-modern-ui-acceptance-gate.md` is a **binding gate for UI
acceptance only**: it decides whether a screen counts as delivered, not what the app computes or
writes. A capability spec may add local detail to any of the three and may weaken none of them.

### A.24.2 The audit rows and where each one lives

Every row below is integrated: it has an annex A home and an owning capability, and the register
(`annex D`) names the exact requirement titles and task ids on its side. A row with no enforcement home
is a defect (§A.17 clause 7).

| ID | Annex A home | Owning capability |
|---|---|---|
| `D23` | §A.19, §A.8 | `stock-ledger` |
| `D24` | §A.20.3 | `cut-ticket-execution` |
| `D25` | §A.0, `annex E` | `workshop-experience` |
| `D26` | §A.6, §A.20.1–20.2 | `stock-ledger` |
| `D27` | §A.5, §A.8, §A.20.6 | `stock-ledger` |
| `D28` | §A.20.4 | `cut-ticket-execution` |
| `D29` | §A.8, §A.20.6 | `stock-ledger` |
| `D30` | §A.5, §A.6, §A.20.5 | `stock-ledger` |
| `D31` | §A.8, §A.20.6 | `stock-ledger` |
| `D32` | §A.20.7 | `stock-ledger` |
| `D33` | §A.8, §A.20.6, §A.24.4 | `stock-ledger` |
| `D34` | §A.20.4, §A.20.6, §A.20.8 | `stock-ledger` |
| `D35` | §A.17, §A.24.3 | `annex C` (with `pro-unlock`) |
| `D36` | §A.20.5 | `cut-ticket-execution` |
| `D37` | §A.21 | `cut-ticket-execution` |
| `D38` | §A.12, §A.13, §A.23 | `stock-ledger` |
| `D39` | §A.17, §A.24.3 | `annex C` (with `pro-unlock`) |
| `D2-a` | §A.7, §A.19.6 | `stock-ledger` |
| `D2-b` | §A.19.4 | `stock-ledger` |
| `D2-c` | §A.19.5, §A.20.1 | `stock-ledger` |
| `D2-d` | §A.19.6 | `cut-ticket-execution` |

### A.24.3 Traceability: 86 identifiers, and the correction that keeps it 86

The unchanged brief contains **86** distinct `FR-*` identifiers, including all eight `FR-BILL-*`; all
86 are individually mapped in `annex/C-coverage-matrix.md` (`D35`). An intervening audit counted **78**
by dropping the `FR-BILL-*` family; **86 is the only count this change states**, and the correction is
printed here rather than left as a footnote so no reader has to decide which number is current
(`D39`). The count is a **result** of the mapping, never an input: no requirement may be inferred from
the number and none may be invented to reach it.

**The honest limit of that claim is a source gap, not a mapping gap, and on 2026-10-26 the gap was
closed by measurement rather than by assertion.** The brief was absent from this workspace when the
second audit ran (annex D §D.5); the owner then placed it at `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md`
and it was read and counted in this session:

```text
Test-Path .kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md     → True   (99 595 bytes, 2026-10-25 23:47)
(rg -o "FR-[A-Z]+-[0-9]{3}" <brief> | Sort-Object -Unique).Count → 86
(… same extraction over annex/C-coverage-matrix.md …).Count     → 86
Compare-Object over the two sets                        → 0 one-sided entries, both directions
FR rows in the matrix                                   → 86, each with an owner and a `Where` cell
node scripts/check-annex-traceability.mjs                → citations 235, unresolved 0
```

The mapping is therefore **proven to be complete in both directions**: every identifier the brief
prints is in the matrix, and every identifier the matrix prints is in the brief. That is a stronger
claim than the earlier `traced` one and a narrower one than "the products agree" — it says the *set*
matches, not that a citation covers the sentence it credits. What it does not establish, stated here so
the limit travels with the claim: the matrix was still authored from the audit's copy of the brief, so a
requirement whose *meaning* the matrix mis-summarised would still pass this check. The semantic half
stays the reader's, and §A.24.5 says so.

### A.24.4 The brief's "scrap movement" phrase, resolved where it is quoted

The brief's phrase "scrap movement" is ambiguous, and it is resolved once here so a later quotation
cannot reopen it (`D33`): **a remainder of an already-consumed source bar is an outcome, not a
movement, and `MovementType.SCRAP` applies only to material that already exists in inventory.** Wherever
the phrase is quoted, that sentence SHALL appear in the same passage, and it SHALL NOT be paraphrased
into "write a scrap movement for the remainder". The remainder is still recorded, still reported and
still excluded from stock — **once**, not twice.

### A.24.5 What this specification does not prove

**No Android source exists in this workspace, so nothing here is a result.** Every claim of the
following kinds is `NOT RUN`, and where it waits on an implementation or a Play environment it is
`BLOCKED`:

- no Gradle build, no dependency resolution, no Room/KSP compile, no Compose compile;
- no unit test, no instrumentation test, no screenshot test, no accessibility scan;
- no device run, no screenshot, no merged-manifest reading of a release artifact;
- no Billing purchase, acknowledgement, refund or revocation;
- no AAB, no 16 KB native-page inspection, no Play Console or release check.

**The static readings this revision does have are narrow and are named as such.** `node
scripts/check-annex-traceability.mjs` proves that the requirement titles `annex C` cites exist in the
specs it credits — it does not prove a citation covers its brief sentence, and it does not read this
annex at all, so this revision cannot change its verdict. The palette figures in §A.11 were measured
by calling `contrastRatio` from `scripts/lib/hct.mjs` over the values in that table on 2026-10-25;
that measures the **declaration**, not a screen. `openspec validate app-barstock` (not run in this
revision) and `check-annex-traceability.mjs` are document checks: a green run says these documents
agree with each other, which is the weakest useful claim in this change.

**Two companion annexes are cited, and citing them is not auditing them.**
`annex/E-modern-ui-acceptance-gate.md` holds the UI-acceptance contract and
`annex/platform-baseline.md` the dated toolchain record; both were authored in this same revision, and
this annex states their **scope** — E governs UI acceptance only, the baseline is a checked date and
never compatibility — without vouching for their content. If either is missing when this change is
read, that is a **defect to land**, never a licence to soften the rule it was reserved to hold.

**And the specification cannot prove an implementation honours it.** It states obligations and their
enforcement homes; whether shipped code satisfies them is answered by the requirement scenarios, the
task ids and the recorded device evidence — none of which this document contains. A green document
check is not an approval of the app.
