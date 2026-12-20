# Design: BarStock — Cut Planner & Inventory

## Context

BarStock is an offline-first Android shop-floor tool for small fabrication businesses that cut linear
stock. Its product promise is a **closed loop**: plan a job against material that physically exists,
cut it at the saw, and leave an accurate record of what is left — with the remnants findable and
reusable on the next job.

**Normative inputs**, in precedence order (annex A §A.0):

1. `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md` — principles (§0.5), out-of-scope (§2.2), never-list
   (§13.6).
2. `annex/A-normative-decisions.md` — units, the kerf model, enums, entity names, the free/Pro
   boundary, identity, additions.
3. `annex/D-second-audit-findings.md` and `annex/E-modern-ui-acceptance-gate.md` — normative registers
   (annex A §A.24.1). Annex D sits at the same precedence level as annex A and owns the 2026-10-25
   corrections (`D23`–`D39`, `D2-a`–`D2-d`); annex E is binding on UI acceptance only and decides
   whether a screen counts as delivered, never what the app computes or writes.
4. The seven capability specs under `specs/`.
5. This document — architecture and trade-offs only. Where it disagrees with a spec, the spec wins.
6. `tasks.md`.

This document therefore does **not** restate product rules. It answers one question: *how is this
built so that the arithmetic cannot silently drift and stock cannot be double-spent?*

## Goals / non-goals

**Goals**

- One exact integer measurement core, usable and testable without Android.
- One kerf/end-trim definition consumed by optimizer, validator, plan view, cut ticket, PDF and
  reconciliation.
- Inventory mutates only through an append-only movement ledger, in one transaction, keyed once; a
  reservation holds material without mutating it, and an outcome records what happened without
  rewriting the prediction the shop was shown.
- A plan is inert until it is saved and current; a stale plan cannot be executed.
- The app is usable at the saw with one hand, in bright light, offline.
- A free user can evaluate the real engine before paying; nothing already created is ever locked.

**Non-goals (v1)**

- 2D nesting, CNC/G-code, ERP, supplier ordering, cloud sync, multi-user, AI measurement, thermal
  printer drivers, miter geometry (brief §2.2; annex A §A.15 DEV-007).
- Multi-module Gradle build. One module with enforced package boundaries is the factory default and
  is sufficient at this scope; splitting now would cost build time for no correctness gain.

## Architecture

```
com.gexetr.barstock
├── domain/                       pure Kotlin — no android.*, no Room, no Compose, no Billing
│   ├── measure/                  Nm, LengthParser, LengthFormatter, DisplayPrecision
│   ├── planning/                 PlanInput, Optimizer, ExactSearch, BestFit, PlanValidator,
│   │                             KerfModel, PlanResult, SolverStatus, UnplacedReason
│   ├── material/                 MaterialSpec identity, compatibility rules
│   ├── ledger/                   MovementType, ledger rules, balance derivation, StockReservation
│   │                             invariants, ExecutionBarOutcome, and the reconciliation plan
│   │                             (outcome rows + movements + reservation closures) built before
│   │                             any write
│   ├── execution/                step sequencing, status transitions, completion rules, and the
│   │                             outcome proposal (CONSUMED | UNTOUCHED) derived from physical
│   │                             evidence, never from step status alone
│   └── entitlement/              ProPolicy interface, Feature enum, PolicyResult
├── data/                         Room entities/DAO/converters/repositories (including
│                                 StockReservation and ExecutionBarOutcome), migrations,
│                                 DataStore settings (AppSettings + BackupHealth), backup
│                                 reader/writer, CSV parser
├── platform/                     BillingClient wrapper, PdfDocument renderers,
│                                 FileProvider/SAF share, clock, and the QR path:
│                                 CameraX + bundled ML Kit barcode-scanning QR scanner
└── ui/                           Navigation 3 host, screens, view models, slot components, theme
```

**Dependency rule, and how it is enforced.** `domain/` may depend only on the Kotlin standard
library. A Gradle check (`:app:verifyDomainPurity`) scans `domain/**` for `android.`, `androidx.`,
`com.google.` and fails the build on a match, and a JVM-only unit-test source set proves `domain/`
compiles without the Android Gradle Plugin. This is the mechanism that keeps brief §13.3's "pure and
independently testable" true after the first deadline. The one scan path lives entirely in
`platform/` — CameraX capture plus the bundled ML Kit decoder behind a single boundary — and
`domain/` receives only a resolved opaque token, never a camera frame and never a decoder type
(annex A §A.13, `D38`).

