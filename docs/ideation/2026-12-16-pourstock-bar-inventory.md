# PourStock: Bar Inventory — proposal

**Date:** 2026-12-16  
**Slug:** `pourstock-bar-inventory`  
**Application ID:** `com.gexetr.pourstockbarinventory`  
**Plans:** `docs/ideation/plans/pourstock-bar-inventory.{economics,differentiators,naming}.json`

## Decision input

**Category and job.** An independent bar or restaurant bar manager counts every open and closed bottle on one phone after closing, turns the count into usage variance and pour cost from the bar's own recipes, and hands the owner or supplier a restock order and variance sheet — without an account, a sync server or a monthly subscription.

**Paying user, unit, price and moment.** The paying user is the owner, bar manager or head bartender of an independent bar, pub, restaurant bar or small cocktail bar (typically one to three locations, 50–400 bottles on the shelf). The paid unit is a permanent one-time unlock for unlimited bars, unlimited bottle items, unlimited stock counts, partial-bottle level entry, recipe pour-cost and count-to-count variance, CSV import/export, PDF/CSV variance and restock-order reports, and local backup. Price: **$19.99**. Payment is taken after the manager sets up one bar and completes a first stock count for free, when saving a second count to see variance, adding unlimited bottles or recipes, or exporting the variance/restock sheet.

**Wedge, in one sentence.** PourStock is an offline one-phone bar stock-count workbook that counts partial bottles by discrete fill level, computes recipe pour-cost and count-to-count usage variance, and shares a variance sheet plus restock order through Android share — with no account, no sync server, no barcode hardware and no monthly fee.

## Market evidence

All measurements below were run from the repository root on 2026-12-16. The relevance-guard verdict is reported but not treated as evidence; the visible cards were hand-classified.

**Shelf screen and hand-classified job share (MEASURED).** `node scripts/scan-titles.mjs --query "bar inventory app"` returned `verdict=candidate guard=on-topic (23/30, share 0.77) visible=30`. Hand classification of the 30 visible cards finds **12/30 (0.40)** strict bar-inventory titles — *Partender – Fast Bar Inventory, Backbar, Bar Patrol Inventory App, Bar Inventory Recipes TareFlow, BarSense: Liquor Inventory, Bar Inventory System, Barventory - Bar Inventory, Barventory, BarTally Bar Inventory, BarVault: Home Bar Inventory, Barlord - Bar Inventory App, Bar Stock Manager* — and **13/30 (0.43)** including the adjacent restaurant-inventory app *RestoSuite Inventory*. The guard's 0.77 overstates the job share because generic inventory apps contain both tokens: the remaining cards are generic inventory/POS products (*Zoho Inventory, BoxHero, Zobaze POS, Barcode Inventory Management, Stock Count*), a cocktail recipe app (*My Cocktail Bar*), a cocktail companion (*BarBack*) and a whiskey-collection app (*BarShelf*); three cards render only the title `info` (`com.osamsoftware.barscan`, `com.stokcep.stokcep`, `com.logion.mybar`), at least one with a bar-inventory package name.

**Shelf verdict: `pocket` (with long-tail dilution).** The top of the shelf is on-job and carries proven demand and a weak mid-tier, while the tail is diluted by generic inventory tools. The second query `bar management inventory` also returned `verdict=candidate guard=on-topic (25/30, share 0.83)` and surfaced the same top bar-inventory cards. Broader/narrower phrasings (`bar inventory`, `liquor inventory`, `bar inventory count`, `liquor stock count`, `bar stocktake`) returned `dead-zone` because their visible pages mix many unrated bar tools with off-job liquor-store listings, generic stock counters and barcode scanners; that is a discovery caveat recorded below, not the basis of the pick. The demand conclusion rests on the rated on-job incumbents, not on shelf emptiness.

**Top enriched cards (MEASURED).** `node scripts/enrich-market.mjs --query "bar inventory app" --query "bar inventory" --top 8 --concurrency 3` and `node scripts/enrich-market.mjs --query "bar management inventory" --top 8 --concurrency 3`:

