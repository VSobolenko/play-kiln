# WhelpWise: Breeding Log — proposal

**Date:** 2026-12-16  
**Slug:** `whelpwise-breeding-log`  
**Application ID:** `com.gexetr.whelpwisebreedinglog`  
**Plans:** `docs/ideation/plans/whelpwise-breeding-log.{economics,differentiators,naming}.json`

## Decision input

**Category and job.** A small-scale or hobby dog breeder raises one to a few litters a year and keeps the whole litter record on one phone — heat and mating dates, due date, whelping log, per-puppy daily weights, deworming and vaccination schedule, and a per-puppy record the buyer takes home.

**Paying user, unit, price and moment.** The paying user is a hobby or small-scale dog breeder (one to a few litters a year, not a large kennel with desktop software). The paid unit is a permanent one-time unlock for unlimited dogs, litters and puppies, whelping and growth records, care reminders, per-puppy PDF/CSV handover export and restorable backup at **$12.99**. Payment is taken after the breeder creates one dog and logs a first litter for free, when adding a second litter or puppy beyond the free cap, enabling care reminders, exporting a puppy handover record, or taking a backup.

**Wedge, in one sentence.** WhelpWise runs a whole litter offline on one phone from mating date to puppy pickup with a per-puppy whelping and weight timeline, deworming and vaccination reminders, a shared PDF/CSV puppy handover record and a restorable backup, without a paywalled notebook, forced account or spreadsheet.

## Market evidence

All measurements below were run from the repository root on 2026-12-16.

**Shelf screen and hand-classified job share (MEASURED).** `node scripts/scan-titles.mjs --query "dog breeding record"` returned `verdict=mixed guard=on-topic (26/30, share 0.87) visible=30`. The relevance guard is not the evidence; hand classification of the 30 visible cards gives **10/30 (0.33)** strict dog-breeding record-keeping titles — *Dog Breeder Pro, Puppy-Center, Breedera, Dog Breeder Book: Whelping, Dog Breeder App: Litter Log, BreederBuddy, Litter Ledger, Whelper, Herobreeder, Companion: Breeder Records* — and **14/30 (0.47)** including adjacent breeder-marketplace and cross-species breeding tools (*Good Dog: For Breeders, Breedscape, Animal Breeding Birth Manager, Cat Breeder Pro*). The remaining cards are two dog-breeding games (*Show Dogs*, *My Kennel*), breed-identifier scanners, generic pet trackers and buyers' puppy-finder listings; those are off-job and excluded. The guard overcounts because tokens `dog` and `breed` appear in identifier and game titles.

**Shelf verdict: `pocket` (mixed screen with demand proven and weak incumbents).** `node scripts/scan-complaints.mjs --query "dog breeding record" --top 6 --concurrency 2` printed `screen: mixed — demand proven, 7 weak incumbent(s), but 0.44 of rated are strong — enter only with a specific angle`. The reachable pocket is the 10K+ record-keeping incumbent at 3.0–3.9★ plus a 1K+ app at 3.2★; the strong 4.9★ card is a breeder marketplace (`Good Dog: For Brewers` is a listing/network, not a whelping and litter log), and the long tail of unrated apps at 1–1K+ is a caution rather than a vacancy.

| Query | "dog breeding record" top 8 (MEASURED) |
|---|---|
| `com.dogbreederpro.breeder` — Dog Breeder Pro - Breeding App | unrated, 500+ |
| `com.puppycenter` — Puppy-Center: Dog Breeding App | **3.9★**, 86 reviews, 10K+, ads + IAP |
| `com.iHatch_Apps.PuppyFat` — Breedera - Dog Breeder App | **3.0★**, 139 reviews, 10K+, IAP |
| `com.gooddog.buyer.android` — Good Dog: Find Your Puppy | 4.8★, 7,780 reviews, 100K+ (buyer marketplace) |
| `com.ilyas.ilyasapps.dogbreederbook` — Dog Breeder Book: Whelping | unrated, 10+, ads + IAP |
| `com.gooddog.breeder.android` — Good Dog: For Breeders | 4.9★, 1,440 reviews, 10K+ (breeder marketplace) |
| `com.titorama.showdogs` — Show Dogs - Dog Breeding Game | 4.7★, 23 reviews, 500+ (game) |
| `com.clearstackapps.litterbook` — Dog Breeder App: Litter Log | unrated, 10+, ads + IAP |