### Stack baseline (dated 2026-10-25, re-verified at freeze)

Every value below is a reading from an official page on 2026-10-25, not a compatibility proof
(`annex/platform-baseline.md` §P.1, annex A §A.23). A version this table does not give is written
as *"pinned at version freeze from the official release notes"*, never guessed.

| Item | Value | Note |
|---|---|---|
| Compose BOM | `2026.09.00` | live official setup page at audit time |
| `compileSdk` | `37` | required by stable Compose 1.12 |
| `targetSdk` — project default | `37` | reached only after the API-37 behaviour-change test gate passes |
| `targetSdk` — Play floor | `36` | a publishing requirement, recorded separately and never conflated with the default |
| `minSdk` | `26` | factory baseline |
| AGP | `9.4.1` factory pin; **`9.1.1` floor** for Compose 1.12 + `compileSdk 37` | one Kotlin strategy, never both |
| Gradle | `9.7.1` | factory pin |
| Kotlin / Compose compiler | `2.3.21` | must match each other and the AGP strategy |
| Navigation 3 | `1.2.0` stable | Compose-native; Navigation 2 stays out |
| Material 3 Adaptive | `1.3.0` plus `androidx.compose.material3:material3-adaptive-navigation-suite` | `NavigationSuiteScaffold` does not resolve without the explicit artifact |
| Room | `2.8.5` | dated reference; re-verify at freeze; KSP must match the Kotlin strategy |
| DataStore | `1.3.0` | dated reference |
| Play Billing | `9.1.0` | dated reference |
| QR | CameraX + bundled `com.google.mlkit:barcode-scanning` | version pinned at freeze; never a Play-services-downloaded model |
| Native / 16 KB | deadline `2027-02-01` | inspect the final AAB for `.so` files |
| Dependencies | stable only | exact versions; no `+`, no alpha/beta/RC in the release graph |

- **One Kotlin strategy.** AGP 9's built-in Kotlin is this change's choice (annex A §A.13,
  `annex/platform-baseline.md` §P.2.1); the external `org.jetbrains.kotlin.android` plugin is never
  applied beside it, and KSP and the Compose compiler are pinned to the same Kotlin version.
- **The API-37 target is a product decision, not a publishing one.** Raising `targetSdk` to `37`
  follows the behaviour-change gate for edge-to-edge insets, predictive back and background work;
  if that gate fails the target stays `36` and the failure is recorded rather than the intention
  (annex A §A.13, `annex/platform-baseline.md` §P.4.1).
- **Prerequisites before feature code**, in order: a clean `assembleDebug`, Room/KSP processing with
  an exported schema and a v1 migration test, and one minimal Compose UI test asserting a semantic
  node (annex A §A.23, `annex/platform-baseline.md` §P.3). A version table is evidence of a checked
  date, not of a build.

### Data model

Room is the local source of truth (brief §8.4). Entities and field names are annex A §A.6 verbatim;
this section records only the *relationships and invariants* the schema must carry.

```
Job 1─* Part
Job 1─* PlanRevision 1─* PlanBar
PlanRevision 1─1 CutExecution 1─* CutStepExecution
CutExecution 1─* ExecutionBarOutcome
ExecutionBarOutcome *─1 PlanBar                      unique (executionId, planBarId)
StockReservation *─1 (InventoryBatch | StockPiece)   exactly one of the two; a piece is quantity 1
StockReservation *─1 Job
StockMovement *─1 (MaterialSpec, InventoryBatch?, StockPiece?, Job?, CutExecution?, PlanRevision?)
InventoryBatch *─1 MaterialSpec
StockPiece     *─1 MaterialSpec
StockOption    *─1 MaterialSpec
MaterialSpec 1─* (Part, StockOption, InventoryBatch, StockPiece, StockMovement)
```

- Foreign keys are declared and enforced; a dangling reference is a bug, not a row.
- `Part.requestedNm`, `PlanBar.*Nm`, `StockPiece.lengthNm`, `StockMovement.deltaLengthNm` are
  `Long` columns with a check constraint `> 0` where the domain requires it.
- `CutExecution.completionKey` carries a **unique index** — this is the idempotency mechanism, not a
  convention.