| App | Rating | Reviews | Installs | Ads / IAP | Price |
|---|---:|---:|---|---|---|
| `com.partender.android` — Partender – Fast Bar Inventory | 4.1★ | 342 | **100K+** | no / no | free |
| `com.osamsoftware.barscan` — BarScan: Bar Inventory | unrated | — | 100+ | no / yes | free |
| `com.backbar` — Backbar | **3.3★** | 105 | **10K+** | no / no | free |
| `com.barpatrol.mobile` — Bar Patrol Inventory App | **2.2★** | 36 | **5K+** | no / no | free |
| `com.kineticbev.tareflow` — Bar Inventory Recipes TareFlow | unrated | — | 1K+ | no / yes | free |
| `com.sotodynamicsllc.barsense` — BarSense: Liquor Inventory | unrated | — | 0+ | no / no | free |
| `com.onrender.bar_inventory_system` — Bar Inventory System | unrated | — | 100+ | no / no | free |
| `com.barventory.pro` — Barventory - Bar Inventory | unrated | — | 10+ | no / no | free |

Money on display: the top 3 on-job rated apps account for **483 exact reviews** (342 + 105 + 36) across 100K+, 10K+ and 5K+ install buckets; 2 of the 8 enriched cards declare IAP; 0 of 8 declare ads. Store badges show free downloads, while a sampled review of Bar Patrol names a **$60 a month** fee, so the shelf's money is B2B/off-store (labelled MEASURED for the quote, INFERRED for the category-wide pricing model). The reachable pocket is the weak mid-tier — Backbar at 3.3★ / 10K+ and Bar Patrol at 2.2★ / 5K+ — not the 4.1★ 100K+ leader.

**Weak-incumbent complaints (MEASURED).** `node scripts/scan-complaints.mjs --query "bar inventory app" --top 5 --concurrency 2` returned 15 reviews / 5 critical; `--query "bar management inventory" --top 6 --concurrency 2` returned 18 reviews / 9 critical; an explicit package read (`--package com.backbar --package com.barpatrol.mobile`) returned 6 reviews / 2 critical (a `--package com.barscan` probe hit HTTP 404). Verbatim texts that name the opening:

- **Bar Patrol** (`com.barpatrol.mobile`, 2.2★, 5K+): sampled 1★ — *"$60 a month, I guess you get what you pay for. Barpatrol has shoddy backend servers or junk coding. We are switching to a different service. Every inv…"* (classified `data-loss`).
- **Backbar** (`com.backbar`, 3.3★, 10K+): sampled 2★ — *"I have found a problem which is now a deal breaker for me. I completed my second full inventory, but the \"total\" for some of the items are way off. I…"*
- **Barcode Inventory Management** (`com.scangine.barcodeinventorymanagement`, 2.7★, 10K+): sampled 1★ — *"Barcode scanner doesn't focus, on Samsung Galaxy that other scanners can read barcode. No product import/export to csv. Barcode generator form unclear"*; another 1★ — *"Cant open csv file and inventory list dissapeared."*
- **Inventory Management** (`com.zure.stockzure`, 4.1★, 10K+): sampled 1★ — *"Disappointing. Very focussed on the use of bar codes and related hardware and software. Possibly misleading or misunderstood the use of this app."*; another 1★ — *"I would of been nice to know I was using a trail before I put all the effort in to inventory my stock now I have to find a different app 4 days later…"*
- **nl.industrialit.whousemanagement** (`3.6★`, 100K+): sampled 1★ — *"everything is good except no offline. you have to have a connection to be able to use this program."*; another 1★ — *"once I spent lots of time imputting data, I then was told it isn't free."*

The complaint vocabulary is accuracy, missing feature, paywall, data-loss, offline, broken, confusing UI. The strongest pain is not that counting is absent; it is that the reachable incumbents are server-bound, subscription-priced, hardware-focused or wrong on totals — exactly the surfaces a local, one-time phone workbook can make reliable.