Evidence command: `node scripts/enrich-market.mjs --query "dog breeding record" --query "dog breeder app" --query "whelping log" --top 8 --concurrency 3` plus a second run `node scripts/enrich-market.mjs --query "dog breeding software" --query "dog breeding log" --query "litter record" --top 8 --concurrency 3`. Additional measured shelf facts: `com.herobreeder.app` (Herobreeder) is **3.2★, 1K+**; `com.whelper.whelper` (Whelper: Dog Breeding Tracker) unrated 1K+ with IAP; `com.whelptracker.app` (WhelpTracker: Dog Pregnancy) unrated 100+; `com.whelpnote.nursery` (WhelpNote) unrated 1+; `com.trackerapps.litterlog` unrated 0+; `com.hassanawan.whelpingtracker` unrated 1+. The `whelping log` query itself was flagged **polluted** by the guard (1/30, share 0.03) because `log` matches unrelated work-log and maintenance-log apps, so the conclusion rests on the hand-classified `dog breeding record` shelf, not on that query.

**Money on display.** Two 10K+ incumbents declare in-app purchases (`Breedera` 3.0★ / 139 reviews, `Puppy-Center` 3.9★ / 86 reviews; Puppy-Center also declares ads), and a 1K+ app (`Herobreeder` 3.2★) sits beside them. More than half of the enriched `dog breeding log` cards declare IAP (7 of 8), and 4 of 8 declare ads. A sampled 1-star review on Puppy-Center quotes a price of **$21.44**, which is the shelf's visible willingness-to-pay signal: breeders are being asked for a paid unlock or subscription for litter software.

**Weak-incumbent complaints (MEASURED).** `node scripts/scan-complaints.mjs --query "dog breeding record" --top 6 --concurrency 2` read 18 reviews, 11 critical, 3 unclassified: paywall 3 (27%), privacy 3 (27%), missing-feature 2 (18%), value 2 (18%), account 1, accuracy 1, ads 1, broken 1. The direct package reading `node scripts/scan-complaints.mjs --package com.iHatch_Apps.PuppyFat --package com.puppycenter --package com.herobreeder.app --package com.gooddog.breeder.android --package com.dogbreederpro.breeder --package com.whelper.whelper` read 12 reviews, 6 critical:

- **Breedera** (`com.iHatch_Apps.PuppyFat`, 3.0★, 139 reviews, 10K+, IAP): sampled 1★ — *"Very disappointing! A notebook or spreadsheet could contain the same info that that's allowed to be listed here without payment..."*; sampled 2★ — *"I can't log that I gave my dogs their regular preventatives on the free version."*
- **Puppy-Center** (`com.puppycenter`, 3.9★, 86 reviews, 10K+, ads + IAP): sampled 1★ — *"It's definitely lacking on so much. Still in search of a better app for tracking the health and growth of my pups. Definitely not worth $21.44!"*
- **Herobreeder** (`com.herobreeder.app`, 3.2★, 1K+): sampled 3★ — *"the big factor that I'm leaving this review and deleting the app is because there's no way to get the data out"*; sampled 1★ — *"All info disappeared!"*; sampled 3★ — *"fairly basic features/abilities limited to logging general info about your dogs and their litter(s)"*.
- **Good Dog: For Breeders** (`com.gooddog.breeder.android`, 4.9★, 10K+): 0 critical reviews in the 3-review sample; it is a marketplace/network rather than a whelping ledger, so it is not the same job and is not the target.

The reachable pocket is the 10K+ 3.0–3.9★ litter app whose free tier blocks preventatives and whose paid tier costs about $21 while still lacking puppy health/growth tracking and data export — not the 4.9★ breeder marketplace and not the unrated tiny attempts.