- `StockMovement` is append-only: no `UPDATE`, no `DELETE` in any DAO. The DAO surface for it is
  `insert` and `query`. There is no other write method, so a screen physically cannot rewrite
  history.
- **`PlanBar` is immutable prediction, and the schema has no column for a result.** It carries
  `remainderNm` and no disposition, no measured value and no offcut reference;
  `remainderDisposition` is not a `PlanBar` column at all. Actual results live only in
  `ExecutionBarOutcome` (`D26`, `D30`, annex A §A.20.2), and reporting, reconciliation and restore
  read the two independently, so an outcome that disagrees with its prediction is a recorded
  variance rather than a rewritten plan.
- **`ExecutionBarOutcome` is unique on `(executionId, planBarId)`**, enforced by a unique index —
  exactly one row per physical `PlanBar` of a reconciled execution, and a later remainder resolution
  updates that row instead of appending a second (`D32`, annex A §A.20.1, §A.20.7). A
  purchase-option bar has **no** outcome because it can never execute (`D2-a`, annex A §A.7), so the
  `*─1 PlanBar` edge is a foreign key with an invariant beside it, not a widening of what may
  execute.
- **`StockReservation` is the substrate for the batch invariant.** It is the single owning row for
  `physicalOnHand >= activeReservedQuantity >= 0`: `activeReservedQuantity(batch)` is the sum of
  `quantity` over `ACTIVE` reservations for that batch, derived on read and never a stored counter
  or a UI flag (annex A §A.19.1, §A.19.4). Exactly one of `batchId`/`pieceId` is set, a piece
  reservation's `quantity` is exactly `1`, and `jobId` is never null. A reservation is not a
  movement and never changes `physicalOnHand`; only the reconciliation transaction may close one as
  `CONSUMED` while reducing on-hand, all-or-nothing (annex A §A.19.3).
- `PlanRevision.inputDigest` is a SHA-256 over the canonical snapshot, and `snapshotJson` keeps that
  snapshot; `state` is derived at read time by re-deriving the job-effective candidate digests from
  the saved snapshot and from today's inventory, so a plan cannot stay "current" because a writer
  forgot to mark it stale (annex A §A.19.6).
- Schema version 1 ships with exported schemas committed; migrations are tested from each released
  fixture (brief §8.4, §11.4.4).

### Preferences and the two DataStore records

DataStore holds **two** typed records, and where a value lives is a rule rather than a preference:

| Record | Holds | Why not the other |
|---|---|---|
| `AppSettings` | `defaultUnit`, `displayPrecision`, `kerfProfiles[]`, `activeKerfProfileId`, `defaultTrimStartNm`, `defaultTrimEndNm`, `minReusableNm`, `objective`, `costVisible`, `shopName?`, `logoUri?`, `largeTypeShopMode`, `backupReminder` | These change how the app computes or looks — a plan revision's `inputDigest` covers the ones that change a cut, so they must be readable synchronously at plan time |
| `BackupHealth` | `lastExportedAtUtc?`, `lastExportSchemaVersion?`, `lastReminderAtUtc?`, `reminderSnoozedUntilUtc?` | These are facts about the past, never inputs to a calculation; a restore replaces the notebook but **must not** rewrite this record, and the unexported-job count is derived from `Job.updatedAt` on read so no counter can go stale (`FR-EXP-008`, `ADD-008`, annex A §A.6) |

`BackupHealth.lastExportedAtUtc` is written only after an export closed its stream successfully —
never by a cancelled picker, a failed provider write, or a restore. That single rule is what makes
"your notebook was last backed up on …" a claim the app can stand behind.

### The measurement core

`Nm` is a `@JvmInline value class` over `Long` nanometres (annex A §A.3). The parser is a pure
function returning a closed result type:

```kotlin
sealed interface ParseOutcome {
  data class Parsed(val nm: Nm, val normalized: String) : ParseOutcome
  data class Rejected(val reason: ParseReason, val detail: String) : ParseOutcome
}
```

The formatter takes `(Nm, DisplayPrecision, Unit)` and returns either an exact string or an exact
decimal plus an "inexact at this precision" flag — never a rounded physical length. Totals are
computed by summing `Long`s in the domain, once; no consumer re-sums in the renderer.

