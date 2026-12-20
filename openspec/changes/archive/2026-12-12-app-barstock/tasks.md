# Tasks: app-barstock

**Stages follow brief §12.** Stage 0 of the brief (competitor benchmarking) runs in parallel with
stages 1–2 rather than blocking them, per annex A §DEV-003: the benchmark gates **store positioning**,
not the build. Every task below is one dual-agent role's unit of work (Build / Store / Verify) and
names the observation that proves it.

**Nothing here is phase-2 release work.** Signed builds, store assets and device captures wait for
the owner's recorded approval (`.cursor/rules/release-gate.mdc`); §9 is that phase and is not
executable before checkpoint 1.5. The UI concept gate in §3 is the one exception to "no captures in
phase 1", and it is not release work: it photographs the **debug** build on the test phone during the
development run, produces no store asset, and never invokes `scripts/media-capture.mjs`
(annex E §E.4.3).

**The stage order changed on 2026-10-25, and the numbering shift is deliberate.** The UI concept gate
(`annex/D-second-audit-findings.md` §D25, `annex/E-modern-ui-acceptance-gate.md`) now sits immediately
after the domain stage and **before** feature build-out, because a look accepted after every screen is
built is a rewrite of every screen, not a correction. The former §3–§8 therefore became §4–§9, and
**every task keeps its own suffix**: old `3.4` is now `4.4`, old `4.7` is now `5.7`, old `8.2` is now
`9.2`. Nothing was deleted, no id was reused, and no suffix was reassigned. Where another document in
this change cites a `tasks.md` id written before this revision, the suffix still locates the task and
the stage digit is one higher (for the former §3–§8); correcting that citation is the citing
document's work, not this file's to pre-adapt.

**Tasks marked *Audit.* were added by the 2026-10-25 audit**, and each sits at the end of the stage
that owns it so a reader can separate this revision's additions from the original plan at a glance.
Each names the artifact it produces and the one observation that proves it.

## 0. Specification discipline (do not invent)

- [x] 0.0 **Before any claim of full traceability, close the source gap.** The owner placed the brief at
      `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md` on 2026-10-26 and it was read and counted in that
      session, so this closes by measurement rather than by attestation. Observation, all run:
      `Test-Path` → `True` (99 595 bytes);
      `(rg -o "FR-[A-Z]+-[0-9]{3}" <brief> | Sort-Object -Unique).Count` → `86`;
      the same extraction over `annex/C-coverage-matrix.md` → `86`;
      `Compare-Object` over the two sets → **no output in either direction**; the matrix has 86 `FR-`
      rows, each with a non-empty owner and `Where`. Artifact: the matrix's §"How to re-verify" block
      now carries this reading, and annex D §D.5.1 records the closure with its narrow limit —
      **set equality is not semantic equality** (annex D §D.5, §D.5.1; annex A §A.24.3).
- [x] 0.1 `openspec validate app-barstock` is green — `Change 'app-barstock' is valid` — and
      `annex/C-coverage-matrix.md` lists **86** distinct `FR-*` ids, all eight `FR-BILL-*` included,
      each with an owner or a `DEFERRED`/`OUT` label and a reason. The `rg` pair at the top of the
      matrix was re-run against the brief on 2026-10-26 (see 0.0) and against the matrix; both printed
      `86` (annex D §D35, §D39, §D.5.1).
- [ ] 0.2 Reconcile the matrix's requirement titles against the seven `specs/*/spec.md`
      `### Requirement:` headings, so the traceability file cannot drift from the specs it cites.
- [ ] 0.3 Before any UI file: confirm the primary destinations are only Home / Jobs / Inventory /
      History / Settings (annex A §A.9) and the job workflow is Details → Parts → Stock & Settings →
      Plan → Cut ticket → Reconcile → Report.
- [ ] 0.4 REFUSE audit against the brief: no 2D nesting, no CNC/G-code, no ERP/CRM/invoicing, no
      cloud or account, no AI measurement, no thermal-printer promise, no miter geometry, no
      subscription. A task that needs one of these is a new change with the owner's words, not a
      line in this one.
- [ ] 0.5 Copy the brief's own microcopy examples (§7.12) into the en-US string resources as the
      fixture copy, and confirm no screen invents "AI optimized", "100% optimized", "You saved $X"
      or "All set!" while warnings remain.

## 1. Recon contracts and scaffold (owner + Build)

The three contracts are authored from the brief **before** any app code, because a contract written
after the build only describes what was built.

- [x] 1.1 Promote the brief to `docs/ideation/2026-10-23-barstock-cut-planner.md` with its source
      register intact, so `evidenceRef` points at a real research file. Done 2026-10-26: copied at
      99 595 bytes, its §18 reference register (R1–R24) intact, and `rg` over the copy still prints
      **86** distinct `FR-*` ids — the promoted file is the same document the matrix was proven against,
      not a re-typed summary.
- [ ] 1.2 Author `docs/ideation/plans/barstock.economics.json`: `purchase_led_single_unlock`,
      US$19.99, the moment of payment, the four rejected archetypes with revenue reasons, kill
      criteria 90/500/500. Verify `node scripts/check-economics.mjs` accepts the plan shape.