**Screened and refused this run (revenue reasons).** Other pet/animal shelves were screened with `scan-market.mjs` / `scan-titles.mjs` / `enrich-market.mjs` on 2026-12-16 and refused before this pick:

| Candidate shelf | Shelf finding | Revenue reason refused |
|---|---|---|
| `pet grooming client book` | `candidate`, but same job as the killed `dog groomer appointment book` (MoeGo 4.2★, TapGroom 4.1★, DaySmart 3.3★, all 10K+) | Fortress already on record as killed; near-duplicate of a killed job; no reachable pocket. |
| `pet sitting client tracker` | `mixed`; Rover 4.6★ and Wag! 4.6★ marketplaces, Time To Pet 3.7★ at 10K+ | Adjacent to the already-queued `pool-route-log` / `lawn-round-log` solo-visit client-book job; entering risks a catalogue near-duplicate and the marketplaces own the demand. |
| `pet vaccination record` | `candidate`; 14/30 rated but 12 of enrich top cards unrated; strong clinic apps PetDesk 4.7★/1M+ and PetOne Vet 4.7★ | Consumer pet health records are thin and dominated by clinic-owned portals; the only rated card at scale is a clinic app (1M+), not a reachable breeder/owner pocket. |
| `dog training log` | `mixed`; mostly consumer training courses (Dogo 4.6★, Woofz 4.0★), not professional records | Money on display serves puppy-training content, not breeder/trainer record-keeping; query `dog trainer client book` returns training courses only (9/9), no record-book shelf. |
| `aquarium log` / `aquarium water log` | `dead-zone`; 5/19 and 5/30 rated | Unrated-only shelf, no proven paid demand. |
| `beekeeping inspection log` / `beekeeping log` | `dead-zone`; 6/30 and 4/28 rated | Unrated shelf, no money on display. |
| `horse care record` | `dead-zone`; 7/30 rated | Unrated shelf, no proven paid demand. |
| `kennel management` | `dead-zone`; 0/9 rated | No rated demand at all. |

No overlap with the already-queued jobs (teacher gradebook, swim set builder, swing review, guitar studio, oud tuner, crew scheduling, framing/woodworking planners, pilot logbook, amateur-radio logbook, golf league, GLP-1 clinic log, drone planner, homebrew, material planner, scorefolio, room lumen, room gauge, mesh mending, kerfwise cut planner, placard menu cards, market day book, pool route log, coverkit, plinth) or the killed list in `docs/research/2026-09-24-market-decision.md` §3 / dead zones in `docs/niche-selection.md`. The killed `livestock breeding record` row is different in species and in its measured cause (the 1M+ card was a game); the dog-breeding shelf measured here has two rated 10K+ record-keeping incumbents with declared IAP and a complaint set naming the missing features, so it is a distinct pocket rather than a repeat of that refusal. `docs/ideation/plans/` carries no dog-breeding plan.

## Revenue model and alternatives

**Chosen archetype: `purchase_led_single_unlock`.** The job is one durable local capability bought once by a hobby breeder and reused across litters; the shelf's weak 10K+ incumbents monetize with IAP and one sampled review names a $21.44 price, giving a measured willingness-to-pay anchor above $12.99. Required capability: `billing` (`capabilities.json` must enable `billing`). Server required: **no**; serving cost **$0** (no backend, no API, on-device data, local PDF/CSV export).

**Revenue arithmetic, division shown.**

| Line | Amount |
|---|---|
| Price (one-time unlock) | **$12.99** |
| Play service fee (assumed 15% small-developer tier) | **−$1.95** (`$12.99 × 0.15 = $1.9485`) |
| **Net per sale** | **$11.04** (`$12.99 − $1.9485 = $11.0415`) |
| Serving cost (server/API) | **$0** — on-device litter ledger and local PDF/CSV export; no account backend |
| Monthly net target | **$250** |
| **Sales per month needed** | **23** (`ceil($250 ÷ $11.04) = ceil(22.64) = 23`) |
| Net at 23 sales/month | `23 × $11.04 = $253.92` |