**Rejected alternatives.** Storing `Double` inches with a display formatter (brief §6.1 forbids it —
floating point is not associative, so a bar can fail to balance by an epsilon that no test can pin
down); storing a rational `BigInteger` pair (exact, but the optimizer does tens of thousands of
comparisons and the arithmetic would dominate; `Long` nanometres covers 60 ft at 1/64 in with room
to spare).

### Kerf and the balance equation

`KerfModel` is the only place the cut-count convention exists. It exposes:

```kotlin
fun cutCount(partCount: Int, trimStart: Boolean, trimEnd: Boolean, remainder: Boolean): Int
fun balance(bar: PlanBarInput): BarBalance   // residuals, never throws
```

The optimizer and validator both call it; the plan view, cut ticket and PDF read the numbers the
validator produced off the saved revision, so they cannot disagree. The two worked examples in annex
A §A.4 become `CT-*` fixtures and the golden values in the UI tests.

### Optimizer

```
PlanInput ──▶ ExactSearch (≤ budget)  ──▶ PlanResult(PROVEN_OPTIMAL)
          └─▶ BestFitDecreasing       ──▶ PlanResult(BEST_FOUND)
                            └─ unplaced ─▶ PlanResult(INFEASIBLE | FEASIBLE)
PlanResult ──▶ PlanValidator ──▶ PlanRevision (saved) ──▶ CutExecution
```

- `ExactSearch` is branch-and-bound over distinct part lengths ordered by length, with a
  lower-bound prune of "remaining buyable length ÷ longest remaining part". A `PROVEN_OPTIMAL` label
  is emitted only when the search exhausted every branch that could tie or beat the incumbent.
- `BestFitDecreasing` runs when the node budget is exceeded, with the deterministic tie-breakers of
  annex A §A.7, so the same input always yields the same plan.
- Both run on `Dispatchers.Default` inside a use case that exposes `progress` and checks a
  cancellation flag at every node boundary. Cancellation returns `CANCELLED` and the caller saves
  nothing.
- `PlanValidator` is a separate object with no shared mutable state; it recomputes the balance of
  every bar from the ordered step list rather than re-reading the solver's own arithmetic.

**Rejected alternatives.** An ILP/CP solver library (`ojAlgo`, OR-Tools): licence, size and
APK-weight cost for a problem whose realistic instances are two or three stock lengths and a few
dozen parts, and it would invite a "proven optimal" claim over a model nobody in this repository can
audit. A greedy-only solver: it cannot ever earn the `PROVEN_OPTIMAL` label the brief's honesty
rule allows for small cases, which would make the label dead code.

### Inventory and reconciliation

The ledger is the truth. `StockRepository` exposes:

```kotlin
fun onHand(specId: MaterialSpecId): Flow<OnHand>          // derived from movements
suspend fun apply(plan: ReconciliationPlan, completionKey: String): Result<ReconciliationApplied>
```

`apply` is the only writer. `domain.reconcile(...)` returns a `ReconciliationPlan` — the outcome
rows, the movement list, the reservation closures and the derived job/part actuals — built purely in
the domain (unit-testable without Android), and `apply` writes the whole plan inside one
`withTransaction`. The completion flow:

```
CutExecution(completionKey = "uuid-v4")   ← created once, at ticket start
  confirm ──▶ domain.reconcile(execution, confirmations) : ReconciliationPlan
                 ├─ outcomes     : one ExecutionBarOutcome per physical PlanBar
                 │                 (sourceDisposition CONSUMED | UNTOUCHED)
                 ├─ movements    : one full-source CONSUMPTION per consumed bar
                 │                 one OFFCUT_CREATED per confirmed REUSABLE remainder
                 │                 nothing for a SCRAP or NONE remainder
                 ├─ reservations : CONSUMED for a consumed bar (closingMovementId set)
                 │                 RELEASED for a confirmed-untouched bar
                 └─ actuals      : completed and failed quantities per job and part
          ──▶ StockRepository.apply(plan, completionKey)
                 ├─ INSERT movements (unique idempotency keys)
                 ├─ INSERT outcome rows (unique (executionId, planBarId))
                 ├─ CLOSE the reservations this execution owns
                 ├─ UPDATE execution.status = RECONCILED, job + part actuals
                 └─ all or nothing; a duplicate completionKey is a no-op returning the first result
```

