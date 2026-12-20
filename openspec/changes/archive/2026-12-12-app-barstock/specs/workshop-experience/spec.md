# Workshop experience — navigation, screens, states, settings and identity

## Purpose

This capability is the shell the operator touches: five destinations, the job workflow walked in order, the plan and inventory screens that *present* what other capabilities computed, and a settings surface whose every row changes something real. BarStock is used at a saw, one hand on the material, so the shell exists to make a length, a status and the next action readable in one glance.

**Layout is cited, not restated.** `annex/B-screen-by-screen-ux.md` is the presentation contract for every screen in this capability: each of its sections fixes the purpose, entry points, primary and secondary actions, compact and expanded layout, required states, controls and targets, microcopy constraints, forbidden patterns and owning requirement titles for one screen (annex B §B.1). This spec SHALL NOT restate a layout; each screen requirement below cites the `annex B` section that owns it — Home §B.3, Jobs §B.4, Parts §B.6, Stock & Settings §B.8, Plan §B.9, Inventory §B.10, History §B.10.2, Settings §B.14, and navigation and the workflow §B.2 — and a disagreement about layout SHALL be resolved by annex B, a disagreement about behaviour by this spec (annex B preamble, annex A §A.16).

**Brief ids owned here:** §4.1 (first launch); §7.1–§7.10 in full; §10.3–§10.4 **as presentation and recovery**; §8.8–§8.9; §5.8 `FR-SET-001…007` for the settings and privacy *surface*, not entitlement (annex A §A.16 assigns exactly those ids here).

**The presentation rule, stated once.** The plan screen presents a persisted `PlanRevision` computed and validated by `specs/cut-planning`; Inventory presents batches, pieces and movements owned by `specs/stock-ledger`; the ticket presents `CutStepExecution` rows owned by `specs/cut-ticket-execution`. This spec fixes layout, states, navigation, wording intent and how failure is shown; it SHALL NOT add a second optimizer, a second balance rule, a ledger write, a recalculation or a status outside annex A §A.5. Every number here is read from a stored record and rendered at the revision's `precision`.

**Not owned, cited:** jobs/parts/specs (`job-workbook`), optimizer and staleness (`cut-planning`), ledger, offcuts, scan (`stock-ledger`), step statuses and shop-mode layout (`cut-ticket-execution`), PDF, CSV, JSON backup (`reports-and-backup`), price, gates, restore (`pro-unlock`). **Brief §7.9 shop mode is one of those**: annex A §A.16 assigns it to `specs/cut-ticket-execution`, and §A.3 lists "cut ticket / shop mode" as that capability's stage, so it appears here only as ADD-007's large type, the 64 dp shop-mode primary target, and the ticket's place in the workflow and back stack.

## Normative decisions

Shared decisions live in annex A; this spec cites them and restates none. Where the annex is silent the choice is a `DEC-ux-*` below.

| Subject | Source | What binds here |
|---|---|---|
| Precedence | annex A §A.0 | no brief P0, no P1 placed in v1, no invariant is weakened by a layout choice |
| Screens, navigation, shop mode | annex A §A.9 | five destinations; the job workflow is contextual; every screen ships empty/loading/error/stale; no fabricated metric |
| Identity, mark, icons | annex A §A.11 | palette roles, drawn mark, one vendored icon set, dark theme, black-on-white PDF |
| Settings fields | annex A §A.6 | the preference set is `AppSettings` plus ADD-007/ADD-008; no new Room column |
| Privacy, permissions, offline | annex A §A.12 | no analytics/ads/telemetry; `CAMERA` only on Scan; policy in-app; Data safety describes the build |
| Additions | annex A §A.14 | ADD-007 large type, ADD-008 backup health |
| Localisation | annex A §A.1, `DEV-002` | `en-US` default + `ru-RU` shipped; every user-visible string is a resource |
| Measurement, money | annex A §A.3 | dimensions render from `Nm`, costs from integer cents; nothing here re-rounds |

Two factory rules bind the shape and are not restated here: `.cursor/rules/ui-ux-baseline.mdc` (Navigation 3 owns the back stack, adaptive widths, text that can grow, motion, 48 dp targets, insets, content colour) and `.cursor/rules/app-settings.mdc` (a real settings destination, an in-app language picker, every preference read outside the surface and persisted).

## ADDED Requirements

### Requirement: First launch opens on a useful shop, not a wizard (brief §4.1, FR-SET-004)

First launch SHALL open on Home (layout: `annex B §B.3`) with no registration, sign-in, onboarding carousel, permission request or modal, offering exactly two primary actions — **Create job** and **View sample job** — plus the local-data explanation in the active language: jobs and material records stay on this device, and the notebook must be backed up to move it or to survive losing the device (annex A §A.12).

The sample SHALL live in an explicitly marked demo state: a persistent `Sample` banner wherever it appears, every value labelled a sample value, and no row of it in the real job list, inventory or History. Copying requires an explicit `Copy sample to my jobs` action and creates a new `DRAFT` job with new ids; ignoring it writes nothing. The demo job SHALL be labelled as demo in **every** surface that shows it — Home, its job detail, each workflow stage it is previewed through, and any search result that surfaces it — and SHALL NOT be counted in a metric, a job count, a history count or the free-tier saved-job limit, because it is not a record the shop owns (annex E §E.3.2; annex A §A.9).

Before the first real optimization the unit SHALL be explicit on the field (annex A §A.3) and the kerf SHALL be one the operator chose — an entered value, a chosen saved tool profile, or an explicit `Kerf: 0` acknowledgement. No non-zero kerf SHALL be pre-filled; a labelled example profile MAY be offered as `Example — check against your saw`, and choosing it is an act, not a default. Both end trims default to zero, shown as `0`, independently editable.

#### Scenario: Cold first launch

- **WHEN** the app is opened for the first time with no notebook
- **THEN** Home shows `Create job`, `View sample job`, the local-data sentence and an empty state, with no account prompt, wizard or permission dialog

#### Scenario: Kerf cannot be silently assumed

- **WHEN** a user who never configured a kerf taps calculate on a real job
- **THEN** no optimization runs, the cutting setup opens with the kerf field empty and the example profile labelled as an example, and no value is preselected

#### Scenario: The demo is never counted

- **WHEN** the operator views the sample job and then creates three real jobs as a free user
- **THEN** every surface showing the sample reads `Sample`, no job count or metric includes it, and the free-tier limit counts the three real jobs only, so the fourth real job is the first one refused

### Requirement: Exactly five primary destinations, hosted by Navigation 3 (annex A §A.9, brief §7.3)

Primary navigation SHALL be exactly **Home**, **Jobs**, **Inventory**, **History**, **Settings** — no sixth destination, no workflow stage, no "Help" or "Pro" sibling. Each carries a persistent label and an icon from the slot's single vendored set (Home = the `store/studio.json` mark glyph; Jobs = a job list; Inventory = stacked bars; History = a clock; Settings = sliders); at ≥ 840 dp they move to a rail with annex A §A.1's two-pane content (layout: `annex B §B.2`).