**Screened and refused this run (revenue reasons).** Other queries in the food-service / hospitality / event-operations brief were screened with `scan-market.mjs` / `scan-titles.mjs` / `enrich-market.mjs` on 2026-12-16 and refused before this pick:

| Candidate shelf | Shelf finding | Revenue reason refused |
|---|---|---|
| `restaurant temperature log` / `fridge temperature log` / `freezer temperature log` / `food temperature log` | guard `candidate` (`restaurant temperature log`: 14/30 rated, 12 weak, median 3.55; guard `partial` 13/30 share 0.43) but the visible list mixes unrated HACCP log apps (Food Temp Log, HACCP Food Temperature Log, ChillCheck, Cheflog, Fridge Temps) with rated hardware-probe thermometer apps (MEATER 4.3★, PROBE TEMP 1.9★, Meat°it 3.4★, ChefsTemp 3.5★), consumer fever logs and restaurant POS/ordering apps | Money on the rated shelf belongs to thermometers and consumer utilities, while the HACCP log cards are unrated; the top ranked apps answer a different job. A prior proposal (`2026-10-01-accountable-service-records.md`) recorded the same refusal for `food safety temperature log`. |
| `HACCP app`, `HACCP checklist`, `food safety log` | `dead-zone` (1/10, 4/29, 10/29 rated) | Unrated-only shelves are failure evidence, not vacancy. |
| `kitchen temperature log` | guard `candidate` but `partial` and dominated by phone-temperature monitors and HACCP apps with 10+ installs | Polluted shelf; top rated apps answer a different job (phone temperature), and the on-job log apps are unrated. |
| `catering production planning`, `bakery production planner`, `menu costing` | `dead-zone` / `mixed` | No rated on-job pocket with money on display. |
| `event run of show` | `mixed`; top enriched cards are event planners, ticket/event apps and unrated run-of-show utilities | Rated money serves general event planning/ticketing, not run-of-show production timelines for a paying event operator. |
| `food safety checklist` | `candidate` (12/28 rated, 7 weak, median 4.10); top enriched cards are enterprise audit/compliance platforms — GoAudits 3.9★/769 reviews/100K+, ComplianceMate 4.6★/77/5K+, Food Safety Standard 3.9★/142/10K+, plus unrated Check65 (10K+) and Food Safety App HACCP (1K+, IAP) | A real pocket exists, but the accessible rated buyer is the enterprise compliance customer; the independent-operator wedge competes with entrenched account platforms, and the adjacent temperature-log shelf is unrated. Kept as a lower-priority backup only. |
| `restaurant opening checklist` / `restaurant checklist` | `candidate` (`restaurant opening checklist`: 8/13 rated, 6 weak, median 3.80; `restaurant checklist`: 8/11 guard on-topic) but the visible pages are dominated by reservation/POS/ordering/booking apps (OpenTable, Yelp, QuickMastro POS, Order-Taking App), with only one unrated opening-checklist card (Cafe Open & Close Checklist) | Rated money answers reservations and POS, not an opening/closing checklist; the on-job checklist card is unrated. |

No overlap with the already-queued jobs: `placard-menu-price-cards` (menu price cards/placards), `market-day-book` (market trader ledger), `kettlepath-beer-brewing` (homebrew recipes), `dosefold-clinic-log` (GLP-1 clinic log), `crewday` (crew scheduling) and `flightpar-golf-league` (golf league season). `registry/apps.json` identities (`id`/`name`/`idea` only) contain no bar or beverage inventory job, and no bar-inventory plan exists under `docs/ideation/plans/`.

## Revenue model and alternatives

**Chosen archetype: `purchase_led_single_unlock`.** The job is one durable local capability bought once by a bar operator and reused across every weekly or monthly stock count; the shelf's incumbents visibly charge a monthly B2B fee (a sampled Bar Patrol review names $60/month), making a one-time unlock a direct value proposition. Required capability: `billing` (`capabilities.json` must enable `billing`). Server required: **no**; serving cost **$0** (no backend, no API, on-device data, local PDF/CSV export).

**Revenue arithmetic, division shown.**

