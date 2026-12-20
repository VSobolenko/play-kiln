# Linear Shop Ledger — Product Definition & Development Brief

> **Internal project codename:** Linear Shop Ledger (LSL)  
> **Document status:** Research-informed product brief; implementation source of truth until superseded  
> **Version:** 1.0  
> **Research snapshot:** 23 October 2026  
> **Initial market:** United States  
> **Initial platform:** Android phones and tablets  
> **Language at launch:** English (United States)  
> **Monetization constraint:** one-time in-app purchase; no subscription  
> **Connectivity:** core workflows must work offline; no account or developer backend in v1  
> **Public brand name:** NOT APPROVED. Do not publish under “StockCut” or “CutLedger” without fresh naming/trademark/store checks.

---

## 0. Read this first: product decision and non-negotiable rules

### 0.1 What we are building

Linear Shop Ledger is an **offline-first Android shop-floor tool for small fabrication businesses that cut linear stock**—for example steel or aluminum tube, pipe, bar, angle, channel, conduit, extrusion, rebar, and lumber—into parts for jobs.

It combines four tasks in a single local workflow:

1. **Plan a job:** enter a customer/job reference and required parts, by hand or by importing a list.
2. **Plan stock use:** calculate a cut plan from stock that physically exists in the shop, including usable offcuts, and show any additional stock that must be bought.
3. **Execute the plan:** guide an operator through a cut ticket, record what actually happened, and prevent accidental double-consumption of stock.
4. **Reconcile material:** update inventory only after the operator confirms completion, record new reusable remnants or scrap, and create scannable labels for remnants.

The optimization algorithm is important, but **the product is not “another cut calculator.” Its intended value is continuity between the plan, the physical material, the cuts performed, and the stock left for the next job.**

### 0.2 Research correction: do not build the original generic concept unchanged

The original concept was “StockCut,” a generic linear-cut optimizer with fractional inches, kerf, offcut reuse, exports, and a one-time Pro purchase. Additional research materially changes that plan:

- The name **StockCut** is already used by a public web tool for sheet and linear cut planning: <https://stockcut.ymirtool.com/>. This is a naming and discoverability collision, not a legal trademark determination.
- **Cutter — Cut Optimizer** is a mature Android competitor for linear stock. Its Google Play listing describes support for lumber, bar stock, pipe, tubing, multiple materials, fractional/decimal inches, kerf, end trim, 45-degree cuts, reusable offcuts, PDF reports, and Excel import/export. At the research snapshot it displayed 100K+ downloads, about 2.6K reviews, and a 3.3 rating. [R1]
- **Linear Cutting** provides a capable browser-based optimizer, free for cut lists up to 500 parts, with multiple optimization goals, kerf, end trim, miters, offcuts, PDF/CSV, a stock-buy list, saved projects, and a claim that plans are verified/proven optimal. The product says its core calculator is free. [R2, R3]
- **Kerfo: Cut List Optimizer**, listed on Google Play in October 2026, already advertises both sheet and linear cutting, imperial fractions, kerf, offcuts, offline use, no account, project backup, CSV import and one-time Pro. Its install count is too new/low to establish commercial success, but the feature overlap is direct. [R4, R5]
- An iOS app called **CutLedger: Length Planner** already uses that exact product name and covers straight cutting, kerf, end trim, fractional inches, local projects, PDF/CSV and backups. [R6]
- **GLASS & ACRYLIC CUT OPTIMIZER** already promotes remnant inventory, QR/barcode labels, costing, job revisions, CSV import and a one-time Pro upgrade. It is a new and not-yet-validated product, but shows that “offcuts + QR labels + lifetime purchase” is not unique by itself. [R7, R8]

**Therefore, do not release a generic optimizer clone.** The proposed differentiation is the small-shop workflow and material ledger: inventory is not just an optional list passed into one calculation; it is a persistent record updated from confirmed shop-floor execution. This differentiation remains a **hypothesis to validate against hands-on competitor use**, not a claim that no competitor offers any similar function.

### 0.3 The target customer

**Primary launch persona:** owner/operator or saw operator at a small, independent U.S. metal/aluminum fabrication shop, tube-and-pipe shop, railing/structural component shop, or similar business that cuts linear material. Initial product use assumes one Android device at or near one cutting station. A one-person workshop or contractor cutting stock can also use it, but marketing should focus on the professional workflow first.

We are not initially targeting enterprise manufacturers that require ERP/MRP, multi-user access control, machine integration, certified nesting, automatic supplier ordering, or plant-wide reporting. We are not starting with homeowners as the primary buyer.

### 0.4 The central value proposition

> “Plan the job, cut the parts, and keep your stock record accurate—on the phone at the saw, without a subscription or cloud account.”

The claim may be used only if these behaviours are actually implemented and tested. Do not claim “optimal,” “zero waste,” “never lose stock,” “industry-certified,” or a guaranteed financial saving unless the product can prove the exact claim under stated conditions.

### 0.5 Non-negotiable product principles

1. **Correctness before visual polish.** A believable interface cannot compensate for an incorrect cutting plan or stock balance.
2. **No silent loss of parts.** Every requested part must be placed or explicitly reported as unplaced with a reason.
3. **No hidden unit conversion.** The user must be able to inspect the original input, interpreted value, output precision and units.
4. **No stock mutation on preview.** Merely calculating a plan must never consume inventory. Inventory is updated only in a confirmed, atomic completion step.
5. **Offline-first.** Core job, optimization, execution, inventory, export and backup workflows cannot depend on a network connection.
6. **No account requirement.** No sign-up, cloud profile, forced login or social login in v1.
7. **No subscriptions and no ads.** Monetization is a single non-consumable Pro purchase through Google Play Billing.
8. **No fabricated capability.** Do not label a heuristic result “proven optimal.” Do not imply angle, cross-section, machine or material behaviour that the engine does not model.
9. **Readable at the saw.** Large values, high-contrast text, clear progress and touch targets that are easy to hit while standing in a workshop.
10. **No feature bloat without a documented job-to-be-done.** Big functionality is acceptable only when it completes a real workflow or improves a measurable outcome.

---

## 1. Research: evidence, competitive landscape, and limits

### 1.1 What the research does and does not prove

The evidence confirms that linear cutting optimization is an existing product category with active Android apps, browser tools and professional shop software. It does **not** reveal competitor revenue, paid conversion rate, the exact U.S. search volume for individual queries, or the likelihood that a new app will become profitable. Google Play install ranges are global and cannot be read as U.S. user counts.

The most useful new market signal is not merely “people need a cut calculator.” It is a specific operational need: a small fabrication shop may need to coordinate cut planning with stock on hand and material between jobs. A public Reddit thread from a small shop explicitly asks for both a 1D optimizer and inventory control; it is a low-engagement anecdote, not representative market research. [R9] Fabricatr, a fabrication-management vendor, separately markets stock-on-hand and cutting-station features that track material against jobs and reclassify remnants. That establishes a recognized software workflow, not the size of the addressable market. [R10]

### 1.2 Competitor comparison

| Product | Platform / evidence | Already does well | Weakness or opening to investigate | Implication for LSL |
|---|---|---|---|---|
| **Cutter — Cut Optimizer** [R1] | Android; Google Play showed 100K+ downloads, ~2.6K reviews, rating around 3.3 at the snapshot. | Direct competitor for linear stock; supports pipe/tube/bar/profile/lumber, inches and metric, fractions, kerf, end trim, multiple lengths/materials, 45° miters, reusable offcuts, PDF and Excel workflows. | The listing says ads and in-app purchases. Third-party review aggregation identifies ads/monetization among recurring complaints, but that is not a controlled review study. Its rating is a signal to investigate, not proof that the workflow is poor. [R11] | Do not compete on “we support tubes,” “we support fractions,” or “we have offcuts.” Hands-on tests must identify a workflow problem that materially matters. |
| **Linear Cutting** [R2, R3] | Browser tool; functional public calculator. | Free core calculator, stock-buy calculations, multiple optimization objectives, kerf/end trim/miters, offcut rack, saved plans/history, PDF/CSV, and a verification claim. | It is browser-based; actual usability on small phones, local inventory continuity, and job execution should be tested rather than assumed to be weak. | A native app has no automatic advantage over a strong mobile web tool. The opportunity must be persistent physical-inventory workflow, not simply a native wrapper. |
| **Kerfo: Cut List Optimizer** [R4, R5] | Android; newly listed in October 2026; current install evidence is very early. | Both 1D linear and 2D sheet mode; real fractions, kerf, edge trim, grain settings, offcut use, local/offline projects, backups, CSV import, PDF/image output, and one-time Pro purchase. | Too new to have a reliable public reputation or meaningful adoption signal. We have not installed and hands-on tested it in this environment. | Direct evidence that many obvious features are already being bundled into new apps. Avoid feature-list competition. |
| **StockCut (web)** [R12] | Browser product using the exact name. | Local-first planning for sheets, boards, pipe, tube and bar stock; kerf-aware calculations and exports. | Name/SEO collision. Its existence says nothing about legal trademark status. | Do not ship under StockCut without professional name clearance; for this brief it is not the public name. |
| **CutLedger: Length Planner** [R6] | iOS; one-time paid download, no public review base at the snapshot. | Straight-cut planning, kerf, end trim, fractional inches, stock lengths, unplaced-piece reporting, local projects, PDF/CSV and whole-notebook backup. | No evidence of established demand; its described scope is one-dimensional planning rather than a physical inventory ledger. | Do not use “CutLedger” as the public name. Generic cut planning and lifetime pricing are already represented in another store. |
| **GLASS & ACRYLIC CUT OPTIMIZER** [R7, R8] | Android; new niche listing, low early install estimates. | Material-specific rules, remnant rack, defects, costing, QR/barcode labels, job revisions, PDF/CSV, offline use, one-time Pro. | Specializes in glass/acrylic, not general linear bars and tubes; still too new to prove adoption. | QR labels and inventory are not unique alone. Our workflow must be coherent for linear stock and actual cuts, not copy its sheet-specific features. |
| **Sawvy — Cut List Optimizer** [R13] | Android; listing updated Oct 3, 2026. | Offline, no account/ads, guided cut sequence, offcut management, CSV import, print-ready PDF, cut priorities, and a one-time Pro purchase. | Its primary stated positioning is woodworking/sheet stock; exact usability and paid adoption need hands-on study. | No-account/offline/lifetime purchase is expected category behaviour, not a sufficient differentiator. |
| **CutList Optimizer** [R14] | Android + web; 1M+ Google Play downloads and 9K+ reviews shown at the snapshot. | Mature 2D sheet optimizer, material/edge-banding/grain features, PDF/image output, CSV import/export and web synchronization. | Panel cutting rather than our primary linear shop workflow. | Broad category is established, but mature solutions are hard to displace through cosmetic improvements. |
| **Fabricatr** [R10] | Web/Android/iOS fabrication-management platform. | Shop workflow from material catalog and stock-on-hand to cutting stations, jobs, stock receipts, cut logging and reclassifying drops. | Broader business platform, not the proposed local-first single-device tool; likely a different complexity/price profile. | Confirms the operational workflow has a place in fabrication software. Do not pretend we are an ERP replacement. |