The host SHALL be **Navigation 3 `1.2.0`** (stable, Compose-native) with the back stack it owns — `NavDisplay` with `rememberNavBackStack(…)` and one `NavEntry` per destination — never a `mutableStateListOf` + `listSaver` list, and never Navigation 2, which is maintenance-only and SHALL NOT be introduced (annex A §A.13, annex A §A.23, `annex/platform-baseline.md` §P.1). Predictive back SHALL be opted in (`android:enableOnBackInvokedCallback="true"`) and handled by the host, never intercepted in `MainActivity`. Every destination SHALL be reachable from every other in one action and keep its scroll and filter state while the app lives.

The adaptive navigation surface SHALL be `NavigationSuiteScaffold` from the **explicitly declared** `androidx.compose.material3:material3-adaptive-navigation-suite` artifact, with Material 3 Adaptive `1.3.0` (annex A §A.13, `annex/platform-baseline.md` §P.1, annex E §E.7.3). That artifact SHALL be declared in the version catalog as its own coordinate: `NavigationSuiteScaffold` does not resolve without it, so a build that references the scaffold and omits the artifact does not compile, and adding the artifact is therefore not a "minor" dependency addition that may be dropped to shrink the graph. A hand-rolled bar-plus-rail pair that reimplements the suite's breakpoint behaviour SHALL NOT ship: it is the same interface decision made twice, and the second one drifts.

Layout SHALL follow the **window size class read from the window**, never a device model, an orientation flag or an `isTablet` boolean. At compact width a destination SHALL be a single pane with a single back stack and bottom navigation; at expanded width (≥ 840 dp) navigation moves to a rail and a destination SHALL become two panes **only where its content is genuinely list + detail** (Jobs, Inventory, plan bars, reconciliation rows, History, Settings groups), with a real selection state in the detail pane; a form or single-object screen SHALL stay one column at a bounded measure (annex B §B.2). No fixed-width pill, tab row, chip or table cell sized to an English word SHALL exist: every label grows or wraps, and the longest declared locale decides (annex E §E.7.4).

#### Scenario: Five, and no sixth

- **WHEN** primary navigation is enumerated on a phone and on a tablet
- **THEN** it holds Home, Jobs, Inventory, History, Settings and nothing else at both widths

#### Scenario: The adaptive suite is a declared dependency

- **WHEN** `NavigationSuiteScaffold` is referenced and the explicit `androidx.compose.material3:material3-adaptive-navigation-suite` artifact is removed from the version catalog
- **THEN** the build fails to compile at that reference, so the artifact cannot be treated as an optional or "minor" dependency

#### Scenario: Expanded is list plus detail, never a stretched form

- **WHEN** Jobs and Job detail are opened at 900 dp on one device
- **THEN** Jobs shows two panes with a real selected record, and Job detail stays one column at a bounded measure beside the rail, with no invented second pane

### Requirement: The job workflow is contextual and Back never destroys work (brief §7.3, §4.4 #6)