- **One full-source consumption.** Consuming a source bar writes **exactly one** `CONSUMPTION` for
  the whole bar — `deltaQuantity = −1` for one bar of a batch, the piece's whole `lengthNm` for a
  tracked offcut. The cuts themselves write no movements; the bar leaves inventory once (annex A
  §A.8).
- **A remainder marked `SCRAP` creates no movement.** The brief's requirement that a scrap never
  appear as an inventory deduction is resolved here: a remainder of an already-consumed source bar
  is an **outcome**, not a movement.
  It is recorded once on `ExecutionBarOutcome.remainderDisposition`, creates no piece and carries no
  quantity; `MovementType.SCRAP` applies only to material that already exists in inventory and is
  being discarded from the rack (`D27`, `D33`, annex A §A.8, §A.20.6). No path — reconciliation, a
  scan shortcut, a correction, a stocktake or a restore — writes a second negative movement for such
  a remainder, and no worked example may show one (`D29`, `D31`).
- **A reusable remainder is the only thing that creates a piece.** `OFFCUT_CREATED` is written only
  for a remainder confirmed `REUSABLE` with a measured length, and the new piece's length is
  `actualRemainderNm`. `NONE`, `SCRAP` and `AWAITING_CONFIRMATION` create none — the last is a
  recorded deferral, counted as no stock until resolved (annex A §A.20.5–§A.20.6).
- **Reservations close in the same transaction.** A consumed bar's reservation closes `CONSUMED`
  with `closingMovementId`; a confirmed-untouched bar's closes `RELEASED` and writes nothing. A
  self-owned `ACTIVE` reservation is **expected**, not a conflict; another execution's reservation,
  a lost reservation or a genuine source conflict blocks before any write and names which of the
  three it is (`D2-c`, annex A §A.19.5).
- **Preconditions are checked before the plan is applied.** The revision must be `CURRENT`, every
  named source must still match the saved snapshot's length and status, and a stock-version
  mismatch is decided by the job-effective candidate digest rather than by the global version
  (`D2-d`, annex A §A.19.6). Any failure writes nothing, leaves the execution
  `AWAITING_RECONCILIATION`, and the app says no stock changed.
- **Purchase-option bars never enter this flow.** They have no outcome and cannot be consumed; a
  revision containing one blocks `Start cutting` until stock is received and the plan recalculated
  (`D2-a`, annex A §A.7).

`apply` catches `SQLiteConstraintException` on the completion key and returns
`AlreadyApplied(firstResult)` rather than an error, which is what makes a double tap, a resumed
process or a repeated deep link safe.

### Staleness

`inventoryVersion` is incremented by every applied movement. `PlanRevision` records
`(inputDigest, inventoryVersionAtPlan, engineVersion)`. A read-time `PlanStateResolver` returns:

| Condition | State |
|---|---|
| digest differs from current parts/spec/kerf/trim/precision/objective | `STALE` |
| the **job-effective candidate digest** differs — the candidates and quantities this job can actually see have changed | `STALE` |
| `inventoryVersion` advanced, but the job-effective candidate digest is unchanged (an unrelated receipt, scrap or adjustment elsewhere) | `CURRENT` — the resolver records that it re-validated and does not stale the plan |
| a newer revision exists for the job | `SUPERSEDED` |
| otherwise | `CURRENT` |

The digest is computed over the candidate set and quantities the job can actually see, in a
deterministic order — derived from the revision's saved `snapshotJson` for the plan side and from a
consistent Room re-read for the current side — and it includes the reservations that change that
availability, because a reservation holds material without writing a movement (annex A §A.19.4,
§A.19.6; `D2-d`). `inventoryVersion` is therefore a cheap change **detector**, never the verdict: it
advances on any movement anywhere, so blocking on it alone would refuse a valid ticket for material
this job cannot use and teach the operator to dismiss the conflict.

Nothing writes `STALE`; it is computed. A stale plan is shown with the reason and the recalculation
action, and `CutExecution` refuses to start from it — and execution start re-validates the same
digest atomically, so a check made during review and a check made at start cannot disagree
(annex A §A.19.6).

### PDF, QR, CSV, backup

- **PDF** uses `android.graphics.pdf.PdfDocument` with a small slot-owned layout engine: text
  measurement, page breaks, a table renderer and a bar diagram drawn from `PlanBar` geometry. No
  third-party PDF library — the document is text, rules and simple shapes, and a library would add
  size and a licence obligation for nothing. Renderers take a **saved `PlanRevision`** as input, so
  rounding cannot diverge from the app.