| Line | Amount |
|---|---|
| Price (one-time unlock) | **$19.99** |
| Play service fee (assumed 15% small-developer tier) | **−$3.00** (`$19.99 × 0.15 = $2.9985`) |
| **Net per sale** | **$16.99** (`$19.99 − $2.9985 = $16.9915`) |
| Serving cost (server/API) | **$0** — on-device ledger and local PDF/CSV export; no account backend |
| Monthly net target | **$200** |
| **Sales per month needed** | **12** (`ceil($200 ÷ $16.99) = ceil(11.77) = 12`) |
| Net at 12 sales/month | `12 × $16.99 = $203.88` |

Before any applicable sales tax/VAT remitted by Play. UNVERIFIED: the account's exact Play fee tier/tax treatment; the 15% assumption follows the Dark Factory's existing small-developer arithmetic and must be confirmed in Console.

**Rejected alternatives (revenue terms).**

- **`purchase_led_repeat_sales`** — rejected because the bottle library, counts, recipes and variance history are durable local records with no honest recurring consumable to resell; inventing credits or a server to create repeat sales would add a cost this price point cannot carry, and the job's value is a one-time tool, not a stream of content.
- **`ads_led_utility`** — rejected because stock counting is precise, deliberate work done at closing in a dim bar; a banner or interstitial over a count screen invites mistaps and corrupts the one number the user came for, and 0 of the 8 enriched cards on the `bar inventory app` result declare ads while the incumbents monetize through B2B subscriptions/off-store fees, showing the audience is willing to pay directly rather than tolerate ads.
- **`purchase_only_no_ads`** — rejected because paid-upfront has no discovery funnel, and every top on-job incumbent is free to download; a free first count with a one-time unlock tests conversion at the moment the manager wants variance or a restock order.
- **Subscription** — banned outright by Dark Factory rule (`.cursor/rules/ideation-gate.mdc`); recurring entitlement also does not fit an offline phone workbook the bar buys once.

## Demand evidence

| Claim | Label | Evidence |
|---|---|---|
| `bar inventory app` screen returns `candidate` with guard `on-topic` 23/30 (0.77) over 30 visible cards. | MEASURED | `node scripts/scan-titles.mjs --query "bar inventory app"` (2026-12-16). |
| Hand-classified on-job share is 12/30 strict (0.40) and 13/30 including adjacent restaurant inventory (0.43); the guard's 0.77 overstates it because generic inventory cards share both tokens. | MEASURED | Hand classification of the 30 titles printed by `node scripts/scan-titles.mjs --query "bar inventory app"` on 2026-12-16; the 12 strict titles are named in `#market-evidence`. |
| Top 8 enriched bar-inventory cards are on-job; Partender is 4.1★ / 342 reviews / 100K+, Backbar 3.3★ / 105 / 10K+, Bar Patrol 2.2★ / 36 / 5K+; 2 of 8 declare IAP, 0 declare ads. | MEASURED | `node scripts/enrich-market.mjs --query "bar inventory app" --query "bar inventory" --top 8 --concurrency 3`; `node scripts/enrich-market.mjs --query "bar management inventory" --top 8 --concurrency 3`. |
| A sampled Bar Patrol review names a $60/month fee and shoddy backend servers; Backbar reports wrong totals after a second full inventory. | MEASURED | `node scripts/scan-complaints.mjs --query "bar inventory app" --top 5 --concurrency 2`; `--query "bar management inventory" --top 6 --concurrency 2`; explicit `--package com.backbar --package com.barpatrol.mobile`. |
| The complaint sample for `bar management inventory` is 18 reviews / 9 critical with accuracy, missing-feature and paywall each at 2/9; the `bar inventory app` sample is 15 reviews / 5 critical; the explicit Backbar/Bar Patrol sample is 6 reviews / 2 critical. | MEASURED | `node scripts/scan-complaints.mjs --query "bar management inventory" --top 6 --concurrency 2`, `--query "bar inventory app" --top 5 --concurrency 2`, and `--package com.backbar --package com.barpatrol.mobile --package com.barscan`. |
| Online/connected incumbents fail on data retention, offline use and totals accuracy, which an offline local count workbook can fix. | INFERRED | From the measured review quotes above; no shipped PourStock test exists yet. |
| A $19.99 one-time unlock converts at 12 sales/month. | UNVERIFIED | No live listing or conversion test exists; inferred from the measured $60/month incumbent complaint and the shelf's reachable weak tier. |

