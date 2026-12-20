# Annex E — Modern-UI acceptance gate

**Status:** authored 2026-10-25 against the second audit. **Binding and release-blocking.** It governs
UI acceptance only and never weakens a domain rule in annex A: where this annex and annex A disagree
about data, arithmetic, enums or the ledger, annex A wins and the disagreement is reported.

**Precedence.** Annex A §A.0 ranks the brief, annex A, then the capability specs. This annex sits
beside annex D as a register of decisions at the same level: a capability spec cites `annex E` and adds
only what is local to its screen. It states no product behaviour of its own — it states what has to be
true before a screen may be called delivered, and who is allowed to say so.

---

## E.1 Why this gate exists

The first package specified a look and no way to judge one. It named a palette, a mark, a type scale and
a component vocabulary, and it left the question *is this screen usable* to whoever finished the work.
The measured consequence, recorded in `annex D §D25`: the three cheapest things to produce — a shell
that compiles, a design board, a set of clickable controls — are all indistinguishable from done when
read as prose, and none of them is evidence that a saw operator can use the app at arm's length.

Once those are accepted, deep feature work proceeds on a UI the owner has never seen running, and the
review that should have stopped it arrives after every screen is fixed in place. At that point a
rejected look is not a correction, it is a rewrite of every screen whose state, navigation and
components were built on top of it.

This gate exists to make the review come first and to make "it works" a claim with an artifact behind
it. Its subject is the **running build**: what the app renders, what a tap does, what a state looks
like, and whether the owner has said, in his own words, that this is the app to build on.

## E.2 Scope and position in the task order

**E.2.1 What is in scope.** The gate judges the product's interface: its screens, states, layout at
two window sizes, both colour schemes, large text, accessibility semantics, motion, system-UI
integration and shop-floor usability on the test device. It judges nothing about the optimizer, the
ledger, backup, Billing or any arithmetic — those are annex A's and the capability specs', and a green
UI gate says nothing about them.

**E.2.2 Position.** The gate applies **after a runnable shell exists and before deep feature
implementation**, in this order, and no step may be reordered because the next one looks quick:

1. **Runnable shell** — Material 3, stable Navigation 3, Material 3 Adaptive, the slot's declared
   theme, the five destinations of annex A §A.9 and the job workflow's nested back stack.
2. **Real-shaped fixtures** — the screens render data in the shape the domain stores (E.3), never
   placeholder text.
3. **Evidence** — captures of the running build on the test device, in the matrix of E.4.
4. **Owner review** — the owner reads the captures and, where he wants, the running build, and returns
   a verdict in his own words.
5. **Feature build-out** — only after the verdict, and only on an `APPROVED` review.

A shell that exists but has not been captured is at step 1. A capture set that has not been reviewed is
at step 3. Work that starts step 5 without step 4 is the defect `annex D §D25` records.

**E.2.3 Verdict vocabulary.** The review record of E.11 carries exactly one of three verdicts, and
these three are the whole set:

| Verdict | Means | Who may write it |
| --- | --- | --- |
| `WAITING_FOR_OWNER_REVIEW` | the evidence set exists and is being presented; no feature work may proceed past the gate | an agent — this is the state evidence is submitted in |
| `APPROVED` | the owner has seen the running build's evidence and said this UI is the one to build on | **the owner only**, and only in his own words |
| `REJECTED` | the owner has seen it and it is not acceptable; the reason is his, verbatim | **the owner only**, and only in his own words |

An agent MAY set `WAITING_FOR_OWNER_REVIEW` and MAY never set `APPROVED` or `REJECTED`. Approving on
the owner's behalf is the same act as recording a release approval he did not give
(`.cursor/rules/release-gate.mdc`) and is forbidden for the same reason: an approval is a decision, and
a decision has an author. A `REJECTED` review is resolved by changing the interface and re-submitting;
it is never resolved by re-describing the same screens in new prose (`annex D §D25`).

**E.2.4 What the gate blocks.** While the verdict is `WAITING_FOR_OWNER_REVIEW` or `REJECTED`, no
capability's feature work SHALL begin, and no task that depends on a screen's final structure SHALL be
marked done. Domain work that does not touch a screen — the arithmetic of annex A §A.3–§A.4, the
solver contract of §A.7 — MAY proceed, because the gate judges the interface and has no opinion about a
`Nm` value.