The workflow SHALL be `Details → Parts → Stock & Settings → Plan → Cut ticket → Reconcile → Report`, inside the Jobs destination as its own back stack, never in primary navigation (layout of the shell: `annex B §B.2`; the stages' layouts are annexed, not restated here: Details `annex B §B.5`, Parts §B.6, Stock & Settings §B.7–§B.8, Plan §B.9, Cut ticket §B.11, Reconcile §B.12, Report §B.13). Progress shows as a section strip whose current stage is marked by shape and label and whose inactive stages collapse to their glyph when the longest locale does not fit (`DEC-ux-04`).

Back SHALL be safe at every stage: from Details it returns to Jobs/Home with the draft already written; from Parts it commits a valid row, keeps an invalid one with its text and drops nothing; from Stock & Settings it keeps the chosen stock pool, kerf and trims; from Plan before a run it keeps parts and assumptions; from Plan during a run it cancels the run, writes no revision and says so on return; from the ticket it returns with the execution intact (`cut-ticket-execution` owns shop-mode exit); from Reconcile it writes nothing; from Report it recomputes nothing. A confirmation dialog SHALL NOT stand in front of Back at a stage that already preserves state (`DEC-ux-05`).

#### Scenario: Back from a half-typed parts row

- **WHEN** the user types `37 3/` into a length field and presses Back
- **THEN** the row is still there with its raw text and inline error, the rest of the list is unchanged, and the job is not planned

#### Scenario: Back out of a running optimization

- **WHEN** the user presses Back while a long optimization runs
- **THEN** the run is cancelled, no revision is written, the inputs are intact, and returning says the run was cancelled

### Requirement: The modern-UI gate is passed before deep feature work (annex E, D25)

A runnable shell SHALL exist and be reviewed by the owner **before** deep feature work begins: the five destinations of annex A §A.9 and the job workflow's nested back stack, on Material 3 with stable Navigation 3 and Material 3 Adaptive, rendering the slot's declared theme (annex E §E.2.2 step 1). The shell SHALL be driven by **real-shaped fixture data** — an integer `Nm` length rendered through the formatter, integer-cents costs, closed-set statuses, UUID ids, a piece `location` — and SHALL NOT render placeholder text such as `Lorem ipsum`, `Part 1`, `Job A` or a computed total stood in for by a plausible number (annex E §E.3.1).

The evidence SHALL cover the **ten review units** annex E §E.3 defines — Home; Jobs list and job detail; Parts editor; plan settings and plan result; Inventory; cut ticket; reconciliation; Settings; History; Report and export — each with the state, the working interaction and the data shape that section names, and SHALL satisfy the screenshot matrix of annex E §E.4: every surface in **compact and expanded** widths and in **light and dark** schemes, plus the large-font set of all ten units at 200 % system scale and the shop-floor view. Every capture SHALL be taken from the **running build** installed on the test device, named by the revision's `buildDigest` under the §E.4.4 convention, and SHALL NOT be a mock-up, a design board, a composited device frame, an emulator capture or a capture of a previous install (annex E §E.4.3–§E.4.6).

Every visible interactive element SHALL satisfy the interaction obligations of annex E §E.5: a handler that changes persisted state or enters a real destination; a visible pressed state and a disabled state distinguishable by more than colour, with a stated reason and a stated way to become enabled; a semantics label from resources in the active locale; and a target of at least 48 × 48 dp, or 64 dp for a shop-mode primary. A placeholder or logging handler, an invented dashboard or stat tile, a success message for an action that persisted nothing, a permanently disabled control with no explanation and no remedy, and navigation that renders a title and nothing else or enters the destination already shown are each a **defect that fails the gate**, not a staging aid (annex E §E.5.1). State coverage SHALL meet annex E §E.6: empty, loading, error, blocked, stale and success wherever the domain allows, each owing what that section names, and no fabricated metric on an empty notebook.

The review SHALL be recorded in `apps/<slot>/ui-acceptance-review.json` carrying the `buildDigest`, the artifact and its sha256, the device serial and model, one entry per capture, `recordedAt`, and exactly one verdict from the closed set `WAITING_FOR_OWNER_REVIEW` / `APPROVED` / `REJECTED`, with `ownerWords` required verbatim for `APPROVED` and `REJECTED` (annex E §E.11.1). An agent MAY write `WAITING_FOR_OWNER_REVIEW` and SHALL NOT be able to move the verdict out of it — `APPROVED` and `REJECTED` are the owner's and only in his own words, and an `APPROVED` whose words are empty, absent or paraphrased SHALL be read as `WAITING_FOR_OWNER_REVIEW` (annex E §E.2.3, §E.11.2). An edit to a build input SHALL lapse the review through the changed digest, and no agent SHALL re-record, refresh or overwrite a verdict to unblock itself (annex E §E.11.3).

Feature build-out SHALL NOT begin while the verdict is `WAITING_FOR_OWNER_REVIEW` or `REJECTED`, and no task that depends on a screen's final structure SHALL be marked done; domain work that touches no screen is outside this gate (annex E §E.2.4, annex D §D25).

#### Scenario: A clickable shell is not a pass

- **WHEN** the shell compiles and its controls are tappable but the recorded verdict is `WAITING_FOR_OWNER_REVIEW`
- **THEN** no capability's feature work begins, no screen-dependent task is marked done, and the shell is not recorded as delivered

#### Scenario: An approval an agent wrote is not a verdict

- **WHEN** the review record carries `APPROVED` with empty, absent or paraphrased `ownerWords`
- **THEN** the record is read as `WAITING_FOR_OWNER_REVIEW`, feature work stays blocked, and the entry is not accepted as the owner's decision

#### Scenario: The owner approves, and only he can

- **WHEN** the owner has seen the running build's evidence and says in his own words that this is the interface to build on
- **THEN** the record carries `APPROVED`, his words verbatim and the reviewed `buildDigest`, and feature work may begin on that revision

#### Scenario: A rejected review is resolved by changing the interface

- **WHEN** the owner records `REJECTED` with his reason
- **THEN** the verdict stays `REJECTED`, feature work remains blocked, and the next submission is a changed interface with a new evidence set

### Requirement: Home is a status board with no invented numbers (brief §7.4)

Home SHALL be, top to bottom (layout: `annex B §B.3`), exactly: a top app bar with the mark and product name, a global search entry and settings access; a **compact state row** of active jobs, stock alerts/shortages and remnant count, each shown only when real data stands behind it — with none, the row is absent, not zeroed; primary `Create job`; secondary `Receive stock`, `Scan label` and `Resume cutting` **only** when a non-terminal `CutExecution` exists, derived on read (`DEC-ux-06`); recent jobs with title, status, reference, material summary and last activity; and a movement or backup prompt only when genuinely relevant, never on every launch.

An empty notebook SHALL show an empty state naming the next action and offering the sample, and SHALL NOT show a KPI grid, a chart, a hero block, or a zero rendered as a metric.

#### Scenario: Empty database is honest

- **WHEN** Home is opened on an empty notebook
- **THEN** no job count, shortage, remnant count or chart appears, and the empty state offers `Create job` and the sample

### Requirement: The jobs list is compact, searchable and slow to destroy (brief §7.5)

Jobs SHALL be compact rows — not oversized cards — carrying title/reference, material group count, status, last updated and any outstanding parts or shortage (layout: `annex B §B.4`; job detail is `annex B §B.5`, cited not restated). Filters SHALL be status, recent and search (matching is `job-workbook`'s), and the list SHALL distinguish **no jobs at all** from **no results for this query**, naming the query in the second case. Actions SHALL be open, duplicate and archive; delete SHALL be secondary, from an overflow or explicit selection, behind a confirmation naming the records destroyed, and SHALL NOT be a swipe gesture. Status renders as a localised label plus a shape, never colour alone.

#### Scenario: A search miss is not an empty notebook

- **WHEN** a 12-job notebook returns nothing for `gate 118`
- **THEN** the state names `gate 118`, offers to clear the filter, and never says there are no jobs

### Requirement: Parts entry keeps rows readable, and the keyboard accepts fractions (brief §7.6)

Parts SHALL align label, length, quantity and note consistently (layout: `annex B §B.6`), give width to length and quantity first, keep a long label editable without shrinking the numeric fields, and expand a row for secondary fields (spec, priority, note) instead of showing ten columns at phone size. Add and duplicate row SHALL be explicit; paste-list and CSV import appear here and open `job-workbook`'s preview flows, which this screen SHALL NOT re-implement. Validation SHALL appear inline at the failing row with a summary before proceeding, and SHALL NOT block the valid rows.

The length field SHALL accept fractions from the keyboard it opens: a text-capable input (`KeyboardType.Text`, suggestions and autocorrect off) or an equivalent able to produce `/`, space, `.`, `'` and `"`. A `KeyboardType.Number`-only field that makes `37 3/8` untypable is a defect. A fraction helper MAY sit beside the field and SHALL NEVER write a value the operator has not seen. The active unit SHALL stay visible and the raw text SHALL survive a rejection.

#### Scenario: A mixed fraction is typed, not fought

- **WHEN** the operator enters `37 3/8` in a length field on a phone
- **THEN** the keyboard can produce the space and the slash, the field shows `in`, and the parsed value appears beside the text

### Requirement: Stock and material selection makes three groups impossible to confuse (brief §7.7)

The stage SHALL present three groups in fixed order (layout: `annex B §B.8`), each with a header, a divider rule and a group label — not colour alone: **Available stock** (material physically on hand, from `stock-ledger`), **Reusable offcuts** (tracked remnants) and **Stock to buy** (purchasable `StockOption` entries not on hand; `job-workbook` owns the record). Available rows show material/profile, length with unit, quantity or piece ID and, when set, location; offcut rows show piece ID/display code and location; buy rows carry an explicit `To buy` marker and SHALL NOT show an on-hand quantity, while an available row SHALL NOT present a catalogue price as a cost of owning it. An empty group SHALL keep its header and a one-line empty statement. Immediately before the calculate action the stage SHALL show the job's kerf, both end trims, precision and objective, all editable (brief §4.3 #3).

#### Scenario: Twenty bars and a price list are not the same thing

- **WHEN** the shop owns 3 bars of a spec and the catalogue offers 2 lengths of it
- **THEN** the bars appear only under Available stock and the catalogue lengths only under Stock to buy, marked `To buy`

### Requirement: The plan screen presents the computed plan and never recomputes it (brief §7.8, FR-OPT-014)

The screen SHALL read one persisted `PlanRevision` and render it without recalculating (layout: `annex B §B.9`): **status** verbatim through the localised labels `Feasible plan`, `Best plan found`, `Proven optimal for these inputs` — "optimal" only on `PROVEN_OPTIMAL` (annex A §A.7), and `material-use plan` where cost comparison was unavailable; **requested / placed / unplaced counts**, every unplaced part listed by label, quantity and its one `UnplacedReason`, never a bare count; **new stock to buy** (count, length, cost only when comparable); **existing stock used**; **kerf total** and **end-trim total**, separately, never one "waste" figure; **predicted reusable offcuts** (`AWAITING_CONFIRMATION`) and **scrap estimate**, separately; and the **assumptions** — kerf, both trims, precision, objective, engine version.

Below the summary, one expandable section per `PlanBar`, first expanded and the rest collapsed, showing stock identity and total length, ordered segments with part labels and exact lengths, cut loss and end trim, the remainder with the disposition it holds (`Awaiting confirmation` for an unclassified remnant, never "available"), the admitting compatibility rule and any warnings. A stale revision reads stale here and refuses to start a ticket. Numbers stay readable without colour.

#### Scenario: The summary the operator reads before cutting

- **WHEN** a plan has 12 requested, 10 placed, 2 unplaced, one purchase bar and 0.375 in of kerf
- **THEN** all six readings are visible above the bar sections with their units, and both unplaced parts are listed with reasons

#### Scenario: A heuristic is never called optimal

- **WHEN** the revision's status is `BEST_FOUND`
- **THEN** the screen reads `Best plan found` and the word "optimal" appears nowhere on it

### Requirement: Inventory presents the ledger as a searchable list (brief §7.10, FR-STK-010)

Inventory SHALL open on a searchable, filterable list — never a warehouse dashboard — toggling between bars/batches, offcuts and inactive/scrapped records, with consumed, scrapped and archived rows reachable only through the status filter (layout: `annex B §B.10`). A row shows material spec, length, quantity or ID, location and status; a piece opens its origin job, movement history and current status, all read-only. `Scan label` SHALL be first-class beside `Receive stock`, visible without scrolling, ≥ 48 dp, named for screen readers, and the only path that may request `CAMERA` (annex A §A.12, `annex/platform-baseline.md` §P.5.3): the permission SHALL be requested at the moment the operator taps `Scan label`, never at launch, on Home or on arrival here, and a denial SHALL leave manual ID lookup fully usable, explain that it remains available, offer the system-settings path for a permanent denial and SHALL NOT re-prompt in a loop. QR decoding SHALL use **CameraX plus the bundled `com.google.mlkit:barcode-scanning` model** as the one path — working on a clean install in airplane mode, with no online-dependent variant, no Play-services-downloaded model and no ZXing decoder in v1 (annex D §D38, annex A §A.12, annex A §A.23). Any permission or component that dependency merges SHALL be read from the merged manifest and **disclosed** in Data safety, never denied and never treated as the library's own business (annex A §A.12, `annex/platform-baseline.md` §P.5.2). `Receive stock` SHALL open a **batch** form for a quantity of identical bars — spec, length, quantity, location, optional cost/supplier/lot — while a single offcut uses its own single-item form; the two SHALL NOT be one ambiguous screen, and a mathematical remainder SHALL NOT be listed as inventory.

#### Scenario: Two forms, two jobs

- **WHEN** 20 identical bars are received and then one measured offcut is recorded
- **THEN** the first used the batch form in one confirmation, the second the single-item form, and the list shows one batch and one piece

#### Scenario: Scanning works on a clean install in airplane mode

- **WHEN** the app is freshly installed, the device is in airplane mode, and `Scan label` reads an offcut label
- **THEN** the bundled barcode model decodes it with no network access, and no online-dependent or second decoding path exists

#### Scenario: A denied camera costs the shortcut, not the job

- **WHEN** `CAMERA` is denied and the operator needs the same piece
- **THEN** manual ID lookup remains available on the same surface, no prompt repeats in a loop, and the system-settings path is stated

### Requirement: History is the shop's past, readable and read-only (annex A §A.9)

History SHALL list completed jobs and global stock activity, newest first and paginated, each row naming its job or piece, type, quantity or length delta, reason and timestamp (layout: `annex B §B.10.2`). It filters by kind and date range, opens the source record, and offers no edit or delete control. A reconciled execution and an abandoned one are distinguishable by label and shape, and an abandoned one states that no stock changed **only** while it was abandoned before physical work.

**Abandonment is pre-work, and the presentation may not soften it.** Once any `COMPLETED` step, any `PROBLEM` step or any recorded actual measurement exists, the app SHALL NOT offer a simple "abandon, no stock changed" exit: that state SHALL present `review and reconcile` or `correct with a reason` instead, SHALL keep the execution and its reservations, and SHALL NOT use the wording "no stock changed", "ticket discarded" or "nothing was cut" for it (annex A §A.21, annex D §D37; the transition itself is `specs/cut-ticket-execution`'s). This spec presents that refusal as a block-with-remedy naming the counted evidence — completed steps, problem steps, measured steps — never as a confirmable dialog.

#### Scenario: History explains a balance

- **WHEN** a batch shows 17 and its History entry is opened
- **THEN** the receipt of 20, the consumption of 3 and their job links appear, with no way to edit either row

#### Scenario: A ticket that cut something cannot be abandoned cleanly

- **WHEN** an execution has one `COMPLETED` step and the operator looks for the abandon path
- **THEN** no "abandon, no stock changed" exit is offered; the surface offers `review and reconcile` and `correct with a reason`, keeps the execution and its reservations, and never states that no stock changed

#### Scenario: A ticket that cut nothing may say so

- **WHEN** an execution has no `COMPLETED` step, no `PROBLEM` step and no recorded measurement
- **THEN** the confirmed abandonment is recorded, its reservations are released with no movement, and only this state states that no stock changed

### Requirement: Every settings preference changes something observable (FR-SET-005, ADD-007, ADD-008)

Settings SHALL be a real destination, grouped (layout: `annex B §B.14`), every row one accessible target of ≥ 48 dp whose whole surface is clickable, reachable from Home, from the rail/bar and from the top app bar. Every preference SHALL be persisted in DataStore through the data layer and read by code outside the surface; a switch nothing reads is a defect, not a placeholder.

| Preference | Observable effect | Proven by |
|---|---|---|
| Default unit (customary / metric) | every length field names and parses the new unit; stored `Nm` unchanged | one job opened under both units |
| Display precision (1/16, 1/32, 1/64, decimal) | dimensions render at that precision with the `not exact at …` marker where needed | plan screen at 1/16 vs 1/64 on one revision |
| Kerf / tool profiles (list, active) | plan kerf, kerf total, ticket and PDF change together | one job planned under two profiles |
| End-trim defaults (head, tail) | a new plan starts with them, shown as numbers including `0` | plan assumptions on a new job |
| Cost display on/off | cost figures hidden or shown across plan, job summary and reports; nothing deleted | toggle, re-enable, compare |
| Shop name / logo | report headers carry it (Pro per annex A §A.10), never displacing a dimension | rendered report header |
| Backup / restore entry + last export date | opens both flows and states when the notebook was last exported (ADD-008) | Settings row after one export |
| Purchase restore entry | invokes the entitlement policy's restore; the row renders the resulting `Entitlement` | `pro-unlock` restore path |
| Minimum reusable length | the reconciliation prompt fires below it and predicted classification uses it | one remainder below and one above |
| Large-type shop mode (ADD-007) | shop-mode type scale raised on this device, independent of system scale, surviving restart | toggle, restart, open a ticket |
| Language | UI switches locale through the in-app AppCompat picker, surviving restart | `settings.language` |
| Theme (light / dark / system) | the `ColorScheme` changes; the PDF stays black-on-white | `settings.theme`; rendered report |
| Privacy policy | opens the declared policy inside the app | `slot.inAppPolicy` |
| About / rate | version and licences, plus an in-app review entry that never blocks a workflow | About screen; review contract |
| Data export / delete | export offers what the current entitlement can produce — each owned job's plan PDF (with the footer line when `FREE`) and its text share, plus the notebook backup and CSV sets when the entitlement includes them; delete needs a second confirmation naming the counts it removes | the confirmation sheet; the file produced at each entitlement |

Values SHALL be read through `AppSettings`, never duplicated as screen constants. No price SHALL appear in a preference or in UI text (annex A §A.10).

#### Scenario: A preference that changes the work

- **WHEN** the default unit is switched to millimetres and a stored 37 3/8 in part is opened
- **THEN** the field reads its millimetre equivalent and the stored `Nm` is byte-identical

### Requirement: Data export and delete are guarded, and delete is never one tap (FR-SET-006)

The app SHALL let the user export and delete their own data, and SHALL NOT offer a `Clear all` that runs without a confirmation naming what is destroyed and advising an export first. **The export offered is the one the current entitlement can actually produce**, and the sheet names it rather than promising a file the tier cannot write: a `FREE` user is offered each owned job's plan PDF (with its footer line) and text share — the brief's own free export — and a Pro or `UNKNOWN_OFFLINE` entitlement is offered the notebook backup as well, because the notebook JSON is `NOTEBOOK_BACKUP` and gate `UNKNOWN_OFFLINE` keeps it (annex A §A.10, `pro-unlock`). The confirmation states the counts it removes (jobs, parts, specs, batches, pieces, movements), requires an act beyond tapping the row, and offers that export as the stated alternative. Where history matters, the owning capability's archive or correction is preferred. A failed export leaves every record untouched and says so.

#### Scenario: Delete names its cost

- **WHEN** the operator chooses to delete their data
- **THEN** the sheet states how many jobs, parts, batches, pieces and movements will go, offers the export that entitlement can produce (`Export a notebook backup first` when it is Pro or `UNKNOWN_OFFLINE`, `Export this job's PDF first` when it is `FREE`, never a backup a free tier cannot write), and writes nothing until the second confirmation

### Requirement: The notebook is local, and the app says so everywhere it matters (FR-SET-001…004)

The app SHALL have no account, sign-in, developer backend, ads, third-party analytics, session replay, remote config or crash telemetry. Diagnostics SHALL be debug-only (`BuildConfig.DEBUG`), SHALL carry no job, customer, material or stock payload and SHALL NOT reach a network. Core workflows — open, edit, plan, execute, reconcile, label, export, back up and restore local data — SHALL work in airplane mode; only purchase and restore may need a network, and a billing failure SHALL NOT block reading or editing existing records (annex A §A.12). The local-data warning SHALL appear in plain language at first launch, in Settings beside the backup entry, and in the backup-health line carrying the last export date, and SHALL NOT imply that Android system backup is a user-controlled backup.

**The backup-isolation contract is part of "local", and the OS is told so.** `allowBackup="false"` alone SHALL NOT be treated as sufficient, because device-to-device transfer can still move app-private data and Auto Backup otherwise includes databases and shared preferences by default (annex A §A.22, `annex/platform-baseline.md` §P.5.4). The slot SHALL carry, and the **merged manifest of the release artifact** SHALL be checked for, all four of: `android:allowBackup="false"` on `<application>`; `android:dataExtractionRules="@xml/data_extraction_rules"` excluding the notebook from **both** `<cloud-backup>` and `<device-transfer>` — the Room database with its `-wal`/`-shm` files, the DataStore files, and notebook exports under `filesDir`; the legacy `android:fullBackupContent="@xml/backup_rules"` with the same exclusions for pre-API-31 devices; and a recorded merged-manifest reading proving the final attribute values rather than what this slot's own manifest declares (annex A §A.22 clauses 1–4).

Owner-facing copy SHALL NOT imply that the operating system keeps a copy of the notebook: the only portable notebook backup in v1 is the user-initiated JSON export, and the word "backed up" SHALL NOT be used for anything other than a completed user export — never for the device, the account, the OS or a sync that does not exist (annex A §A.22). The honest limit is stated where the claim is made: reading the merged manifest proves the declared flags, not that every manufacturer honours them, so an unrun second-device reading is `UNVERIFIED` (annex A §A.22).

#### Scenario: Airplane mode still plans

- **WHEN** the device is in airplane mode and a job is created, planned, executed and exported
- **THEN** every step succeeds and no network error is shown

#### Scenario: The operating system is not a backup

- **WHEN** the release artifact's merged manifest is read against the app's owner-facing copy
- **THEN** `allowBackup` is `false`, both the cloud-backup and the device-transfer section of `dataExtractionRules` exclude the notebook, the legacy `fullBackupContent` carries the same exclusions, and no string calls the device, the account or the OS "backed up" or a copy of the notebook

### Requirement: The privacy policy is reachable inside the app (FR-SET-007, annex A §A.12)

A declared `privacyPolicyUrl` SHALL be exposed inside the app as a `translatable="false"` string resource, opened through `ACTION_VIEW`, `CustomTabsIntent` or `LocalUriHandler` — never as policy prose pasted into an About screen. The URL SHALL be the factory-published HTTPS policy, never a reserved-host placeholder; a failure to open it says so and offers the address, not a blank screen. The Play Data safety declaration SHALL describe the **built** app and its merged SDKs — including Play Billing's data handling and any permission a dependency contributes — not the intended behaviour, and SHALL agree with the policy the app opens (brief §10.2).

#### Scenario: The policy opens from inside

- **WHEN** the privacy row is tapped on a device with a browser
- **THEN** the declared HTTPS policy opens in a browser or custom tab, and the URL is the resource value

### Requirement: Every screen ships empty, loading, error, stale and success states (brief §11.3, §10.3)

A screen SHALL NOT be considered built until each state it can be read in exists as a resource — copy, layout and action — and none is a blank pane or a wordless spinner. An empty state names the next action; a loading state names what is loading and offers cancel where it is long; an error state names the failure and its remedy; a stale state says what changed and what to do; a success state confirms what happened and no more.

| Screen | Empty | Loading | Stale | Error |
|---|---|---|---|---|
| Home | no jobs yet, sample offered | first read | — | ledger unreadable, retry |
| Jobs | no jobs at all | list read | — | filter/query error |
| Inventory | nothing received yet | list read | integrity mismatch reported | list read failure |
| History | no activity yet | page read | — | page read failure |
| Settings | — | settings read | `UNKNOWN_OFFLINE` stated | settings write failed |
| Parts | no rows; add/paste/import offered | — | list changed under a plan | row and summary errors |
| Stock & Settings | no stock; buy group shown | candidate read | — | candidate read failure |
| Plan | not planned yet | optimizing, progress and cancel | stale, recalculate offered | cancelled, failed, infeasible |
| Cut ticket | cannot start: no current plan | — | revision no longer current | resume failure |
| Reconcile | nothing to review | — | inventory changed since snapshot | completion failed, rolled back |
| Report | no revision to report | render | revision stale, labelled | render/export failed |

#### Scenario: An empty list is never a blank pane

- **WHEN** Inventory is opened before anything was received
- **THEN** it shows an empty state naming `Receive stock` and `Scan label`, with the three groups still identifiable

### Requirement: Failure is presented calmly, and nothing is destroyed by it (brief §10.3, §10.4)

Presenting a failure SHALL state what happened in workshop words, name the object (row, bar, part, piece or file), offer concrete recoveries, and never show a stack trace, exception class, database path or raw error code; a support identifier MAY be shown and SHALL NOT contain job, customer or stock data.

No failure path in this shell SHALL delete or rewrite a record: an optimization exception keeps the input job; a failed export or render leaves jobs and inventory untouched; a failed reconciliation rolls back and says no inventory changed; an invalid backup leaves live data untouched; a failed purchase restore erases nothing and presents no destructive wall over the user's data. Destructive actions — delete, discard draft, scrap, correction, data deletion — SHALL be guarded at the point of action by a confirmation naming the object and consequence, with the destructive choice not the default focus and a non-destructive alternative offered where one exists.

#### Scenario: A failure names the thing, not the stack

- **WHEN** an export fails on the destination provider
- **THEN** the message names the report and the destination, says the file was not written and the records are unchanged, and offers another location

### Requirement: Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status (brief §11.3, R18)

Every interactive element SHALL have a target of at least 48 × 48 dp (64 dp for shop-mode primaries, `cut-ticket-execution`) and an accessible name — visible label, non-null `contentDescription` or `onClickLabel` — with icon-only controls named in the active locale's resources. Critical actions (`Create job`, `Scan label`, `Receive stock`, `Calculate`, `Start cutting`, `Confirm and update stock`, `Delete`) SHALL be reachable and announced with their consequence, and a state change SHALL be announced rather than only drawn.

Text SHALL grow: the app stays usable at a system font scale of at least 200 % on a 360 dp phone with no critical dimension, caption, tab, pill or plan cell clipped or overlapped. No `maxLines = 1` without an overflow indication and no fixed `Modifier.width/height/size` SHALL wrap text; containers grow around content. Status SHALL be conveyed by label **and** shape or icon, never colour alone, and text and controls SHALL meet WCAG AA (4.5:1) against their surface in both themes.

**ADD-007 large type** SHALL raise shop mode's type scale only, on this device and independently of the system scale, persisted in `AppSettings.largeTypeShopMode`, reachable from the ticket and from Settings, and SHALL NOT introduce a second palette — it is the declared scheme at its highest-contrast pairing.

#### Scenario: Two hundred percent on a small phone

- **WHEN** the font scale is 200 % and Home, Plan and Inventory are opened at 360 dp
- **THEN** every value and action is fully visible, nothing overlaps, and the plan scrolls to its last row above the navigation bar

#### Scenario: Status without colour

- **WHEN** a plan is `STALE`, a job `NEEDS_REVIEW` and a piece `SCRAPPED`, viewed in greyscale
- **THEN** each is distinguishable by label and shape alone

### Requirement: The app is born in two languages and every string is a resource (annex A §A.1, DEV-002)

Every user-visible string — labels, buttons, validation, warnings, empty and error states, status and enum labels, accessibility text, dialogs — SHALL be an Android string resource with an `en-US` default and a shipped `ru-RU` translation; a prose literal in Kotlin or Compose is a defect. Dimensions SHALL be formatted with their unit through a resource, and counts SHALL use plural-aware resources, never concatenation. `res/values/` and `res/values-ru/` SHALL ship from the first commit, not at release.

Layout SHALL survive the longer language: no fixed-width pill, tab, chip, button or table cell that fits only English, and every summary label, section strip and status pill SHALL be measured under `en-XA` and `ru-RU` with wrapping allowed. The pseudolocale run SHALL happen before the phase-1 review; `en-XA`/`ar-XB` SHALL never be declared in `locales_config.xml` or committed as a `values-*` tree, and Android's automatic string translation SHALL stay off for `ru-RU` (`.cursor/rules/localization.mdc`).

#### Scenario: Russian does not break the plan summary

- **WHEN** the locale is `ru-RU` and the plan screen is opened at 360 dp
- **THEN** every summary label wraps or grows, the six readings stay readable, and no English string appears

### Requirement: The visual identity is declared before the UI is styled (annex A §A.11)

Before any screen is styled the slot SHALL declare `store/studio.json` with its `mark`, its full `palette` (every role the renderer draws with) and, authored at release, the per-shot `headlines` and `kickers`, `featureTagline` and `featurePill`; the slot's own `ui/theme/Color.kt` SHALL carry the same values, so the pack cannot drift from the app. The palette SHALL follow annex A §A.11's roles — warm off-white surface, graphite on-surface, industrial blue-teal accent, muted-green success, amber warning, oxide-red error, thin neutral dividers — SHALL NOT be Material's default purple seed or a dynamic scheme, and SHALL NOT match another slot's declared palette.

Both schemes SHALL be declared **complete**, not partially: light **and** dark SHALL carry the full Material 3 role set of annex A §A.11 — the `primary`, `secondary`, `tertiary` and `error` groups with their on-colours and containers; `background`/`onBackground`; `surface`/`onSurface`; `surfaceVariant`/`onSurfaceVariant`; `surfaceDim`, `surfaceBright`, `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh` and `surfaceContainerHighest`; `outline` and `outlineVariant`; `inverseSurface`, `inverseOnSurface` and `inversePrimary`; and `scrim`. Annex A §A.11 owns the values, and this spec restates none of them. A role left to an inherited default SHALL be a defect, because an inherited default is how a Material default scheme appears inside a workshop app (annex E §E.8.1). The two slot tokens `warning` and its container sit outside the `ColorScheme` and SHALL be declared beside it (annex A §A.11).

Contrast SHALL be measured on the **actual foreground/background pairs the app draws**, in both schemes — not on pairs the theme declares in the abstract. Every pair used for body text or for a meaning-carrying glyph SHALL reach at least **4.5:1**, including `onSurface` over `surface` and over each `surfaceContainer*` role, `onSurfaceVariant` over `surfaceVariant` and the container roles, `inverseOnSurface` over `inverseSurface`, and the `on-X`/`X` pair of every colour family in light **and** dark (annex A §A.11, annex E §E.8.2). `outline` and `outlineVariant` are stroke roles and SHALL NOT carry text, and `scrim` SHALL be drawn only behind a modal surface at reduced opacity and SHALL NOT carry content.

#### Scenario: The dark scheme is complete, not inherited

- **WHEN** the slot's `ui/theme/Color.kt` and `store/studio.json` are read for the roles the screens actually draw with — including `surfaceDim`, `surfaceBright`, `surfaceContainerLowest` through `surfaceContainerHighest`, `outlineVariant`, `inverseSurface`, `inverseOnSurface`, `inversePrimary` and `scrim`
- **THEN** both schemes declare every one of them, no role resolves to a Material default, and every pair used for body text measures at least 4.5:1 in light and in dark

The slot SHALL own its component vocabulary: a mark glyph, a hero/stat panel, a section strip, stat tiles, a status pill and an empty state, each encoding a decision this app repeats (a bar's cut sequence, a shortfall, a stale plan, a remainder awaiting confirmation) — not wrappers around `Card`. Depth and hierarchy come from tonal fields, meaningful elevation and spacing; the result SHALL NOT read as stock `TopAppBar` + `TabRow` + `Button` + `OutlinedTextField` in `Card`s.

The **mark** SHALL be drawn vector geometry from `studio.json` — a bar with a cut notch and a measured tick (annex A §A.11), never a stock glyph — readable at 48 dp, safe inside adaptive masks, with no baked rounded mask or shadow. General-purpose UI iconography SHALL come from **one** licence-cleared vendored set recorded in `apps/barstock/icons/provenance.json` with its licence text in `docs/icon-provenance.md`; no back arrow, plus, bin, gear, search, scan or share glyph SHALL be hand-drawn as Canvas or path primitives, and a glyph the app's own domain defines MAY be slot-owned, drawn in the set's stroke weight. Both themes SHALL ship; the PDF stays black-on-white and legible in greyscale.

#### Scenario: The pack and the app share one palette

- **WHEN** the declared `studio.json` palette is compared with the slot's `Color.kt`
- **THEN** every declared role matches, and no screen renders in the Material default scheme

### Requirement: Performance and reliability are promised behaviour, measured on a mid-range phone (brief §8.8)

Optimization SHALL never run on the main thread and the UI SHALL stay interactive while it runs. It SHALL NOT be re-run on recomposition, a minor redraw, a scroll, a configuration change or a return to a screen; a run happens when the operator asks, or when an input changed and the operator confirms a recalculation. Expensive validation SHALL be debounced without delaying persistence: a value is stored once it parses, and its validation may settle afterwards. Lists SHALL use stable keys and lazy layouts, and long histories SHALL paginate.

The app SHALL survive process death at every stage — Home, parts entry, stock selection, optimization in progress, plan viewing, cut ticket, reconcile review, the moment after a completion commit, and an export in progress. Surviving means: persisted records are re-read, the destination is restored, draft, stock pool, revision and execution are the same, a half-typed field may be lost and nothing else may be, a running optimization is not presented as finished, and a committed completion is shown as committed once. Restoration SHALL be driven by persisted state, never by a serialized UI tree.

On the test device the build SHALL be measured and recorded — cold start to interactive Home, first frame after a destination change, and ten seconds of plan scrolling during which no optimization is invoked — against `DEC-ux-07`'s thresholds in `device-verification.json`; a miss is reported, never rounded away. Logging SHALL be debug-only and SHALL NOT carry job, customer or stock data.

#### Scenario: Scroll does not recalculate

- **WHEN** a 40-bar plan is scrolled for ten seconds
- **THEN** the solver is not invoked, the dimensions do not change and the frame sequence stays responsive

#### Scenario: Killed mid-optimization

- **WHEN** the process is killed during a run
- **THEN** the next launch shows that job's stock & settings with its inputs intact, states the run did not finish, and writes no revision

### Requirement: Platform targets are declared and re-verified before submission (brief §8.9, D-013)

The slot SHALL build with `compileSdk 37`, `minSdk 26`, JDK 17, Gradle 9.7.1, AGP 9.4.1 with built-in Kotlin, Kotlin 2.3.21 and Compose BOM 2026.09.00 (annex A §A.13, annex A §A.23, `annex/platform-baseline.md` §P.1).

**The SDK target is two different facts, and they SHALL NOT be conflated** (annex A §A.23, `annex/platform-baseline.md` §P.1):

- **`targetSdk 37` is this project's default** — the platform behaviour the app is built and tested against. It SHALL be adopted only after the **API-37 behaviour-change test gate** passes: edge-to-edge insets, predictive back, background work, and the platform behaviours that changed at API 37. Raising it SHALL be justified by that gate and never by the version number alone; if the gate fails, the project target stays at `36` and the failure is recorded rather than the intention (annex A §A.13).
- **`36` is Google Play's current floor**, a publishing minimum that moves on Google's schedule. It SHALL be recorded as its own fact and SHALL NOT be read as this project's default or as the value the app is tested against.

Because the floor moves, the live requirement SHALL be re-read from the published Play target-API page **and** from the Play Console's release page for the app immediately before **every** submission, and the value read SHALL be recorded with its date beside the release (`annex/platform-baseline.md` §P.4.1). If the live floor differs from the recorded one, the pin is raised deliberately with the change recorded, never patched silently, because brief §8.9 is a snapshot and not a standing guarantee. A build whose declared `targetSdk` is below the live Play floor SHALL fail the pre-submission check and SHALL NOT be uploaded.

#### Scenario: The pin is stated once, and the two target facts stay apart

- **WHEN** the build script and version catalog are read
- **THEN** `compileSdk` reads `37`, `minSdk` reads `26`, the project's declared `targetSdk` reads `37` behind a recorded API-37 behaviour-change gate result, Play's floor is recorded separately from it, and no obsolete AGP flag is set

#### Scenario: Below the live floor is not submittable

- **WHEN** the pre-submission check compares the build's declared `targetSdk` against the live Play floor re-read for that submission
- **THEN** a build declaring a target below that floor fails the check, names both values and the date each was read, and is not uploaded

### Requirement: The device run is the evidence, and it is recorded (device-testing rule)

Phase-1 verification SHALL run on the attached test device addressed by serial `R58MB3SGZVL`, after confirming `adb -s R58MB3SGZVL shell getprop ro.product.model` reads `SM-A405FM`; a run on any other device is void. It SHALL install the debug APK built from the revision under review, drive every screen here — first launch, the sample, all five destinations, one full job from details to report, a ticket, a reconciliation and a settings change — and photograph what appeared. No emulator SHALL be used.

`apps/<slot>/device-verification.json` SHALL record the serial, timestamp, artifact path and sha256, the revision's `buildDigest`, and at least three observations of what was tapped and what appeared; an unchanged `buildDigest` carries the verdict, and a changed revision requires a fresh run. A run that could not happen is `UNVERIFIED`, reported as such, never as a pass.

#### Scenario: The record names what was seen

- **WHEN** the handoff is read before checkpoint 1.5
- **THEN** it names the serial, the artifact hash, the revision digest and at least three observed tap-and-result pairs, including the first launch

### Requirement: Microcopy states only what is true (brief §7.12, §13.6)

Every string SHALL use workshop nouns (job, part, bar, offcut, kerf, end trim, cut ticket, stock) and SHALL explain a less-common term once. Copy SHALL NOT claim a capability the build lacks, SHALL NOT say "optimized" without a `PROVEN_OPTIMAL` result, SHALL NOT report a saving the app cannot compute, and SHALL NOT say a job is "all set" while an unplaced part, a stale plan or an unresolved step exists. Counts SHALL be stated as counts (*3 parts could not be placed with the selected stock*), never as a percentage alone.

#### Scenario: No cheerful lie

- **WHEN** a plan carries two unplaced parts and the screen is read
- **THEN** no string says the job is complete or successful, and the unplaced count is stated with its remedy

## Error states

Every row is a required, localised presentation state from brief §10.3. This spec owns **how it is shown and what the operator can do next**; detection and the stored consequence belong to the capability in the last column and are cited, never re-implemented. None shows a stack trace, exception class, database path or raw code; none writes stock or deletes a record; every copy is a resource in both shipped locales.

| Brief §10.3 row | Where it appears | Copy intent (calm, actionable) | Recovery offered | Detection owned by |
|---|---|---|---|---|
| Part length invalid or unparsable | parts row, paste/CSV preview | names the field, shows the accepted forms, keeps the text | correct it; nothing saved | `cut-planning` / `job-workbook` |
| Quantity missing or out of range | parts row, preview | states the allowed range and the value entered | correct it; the row is kept | `job-workbook` |
| Stock too short or no compatible stock | stock & settings, plan summary | required against available, and that no bar was invented | receive stock, add a buy option, change material | `cut-planning` / `stock-ledger` |
| Unplaced parts remain | plan summary, ticket, report | *N parts could not be placed with the selected stock*, each with its reason | add stock, buy, change objective, replan, or close with a recorded shortfall | `cut-planning` |
| Optimization cancelled or failed | plan | cancelled saved nothing; failed names the bar and rule | run again; inputs intact | `cut-planning` |
| Plan stale after a job, inventory or settings edit | plan, ticket, Home | says what changed and that recalculation is required before cutting | recalculate | `cut-planning` |
| Material spec mismatch | stock & settings, plan bar | names both specifications and the rule that refused | choose compatible stock or create a shared group | `cut-planning` |
| Duplicate import rows or invalid CSV columns | import preview | flags the row, names the column, nothing committed | fix, exclude explicitly, or cancel | `job-workbook` |
| Export could not be created or the destination failed | report, label, backup | the file was not written; jobs and inventory are unchanged | another location, retry, share as text | `reports-and-backup` |
| Restore failed validation | restore | the file was not applied and the notebook is unchanged | another file; export the current notebook first | `reports-and-backup` |
| Unknown QR code or record gone | scan | *this code is not in this notebook*, with no accusation | manual ID lookup, receive stock | `stock-ledger` |
| Camera permission denied | scan | manual ID lookup still works; no repeat prompt | grant it in system settings, or look up by ID | `stock-ledger` |
| Billing unavailable, pending, cancelled, already owned, not restored | Pro entry points | states the actual purchase state, never unlocked while pending | retry later, restore purchases; data stays readable | `pro-unlock` |
| Reconciliation blocked because inventory changed | reconcile | no inventory changed; the named piece or batch is now *state* | recalculate the plan or correct inventory | `cut-ticket-execution` / `stock-ledger` |
| Database migration or persistence error | any screen | the change was not saved and stored data is still there, with a support identifier | retry, export, restart; never a silent success | data layer |

A state with no remedy SHALL NOT exist: where the app cannot offer a way forward it says what was not done, what is still safe, and what the operator can do outside the app.

## Decisions taken in this spec

- **DEC-ux-01 — Units and kerf are gated at the first real optimization, not at launch.** Brief §4.1 forbids a wizard and §6.3 a universal kerf, so the rule is enforced where a value is consumed. Rejected: a launch-time setup wizard, which blocks Home and asks before the user knows what it is for.
- **DEC-ux-02 — The sample is a demo record set outside the notebook**, shown through the real screens with a persistent banner and copied only by an explicit action creating new ids. Rejected: seeded rows with an `isSample` flag — brief §4.1 #4 forbids a fake job in the real work list, and a flag is one query from wrong.
- **DEC-ux-03 — The job workflow is a nested back stack inside Jobs, not a destination family.** Rejected: a bottom-bar tab per stage, which brief §7.3 names as the thing not to do and which cannot survive translation.
- **DEC-ux-04 — The section strip collapses inactive stages to glyphs when labels do not fit**, the longest locale deciding. Rejected: a fixed-width pill row — the localisation defect the identity rule already fails.
- **DEC-ux-05 — Back never asks for confirmation at a state-preserving stage.** Confirmation belongs to actions that destroy data. Rejected: "discard changes?" on Back, which trains the operator to dismiss dialogs.
- **DEC-ux-06 — `Resume cutting` is derived from a non-terminal execution on read.** Rejected: a stored resume flag — a second truth that process death can leave lying.
- **DEC-ux-07 — Performance thresholds are this spec's product thresholds**, not vendor requirements: cold start to interactive Home ≤ 2.5 s, first frame after a destination change ≤ 200 ms, zero optimizer invocations during ten seconds of plan scrolling, measured on `R58MB3SGZVL`. Rejected: citing an Android baseline as if it were measured here.
- **DEC-ux-08 — ADD-008's last-export date adds a DataStore key, not a Room column.** `AppSettings` carries `backupReminder` but no export timestamp; the value is written beside the settings on export success and read by Settings, and `design.md` SHALL record the key. Rejected: a new Room column — annex A §A.6 binds the schema.
- **DEC-ux-09 — Every destination exists for every user; the Pro gate appears at the action.** A free user opening Inventory sees the destination and `pro-unlock`'s gate at the first Pro workflow — never a hidden tab and never a fabricated empty list implying the shop owns nothing.
- **DEC-ux-10 — Large type is a preference over one theme**, the declared scheme at its highest-contrast pairing. Rejected: a second high-contrast palette, which `scripts/core/palette.mjs` exists to catch.
- **DEC-ux-11 — Failure presentation is this spec's; detection is not.** The error table names the owning capability per row, so no second validator, retry policy or ledger rule can grow here. Rejected: a shell-level catch-all handler, which re-reports and hides evidence.
- **DEC-ux-12 — No screen-level instrumentation.** Performance is read from debug builds and the device record; no analytics SDK is added to answer a performance question (brief §8.8).

## Honest limits

- **This spec proves structure and presence, never calm.** It can require a state, a name, a target size and a resource key; whether a screen reads as a workshop instrument is the owner's judgement at checkpoint 1, and `python scripts/visual-qa.py` reports pixels without approving them.
- **Nothing here has been photographed, themed or run.** No Android source exists for this slot, so there is no screenshot, no `apps/<slot>/ui-acceptance-review.json`, no built theme and no device run behind any statement in this file; every capture, palette and device claim is an obligation on a future run and is `NOT RUN` today (annex D §D.4, annex E §E.12).
- **The modern-UI gate's verdict is the owner's, and a green build cannot be inferred into it.** A compiling shell, a passing static check, a complete capture set and a professional-looking palette are each consistent with `WAITING_FOR_OWNER_REVIEW`; nothing in `scripts/` reads the review record, so `APPROVED` exists only in the owner's own words and an agent cannot move the verdict out of `WAITING_FOR_OWNER_REVIEW` (annex E §E.2.3, §E.11.2, §E.12).
- **The state matrix is a contract, not a test.** A scan can read that an empty state exists; that it is reachable, and that its copy helps, is observed only where the device run exercised it.
- **200 % legibility is a device reading.** Static scans find the causes of clipping — a fixed extent, a `maxLines = 1` with no overflow — and cannot see the rendered collision.
- **Contrast is measured on declared colours.** `scripts/core/palette.mjs` gates the declared palette against WCAG AA; it cannot see a colour inside a drawable, a dynamic scheme, or a disabled state below 4.5:1.
- **Localisation is verified as presence, not quality.** The sensors prove both trees exist, no literal reaches a composable and no placeholder ships; a wrongly translated workshop noun still reads fluent.
- **The performance numbers are one device and one build.** `R58MB3SGZVL` is a 2019 mid-range phone, so the reading speaks for that class, not for a slow device under thermal load or a large restored notebook.
- **Process-death survival is proven per stage**, only for the stages the run exercised; a stage nobody killed and re-opened is designed, not demonstrated.
- **"No data leaves the device" is measured from the build, not the wire.** Absent SDKs, telemetry calls and a self-declared `INTERNET` permission are inspectable; runtime traffic and a dependency's own behaviour are review items, not a gate.
- **DEC-ux-07's thresholds and DEC-ux-08's key are this spec's inventions**, stated so they can be argued with rather than discovered, and neither is a measured standard.
- **A palette check measures declared colours, not beauty.** `scripts/core/palette.mjs` can prove a declared palette is derived and legal — WCAG contrast on the declared pairs, the accent's hue and chroma against its fields, distinctness from another slot — and it can say nothing about a colour inside a drawable or gradient, a dynamic scheme, a disabled state below the threshold, a pair a screen composes at runtime, or whether the result looks like a workshop instrument (annex E §E.8.5).