- [ ] 1.3 Author `docs/ideation/plans/barstock.differentiators.json` from annex A §A.2: jobStage for
      every claim, `jobCoverage` with `after` bound to a `data_out` claim, at least one shipped
      connective claim whose proof artifact contains its family token. Every promise starts
      `deferred`. Verify `node scripts/check-differentiators.mjs` reads it (deferred is expected).
- [ ] 1.4 Author `docs/ideation/plans/barstock.naming.json`: the owner's name as candidate #1, ≥ 5
      candidates across ≥ 3 archetypes, ≥ 70/100 with no dimension below 2.5, at least one rejected
      alternative, a negative control, and measured `en-US` + `ru-RU` title lengths against Play's
      30-character cap with ≥ 5 characters slack. The decided pair is annex A §A.1's:
      `BarStock: Cut Planner` (21) and `BarStock: Раскрой и склад` (25). Verify
      `node scripts/check-naming.mjs`.
- [ ] 1.5 **Owner checkpoint 1 — decided 2026-10-26, recorded in annex A §A.18.** The owner answered
      «Да, всё так — записывай мои слова как решение» and chose `BarStock: Раскрой и склад` for
      `ru-RU`: title pair, $19.99 one-time, 3 free active jobs, cut-ticket execution Pro-only,
      stocktake in v1. What remains of this task is the **agreement check**, not another approval:
      read the three authored contracts against §A.18 and confirm no field disagrees; a mismatch is
      fixed in the contract, never re-negotiated with the owner as a new proposal. `OD-006`
      (public-name clearance, brief §16 steps 1–4) stays open until before the first upload.
      Artifact: §A.18 plus the three contracts. Observation: the three `check-*.mjs` runs pass and a
      field-by-field read finds the same price, count, boundary and title pair in all three.
- [ ] 1.6 Scaffold: `node scripts/new-slot.mjs --economics … --differentiators … --naming … --spec
      app-barstock`. Verify `apps/<date>-barstock/` exists with `applicationId
      com.gexetr.barstock` and the contracts at the slot root.
- [ ] 1.7 Move the proposal and plans into `apps/<slot>/docs/`; verify `ideas.orphanPlans` is clean
      for `barstock`.
- [ ] 1.8 Enable `billing` in `capabilities.json`, add the Fragment floor constraint required beside
      billing, and verify `node scripts/check-economics.mjs --slot barstock`.
- [ ] 1.9 Declare `store/studio.json` (mark, palette, headlines/kickers, featureTagline, featurePill)
      and align the slot's `Color.kt` to the same palette; verify palette presence before styling
      any screen. Vendor one licence-cleared icon set with `docs/icon-provenance.md`.
- [ ] 1.10 **Audit.** API-37 behaviour-change gate before `targetSdk 37` is declared final: build the
      scaffold at `targetSdk 37`, walk the API-37 behaviour-change list against it, and record one
      reading per item — the item, the behaviour observed, pass or fail. `targetSdk 37` SHALL NOT be
      declared final while any item is unrun or failing (annex A §A.23, which makes the default
      conditional on this gate). Artifact: the recorded checklist beside the build that produced it.
      Observation: one line per API-37 item with its observed behaviour, and the `targetSdk` value the
      build file declares — the two read together. The factory's test phone `R58MB3SGZVL` runs Android
      11 (API 30) and cannot exhibit API-37 behaviour changes, so the recorded reading names the device
      or system image it actually used and the decision that provided it; naming the A40 as a
      substitute is not a pass.

## 2. Domain core and arithmetic proof (Build; brief Stage 1)

No UI in this stage. Exit gate: every fixture can prove no missing or duplicated part, no negative
stock, correct kerf/trim accounting, exact conservation in integer units.

- [ ] 2.1 `Nm` value class, `LengthParser`, `LengthFormatter`, `DisplayPrecision`, unit conversion.
      Tests: every grammar form in annex A §A.3, every rejection reason, the inexact-at-precision
      case, unit change preserving the physical value.
- [ ] 2.2 `KerfModel` implementing annex A §A.4 exactly, with the two worked examples as golden
      tests (`240 in` / three `60 in` / kerf `0.125` ⇒ `0.375` kerf and `59 5/8` remainder; `120 in`
      single full-length part ⇒ zero cuts).
- [ ] 2.3 Material compatibility rules keyed on spec id, with an explicit shared-group case and a
      test that two identical-length, different-material stocks never merge.
- [ ] 2.4 `Optimizer` interface + `ExactSearch` (branch-and-bound with a documented node budget) +
      `BestFitDecreasing` fallback with the annex A §A.7 tie-breakers. Tests: determinism across
      repeated runs, proof-only `PROVEN_OPTIMAL`, budget exhaustion ⇒ `BEST_FOUND`, cancellation ⇒
      `CANCELLED` with no result.
- [ ] 2.5 `PlanValidator` recomputing every bar's balance from the ordered steps. Tests: the negative
      legs — a missing part, a duplicated instance, a negative remainder, an over-allocated bar, a
      cross-material assignment, a purchase bar counted as on-hand.
- [ ] 2.6 `UnplacedReason` closed set and a per-part explanation in the result.
- [ ] 2.7 The full `CT-01`…`CT-25` corpus from `specs/cut-planning`, including the brief §6.7
      minimum, plus randomized small jobs checked against a brute-force oracle.