**Source quality note:** official app listings are primary sources for listed features and current visible install/rating bands. AppBrain/Chrome-Stats are third-party estimates/summaries. Vendor marketing pages show what a vendor sells or claims, not independent proof of outcomes. Reddit is qualitative anecdotal evidence. All source state may change after the research date.

### 1.3 Proposed market position

LSL should sit between a cut calculator and a full fabrication-management platform:

- More operational than a one-off optimizer: tracks stock from receipt through a completed cut ticket and into usable offcuts or scrap.
- Much smaller than an ERP: no customer CRM, invoicing, time sheets, payroll, purchasing integrations, cloud teams or full production scheduling in v1.
- More reliable for real work than a generic list of calculators: explicit compatibility rules, material identifiers, transaction history, visible assumptions and recoverable data.
- More privacy-preserving than a mandatory cloud service: local database, no account, no developer analytics or ad network in v1.
- Paid with a lifetime Pro unlock, not a subscription. The core calculator must be useful before the user pays; Pro monetizes durable shop-workflow tools.

### 1.4 Competitive edge: hypotheses to test, not facts to advertise

The proposed differentiation is a **closed loop**:

1. Receive/record stock.
2. Choose actual stock and usable offcuts for a job.
3. Calculate a plan.
4. Carry out the cuts while confirming the actual result.
5. Update the consumed stock and create the actual remnants.
6. Print/scan a label and reuse those remnants in a later job.
7. Preserve an auditable history and backup without a subscription or account.

Competitors cover subsets of this loop, and some may cover nearly all of it. We cannot claim uniqueness until a hands-on comparison has been completed. The next engineering/research agent must benchmark Cutter, Kerfo, Linear Cutting on a phone, and at least one shop-management product before final store positioning is written.

### 1.5 Mandatory competitive benchmark before release

When an Android device/emulator is available, test at least these real workflows in Cutter, Kerfo and the mobile site Linear Cutting:

- Enter 12–20 parts using fractional inch notation.
- Use two standard stock lengths and a small set of offcuts.
- Specify nonzero kerf and end trim.
- Make a material group with two different stock variants.
- Find unplaced parts or an impossible job and observe the explanation.
- Export and reopen a result.
- Close/reopen the app and test persistence.
- Simulate actual execution: mark cuts done, produce a remnant, and determine whether the next job can use it without re-entering the data.
- Test a no-network session.
- Inspect ads, one-time purchase limits and purchase restoration path without making an unapproved real purchase.
- Record timestamps, app versions, device size, steps, screenshots, outputs and observed defects.

Do not record a feature as missing unless the tested version and path are documented. Do not write “competitor does not support X” from store screenshots alone.

---

## 2. Product scope

### 2.1 In scope for the first serious release

The first release should be a polished single-device workflow for linear stock, not a proof-of-concept calculator. It should include:

- Jobs and job history.
- Parts list entry, duplication and CSV/text import.
- Material/profile compatibility and reusable stock catalogue.
- Current stock and offcut inventory.
- Linear cutting optimization with a transparent strategy and independently verified output.
- A readable cut ticket / saw mode.
- Explicit confirmation of what was cut and what remained.
- Stock movement history with correction/reversal rather than destructive mystery edits.
- QR identifiers for remnants, PDF labels, and in-app scanning.
- PDF job/cutting report and full JSON backup/restore.
- One-time Google Play Pro purchase and purchase restoration.
- Offline operation, sample data, clear error handling and accessibility.

### 2.2 Explicitly out of scope for v1

Do not implement these in the first release unless a documented user-research result changes the decision:

- 2D sheet nesting, plywood layouts, glass nesting, or CNC polygon nesting.
- CAD, CAM, G-code, machine control, automatic saw control, or a certified manufacturing output.
- Full ERP/MRP, accounting, tax calculation, invoicing, payroll, time tracking or CRM.
- Supplier ordering, distributor price sync, online catalogue feeds or payment collection from customers.
- Multi-user real-time collaboration, cloud sync, web dashboard or server backend.
- AI-driven measurements, image-to-cut-list extraction or chatbot features.
- Bluetooth thermal printer support, printer-specific driver integrations or a guarantee that every label printer is compatible.
- Automatic material-specific engineering allowances that are not configurable and validated.
- Arbitrary angled/miter cuts in v1 unless competitor benchmarking proves they are essential for the chosen initial job type and the algorithm can validate their geometry correctly.

Do not silently put out-of-scope behaviour into the product. If a user asks for one of these, document it as a future candidate and reassess scope deliberately.

### 2.3 Initial material coverage

The domain model must support arbitrary named linear material types, but initial defaults and store positioning should focus on common U.S. linear stock used by small fabricators:

- Steel tube/pipe and structural profiles.
- Aluminum tube/extrusion/profile.
- Solid bar, angle, channel and flat stock.
- Conduit and similar linear material.
- Lumber only as a secondary general use case if it does not distort the core UI.

The app must never assume that two stock pieces are interchangeable just because their lengths match. Compatibility is determined by a user-defined material/profile specification (see the data model).

### 2.4 Primary user stories

1. **As a shop owner**, I can see what material is recorded as available, including partial lengths and where they are stored.
2. **As a job planner**, I can create a job from a part list and determine what stock is required, what can be taken from inventory, and what must be purchased.
3. **As a saw operator**, I can follow a clear, numbered cut sequence without redoing mental arithmetic at the machine.
4. **As an operator**, I can record a deviation, damaged cut, missing stock or actual remainder without corrupting the original plan.
5. **As a shop owner**, I can know which stock was consumed by which job and why the inventory count changed.
6. **As an operator**, I can print a QR label for a reusable remnant and scan it later to identify that exact piece.
7. **As a returning user**, I can back up and restore the complete notebook without creating an account.
8. **As a buyer**, I can evaluate the optimizer before paying and make a single payment to unlock permanent Pro features.

---

## 3. Product vocabulary

Use these terms consistently in the UI, code, documentation and reports.

- **Job:** one piece of work that requires a set of cut parts. It may carry a job number, customer name/reference, due date (optional) and notes.
- **Part:** a requested finished length and quantity within a material specification.
- **Material specification:** the compatibility identity for stock, including material/family and profile/cross-section plus relevant user-defined attributes such as grade, size, wall thickness or finish.
- **Stock item:** material that physically exists or is recorded as on hand. It may be a grouped quantity of identical standard-length bars or an individually identified piece.
- **Offcut / remnant:** a remaining piece explicitly marked reusable after cuts, retaining its material specification and, where available, cost provenance.
- **Scrap:** material marked as not reusable for production. Scrap is not silently included as stock.
- **Kerf:** material consumed by the cutting operation. The value depends on the actual tool and setup; it must be visible and configurable.
- **End trim:** material removed from one or both ends of a stock piece to obtain a clean or square end.
- **Cut plan:** proposed mapping of requested parts to available or purchasable stock pieces, plus losses and leftovers.
- **Cut ticket:** a human-readable instruction set used to perform and confirm work at the cutting station.
- **Stock movement:** an immutable-style ledger entry describing receipt, allocation/consumption, creation of an offcut, scrap, adjustment, or correction.
- **Inventory reconciliation:** the transaction that applies actual cutting outcomes to on-hand material.
- **Pro:** the permanent paid entitlement from the one-time Google Play in-app purchase.

Avoid using the ambiguous word “waste” for every leftover. Reports should distinguish **kerf loss**, **end trim loss**, **reusable remnant**, **unusable scrap**, and **unplaced requested parts**.

---

## 4. End-to-end user flows

### 4.1 First launch

1. Open directly to a useful Home screen. Do not force registration or a lengthy onboarding wizard.
2. Show two primary actions: **Create job** and **View sample job**.
3. Show a short first-use explanation: “Your jobs and material records stay on this device. Back up the notebook to move it to another device.”
4. Do not insert fake sample jobs into the user's real work list. A sample must live in a clearly marked demo state; user explicitly chooses “Copy sample to my jobs” if they want it.
5. Ask the user to configure units and the default cutting setup before the first real optimization. Do not silently choose a supposedly universal saw kerf. If a demo is shown, label its values as sample values.

### 4.2 Create a job

1. Tap **Create job**.
2. Enter a job title (required), optional job/reference number, customer/reference (optional), notes (optional).
3. Select existing material specification(s) or create a new one.
4. Enter parts by rows: label, finished length, quantity, optional priority/notes.
5. Offer **Add row**, **Duplicate row**, **Paste list**, and **Import CSV**. For import, show a preview and column mapping before saving.
6. Validate every value; retain the raw input or a readable normalized form so the user can verify parsing.
7. Save as Draft automatically and visibly.

A user should be able to start with a one-off calculation without creating a customer profile or filling in irrelevant business details.

### 4.3 Optimize a job

1. Choose the applicable material specification and the available stock pool.
2. Show standard stock options, known on-hand stock and eligible offcuts separately. Distinguish existing stock from stock that would need to be purchased.
3. Configure or confirm kerf, end trim and measurement precision for this job. These values must be visible immediately before optimization.
4. Select an objective. V1 should offer a small, understandable set:
   - **Use existing stock / minimize new purchase** (default).
   - **Minimize waste** (where the data makes this meaningfully different).
   Do not display “minimize labour/setup” until that objective is implemented and validated.
5. Calculate off the main thread; allow cancellation on long jobs.
6. Show a result summary: requested parts placed, unplaced parts, stock pieces to consume, new stock recommendation, kerf loss, end trim, reusable remnants and scrap estimate.
7. Show plan assumptions and solution status. “Best plan found” is not the same as “proven optimal.”
8. Let the user inspect each source bar and its ordered part assignments.
9. Save a versioned optimization snapshot to the job. Editing the part list or inventory after calculation marks the plan stale and requires recalculation before execution.

### 4.4 Execute the cut ticket (saw mode)