Before any applicable sales tax/VAT remitted by Play. UNVERIFIED: the account's exact Play fee tier/tax treatment; the 15% assumption follows the Dark Factory's existing small-developer arithmetic (`docs/ideation/2026-10-08-framecoach-swing-review.md`) and must be confirmed in Console.

**Rejected alternatives (revenue terms).**

- **`purchase_led_repeat_sales`** — rejected because a litter ledger is durable local data with no honest recurring consumable to resell; the breeder's records are static after pickup, and adding credits or a server to create repeat sales would invent a cost the $12.99 price cannot fund.
- **`ads_led_utility`** — rejected because the audience is a small professional/hobby breeder using the app at the whelping box and during critical 8-week care dates, where an ad interrupts the task; the measured weak incumbents monetize with IAP rather than ads alone, and at 10K+ install scale a banner would add negligible revenue while undercutting the trust promise.
- **`purchase_only_no_ads`** — rejected because paid-upfront has no discovery funnel; the measured shelf's reachable incumbents are free downloads with declared IAP, and no paid comparable with meaningful installs was found. A free-first-litter path tests conversion at the reminder/export moment.
- **Subscription** — banned outright by Dark Factory rule (`.cursor/rules/ideation-gate.mdc`), and recurring entitlement does not fit an offline litter ledger used a few weeks per litter.

## Demand evidence

| Claim | Label | Evidence |
|---|---|---|
| `dog breeding record` screen is mixed with guard on-topic 26/30 (0.87) over 30 visible cards. | MEASURED | `node scripts/scan-titles.mjs --query "dog breeding record"` (2026-12-16). |
| Hand-classified on-job share is 10/30 strict (0.33) and 14/30 including adjacent breeder-marketplace and cross-species tools (0.47). | MEASURED | Same visible 30-card list, hand-classified in `#market-evidence` above. |
| Weak 10K+ incumbents: Breedera 3.0★ / 139 reviews / 10K+ / IAP; Puppy-Center 3.9★ / 86 reviews / 10K+ / ads + IAP; Herobreeder 3.2★ / 1K+. | MEASURED | `node scripts/enrich-market.mjs --query "dog breeding record" --query "dog breeder app" --query "whelping log" --top 8 --concurrency 3`. |
| Money is on display: 2 of 8 top cards at 10K+ with declared IAP (Breedera, Puppy-Center), 7 of 8 `dog breeding log` cards declare IAP, and a sampled review quotes a $21.44 price. | MEASURED | Same enrichment runs plus `node scripts/scan-complaints.mjs --package ...` above. |
| Weak incumbents fail on preventatives locked behind paywall, missing puppy health/growth tracking, no data export and data loss. | MEASURED | `node scripts/scan-complaints.mjs --query "dog breeding record" --top 6 --concurrency 2` and the package run `com.iHatch_Apps.PuppyFat com.puppycenter com.herobreeder.app com.gooddog.breeder.android com.dogbreederpro.breeder com.whelper.whelper` (12 reviews, 6 critical). |
| A $12.99 one-time unlock converts at 23 sales/month. | UNVERIFIED | No live listing or conversion test exists; inferred from the measured $21.44 price quote and weak-pocket complaints. |

## Promise contract

All promises start `deferred`; the gate-ready file is [`plans/whelpwise-breeding-log.differentiators.json`](plans/whelpwise-breeding-log.differentiators.json). Job coverage: **before** → `import-existing-records` (`data_in`, supporting); **during** → `whelping-litter-log` (`core_operation`, core); **after** → `share-puppy-handover-records` (`data_out`, core), with `reminders-deworming-vaccination` (`reminder`, core) and `backup-restore-litter-data` (`durability`, supporting) also in `after`.

