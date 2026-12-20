# Annex B — Screen-by-screen UX contract

**Status:** authored 2026-10-25 against the second audit. It owns **presentation** only: every behaviour a
screen displays is owned by the capability spec that screen cites, and this annex SHALL NOT add a
validation rule, a ledger write, an optimizer decision or a status outside annex A §A.5 (annex A §A.16).

Where this annex and a capability spec disagree about **behaviour**, the capability spec wins and this
annex is the defective document; where they disagree about **layout, order, target size or wording
intent**, this annex wins and the implementation follows it. A screen is not a place to detect an error
(annex A §A.16), so a layout instruction here can never justify a second validator, a second balance rule
or a retry policy grown inside a composable.

**Numbering.** The work assignment labelled the screen series `B.3–B.12`, but its own screen list names
twelve screens and one section is owed to each; twelve sections do not fit ten numbers. The screen series
therefore runs **B.3–B.14**, and the three cross-cutting sections follow at **B.15 Blocked, empty and
failure surfaces**, **B.16 Localisation and text layout** and **B.17 What this annex does not decide** —
the assignment's `B.13`/`B.14`/`B.15` shifted by two, with no change of topic or of screen order. The
History destination is additionally owed a contract by annex A §A.9 and was absent from the assignment's
list; it is carried as **B.10.2** rather than as a fifteenth screen, so the twelve assigned sections keep
their order.

---

## B.1 Reading a screen row

Every screen from B.3 to B.14, and B.10.2, uses the **same twelve fields, in the same order**. A section
missing a field is an incomplete contract, and an implementation completed against an incomplete row is
unverified rather than approved.

| Field | What it fixes | What it SHALL NOT do |
|---|---|---|
| **Purpose** | one sentence: what the screen is for and what the operator leaves with | describe a capability the cited spec does not carry |
| **Entry points** | every way the screen is reached, named from annex A §A.9's map | add a destination to primary navigation |
| **Primary action** | exactly one control that carries the screen's job | style two controls as primary |
| **Secondary actions** | everything else the screen offers, each named | hide a required action behind a gesture |
| **Layout at compact** | the order of content below 840 dp, top to bottom | assume a phone width in dp, or a fixed extent that clips text |
| **Layout at expanded** | the same content at ≥ 840 dp, where a list becomes two-pane and where it does not | split a form into two panes to fill the width |
| **Required states** | which of empty / loading / error / stale / success this screen owes, and what each says | invent a state the owning spec's matrix does not carry |
| **Required controls and targets** | every interactive element with its minimum target | name a target below 48 dp, or 64 dp outside shop mode |
| **Microcopy constraints** | what the words on this screen may and may not claim | restate a domain rule in prose the spec would have to keep in sync |
| **Forbidden** | the specific failures this screen must not ship | ban a control the owning spec requires |
| **Owning requirement titles** | the exact `### Requirement:` titles whose behaviour this screen presents | rename, retitle or renumber a title |
| **Annex E evidence** | the runtime evidence the owner review needs for this screen | claim that any of it exists |

Annex E §E.3 groups these screens into **ten review units** — the list with its detail, and the plan
settings with the result, are judged together, and History and Report are review units of their own — so a
unit's evidence set covers every screen named in its row, and a screen inside a unit is not separately
scheduled.

**Widths.** *Compact* is every window below 840 dp, including a 360 dp phone and a 700 dp tablet, and it
is one pane with bottom navigation. *Expanded* is ≥ 840 dp, where annex A §A.1 and
`Exactly five primary destinations, hosted by Navigation 3` move navigation to a rail and the content may
become two-pane. The window size class SHALL be read from the window, never from a hardcoded boolean or a
`BuildConfig` flag, and no third navigation surface SHALL appear between the two.

**Target sizes.** Every interactive element SHALL be at least **48 × 48 dp** with an accessible name,
and the three shop-mode actions on the cut ticket SHALL be at least **64 dp**
(`Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status`). A smaller visual
shape is permitted only when its touch target, including padding, still meets the minimum. Targets are
stated per screen below; a row that names no size inherits 48 dp.

**States.** This annex decides *where* a state is drawn — screen-level, banner, inline or sheet — and
B.15 owns that placement rule. The *content* of each state is `Every screen ships empty, loading, error,
stale and success states`, and the detection of each failure belongs to the capability that owns it.

**Annex E evidence.** `annex/E-modern-ui-acceptance-gate.md` holds the modern-UI acceptance contract
(annex D §D25) and is **binding and release-blocking**; this annex does not restate it. Every screen row
below names the readings that file records for that screen, in the six kinds §E.4.2 lists: compact **and**
expanded layouts, light **and** dark schemes, large text (200 % at 360 dp), accessibility semantics
(§E.9), system-UI integration — edge-to-edge insets and predictive back (§E.7) — and shop-floor usability
at the saw (§E.9). Captures follow §E.4.4's `<timestamp>Z-<buildDigest[0..11]>-<screen>-<width>-<scheme>`
convention on serial `R58MB3SGZVL` (§E.4.5), and the committed artefact is the review record of §E.11, not
an image. A screen whose evidence is absent is `UNVERIFIED`, and a compiling shell, a design board or a set
of clickable controls SHALL NOT be recorded as a pass (§E.4.6, §E.12).

---

## B.2 Navigation

**Exactly five primary destinations, in this order: Home, Jobs, Inventory, History, Settings** — no sixth
destination, no workflow stage, no `Help` or `Pro` sibling, at any width
(`Exactly five primary destinations, hosted by Navigation 3`; annex A §A.9). Each carries a persistent
label and an icon from the slot's one vendored set; at ≥ 840 dp the five move to a rail.

**The job workflow is contextual and SHALL NOT appear in primary navigation.** It is a nested back stack
inside the Jobs destination, walked in this order:

`Details → Parts → Stock & Settings → Plan → Cut ticket → Reconcile → Report`

Its progress is drawn as a section strip whose current stage is marked by **shape and label**, and whose
inactive stages collapse to their glyph when the longest locale's labels do not fit
(`The job workflow is contextual and Back never destroys work`; `DEC-ux-04`). The workflow is not a
destination family and SHALL NOT be represented as a bottom-bar tab per stage (`DEC-ux-03`).

**Navigation 3 hosts its own back stack.** The host SHALL be `NavDisplay` with
`rememberNavBackStack(…)` and one `NavEntry` per destination — never a `mutableStateListOf` plus
`listSaver` list — predictive back SHALL be opted in through
`android:enableOnBackInvokedCallback="true"` and handled by the host, never intercepted in
`MainActivity` (`Exactly five primary destinations, hosted by Navigation 3`).

**Back never destroys an edit.** At every workflow stage Back is safe: it keeps the draft, the committed
row, the chosen stock pool, the kerf and trims, the parts and assumptions, the execution and its step
statuses; from a running optimization it cancels the run, writes no revision and says so on return; from
the review it writes nothing (`The job workflow is contextual and Back never destroys work`). A
confirmation dialog SHALL NOT stand in front of Back at a state-preserving stage (`DEC-ux-05`), and Back
out of shop mode is the ticket's safe exit, not a discard (`DEC-cut-ticket-12`).