- [ ] 2.8 `verifyDomainPurity` Gradle check + a JVM-only test source set proving `domain/` compiles
      without Android.
- [ ] 2.9 Benchmark the solver on a generated 200-part / 3-stock-length job on the A40; record
      wall-clock and whether the budget fell back to BFD. Label the reading as a measurement, not a
      target.

## 3. UI concept gate (must not be skipped)

This stage is `annex/E-modern-ui-acceptance-gate.md` executed: a **running build**, with data in the
shape the domain stores, photographed at both widths and both schemes, and reviewed by the owner
**before** any feature build-out. A design board, a compiling shell and a set of clickable controls are
each a failure, not partial credit (annex D §D25; annex E §E.2.2, §E.5.1). The captures are `adb`
screenshots of the debug build taken during the phase-1 run — no signed artifact, no store asset
(annex E §E.4.3) — and the review record this stage commits is a different artifact from the release
approval §9.3 records: this gate decides the interface, checkpoint 1.5 decides the product.

- [ ] 3.1 Runnable shell: Material 3, stable Navigation 3 `1.2.0`, Material 3 Adaptive `1.3.0` with the
      explicit `androidx.compose.material3:material3-adaptive-navigation-suite` artifact, the slot's
      declared theme, exactly the five destinations of annex A §A.9, and the job workflow's nested back
      stack (Details → Parts → Stock & Settings → Plan → Cut ticket → Reconcile → Report)
      (annex E §E.2.2 step 1, §E.7.3). Artifact: an installable debug APK. Observation: it installs and
      launches on `R58MB3SGZVL`, each of the five destinations is reached by a tap and named in the
      `uiautomator` dump, and the adaptive-suite artifact resolves in `assembleDebug` rather than being
      hand-rolled.
- [ ] 3.2 Theme rendered from the declaration, before anything is photographed: `store/studio.json`'s
      palette is the `Color.kt` palette, and **both** schemes declare every role of annex A §A.11 —
      the `primary`/`secondary`/`tertiary`/`error` groups with their on-colours and containers,
      `background`/`onBackground`, `surface`/`onSurface`, `surfaceVariant`/`onSurfaceVariant`, the
      `surfaceDim`/`surfaceBright`/`surfaceContainer*` family, `outline`, `outlineVariant`, the
      `inverse*` group and `scrim` — because a role left to an inherited default is how a Material
      purple reaches a workshop app (annex E §E.8.1–§E.8.4). Artifact: `ui/theme/Color.kt` plus one
      shell capture per scheme. Observation: `node scripts/verify.mjs --slot barstock` reports no
      failing `palette.*` row, and the two captures show the declared surfaces rather than a theme
      default. The declaration is 1.9; this task renders it and re-declares nothing.
- [ ] 3.3 Real-shaped fixture data for every gate surface: integer `Nm` lengths formatted through the
      formatter at the revision's precision with the unit visible, integer-cents costs, closed-set
      statuses, UUID ids, a 12-character display code, a 1/64-precision length, a long material-spec
      name and a `ru-RU` label — the shapes the domain stores, never `Lorem ipsum`, `Part 1`, `Job A`
      or a plausible-looking number no record holds (annex E §E.3.1). Artifact: one fixture source set,
      marked as a demo state. Observation: a read of the fixture set finds none of the banned
      stand-ins, one capture shows a 1/64-precision length beside its unit, and no fixture is seeded
      into the real notebook as though a shop owned that material (annex E §E.3.2).
- [ ] 3.4 The ten gate surfaces of annex E §E.3 exist and render fixture data — Home (populated **and**
      empty notebook), Jobs list + job detail (populated, empty, and a query that returns no rows),
      Parts editor (rows populated, one row in an inline validation error, an error summary above a
      valid list), Plan settings + plan result (before a run with empty kerf and both trims as `0`, a
      running optimization with progress and cancel, a `BEST_FOUND` result), Inventory (populated
      across bars, offcuts and inactive records; empty before anything was received; the integrity
      mismatch state), Cut ticket in shop mode (one current step, the persistent progress count, the
      three actions distinct by label and shape), Reconciliation (the review before confirmation with
      every proposed outcome visible and "no inventory has changed yet"), Settings (the grouped
      surface readable at both widths), History (populated newest-first across a page boundary, the
      empty state, and a reconciled entry beside an abandoned one distinguishable without colour) and
      Report and export (the revision identity, the warning block first, the outline with unplaced
      parts named, the empty state naming `Calculate plan`, a stale revision still exportable, and a
      destination failure) — each with the interactions its row names working (annex E §E.3).
      Artifact: ten review units, reachable. Observation: a capture per row's required states,
      and a tap trace per row's required interaction naming what changed after the tap, because "the
      screen looked different" is not a state change (annex E §E.5.2).
- [ ] 3.5 The four interaction obligations on every visible control — a handler that persists state or
      enters a real destination, a visible pressed state and a disabled state distinguishable by more
      than colour with its reason and remedy stated, a semantics label from resources, and a target of
      at least 48 × 48 dp (64 dp for shop-mode primaries) — plus the six state variants (empty,
      loading, error, blocked, stale, success) wherever the domain allows each, every failure naming
      its recovery (annex E §E.5, §E.6). Artifact: the shell's controls and its state resources.
      Observation: `onClick = {}`, a `TODO()`-only or log-only handler, a "coming soon" string, an
      invented metric on the empty notebook, a permanently disabled control with no stated reason and
      a success message for an action that persisted nothing are each absent from a read of the built
      screens, and a TalkBack pass names every action on the cut-ticket screen (annex E §E.5.1,
      §E.9.1).