| id | weight | jobStage | depthFamily | promise |
|---|---|---|---|---|
| `import-existing-records` | supporting | before | `data_in` | Bring existing dog and litter records in from CSV or pasted spreadsheet text and attach puppy photos via the Android Photo Picker instead of retyping a kennel. |
| `whelping-litter-log` | core | during | `core_operation` | Record heat/mating dates with a due-date view, then log each puppy at birth and daily in a weight timeline with the litter growth chart. |
| `reminders-deworming-vaccination` | core | after | `reminder` | Schedule local reminders for each puppy's deworming and vaccination dates, next heat window and buyer pickup, so care dates are not missed. |
| `share-puppy-handover-records` | core | after | `data_out` | Export and share a per-puppy handover record (weight history, deworming/vaccination dates, microchip, parent details) as PDF/CSV through Android share or a chosen folder. |
| `backup-restore-litter-data` | supporting | after | `durability` | Keep the whole kennel and litter history locally with Android backup/restore rules, undoable edits and a manual backup file. |

The connective handoff floor is carried by `import-existing-records` (`ACTION_OPEN_DOCUMENT` / clipboard / `ClipboardManager` / `PickVisualMedia`), `share-puppy-handover-records` (`PdfDocument`, `FileProvider`, `ACTION_SEND`), `reminders-deworming-vaccination` (`NotificationChannel` / `WorkManager`) and `backup-restore-litter-data` (`dataExtractionRules` / `fullBackupContent`); a deferred promise has no proof field until it ships.

## Naming

Gate-ready file: [`plans/whelpwise-breeding-log.naming.json`](plans/whelpwise-breeding-log.naming.json). **Chosen title: `WhelpWise: Breeding Log`** (`carrier_job_noun`, **86/100**, no dimension below 4.0). The field of six scored candidates spans five archetypes:

| Candidate | Archetype | Score | Note |
|---|---|---:|---|
| **WhelpWise: Breeding Log** | carrier_job_noun | **86** | Chosen: whelping carrier + explicit breeding log job noun, 23 chars. |
| LitterLedger | compound | 75 | Compact record-book name, but Litter is ambiguous and drops the breeding job phrase. |
| WhelpLog | compound | 72 | Short and job-named, but reads like a generic utility label and loses search phrase. |
| FirstLitter | evocative | 71 | Warm beginner tone, but implies a one-litter tool with no searchable job noun. |
| Whelpio | coined | 66 | Short token but teaches nothing about the job and listening spelling is less certain. |
| Dog Breeding Log | descriptive | 61 | Negative control: generic category phrase with no distinctiveness. |

Rejected: **Dog Breeding Log** (generic head term, no distinctiveness), **LitterLedger** (ambiguity and lost search phrase), **FirstLitter** (weak searchability and beginner implication). Localized titles: `en-US` `WhelpWise: Breeding Log` is 23 characters (7 slack); `ru-RU` `WhelpWise: Журнал помёта` is 24 characters (6 slack), both inside Play's 30-character cap with at least 5 characters of slack. Collision check: **UNVERIFIED** — no exact Play title search or trademark-register search was run.

## Build honesty

INFERRED estimate: **35–55 agent hours** for the local domain model (dogs, heats/matings, litters, whelping events, puppies, daily weights, care schedule, buyers), CSV/clipboard import, puppy-photo picker, **Litter Board** whelping/weight UI with growth chart and undo, reminder scheduling through `NotificationChannel`/`WorkManager` with `POST_NOTIFICATIONS`, PDF/CSV puppy handover export through `PdfDocument`/`FileProvider`/`ACTION_SEND`, backup/restore rules plus manual backup file, Play Billing one-time unlock, settings, en-US/ru-RU localisation and a device journey. **No server required**; serving cost $0. The due-date and care-schedule rules must be presented as the breeder's own configured schedule (mating date plus 63 days as a default editable reminder), not veterinary advice; the weight-delta and growth arithmetic need explicit unit tests. Estimate is information only, never a selection or kill criterion.

## Permissions and capabilities