1. Start only from a saved, current plan.
2. Display one source bar at a time. The operator sees its identifier or stock description, total length, end trim and kerf assumptions.
3. Present cut steps in a numbered, large-type list. Each step must identify the part label and target length; show a clear visual representation if it improves certainty.
4. The operator can mark a step **Done**, **Skipped**, or **Problem**. “Skipped” must not silently count as completed.
5. A user can record an actual measured result or a deviation, such as a damaged/short part. The app must then warn if the original plan can no longer be treated as valid.
6. An interrupted job must resume in the same state after process death or device restart.
7. When all required actions are resolved, show a reconciliation review before changing stock.
8. Require explicit confirmation of actual stock consumed, completed part quantities, saved remnants and scrap.

### 4.5 Reconcile the result to inventory

The confirmation must apply a single atomic transaction that:

- Deducts only stock pieces confirmed as consumed.
- Decrements quantities on standard stock batches only by the quantity actually used.
- Adds a new offcut when the operator marked a remainder reusable and confirms its length.
- Adds scrap or discarded length to a scrap movement, not active stock.
- Records actual completed/failed quantities against the job.
- Marks the plan execution/reconciliation as completed.
- Records a link from each stock movement to the job and plan revision.

If the transaction fails, no partial changes are allowed. If the user later discovers an error, use a correction/reversal flow with a reason; do not silently edit historic ledger entries.

### 4.6 Offcut label and reuse

1. Each tracked offcut receives a stable local ID.
2. Generate a QR code containing only an opaque identifier/version, not customer or sensitive job details.
3. Print/export labels in a standard U.S. Letter PDF layout or share a single-label PDF. Do not promise direct compatibility with all thermal printers in v1.
4. Label text should include: material/profile short name, length, unit, offcut ID, and optionally storage location and date.
5. Scanning a label in the app opens the relevant offcut record if it exists in the restored local database.
6. The user can mark it consumed, measured/adjusted, moved, scrapped, or reserved for a job, subject to validation.
7. Warn that a printed QR code is not independently recoverable if the app data is deleted without a backup. The label is an identifier, not a cloud record.

### 4.7 Backup and restore

1. **Export notebook backup** creates a versioned JSON file containing the database records and relationships; it must not include transient UI state.
2. **Restore backup** validates file format, schema version, IDs, numeric dimensions, references and checksums before changing live data.
3. Restore must be atomic: invalid backups do not partially overwrite the user's data.
4. Offer explicit **Replace notebook** and **Merge** options only if merge logic is fully specified and tested. If merge is not implemented, offer Replace only after a clear confirmation and strongly recommend exporting the current notebook first.
5. CSV import must not be confused with full backup. CSV contains a part list or inventory table, not all relationships/history.
6. Include export timestamp, app version, schema version and unit metadata in the backup manifest.

---

## 5. Functional requirements

Priority definition:

- **P0 — release blocker:** without it the core promise is false or risky.
- **P1 — first public release:** strongly expected for the product to be meaningfully differentiated.
- **P2 — later candidate:** implement only after data or user research justifies it.

### 5.1 Jobs and parts

- **FR-JOB-001 (P0):** Create, rename, duplicate, archive and delete a job. Deleting requires confirmation and describes the related records being removed or archived.
- **FR-JOB-002 (P0):** Save jobs locally and automatically persist user edits without a manual Save button being required for every field.
- **FR-JOB-003 (P0):** Support Draft, Planned, Ready, In Progress, Needs Review, Completed and Cancelled states, with guarded state transitions.
- **FR-JOB-004 (P0):** Each part has a stable ID, part label, material specification reference, length, quantity, and optional note/priority.
- **FR-JOB-005 (P0):** Validate length > 0 and quantity as a positive whole number within defined safe limits.
- **FR-JOB-006 (P0):** Detect duplicate labels as a warning, not an automatic merge. Two identical lengths may be intentionally distinct parts.
- **FR-JOB-007 (P0):** Make duplicate/clone actions obvious and preserve stable IDs correctly; never accidentally point copied parts at the original job.
- **FR-JOB-008 (P0):** Editing a job or inventory after planning invalidates the plan snapshot and visibly requires re-optimization before execution.
- **FR-JOB-009 (P1):** Paste list supports a documented format such as `length quantity label`; preview rows and errors before committing.
- **FR-JOB-010 (P1):** CSV import supports selectable delimiter or sensible detection, quoted text, header mapping and a preview. Never replace existing data before the user confirms.
- **FR-JOB-011 (P1):** Job templates can duplicate part patterns and settings without duplicating prior execution history.
- **FR-JOB-012 (P1):** Search jobs by title, job/reference number, customer/reference and status.
- **FR-JOB-013 (P2):** Notes per job and per part; do not add photo attachment storage until user research confirms value.

### 5.2 Material specifications and stock catalogue

- **FR-MAT-001 (P0):** A material specification describes compatibility, not just a display name. At minimum: material family/name, stock/profile type, user-defined profile description, unit system, and optional grade/size/finish attributes.
- **FR-MAT-002 (P0):** Users can create/rename/duplicate/archive custom material specs.
- **FR-MAT-003 (P0):** The system must never mix different material specifications in one cut assignment unless the user explicitly creates a shared compatible group and the compatibility rule allows it.
- **FR-MAT-004 (P0):** Stock catalogue supports multiple standard stock lengths and optional unit/bundle price per material specification.
- **FR-MAT-005 (P1):** Material presets are examples, not authoritative supplier standards. All values must be editable and labelled as starting templates.
- **FR-MAT-006 (P1):** Stock location is a plain user-defined string (rack/bin/shelf), not a mandatory complex warehouse hierarchy.
- **FR-MAT-007 (P1):** Optional supplier, lot/heat number, cost basis and purchase date can be recorded without making them required to create a part list.
- **FR-MAT-008 (P1):** If a stock material or spec is archived, existing historical jobs remain readable.

### 5.3 Inventory and offcuts

- **FR-STK-001 (P0):** Maintain available inventory separately from standard stock options that can be purchased.
- **FR-STK-002 (P0):** Inventory supports standard-length quantities and individually tracked pieces. The UI should allow receiving a quantity of identical bars in one operation.
- **FR-STK-003 (P0):** Every individual offcut has stable ID, material spec, length, status, location, created date and optional cost/source job.
- **FR-STK-004 (P0):** Offcut statuses: Available, Reserved, Consumed, Scrapped, Archived. Do not show consumed/scrapped pieces as available.
- **FR-STK-005 (P0):** All quantity changes go through explicit stock movements: Receipt, Allocation/Reservation, Consumption, Offcut Created, Scrap, Adjustment, Return, Correction/Reversal.
- **FR-STK-006 (P0):** Movement records contain timestamp, material/stock ID, quantity or length delta, reason/type, and related job/execution when applicable.
- **FR-STK-007 (P0):** Optimization preview does not change inventory.
- **FR-STK-008 (P0):** Completing a cut ticket updates inventory atomically and idempotently. Double-tapping Complete or reopening a completed ticket must not consume stock twice.
- **FR-STK-009 (P0):** When required stock is unavailable, show a clear shortfall and do not invent a source bar.
- **FR-STK-010 (P1):** Filter inventory by material specification, length range, status and location.
- **FR-STK-011 (P1):** Show a stock movement history for each bar/offcut and a global activity history.
- **FR-STK-012 (P1):** Generate QR labels and scan local IDs using the device camera only after the user chooses Scan.
- **FR-STK-013 (P1):** After a completed job, ask operator whether each remainder is reusable, scrap or requires measurement. Do not automatically place every mathematical remainder into inventory.
- **FR-STK-014 (P1):** Allow a user to manually change the measured offcut length with a reason; record the correction.
- **FR-STK-015 (P2):** Bundle/batch cutting and multiple saw stations are future candidates, not assumed requirements.

### 5.4 Cutting optimizer

- **FR-OPT-001 (P0):** Implement a pure domain engine separate from Android UI, database and billing code.
- **FR-OPT-002 (P0):** Inputs include required parts, compatible available stock pieces, buyable stock options, kerf, end trim, unit precision and selected optimization objective.
- **FR-OPT-003 (P0):** Each stock assignment must satisfy the same material compatibility rules as inventory.
- **FR-OPT-004 (P0):** The engine must include kerf consumption explicitly and explain the number/model of cuts used in a stock layout. It must not subtract kerf inconsistently between optimization, diagram and report.
- **FR-OPT-005 (P0):** End-trim loss must be represented per end; the app must not assume that every raw stock end is ready to use.
- **FR-OPT-006 (P0):** Every required part must either be placed exactly once per requested quantity or appear in an explicit unplaced list with a reason.
- **FR-OPT-007 (P0):** A separate plan validator must re-check the optimizer output before it is displayed or used for execution.
- **FR-OPT-008 (P0):** No negative remainder, over-allocated stock, missing piece, duplicate piece or mismatched material may pass validation.
- **FR-OPT-009 (P0):** A result carries status metadata: `FeasiblePlan`, `BestFound`, or `ProvenOptimal` only if the algorithm can genuinely establish proof. Do not label heuristic output “optimal.”
- **FR-OPT-010 (P0):** A stale plan is not executable. Part, inventory, kerf, end trim or objective changes require re-run.
- **FR-OPT-011 (P0):** Optimization must not block the main/UI thread. Support cancellation and a clear progress state for long jobs.
- **FR-OPT-012 (P1):** Initial objective prioritizes minimizing new-stock purchase cost (where costs are known), with deterministic tie-breakers for remnant reuse and waste. If costs are missing/incomparable, tell the user that the result is a material-use recommendation, not a cost optimum.
- **FR-OPT-013 (P1):** A separate “Minimize waste” objective may be exposed only after its definition and tie-breakers are testable and explained.
- **FR-OPT-014 (P1):** Show material required, purchased stock count/length/cost estimate, existing stock consumed, kerf loss, end trim, reusable remnants, scrap and unplaced parts separately.
- **FR-OPT-015 (P1):** Save a versioned input snapshot, configuration, engine version and result summary with each plan revision.
- **FR-OPT-016 (P2):** 45-degree or arbitrary miter cuts require their own geometry model, tests and UI. Do not merely add an angle field while continuing to use straight-cut arithmetic.
- **FR-OPT-017 (P2):** “Minimize setups,” bundle cutting, optimization comparison and larger exact solving should be candidates after core correctness and user value are demonstrated.

### 5.5 Cut execution / saw mode