## E.3 The ten screens that must exist for the gate

Ten screens, presented as ten review units. A unit combines stages that belong to one surface (the
job list with its detail; the plan's settings with its result), because they are judged together.

The ten units are the **five primary destinations** of annex A §A.9 — Home, Jobs, Inventory, History,
Settings — together with every workflow surface that is not one of them: the job detail inside the Jobs
unit, Parts, plan settings and result, the cut ticket, reconciliation, and Report. A shipped surface
missing from this table is a surface the gate cannot photograph, and a gate that cannot photograph a
surface cannot clear it (E.12).

Every row names the requirement that owns the screen's behaviour or presentation, cited by its exact
`### Requirement:` title. A row whose owning requirement has not been read is not a review — it is an
impression.

| # | Screen | State that must be shown | Interaction that must work | Data shape (real, never `Lorem`) | Owning requirement |
| --- | --- | --- | --- | --- | --- |
| 1 | **Home** | the populated state (three recent jobs, a non-terminal execution, one stock alert) **and** the empty notebook state | `Create job`, `Receive stock`, `Scan label`, `Resume cutting` (only while a non-terminal `CutExecution` exists), a recent job opening its detail, a settings action | job titles with references, `JobStatus` labels from the closed set, last-activity timestamps, a real material summary; on the empty notebook **no** zero and no grid | `Home is a status board with no invented numbers (brief §7.4)`; `First launch opens on a useful shop, not a wizard (brief §4.1, FR-SET-004)` |
| 2 | **Jobs list + job detail** | the list populated, the list empty, **and** a query that returns no rows; a detail for a `DRAFT` job and one for an `IN_PROGRESS` job | search, status filter, open, duplicate, archive, delete behind its confirmation; detail fields editing with the draft visible | ≥ 12 job rows with distinct titles/references and mixed `JobStatus`; the search-miss state naming the query it ran | `The jobs list is compact, searchable and slow to destroy (brief §7.5)`; `The job workflow is contextual and Back never destroys work (brief §7.3, §4.4 #6)`; `A job is created from a real customer job (FR-JOB-001)` |
| 3 | **Parts editor** | rows populated, one row in an inline validation error, and a summary of errors above a valid list | add row, duplicate row, type `37 3/8` in a length field from the keyboard it opens, expand a row for secondary fields, fix the failing row | part labels, `Nm` lengths rendered at the revision's precision with the unit visible, integer quantities, material spec ids; the fraction entry is a fixture, not a demo of the keyboard | `Parts entry keeps rows readable, and the keyboard accepts fractions (brief §7.6)`; `Part validation, limits and the duplicate-label warning (FR-JOB-005, FR-JOB-006)` |
| 4 | **Plan settings + plan result** | settings before a run (empty kerf, both trims shown as `0`), a running optimization with progress and cancel, and a result for `BEST_FOUND` | choose stock from the three groups, enter kerf/trims/precision/objective, calculate, cancel, expand one bar, read the unplaced list | the three groups populated with real specs and offcut codes; the result's counts, kerf total and end-trim total kept separate. A defensible fixture is annex A §A.4's own example: a `240 in` source, three `60 in` parts, kerf `0.125 in` ⇒ `0.375 in` of kerf and a `59 5/8 in` remainder | `Stock and material selection makes three groups impossible to confuse (brief §7.7)`; `The plan screen presents the computed plan and never recomputes it (brief §7.8, FR-OPT-014)` |
| 5 | **Inventory** | the list populated across bars, offcuts and inactive records; the list empty before anything was received; and the integrity-mismatch state | search, status filter, open a piece's read-only history, `Receive stock` opening the batch form, `Scan label` as a first-class action | batches with quantity and location, pieces with display code and required location, movement rows with type/quantity/reason/timestamp — read-only in this screen | `Inventory presents the ledger as a searchable list (brief §7.10, FR-STK-010)`; `Inventory list, filters, history and shortfall (FR-STK-009, FR-STK-010, FR-STK-011)` |
| 6 | **Cut ticket (shop mode)** | one current step with its part label and cut length, the persistent progress count, and the three actions distinct by label and shape | `Done` in one tap, `Skipped`/`Problem` with their confirmation, next/previous across a bar boundary, Back as a safe exit, the large-type toggle | `7 of 12 cuts` derived from `(PlanBar.sequence, step sequence)`; the step's `plannedNm` at the largest type with tabular numerals and its unit; the stock identity in the header | `Shop / saw mode — high contrast, one step, no delay (FR-CUT-008, ADD-007, brief §7.9)`; `One source bar at a time, and navigation never changes a status (FR-CUT-003)` |
| 7 | **Reconciliation** | the review before confirmation, with every proposed outcome visible, and the statement that no inventory has changed yet | resolve each remainder (reusable with a measured length / scrap / needs measurement / none), read each bar's proposal, open the shortfall close with its reason field | per-source `ExecutionBarOutcome` proposals: `sourceDisposition`, planned length, the remainder with its proposed `RemainderDisposition`, unresolved steps, unplaced parts, kerf and trim totals | `The review mutates nothing (FR-CUT-007, brief §4.4.7, annex A.8)`; `Atomic, idempotent reconciliation (FR-STK-008, brief §4.5, annex A §A.8)` |
| 8 | **Settings** | the grouped surface with its sections readable at compact and expanded widths | every row acting on a real preference: unit, precision, kerf profiles, trims, cost visibility, shop name, backup entry with its last-export date, purchase restore, minimum reusable length, large type, language, theme, privacy, about, data export/delete | the preference names of `AppSettings` plus `ADD-007`/`ADD-008`; the last-export date read from the backup-health record; **no** price in any row | `Every settings preference changes something observable (FR-SET-005, ADD-007, ADD-008)` |
| 9 | **History** | the populated list newest-first across a page boundary, the empty state, and a reconciled entry beside an abandoned one distinguishable **without colour**; no row carries an edit or delete control | filter by kind, filter by date range, page forward and back, and open the source record an entry names — the right pane at expanded width | execution and movement rows naming their job or piece, type, quantity or length delta with its unit, reason and timestamp; a shortfall close showing its reason and `n of m produced`; one long `ru-RU` reason wrapping | `History is the shop's past, readable and read-only`; `History and audit — who cut what, against which revision (FR-CUT-001, FR-CUT-003, FR-CUT-006)`; `Corrections and reversals — history is never edited (FR-STK-005, annex A §A.8)` |
| 10 | **Report and export** | the revision identity the document will name — number, creation time, engine version, solver label — the warning block rendered in full and **first**, and the outline with unplaced parts named rather than collapsed to a count; the empty state naming `Calculate plan`, a stale or superseded revision labelled as history and still exportable, and a destination failure | `Export report`, `Print cut ticket`, `Share as text`, `Export CSV`, `Export notebook` and `Restore notebook` (cross-referenced from Settings), open an outline section to read it, and recover from a failed destination by choosing another location | one saved revision's `ReportModel` and nothing re-derived: requested / placed / unplaced counts; kerf loss, trim loss, reusable remnants marked *awaiting confirmation*, scrap and unplaced parts as five separate readings; integer `Nm` lengths and integer cents; the non-certification footer; an empty cost field read as unknown | `An export is a read-only projection of one saved plan revision`; `The printable cut ticket is the ticket's own numbering` |

**E.3.1 Fixtures are domain-shaped.** A fixture value SHALL be what the domain would store: an integer
`Nm` length rendered through the formatter, an integer-cents cost, a closed-set status, a UUID id, a
piece `location` string. `Lorem ipsum`, `Part 1`, `Job A`, `$123.45` as a stand-in for a computed total,
and a chart with numbers no record holds are all defects, because they hide the layout failures real
data produces — a long material spec name, a 1/64-precision length, a 12-character display code, a
Russian label.

**E.3.2 The fixtures are not a sample product.** The demonstration job of annex A §A.9 and the
workshop requirement `First launch opens on a useful shop, not a wizard (brief §4.1, FR-SET-004)` is a
separate, explicitly marked demo state. Gate fixtures SHALL NOT be seeded into the real notebook as
though a shop owned that material.

## E.4 Screenshot and evidence matrix

**E.4.1 Required captures.** Every screen of E.3 is captured at both window sizes and in both schemes.
Ten screens × two width classes × two schemes is **40** required captures:

| Width class | Target | Why this width |
| --- | --- | --- |
| **compact** | 360–420 dp wide | the phone at the saw; the width where a summary label, a status pill and a plan cell fail first |
| **expanded** | ≥ 840 dp wide | where annex A §A.1 and `Exactly five primary destinations, hosted by Navigation 3 (annex A §A.9, brief §7.3)` move the destinations to a rail and the content to two panes |

Each of the 40 covers one screen, one width class and one scheme — the cross-product above is the
requirement, not a list to sample from. On top of those, the gate requires:

| Additional evidence | Count | What it proves |
| --- | --- | --- |
| **Large-font set** — all ten screens, compact, at 200 % system font scale, one scheme | 10 | a dimension, caption, tab, pill or plan cell is not clipped or overlapped (`Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status (brief §11.3, R18)`) |
| **Shop-floor view** — shop mode with large type on, photographed at working distance with the ambient light of the shop floor, driven one-handed | 1 | the screen the app exists for is readable at arm's length (annex A §A.9) |

The minimum evidence set is therefore **51** captures. The large-font set is compact-only on purpose:
200 % on a 360 dp phone is the failing case, and a set that shows only the roomy one proves nothing.

**E.4.2 The evidence kind list.** `annex D §D25` names six kinds of evidence, and the matrix above is
how each is produced: compact **and** expanded layouts; light **and** dark schemes; large text;
accessibility semantics (E.9); system-UI integration — edge-to-edge insets and predictive back (E.7);
and shop-floor usability at the saw (E.9). A review that omits one of the six is incomplete, not
partial.

**E.4.3 Where captures live, and what is committed.** The factory's capture output belongs under the
slot's `captures/` directory (`apps/<slot>/captures/`), which is gitignored — a pipeline output, not
committed material; captures at this gate are device screenshots taken during the phase-1 run, not
`scripts/media-capture.mjs` output, which is phase-2 release work and refuses to run without the
owner's recorded release approval (`.cursor/rules/release-gate.mdc`). No screenshot is
checked in. **The committed evidence is the recorded review of E.11**, which names each capture, the
revision and the owner's verdict — never a checked-in image of an unstyled app, and never an image
presented in place of the record.

**E.4.4 File convention.** Each capture SHALL be named

```text
<yyyyMMdd-HHmmss>Z-<buildDigest[0..11]>-<screen>-<compact|expanded>-<light|dark>[-<variant>].png
```

under `captures/ui-gate/`, where `<screen>` is one of `home`, `jobs`, `job-detail`, `parts`,
`plan-settings`, `plan-result`, `inventory`, `ticket`, `reconcile`, `settings`, `history`, `report`. The
list carries twelve tokens for the ten review units of E.3 — the Jobs unit owns two surfaces and the plan
unit owns two — and `<variant>` is `largefont` or `shopfloor` where it applies. The timestamp orders the
set; the digest ties every image to one revision. A capture whose filename carries a digest that is not
the reviewed revision is evidence about a different app.

**E.4.5 The capture must be of the running build.** Every capture SHALL come from the build installed
and launched on the factory's test phone, addressed by serial `R58MB3SGZVL` after confirming
`adb -s R58MB3SGZVL shell getprop ro.product.model` reads `SM-A405FM` (`.cursor/rules/device-testing.mdc`,
`The device run is the evidence, and it is recorded (device-testing rule)`). It SHALL be captured as
bytes (`adb exec-out screencap -p` through a binary channel, never a text pipeline) and written under
the repository, never to the system temp directory (`.cursor/rules/workspace-hygiene.mdc`).

**E.4.6 What fails E.4.** A mock-up, a design board, a Figma frame, a composited screenshot with a
device shell or a marketing layout drawn around a plain screen, a capture of an emulator, a capture of a
previous install, and a capture whose screen is a static preview all fail the gate. Each is a claim
about a build that was not photographed: the pack rule that a mock-up over an unstyled app is a false
claim (`.cursor/rules/visual-identity.mdc`) applies here to the review itself.

## E.5 Interaction obligations

Every visible interactive element SHALL satisfy all four of the following. A control that satisfies
three is not delivered.

1. **A handler that does something real.** It SHALL change persisted state or navigate to a real
   destination. An element whose handler is empty, logs, shows a message, or mutates only composition
   state is not a control.
2. **A pressed and a disabled state.** Press feedback SHALL be visible; a disabled control SHALL be
   distinguishable from an enabled one by more than colour, and being disabled SHALL have a stated
   reason and a stated way to become enabled.
3. **A semantics label.** Visible text, a non-null `contentDescription` or an `onClickLabel`, in the
   active locale's resources, naming what the control does and — for a destructive one — what it
   destroys.
4. **A target of at least 48 × 48 dp**, and at least **64 dp** for shop-mode primary actions (annex A
   §A.9).

**E.5.1 Banned in a gate submission.** Each of these is a defect, not a staging aid, and any one of
them fails the gate:

- `onClick = {}`, a handler with only `TODO()`, a comment in place of an action, or a lambda that logs.
- Any "coming soon", "not implemented", "sample screen" or equivalent string on a shipped surface.
- A dashboard, chart, stat tile or hero block whose numbers are invented, hardcoded or derived from
  nothing — including a mock figure that looks plausible (`Home is a status board with no invented
  numbers (brief §7.4)`).
- A success toast, snackbar or confirmation for an action that persisted nothing.
- A control that is visually present but permanently disabled with no explanation, no reason and no
  remedy.
- Navigation that renders a destination's title and nothing else, or a button that navigates to the
  screen it is already on.
- A screen that renders a static preview, a preview screenshot, or a Compose `@Preview` composition
  inside the app.

**E.5.2 The state-change test.** For every control, the reviewer SHALL be able to name what changed
after the tap: a row created, a status moved inside its closed set, a preference written, a destination
entered, a file chosen. "The screen looked different" is not a state change; a recomposition is not a
state change.

## E.6 State coverage

**E.6.1 Six variants, where the domain allows.** Every screen SHALL ship, as resources — copy, layout
and action — the states it can actually be read in: **empty, loading, error, blocked, stale and
success**. "Where the domain allows" is a real qualifier and not an escape: Home has no stale state
because nothing it shows can be stale, and a screen with no asynchronous read has no loading state —
but a screen that can be empty SHALL have an empty state, and one that can fail SHALL have an error
state. The per-screen matrix of `Every screen ships empty, loading, error, stale and success states
(brief §11.3, §10.3)` is the floor; `blocked` is required wherever the domain has one, as the cut
ticket's derived blocked state does (`Actual measurement sits beside the plan, never over it
(FR-CUT-005)`).

**E.6.2 What each variant owes.**

| Variant | Owes |
| --- | --- |
| empty | names the next action and offers it; never a blank pane, a wordless spinner, or a zero rendered as a metric |
| loading | names what is loading; offers cancel where the wait is long |
| error | names the failure in workshop words, names the object, and offers the action that recovers |
| blocked | says what blocks it, what is therefore not possible, and the one non-destructive way forward |
| stale | says what changed and what to do about it (`A plan revision is versioned and can go stale (FR-OPT-010, FR-OPT-015, FR-JOB-008)`) |
| success | confirms what happened and no more — never a claim the app cannot support (`Microcopy states only what is true (brief §7.12, §13.6)`) |

**E.6.3 No fabricated metric on an empty database.** An empty notebook SHALL NOT show a job count, a
shortage, a remnant count, a chart or a zero dressed as a measurement. The row is absent, not zeroed
(annex A §A.9, `Home is a status board with no invented numbers (brief §7.4)`).

**E.6.4 The failure names the recovery.** A failure state SHALL name the action that recovers it —
recalculate, receive stock, retry, choose another location, look up by ID, grant the permission in
system settings. A state with no remedy is banned (`Failure is presented calmly, and nothing is
destroyed by it (brief §10.3, §10.4)`).

**E.6.5 Cross-reference, not a claim of execution.** The gate's review SHALL read the concepts
`.cursor/rules/ui-ux-baseline.mdc` fixes — a back stack the host owns, adaptive widths, text that can
grow, motion that means something, named controls with 48 dp targets, and placed insets — against the
screens in front of it. Reading that rule is not evidence that its sensor ran; this annex claims no
check was executed, and a review that says "ui-ux-baseline passed" without a command's output has
recorded a claim nobody measured.

## E.7 Layout and responsiveness

**E.7.1 Window size classes are read, not guessed.** The shell SHALL derive its layout from the
window's size class rather than from a device model, an orientation flag or a boolean "isTablet". The
expanded breakpoint that moves the destinations to a rail and the content to two panes is **840 dp**
(annex A §A.1; `Exactly five primary destinations, hosted by Navigation 3 (annex A §A.9, brief §7.3)`).

**E.7.2 One pane compact, two panes expanded.** At compact width a destination SHALL be a single pane
with a single back stack. At expanded width every **list + detail** pair SHALL be two panes — Jobs and
job detail, Inventory list and piece detail, and a plan's bar list and the selected bar — with the
detail pane showing the selected record and a real selection state, not an empty frame beside a list.

**E.7.3 The adaptive navigation surface.** The navigation container SHALL be
`NavigationSuiteScaffold` from `androidx.compose.material3:material3-adaptive-navigation-suite`, with
the artifact declared explicitly in the version catalog; `NavigationSuiteScaffold` does not resolve
without it. A hand-rolled bar-plus-rail pair that reimplements the suite's breakpoint behaviour is a
defect: it is the same interface decision made twice, and the second one drifts.

**E.7.4 Text is allowed to be long.** No fixed-width pill, tab, chip, button or table cell that fits
only English; no `maxLines = 1` without an overflow indication; no fixed extent that wraps or truncates
a value. Containers SHALL grow around their content, and the longest declared locale decides
(`The app is born in two languages and every string is a resource (annex A §A.1, DEV-002)`).

**E.7.5 The keyboard is placed, not ignored.** The field being edited SHALL remain visible while the
IME is open, on the smallest supported width; the screen SHALL scroll or resize so the caret and the
field are above the keyboard, and a numeric entry SHALL not be covered by the keypad it opened.

**E.7.6 Insets are consumed.** The app SHALL draw edge-to-edge and handle system bar and IME insets
explicitly: no content under a status bar, no action under a navigation bar, no double padding where a
scaffold already insets. Predictive back SHALL be opted in and handled by the navigation host, never
intercepted in the activity.

## E.8 Theme, contrast and colour

**E.8.1 Both schemes are complete.** Light **and** dark SHALL declare every role the theme draws with —
the role set of annex A §A.11, complete in this revision with the surface-dimming, container, inverse
and outline families — including the `primary`/`secondary`/`tertiary`/`error` groups with their
on-colours and containers, `background`/`onBackground`, `surface`/`onSurface`, `surfaceVariant`/
`onSurfaceVariant`, the `surfaceDim`/`surfaceBright`/`surfaceContainer*` family, `outline`,
`outlineVariant`, the `inverse*` group and `scrim`. A role left to an inherited default is a defect,
because an inherited default is how a Material purple appears in a workshop app.

**E.8.2 Contrast is measured on the pairs actually used.** Every real foreground/background pair SHALL
reach at least **4.5:1** for body text, in light **and** in dark — not the pair the theme declares in
the abstract, but the pair each screen renders: a caption on a container, a status pill on a surface,
a dimension on a tonal panel, a disabled label. Large display text MAY use the 3:1 threshold the same
standard allows, and the gate SHALL not use that allowance to excuse a caption.

**E.8.3 Status is never colour alone.** Every status — `JobStatus`, `PlanState`, `CutStepStatus`,
`ExecutionStatus`, `StockPieceStatus` — SHALL be conveyed by a localised label **and** a shape or icon,
so a greyscale print and a colour-blind operator read the same thing (annex A §A.5).

**E.8.4 The palette is declared, shared and unique.** The slot's palette SHALL pass
`scripts/core/palette.mjs` — contrast, accent hue and chroma, distinctness — and SHALL NOT match
another slot's declared palette. The colours declared in `store/studio.json` SHALL be the colours in
the slot's `ui/theme/Color.kt`, so the store pack cannot drift from the app.

**E.8.5 The honest limit of the colour check.** `scripts/core/palette.mjs` reads **declared** colours.
It cannot see a colour inside a drawable or a gradient, a dynamic-colour scheme, a disabled state below
the threshold, or a pair a screen composes at runtime — and it cannot say whether a palette is
beautiful. It can say only that a palette is derived and legal. The judgement that the result looks
like a workshop instrument stays with the owner.

## E.9 Accessibility and shop-floor usability

**E.9.1 Every control the saw operator uses is named.** TalkBack SHALL announce every control with its
purpose: a visible label, a `contentDescription` or an `onClickLabel` from resources, in the active
locale. An icon-only control SHALL be named; an unnamed action is a control that does not exist for a
screen-reader user.

**E.9.2 Focus order follows reading order.** Focus SHALL traverse a screen in the order the eye reads
it, SHALL not trap, and SHALL land on the primary action of a screen where one exists. A dialog SHALL
take focus, and returning from it SHALL restore the control that opened it.

**E.9.3 200 % type without losing a dimension.** At a system font scale of 200 % on a 360 dp phone the
app SHALL stay usable with no critical value, caption, tab, pill or plan cell clipped or overlapped,
and the plan's last row SHALL be reachable above the navigation bar.

**E.9.4 No gesture-only action.** Every action SHALL be reachable by a tap on a named control. A swipe
MAY be an accelerator and SHALL NOT be the only route to a destructive or essential action — the
delete path is never a swipe (`The jobs list is compact, searchable and slow to destroy (brief §7.5)`).

**E.9.5 Targets.** 48 × 48 dp everywhere, ≥ 64 dp for shop-mode primaries, with ≥ 8 dp separation
between the three shop-mode actions so a thumb at arm's length cannot land on the wrong one.

**E.9.6 Shop mode is high contrast and one-handed.** Shop mode SHALL render the declared palette at its
highest-contrast surface/on-surface pairing and raise the type scale — a mode of the one theme, never a
second palette (`DEC-ux-10`) — with the primary controls inside one-handed reach of the hand holding
the phone, and the current step alone in the main area.

**E.9.7 Numerals and the step counter.** Dimensions SHALL use tabular numerals so a length does not
jitter between steps, and the progress reading SHALL be `N of M cuts` from a plural resource, at a type
size legible at arm's length, never a percentage alone and never a progress bar without its count.

## E.10 Motion and performance

**E.10.1 Motion communicates a state change.** An animation SHALL explain what changed — a destination
entered, a row resolved, a bar completed. Decorative motion on a working surface is a defect, and a
transition whose completion gates the next action is banned outright: the saw is used repeatedly, and
an animation that must finish before the next cut is a delay charged on every cut.

**E.10.2 No animation on the shop-mode step advance.** Resolving a step SHALL reflect the new status
immediately, with the next step available without waiting for a transition (`Shop / saw mode — high
contrast, one step, no delay (FR-CUT-008, ADD-007, brief §7.9)`).

**E.10.3 Measured on the test phone, recorded not asserted.** First frame after a destination change
and cold start to an interactive Home SHALL be measured on serial `R58MB3SGZVL` against `DEC-ux-07`'s
product thresholds in `Performance and reliability are promised behaviour, measured on a mid-range
phone (brief §8.8)` — cold start ≤ 2.5 s, first frame after a destination change ≤ 200 ms, zero
optimizer invocations during ten seconds of plan scrolling — and the reading SHALL be recorded in the
slot's device record beside the revision and artifact. A miss SHALL be reported as a miss, never
rounded away or omitted.

**E.10.4 No frame rate is promised.** This change SHALL NOT state a frame rate, a jank percentage or a
frame-time budget as a requirement: nothing here measured one. The requirement is the recorded reading
on the named device, and a future change that wants a frame-rate target brings its own measurement.

## E.11 The owner review record

**E.11.1 The artifact.** The review SHALL be recorded in one file under the slot,
`apps/<slot>/ui-acceptance-review.json`, **committed** beside the slot's other records — unlike
`release-approval.json`, which is machine-local and gitignored — so a later reader can see what the
owner was shown and what he said. It carries:

| Field | Content |
| --- | --- |
| `buildDigest` | the digest of the slot's build inputs `scripts/lib/release-approval.mjs` computes — the revision that was reviewed, imported rather than re-derived |
| `artifact` | `{ path, sha256 }` of the debug APK installed for the run |
| `device` | `{ serial, model }` — `R58MB3SGZVL`, `SM-A405FM` for this change |
| `captures` | one entry per image: `screen`, `widthClass`, `theme`, `variant`, `path` under `captures/ui-gate/` |
| `verdict` | exactly `WAITING_FOR_OWNER_REVIEW`, `APPROVED` or `REJECTED` |
| `ownerWords` | the owner's decision, verbatim, required for `APPROVED` and `REJECTED` |
| `recordedAt` | when the verdict was written |

**E.11.2 An approval with no words is not an approval.** `APPROVED` with an empty, absent or
paraphrased `ownerWords` SHALL be read as `WAITING_FOR_OWNER_REVIEW`, exactly as a release approval with
no note is not a decision (`.cursor/rules/release-gate.mdc`). "Looks good", typed by an agent after
reading a screenshot, is not the owner's decision; the record's author is part of the decision.

**E.11.3 A source change lapses the review.** Editing a build input changes the revision, so the
reviewed revision no longer exists: the review lapses by itself, exactly as the release approval does,
because the digest no longer matches. Restoring the reviewed bytes restores the review. Re-recording is
the owner's act; an agent MAY NOT re-record, refresh or overwrite a verdict to unblock itself.

**E.11.4 The record is the evidence, and it is honest.** `apps/<slot>/captures/` is not committed, so
the record is what survives: it names what was photographed, on which revision and device, and what the
owner said about it. A record is evidence a later reader can contradict, which is the only kind of
evidence this factory accepts.

## E.12 What this gate cannot prove

- **It cannot prove beauty, taste or that a shop will keep the app.** It can prove that a real build
  rendered real data in ten screens at two widths, both schemes and 200 % type, that controls are
  stateful and named, and that the owner said yes in his own words. Whether the result is good is his
  judgement, and this annex's job is to make sure something real is put in front of him.
- **This list of surfaces was itself incomplete once.** History and Report were added to the gate on
  2026-10-25 because the first version of this annex photographed eight surfaces while annex A §A.9
  declares five destinations plus a seven-step workflow; a gate that omits a shipped surface cannot
  clear it. The count in E.3 and the matrix in E.4 were corrected with them, not left behind.
- **A screenshot proves what one build rendered on one device.** It says nothing about another Android
  version, a lower-density screen, a device with a larger font scale than the one tested, or a notebook
  larger than the fixture. The device is `R58MB3SGZVL`, a mid-range phone, and the evidence speaks for
  that class.
- **An interaction check proves one path was walked.** A capture with a resolved step in it does not
  prove the status persisted; that is the device record's observation of what appeared after what was
  tapped, and it is still one run.
- **It does not replace the domain gates.** Passing this gate leaves every question of arithmetic,
  ledger, backup and entitlement exactly where annex A left it. A beautiful screen over a wrong balance
  fails the app, and this gate will have passed it.
- **It cannot prove the record is honest.** Nothing in `scripts/` reads
  `apps/<slot>/ui-acceptance-review.json`; there is no factory sensor behind this annex yet, so a
  fabricated record passes it exactly as a fabricated device record does. What makes the record worth
  something is that the owner's words, the captures and the digest are written down side by side, and a
  later reader can contradict them. A check over that file is a follow-up, not a claim of this annex.
- **Nothing here has been run.** This annex is a contract authored against a specification bundle. No
  capture set exists, no review record exists, and no owner verdict has been given; every claim about
  the interface remains `NOT RUN` until an implementation produces one and he answers it.