- **Capabilities required:** `billing` only (one-time in-app unlock); no `ads`, no backend service, no paid API.
- **Permissions:** `android.permission.POST_NOTIFICATIONS` (runtime, Android 13+) for care and due-date reminders; Play Billing declares the billing permission and uses network access for purchase/restore; `FileProvider` is declared for sharing exported handover records and backups. No camera, microphone, location, contacts/calendar or motion-sensor permission is requested; the photo picker asks for no runtime permission.
- **Data safety:** dog, litter, puppy and buyer records and backups stay on the device; nothing is transmitted off the device by WhelpWise itself, while Play Billing's own purchase data flow must be declared truthfully on the Data safety form.

## Device capabilities

Each capability is answered `used` or `not used`; a `used` line names the API and what the job loses without it.

- camera: not used — the breeder already photographs puppies with the phone camera; in-app capture would add the `CAMERA` permission without a step the job requires, so the photo picker covers images.
- photo picker / gallery: used — `ActivityResultContracts.PickVisualMedia` (no runtime permission); without it the breeder cannot attach a puppy's photo to its record and must identify puppies by collar colour or microchip alone.
- media playback or capture: not used — the litter record is weights, dates and photos; no video or audio is captured or played.
- microphone: not used — all weights, dates and notes are typed or picked; no voice capture is part of the job.
- location: not used — the breeder's kennel is a local record; no GPS is needed to log a litter.
- motion sensors: not used — no step or motion tracking is part of a whelping ledger.
- contacts / calendar: not used — buyers and vets are recorded in-app and exported through share, not written to the phone's contacts or calendar.
- notifications / reminder: used — `NotificationChannel` and `WorkManager`, with `android.permission.POST_NOTIFICATIONS` (runtime permission on Android 13+); without it deworming, vaccination, due-date and pickup reminders are missed and the care schedule becomes a static list.
- home-screen widget: not used — there is no meaningful partial whelping or weigh-in action for a home-screen widget in v1.
- share / export: used — `PdfDocument` for the puppy handover record, `FileProvider` and `ACTION_SEND`; without it the buyer and vet never receive the record and the handoff stays trapped on one phone. Manifest permission: none.
- Bluetooth / USB: not used — no scale, microchip scanner or kennel hardware is paired in v1.
- files / SAF: used — `ACTION_OPEN_DOCUMENT` to import a CSV record and `ACTION_CREATE_DOCUMENT` to save a backup or handover file to a user-chosen folder; without it the breeder retypes existing records and cannot keep a durable off-app backup. Manifest permission: none.

## Visual direction

The mark is a slot-owned **whelping-nest glyph** — four offset paw pads nested inside an open curved whelping-box arc with a small weight-drop tick — on a whelping-box palette of warm oat, terracotta, deep pine, soft sage and an amber due-date accent. The slot-owned component is a **Litter Board**: a per-puppy timeline row with a collar-colour chip, a daily weight sparkline over a growth band, and a next-care stamp, instead of stock Material cards.

## Kill criteria

Three finite numbers, encoded in `whelpwise-breeding-log.economics.json`: **60 days**, **400 installs**, **$250 revenue**. Read at the 60-day window; missing any one is a `MISSED` verdict and the slot is archived with the reason.

## Honest unknowns

- Willingness to pay $12.99 one-time versus a free spreadsheet or the free tiers of Breedera/Puppy-Center; the $21.44 quote is a single review on a 10K+ app and the incumbent's exact pricing model is unverified.
- Whether 400 installs and 23 net sales/month are reachable with no paid acquisition channel; the shelf exposes badges and installs, not conversion or revenue.
- Whether the unrated long tail (Whelper 1K+, Dog Breeder Pro 500+, WhelpNote 1+) means entrants cannot gain traction in this category, or simply that newer titles have not yet accumulated ratings.
- Whether breeders will accept a one-phone offline ledger instead of a multi-user kennel system or a breeder marketplace profile.
- Veterinary schedule defaults (deworming and vaccination dates) vary by region and breeder practice; whether an editable default schedule is enough without veterinary advice is unverified.
- No title or trademark clearance for WhelpWise has been run.
- Russian-locale discoverability of the Latin carrier and the naturalness of `Журнал помёта` need native review.

## Falsifier