- [ ] 3.6 The evidence matrix from the running build: the 40 captures of annex E §E.4.1 (its ten
      review units at compact 360–420 dp and expanded ≥ 840 dp, in light **and** dark), the 10
      large-font captures (all ten units, compact, 200 % system font scale, one scheme) and the 1
      shop-floor view driven one-handed — 51 in total, each named
      `<yyyyMMdd-HHmmss>Z-<buildDigest[0..11]>-<screen>-<compact|expanded>-<light|dark>[-<variant>].png`
      under `captures/ui-gate/`, every one of the build installed and launched on `R58MB3SGZVL` after
      confirming it reports `SM-A405FM`, captured as bytes with `adb exec-out screencap -p` and written
      under the repository, never to the system temp directory (annex E §E.4.1–§E.4.5; workspace
      hygiene). Artifact: the capture set. Observation: 51 files exist, every filename carries the
      reviewed revision's digest, and no image is a mock-up, a composited shell, an emulator capture or
      a capture of a previous install (annex E §E.4.6).
- [ ] 3.7 `apps/<slot>/ui-acceptance-review.json`, committed beside the slot's other records, carrying
      `buildDigest` (imported from `scripts/lib/release-approval.mjs`, never re-derived), the installed
      debug artifact's `{ path, sha256 }`, `device: { serial, model }`, one entry per capture,
      `verdict`, `ownerWords` and `recordedAt` — submitted at `WAITING_FOR_OWNER_REVIEW` (annex E
      §E.11.1). Artifact: the review record. Observation: its `verdict` reads
      `WAITING_FOR_OWNER_REVIEW`, its `buildDigest` equals the digest of the revision the captures came
      from, and every capture it names exists with that digest in its filename.
- [ ] 3.8 The owner's verdict, in his own words: `APPROVED` or `REJECTED` with non-empty `ownerWords`
      (annex E §E.2.3, §E.11.2). An agent MAY write `WAITING_FOR_OWNER_REVIEW` and SHALL NOT write
      either of the other two; an `APPROVED` with absent, empty or paraphrased words reads as
      `WAITING_FOR_OWNER_REVIEW`. A `REJECTED` verdict is resolved by changing the interface and
      re-submitting it through 3.6–3.8, never by re-describing the same screens (annex D §D25).
      Artifact: the verdict in the record. Observation: `verdict` and `ownerWords` are the owner's,
      quoted, with their date — and the captures still carry the digest they were taken under, because
      a source change lapses the review by itself (annex E §E.11.3).

**Stage exit gate.** Feature build-out SHALL NOT begin while the verdict is `WAITING_FOR_OWNER_REVIEW`
or `REJECTED`, and **only the owner** moves the verdict off `WAITING_FOR_OWNER_REVIEW`: an agent may
submit evidence and may not approve or reject on his behalf (annex E §E.2.3–§E.2.4). Work that touches
no screen — the arithmetic and solver contracts of stage 2 — is not gated by this verdict, which is
why that stage precedes this one; a screen's structure is fixed by an `APPROVED` verdict before §4
starts, and every task in §4–§7 is written against the structure the owner approved.

## 4. Job entry and optimizer UI (Build; brief Stage 2)

Exit gate: a user can build and inspect plans repeatedly, with no inventory mutation and no hidden
assumptions.

- [ ] 4.1 Navigation 3 host, five destinations, the nested job workflow, back behaviour that never
      loses an edit.
- [ ] 4.2 Home per brief §7.4 with the honest empty state and the demo job in an explicitly marked
      demo state, copied into real jobs only on the user's action.
- [ ] 4.3 Jobs list with search/filter, compact rows, guarded delete, useful no-results state.
- [ ] 4.4 Create job → Details; auto-save with a visible draft state; the guarded status transitions.
- [ ] 4.5 Parts entry: rows, add/duplicate, inline validation, numeric keyboard that still accepts
      fractions and mixed numbers; no lost value on focus change.
- [ ] 4.6 Paste list and CSV import with preview, column mapping, all-or-nothing commit.
- [ ] 4.7 Material specs and stock options screens, with the three visually distinct groups
      (available stock / reusable offcuts / stock to buy) on the stock selection screen.
- [ ] 4.8 Job settings: kerf, trims, precision, objective — visible immediately before calculating,
      with no universal default kerf and the zero-kerf warning.
- [ ] 4.9 Optimize flow: progress, cancel, result summary, per-bar expandable sections, unplaced list
      with reasons, plan status wording straight from the enum.
- [ ] 4.10 Save a `PlanRevision`; implement derived staleness and the "this plan is out of date
      because …" message; block the cut-ticket entry from a stale plan.
- [ ] 4.11 UI tests: fractional entry, plan rendering with the golden values, stale-plan transition,
      empty/loading/error states.