- **FR-CUT-001 (P0):** Each cut step has stable ID, sequence number, source stock ID, part ID, target length, kerf/trim assumptions, status and optional note.
- **FR-CUT-002 (P0):** Statuses are Not Started, Completed, Skipped, Problem and Replanned. “Skipped” and “Problem” do not count as fulfilled pieces.
- **FR-CUT-003 (P0):** Show the selected stock piece and all cuts assigned to it. User can navigate next/previous without losing status.
- **FR-CUT-004 (P0):** Do not mark the entire job complete while requested parts remain unresolved, unless the user explicitly closes with a recorded shortfall.
- **FR-CUT-005 (P0):** If actual measurement differs from plan, preserve both planned and actual values and require re-validation/re-plan when downstream calculations depend on it.
- **FR-CUT-006 (P0):** A job can be interrupted and resumed after app process death or device restart.
- **FR-CUT-007 (P0):** Completing a ticket uses a database transaction and completion token/idempotency key to avoid double stock deduction.
- **FR-CUT-008 (P1):** A high-contrast simplified “shop mode” hides nonessential navigation and uses large controls and large dimensions.
- **FR-CUT-009 (P1):** An operator can view a printable step sequence from the same plan revision used in saw mode.

### 5.6 Exports, labels and data transfer

- **FR-EXP-001 (P0):** Export a readable PDF cutting report with job reference, material spec, source stock piece, cut sequence, requested/placed/unplaced parts, kerf/end trim and resulting remainders.
- **FR-EXP-002 (P0):** Export/restore a complete JSON notebook backup.
- **FR-EXP-003 (P1):** CSV export for job parts and inventory. Each CSV must document its columns and units.
- **FR-EXP-004 (P1):** PDF values must be consistent with the saved plan revision, not recalculated independently with different rounding.
- **FR-EXP-005 (P1):** Use Android's system share/document interfaces. Do not request broad file-storage access unnecessarily.
- **FR-EXP-006 (P1):** Generate QR labels for available offcuts and/or individual stock items; scan must safely handle unknown/deleted IDs.
- **FR-EXP-007 (P1):** QR label PDF must include human-readable fallback text. QR alone is insufficient if scanning fails.
- **FR-EXP-008 (P1):** Include a backup reminder in Settings and after a first large batch of completed jobs, without nagging on every launch.
- **FR-EXP-009 (P2):** Direct thermal printer integration can be added only after a target printer family has been chosen and tested; generic PDF export is the v1 fallback.

### 5.7 Monetization and entitlements

- **FR-BILL-001 (P0):** Use a Google Play Billing **non-consumable one-time product** for the permanent Pro entitlement; do not implement a recurring subscription.
- **FR-BILL-002 (P0):** Never unlock Pro merely because the purchase flow was opened or returned to the app. Grant only after Billing reports a verified `PURCHASED` state.
- **FR-BILL-003 (P0):** Correctly handle pending, cancelled, failed, already-owned and restored purchases.
- **FR-BILL-004 (P0):** Restore purchases from the current Google Play account without requiring the developer to create an app account.
- **FR-BILL-005 (P0):** A purchase state check must not block offline use of already-owned local projects. If entitlement cannot be verified temporarily, preserve data and present a clear message rather than deleting or locking user files.
- **FR-BILL-006 (P0):** Acknowledge purchase according to the current Google Play Billing lifecycle. Current official guidance warns that unacknowledged purchases may be refunded/revoked; implement against current library documentation. [R15, R16]
- **FR-BILL-007 (P1):** Show feature differences and the current localized Google Play price before purchase. Do not hard-code "$19.99" in UI text.
- **FR-BILL-008 (P1):** Keep the purchase entry point unobtrusive; no full-screen paywall before the user sees a useful calculation.

### 5.8 Privacy, reliability and settings

- **FR-SET-001 (P0):** No user account and no developer-side data backend in v1.
- **FR-SET-002 (P0):** Do not add ads, third-party analytics, session replay, remote config or crash telemetry by default. Any later SDK proposal requires privacy review and an explicit product decision.
- **FR-SET-003 (P0):** Core calculations and inventory must work with airplane mode enabled, apart from the network requirement to buy/restore Pro through Google Play.
- **FR-SET-004 (P0):** State clearly that data is local and may be lost if the app/device is removed or damaged without backup. Do not imply that Android backup alone is a complete user-controlled backup strategy.
- **FR-SET-005 (P0):** Settings include default units, fractional display precision, kerf/tool profiles, end-trim defaults, cost display, shop name/logo for reports, backup/restore and purchase restore.
- **FR-SET-006 (P1):** Let users export/delete their own data. Do not use a destructive “Clear all” action without confirmation and backup advice.
- **FR-SET-007 (P1):** The Google Play Data safety declarations and privacy policy must match the actual SDKs, storage, permissions and billing behaviour. [R17]

---

## 6. Measurement and arithmetic requirements

This section is critical. Do not leave dimensional correctness to ad hoc UI formatting.

### 6.1 Internal representation

- Use integer arithmetic in the optimization core. Never use `Float` or `Double` as the authoritative value for stock length, part length, kerf, trim, remainder or cost comparison.
- Recommended internal length representation: signed 64-bit integer nanometers (`Long`) or an equivalently exact integer/rational representation. One inch is exactly 25,400,000 nanometers; a fraction such as 1/64 inch can therefore be represented exactly. Define and test supported input precision and maximums.
- Convert only at input/output boundaries. All calculations in one project use one internal canonical representation.
- Reject values that exceed supported ranges. Do not overflow silently.
- Prices use integer minor currency units (for example cents) or a fixed-precision decimal type; do not use binary floating-point for currency arithmetic.

### 6.2 Supported input formats

At launch, support U.S. customary values as first-class inputs:

- Decimal inches: `37.375`
- Mixed fractions: `37 3/8`, `37-3/8`, and clearly specified supported variants
- Simple fractions where meaningful: `3/8`
- Feet/inches notation such as `3' 1-1/2"` if the parser can handle it unambiguously
- Metric lengths (mm, cm, m) as an alternate project unit system

Rules:

- The input field must make the active unit explicit.
- Do not interpret ambiguous strings silently. Show a parsing error and examples.
- Preserve the entered value in the form until the user accepts normalization.
- If the user changes units, convert the stored physical value; do not change the physical dimension.
- Display precision is configurable (for example 1/16, 1/32 or 1/64 inch). Precision display must not change the stored value.
- If a stored value cannot be represented exactly at the selected fractional display precision, display an unambiguous decimal or a warning; never silently round a cut dimension to a different physical length.

### 6.3 Kerf and end trim

- Kerf is a configurable physical loss associated with actual cutting steps; it is not a decorative setting.
- The optimizer, validator, plan diagram, step list, totals, PDF and inventory reconciliation must use the same cut-count/kerf convention.
- Explicitly document whether each part separation is modeled as a cut and how usable stock ends are treated. Do not infer the convention from a diagram.
- End trim is configurable separately for the starting and ending end of each stock piece, or disabled explicitly.
- There must be no hidden “universal default kerf.” Offer a clearly labelled example profile for demonstration, but real jobs must show the applied setting and allow the operator to change it.
- If the user chooses zero kerf, make that value visible and explain that it is an explicit assumption.

### 6.4 Material compatibility

Compatibility is based on a material specification ID, not on length or a free-form name alone. For example, an aluminum 1.5-inch square tube must not silently share stock with 1.5-inch steel pipe. User-created aliases or groups are allowed only if a compatibility rule is explicit and visible in the job.

### 6.5 Stock balance equation

For every source piece, the validator must reconcile the physical length as:

`raw stock length = end trim loss + sum(part lengths) + sum(actual modeled kerf losses) + remaining length`

The exact definition of “actual modeled kerf losses” must match the cut sequence model. Every resulting value must be non-negative within the defined integer tolerance; no floating-point epsilon should be needed when dimensions are stored as integers.

### 6.6 Optimization objectives and truthful solution labels

Cutting-stock optimization can require a lot of search as problem size grows. The implementation must choose a practical, deterministic algorithm strategy and be honest about what it guarantees.

- Every candidate solution is checked with a separate validator.
- If the algorithm uses heuristics or stops at a time/node limit without a proof, label it **“Best plan found”** or **“Feasible plan”**, never “optimal” or “guaranteed least waste.”
- Only label **“Proven optimal”** when the chosen method has actually established the proof for the specific inputs, not merely found a plan that looks good.
- Result ordering must be deterministic for unchanged inputs and engine version.
- If no feasible plan exists, show the unplaced parts and explain why when possible.
- For large jobs, show progress and allow cancellation. A cancelled result must never be presented as complete.
- The initial default objective is to reduce new stock purchase (cost-based when comparable cost data exists), then apply documented tie-breakers. If purchase prices are missing or incomparable, say “material-use plan” rather than “lowest cost.”
- “Use an offcut” is not automatically economically free: reports distinguish incremental purchase avoided from material cost already carried in inventory. Do not overpromise savings.

### 6.7 Test corpus for the engine

Include at minimum:

- Empty job, zero/negative length, zero/negative quantity.
- One part exactly equal to a stock length with zero and nonzero end trim.
- One part that exceeds all stock options.
- Multiple identical parts and identical lengths with different labels.
- Kerf greater than zero; zero kerf explicit case.
- Multiple stock lengths and limited stock quantities.
- Existing offcuts mixed with standard bars.
- Two incompatible material specifications with same dimensions.
- An infeasible job where at least one part must be unplaced.
- Values at maximum supported length and quantities.
- Fraction parsing edge cases, whitespace, pasted CSV, decimal separator policy.
- Offcut at exactly the minimum reusable threshold, just below and just above.
- Randomly generated small jobs checked against brute-force enumeration or another trusted oracle when practical.
- Reconciliation round trip: plan → execute → update stock → next job uses the generated remnant.

---

## 7. User interface and visual direction

### 7.1 Visual identity

The interface should feel like a reliable workshop instrument, not a consumer social app or an AI-generated dashboard.

**Desired qualities:** deliberate, dense-but-readable, technical, calm, high-trust, fast, clear at a glance, good in bright workshop lighting.

**Avoid:** neon gradients, glassmorphism, glowing outlines, random decorative icons, over-rounded cards everywhere, playful gamification, fake charts, big marketing hero sections inside working screens, tiny dimension labels, unexplained acronyms, or too many cards with identical visual weight.

### 7.2 Proposed visual tokens

Use Material 3 components as a baseline, with a restrained shop-floor visual layer. These are starting tokens, not a reason to ignore Android platform behaviour.