## Promise contract

All promises start `deferred`; the gate-ready file is [`plans/pourstock-bar-inventory.differentiators.json`](plans/pourstock-bar-inventory.differentiators.json). Job coverage: **before** → `import-bottle-library` (`data_in`, core); **during** → `count-bottles-by-level` (`core_operation`, core); **after** → `variance-and-order-export` (`data_out`, core), with `local-ledger-durability` (`durability`, supporting) also in `after`.

| id | weight | jobStage | depthFamily | promise |
|---|---|---|---|---|
| `import-bottle-library` | core | before | `data_in` | Import the bar's bottle list and unit costs from CSV or pasted spreadsheet text, or an editable template, instead of retyping into a portal or scanning bottles with hardware. |
| `count-bottles-by-level` | core | during | `core_operation` | Count each bottle in a searchable list by discrete fill level (full, three-quarter, half, quarter, empty) with one tap and undo, updating on-hand value from cost and size with no scale or scanner. |
| `variance-and-order-export` | core | after | `data_out` | Compare this count with the previous count and recipe usage to show usage variance and pour cost, then share a PDF/CSV variance sheet and restock order list through Android share and save to a chosen folder. |
| `local-ledger-durability` | supporting | after | `durability` | Keep the bottle library, counts, recipes and variance history on-device with Android backup/restore rules, an undoable count step and a manual backup file, so a lost connection or mistap does not erase months of stock history. |

The connective handoff floor is carried by `import-bottle-library` (`ACTION_OPEN_DOCUMENT` / `ClipboardManager` / `ACTION_GET_CONTENT`), `variance-and-order-export` (`PdfDocument`, `FileProvider`, `ACTION_SEND`, `ACTION_CREATE_DOCUMENT`) and `local-ledger-durability` (`dataExtractionRules` / `fullBackupContent`); a deferred promise has no proof field until it ships.

## Naming

Gate-ready file: [`plans/pourstock-bar-inventory.naming.json`](plans/pourstock-bar-inventory.naming.json). **Chosen title: `PourStock: Bar Inventory`** (`carrier_job_noun`, **90/100**, no dimension below 4.0). The field of five scored candidates spans four archetypes:

| Candidate | Archetype | Score | Note |
|---|---|---:|---|
| **PourStock: Bar Inventory** | carrier_job_noun | **90** | Chosen: PourStock says pouring/stock while Bar Inventory names the measured job; 24 chars in en-US with 6 slack. |
| PourLedger | compound | 84.5 | Compact ledger name, but drops the explicit bar-inventory job phrase from the title. |
| BottleCount | descriptive | 77.5 | Clear action and radio test, but weak distinctiveness and no brand or occupancy headroom. |
| LastCall | evocative | 72.5 | Evokes the bar trade clearly, but describes the end of service rather than stock counting. |
| Bar Inventory | descriptive | 67.5 | Negative control: the generic category phrase spends the title on the head term the category leader and search shelf already own. |

Rejected: **Bar Inventory** (negative control and generic category phrase with no distinctiveness), **BottleCount** (descriptive job verb but no ownable carrier), **LastCall** (evocative bar phrase with weak searchability and no inventory job noun), **PourLedger** (strong compound but omits the explicit bar-inventory search phrase). Localized titles: `en-US` `PourStock: Bar Inventory` is 24 characters (6 slack); `ru-RU` `PourStock: Учёт бара` is 20 characters (10 slack), both inside Play's 30-character cap with at least 5 characters of slack. Collision check: **UNVERIFIED** — no exact Play title search or trademark-register search was run.

## Build honesty