- [ ] 4.12 **Audit.** Job-effective availability, not the global stock version alone: a plan whose
      stock-version marker moved because **unrelated** material changed SHALL NOT be reported stale and
      SHALL NOT block `Start cutting`; the app re-reads Room consistently and compares the digest of
      the candidates and quantities this job can actually see (annex A §A.19.6; annex D §D2-d).
      Artifact: the digest computation behind the staleness check and the start validation. Observation:
      a test that adds, moves and scraps material none of the plan's bars names, then asserts the
      revision still reports current and the start validation passes and records that it re-validated;
      and a second leg that changes one candidate, asserting the block names the changed input and
      offers recalculation.

## 5. Inventory ledger and execution (Build; brief Stage 3)

Exit gate: job A consumes stock and creates a real remnant; job B finds that remnant and uses it;
the movement history explains every change.

- [ ] 5.1 Room schema v1 with exported schemas, foreign keys, the unique `completionKey` index, and
      an append-only DAO surface for `StockMovement` (insert + query only).
- [ ] 5.2 Stock receipt: batch form for N identical bars, single form for one piece; movements
      recorded; `inventoryVersion` bumped.
- [ ] 5.3 Inventory list with filters, per-piece and global history, shortfall display.
- [ ] 5.4 Reservation and release paths; a reserved piece is excluded from other plans' candidates.
- [ ] 5.5 Shop / saw mode: one step at a time, `7 of 12 cuts`, Done/Skipped/Problem visibly distinct,
      ≥ 64 dp controls, safe exit, no delaying animation, persisted large-type toggle.
- [ ] 5.6 Process-death tests at each stage (editing, ticket, review, after commit) using
      `adb shell am kill` / force-stop and a resume assertion.
- [ ] 5.7 Reconciliation: pre-commit review that mutates nothing, explicit confirmations, one
      transaction, idempotent apply. Tests: double tap, re-open a completed ticket, crash between
      movement insert and status update, constraint violation on the second apply.
- [ ] 5.8 Remainder disposition: reusable / scrap / needs measurement, minimum-reusable prompt, and
      the measured-length correction with a reason.
- [ ] 5.9 QR label: generate, render the PDF label sheet with human-readable fallback text, scan an
      unknown id, scan a deleted id, camera permission denied with manual-ID fallback.
- [ ] 5.10 Corrections and reclassification paths, refusing a reversal of a non-existent or
      already-reversed movement.
- [ ] 5.11 Stocktake mode (`ADD-001`): count sheet, variance summary, adjustments with a reason.
- [ ] 5.12 End-to-end test (JVM + instrumentation where possible): job A → remnant → job B uses it.

**Audit additions.** The ids below follow the original ones only to keep every suffix stable; in
dependency order 5.13 (the schema) comes before 5.1, and 5.14–5.17 come before 5.7. Build them in
that order.

- [ ] 5.13 **Audit.** Room schema carrying `ExecutionBarOutcome` and `StockReservation`.
      `ExecutionBarOutcome` is unique on `(executionId, planBarId)` — one row per **physical**
      `PlanBar` — and has **no** row for a purchase-option bar; `StockReservation` has exactly one of
      `batchId`/`pieceId`, a piece reservation's `quantity` is exactly `1`, and
      `activeReservedQuantity(batch)` is the sum of `quantity` over `ACTIVE` rows, not a UI flag or a
      stored counter. `StockMovement` keeps its append-only DAO surface, and a later remainder
      resolution **updates** the outcome row — `remainderDisposition`, `resolvedAt`, `updatedAt` —
      rather than inserting a second one, with `createdAt` left at the reconciliation time
      (annex A §A.6, §A.19.4, §A.20.1, §A.20.7; annex D §D26, §D30, §D32). Artifact: the exported
      schema JSON plus the DAOs. Observation: constraint tests that fail on a second outcome for one
      `(executionId, planBarId)`, on an outcome for a purchase-option bar, on a piece reservation with
      quantity `2`, on a reservation with both or neither source id, and on a resolution that rewrites
      `createdAt`.
- [ ] 5.14 **Audit.** The batch invariant `physicalOnHand >= activeReservedQuantity >= 0` in **every
      committed state**, with a manual `SCRAP`, `ADJUSTMENT` or `CORRECTION` evaluating the post-state
      it would commit **before writing anything** and refusing when it would undercut another job's
      active reservation — naming the reserving job and the shortfall, writing no movement and no
      zero-effect row — and with the reconciliation transaction as the single exception, all-or-nothing
      and closing only the reservations the consuming execution owns (annex A §A.19.1–§A.19.3;
      annex D §D23). Artifact: the post-state guard plus its unit tests. Observation: the §A.19.7
      counter-example runs as a test — 6 on hand with 2 reserved refuses a 5-bar scrap and writes
      nothing; a 4-bar scrap is allowed; a further 1-bar scrap is refused again, so the guard cannot be
      walked past one bar at a time; and the reconciliation transaction that consumes one bar and
      releases the other commits `1 >= 0 >= 0` with no intermediate committed state below the
      reservation.