- **Primary surface:** off-white/very light neutral for normal work screens.
- **Primary text:** near-black charcoal with strong contrast.
- **Primary accent:** deep industrial blue or restrained blue-teal for the main action and selected states.
- **Success:** muted green for completed/validated states only.
- **Warning:** amber for measurement assumptions, stale plans and stock shortfalls.
- **Error/destructive:** red only for invalid values, failed operations or destructive confirmation.
- **Borders/dividers:** light neutral, used to organize data tables and input groups rather than decorate cards.
- **Typography:** a standard highly legible Android sans-serif. Numeric values should use tabular numerals where supported. Critical dimensions must be larger than secondary metadata.
- **Spacing:** consistent 4/8/12/16/24 dp rhythm; do not invent arbitrary gaps per screen.
- **Touch targets:** aim for at least 48 × 48 dp for interactive elements, following Android accessibility guidance. [R18]
- **Dark mode:** support system dark theme when the core screens remain legible, but the print/PDF output must remain crisp in black-and-white.

Do not introduce color as the only way of distinguishing stock, offcut, scrap or job states. Pair color with a label/icon/text.

### 7.3 Navigation structure

Use a maximum of five stable destinations in primary navigation:

1. **Home** — active jobs, recent activity, quick actions and warnings.
2. **Jobs** — searchable job list and job status.
3. **Inventory** — material stock, individual offcuts and movements.
4. **History** — completed jobs and past stock changes.
5. **Settings / More** — defaults, backup, Pro, help and about.

A job's inner workflow is contextual: Details → Parts → Stock & Settings → Plan → Cut Ticket → Reconcile → Report. Do not put every sub-screen into bottom navigation.

The primary action on Home and Jobs should be **Create job**. Inventory should have **Receive stock** and **Scan label**. In shop mode, prioritize next cut and completion status over global navigation.

### 7.4 Home screen layout

Top to bottom:

1. Top app bar: project name/logo mark (simple geometric cut/bar motif), global search or inventory shortcut, settings access.
2. A compact state row: active jobs, stock alerts/shortages, remnant count only if these have real data.
3. Primary button: **Create job**.
4. Secondary actions: **Receive stock**, **Scan label**, **Resume cutting** only if a job is in progress.
5. Recent jobs list with status, reference, material summary and last activity.
6. Recent stock movement/backup prompt only when genuinely relevant.

Do not show fake dashboard KPIs on an empty database. Empty state should explain the next action and optionally offer a sample project.

### 7.5 Job list

- Use compact list rows, not giant cards.
- Each row: job title/reference, material group count, status, last updated, relevant outstanding parts/stock shortage.
- Filters: status, recent, search.
- Actions: open, duplicate, archive. Delete is a secondary destructive action, not an easy-to-hit swipe by default.
- Clear empty state and useful no-results state.

### 7.6 Parts entry screen

- Rows align labels, lengths, quantities and notes consistently.
- Width allocation should favour length and quantity; long labels remain editable without making numeric fields microscopic.
- Provide explicit add/duplicate row actions.
- Paste/import should support users arriving from Excel without forcing them to recreate every line manually.
- For mobile, a row can expand for secondary fields; do not display ten columns at tiny sizes.
- Show validation inline and summarize errors before proceeding.
- Use numeric keyboard/appropriate input type where useful, but support fractions and text input without fighting the keyboard.

### 7.7 Stock and material selection screen

Separate three groups with distinct headers:

- **Available stock** (physically recorded on hand).
- **Reusable offcuts** (individual tracked remnants).
- **Stock to buy** (catalogue options not currently in inventory).

Every available piece should show material/profile, length, quantity/ID and optional location. Make the difference between “available in the shop” and “can be purchased” impossible to miss.

### 7.8 Cut plan screen

This is one of the product's most important screens.

Top summary:

- Plan status: Feasible / Best found / Proven optimal only when true.
- Requested/placed/unplaced counts.
- New stock to buy, if any.
- Existing stock used.
- Kerf and end trim totals.
- Reusable offcuts and scrap estimate.

Below, one expandable section per source bar/stock piece:

- Stock identity and total length.
- Ordered part segments with part labels and exact lengths.
- Clearly visible cut loss and end trim.
- Resulting remainder, with its classification still awaiting confirmation if it is a new physical remnant.
- Warnings, if any.

The plan should allow the operator to inspect one bar without scrolling through a huge global diagram. Numerical data must remain readable without relying on a colour palette alone.

### 7.9 Shop / saw mode

- High contrast, large dimensions, minimal controls.
- Header identifies the job and selected stock piece.
- Main area shows one current step: step count, target part label and cut length.
- The next/previous navigation must be explicit and hard to trigger accidentally.
- A persistent progress indicator says e.g. “7 of 12 cuts completed,” not a percentage alone.
- Done, Skipped and Problem actions must look and behave differently.
- Provide a safe exit/resume; do not clear state if the operator taps Back.
- No animated transitions that delay quick repeated use.

### 7.10 Inventory screen

- Start with a searchable, filterable list rather than a decorative “warehouse dashboard.”
- Toggle/filter between bars/batches, offcuts and inactive/scrapped records.
- Row shows material spec, length, quantity/ID, location and status.
- An offcut can be opened to view its origin job, movement history and current status.
- **Scan label** should be a first-class, obvious action after permission is granted.
- Receiving multiple identical bars should be a short batch form; creating one offcut should be a single-item form.
- Never call all remaining lengths “inventory” until the user confirms they are reusable.

### 7.11 Reports and PDFs

PDFs are work documents, not marketing collateral.

- White background, black/dark text, thin rules, no full-bleed colour or gradients.
- Job title/reference and generated timestamp at top.
- Units stated next to dimensions or in a prominent header.
- Stable numbering matches the app's cut-ticket sequence.
- Material spec and stock source shown for each bar.
- Planned and actual values distinguished when they differ.
- Unplaced parts and warnings cannot be hidden below an export fold.
- Reusable remnant and scrap totals shown separately.
- Optional shop name/logo in Pro, but never let a large logo push critical dimensions off the page.
- Include a small non-certification note: “Planning record. Verify physical stock, dimensions, kerf and machine setup before cutting.”

### 7.12 Microcopy rules

Use literal workshop terms and explain less-common concepts once.

Good examples:
- “3 parts could not be placed with the selected stock.”
- “This plan is out of date because the stock list changed. Recalculate before cutting.”
- “No inventory has changed yet. Review actual results and confirm to update stock.”
- “Kerf is set to 0.125 in. Confirm this matches the saw and blade used.”
- “This remnant is shorter than your minimum reusable length. Save anyway or mark as scrap?”

Bad examples:
- “AI optimized successfully” when no AI is used.
- “100% optimized” without a defined proof.
- “You saved $245” when cost data or a valid counterfactual is missing.
- “All set!” when unplaced pieces or warnings remain.

---

## 8. Technical architecture guidance

### 8.1 First rule for coding agents: inspect the repository before choosing tools

If a code repository exists:

1. Inspect the current stack, build system, module structure, package naming, style and tests.
2. Read existing architecture and feature boundaries before changing files.
3. Reuse a suitable established stack unless there is a documented reason not to.
4. Do not silently rewrite the app into another language/framework or replace working libraries because of personal preference.
5. Before major architectural changes, write a short decision note with benefit, risk and migration plan.

If starting from an empty repository, the recommended baseline is **native Android with Kotlin and Jetpack Compose**, a local Room database, DataStore for lightweight preferences, ViewModel + unidirectional data flow for screens, and Google Play Billing for the non-consumable Pro purchase. The Android guidance recommends a local source of truth for offline-first applications and ViewModel/state-based presentation architecture. [R19, R24]

### 8.2 Logical layers

Keep the project separated by responsibility, even if it begins as a single Gradle module:

1. **Presentation:** Compose screens, navigation, view state and user events.
2. **Application/domain:** job workflows, validation, stock movements, optimization use cases, reconciliation transactions and Pro feature checks.
3. **Optimization engine:** pure Kotlin data structures and deterministic algorithms; no Android `Context`, Compose types, database, network or Billing dependencies.
4. **Persistence:** Room entities/DAOs, migrations, repositories and transaction boundaries.
5. **Import/export:** CSV parser, JSON backup schema, PDF report renderer, QR generation and share/document integration.
6. **Platform integrations:** camera/QR scanning permission, Google Play Billing and Android share/file APIs.

The domain layer must not depend directly on UI classes. Screens should render state and send events; calculations and inventory mutation should live in testable use cases.

### 8.3 Suggested data entities

Exact table design may evolve, but these domain concepts are required:

- `Job`: id, title, reference, optional customer/reference, notes, status, created/updated timestamps, active plan revision.
- `MaterialSpec`: id, display name, material family, profile/cross-section description, grade/size/finish attributes, archived flag.
- `StockOption`: id, material spec, standard length, unit/bundle price, bundle quantity, supplier reference (optional), active flag.
- `InventoryBatch`: id, material spec, stock length, quantity, location, cost basis and source metadata (optional).
- `StockPiece`: id, material spec, actual length, status, location, parent/source movement, optional cost basis and QR identity. Primarily used for individual offcuts or singled-out physical bars.
- `Part`: id, job id, material spec id, label, requested length, requested quantity, optional priority/note.
- `PlanRevision`: id, job id, engine version, saved input snapshot, settings, status, objective, creation time and totals.
- `PlanBar`: id, plan revision, source stock reference or purchase option, original length, trim, assigned part instances, cut steps and predicted remainder.
- `CutExecution`: id, plan revision, start/finish time, execution status and operator-entered notes.
- `CutStepExecution`: id, execution id, plan step id, status, actual length/variance, issue note and timestamp.
- `StockMovement`: id, movement type, source/destination stock references, length/quantity delta, job/execution reference, reason and timestamp.
- `AppSettings`: default unit, displayed fractional precision, default tool/kerf profiles, report settings and selected objective.
- `EntitlementState`: cached local view of Pro entitlement plus last verified time; authoritative purchase state must be refreshed through Google Play Billing when possible.

Use stable UUIDs or an equivalent non-sequential identifier for local entities that appear in QR labels. Do not put personal or job details into a QR payload.

### 8.4 Persistence and transactional correctness

- Room is the local source of truth for structured records.
- Any operation that creates a remnant, consumes stock and completes a job must occur in one database transaction.
- Use foreign keys or equivalent integrity checks for references.
- Add schema versioning and migrations from the first release.
- The optimizer reads a consistent snapshot. If the inventory version changes during/after planning, the UI marks the plan stale.
- Record a stock movement rather than directly mutating several counters without history.
- Any count derived from the ledger should be reconcilable from base records/movements or periodically verifiable against stored aggregate balances.
- Define and test correction/reversal semantics before adding a “change history” UI.

### 8.5 Offline-first and permissions