- **QR** encodes `barstock:<uuid>?v=1`; only an opaque id is encoded, never job, customer, material
  or length data (annex A §A.6, brief §4.6). Encoding is a pure-JVM matrix encoder in `platform/` —
  no Android APIs, no permissions, no network — and is never a decode path. **Decoding has exactly
  one path**: CameraX `ImageAnalysis` feeding the **bundled** `com.google.mlkit:barcode-scanning`
  model, which ships inside the APK and therefore decodes on a **clean install in airplane mode**.
  There is no online-dependent variant, no Play-services-downloaded model, no ZXing decoder and no
  second decoder behind a flag; one entry point serves Scan → act, label lookup and reconciliation,
  and the dependency version is *pinned at version freeze from the official release notes* (`D38`,
  annex A §A.12, §A.13, §A.23). The dependency's merged permissions and components are read from
  the **merged** manifest and disclosed in Data safety (`annex/platform-baseline.md` §P.5.2); the
  scan requirement is not marked delivered until that reading and a successful offline scan are
  recorded.
- **CSV** is a hand-written RFC 4180 parser with a preview model; it is deliberately not the backup
  format, and the UI says so (brief §4.7.5).
- **Backup** is a versioned JSON document written with kotlinx.serialization: manifest, arrays per
  entity, checksum over the canonical payload. Restore parses into an in-memory staging model,
  validates schema/ids/references/dimensions/checksum **and** the outcome invariants, then replaces
  inside one Room transaction (`REPLACE` only in v1, per brief §4.7.4; the transaction is atomic
  within the Room notebook and does not span DataStore or files).
- **Backup isolation is an explicit layer, not a side effect of `allowBackup`.** The notebook must
  not be copied silently by the operating system, so the manifest carries all three of:
  `allowBackup="false"`; `dataExtractionRules="@xml/data_extraction_rules"` excluding the Room
  database (with its `-wal` and `-shm`), the DataStore files and `filesDir` notebook exports from
  **both** `<cloud-backup>` **and** `<device-transfer>`; and the legacy
  `fullBackupContent="@xml/backup_rules"` with the same exclusions for pre-API-31 devices. Release
  verification reads the **merged** manifest of the built artifact and records the final attribute
  values — `allowBackup="false"` alone is insufficient on devices that still transfer app-private
  data (annex A §A.22, `specs/reports-and-backup` — `Backup isolation — the operating system copies
  nothing`). The user-initiated JSON export stays the only portable notebook backup, and no copy
  may imply the operating system keeps one.

### Billing

`PlayBilling` wraps `BillingClient` behind `EntitlementRepository`, which exposes
`Flow<Entitlement>` and `suspend fun refresh()`. `ProPolicy` is the single decision point:

```kotlin
fun decide(feature: ProFeature, state: Entitlement): PolicyResult  // Allowed | RequiresPurchase | UnknownOffline
```

No composable reads `pro_lifetime` directly; the product id appears in exactly one file. The cached
entitlement carries `lastVerifiedAt`; an unverified cache still allows reading and exporting existing
data (brief `FR-BILL-005`), and only gates *new* Pro actions.

### UI

- Single `Activity`, edge-to-edge, **Navigation 3 `1.2.0`** hosting its own back stack — Navigation 2
  stays out — with five top-level destinations and the job workflow as a nested, contextual stack
  (annex A §A.1, §A.9). The adaptive navigation surface is `NavigationSuiteScaffold` from the
  explicit `androidx.compose.material3:material3-adaptive-navigation-suite` artifact (Material 3
  Adaptive `1.3.0`); a hand-rolled bar-plus-rail pair is not a substitute, because the suite's
  breakpoint behaviour would then be implemented twice and drift (annex E §E.7.3).
- Layout is read from the window size class, never from a device model or an orientation boolean:
  one pane and one back stack at compact width, list + detail as two panes at the 840 dp expanded
  breakpoint (annex E §E.7). `annex/B-screen-by-screen-ux.md` is the screen-by-screen layout
  contract for every destination; this document does not restate it.