- [ ] 5.15 **Audit.** One full-source consumption per consumed bar, with the remainder recorded as an
      **outcome**: exactly one `CONSUMPTION` movement of the source's whole length, **zero** `SCRAP`
      movements for its remainder, `MovementType.SCRAP` reachable only for material already in
      inventory and discarded from the rack, and the remainder's disposition constrained to the legal
      combinations so that an unmeasured remainder cannot be given one (annex A §A.8, §A.20.6;
      annex D §D27, §D29, §D31). Artifact: the reconciliation write path plus the assertion that
      replaces the inherited double-scrap expectation. Observation: a test asserting a count of exactly
      one `CONSUMPTION` and **zero** `SCRAP` movements for a remainder marked `SCRAP`, with batch
      on-hand unchanged after that mark and a single outcome row before and after the resolution — and
      the assertion lives where reconciliation is tested, not only in the report.
- [ ] 5.16 **Audit.** Pre-work abandonment guard: `ABANDONED`, with reservation release and the claim
      "no stock changed", is reachable **only** while `preWork(e)` holds — status `NOT_STARTED` or
      `IN_PROGRESS`, no `COMPLETED` step, no `PROBLEM` step, no non-null `actualNm` — and a `SKIPPED`
      step alone does not make the execution post-work (annex A §A.21.1–§A.21.3; annex D §D37).
      Artifact: the guard, its recorded confirmation, and the block-with-remedy state
      `execution.abandon.blocked_physical_work`. Observation: an instrumented test driven over `adb` on
      `R58MB3SGZVL` — mark one step `COMPLETED`, attempt abandonment, and observe the refusal naming
      the counted evidence with the execution and its `ACTIVE` reservations still present and no
      movement written; then the same attempt on a ticket whose only non-open step is `SKIPPED`, which
      abandons, records who and when, and closes its reservations as `RELEASED` with no movement.
- [ ] 5.17 **Audit.** Start guard: `Start cutting` refuses while the current plan contains **even one**
      purchase-option bar, names those bars, offers `Receive stock`, and succeeds only after the receipt
      updated the ledger and the stock version and the operator recalculated against physical sources
      (annex A §A.7, §A.19.6; annex D §D2-a). Artifact: the start guard and the receipt path it points
      at. Observation: a test whose plan holds one purchase bar — start is blocked, nothing is written
      and no source is substituted — then a receipt of that material plus a recalculation, and the same
      start succeeds against the now-physical bar with the purchase bar no longer counted as on-hand by
      the validator or the totals.
- [ ] 5.18 **Audit.** One QR path, proven offline: CameraX plus the **bundled**
      `com.google.mlkit:barcode-scanning` model as the only decoder — no online-dependent variant, no
      Play-services-downloaded model, no ZXing in v1, and one scan entry point serving Scan → act,
      label lookup and reconciliation alike — with the dependency's permissions read from the merged
      manifest and the scan proven on a clean install in airplane mode before the QR requirement is
      called delivered (annex A §A.12, §A.13, §A.23; annex D §D38). Artifact: the scanner module and
      the recorded manifest reading. Observation: on `R58MB3SGZVL`, after clearing the app's own data
      and with networking off, a first-run scan of a known label succeeds and resolves the same piece
      the manual-ID path resolves; the merged manifest names no downloaded-model provider.
- [ ] 5.19 **Audit.** Reconciliation validates the **own** reservation instead of treating it as a
      conflict: a bar held by an `ACTIVE` reservation this execution owns or adopted is expected and is
      consumed and closed in the same transaction, while another execution's reservation, a lost
      reservation and a genuine source conflict each block **before any write**, naming which of the
      three it is, and no workflow releases a reservation it does not own (annex A §A.19.5;
      annex D §D2-c). Artifact: the reconciliation pre-check. Observation: a test that reconciles a bar
      held by the execution's own reservation and succeeds with the reservation closed as `CONSUMED`;
      and three refusals — another execution's reservation, a reservation that is gone, a bar shorter
      than the plan requires — each blocking with nothing written and its own message.

## 6. Reports, backup, billing, privacy (Build + Store; brief Stage 4)

Exit gate: backup/restore, billing and exports have automated tests and a manual checklist; no
network is needed for core work.

- [ ] 6.1 PDF cutting report from a saved revision: content order per brief §7.11, units at every
      dimension, planned vs actual, warnings never below the fold, the verbatim non-certification
      note, greyscale-legible. Golden test on dimensions and sequence against the same revision the
      in-app plan shows.
- [ ] 6.2 Cut-ticket step sequence document from the same revision and numbering (`FR-CUT-009`).
- [ ] 6.3 CSV export for job parts and inventory, each documenting its columns and units; the UI
      states that CSV is not a backup.
- [ ] 6.4 JSON backup v1: manifest, checksum, all relationships incl. movements and plan snapshots,
      no tokens or device identifiers. Restore into a staging model, validate, then one transaction;
      refuse unknown or newer schema with the live data untouched. Tests: round trip, truncated file,
      checksum mismatch, future schema, reference dangling.
- [ ] 6.5 Backup health (`ADD-008`) and the folder of share/SAF intents; failure of a destination
      provider leaves every record unchanged.
- [ ] 6.6 Billing: `pro_lifetime` non-consumable, `EntitlementRepository` + `ProPolicy`, localised
      price, pending/cancelled/failed/already-owned/restored states, acknowledgement per the current
      lifecycle, offline entitlement that keeps data readable.
- [ ] 6.7 The free/Pro gate matrix from annex A §A.10, implemented as policy calls, plus a test that
      the release variant has no always-Pro path (the debug override cannot ship).