- No network request is required to open a job, optimize, execute, update inventory, generate a PDF or export a JSON backup.
- Billing requires Google Play services/internet at purchase/restore time; it must not be treated as a dependency of the core engine.
- Request camera permission only when the user invokes QR scanning. If denied, explain that manual ID lookup remains available.
- Use the system file picker/document APIs for import/export; avoid requesting broad storage permissions unless there is a clearly documented need.
- Do not add INTERNET permission except where required by the Play Billing/library architecture; inspect the merged manifest and SDK manifest contributions. If Billing pulls in networking permissions, disclose actual data practices accurately.
- Google Play's Data safety form and in-app privacy statement must reflect the built app and its SDKs, not intended behaviour. [R17]

### 8.6 Backup and restore implementation

The backup format is a product feature, not a debug convenience.

- JSON top-level manifest: `formatName`, `schemaVersion`, `appVersion`, `exportedAt`, `unitsPolicy`, entity counts and optional integrity checksum.
- Export all user records and required relationships, including inventory movements and job/plan snapshots.
- No transient billing tokens, private Play purchase payloads or device identifiers in the user backup.
- Import parses and validates into a temporary model first, then commits in one database transaction.
- Invalid or future unsupported schema version fails with a readable error and leaves the live database untouched.
- Merge must define duplicate-ID and conflicting-record behaviour. If this is not ready, do not implement a partial/ambiguous merge option.
- A user should be able to save a JSON backup to Downloads, Drive or another provider using Android's share/document picker without the app needing to know which provider was chosen.

### 8.7 Billing implementation

Google Play one-time products include non-consumable purchases that grant permanent benefits. Use a single non-consumable product for Pro unless a deliberate and documented monetization decision changes. [R15]

- Create the one-time product in Play Console; product ID must be kept in configuration and documented (e.g. `pro_lifetime`, subject to availability).
- Query product details from Billing; display the localized price returned by Google Play.
- Handle every purchase state explicitly, including `PENDING`, `PURCHASED`, cancelled, failed, already owned, restore and connection errors.
- Do not grant Pro on a pending transaction.
- Acknowledge the purchase in accordance with the current Billing library contract and official lifecycle docs. [R16, R20]
- Acknowledge only when purchase state is `PURCHASED`; test pending purchases using license testers.
- Test reinstall and restore on the same Google Play account, offline launch after Pro has been activated, account mismatch, cancellation and Billing service unavailable.
- Pro access should be a single entitlement policy (e.g. `isPro`) queried by use cases/UI—not scattered checks of product IDs throughout screens.
- Do not implement fake billing or a hidden “always Pro” flag in release code. For local development, use an explicit debug-only entitlement path that cannot ship in production builds.

### 8.8 Performance and reliability

- Keep optimization off the main thread.
- Provide a loading/progress state with cancel for expensive jobs.
- Test cold start and navigation on a mid-range Android device, not just an emulator with desktop-class performance.
- Do not re-run optimization on every recomposition, minor UI redraw or list scroll. Only rerun when relevant inputs/settings change or the user taps Recalculate.
- Debounce expensive validations without delaying persistence of user input.
- Use stable list keys and paginated/lazy UI for long histories.
- Handle process death at each workflow stage: job editing, optimizing, saw mode, reconciliation review, after database commit and during export.
- Avoid adding an event analytics SDK to diagnose performance in v1; use local debug logging stripped/disabled in release and reproducible test cases.

### 8.9 Android release requirement

As of the research snapshot, Google Play's policy states that **new apps and updates must target Android 16 / API level 36 or higher from 31 August 2026**, subject to the policy's exceptions and future updates. Confirm the live Play Console requirement immediately before submission; do not copy an outdated `targetSdk` from a stale template. [R21]

---

## 9. Monetization and packaging

### 9.1 Principles

- No subscription.
- No ads.
- No account requirement.
- Do not paywall the first calculation or hide whether the optimizer works.
- A single Pro purchase unlocks permanent professional workflow capability on the purchaser's Google Play account.
- Do not represent a one-time purchase as covering future cloud services; v1 has no cloud service.

### 9.2 Proposed free / Pro split (hypothesis)

Because free competitors already provide functional calculations, the free version must be useful rather than a fake demo.

**Free:**

- Unlimited standalone cut calculations subject to a sensible technical safety limit.
- Create/inspect a small number of saved jobs (proposed limit: 3 active/saved jobs; must be adjusted after hands-on competitor review).
- See the entire result, including unplaced parts and plan assumptions.
- Basic shareable plan/PDF with subtle footer, or copyable text result.
- Full example job and no advertisements.

**Pro (one-time):**

- Unlimited saved jobs and long-term job history.
- Persistent stock catalogue, inventory movement ledger and tracked offcuts.
- QR labels/scanning for tracked pieces.
- CSV import/export, full PDF reports without a footer, shop name/logo.
- Cut ticket execution and actual-vs-planned reconciliation.
- Full JSON notebook backup/restore and advanced templates.

Do not implement limits that make the free optimizer less accurate than Pro. Free and Pro should use the same engine and rules; only the workflow scale/advanced operations differ.

### 9.3 Price hypothesis

Initial testing range: **US$14.99–19.99 one-time**. This is a hypothesis, not a market-validated price. Direct competitors range from free browser optimization to paid apps/Pro unlocks; prices cannot be compared without matching feature scope. Do not commit store-copy claims to a price until the Pro boundary is final and local Play pricing is checked.

Test willingness to pay with qualified users before investing in advanced shop-ledger features. Useful evidence is a user who says what they currently use, demonstrates the workflow and chooses a stated price—not a general “sounds cool” response.

### 9.4 Value story for the paywall

The paywall should explain saved work and stock continuity:

- “Keep a searchable job book, not just one-off calculations.”
- “Track actual stock use and reuse remnants on your next job.”
- “Print QR labels and return to the same stock record later.”
- “Export full reports and back up your notebook.”

Avoid claims of guaranteed savings. Do not show fake testimonials, made-up savings counters or invented customer logos.

---

## 10. Quality, safety, privacy and failure handling

### 10.1 Measurement safety

A cut plan is a planning aid and not a substitute for checking the physical workpiece, blade/saw setup, stock condition or shop safety practices.

- Put kerf/trim assumptions where the operator can see them before cutting.
- Clearly distinguish planned dimensions from actual measurement.
- Warn if a plan is stale or any part is unplaced.
- Never let a PDF omit a warning that is visible in the app.
- If the algorithm cannot find a feasible plan under selected limits/time, say so; do not print a partial plan as complete.
- Ensure unit labels appear in every PDF/table where a dimension could be separated from the context.

### 10.2 Data safety

- Local-first by design; no customer or job details are uploaded to our servers because there is no developer server in v1.
- Do not collect or transmit job data for analytics.
- Review the permissions and merged manifest of every dependency.
- Publish a privacy policy that truthfully describes local storage, backups/sharing by the user's choice and Google Play purchase handling. The Play Data safety declaration must reflect the actual implementation. [R17]
- Do not state “we collect no data” until verifying the full SDK/manifest and Billing behaviour.

### 10.3 Required error states

Provide calm, actionable copy for at least:

- Part length invalid or unparsable.
- Quantity missing/out of range.
- Stock too short or no compatible stock.
- Unplaced parts remain.
- Optimization cancelled or failed.
- Plan stale after job/inventory/settings edit.
- Material spec mismatch.
- Duplicate import rows / invalid CSV columns.
- Export could not be created or the destination provider failed.
- Restore backup failed validation.
- Unknown QR code or record no longer exists.
- Camera permission denied.
- Billing unavailable / pending / cancelled / already owned / purchase not restored.
- Reconciliation prevented because inventory changed since the plan snapshot.
- Database migration or persistence error.

Never display raw stack traces to normal users. Keep detailed technical diagnostics only in debug builds/local logs and avoid private data in logs.

### 10.4 Recovery requirements

- An optimization exception must not destroy the input job.
- A failed PDF/export must not affect job or inventory records.
- A failed reconciliation must roll back all inventory changes.
- An invalid backup must not alter current data.
- A failed purchase restore must not erase jobs or show a destructive paywall over the user's data.
- Destructive actions have a confirmation; important records should be archived/reversed when history matters rather than hard-deleted.

---

## 11. Acceptance criteria for release

The build is not release-ready until the following can be demonstrated on a real Android device and automated tests.

### 11.1 Core workflow

- [ ] New user opens the app without an account and can create a job.
- [ ] A job can be saved, closed, reopened and edited without losing input.
- [ ] The user can enter multiple required lengths and quantities with fractional-inch values.
- [ ] The user can configure kerf and trim and see those assumptions before calculating.
- [ ] The engine returns a feasible plan or explicit unplaced-parts result; a validator independently checks the plan.
- [ ] Every source bar balances exactly in internal units: raw length equals trim + part lengths + modeled kerf + remnant.
- [ ] Material-incompatible stock never gets assigned automatically.
- [ ] Editing parts/stock/settings makes a previous plan stale and blocks execution until recalculated.
- [ ] User can start a cut ticket, complete steps and resume it after process death.
- [ ] Skipped/problem cuts remain unresolved and are not counted as good output.
- [ ] Confirming reconciliation updates the correct stock once; double-tapping does not consume it twice.
- [ ] A real measured offcut can be created, labelled, found by QR scan, then used in a second job.
- [ ] Scrap is not available for planning unless the user explicitly restores/reclassifies it.
- [ ] PDF report and in-app plan show the same dimensions, sequence and warnings.
- [ ] JSON backup round trip preserves jobs, plan history, material specs, stock, offcuts and movements.
- [ ] Invalid restore/import never partially overwrites data.
- [ ] All core workflows function in airplane mode after initial installation.

### 11.2 Monetization

- [ ] Free user can execute and inspect a complete sample/real calculation before purchase.
- [ ] Pro price is read from Google Play, not hard-coded.
- [ ] Pending purchase does not unlock Pro.
- [ ] Completed purchase unlocks Pro after acknowledgement as required by the Billing lifecycle.
- [ ] Purchase restoration works after reinstall on the same account.
- [ ] No subscription products exist in Play Console or code.
- [ ] Billing failure does not block access to existing jobs or offline functionality.

### 11.3 UI/UX

- [ ] Main actions are reachable one-handed on a common phone size.
- [ ] Interactive targets meet the 48 dp target guideline unless an evidence-based platform component already provides the required hit area. [R18]
- [ ] Critical dimensions are legible at standard font settings and with increased font size.
- [ ] Status is not conveyed by colour alone.
- [ ] All screens have loading, empty, error and stale-data states where applicable.
- [ ] Destructive actions are guarded.
- [ ] Keyboard entry and paste/import work without unexpected focus jumps or lost values.
- [ ] PDF is legible in grayscale print and on a normal letter page.