- **Theme: the complete role set, light and dark.** Every `ColorScheme` role of annex A §A.11 is
  declared in the slot's own `ui/theme/Color.kt` — the primary/secondary/tertiary/error groups with
  their on-colours and containers, `background`/`surface`, `surfaceVariant`/`onSurfaceVariant`, the
  `surfaceDim`/`surfaceBright`/`surfaceContainer*` family, `outline`/`outlineVariant`, the `inverse*`
  group and `scrim` — plus the slot's warning and success tokens, **with no role left to an
  inherited default**. The declared palette is the one `store/studio.json` declares, and contrast is
  measured on the pairs a screen actually draws, in both schemes (annex A §A.11, annex E §E.8).
- **The modern-UI gate is a gate, not a promise.** `annex/E-modern-ui-acceptance-gate.md` must pass
  before deep feature build-out: real captures of the running build at both width classes and both
  schemes, 200 % type, accessibility semantics, edge-to-edge and predictive back, and shop-floor
  usability, with a recorded verdict in `apps/<slot>/ui-acceptance-review.json` that is the
  **owner's**, in his own words. A compiling shell, a design board or a set of clickable controls is
  not a pass (`D25`, annex E §E.2).
- One `ViewModel` per destination, immutable `UiState` via `StateFlow`, user intent sealed classes.
  No screen mutates a repository from a composable body.
- Slot-owned components in `ui/components`: `BrandMark`, `SectionStrip`, `StatTile`, `ReadingRow`
  (dimension + unit, tabular numerals), `StatusPill` (label + shape, never colour alone),
  `BarDiagram`, `EmptyState`, `WorkshopScaffold`.
- Shop mode is a separate `sawmode` package with its own theme overlay (high contrast, ≥ 64 dp
  controls, large-type toggle persisted in DataStore).
- State restoration: transient pointers (current step, current bar, scroll anchor) in
  `SavedStateHandle`; anything that must survive process death is already a Room row.

## Decisions and the alternatives rejected

| # | Decision | Rejected alternative, and why |
|---|---|---|
| D1 | One Gradle module, packages as layers, purity check in the build | Multi-module (`:domain`, `:data`, `:ui`): better compile isolation, but the factory's build-speed discipline pays a configuration and dependency cost per module, and a package-boundary check catches the same violation. Revisit if build time exceeds the budget. |
| D2 | Integer nanometres as the only length type | `Double` inches: forbidden by brief §6.1 and unverifiable at the last bit. Rational `BigInteger`: exact but slow in the solver's inner loop. |
| D3 | Derived staleness instead of a stored `STALE` flag | Storing the flag: any missed writer leaves an executable plan built from changed parts — the exact defect `FR-OPT-010` exists to prevent. |
| D4 | `completionKey` unique index as the idempotency mechanism | A UI "already completed" guard: process death, deep links and a second device session all bypass it; only the database can decide once. |
| D5 | Append-only movements with `CORRECTION`/`RECLASSIFICATION` | Editable balances with an audit log: the log can drift from the balance, and the brief forbids silent stock changes. |
| D6 | Platform `PdfDocument` + slot layout engine | iText/PDFBox: licence and size for a document that is text, lines and rectangles; also adds a dependency whose fidelity nobody here would test. |
| D7 | Exact search for small inputs, BFD otherwise, with proof-only labelling | Always-BFD: cheap but permanently gives up the ability to say "proven". Always-exact: unbounded wall clock on a phone. The hybrid is the only shape that satisfies brief §6.6 honestly. |
| D8 | `REPLACE`-only restore in v1 | Merge: brief §4.7.4 says an ambiguous merge must not ship; duplicate-id and conflict rules are a product decision not yet made. |
| D9 | Billing wrapped in one `ProPolicy` | Product-id checks near call sites: the fragmented pattern brief §8.7 names as a defect, and untestable in one place. |
| D10 | `en-US` default with `ru-RU` shipped | English-only: violates the factory's born-multilingual baseline. Machine-translated screens: forbidden; translations are resources, reviewed. |
| D11 | `ExecutionBarOutcome` rows carry the actual result; `PlanBar` stays prediction | Rewriting `PlanBar` after the fact: it destroys the prediction the shop was shown, so the plan can no longer be told from its execution, the saved `inputDigest` describes bars that no longer match it, and restore has no independent actual data to validate (`D26`, annex A §A.20.2). |
| D12 | One full-source `CONSUMPTION` per consumed bar, with the remainder as an outcome | A second `SCRAP` movement for the remainder: the bar is already out of inventory, so a second decrement takes the same material twice — a negative balance and a phantom scrap total in the same ledger (`D27`, `D33`, annex A §A.8, §A.20.6). |
| D13 | `StockReservation` as an explicit entity with a derived active sum | Deriving reservations from movement rows alone: `physicalOnHand >= activeReservedQuantity >= 0` would have no single owning row, so it could not be checked before mutation and the refusal would arrive after the write it was meant to prevent (`D23`, annex A §A.19.1, §A.19.4). |
| D14 | Explicit backup-exclusion resources, checked on the merged manifest | Relying on `allowBackup="false"` alone: insufficient on devices that still move app-private data across transfer, and silent when it fails, so the app would claim local-only while the operating system copied the notebook (annex A §A.22). |