- [ ] 6.8 Privacy: generate `store/privacy.md` from the pack's declarations, publish it with
      `node scripts/publish-privacy.mjs --slot barstock`, and make it reachable **inside** the app
      (`ACTION_VIEW` / CustomTabs on a `translatable="false"` resource).
- [ ] 6.9 Data safety draft that describes the built app and its SDKs, including Play Billing's
      transport; no "we collect nothing" claim before the merged manifest is read.
- [ ] 6.10 `node scripts/check-client-secrets.mjs --slot barstock` clean; no paid provider, no key.
- [ ] 6.11 **Audit.** Backup isolation, proven from the **merged manifest of the debug build** — never
      from the slot's own `app/src/main/AndroidManifest.xml`: `android:allowBackup="false"`,
      `android:dataExtractionRules="@xml/data_extraction_rules"` whose `<cloud-backup>` **and**
      `<device-transfer>` both exclude the notebook (the Room database and its `-wal`/`-shm` files, the
      DataStore files, notebook exports under `filesDir`), and the legacy
      `android:fullBackupContent="@xml/backup_rules"` with the same exclusions for pre-API-31 devices
      (annex A §A.22). Artifact: the three resources plus a recorded merged-manifest reading.
      Observation: the merged manifest the `debug` build produces — its path recorded with the reading —
      shows all three attributes at the values above, and each XML file names every excluded path;
      `allowBackup` alone is not enough, because device-to-device transfer can still move app-private
      data.
- [ ] 6.12 **Audit.** JSON backup v1 carries `executionBarOutcomes` and `stockReservations` with their
      relationships intact, and restore re-runs the seven validations of annex A §A.20.8 against the
      **restored** model: one outcome per physical plan bar by the unique `(executionId, planBarId)`
      pair and none for a purchase-option bar; every row one of the seven legal combinations; exactly
      one resolving `CONSUMPTION` per `CONSUMED` row; no movement and no offcut on an `UNTOUCHED`
      row; every `offcutPieceId` resolving to a piece whose length equals `actualRemainderNm`; every
      referenced reservation present with a status that agrees with its outcome and a resolvable
      `closingMovementId`; and the batch invariant holding batch by batch (annex A §A.20.6, §A.20.8;
      annex D §D26, §D34). Artifact: the backup manifest and the restore validator. Observation: a
      round trip that preserves both tables and their counts, plus one refusal test per validation —
      each refusing the whole file with the live notebook untouched.

## 7. Workshop experience (Build; brief §7, §8.8, §10.3)

- [ ] 7.1 Identity refinement after an `APPROVED` gate: the full slot-owned component vocabulary
      applied on every screen — mark, section strip, stat tile, reading row, status pill, bar diagram,
      empty state — with no screen an unstyled Material demo, re-verifying `scripts/core/palette.mjs`
      and the icon-provenance checks against the finished screens. The declaration is 1.9 and the
      rendered theme is 3.2; this task completes the vocabulary across every screen and re-declares
      nothing.
- [ ] 7.2 Settings surface where every preference changes observable behaviour; table of
      preference → effect → where it is proven.
- [ ] 7.3 Accessibility: 48 dp targets, focus order, screen-reader labels on critical actions, ≥ 200%
      font scaling without clipping a dimension, contrast AA, status never colour-only.
- [ ] 7.4 Localization: `en-US` default + `ru-RU` complete; no hardcoded prose; plural handling for
      counts; layout survives the longest Russian strings in every strip, tab and pill.
- [ ] 7.5 The full error catalogue of brief §10.3, each with calm actionable copy and its recovery
      path; no raw exception text; debug-only logging with no job, customer or stock data.
- [ ] 7.6 Dark theme, edge-to-edge insets, predictive back; keyboard/IME handling on the parts screen.

## 8. Verification (Verify role — never the builder)

- [ ] 8.1 `node scripts/run-slot-tests.mjs --slot barstock --rerun` green, with the domain corpus and
      the migration fixtures included.
- [ ] 8.2 `node scripts/verify.mjs --slot barstock --build` green (assembles `assembleDebug`).
- [ ] 8.3 On-device run on the A40 `R58MB3SGZVL`: create a job with fractional parts → optimize →
      inspect → execute → reconcile → label a remnant → use it in a second job → export PDF/CSV →
      back up → restore → airplane-mode pass. Record serial, artifact hash, `buildDigest` and the
      observations in `apps/<slot>/device-verification.json`.
- [ ] 8.4 `/eval` on the revision; independent grader, not the builder.
- [ ] 8.5 Checkpoint 1.5 handoff with the observed on-device evidence. The owner decides the product;
      the agent does not ask him to install, launch or test.
- [ ] 8.6 `Gradle assembleDebug` is the final task of this phase: one invocation, no signing, and it
      is the artifact the handoff names. (`node scripts/verify.mjs --slot barstock --build` already
      compiles it; this task is the explicit, recorded build of the handed-over revision.)
- [ ] 8.7 **Audit.** `node scripts/check-annex-traceability.mjs` prints `unresolved: 0` with
      `citations checked: 235`, so every requirement title `annex/C-coverage-matrix.md` cites exists in
      the spec it credits. Artifact: the command's output, pasted in the handoff. Observation: the
      printed `unresolved: 0` line; a citation naming a title that was renamed or folded away prints
      the spec, the title and its closest match instead. The check's own honest limit stands — it
      proves a title exists, never that the title covers the brief sentence citing it.