**Two-pane is for lists, not for forms.** At ≥ 840 dp the content pane SHALL be a list-plus-detail split
where the screen's content genuinely is a list — the jobs list, the parts rows, plan bars, inventory
rows, reconciliation rows, history entries, and Settings groups. A screen whose content is a form or a
single object (Job detail, the reconciliation confirmation block, the cut ticket's current step) SHALL
stay one column at a bounded measure with the rail beside it, and SHALL NOT be split into two panes whose
right half is invented to fill the width.

**State across destinations.** Every destination SHALL keep its scroll position and its filters while the
app lives, and each destination SHALL be reachable from every other in one action
(`Exactly five primary destinations, hosted by Navigation 3`).

**Annex E evidence.** A capture of the five destinations at 360 dp and at a tablet width in both schemes;
a recording of predictive back out of Parts, Plan, the ticket and the review; a semantics reading naming
all five destinations and their selected state; and a `ru-RU` capture proving the section strip
collapses to glyphs without clipping.

---

## B.3 Home

**Purpose.** Show the shop's present state and the one action that starts work, with nothing invented
(`Home is a status board with no invented numbers`).

**Entry points.** App launch; the Home destination; Back from Jobs; the safe exit from shop mode, which
lands here with `Resume cutting` present.

**Primary action.** `Create job`.

**Secondary actions.** `View sample job` (empty notebook only); `Receive stock`; `Scan label`;
`Resume cutting` — present **only** while a non-terminal `CutExecution` exists, derived on read
(`DEC-ux-06`); the global search entry the home bar carries — the workbook's one search, over job
`title`, `reference`, `customerRef` and the status label (`Search and filtering across the workbook`);
settings access.

**Layout at compact.** Top app bar carrying the mark and product name, the search entry and settings; then
a **compact state row** of active jobs, stock alerts/shortages and remnant count, in that order, each
figure rendered **only when real data stands behind it** and the whole row absent when none does; then
`Create job`; then the secondary actions; then recent jobs as compact rows with title, status, reference,
material summary and last activity; then, only when genuinely relevant, one movement or backup prompt
card. An empty notebook shows the empty state and the sample offer in place of the state row, the
recent-jobs list and the prompt card.

**Layout at expanded.** Navigation moves to the rail. The content pane keeps the same vertical order but
the recent-jobs list becomes a two-pane list-plus-detail split, with the selected job's detail on the
right; the state row, `Create job` and the secondary actions stay in the left pane above the list. The
backup prompt card sits inside the content pane, never over the detail pane.

**Required states.** Empty — no jobs yet, the sample offered, and no count or chart; loading — the first
ledger read, named as such; error — the ledger is unreadable, with retry; success — a completion or an
export confirmed in one line that does not cover the state row. Home owes **no stale state**
(`Every screen ships empty, loading, error, stale and success states`, Home row).

**Required controls and targets.** `Create job` ≥ 48 dp and full width of the content measure; each of
`Receive stock`, `Scan label`, `Resume cutting` and `View sample job` ≥ 48 dp with ≥ 8 dp between them;
the search entry and settings ≥ 48 dp; each recent-job row ≥ 48 dp with its whole surface clickable; each
state-row figure ≥ 48 dp if it opens a filtered list and read-only otherwise.

**Microcopy constraints.** The local-data sentence is the one shared string
`settings_local_data_warning`, never reworded here (`The notebook is local, and the app says so
everywhere it matters`). The sample is marked demo wherever it appears — a persistent `Sample` banner and
every value labelled a sample value — and copying it happens **only** on an explicit
`Copy sample to my jobs` action, which creates a new `DRAFT` job with new ids; ignoring it writes nothing
(`DEC-ux-02`). No string on this screen may say the job or the shop is "all set" while an unplaced part, a
stale plan or an unresolved step exists (`Microcopy states only what is true`). Counts are counts, never
a percentage alone.

**Forbidden.** A KPI grid, a chart, a hero block, or a zero rendered as a metric; a seeded sample row in
the real job list, inventory or History; a copy of the sample without a user action; an onboarding
carousel, registration, sign-in or permission dialog at launch
(`First launch opens on a useful shop, not a wizard`); `Resume cutting` derived from a stored flag; an
upsell sheet, price chip or interstitial anywhere on the first-run path
(`Payment is asked for after the first useful result`); a backup prompt on every launch
(`Backup health and the local-data warning`).

**Owning requirement titles.**

- `workshop-experience` — First launch opens on a useful shop, not a wizard
- `workshop-experience` — Home is a status board with no invented numbers
- `workshop-experience` — Every screen ships empty, loading, error, stale and success states
- `workshop-experience` — The notebook is local, and the app says so everywhere it matters
- `workshop-experience` — Microcopy states only what is true
- `job-workbook` — Search and filtering across the workbook
- `cut-ticket-execution` — Interruption, process death and restart lose nothing but a half-typed field
- `reports-and-backup` — Backup health and the local-data warning
- `pro-unlock` — Payment is asked for after the first useful result

**Annex E evidence.** Compact and expanded captures of the empty notebook and of a populated Home, light
and dark; a `ru-RU` capture of the state row and the sample banner; a 200 % capture at 360 dp showing the
state row absent rather than overlapping; a semantics reading naming `Create job`, `Receive stock`,
`Scan label`, `Resume cutting` and the settings control; a stateful flow that opens the sample, leaves
without copying, and shows nothing written; a flow that completes a job and shows `Resume cutting` gone
and a single backup card appear once.

---

## B.4 Jobs list

**Purpose.** Find an existing job and open it, or start a new one, from a compact list that is searchable
and slow to destroy (`The jobs list is compact, searchable and slow to destroy`).

**Entry points.** The Jobs destination; Home's recent-jobs header; a global search result; Back from Job
detail.

**Primary action.** Open a job row.

**Secondary actions.** `Create job`; status filter; recent filter; search; duplicate; archive; delete
(secondary, from an overflow or an explicit selection).

**Layout at compact.** The top app bar carries the title, `Create job` and the search entry; below it a
wrapping filter row of chips for status and recent; then compaction-first rows — title and reference,
material group count, status as a localised label plus a shape, last updated, and any outstanding parts
or shortage. No oversized cards. The list's last row SHALL clear the navigation bar and the system
gesture inset.

**Layout at expanded.** Two-pane: the filtered list in the left pane at a readable width, the selected
job's detail in the right pane, so opening a row is a selection and not a new destination. The right pane
opens on the job's Details stage with the section strip visible; with nothing selected it shows the same
copy as the empty state, and it SHALL NOT show a placeholder chart, a fake job or a "select something"
illustration that looks like data.

**Required states.** Empty — no jobs at all, explaining `Create job` and MAY offering the sample;
loading — the list read, named; no results — a state distinct from empty that **names the query** and
offers to clear the filter, and never says the notebook is empty; error — filter or query failure with
retry. No stale state and no success state are owed here
(`Every screen ships empty, loading, error, stale and success states`, Jobs row).

**Required controls and targets.** Each job row ≥ 48 dp, whole surface clickable; each filter chip ≥ 48 dp
touch target; search field ≥ 48 dp tall; `Create job` ≥ 48 dp; duplicate, archive and delete ≥ 48 dp each
inside the row's overflow, whose own trigger is ≥ 48 dp.

**Microcopy constraints.** The two empty states are different sentences: *no jobs at all* explains
`Create job`; *no results* names the query and offers to clear it
(`Search and filtering across the workbook`). Status is label plus shape, never colour alone. A delete
confirmation names the records it destroys — parts, revisions, draft and unreconciled executions — and
offers archive as the stated alternative (`Archive preserves reading; delete is destructive and named`).
The free-tier refusal names the count from the entitlement policy's configuration, parameterised, never a
hardcoded `3`, and offers archive and the Pro unlock without hiding a row
(`The free limit blocks a new job, never existing data`).

**Forbidden.** A swipe gesture that deletes; delete as a primary or inline row control; a fabricated count
in either empty state; merging two rows with one label; showing an archived job outside the explicit
archived filter; a full-screen interstitial on the way to a row.

**Owning requirement titles.**

- `workshop-experience` — The jobs list is compact, searchable and slow to destroy
- `workshop-experience` — Every screen ships empty, loading, error, stale and success states
- `job-workbook` — Search and filtering across the workbook
- `job-workbook` — Archive preserves reading; delete is destructive and named
- `job-workbook` — The free limit blocks a new job, never existing data
- `job-workbook` — Rename and duplicate without copying history

**Annex E evidence.** Compact and expanded captures of the list with a selection in the right pane; a
capture of both empty states side by side, proving the query is named; a 200 % capture at 360 dp showing a
long title wrapping and the status shape surviving without clipping; a semantics reading naming each row
and its status; a flow that archives a job and shows it only under the archived filter; a `ru-RU` capture
of the filter row.

---

## B.5 Job detail

**Purpose.** Hold the job's identity and lifecycle state, and be the doorway into the workflow
(`A job is created from a real customer job`).

**Entry points.** A Jobs row; a Home recent row; immediately after `Create job`; a duplicated or
template-instantiated job's first screen; Back from Parts.

**Primary action.** `Next: Parts` — one forward control that moves the workflow one stage.

**Secondary actions.** `Mark ready` (only where the lifecycle allows it and the unplaced list is
non-empty, with the acknowledgement it records); `Start cutting` or `Resume cutting` where the job is
`READY` and holds a `CURRENT` revision; rename; duplicate; archive; delete (secondary); export the report;
open the job's execution history.

**Layout at compact.** Top app bar with the job title and its status; the section strip beneath it; then
the job fields — `title` (required), `reference`, `customerRef` (a plain string, never a customer record),
`notes` — each with its own label and no more than one column; then the real, derived counts (parts,
instances, unplaced) shown only when they stand behind data; then the save-state line (`Saving…`,
`Saved · <time>`, `Could not save`) in a fixed position so it never moves the content; then the primary
action; destructive actions in the overflow, never inline.

**Layout at expanded.** The rail replaces the bottom bar; the section strip spans the detail pane; the
form stays **one column** at a bounded measure, with the derived counts and the primary action aligned to
the same column. This screen SHALL NOT become two-pane: its content is a single object, and a second pane
would be filler.

**Required states.** Success — the draft is written and the save state says so; error — a failed write
keeps the text and offers retry (`Auto-save with a visible draft state`); a refused lifecycle transition
states the current state, the requested state and the missing precondition
(`Guarded job lifecycle`). No empty, loading or stale state is owed on this screen.

**Required controls and targets.** Every field ≥ 48 dp tall; `Next: Parts` ≥ 48 dp; every overflow entry
≥ 48 dp; the status pill is not interactive; the section strip's current stage is not a control and its
inactive stages are ≥ 48 dp if they are tappable, which they MAY be only forward and only when the
preceding stage is valid.

**Microcopy constraints.** `customerRef` is a reference, never a customer profile, and no field may imply
a CRM (`A job is created from a real customer job`). A refused transition names the precondition in
workshop words — *a plan is needed before a ticket can start* — and never a state pair alone. `Mark
ready` states that parts are unplaced and that the acknowledgement is recorded. Archiving reads as
"keeps it readable", never as deletion.

**Forbidden.** A second primary control; delete as an inline button; a schema field the entity table does
not name; a customer entity created implicitly; a "discard changes?" dialog on Back (`DEC-ux-05`); any
control that writes a status the lifecycle table does not allow.

**Owning requirement titles.**

- `job-workbook` — A job is created from a real customer job
- `job-workbook` — Auto-save with a visible draft state
- `job-workbook` — Guarded job lifecycle
- `job-workbook` — Rename and duplicate without copying history
- `job-workbook` — Archive preserves reading; delete is destructive and named
- `workshop-experience` — The job workflow is contextual and Back never destroys work
- `workshop-experience` — Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status

**Annex E evidence.** Compact and expanded captures in both schemes; a 200 % capture at 360 dp with a
200-character title proving the app bar and the strip do not clip; a semantics reading of every field and
of the section strip's current stage; a flow that types a field, presses Back and reopens to the stored
value; a `ru-RU` capture proving the strip's inactive stages collapse to glyphs.

---

## B.6 Parts editor

**Purpose.** Capture the part list with exact lengths, quantities and material references, so the plan has
something true to place (`Parts entry keeps rows readable, and the keyboard accepts fractions`).

**Entry points.** `Next: Parts` from Job detail; the section strip; Back from Stock & Settings; a
duplicated job's parts; the paste and CSV import entries on this screen.

**Primary action.** `Next: Stock & Settings`.

**Secondary actions.** `Add part`; duplicate row; reorder; delete row (guarded); `Paste list`; `Import
CSV`; expand a row for its secondary fields; open the material-specification surface (B.7).

**Layout at compact.** A validation summary above the list, shown only when it has something to say and
counting the failing rows; then one row per part aligning **label, length, quantity** in that order, with
length and quantity taking width first and a long label wrapping rather than shrinking the numeric fields;
secondary fields — material spec, priority, note — behind an explicit row expansion rather than a tenth
column; then `Add part`, `Paste list` and `Import CSV` as explicit controls; `Next: Stock & Settings` at
the end of the content, clear of the IME and the navigation bar. The IME SHALL NOT cover the row being
edited: the field scrolls above it, and the list keeps its scroll position on focus change.

**Layout at expanded.** Two-pane: the row list in the left pane, and the **selected row's** secondary
fields in a supporting right pane instead of inline expansion, so the same row contract is met without
stretching ten columns across the width. The numeric fields keep their order and their minimum width; the
supporting pane SHALL NOT become the only place a length is readable.

**Required states.** Empty — no rows, with `Add part`, `Paste list` and `Import CSV` offered; stale — the
list changed under a plan, saying which plan must be recalculated; error — row errors and the summary,
each naming its field; success — the save state line. No loading state is owed.

**Required controls and targets.** Every length, quantity and label field ≥ 48 dp tall; `Add part`,
`Paste list`, `Import CSV`, `Next: Stock & Settings` and each row's overflow and expand control ≥ 48 dp;
the active-unit indicator ≥ 48 dp where it is tappable, and read-only where it is not; the paste and CSV
previews' row and confirm controls ≥ 48 dp.

**Microcopy constraints.** The length field SHALL accept fractions from the keyboard it opens: a
text-capable input with suggestions and autocorrect off, or an equivalent able to produce `/`, space, `.`,
`'` and `"`; a `KeyboardType.Number`-only field that makes `37 3/8` untypable is a defect
(`Parts entry keeps rows readable, and the keyboard accepts fractions`). The **active unit stays visible**
on the field, the parsed value appears beside the raw text, and the raw text survives a rejection
(`Length parsing preserves the user's text until accepted`). A rejection names the field and shows the
accepted forms with examples. A value not representable at the display precision carries the
`not exact at 1/16"` marker rather than being rounded. Two rows sharing a label raise a **warning** that
lists both, and no row is merged, renamed or dropped (`Part validation, limits and the duplicate-label
warning`). A limit refusal names the limit and the observed count. Paste and CSV each state that nothing
is committed until the operator confirms, and that committing appends one undoable step — never a
replacement of the list.

**Forbidden.** A number-only keyboard; clamping, rounding or auto-correcting an entered value; losing the
typed text on focus change, on Back or on rejection; dropping a valid row because a sibling is invalid;
auto-merging duplicate labels; a partial paste or CSV commit; a CSV sheet that offers to restore or
replace the notebook; a fixed-width column or `maxLines = 1` that clips a label at 200 % type.

**Owning requirement titles.**

- `workshop-experience` — Parts entry keeps rows readable, and the keyboard accepts fractions
- `workshop-experience` — Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status
- `cut-planning` — Length parsing preserves the user's text until accepted
- `cut-planning` — One exact integer measurement profile, with limits that refuse
- `job-workbook` — Part model, stable identity and order
- `job-workbook` — Part validation, limits and the duplicate-label warning
- `job-workbook` — Paste list — documented format, preview, all-or-nothing
- `job-workbook` — CSV import — mapping, preview, explicit confirmation
- `job-workbook` — Workbook strings, units and money are the factory's

**Annex E evidence.** A compact capture and a recording of `37 3/8` typed on the phone's own keyboard with
the unit visible and the parsed value beside the text; a capture of a rejected value keeping its raw text;
a 200 % capture at 360 dp showing a 120-character label wrapping with the numeric fields intact; a capture
of the duplicate-label warning listing both rows; a flow that pastes a mixed list, previews it, commits
once and undoes it; a capture of a CSV preview with an unmapped column listed as ignored; a `ru-RU`
capture of the row and the summary.

---

## B.7 Material specs and stock options

**Purpose.** Define the compatibility identity a part resolves to and the purchasable offers that are
**not** stock, without inventing a sixth destination (`Stock options are purchasable options, not stock on
hand`).

**Entry points.** The material-spec field on a part row; the `Stock to buy` group on Stock & Settings
(B.8); Back from either. This surface is a full-height sheet at compact and a supporting pane at expanded;
it SHALL NOT be added to primary navigation.

**Primary action.** `Save` when creating or editing a specification; `Choose` when the surface was opened
to bind one to a part row. One of the two is present per mode, never both.

**Secondary actions.** Duplicate a specification; archive it; show archived specifications; edit a stock
option; add a stock option; deactivate a stock option; start from a preset.

**Layout at compact.** A search field; then one block per specification — its identity fields
(`displayName`, `family`, `profileType`, `profileDescription`, `grade`, `size`, `wallThickness`, `finish`)
behind an expand for the optional ones — followed by its **active stock options**, each row carrying
length with its unit, `to buy` as a marker and not an availability, the per-unit price labelled with its
basis when recorded, the bundle quantity where set, the supplier reference, and an active switch. An
archived specification is reachable only through the archived filter and reads as archived where it is
referenced.

**Layout at expanded.** Supporting pane beside the parts list: the specification list or search results on
the left of the pane, the selected specification's fields and options on the right, with the primary
action at the pane's foot. The behaviour pane SHALL NOT cover the part row it is binding.

**Required states.** Empty — no specification yet, offering the preset as a labelled starting example;
loading — the catalogue read; error — a failed save or an unresolvable reference, naming the field and the
row that needs it; success — the save state line. No stale state is owed.

**Required controls and targets.** Every field ≥ 48 dp; every option row ≥ 48 dp; the active switch ≥ 48 dp
with an accessible name that includes the option's length; archive, duplicate and the archived filter
≥ 48 dp; `Save` and `Choose` ≥ 48 dp. There is **no delete control** to size.

**Microcopy constraints.** A preset is an editable starting example, labelled as such, never presented as
a supplier standard or a certified section table (`Spec lifecycle, presets and archive`). The identity is
the specification's id: renaming changes no reference, and two specifications with identical descriptive
fields remain distinct with no merge offered (`Material specification is a compatibility identity`).
`to buy` marks a purchasable offer, and a row here SHALL NOT show an on-hand quantity. A price is stored
per unit and shown with its basis; a missing cost reads `no cost recorded`, never zero
(`Optional provenance stays optional; location is a string`). The Pro decision for creating this
specification **standalone** is asked of the policy and named at the action; a specification created from
inside a job stays free (`DEC-bill-14`).

**Forbidden.** A delete control for a specification; a per-specification unit selector (`DEC-job-08`); a
preset presented as certified or as a supplier standard; a stock option rendered as stock on hand or as a
consumable source (`Stock options are purchasable options, not stock on hand`); a price shown as a cost of
owning; a sixth primary destination; a merge of two lookalike specifications.

**Owning requirement titles.**

- `job-workbook` — Material specification is a compatibility identity
- `job-workbook` — Spec lifecycle, presets and archive
- `job-workbook` — Stock options are purchasable options, not stock on hand
- `job-workbook` — Optional provenance stays optional; location is a string
- `job-workbook` — Workbook strings, units and money are the factory's
- `cut-planning` — Compatibility is a material specification identity
- `pro-unlock` — The free / Pro boundary is annex A §A.10, expressed as policy calls

**Annex E evidence.** Compact (sheet) and expanded (pane) captures in both schemes; a capture proving no
delete affordance exists anywhere on the surface; a capture of two lookalike specifications listed as
distinct; a 200 % capture at 360 dp of a specification block with a long description; a semantics reading
naming the option switches with their lengths; a flow that archives a specification and reopens a job that
references it, showing the archived label.

---

## B.8 Stock & Settings (plan inputs)

**Purpose.** Choose exactly which real stock and which purchase options the plan may use, and state the
kerf, trims, precision and objective the operator is committing to before calculating
(`Stock and material selection makes three groups impossible to confuse`).

**Entry points.** `Next` from Parts; the section strip; Back from Plan.

**Primary action.** `Calculate plan`.

**Secondary actions.** `Receive stock` (opens Inventory's batch form); `Scan label`; add or edit a
purchase option (B.7); edit the active kerf profile; edit both end trims; edit the display precision; edit
the objective; select or deselect a candidate; set the quantity used from a batch.

**Layout at compact.** Three groups in **fixed order**, each with a header, a divider rule and a group
label that is not colour: **Available stock** (material physically on hand), **Reusable offcuts** (tracked
remnants), **Stock to buy** (active `StockOption` entries). An empty group keeps its header and a one-line
empty statement. Available rows show material and profile, length with its unit, quantity or piece ID and,
when set, location; offcut rows show the piece's display code and location; buy rows carry the `To buy`
marker and **no** on-hand quantity. Immediately above `Calculate plan`, the assumptions block shows the
job's kerf, both end trims, precision and objective, all editable, and below it the shortfall line when
the selected pool cannot cover the parts.

**Layout at expanded.** Two-pane: the three groups and their rows in the left pane; the selected-pool
summary, the assumptions block and `Calculate plan` in a right pane that stays in view while the groups
scroll. The three group headers repeat in the right pane's summary as counts, so the split cannot make a
group disappear.

**Required states.** Empty — no stock, the buy group still shown and the three group labels still
identifiable; loading — the candidate read; error — the candidate read failed, with retry. No stale or
success state is owed on this screen; a failed `Calculate` is the plan screen's state (B.9).

**Required controls and targets.** Each candidate row ≥ 48 dp with a ≥ 48 dp selection or quantity
control and a ≥ 48 dp touch target on the row itself; `Calculate plan` ≥ 48 dp; every assumption field
≥ 48 dp; objective chips ≥ 48 dp touch target; `Receive stock` and `Scan label` ≥ 48 dp.

**Microcopy constraints.** The three group labels are resources and appear in that order everywhere the
selection is shown; a `To buy` row never reads as owned material. The shortfall is stated as required
against available, per material specification and length, and names purchase options as `to buy` without
inventing a bar (`Inventory list, filters, history and shortfall`). The kerf field starts **empty** until
the operator chooses a value; an example profile MAY be offered labelled `Example — check against your
saw`, and choosing it is an act (`DEC-ux-01`, `First launch opens on a useful shop, not a wizard`). Both
end trims default to zero and are shown as `0`, never hidden; zero kerf is legal only as a visible
assumption printed as `Kerf: 0` with its sentence (`One kerf and end-trim model for every consumer`). The
objective selector shows `MINIMIZE_WASTE` only when it is implemented and tested; until then the chip is
**absent**, never disabled-and-lying (`Objectives compare cost only when cost is comparable`).

**Forbidden.** A fourth group, a merged group, or colour as the only group distinction; a catalogue option
presented as stock, a consumption source or a candidate for execution (`D2-a`); an on-hand quantity on a
`To buy` row; a catalogue price presented as a cost of owning; a non-zero kerf pre-filled, a hidden default
kerf, or a `Calculate` that runs with no kerf chosen; a plan that silently substitutes one source for
another; a shortfall stated as a bare count; a disabled objective chip that still occupies the row.

**Owning requirement titles.**

- `workshop-experience` — Stock and material selection makes three groups impossible to confuse
- `workshop-experience` — The job workflow is contextual and Back never destroys work
- `cut-planning` — One kerf and end-trim model for every consumer
- `cut-planning` — Objectives compare cost only when cost is comparable
- `stock-ledger` — Inventory list, filters, history and shortfall
- `stock-ledger` — Inventory model — batches, pieces and purchasable stock
- `job-workbook` — Stock options are purchasable options, not stock on hand
- `workshop-experience` — Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status

**Annex E evidence.** Compact and expanded captures of the three groups with one group empty and its
header present; a greyscale capture proving the groups remain distinguishable without colour; a 200 %
capture at 360 dp of the assumptions block with the `Kerf: 0` sentence; a semantics reading naming each
group header and each candidate; a flow that selects a batch, calculates, and returns to find the pool
intact; a `ru-RU` capture of the group labels and the assumptions block.

---

## B.9 Plan result

**Purpose.** Present one persisted `PlanRevision` the operator is about to cut — status, counts,
assumptions, unplaced parts and every bar — without recalculating anything
(`The plan screen presents the computed plan and never recomputes it`).

**Entry points.** A completed calculation; the current revision opened from Job detail; a past revision
opened from History or the job's execution history (read-only, labelled stale or superseded); the Report
stage's read-back.

**Primary action.** `Start cutting`.

**Secondary actions.** `Recalculate`; expand or collapse a bar; `Receive stock` when a purchase bar is
present; open the report/print (B.13); resolve an unplaced part by adding stock, buying stock or changing
the objective; cancel a running optimization.

**Layout at compact, in this order.** The **status line** carrying the localised solver label verbatim and
its shape; the counts row of requested / placed / unplaced; **new stock to buy** (count, length, cost only
when comparable); **existing stock used**; **kerf total** and **end-trim total** on separate lines; the
**predicted reusable offcuts** marked `Awaiting confirmation` and the **scrap estimate** on separate lines;
the **assumptions** — kerf, both trims, precision, objective, engine version; then the **unplaced list** —
every unplaced part by label, quantity and its one reason, never a bare count; only then the **per-bar
sections**, the first expanded and the rest collapsed, each showing stock identity and total length, the
ordered segments with part labels and exact lengths, the cut loss, the end trim, the remainder with the
disposition it holds, the admitting compatibility rule and any warnings; then `Start cutting`. A purchase
bar appears in its own bar section marked `To buy`, with no segments.

**Layout at expanded.** Two-pane: the summary, the assumptions and the bar list in the left pane; the
selected bar's expanded detail in the right pane, with the unplaced list pinned above the bar list so it
cannot be scrolled past. `Start cutting` sits at the foot of the left pane, beside the summary it acts on.

**Required states.** Empty — not planned yet, naming `Calculate plan`; loading — optimizing, naming what is
computing, with progress and `Cancel`; stale — the revision reads stale, names what changed, offers
recalculation and **refuses** `Start cutting`; error — cancelled, failed, or infeasible, each labelled as
itself and none presented as a result; success — the revision saved and current
(`Every screen ships empty, loading, error, stale and success states`, Plan row).

**Required controls and targets.** `Start cutting` ≥ 48 dp; `Recalculate`, `Receive stock` and `Cancel`
≥ 48 dp; each bar header ≥ 48 dp with a shape-based expand indicator; each unplaced row's remedy ≥ 48 dp.

**Microcopy constraints.** The status is exactly `Feasible plan`, `Best plan found` or
`Proven optimal for these inputs`, verbatim from the enum, and the string "optimal" (localised) appears
**only** on `PROVEN_OPTIMAL` (`Deterministic solver strategy and honest status labels`; annex A §A.7).
When `costComparability` is not comparable the result reads `material-use plan` and the screen says the
cost comparison was unavailable. Counts are stated as counts — *3 parts could not be placed with the
selected stock* — with their remedy (`Microcopy states only what is true`). A remainder reads
`Awaiting confirmation`, never "available"; kerf, trim, reusable remnants, scrap and unplaced parts are
five separate readings and SHALL NOT be summed into one "waste" figure (`Totals are integer and derived
from the validated bars`). A bar whose source has a cost basis is labelled with that basis; a missing cost
reads `no cost recorded`.

**Forbidden.** The word "optimal" on any status other than `PROVEN_OPTIMAL`, in either locale or in the
report; recalculating on recomposition, scroll, configuration change or return to the screen
(`Performance and reliability are promised behaviour, measured on a mid-range phone`); a bare unplaced
count, or unplaced parts drawn below the bar sections; a single "waste" total; a purchase bar that looks
like stock or carries segments (`D2-a`); `Start cutting` enabled while **any** purchase bar exists — the
block names the purchase bars and offers `Receive stock`, whose receipt updates the ledger and the version,
after which the operator recalculates (`D2-a`); presenting a cancelled or failed run as a result; a second
optimizer or a second balance calculation in the view.

**Owning requirement titles.**

- `workshop-experience` — The plan screen presents the computed plan and never recomputes it
- `workshop-experience` — Every screen ships empty, loading, error, stale and success states
- `workshop-experience` — Microcopy states only what is true
- `workshop-experience` — Performance and reliability are promised behaviour, measured on a mid-range phone
- `cut-planning` — Deterministic solver strategy and honest status labels
- `cut-planning` — Every unplaced part carries one closed-set reason
- `cut-planning` — A plan revision is versioned and can go stale
- `cut-planning` — Totals are integer and derived from the validated bars
- `cut-planning` — Objectives compare cost only when cost is comparable
- `cut-ticket-execution` — Execution starts only from a saved, current plan revision

**Annex E evidence.** A compact capture of a `BEST_FOUND` plan in which the word "optimal" appears nowhere,
and one of a `PROVEN_OPTIMAL` plan where it does; a capture showing unplaced parts above the first bar; a
200 % capture at 360 dp of the six summary readings and an expanded bar with kerf, trims and remainder; a
capture of a purchase bar marked `To buy` with `Start cutting` blocked and `Receive stock` offered; a
recording of ten seconds of scrolling with no optimizer invocation; a `ru-RU` capture of the status line
and the summary labels; a greyscale capture proving the status is distinguishable by shape and label.

---

## B.10 Inventory

**Purpose.** Present real material — batches and individually tracked pieces — as a searchable list with a
read-only history, never a warehouse dashboard (`Inventory presents the ledger as a searchable list`).

**Entry points.** The Inventory destination; `Receive stock` and `Scan label` from Home; a resolved piece
from a scan; the shortfall link from Stock & Settings or the plan.

**Primary action.** `Receive stock`.

**Secondary actions.** `Scan label`; search; filter by material specification, length range, status and
location; open a batch or piece; `Stocktake`; and, on a piece's detail, the ledger actions — move,
measure, reserve, scrap, consume, correct — each asking the entitlement policy before it starts.

**Layout at compact.** The top app bar carries the title, `Receive stock` and `Scan label` **visible
without scrolling**; then a search field and a wrapping filter row; then the list, in which **batches and
pieces are visually distinct shapes**: a batch row uses the stacked-bar glyph and shows a counted
`quantityOnHand` with no per-piece code; a piece row uses the single-bar glyph and shows its display code
(8 uppercase hex characters), its location and its status pill. Consumed, scrapped and archived rows are
reachable only through the status filter. When a job's requirement is unmet, a shortfall block states
required against available per material specification and length and lists purchase options as `to buy`.
A batch's or a piece's movement history opens as a read-only list; the global activity list is B.10.2.

**Layout at expanded.** Two-pane: the filtered list in the left pane; the selected batch or piece with its
read-only movement history in the right pane. The stocktake sheet opens there too. `Receive stock` and
`Scan label` stay in the left pane's app bar so the primary action does not move with the selection.

**Required states.** Empty — nothing received yet, naming `Receive stock` and `Scan label` with the three
group labels still identifiable; loading — the list read; error — the list read failed, with retry; stale
— a ledger-integrity mismatch reported for the affected stock, blocking its mutation and offering a
reason-bearing correction, never a self-repair; success — a receipt, a measure correction or a stocktake
confirmation, stated once (`Every screen ships empty, loading, error, stale and success states`,
Inventory row).

**Required controls and targets.** Every row ≥ 48 dp, whole surface clickable; `Receive stock` and
`Scan label` ≥ 48 dp and named for screen readers; each filter control ≥ 48 dp touch target; the status
filter's entries ≥ 48 dp; piece-detail actions ≥ 48 dp.

**Microcopy constraints.** Batch and piece rows are told apart by glyph, by the presence of a count or a
code, and by their labels — never by colour alone. The two receive flows are two forms and two sentences:
`Receive stock` opens a **batch** form for a quantity of identical bars (specification, length, quantity,
location, optional cost, supplier, lot) while a single offcut uses its own single-item form
(`Inventory presents the ledger as a searchable list`). An unknown scan reads *this code is not in this
notebook* with no accusation, and offers manual ID lookup and `Receive stock`
(`QR identity and scanning`). A missing cost reads `no cost recorded`, never zero. The camera is requested
only from `Scan label`, and a denial says manual ID lookup still works (`annex A §A.12`).

**Forbidden.** A warehouse dashboard, a grid of tiles or a chart; a mathematical remainder listed as
inventory; an edit or delete control on a movement; a direct quantity field that writes a balance without
its movement; one ambiguous form serving both a batch receipt and a single piece; a camera request from
launch, Home or this screen's arrival; consumed, scrapped or archived rows in the default view; a status
carried by colour alone; **a second scan entry point or a second decoder path** — `Scan label`, the
Scan → act shortcut and the reconciliation scan SHALL be one screen over one bundled decoder, so label
lookup, stock actions and reconciliation cannot ship different behaviour (`D38`; annex A §A.12–§A.13); an
online-dependent scan variant or a model downloaded after install.

**The three candidate groups on this screen.** Inventory's selection sheets — reserving a piece, consuming
a batch, choosing a source — reuse the **same** three-group component and the same order as B.8 and are
forbidden from inventing a fourth group or a different order; the contract itself is
`Stock and material selection makes three groups impossible to confuse`, whose home is the Stock & Settings
stage, and this screen SHALL present it identically rather than restate it.

**Owning requirement titles.**

- `workshop-experience` — Inventory presents the ledger as a searchable list
- `workshop-experience` — Every screen ships empty, loading, error, stale and success states
- `workshop-experience` — Stock and material selection makes three groups impossible to confuse
- `stock-ledger` — Inventory list, filters, history and shortfall
- `stock-ledger` — Inventory model — batches, pieces and purchasable stock
- `stock-ledger` — Movement semantics for the closed set
- `stock-ledger` — QR identity and scanning
- `stock-ledger` — Scan → act shortcuts
- `stock-ledger` — Stocktake mode
- `pro-unlock` — The free / Pro boundary is annex A §A.10, expressed as policy calls

**Annex E evidence.** Compact and expanded captures with a batch row and a piece row side by side, proving
the shapes differ; a greyscale capture of the same pair; a capture of the empty state naming both actions
with the three group labels present; a capture of the shortfall block; a capture of an unknown scan's
explanation; a 200 % capture at 360 dp of a row with a long material name; a flow that receives 20 bars in
one confirmation and shows one batch and one movement; a `ru-RU` capture of the filters and the status
pills.

### B.10.2 History — the shop's past

**Purpose.** Read completed jobs and global stock activity as a paginated, read-only record
(`History is the shop's past, readable and read-only`; annex A §A.9 destination 4).

**Entry points.** The History destination; a job's execution history from Job detail; a batch's or piece's
history (narrowed to that object).

**Primary action.** Open the source record an entry names.

**Secondary actions.** Filter by kind; filter by date range; page forward and back.

**Layout at compact.** Newest first, paginated, one row per event naming its job or piece, its type, its
quantity or length delta with unit, its reason and its timestamp. A reconciled execution and an abandoned
one are distinguishable by **label and shape**. No edit, no delete and no inline action exists on a row.

**Layout at expanded.** Two-pane: the paged list in the left pane, the opened source record in the right.

**Required states.** Empty — no activity yet; loading — the page read; error — the page read failed, with
retry. No stale or success state is owed.

**Required controls and targets.** Each row ≥ 48 dp; each filter and paging control ≥ 48 dp.

**Microcopy constraints.** An abandoned execution states that no stock changed **only** where no physical
work exists (`D37`); where a `COMPLETED` step, a `PROBLEM` step or a recorded actual exists, the app SHALL
NOT make that claim. A shortfall close shows its reason and `n of m produced`.

**Forbidden.** An edit or delete control; a rewritten historic value; a merged or renumbered movement; the
"no stock changed" sentence on an execution with physical-work evidence.

**Owning requirement titles.**

- `workshop-experience` — History is the shop's past, readable and read-only
- `workshop-experience` — Every screen ships empty, loading, error, stale and success states
- `stock-ledger` — Inventory list, filters, history and shortfall
- `stock-ledger` — Corrections and reversals — history is never edited
- `cut-ticket-execution` — History and audit — who cut what, against which revision
- `cut-ticket-execution` — A revision that stops being current ends the execution without writing stock

**Annex E evidence.** Compact and expanded captures in both schemes; a capture showing a reconciled and an
abandoned entry distinguishable without colour; a capture of a page boundary; a semantics reading of the
paging controls; a flow that opens a batch's history and explains a balance; a `ru-RU` capture of a long
movement reason wrapping. **The gap this note recorded was closed on 2026-10-25:** History is review unit 9
of annex E §E.3, and the `history` capture token exists in annex E §E.4.4, so this destination's evidence is
scheduled in the gate rather than left to an owner reading under §E.11.

---

## B.11 Cut ticket / shop mode

**Purpose.** Perform the numbered cuts at the saw, one step at a time, and lose nothing if the hand leaves
the screen (`Shop / saw mode — high contrast, one step, no delay`).

**Entry points.** `Start cutting` from the plan (the entitlement is checked **at start only**); `Resume
cutting` from Home or the job while an execution is non-terminal; a reconciled execution opened from
History, which is read-only; the printable sequence, which starts nothing
(`The printable step sequence is the same revision, the same numbers`).

**Primary action.** `Done` — one tap, no confirmation (`DEC-cut-ticket-04`).

**Secondary actions.** `Skipped` (confirmed, naming the consequence); `Problem` (confirmed, and a non-empty
note is required); record the measured result for the current step; next and previous step; jump to a bar's
first unresolved step; switch bar; the large-type toggle; the printable sequence; the safe exit on Back.

**Layout at compact, shop mode.** A compact header naming the job and the current stock piece; the
persistent progress reading `7 of 12 cuts` from a plural resource, with a percentage permitted alongside
and never instead; **one current step** in the main area — cut number, part label, and the cut length at
the largest type, in tabular numerals with its unit visible; the measured-value field beside the planned
value; the three actions in a fixed order with **distinct shapes and labels** — `Done` primary, `Skipped`
and `Problem` separated by position, shape and their confirmation; global navigation and non-essential
chrome omitted, keeping only the step, the progress reading, the three actions and the bar switcher.

**Layout at expanded.** The step area stays **one column** at a readable measure and is not split into two
panes. At ≥ 840 dp the step index — the current bar's other steps with their statuses, and the plan's bar
list — MAY sit in a supporting pane beside it, so the statuses stay visible without scrolling; the three
actions stay together with the step area, not with the index.

**Required states.** Loading is not owed. Cannot start — no current plan, saying why and offering
`Recalculate plan`; stale — the revision stopped being current, naming the revision and the remedy, with no
further step resolvable; blocked — a recorded actual broke the bar's balance, naming the bar and the
failing term and offering `Recalculate plan` instead of `Confirm`; resume failure — the execution is listed
with the damage named and **no** resume action; error — the free-tier explanation at the action, or a
persistence failure that states the stock was not changed and offers retry; success — `Confirm and update
stock` reached only with a resolved ticket and zero unplaced parts, or the recorded-shortfall route
(`Every screen ships empty, loading, error, stale and success states`, Cut ticket row).

**Required controls and targets.** `Done`, `Skipped` and `Problem` ≥ **64 dp** with ≥ 8 dp separation,
easily hit by a thumb at arm's length; step navigation, the bar switcher and the large-type toggle ≥ 48 dp;
the measured-value field ≥ 64 dp; the exit control, if drawn, ≥ 48 dp and never a confirmation dialog.

**Microcopy constraints.** The three actions are `Done`, `Skipped`, `Problem` in every locale, and each
carries the same label wherever it appears. A skipped or replanned step is never counted as a produced
piece, and the progress reading states the count (`Step status semantics — only Completed is a produced
piece`). `Problem` names the note as required rather than disabling the control silently
(`The free tier start` and every other refusal states its reason). The exit says the ticket keeps its
state. No string congratulates the operator, claims a saving, or says "optimal".

**Forbidden.** A delaying transition animation whose completion gates the next action; a confirmation
dialog on `Done`; a confirmation dialog on Back (`DEC-cut-ticket-12`); an interstitial, a paywall or a
progress sheet over a running ticket; navigation that changes a step's status, actual value or note;
hiding resolved steps; a stored cut number, or a `n of m` reading that disagrees with the printable sheet;
two primary controls; an `Abandoned` transition offered after physical-work evidence, or the claim "no
stock changed" in that state (`D37`); a resume offered for a reconciled execution.

**Owning requirement titles.**

- `cut-ticket-execution` — Shop / saw mode — high contrast, one step, no delay
- `cut-ticket-execution` — The step model — stable identity, plan order, integer Nm
- `cut-ticket-execution` — Step status semantics — only Completed is a produced piece
- `cut-ticket-execution` — One source bar at a time, and navigation never changes a status
- `cut-ticket-execution` — Actual measurement sits beside the plan, never over it
- `cut-ticket-execution` — A job is not complete while requested parts are unresolved
- `cut-ticket-execution` — Interruption, process death and restart lose nothing but a half-typed field
- `cut-ticket-execution` — Execution starts only from a saved, current plan revision
- `cut-ticket-execution` — A revision that stops being current ends the execution without writing stock
- `cut-ticket-execution` — The printable step sequence is the same revision, the same numbers
- `workshop-experience` — Accessible at the saw — 48 dp, 200 % type, named actions, no colour-only status

**Annex E evidence.** A recording of the ticket on the test device at arm's length — six steps resolved
with `Done`, one `Skipped` after its confirmation, one `Problem` with its note — showing the count moving
and no animation gating the next tap; a measured target-size reading for the three actions and their
separation; a greyscale capture proving `Done`, `Skipped` and `Problem` differ by shape and label; a
capture with large type on and a restart proving it persists; a capture of the stale block naming the
revision and `Recalculate plan`; a capture of the exit leaving `Resume cutting` on Home; a 200 % capture at
360 dp of the current step; a `ru-RU` capture of the progress reading and the three actions.

---

## B.12 Reconciliation review

**Purpose.** Let the operator confirm the physical outcome of every source bar before exactly one
transaction writes stock, and choose a remainder disposition for each bar explicitly
(`The review mutates nothing`).

**Entry points.** The ticket's final step; a resumed execution in `AWAITING_RECONCILIATION` (including
after process death inside the review); the job's reconciliation summary, opened later to resolve a
remainder left `AWAITING_CONFIRMATION`.

**Primary action.** `Confirm and update stock`.

**Secondary actions.** Per row: choose the source disposition; choose the remainder disposition — reusable
with an entered measured length, scrap, awaiting confirmation, or none; enter a measured length; override a
proposed disposition (requires a typed reason); `Close with a recorded shortfall` (requires a typed
reason); `Recalculate plan`; Back, which writes nothing.

**Layout at compact, in this order.** A header sentence stating that no inventory has changed yet; the
**rows, exactly one per physical bar** — never one per part, and never a row for a purchase bar — each
carrying the stock identity and display code, the planned length, the bar's step summary by status, the
**source disposition preselected `Untouched`** where the bar has no `COMPLETED` and no `PROBLEM` step
(`D24`), and the **remainder with a required disposition choice** plus the measured-length field when
reusable; then the derived rest — completed versus requested per part, the unresolved steps, the unplaced
parts, and the kerf and trim totals read from the bars; then `Confirm and update stock`.

**Layout at expanded.** Two-pane: the bar rows in the left pane; the selected row's detail — its steps,
recorded actuals, and the movements the confirmation would write described as text — in the right pane,
with the counts and the confirm control pinned. The right pane **previews** those movements without
persisting any of them (`DEC-cut-ticket-10`).

**Required states.** Empty — nothing to review; stale — the inventory changed since the snapshot, naming
the changed source and offering recalculation; error — the completion failed and rolled back, saying no
inventory changed and the ticket still awaits reconciliation; **validation** — a bar with **no** remainder
choice is an error state on that row and in the summary, naming the bar and offering the four choices,
with `Confirm and update stock` unavailable until every row has an answer; success — reconciled exactly
once, after which the surface is read-only and offers no `Done`, `Skipped`, `Problem` or `Confirm`
control (`Every screen ships empty, loading, error, stale and success states`, Reconcile row).

**An absent choice is not `AWAITING_CONFIRMATION`.** The two states SHALL be visually and verbally
distinct: an absent choice is an **error** — the row carries the error shape and its label names the
missing answer, the summary counts it, and the confirm control is unavailable; an explicit
`AWAITING_CONFIRMATION` is a **recorded operator decision** — a neutral, chosen state chip reading
`Awaiting confirmation`, not counted against the confirm control, visible in the job's reconciliation
summary and answerable later (`D30`, `D36`). Neither state may be rendered as the other, and no copy may
describe the error as "pending" or the decision as "not answered yet".

**Required controls and targets.** Each row's disposition control ≥ 48 dp; each measured-length field
≥ 48 dp; the override and shortfall sheets' reason fields required and ≥ 48 dp with their confirm ≥ 48 dp;
`Confirm and update stock` ≥ 48 dp; `Recalculate plan` ≥ 48 dp.

**Microcopy constraints.** The header sentence is the review's own *no inventory has changed yet*, and it
SHALL NOT appear anywhere a write has occurred. A `Reusable` choice takes a measured length and states
that the length becomes stock only on confirmation. A remainder below `AppSettings.minReusableNm` raises
the brief §7.12 question with **neither** answer preselected, and dismissing it leaves the remainder
`AWAITING_CONFIRMATION`, never auto-scrapped and never auto-added (`Remainder disposition after a completed
job`, `D30`). An override states that the typed reason is recorded on the outcome **and** on the movement
it produces (`D32`). A failed completion states that no stock changed and offers retry.

**Forbidden.** Any write before the single confirmation; conflating the missing choice with
`AWAITING_CONFIRMATION`; preselecting a remainder disposition, or any disposition the operator did not
choose; auto-scrapping a short remainder; proposing a purchase bar as a source or giving it an outcome row
(`D2-a`); treating the execution's own reservation as a conflict (`D2-c`); a second confirm affordance; a
draft movement row persisted anywhere; the words "no stock changed" for an execution with physical-work
evidence (`D37`); resolving a source conflict by writing stock.

**Owning requirement titles.**

- `cut-ticket-execution` — The review mutates nothing
- `cut-ticket-execution` — Completion is one transaction, applied once
- `cut-ticket-execution` — A failed completion changes nothing and says so calmly
- `cut-ticket-execution` — A job is not complete while requested parts are unresolved
- `cut-ticket-execution` — Interruption, process death and restart lose nothing but a half-typed field
- `stock-ledger` — Remainder disposition after a completed job
- `stock-ledger` — Atomic, idempotent reconciliation
- `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length
- `workshop-experience` — Failure is presented calmly, and nothing is destroyed by it
- `workshop-experience` — Every screen ships empty, loading, error, stale and success states

**Annex E evidence.** A capture of the review showing one row per physical bar, with a purchase bar absent;
a capture proving an all-skipped bar is preselected `Untouched`; side-by-side captures proving the absent
choice and the explicit `Awaiting confirmation` are different shapes and different sentences; a capture of
the override sheet with its empty required reason and the confirm unavailable; a recording that scrolls the
review and abandons it with the movement count unchanged; a capture of the below-minimum prompt with
neither answer preselected; a capture of the rolled-back failure saying no inventory changed; a 200 %
capture at 360 dp of a row with four choices; a `ru-RU` capture of the choices and the error.

---

## B.13 Report and export

**Purpose.** Put a saved revision and the notebook on paper or in a file, from persisted rows only, with the
warnings where the operator cannot miss them (`An export is a read-only projection of one saved plan
revision`).

**Entry points.** The workflow's Report stage; a job's overflow; a past revision opened from History (read
only, labelled stale or superseded); Settings for the notebook backup, the CSV of the user's own records,
and the restore.

**Primary action.** `Export report`.

**Secondary actions.** `Print cut ticket` (the sequence, which starts nothing); `Share as text`; `Export
labels` (from a piece's detail or a filtered selection); `Export CSV`; `Export notebook` and `Restore
notebook` (reached from Settings and cross-referenced here); open a section of the document to read it.

**Layout at compact.** The revision identity the document will name — number, creation time, engine
version, solver label; then the **warning block rendered in full and first**, because it precedes every bar
in the document; then the document's fixed order as a read-only outline — header, generated timestamp,
units, revision identity, assumptions, requested / placed / unplaced, warnings and unplaced parts, stock,
losses and leftovers on their own lines, one section per bar, planned versus actual, closing — with the
unplaced parts named in the outline, never collapsed to a count; then the export actions. The screen is a
projection of the same `ReportModel` the file is built from and recomputes nothing.

**Layout at expanded.** Two-pane: the outline in the left pane, the selected section's read-only content in
the right, with the warning block pinned above the outline. The export actions sit at the foot of the left
pane, beside the document they act on.

**Required states.** Empty — no revision to report, naming `Calculate plan`; loading — rendering, named;
stale — the revision is stale or superseded, labelled as history with the out-of-date banner and still
exportable; error — render or export failed, and separately a destination failure that says the file was
not written and the records are unchanged, offering another location; success — the file was written and
the destination closed without error; a cancelled picker is **not** a state and shows nothing
(`Every screen ships empty, loading, error, stale and success states`, Report row;
`File naming, the system pickers, and a failed destination`).

**Required controls and targets.** Each export action ≥ 48 dp; each outline section ≥ 48 dp; the
destination-failure recovery controls ≥ 48 dp; the restore confirmation's second confirm ≥ 48 dp and never
the default focus.

**Microcopy constraints.** The non-certification note appears in the app's copy of the footer expectation
and never contradicts the document's. Leftovers stay separate: kerf loss, trim loss, reusable remnants
marked *awaiting confirmation*, scrap and unplaced parts are five readings, never one `waste` figure. The
CSV sheet states, before and after, that **CSV is not a backup**, and the reference states that an empty
cost field means unknown (`CSV export — two documented sets, integer Nm and integer cents`). A free export
carries its single footer line and nothing else is degraded
(`Free exports are usable; Pro exports are complete`). A `material-use plan` says cost comparison was
unavailable. The restore confirmation names the file's `exportedAt`, `appVersion` and counts, states that
every current record will be replaced, and offers "Export the current notebook first" inline
(`Restore validates a temporary model, then replaces in one transaction`).

**Forbidden.** A renderer, optimizer or validator call from a screen; re-deriving a kerf, a trim or a
remainder; merging planned and actual into one column (`Planned and actual are two columns, never one
number`); unplaced parts below the bar sections or collapsed to a count; calling CSV or the free PDF a
backup; promising a printer, a thermal output or a cloud destination
(`Deferred — thermal printing, merge, and cloud`); a paywall over a file the user already created; a
success message for a zero-byte or truncated write.

**Owning requirement titles.**

- `reports-and-backup` — An export is a read-only projection of one saved plan revision
- `reports-and-backup` — Cutting report — content and fixed order
- `reports-and-backup` — Warnings and unplaced parts precede every bar; nothing hides below the fold
- `reports-and-backup` — Planned and actual are two columns, never one number
- `reports-and-backup` — The printable cut ticket is the ticket's own numbering
- `reports-and-backup` — Offcut QR labels — sheet layout, fallback text, opaque payload
- `reports-and-backup` — CSV export — two documented sets, integer Nm and integer cents
- `reports-and-backup` — JSON notebook backup — manifest, contents, exclusions
- `reports-and-backup` — Restore validates a temporary model, then replaces in one transaction
- `reports-and-backup` — Backup schema versioning and the exact refusal
- `reports-and-backup` — File naming, the system pickers, and a failed destination
- `reports-and-backup` — Free exports are usable; Pro exports are complete
- `reports-and-backup` — Report page format — US Letter, monochrome, greyscale-legible
- `workshop-experience` — Every screen ships empty, loading, error, stale and success states

**Annex E evidence.** A capture of the Report stage showing the warning block above the outline and the
unplaced parts named; a greyscale print capture of the produced document showing the non-certification
footer; a capture of a destination failure naming the file and the unchanged records; a capture of the
restore confirmation with its counts and the export-first action; a capture of a zero-cost CSV preview
stating empty means unknown; a 200 % capture at 360 dp of the outline; a `ru-RU` capture of the warnings
and the units line. **The gap this note recorded was closed on 2026-10-25:** Report and export is review unit
10 of annex E §E.3, the `report` capture token exists in annex E §E.4.4, and the §E.4 matrix covers this
screen in compact and expanded, light and dark, so the evidence above is scheduled in the gate rather than
left to an owner reading under §E.11.

---

## B.14 Settings

**Purpose.** Change the app's defaults and reach the app's own guarantees, with every row doing something
observable (`Every settings preference changes something observable`).

**Entry points.** The Settings destination; the top app bar from Home; the rail; the cut ticket's
large-type toggle, which deep-links to the same persisted preference rather than owning a second one.

**Primary action.** **None.** This surface is a list of preferences; no row is styled as the screen's
primary control, and **no price appears on it** — the purchase sheet at the blocked action owns the price,
and this screen owns only the Pro state and `Restore purchase`
(`Every settings preference changes something observable`: *no price SHALL appear in a preference or in UI
text*; annex A §A.10).

**Secondary actions.** Every preference row; `Export notebook`; `Restore notebook`; `Restore purchase`;
open the privacy policy; `About` and the in-app review entry; `Delete data`.

**Layout at compact.** Grouped sections in this order: **Units and precision** — default unit, display
precision; **Cutting** — kerf profiles, both end-trim defaults, minimum reusable length; **Display and
device** — theme, large-type shop mode, language, cost display on/off; **Shop identity** — shop name and
logo, marked Pro because they reach a report header (annex A §A.10); **Data** — the local-data warning, the
last-export date beside the export action, export, restore, delete data; **Purchase** — Pro state and
`Restore purchase`, with no amount anywhere; **About** — version and licences, privacy policy, rate. Every
row is one accessible target whose whole surface is clickable, with its current value visible on the row
rather than behind a tap.

**Layout at expanded.** Two-pane: the section list in the left pane, the selected section's rows in the
right, with the local-data warning pinned above the Data section and never scrolled away from the export
row.

**Required states.** Loading — settings read; stale — `UNKNOWN_OFFLINE` stated on the row that renders the
entitlement, with the note that nothing was lost; error — the settings write failed, naming the row and
keeping the previous value visible; success — the value persisted, shown on the row. No empty state is owed
and no success state is owed beyond the row's own value (`Every screen ships empty, loading, error, stale
and success states`, Settings row).

**Required controls and targets.** Every row ≥ 48 dp with its whole surface clickable; every switch ≥ 48 dp
with an accessible name that includes its label and state; the delete confirmation's typed field and second
confirm ≥ 48 dp, with the destructive choice not the default focus; the export, restore and purchase rows
≥ 48 dp.

**Microcopy constraints.** Each preference states its **observable effect** — the default unit renames and
reparses every length field while the stored `Nm` stays byte-identical; the precision changes how every
dimension renders, with the `not exact at …` marker where needed; the kerf profile moves the plan's kerf,
its kerf total, the ticket and the PDF together; the end-trim defaults start a new plan and show `0` rather
than hiding it; the minimum reusable length fires the reconciliation prompt below it; cost display hides or
shows cost figures across plan, job summary and reports and deletes nothing; the shop name reaches a report
header without displacing a dimension; large type raises shop mode on this device independently of the
system scale and survives restart; the theme changes the scheme while the PDF stays black on white; the
language switches the locale and survives restart — and no switch may exist that nothing reads
(`Every settings preference changes something observable`). The local-data warning is the one shared string
`settings_local_data_warning` used at first run and here, and the last-export date is localised or reads
`Never` (`Backup health and the local-data warning`). `Restore purchase` names its three outcomes
separately — restored, nothing owned on this Play account, not reachable now — and never asks for an email
or a sign-in (`Restore from the current Play account, with no app account`). `Delete data` states the
counts it removes (jobs, parts, specifications, batches, pieces, movements), offers `Export a backup first`
and requires an act beyond tapping the row (`Data export and delete are guarded, and delete is never one
tap`). `UNKNOWN_OFFLINE` reads as a temporary, non-blocking state and never as a lost purchase
(`An unverifiable entitlement never touches the notebook`).

**Forbidden.** A switch nothing reads; a preference duplicated as a screen constant instead of read through
`AppSettings`; a price, an amount or a currency symbol on this surface; a cached price presented as current,
or a purchase control with no price shown in this session; a `Clear all` without a typed confirmation; a
hidden export beside the delete; a language picker whose value does not survive restart; a theme change that
alters the document's black-on-white rendering; a delete or restore path that locks data the user already
created; a destructive control that is the default focus.

**Owning requirement titles.**

- `workshop-experience` — Every settings preference changes something observable
- `workshop-experience` — Data export and delete are guarded, and delete is never one tap
- `workshop-experience` — The notebook is local, and the app says so everywhere it matters
- `workshop-experience` — The privacy policy is reachable inside the app
- `workshop-experience` — The app is born in two languages and every string is a resource
- `reports-and-backup` — Backup health and the local-data warning
- `reports-and-backup` — Restore validates a temporary model, then replaces in one transaction
- `stock-ledger` — Offcut lifecycle, required fields and minimum reusable length
- `cut-planning` — One kerf and end-trim model for every consumer
- `cut-planning` — A plan revision is versioned and can go stale
- `pro-unlock` — The price on screen is the store's localised price
- `pro-unlock` — Restore from the current Play account, with no app account
- `pro-unlock` — An unverifiable entitlement never touches the notebook

**Annex E evidence.** Compact and expanded captures in both schemes of every group; a capture of the
last-export date reading `Never` and of it reading a localised date after an export; a capture of the
`UNKNOWN_OFFLINE` row; a capture of the delete sheet with its counts and the export-first action; a
semantics reading naming each switch with its state; a flow that changes the default unit, reopens a stored
part and shows the converted value with the stored dimension unchanged; a `ru-RU` capture of the longest
rows; a 200 % capture at 360 dp proving no value label is clipped.

---

## B.15 Blocked, empty and failure surfaces

A state SHALL be drawn in exactly one place, and that place is decided here. **A blocked state SHALL always
name the action that unblocks it**, and that action SHALL be present as a control on the same surface — or,
where a tooling limit makes it impossible there, the exact path SHALL be stated in the copy. A state with
no remedy SHALL NOT exist (`Failure is presented calmly, and nothing is destroyed by it`).

### B.15.1 Placement

| Placement | Used when | Never used for |
|---|---|---|
| **Screen-level** | the screen's own content cannot be produced: a list read failure, a settings read failure, a persistence or migration error at first read | a validation error on one field, or a per-object refusal |
| **Banner** | the content is readable but the next action is not available: a stale plan, `UNKNOWN_OFFLINE`, a ledger-integrity mismatch on the affected stock, the local-data warning | a failure that has a remedy the operator must take on a control |
| **Inline** | the refusal belongs to one field, row, bar or part: length, quantity, spec mismatch, unplaced part, remainder choice, duplicate label | anything that blocks the whole screen |
| **Sheet** | a decision the operator must take, over the working screen: the paywall, a disposition override, a destructive confirmation, the restore confirmation, the shortfall close | an error the operator did not cause |
| **Inline with a summary** | several row-level refusals at once: the parts list, a paste or CSV preview | a summary that replaces the per-row message |

### B.15.2 The surfaces

| Surface | Placement | What it says | Unblocked by |
|---|---|---|---|
| No jobs yet / no rows yet | inline, in place of the list | names the next action, never a zero metric | `Create job`, `Add part`, `Receive stock` |
| No results for a query | screen-level, naming the query | the query, and that the notebook is not empty | clearing the filter |
| Loading a list, the first read, a render | inline, naming what loads | what is loading; `Cancel` where it is long | waiting, or cancel |
| Length or quantity rejected | inline at the field | the field, the accepted forms, the raw text kept | correcting it |
| Row and summary errors | inline plus a summary | which rows fail and why | correcting or excluding a row explicitly |
| Plan stale | banner over a readable plan | what changed and that recalculation is required before cutting | `Recalculate plan` |
| No current plan at ticket start | screen-level on the ticket | why it cannot start | `Recalculate plan` |
| Revision stops being current mid-ticket | banner over the ticket, blocks every step | the revision and the remedy | `Recalculate plan` |
| Unplaced parts remain | inline above the bars, and again at completion | the count stated as a count, each part and its one reason | add stock, buy, change objective, replan, or close with a recorded shortfall |
| Purchase bar in the plan | inline on the bar, blocks `Start cutting` | `To buy`, and that only real stock can be cut | `Receive stock`, then recalculate (`D2-a`) |
| No compatible stock / stock too short | inline on Stock & Settings and the plan summary | required against available, and that no bar was invented | receive stock, add a buy option, change material |
| A remainder choice is missing | inline on the reconciliation row, plus the summary | the bar, and the four choices it must choose from | choosing a disposition |
| Inventory changed since the snapshot | banner over the review, blocks the confirm | the changed source and its recorded state; nothing written | `Recalculate plan` or a ledger correction |
| Completion failed and rolled back | banner over the review | that no inventory changed and the ticket still awaits reconciliation | retry |
| Deviation invalidates the bar | inline on the step, blocks the ticket | the bar and the failing term | correcting the actual, or `Recalculate plan` |
| Camera permission denied | inline in the scan sheet | that manual ID lookup still works; no repeat prompt | granting it in system settings, or looking up by ID |
| Unknown QR code or vanished record | inline in the scan sheet | that the code is not in this notebook, with no accusation | manual ID lookup, `Receive stock` |
| Ledger integrity mismatch | banner on the affected stock | the affected stock and that it must not be mutated | a reason-bearing correction |
| Settings write failed | inline on the row | the row and that the previous value stands | retry |
| `UNKNOWN_OFFLINE` | banner, non-blocking, on Settings and Home | the store could not be reached and nothing was lost | nothing; it clears on a successful query |
| Export destination failed | sheet over the Report stage | the file was not written and the records are unchanged | retry, share instead, another destination |
| Restore refused | sheet over Settings | the first failing path or the exact version sentence, and that nothing changed | another file, or an export first |
| Billing unavailable / pending / cancelled / failed / already owned / refunded | sheet at the action that needed it | the actual purchase state, never unlocked while pending | retry, `Restore purchase`, or the free alternative |
| Free limit or a Pro workflow | sheet at the action | the limit from configuration, or the named capability | archive an existing job, or the purchase |
| Migration or persistence error | screen-level on the first read | that the change was not saved and stored data is still there | retry, export, restart |

### B.15.3 What no surface may do

No surface SHALL show a stack trace, an exception class, a database path or a raw error code; a support
identifier MAY be shown and SHALL NOT carry job, customer or stock data. No state SHALL delete, rewrite or
quarantine a record. No two surfaces SHALL report one fact in two wordings — the sheet that opened the
failure owns its copy. No state SHALL be a blank pane or a wordless spinner.

---

## B.16 Localisation and text layout

**Every user-visible string SHALL be an Android string resource** — labels, buttons, validation, warnings,
empty and error states, status and enum labels, accessibility text, dialogs, the section strip, the three
stock groups, the ticket's actions — with an `en-US` default and a shipped `ru-RU` translation; a prose
literal in Kotlin or Compose is a defect (`The app is born in two languages and every string is a resource`).

**Dimensions are a formatted value plus a unit resource, never concatenated prose.** A length, a kerf, a
trim, a remainder and a cost SHALL be inserted through the resource that carries its unit, and a count
SHALL use a plural-aware resource. `37 3/8"`, `37 3/8 in` and `37⅜″` are each produced by a formatter and a
resource, never by string addition in a composable (`Plan vocabulary is localised, never hardcoded`;
`Workbook strings, units and money are the factory's`).

**The longest locale decides the layout.** No fixed-width pill, tab, chip, button or table cell that fits
only English SHALL exist; every summary label, section strip and status pill SHALL be measured under
`en-XA` and `ru-RU` with wrapping allowed, and the four patterns that must survive are:

1. **The workflow section strip** — inactive stages collapse to their glyph when labels do not fit, with
   the current stage always carrying its label and a shape (`DEC-ux-04`, B.2).
2. **The three stock-group headers** — header, divider and label stay legible and stay in order; a label
   wraps to a second line rather than truncating.
3. **The status pills** — a label plus a shape; the pill grows around its text and never clips, and no
   status is carried by colour alone.
4. **The ticket's three actions and the reconciliation's four disposition choices** — each keeps its full
   label at ≥ 64 dp and ≥ 48 dp respectively, wrapping if the locale is longer, never shortening to an
   abbreviation the operator must decode.

**No control SHALL be sized to an English word.** A control's minimum size comes from the target table in
B.1 and its actual size from its content; a `Modifier.width(...)` or `size(...)` that fits text is the
localisation defect `The app is born in two languages and every string is a resource` fails, and
`maxLines = 1` without an overflow indication is the same defect.

**Pseudolocale before the review.** The `en-XA` / `ar-XB` run SHALL happen before the phase-1 owner review,
and neither pseudolocale SHALL be declared in `locales_config.xml` or committed as a `values-*` tree. The
language preference SHALL switch locale through the in-app picker and survive restart. Android's automatic
string translation SHALL stay **off** for `ru-RU`, because it would override a git-tracked translation
(`AGENTS.md`, store-pack contract).

**The document is exempt by design and only by design.** The report, the ticket and the label sheet are
black on white in both themes and are rendered by the owning spec's renderer; this annex fixes only that
their text is a resource in each shipped language and that a Cyrillic-capable font with tabular figures is
used (`Report page format — US Letter, monochrome, greyscale-legible`).

---

## B.17 What this annex does not decide

- **It fixes layout, order, target size and wording intent — not implementation.** Which composable, which
  navigation entry, which state holder, which animation curve and which insets helper are the
  implementation's; a reviewer SHALL NOT read this annex as a licence to bypass
  `Performance and reliability are promised behaviour, measured on a mid-range phone`, the package
  boundaries of annex A §A.13, or the rule that a screen detects nothing (annex A §A.16).
- **It cannot prove a screen renders as written.** Nothing in this document ran a build, a Compose test, a
  screenshot test or a device rotation, and the repository holds no application source for this slot. Every
  statement here is an obligation about a screen that does not yet exist; no capture, no semantics tree and
  no device record for one exists in this workspace, so every evidence field in B.3–B.14 is a **requirement
  on a future run**, never a description of one.
- **The owner's review under annex E is the decision.** `annex/E-modern-ui-acceptance-gate.md` states the
  gate and carries the review record (§E.11); the gate is `NOT RUN` for every screen, because no build
  exists to photograph. Passing this annex's requirements, a static scan or a green build SHALL NOT be
  recorded as that gate's outcome, and a compiling shell, a design board or clickable controls are
  explicitly not a pass (`D25`, §E.4.6, §E.12).
- **It does not judge beauty or calm.** Whether a screen reads as a workshop instrument rather than a
  styled Material demo is the owner's judgement at checkpoint 1.5 with the app in his hand, and the
  factory's palette and identity checks can say only that a palette is derived and legal.
- **It cannot make two writers agree.** Where a capability spec changes a behaviour, the screen described
  here may become wrong without this file being edited, which is why each screen cites the exact
  requirement titles whose behaviour it presents: a citation that no longer resolves is the signal that
  the layout needs a reader, not a licence to reconcile the two documents by preference.