## Risks / trade-offs

| Risk | Impact | Mitigation |
|---|---|---|
| Kerf convention drift between solver and report | Wrong physical cuts — the most expensive defect this app can ship | One `KerfModel`, validator re-derivation, `CT-*` fixtures, PDF golden tests against saved revisions |
| Ledger and cached balance diverge | Inventory lies, and the shop stops trusting the app | Balances derived, a reconciliation report recomputes from movements, stocktake (ADD-001) is the repair path |
| Optimizer too slow on a real 200-part job | Store review "freezes", abandonment at the saw | Node budget, BFD fallback, progress + cancel, benchmark on the A40 with a generated 200-part job |
| Process death mid-ticket | Operator loses their place, re-cuts material | Every step status is a Room row; only the scroll anchor is transient |
| Local data loss (no cloud) | Total loss, and the honest warning is the only protection | Versioned backup, backup-health reminder, restore tested across schema versions |
| Double-scrap accounting — a remainder decremented twice | A negative balance and a phantom scrap total; once stock lies, the shop stops trusting every number it shows | The outcome model (`D27`) plus a restore leg that refuses a `SCRAP` movement for a remainder of an already-consumed bar (annex A §A.20.6, §A.20.8; `D34`) |
| An unapproved UI shipped as "done" | Deep feature work lands on screens the owner never saw running, and the rejection becomes a rewrite instead of a correction | `annex E`'s owner-recorded verdict blocks feature build-out; `WAITING_FOR_OWNER_REVIEW` is not a pass, and a source change lapses the review (`D25`) |
| Silent operating-system backup of the notebook | A copy the user never made leaves the device while the app calls the notebook local | The three explicit exclusion resources, read from the merged manifest of the built artifact (annex A §A.22), plus copy that never implies the OS keeps a copy |
| Hidden free-tier friction read as a bait-and-switch | Refunds and 1★ reviews | Free engine is the same engine; only scale and shop workflow are paid; nothing already created is locked |
| Scope creep from the brief's own richness | Shipping half of everything | `tasks.md` is staged with exit gates; annex A §A.14 labels every addition |

## Migration plan

Greenfield: no user data exists, so there is no migration into v1. The obligations that start now
are the ones a published app cannot add later:

1. Schema version 1 with exported schemas committed, and a migration test harness that runs each
   released fixture forward — even with one fixture, the harness exists.
2. Backup `schemaVersion` starts at 1 with a supported-version table and a hard refusal for unknown
   or newer versions.
3. The `applicationId` `com.gexetr.barstock` is permanent after the first upload.
4. `PlanRevision.engineVersion` is recorded from v1 so a later engine change is visible in old plans.

## Open questions (for the owner at checkpoint 1, per annex A §A.18)

| Id | Question | Proposed default |
|---|---|---|
| OD-001 | Store title: `BarStock: Cut Planner` (21 chars) or `BarStock: Cut & Stock` (22) | `BarStock: Cut Planner` — the 34-character owner string cannot be a Play title |
| OD-002 | Price | US$19.99 one-time |
| OD-003 | Free saved-job limit | 3 active jobs |
| OD-004 | Cut-ticket execution paid | Pro only; the plan and its PDF stay free |
| OD-005 | Stocktake mode in v1 | Yes (`ADD-001`) |
| OD-006 | Public-name clearance | Brief §16 steps 1–4 before release |
| OD-007 | Competitor benchmarking (brief Stage 0 / DEV-003) | Owner-assisted during phase 1; no competitor claim is written before it happens |

None of these blocks specification or scaffold. All are reversible until the first upload, except
the `applicationId`.