The proposal flips to **FAIL** if a direct Play title/enrichment/complaint read finds a reachable 10K+ incumbent with substantial reviews (4.2★ or better on record-keeping, not a marketplace) that already delivers offline one-time-purchase whelping and litter logging with puppy weight/growth tracking, care reminders, PDF/CSV handover export and backup without account or subscription — or if the hand-classified job share on the `dog breeding record` shelf falls below 0.35 with no rated record-keeping incumbent — or if the post-release reading misses the thresholds (fewer than 23 net sales/month, under $250 revenue, or under 400 installs at 60 days). A trademark/title collision on WhelpWise would flip the naming contract, not the job.

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| `dog breeding record` shelf returns mixed with guard on-topic 26/30 (0.87) over 30 visible cards. | MEASURED | `node scripts/scan-titles.mjs --query "dog breeding record"`, output observed 2026-12-16. |
| Hand-classified job share is 10/30 strict (0.33) and 14/30 including adjacent breeder marketplace and cross-species tools (0.47). | MEASURED | Visible 30-card list in `#market-evidence` above, hand-classified. |
| Breedera is 3.0★ / 139 reviews / 10K+ / IAP; Puppy-Center 3.9★ / 86 reviews / 10K+ / ads + IAP; Good Dog for Breeders 4.9★ / 1,440 reviews / 10K+; Herobreeder 3.2★ / 1K+. | MEASURED | `node scripts/enrich-market.mjs --query "dog breeding record" --query "dog breeder app" --query "whelping log" --top 8 --concurrency 3` and `node scripts/scan-complaints.mjs --package com.herobreeder.app ...`. |
| Seven of eight `dog breeding log` cards declare IAP; four of eight declare ads; Puppy-Center review quotes $21.44. | MEASURED | `node scripts/enrich-market.mjs --query "dog breeding software" --query "dog breeding log" --query "litter record" --top 8 --concurrency 3`; `scan-complaints.mjs --package com.puppycenter`. |
| Sampled reviews report preventatives blocked on the free tier, missing puppy health/growth tracking, no way to get data out, and data loss. | MEASURED | `node scripts/scan-complaints.mjs --package com.iHatch_Apps.PuppyFat --package com.puppycenter --package com.herobreeder.app --package com.gooddog.breeder.android --package com.dogbreederpro.breeder --package com.whelper.whelper` (12 reviews, 6 critical). |
| Query complaint sample has 18 reviews / 11 critical; package sample has 12 reviews / 6 critical. | MEASURED | `node scripts/scan-complaints.mjs --query "dog breeding record" --top 6 --concurrency 2` and the package command above. |
| `dog breeding record` screen is mixed with demand proven, 7 weak incumbents and 0.44 of rated strong. | MEASURED | `scan-complaints.mjs --query "dog breeding record" --top 6 --concurrency 2` header line. |
| Other screened pet/animal shelves were refused for no on-job money, pollution, fortress or near-duplicate killed job. | MEASURED | `scan-market.mjs --query ...` and `scan-titles.mjs --query ...` runs on pet grooming client book, pet sitting client tracker, pet vaccination record, dog training log, dog trainer client book, aquarium log, beekeeping inspection log, horse care record and kennel management, 2026-12-16. |
| `whelping log` query is polluted by unrelated work-log apps (guard 1/30, share 0.03). | MEASURED | `node scripts/scan-titles.mjs --query "whelping log"`, 2026-12-16. |
| Net per $12.99 sale is $11.04 at 15% fee; 23 sales/month clears $250. | INFERRED | Arithmetic in this proposal from the measured $21.44 price quote and assumed 15% fee; fee/tax tier UNVERIFIED. |
| A $12.99 unlock converts at 23 sales/month and 400 installs in 60 days is reachable. | UNVERIFIED | Needs a live listing and Console outcome reading; no conversion data in the marketplace scan. |
| Build estimate is 35–55 agent hours with no server. | INFERRED | Component list in `#build-honesty`; no prototype exists yet. |
| WhelpWise is clear of existing titles/trademarks. | UNVERIFIED | No exact title search or trademark register query has been run. |