INFERRED estimate: **30–45 agent hours** for the local domain model (bars, bottles with size/cost/menu price, recipes, count sessions, discrete fill levels), CSV/clipboard import and an editable bottle template, the searchable Level Dial count screen with undo, recipe pour-cost and count-to-count usage variance engine with unit tests, PDF/CSV variance and restock-order export through `PdfDocument`/`FileProvider`/`ACTION_SEND`, local backup/restore rules plus manual backup file, Play Billing one-time unlock, settings, en-US/ru-RU localisation and a device journey. **No server required**; serving cost $0. Estimate is information only, never a selection or kill criterion.

## Permissions and capabilities

- **Capabilities required:** `billing` only (one-time in-app unlock); no `ads`, no backend service, no paid API.
- **Permissions:** no dangerous runtime permissions are requested. Play Billing declares the billing permission and uses network access for purchase/restore; `FileProvider` is declared for sharing exported files. No camera, microphone, location, contacts/calendar, motion-sensor or notification permission is used. Barcode hardware and connected scales are deliberately not required.
- **Data safety:** bottle lists, counts, recipes and backups stay on the device; nothing is transmitted off the device by PourStock itself, while Play Billing's own purchase data flow must be declared truthfully on the Data safety form.

## Device capabilities

Each capability is answered `used` or `not used`; a `used` line names the API and what the job loses without it.

- camera: not used — the count is manual fill-level entry in a searchable bottle list; no bottle photograph or barcode scan is part of v1, and avoiding the camera avoids a runtime permission and the unreliable bottle-barcode dependency the shelf complaints name.
- photo picker / gallery: not used — no photo enters the stock ledger; bottle lists are imported as CSV or pasted text.
- media playback or capture: not used — no video, audio or media capture is part of counting stock.
- microphone: not used — all counts, costs and recipes are entered by tap or keyboard; no voice capture.
- location: not used — a bar is a named local profile, not a GPS location, and no count depends on positioning.
- motion sensors: not used — no pour-measuring or tilt sensing; a phone sensor cannot weigh a bottle reliably.
- contacts / calendar: not used — suppliers and staff are not read from the address book or calendar; the restock order is shared as a generated file.
- notifications / reminder: not used — v1 keeps the count cadence inside the app and avoids adding a runtime notification permission for a closing-time task the manager starts deliberately.
- home-screen widget: not used — there is no safe partial count entry from a launcher widget, and a widget exposing stock values would leak the bar's inventory on the home screen.
- share / export: used — `PdfDocument` for the variance sheet and restock order list plus `FileProvider` and `ACTION_SEND`; without it the manager cannot send the count, variance or supplier order off the phone. Manifest permission: none.
- Bluetooth / USB: not used — no connected scale, barcode scanner or POS hardware is paired; manual count is the point of the app.
- files / SAF: used — `ACTION_OPEN_DOCUMENT` to import a CSV bottle/price list and `ACTION_CREATE_DOCUMENT` to save a backup or variance CSV to a user-chosen folder; without it the manager retypes every bottle and cannot keep a durable off-app backup. Manifest permission: none.

## Visual direction

The mark is a slot-owned **bottle-level ring** glyph — a bottle silhouette whose lower portion is a measured fill arc with a single brass tick at the partial line — on a back-bar night palette of charcoal-walnut, bottle-green, aged brass, cream and one amber accent. The slot-owned component is a **Level Dial row**: a bottle line with a five-step fill gauge (full, ¾, ½, ¼, empty) and a live on-hand value chip, replacing stock text fields and default Material cards.

## Kill criteria

Three finite numbers, encoded in `pourstock-bar-inventory.economics.json`: **60 days**, **300 installs**, **$200 revenue**. Read at the 60-day window; missing any one is a `MISSED` verdict and the slot is archived with the reason.

## Honest unknowns