- [ ] 8.8 **Audit.** `openspec validate app-barstock` is green on the change as revised, which is what
      makes `openspec/changes/app-barstock/` a specification rather than a folder
      (`.cursor/rules/spec-first.mdc`). Artifact: the command's exit status and output. Observation:
      exit 0 with no validation error, run again after the last edit to any file in this change.
- [ ] 8.9 **Audit.** Read `apps/<slot>/ui-acceptance-review.json` and **refuse to proceed** while its
      `verdict` is `WAITING_FOR_OWNER_REVIEW` or `REJECTED`, or while its `buildDigest` differs from the
      revision under verification — a source change lapses the review by itself, exactly as the release
      approval does (annex E §E.2.4, §E.11.3). Artifact: the row in the verification record, with the
      verdict and the digest it read. Observation: with the record set back to
      `WAITING_FOR_OWNER_REVIEW` the run refuses and names that verdict; restoring the reviewed
      revision and its record re-opens it. No factory script reads this file yet, so the row is a
      recorded reading rather than a sensor (annex E §E.12).
- [ ] 8.10 **Audit.** Every `D23`–`D39` and every `§D2-a`–`§D2-d` in
      `annex/D-second-audit-findings.md` names an enforcement home — an annex A section, at least one
      exact `### Requirement:` title, and at least one task id in this file — with no row whose
      "Enforced by" column names nothing (annex A §A.17 clause 7, §A.24.2). Artifact: the register read
      row by row, with the resolved home recorded beside each id. Observation: every cited requirement
      title resolves in the spec it credits (8.7) and every cited task id exists in this file; a row
      with an empty or unresolvable home is reported as a defect in the change, never as a note about
      it.

## 9. Release (phase 2 — blocked until the owner's recorded approval)

- [ ] 9.1 Brief §16 naming clearance: Play and App Store searches, web/domain search, and a recorded
      statement that this is not trademark clearance.
- [ ] 9.2 Brief Stage 0 competitor benchmark: Cutter, Kerfo and Linear Cutting on a phone, the task
      list of brief §1.5, with app versions, screens, free/paid limits and observed defects recorded.
      **No competitor claim may be written before this is complete.**
- [ ] 9.3 `node scripts/approve-release.mjs --slot barstock --note "<the owner's own words>"` — only
      when he has approved in this conversation.
- [ ] 9.4 `node scripts/prepare-release.mjs --slot barstock`; verify the bundle's dependency
      inventory against the Play floors.
- [ ] 9.5 `python scripts/store/render.py --slot barstock`, `node scripts/media-capture.mjs --slot
      barstock`, `python scripts/visual-qa.py --slot barstock`, `python scripts/check-16k.py`.
- [ ] 9.6 Confirm the live Play target API requirement in Console (brief §8.9, D-013) before upload.
- [ ] 9.7 Play Console: one-time product `pro_lifetime` at the local price; verify **no** subscription
      product exists; Data safety, content rating, review access with a demo path.
- [ ] 9.8 Checkpoint 2: ask «may I proceed to publish?»; on yes, walk
      `docs/play-publishing-playbook.md` §5.1 end to end, using only the three permitted tooling
      assists.
- [ ] 9.9 After launch: record readings in `apps/<slot>/store/outcomes.json` and let
      `node scripts/check-outcomes.mjs --slot barstock` verdict the plan's own kill criteria. A miss
      is a recorded kill with the numbers in it, not an abandoned directory.
- [ ] 9.10 **Audit.** The **release artifact's** merged manifest, read from the signed build rather than
      from source: `android:allowBackup` is `false`, the `dataExtractionRules` and `fullBackupContent`
      references are present, both of their files exclude the notebook, and no Play-services-downloaded
      scan model appears (annex A §A.22; annex D §D38). Artifact: the reading recorded beside the
      revision and the artifact's sha256. Observation: the printed attribute values agree with the debug
      reading of 6.11; a disagreement blocks the upload, because the shipped artifact is the one Play
      inspects.
- [ ] 9.11 **Audit.** 16 KB native-page readiness **conditioned on the artifact**: inspect the built AAB
      for `.so` files. When none exist, record "pure Kotlin/Java — no native libraries" and the 16 KB
      row as not applicable. When any exist, run `python scripts/check-16k.py <apk> <aab>` and record the
      ELF `p_align` per `PT_LOAD` plus the stored-and-aligned container offset (annex A §A.23; the
      deadline is `2027-02-01`). Artifact: the inspection output. Observation: either the recorded list
      of `.so` entries with their alignments, or the recorded absence of them — an unrun check is
      `UNVERIFIED`, never a pass.
- [ ] 9.12 **Audit.** The live Play target-API floor re-read immediately before upload, recorded with
      the value, the date it was read and the page it was read from, beside this revision's
      `targetSdk 37` — the floor and the project's choice kept as two facts that are never conflated
      (brief §8.9 D-013, annex A §A.23). Artifact: the dated reading in the release record.
      Observation: the floor value and its reading date are present and were not quoted from memory,
      from this change, or from the Console session that produced them months earlier.