### 11.4 Performance/reliability

- [ ] Long optimization never freezes the UI thread.
- [ ] Cancellation is respected and partial result is not presented as complete.
- [ ] A baseline test corpus includes small exact cases and larger realistic jobs.
- [ ] Database migrations are tested from each released schema fixture.
- [ ] No critical crash, data loss, stock double-deduction or dimension mismatch remains open.

---

## 12. Implementation plan

Use these stages to control risk. Do not code every screen in parallel before the domain rules are settled.

### Stage 0 — Competitive and workflow verification

Before finalizing store positioning:

1. Install/test Cutter and Kerfo on Android, and test Linear Cutting in a mobile browser.
2. Record the current app versions, exact screens, free limits, paid limits and price shown in store/app.
3. Run the same test set through each competitor (fractional input, stock options, offcuts, kerf, end trim, impossible job, export, data persistence, shop-floor execution).
4. Interview or observe at least a small set of relevant U.S. users if reachable. A recommended target is 5–8 workflow walkthroughs with small shops, not a survey asking only whether the idea sounds good.
5. Confirm the strongest distinction is the plan-to-execution-to-inventory loop and that it is not already easy enough in a competitor for the target persona.
6. If no meaningful advantage is found, do not blindly proceed with a generic clone; revise the target/workflow before substantial development.

This stage can run in parallel with pure-domain algorithm spike work, but it must be completed before marketing claims and release scope are frozen.

### Stage 1 — Domain model and arithmetic proof

1. Define unit parsing and internal length representation.
2. Define material compatibility and stock balance rules.
3. Define plan result/status contract and independent validator.
4. Build the test corpus before polishing the algorithm.
5. Build sample jobs that cover feasible, infeasible, mixed stock, offcuts, kerf and trim.
6. Review every arithmetic convention in this document against implementation and document any deliberate change.

**Exit gate:** every test can prove no missing/duplicated parts, no negative stock, correct kerf/trim accounting and exact inventory conservation in integer units.

### Stage 2 — Job entry and optimizer UI

1. Home, Jobs and Create Job.
2. Part entry, fraction parser, paste/import preview.
3. Material specs, stock options and job settings.
4. Optimizer call and result screen.
5. Save plan revisions and stale-plan detection.

**Exit gate:** a user can repeatedly build and inspect plans without inventory mutation or hidden assumptions.

### Stage 3 — Inventory ledger and execution

1. Receive stock and create inventory batches/pieces.
2. Allocate stock to a planned job without decrementing it prematurely.
3. Build shop/saw mode and execution statuses.
4. Confirm actual consumption and create stock movements in one transaction.
5. Correct/reverse a mistake safely.
6. Generate, print and scan remnant QR labels.

**Exit gate:** end-to-end job A consumes stock and creates an actual remnant; job B can find and use that remnant; movement history explains the change.

### Stage 4 — Exports, backup, billing, privacy

1. PDF reports and label PDFs.
2. Versioned JSON backup/restore, including a migration strategy.
3. CSV flows and validation.
4. Google Play Billing non-consumable integration and restore tests.
5. Privacy policy/Data safety review; manifest/dependency audit.
6. Store listing assets and content claims.

**Exit gate:** backup/restore, billing and exports have automated tests and a manual test checklist; no network is needed for core work.

### Stage 5 — Release candidate

1. Test on at least one lower/mid-range Android phone and one larger-screen device/tablet or emulator.
2. Test light/dark theme, larger font and screen-reader labels for critical actions.
3. Test realistic part lists and deliberately invalid inputs.
4. Compare plan results against competitor scenarios and hand-calculated cases.
5. Verify current target API level in Play Console; as of this research snapshot it is API 36 for new apps/updates from 31 Aug 2026. [R21]
6. Test a Play internal/closed track before production.
7. Verify support email, privacy policy URL, app name, package name, listing copy and one-time product setup.

---

## 13. Instructions for future coding agents (mandatory)

Every coding agent must follow this section, even when working on a single screen or one bug.

### 13.1 Treat this document as the product source of truth

- Read this document before coding.
- If implementation details are not specified, do not invent a major product behaviour. First search this document, existing decisions and code.
- For a meaningful ambiguity, present a proposed decision with trade-offs and wait for the project owner or record an explicit decision in a new section/ADR. Do not silently change the product.
- Do not expand scope because a new library makes a feature easy.
- Do not replace the one-time purchase model with a subscription.
- Do not add sign-in, cloud sync, analytics or ads without explicit approval.

### 13.2 Inspect, plan, implement, verify

For each substantive task:

1. Inspect current files and relevant architecture.
2. Identify the required behaviour and requirements IDs from this document.
3. State which files/layers are likely to change.
4. Implement the smallest coherent change that satisfies the requirement without violating surrounding requirements.
5. Add/update unit or UI tests, including regression tests for bugs.
6. Run the relevant build/tests/lints and report actual results, including failures. Never claim tests passed if they were not run.
7. Update documentation/decision notes if a domain rule changed.
8. Summarize what changed, what did not change and what remains unverified.

### 13.3 Code quality rules

- Keep calculation logic pure and independently testable.
- No dimension/cost calculation using binary floating point as the authoritative storage.
- Do not duplicate kerf/trim logic in the renderer, PDF generator and optimizer. There must be one domain definition.
- Do not mutate inventory as a side effect of opening a screen, previewing a plan or calculating a result.
- Do not scatter Pro checks across composables; use a single entitlement/policy abstraction.
- No catch-all exception handlers that swallow errors or return a fake valid plan.
- No mock data in production state. Demo data must be explicit and removable.
- Avoid large files/functions that combine UI, database mutation, optimization and billing.
- Prefer stable, well-maintained libraries; review licence, size, manifest permissions and offline behaviour before adding a dependency.
- Do not copy competitor code, branding, screenshots, labels or proprietary content. Learn from public feature behaviour and create an original implementation.
- Do not use generative AI to fabricate test results or pretend to verify physical cutting correctness.

### 13.4 UI quality rules

- Build the entire user workflow, not a bare screen with placeholder buttons.
- Every visible control must work or be clearly marked as not available in the current stage; do not leave fake action buttons.
- Keep screens consistent in spacing, headers, button hierarchy, field labels and error treatment.
- Do not generate a generic “AI dashboard” full of gradient cards and meaningless metrics.
- Numeric entry must be tested with actual fractional inches and keyboard behaviour.
- Empty, error, loading, stale plan, no stock, unplaced part and success states are part of the feature, not optional cleanup.
- Preserve the ability to read the app while standing at a cutting station; favour clarity over decorative compactness.

### 13.5 Definition of Done for every task

A task is not complete until:

- Acceptance criteria for that task are listed and met.
- Build/lint/tests are run or the missing run is disclosed honestly.
- No unrelated files were rewritten unnecessarily.
- Error and empty states are covered.
- Data persistence and process recreation have been considered where relevant.
- The implementation conforms to this product brief or includes an explicit proposal to amend it.

### 13.6 What agents must never do

- Never claim the optimizer is exact/proven optimal unless that specific result is proven.
- Never make up performance or revenue metrics.
- Never assume a competitor does not have a feature without hands-on verification or an explicit documented source.
- Never auto-delete, merge or change physical stock records silently.
- Never turn a free/pro-lifetime product into subscriptions because it is easier to code.
- Never mark generated remnants as available stock without operator confirmation.
- Never round measurements invisibly.
- Never silently drop unplaced parts from a result or report.
- Never change public product naming without checking current store/search/trademark collision risk.

---

## 14. Product metrics and evidence thresholds

We should measure outcomes without quietly adding tracking that contradicts the privacy promise.

### 14.1 Product quality metrics

- Completion rate of the create → optimize → inspect flow, measured first in manual usability sessions and then through Play Console aggregate metrics where available.
- Number and severity of optimizer validation failures. Target: zero released cases where a plan passes validation with a missing/duplicated part or impossible stock balance.
- Inventory reconciliation correctness: no duplicate stock deduction under retries/double taps; no partial transaction.
- Backup restoration success across supported schema versions.
- User success in finding, scanning and reusing a remnant in a later job.
- User-reported trust in the plan and clarity of assumptions.

### 14.2 Business evidence to collect

Do not use installs alone as proof of business success. Track or assess:

- Store listing impressions → product-page conversion → installs, using Play Console aggregates.
- First useful plan completed, through usability testing or opt-in, privacy-reviewed measurement.
- Trial/demo users who reach the inventory execution workflow.
- One-time purchase conversion where Play Console reports it.
- Refund/review/support patterns.
- Qualitative evidence from target users: what they used before, which current product they considered, time spent on stock reconciliation, what errors cost, and what price they would actually pay.

### 14.3 Suggested decision gates (initial hypotheses, revisit with evidence)

- **Gate A — workflow fit:** at least 5 observed/recorded target-user walkthroughs. If most users already solve the plan-to-stock workflow adequately with their current tools and show no meaningful friction, revisit the niche.
- **Gate B — differentiation:** complete a written competitor task matrix; identify at least one important user outcome that LSL handles better in a reproducible test, not merely a feature that another listing omits.
- **Gate C — correctness:** no open P0 arithmetic/inventory defect; randomized small problems checked against an exact oracle/brute force where feasible.
- **Gate D — willingness to pay:** obtain feedback at the proposed one-time price from users who understand the actual Pro feature set. Prefer real purchases after an internal/closed release to informal compliments.
- **Gate E — launch quality:** no critical data-loss, purchase, restore, or double-consumption bug; all claims on store listing verified against release build.

These gates are practical risk controls, not statistically validated market thresholds. Five conversations do not make a market statistically proven; they can expose fatal workflow mismatches before a large implementation spend.

---

## 15. Known risks and mitigation