- Willingness of independent bars to pay $19.99 one-time versus using a free spreadsheet or an existing B2B platform their distributor provides; the $60/month quote is one sampled review, not a price survey.
- Whether the shelf's free-download incumbents (Partender, Backbar) monetize through subs/enterprise accounts; their store pages show free with no IAP, so the competitive price point for a one-time unlock is inferred rather than measured.
- Whether 300 installs and 12 net sales/month are reachable with no paid acquisition channel; the shelf exposes badges and installs, not conversion or revenue, and narrower queries (`bar inventory count`, `liquor inventory`) returned dead-zone pages.
- Whether bottle-level counting by discrete fractions matches real bar practice across spirits, wine and draft lines without a connected scale, and whether recipe pour-cost coverage is enough for bars that do not maintain recipes.
- No title or trademark clearance for PourStock has been run.
- Russian-locale discoverability of the Latin carrier and the naturalness of `Учёт бара` need native review.

## Falsifier

The proposal flips to **FAIL** if a direct Play title/enrichment/complaint read finds a reachable 10K+ bar-inventory app that already delivers offline one-phone partial-bottle counting with CSV import, recipe pour-cost and count-to-count variance, and a share/export restock report without an account or subscription — or if the post-release reading misses the thresholds (under 300 installs or under $200 revenue at 60 days). A trademark/title collision on PourStock would flip the naming contract, not the job.

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| `bar inventory app` shelf returns `candidate` with guard `on-topic` 23/30 (0.77) over 30 visible cards. | MEASURED | `node scripts/scan-titles.mjs --query "bar inventory app"`, output observed 2026-12-16. |
| Hand-classified job share is 12/30 strict (0.40) and 13/30 including adjacent restaurant inventory (0.43). | MEASURED | Hand classification of the 30 titles printed by `node scripts/scan-titles.mjs --query "bar inventory app"` on 2026-12-16; the 12 strict titles are named in `#market-evidence`. |
| `bar management inventory` returns `candidate` with guard `on-topic` 25/30 (0.83). | MEASURED | `node scripts/scan-titles.mjs --query "bar management inventory"`. |
| Top enriched cards: Partender 4.1★/342 reviews/100K+; Backbar 3.3★/105/10K+; Bar Patrol 2.2★/36/5K+; 2/8 IAP, 0/8 ads. | MEASURED | `node scripts/enrich-market.mjs --query "bar inventory app" --query "bar inventory" --top 8 --concurrency 3`; `--query "bar management inventory" --top 8 --concurrency 3`. |
| A sampled Bar Patrol review names a $60/month fee and shoddy backend servers; Backbar reports wrong totals after a second full inventory. | MEASURED | `node scripts/scan-complaints.mjs --query "bar inventory app" --top 5 --concurrency 2`; `--query "bar management inventory" --top 6 --concurrency 2`. |
| The `bar management inventory` complaint sample is 18 reviews / 9 critical; `bar inventory app` sample is 15 reviews / 5 critical; the explicit Backbar/Bar Patrol sample is 6 reviews / 2 critical. | MEASURED | `node scripts/scan-complaints.mjs --query "bar management inventory" --top 6 --concurrency 2`; `--query "bar inventory app" --top 5 --concurrency 2`; `--package com.backbar --package com.barpatrol.mobile --package com.barscan`. |
| Temperature/HACCP log shelves are unrated or polluted; catering/bakery production and menu costing are dead-zone/mixed; event run-of-show is mixed with money in general event planning; food safety checklist is enterprise-led; restaurant checklist is dominated by POS/reservation apps. | MEASURED | `node scripts/scan-market.mjs`, `scan-titles.mjs` and `enrich-market.mjs` runs on 2026-12-16 listed in `#market-evidence`. |
| Net per $19.99 sale is $16.99 at 15% fee; 12 sales/month clears $200. | INFERRED | Arithmetic in this proposal from the chosen price and assumed 15% fee; fee/tax tier UNVERIFIED. |
| A $19.99 unlock converts at 12 sales/month and 300 installs in 60 days is reachable. | UNVERIFIED | Needs a live listing and Console outcome reading; no conversion data in the marketplace scan. |
| Build estimate is 30–45 agent hours with no server. | INFERRED | Component list in `#build-honesty`; no prototype exists yet. |
| PourStock is clear of existing titles/trademarks. | UNVERIFIED | No exact title search or trademark register query has been run. |