| Risk | Why it matters | Mitigation |
|---|---|---|
| Direct cut-list competition is stronger than first assumed | Cutter, Linear Cutting, Kerfo and StockCut-like web tools already cover many calculator features. | Sell an end-to-end physical stock workflow; validate on devices. Do not claim generic optimizer feature superiority. |
| The stock-ledger differentiator may also be covered | Cutter, specialized glass apps and shop-management platforms already track some offcuts or jobs. | Competitor task matrix must show what is actually easier/better for one small linear-stock shop. If no gap appears, change the niche before release. |
| New apps in this category may be AI-assisted clones with little uptake | A listing and a price do not prove demand. | Do not use new apps' low download counts as evidence of the market. Anchor demand on mature categories, real workflows and direct users. |
| One-time purchase produces one-time revenue | New features/support continue to cost time but don't create subscription revenue. | Keep offline/local-first, no cloud operating cost; charge enough for durable Pro value; avoid a feature roadmap that requires ongoing expensive services. |
| Physical stock data is costly to maintain | Users may not consistently record every cut/offcut. | Minimize steps at the saw, support batch receipt, make correction easy, use labels, never overcomplicate warehouse taxonomy. Validate this behaviour in real sessions. |
| Incorrect cut arithmetic can waste material | Wrong cut/kerf model can destroy customer material. | Integer units, independent validator, independent test oracle and explicit configuration; don't market certification. |
| Local data loss | No cloud account means the user owns backup responsibility. | Prominent export/restore, versioned backup, gentle backup reminders, migration tests and clear privacy copy. |
| QR label cannot resolve on a new install without restore | QR contains only local ID. | Explain local nature on label/help and always include human-readable data. Encourage JSON backup. |
| One-device limitation may exclude multi-user shops | Work may be planned by an owner and cut by another person. | Start with a single-device/single-station persona; do not imply team sync. Use PDF cut tickets for passing work to another person. Evaluate cloud collaboration only with explicit evidence and a separate business decision. |
| Name collision | “StockCut” already identifies a cut-planning web tool; “CutLedger” is a current iOS listing. | Use internal codename only until live store, web, domain and trademark screening is complete. Do not reuse competitor names/icons/phrases. |

---

## 16. Naming and public positioning

The name is not settled. “StockCut” has a live web product in the same functional category, and “CutLedger” is used by an iOS length-planning app. Avoid using either as the public Play listing name. [R6, R12]

For now use **Linear Shop Ledger (LSL)** only as an internal project codename. Before selecting the public brand:

1. Search Google Play and Apple App Store for exact and similar names.
2. Search the web and available domains.
3. Search relevant U.S. trademark records and, if the business depends on the brand, get qualified legal advice.
4. Avoid confusing similarity to existing cutting/stock products.
5. Check store listing title length, readability and search intent, but do not stuff keywords unnaturally.

Do not treat a search engine's failure to show a mark as evidence that a name is legally available.

### Positioning draft (not approved store copy)

> A practical cut-ticket and stock notebook for small shops that cut bars, tubes, pipe and profiles. Plan material use, follow a clear cutting sequence, record actual leftovers and bring them into the next job. Works offline; no account or subscription.

Every clause must be checked against the shipping build.

---

## 17. Open decisions register

These decisions must be resolved explicitly; coding agents must not invent answers silently.

| ID | Decision | Current recommendation | Evidence needed / owner |
|---|---|---|---|
| D-001 | Final public name | Keep internal codename LSL. Do not publish as StockCut or CutLedger. | Fresh store/web/domain/trademark screening before release. |
| D-002 | Initial specialty | Small linear-stock fabrication shops; start with steel/aluminum tube/profile and common bar stock. | Competitor walkthroughs and 5–8 target-user sessions. |
| D-003 | Optimizer guarantee | Only claim proof when the solver can prove it. Otherwise show “best plan found.” | Algorithm design and independent tests. |
| D-004 | Exact optimization method | Keep behind `OptimizationEngine` interface; evaluate solver options against test corpus and performance target. | Algorithm spike and license/dependency review. |
| D-005 | Stock compatibility fields | Define the minimum profile/grade/size/finish fields that prevent unsafe mixing without making entry burdensome. | Target-user feedback. |
| D-006 | Kerf defaults | No universal default; user-configured tool/profile or explicit per-job value. | Practical benchmark with target saw processes. |
| D-007 | Angled cuts | Exclude from MVP unless initial workflow research proves essential. | Competitor task matrix. |
| D-008 | Free saved-job limit | Candidate: 3 active jobs, while preserving full calculator quality. | Compare direct competitors and test conversion. |
| D-009 | Pro price | Candidate range $14.99–19.99 once. | Target-user feedback and actual purchase data. |
| D-010 | QR label paper format | Start with standard U.S. Letter PDF, one or multiple labels/page. | Print tests on ordinary printers and real labels. |
| D-011 | Multi-device sharing | Out of scope for v1; PDF/JSON handoff only. | Revisit only if customer evidence makes single-device use unviable. |
| D-012 | Analytics | None from developer SDK in v1. Use Play Console aggregates and direct research. | Explicit privacy review if a later change is proposed. |
| D-013 | Release API target | Current snapshot says API 36 for new apps/updates from 31 Aug 2026. | Verify live Play Console requirements before release. |

---

## 18. References and evidence register

All URLs were checked for this research snapshot on **23 October 2026** unless the provider page itself shows a different update date. Store data, prices, ratings and feature descriptions may change. Use this list for repeat verification, not as permanent truth.

**[R1] Cutter — Cut Optimizer, Google Play** — direct linear-stock competitor; listed features, visible rating/review/download range and updated date.  
https://play.google.com/store/apps/details?id=com.embarcadero.OptimizaCorte

**[R2] Linear Cutting, product site** — free browser optimizer with multiple strategies, stock options, offcuts, plan result and export flows.  
https://linearcutting.com/

**[R3] Linear Cutting pricing** — free-tier limits and the developer's description of what is free or paid.  
https://linearcutting.com/pricing/

**[R4] Kerfo: Cut List Optimizer, Google Play** — new Android product; listed 1D/2D-related features, local operation and one-time Pro approach.  
https://play.google.com/store/apps/details?id=com.cutlist.optimizer

**[R5] Kerfo, AppBrain profile** — third-party install estimate and listing age. Estimates are not official Google Play analytics.  
https://www.appbrain.com/app/kerfo-cut-list-optimizer/com.cutlist.optimizer

**[R6] CutLedger: Length Planner, Apple App Store** — current use of the exact name and product description for a one-time iOS straight-length planner.  
https://apps.apple.com/us/app/cutledger-length-planner/id6814370210

**[R7] GLASS & ACRYLIC CUT OPTIMIZER, Google Play** — specialty app listing describing remnants, labels, costing, jobs and one-time Pro.  
https://play.google.com/store/apps/details?id=com.glassacrylic.cutoptimizer

**[R8] GLASS & ACRYLIC CUT OPTIMIZER, AppBrain** — third-party estimate of very early installs and availability date.  
https://www.appbrain.com/app/glass-acrylic-cut-optimizer/com.glassacrylic.cutoptimizer

**[R9] Reddit: “1D cut list and inventory software suggestions?”** — anecdotal example of a small fabrication shop asking for both cut optimization and inventory control. Low engagement; not statistically representative.  
https://www.reddit.com/r/fabrication/comments/1gmqfjg/1d_cut_list_and_inventory_software_suggestions/

**[R10] Fabricatr — fabrication management website** — vendor-described materials/stock-on-hand and cutting-station workflow. This shows that a vendor offers this workflow; it does not independently prove market size.  
https://fabricatr.co/

**[R11] Chrome-Stats: Cutter reviews** — third-party summary of rating distribution and complaint themes such as ads/monetization. Treat as a review-sampling aid, not a neutral controlled research study.  
https://chrome-stats.com/d/com.embarcadero.OptimizaCorte/reviews

**[R12] StockCut, web application** — existing same-name local-first sheet/linear cut planning tool; naming/discoverability collision.  
https://stockcut.ymirtool.com/

**[R13] Sawvy — Cut List Optimizer, Google Play** — offline, no account/ads, step-by-step cuts, offcut management, CSV/PDF and one-time Pro.  
https://play.google.com/store/apps/details?id=com.daveo42.sawvy

**[R14] CutList Optimizer, Google Play** — mature panel-cutting category app, visible download/review bands and feature set.  
https://play.google.com/store/apps/details?id=com.cutlistoptimizer

**[R15] Android Developers: One-time products** — official distinction between consumable and non-consumable one-time purchases.  
https://developer.android.com/google/play/billing/one-time-products?hl=en

**[R16] Android Developers: One-time purchase lifecycle** — official purchase state and acknowledgement lifecycle.  
https://developer.android.com/google/play/billing/lifecycle/one-time

**[R17] Google Play Help: Data safety** — developer obligations to declare actual app data handling.  
https://support.google.com/googleplay/android-developer/answer/10787469?hl=en-en

**[R18] Android Developers: Jetpack Compose accessibility** — touch-target guidance (at least 48 dp for interactive controls).  
https://developer.android.com/codelabs/jetpack-compose-accessibility

**[R19] Android Developers: Offline-first architecture** — local source of truth, local data source and offline behaviour.  
https://developer.android.com/topic/architecture/data-layer/offline-first

**[R20] Android Developers: Integrate Google Play Billing** — purchase state/acknowledgement guidance; confirm the current version before implementation.  
https://developer.android.com/google/play/billing/integrate

**[R21] Google Play Console Help: Target API level requirements** — policy snapshot requiring Android 16/API 36 for new apps and updates from 31 August 2026. Verify again immediately before submission.  
https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-EN

**[R22] EveryPiece: Cutting Optimizer, AppBrain** — an additional new listing that claims multiple cutting-material categories; early installs are too low to prove market success but show competition is appearing quickly.  
https://www.appbrain.com/app/everypiece-cutting-optimizer/com.everycutstudio.everypiece

**[R23] GLASS & ACRYLIC CUT OPTIMIZER developer page** — detailed scope and privacy claims from its developer; treat those as developer statements.  
https://saasmaster.net/extensions/glass-acrylic-cut-optimizer

**[R24] Android Developers: UI layer architecture** — ViewModel, state holders and unidirectional data flow recommendations.  
https://developer.android.com/topic/architecture/ui-layer

---

## 19. Final decision

Proceed with **Linear Shop Ledger** as the internal project definition, with the public name undecided.

Do **not** proceed as a generic “StockCut” clone. The researched market already contains a mature linear optimizer, a capable free browser optimizer, new Android entrants with broad feature lists, an existing StockCut-branded web tool, and an iOS app called CutLedger. Our reason to build is the more complete **job → physical stock → cut execution → actual remnant → next job** loop, delivered as a simple offline-first Android tool with a one-time purchase.

The product is worth prototyping because the workflow is concrete and technically testable, and public examples show that cut planning and stock tracking are existing software needs. It is not yet proven that enough U.S. small shops will pay for this exact implementation. The correct path is to build the arithmetic/ledger core, complete hands-on competitor benchmarking and a small number of real workflow walkthroughs, and only then freeze public positioning and commit to the full release. If those tests find no meaningful advantage over current tools, change the product before spending heavily on polishing a clone.
