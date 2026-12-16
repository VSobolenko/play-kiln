# Eave: Home Maintenance — home equipment, appliance and service-record ledger

- **Date:** 2026-12-16
- **Slug:** `eave-home-maintenance`
- **Title:** Eave: Home Maintenance
- **Application ID:** `com.gexetr.eavehomemaintenance`
- **Shelf verdict:** **reachable pocket** (home maintenance tracker / home maintenance app shelf: proven paid demand at 1K+ to 50K+ installs beside weak 3.3–3.6★ incumbents and clear, repeated complaints about custom assets and account failures)
- **Archetype:** `purchase_led_single_unlock`
- **Price:** $6.99 one-time unlock
- **Plans:** `docs/ideation/plans/eave-home-maintenance.economics.json`, `docs/ideation/plans/eave-home-maintenance.differentiators.json`, `docs/ideation/plans/eave-home-maintenance.naming.json`

## Market evidence

Commands run from the repo root:

```text
node scripts/scan-market.mjs --query "home maintenance app" --query "home maintenance tracker" --query "home maintenance schedule" --query "home maintenance log" --query "home service record" --query "home maintenance record" --query "appliance maintenance log" --query "appliance service record" --query "home warranty claim log" --query "home inspection punch list" --query "solar panel maintenance log" --query "septic tank maintenance log" --query "well water maintenance log" --query "chimney sweep log" --query "irrigation maintenance log" --query "sprinkler system maintenance" --query "generator maintenance log" --query "furnace service log"
```

### Shelf screen and classification

| Query | Guard / visible | Rated | Verdict | Job-anchored observation |
|---|---:|---:|---|---|
| `home maintenance tracker` | on-topic 0.86 / 28 | 24/28 | **pocket** | 17/28 (0.61) strict home-maintenance record/log apps; 21/28 (0.75) including home-inventory, tenant and reminder adjacents; 7/28 off-job cleaning-schedule, marketplace, CMMS and property-management apps. Demand is rated: Homer 50K+ at 3.3★ (248 reviews), Housed 1K+ at 3.6★ (18 reviews), HomeBeacon 100+ at 4.2★ (5 reviews), paid Onward Software at $6.99. |
| `home maintenance app` | on-topic 0.78 / 28 | 25/28 | **pocket** | 18/28 strict home-maintenance log/reminder apps; 7/12 top cards declare IAP and 0/12 declare ads. Homer 50K+ at 3.3★ sits above Housemindr (5K+, unrated, IAP) and Home Maintenance Planner (1K+, unrated, IAP). |
| `home maintenance schedule` | on-topic 0.66 / 28 | 22/28 | **mixed** | Cleaning and chore apps dominate (Sweepy 1M+ at 4.5★, Tody 1M+ at 4.7★); 4/28 are home-cleaning scheduling, adjacent to the refused house-cleaning shelf and the queued `lawn-round-log`; the maintenance-record tail is reachable only through the tracker/app query terms above. |
| `home maintenance log` | candidate / 50 | 12/50 | **dead-zone for the exact phrase** | The exact-phrase title cluster is mostly unrated (Home Maintenance Log 50+ reviews but unrated, Home Log 50+ unrated, Home Maintenance Tracker 10+ unrated, Home Upkeep, Home Maintenance List, Home Manager), so we do not anchor on it; it is a secondary keyword only. |
| `home inspection punch list` | candidate / 10 | 10/10 | **occupied; refused for catalogue overlap** | Money on display: BuildReport Pro $4.99 (1K+, 7/10 IAP), Home Inspection Checklist 10K+, HomeZada 5K+ at 3.0★, Happy Property 50K+ at 3.7★. The job is a room-by-room photo condition walk producing a PDF, the same shape as the queued `unit-walk` slot; building it would risk a Play Repetitive Content near-duplicate in our own catalogue. |
| `solar panel maintenance log` | candidate / 30 | 30/30 | **fortress / not addressable** | Money on display: paid My Solar Panel $24.99 (133 reviews, 1K+); 100K+ KOSTAL Solar App 2.8★, 50K+ Solar-Log 3.0★, 1M+ SOLARMAN Smart 2.8★, 100K+ Enphase Enlighten 3.4★. Critical reviews are about cloud load slowness and inverter telemetry the vendor controls, not a manual log; a local manual log cannot fix that pain and competes with a free automatic feed. |
| `septic tank maintenance log` | candidate / 50 | 19/50 | **polluted / unrated at the job** | Titles include tank-gauging, vehicle and toilet apps; on-job septic record apps (SepticProof, Septic Tank Reminder, Septic & Well Maintenance Log, Septic and Well Service Log, Septic Pumping Service Log) are all unrated. No rated demand reading at the exact job. |
| `well water maintenance log` | candidate / 50 | 35/50 | **polluted / unrated at the job** | Dominated by wellness, water-reminder, gym and oil-well apps; on-job well log apps (WaterWellCheck, WellMonitor, Well Maintained) are unrated. No rated demand reading at the exact job. |
| `home warranty claim log` | candidate / 13 | 5/13 | **thin / unrated at the job** | Rated cards are insurer portals (2.7★, 1.9★, 2.9★, 2.3★, 2.6★); consumer warranty-log apps are unrated. Not a pocket on its own. |
| `chimney sweep log` | candidate / 9 | 9/9 | **thin / unrated at the job** | On-job chimney sweep record apps are unrated; adjacent cleaning/inspection apps dominate. No demand reading for a dedicated chimney log. |
| `irrigation maintenance log`, `sprinkler system maintenance` | candidate | 27/30, 18/30 | **polluted / fortress** | Consumer irrigation is hardware controllers (B-hyve 4.6★, Rachio 4.8★) with one unrated zone-map log; the rest is fire-sprinkler engineering exam prep and LinkedIn/Sprinklr noise. |
| `generator maintenance log` | candidate / 38 | 37/38 | **OEM-thin** | Generator and hardware apps (Generac, myHP, Landis+Gyr) carry the shelf; the few manual log apps are unrated. No reachable paid pocket measured. |
| `furnace service log` | guard polluted | — | **polluted** | Relevance guard rejects the query; skip. |
| `septic pumping service` | candidate / 8 | 8/8 | **dead-zone** | All eight cards are unrated service-business CRM apps, not consumer logs. |

### Enriched demand and money on display (from `enrich-market.mjs`)

| Query | App / package | Installs | Rating | Reviews | Price / IAP | Ads |
|---|---|---|---:|---:|---|---|
| `home maintenance app` | Homer: The Home Management App / `se.homeowner` | 50K+ | 3.3★ | 248 | Free, IAP declared | No ads badge |
| `home maintenance app` | Housed: Home Maintenance App / `com.local.housed` | 1K+ | 3.6★ | 18 | Free, IAP declared | No ads badge |
| `home maintenance app` | HomeBeacon: Home Maintenance / `com.mengarellieng.hms` | 100+ | 4.2★ | 5 | Free, IAP declared | No ads badge |
| `home maintenance app` | Housemindr / `com.housemindr.app` | 5K+ | Unrated | 0 | Free, IAP declared | No ads badge |
| `home maintenance app` | Home Maintenance Planner / `com.homemaintenance.planner` | 1K+ | Unrated | 0 | Free, IAP declared | No ads badge |
| `home maintenance app` | Oply: Home Maintenance / `app.oply.home` | 1K+ | 4.2★ | 11 | Free | No ads badge |
| `home maintenance tracker` | Home Maintenance Log / `com.mobiliacorp.homemaintenance` | — | Unrated | 50 | Free | — |
| `home management app` | Onward Software Home Maintenance Tracker | — | Unrated | — | **$6.99 paid** | — |
| `home maintenance app` | home maintenance tracker / `com.trackit.home.maintenance` | — | Unrated | — | Free | — |

Money on display: **7 of 12** top `home maintenance app` cards declare IAP; **9 of 12** top `home maintenance schedule` cards declare IAP; a paid $6.99 comparable exists on the tracker shelf; Homer has 50K+ installs and Housemindr 5K+ even with no rating. This is a shelf where someone is already earning or attempting to earn, not an empty or unrated graveyard. Offsetting weakness: the paid comparable shows 0+ installs and no rating, so the shelf's volume money sits in free download with IAP, not upfront pricing.

### Weak-incumbent complaint sample (`scan-complaints.mjs --query "home maintenance app" --query "home maintenance tracker" --top 5`)

| App | Rating / installs | Sampled critical signal |
|---|---|---|
| Homer (`se.homeowner`) | 3.3★ / 50K+ | Interface described as cluttered and hard to use; adding brands and serial numbers works sometimes and is impossible other times; the free/paid gating is cited as expensive for what it does. |
| Housed (`com.local.housed`) | 3.6★ / 1K+ | Priced catch: only A/C, water heater, furnace, heat pump, boiler and air handler can be added, so a six-month fridge water filter reminder is impossible; relies on preloaded tasks and ads; asks for contact and location details; logs out users. |
| HomeBeacon (`com.mengarellieng.hms`) | 4.2★ / 100+ | Forced account creation fails when the network request errors, blocking addition of the first home entirely; no usable offline path. |
| Housemindr, Home Maintenance Planner, Oply, Mobilia Home Maintenance Log | Mostly unrated, 50+ to 5K+ | 0–1 review pages, so no complaint signal; their install counts show shelf interest but give no quality reading. |

The complaint pattern is consistent: the incumbents are not failing on price-of-record alone; they fail on **rigid asset catalogs** (can't track a fridge filter, sump pump, water softener, septic or well as a first-class asset), **account/network walls** that hide a local record, and **clutter**. Those are the failure surfaces our wedge attacks.

## Shelf verdict

**Reachable pocket.** The home maintenance tracker / home maintenance app shelf has rated demand at 50K+ (Homer, 3.3★) and 1K+ (Housed, 3.6★), plus 5K+ Housemindr and 1K+ Home Maintenance Planner with IAP declared, and a paid comparable at $6.99. The weak incumbents' sampled critical reviews name the exact gaps our wedge fills: arbitrary custom assets, no-account offline operation, filter/service reminders for non-HVAC items, and a clean record handoff. The dead zones (`septic`, `well`, `home maintenance log` exact phrase), polluted shelves (`irrigation`, `furnace`, `well water` general query) and fortresses (`solar panel maintenance log`) are refused above with revenue or addressability reasons.

## Paying user

A homeowner (or renter responsible for appliances) who keeps service, filter, warranty and repair records for the house's equipment and wants an offline phone ledger without a forced account, or a buyer-ready history at sale time.

## What is bought, price and moment of payment

**Paid unit:** a permanent one-time unlock for unlimited homes and custom assets, recurring filter and service due-date reminders, warranty and service history, PDF/CSV service-history export and manual backup/restore.

**Price:** **$6.99** one-time (Play Store price; local taxes/VAT handled by Play). Free path before purchase: one home, up to four assets, one service entry, viewing that history.

**Moment of payment:** when the owner tries to add a fifth asset, set their first recurring filter/service reminder, or export the home service history as a PDF or CSV — the three moments where the record stops being a trial note and becomes the house's upkeep system.

**Rejected monetization alternatives and their revenue reasons:**

- **`purchase_led_repeat_sales` — rejected.** Home-maintenance entries are static records the owner already has; there is no honest recurring consumable to re-sell. Inventing one would force a server/account cost the $6.99 price cannot fund, and the shelf's complaint sample explicitly punishes account walls. No measured repeat-sale comparable exists on the shelf.
- **`ads_led_utility` — rejected.** The job is occasional (a few sessions per month: add asset, log service, check due date). At the displayed installs and occasional session frequency, ad revenue would be small, while 0 of 12 enriched `home maintenance app` cards and 1 of 12 on the schedule shelf declare ads — the shelf monetizes by IAP, not ads. Ads would also worsen the clutter and privacy complaints (location/contacts asks) the weak incumbents already draw, damaging retention of private home records.
- **`purchase_only_no_ads` — rejected.** A paid-upfront app gets no discovery funnel; the one measured paid comparable (Onward Software, $6.99) sits unrated with 0+ installs while the 50K+ incumbent Homer is free with IAP. A free first-home path lets a homeowner evaluate the log on their own equipment and tests conversion at the value moment instead of asking for money before proof.
- **Subscription — banned** by the factory rule (`.cursor/rules/ideation-gate.mdc`); no subscription is proposed.

## Unit arithmetic with division shown

```text
Price (USD)                                  $6.99
Play service fee 15%                         $1.05   (6.99 × 0.15 = 1.0485, rounded)
Net per sale                                 $5.94   (6.99 − 1.0485 = 5.9415)

Target monthly revenue                       $200.00
Sales/month to reach target                  ceil(200.00 / 5.9415) = ceil(33.66) = 34 sales/month
Revenue at 34 sales/month                    34 × 5.9415 = $202.01

60-day kill floor: 400 installs, 34 net sales (≈ $202 revenue)
Free-to-paid conversion implied by floor     34 / 400 = 8.5%
```

The 8.5% conversion is the load-bearing assumption: at 400 installs the slot needs 34 net sales, i.e. one in twelve installers paying $6.99. That conversion is `UNVERIFIED`; the shelf exposes installs and rating badges, not conversion.

## Demand evidence

| Claim | Label | Evidence |
|---|---|---|
| `home maintenance tracker` is a rated working shelf, not an unrated graveyard | MEASURED | `scan-market.mjs --query "home maintenance tracker"`: 24/28 cards rated, verdict `candidate`; hand classification from `scan-titles.mjs`: 17/28 strict maintenance-log apps, 21/28 with adjacents. |
| A 50K+ home-maintenance incumbent is weak | MEASURED | `enrich-market.mjs`: Homer (`se.homeowner`) 50K+ installs, 3.3★, 248 reviews, IAP declared. |
| A second 1K+ incumbent is weak and its reviews name the exact gap | MEASURED | `enrich-market.mjs`: Housed (`com.local.housed`) 1K+ installs, 3.6★, 18 reviews, IAP declared; `scan-complaints.mjs --query "home maintenance tracker" --top 5` sampled 1★: only six appliance types addable, fridge water-filter reminder impossible. |
| Account/network walls are a measured failure on a home-maintenance app | MEASURED | `scan-complaints.mjs --query "home maintenance app" --top 5`: HomeBeacon (`com.mengarellieng.hms`, 4.2★, 100+ installs) sampled 1★ reviews report account creation fails on network error and blocks adding a home. |
| Paid and IAP money sits on the shelf | MEASURED | `enrich-market.mjs`: 7/12 top `home maintenance app` cards declare IAP; 9/12 top `home maintenance schedule` cards declare IAP; Onward Software Home Maintenance Tracker listed at $6.99; Housemindr 5K+ and Home Maintenance Planner 1K+ declare IAP. |
| Septic, well and exact `home maintenance log` queries are not usable demand anchors | MEASURED | `scan-market.mjs`: `septic tank maintenance log` 19/50 rated, `well water maintenance log` 35/50 rated, `home maintenance log` 12/50 rated; `scan-titles.mjs` shows on-job record apps in these sets are unrated. |
| Solar maintenance is a fortress of OEM telemetry, not a manual-log pocket | MEASURED | `enrich-market.mjs`: paid My Solar Panel $24.99 (133 reviews, 1K+), KOSTAL 100K+ at 2.8★, Solar-Log 50K+ at 3.0★, SOLARMAN 1M+ at 2.8★; `scan-complaints.mjs` critical reviews cite cloud load failures and inverter telemetry, not manual record gaps. |
| Home-inspection punch lists are occupied and belong to a queued slot | MEASURED | `enrich-market.mjs`: BuildReport Pro $4.99 (1K+, 7/10 IAP), HomeZada 5K+ at 3.0★, Happy Property 50K+ at 3.7★; same room-by-room photo walk + PDF shape as queued `unit-walk`. |
| The exact purchase trigger is adding a fifth asset, setting a reminder, or exporting | INFERRED | Follows from the measured Housed complaint (fixed asset types block fridge filter reminder) and the absence of a clean export in the sampled incumbent complaints; conversion itself is unmeasured. |
| A homeowner will pay $6.99 one-time instead of using a free spreadsheet or free tier | UNVERIFIED | No price test was run; the paid comparable shows 0+ installs and no rating, so willingness to pay at $6.99 is not measured. |

## Promise contract

Every promise starts `deferred` in `eave-home-maintenance.differentiators.json` and must reach `shipped` with a proof, or be narrowed/dropped in writing before `/release`. `core` promises need the owner's words to narrow or drop.

| Claim id | Weight | Job stage | Depth family | Promise | Deferred reason / proof token |
|---|---|---|---|---|---|
| `bring-home-inventory-in` | core | before | `data_in` | Add any appliance or home system as a custom asset (fridge water filter, freezer, sump pump, water softener, septic, well, roof, gutters, generator) with make, model, serial, install date, warranty end, nameplate photo via system camera or gallery, plus import of existing records from CSV or pasted text. | Model, camera/photo-picker and CSV/clipboard importer do not exist; proof must contain `TakePicture`/`PickVisualMedia` and `ACTION_OPEN_DOCUMENT`/`ClipboardManager`. |
| `log-service-and-warranty` | core | during | `core_operation` | Log a service, repair, filter change or inspection in a few taps (date, cost, vendor, note, receipt photo, warranty end) per asset, with undo and a per-asset service timeline. | Local schema, undo state and receipt flow do not exist yet. |
| `due-date-reminders` | core | after | `reminder` | Set a recurring interval per asset or task (fridge filter every six months, boiler annual service, warranty expiry) and get a local notification when due, without an account or server. | Interval model, WorkManager scheduler and channel do not exist; proof must contain `NotificationChannel`, `WorkManager`, `NotificationManagerCompat`. |
| `share-home-history` | core | after | `data_out` | Export a clean home service history PDF for a sale, warranty claim or technician visit and a CSV of every asset and entry; share via Android share or save to a chosen folder with receipt photos referenced. | PdfDocument/CSV writer, FileProvider and handoff do not exist; proof must contain `PdfDocument` and `ACTION_SEND`. |
| `local-backup-undo` | supporting | after | `durability` | Keep every home, asset and entry on the phone with undo for a deleted or mistyped entry, Android backup rules and a manual JSON backup/restore through SAF. | Persistence, undo, backup rules and SAF file do not exist; proof must contain `dataExtractionRules` or `fullBackupContent` and `ACTION_CREATE_DOCUMENT`. |

**Job coverage:** `before` → `bring-home-inventory-in` (`data_in`), `during` → `log-service-and-warranty` (`core_operation`), `after` → `share-home-history` (`data_out`). No stage is refused. The connective floor is met by `data_in`, `reminder`, `data_out` and `durability` claims.

**The wedge in one sentence:** $6.99 once, no account — track every appliance and home system the owner actually has, photograph its nameplate, log service and filter changes, get local notifications before filters or warranty lapse, and export a clean PDF or CSV service history that a buyer, technician or warranty desk can read.

## Naming

Scored field of six candidates across five archetypes; chosen **Eave: Home Maintenance** at **88/100** (no dimension below 4.0; en-US 22 characters with 8 slack; ru-RU «Eave: Журнал дома» 17 characters with 13 slack). Negative control **Home Maintenance Log** scored 66 because that generic phrase is already carried by the measured Mobilia app with 50+ reviews. Rejected alternatives: Dwell: Home Maintenance (86, common real-estate word with crowded brand use and weaker locale fit), DwellLedger (80, drops the explicit job phrase), Maintainly (75, opaque and no searchable job noun), Hearthside (68, no job noun and overflows the cap when paired with Home Maintenance).

`applicationId` derives from the slug as `com.gexetr.eavehomemaintenance`. Collision check is **UNVERIFIED** — no Play title search or trademark register search was executed. Title lengths are `MEASURED` by character count before Play's 30-character cap.

## Build estimate

**35–50 agent hours** (`INFERRED`): local data model for homes/assets/service entries/reminders (6–9 h); Compose screens for Home overview, Asset detail/timeline, Add asset with camera/photo picker, Log service with undo, Reminders and Settings (12–17 h); WorkManager notification scheduling and POST_NOTIFICATIONS flow (3–5 h); PDF/CSV export with PdfDocument/FileProvider/ACTION_SEND/ACTION_CREATE_DOCUMENT (5–7 h); CSV/clipboard import and SAF backup/restore (4–6 h); Play Billing unlock and paywall gating at fifth asset/reminder/export (3–4 h); en-US/ru-RU localization and unit tests/device journey (2–2 h). Build time is information only and never a selection criterion.

## Permissions

- `android.permission.CAMERA` — runtime permission, requested only when the owner taps **Photograph nameplate or receipt**; the rest of the app works without granting it. Used for `ActivityResultContracts.TakePicture` through `FileProvider`.
- `android.permission.POST_NOTIFICATIONS` — runtime permission on Android 13+, requested on first reminder creation; used for local due-date notifications. No remote push, no server.
- No other dangerous permissions: gallery selection uses `ActivityResultContracts.PickVisualMedia` (Photo Picker, no storage or gallery permission), exports and backups use SAF (`ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT`), sharing uses `ACTION_SEND` with `FileProvider`, and reminders are local `WorkManager` work with no exact-alarm permission. No `ACCESS_FINE_LOCATION`, no contacts, no microphone, no Bluetooth.

## Capabilities

- `billing` (Play Billing one-time unlock at $6.99) — required by `purchase_led_single_unlock`.
- Local storage and WorkManager notifications — no server, no account, no analytics SDK.
- Camera + Photo Picker and SAF file access — device capabilities declared below.

## Device capabilities

- camera: used — `ActivityResultContracts.TakePicture` with `FileProvider` captures the model/serial nameplate or a paper receipt while the owner is standing at the appliance; without it they must leave Eave, take a photo separately and pick it later. Manifest permission: `android.permission.CAMERA`.
- photo picker / gallery: used — `ActivityResultContracts.PickVisualMedia` attaches an existing nameplate or receipt photo with no runtime permission; without it the owner retypes serial numbers already photographed on the phone. Manifest permission: none.
- media playback or capture: not used — the job records text, dates and photos; there is no audio or video playback or recording.
- microphone: not used — service entries are typed or attached as photos; voice notes are outside the core job.
- location: not used — the owner types the home's label and address; the upkeep record does not need GPS.
- motion sensors: not used — no accelerometer or gyroscope measurement belongs to a service log.
- contacts / calendar: not used — vendor names are typed into the service entry; Eave neither reads the address book nor writes calendar events.
- notifications / reminder: used — `NotificationChannel`, `WorkManager` and `NotificationManagerCompat` fire local filter, service and warranty due-date reminders; without it a six-month fridge filter or annual boiler service passes unseen and the job returns to remembering. Manifest permission: `android.permission.POST_NOTIFICATIONS`.
- home-screen widget: not used — v1 keeps due dates inside the app and in notifications; no separate widget surface is promised.
- share / export: used — `PdfDocument`, CSV writer, `FileProvider` and `ACTION_SEND` hand the home service history to a buyer, technician, landlord or warranty desk; without it the record stays trapped on the seller's phone and cannot answer the sale or warranty handoff. Manifest permission: none.
- Bluetooth / USB: not used — no inverter, boiler or diagnostic hardware pairing; data is entered by the owner or imported from a file.
- files / SAF: used — `ACTION_CREATE_DOCUMENT` writes a CSV/JSON backup to a user-chosen folder and `ACTION_OPEN_DOCUMENT` imports prior service records or restores a backup; without it records cannot move between phones or come in from a spreadsheet. Manifest permission: none.

## Visual direction

The mark is a slot-owned **eave-corner glyph** — two roof strokes folded over one falling droplet — on a slate-blue, limewash-cream and copper-verdigris palette with ember reserved for due or overdue tasks. The slot-owned component decision is a **Service Spine**: a vertical per-asset timeline with a nameplate strip (make · model · serial), warranty tag, coloured due-date tabs and a fold-out service entry card, replacing generic Material cards and avoiding a grid-of-identical-cards look.

## Kill criteria

Three numeric thresholds, written before build, read at 60 days (`node scripts/check-outcomes.mjs --slot eave-home-maintenance`):

1. **60-day window** — reading observed at 60 days after first Play upload.
2. **≥ 400 installs** (`minInstalls: 400`) — below this the shelf's paid intent is not reached.
3. **≥ $200 gross revenue** (`minRevenueUsd: 200`) — net of Play's 15% fee this is ≈ $170; at $6.99 the floor is 34 net sales (`ceil(200 / 5.9415)`).

Missing any threshold → `MISSED` → archive with the numbers recorded.

## Honest unknowns

- Whether a homeowner converts at $6.99 one-time versus a free spreadsheet or the incumbents' free tier; the paid comparable is unrated with 0+ installs (`UNVERIFIED`).
- The true free-to-paid conversion at 400 installs (implied 8.5%); no comparable exposes conversion data (`UNVERIFIED`).
- Whether the sampled complaints (18 reviews on Housed, 5 on HomeBeacon) generalize to the 50K+ Homer audience, whose 248 reviews at 3.3★ suggest broad dissatisfaction but a smaller active paid base (`UNVERIFIED`).
- Whether "Eave" is free of Play title and class-9 trademark collision; no search executed (`UNVERIFIED`).
- Whether the 15% Play fee tier applies to this developer account at this revenue level (`UNVERIFIED`).
- Whether a Russian-locale audience searches in English carrier + Russian job noun; no native-locale test was run (`UNVERIFIED`).

## Falsifier

The proposal flips to **FAIL** if a direct Play read of the chosen shelf finds a reachable incumbent at 10K+ installs that already ships the same job — arbitrary custom assets, no-account offline service history, per-asset recurring filter reminders, nameplate photos and a PDF/CSV handoff — with a rating of 4.0★ or higher and a price the market pays, **or** if the 60-day reading misses either floor (400 installs, $200 gross revenue), **or** if a title/trademark check shows "Eave" cannot be used in class 9.

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| The home maintenance tracker shelf is a reachable pocket with rated demand and weak incumbents | MEASURED | `node scripts/scan-market.mjs --query "home maintenance tracker"` (verdict candidate, on-topic 0.86, 28 visible, 24 rated); `node scripts/scan-titles.mjs --query "home maintenance tracker"` hand classification 17/28 strict, 21/28 with adjacents |
| Homer has 50K+ installs, 3.3★, 248 reviews and IAP declared | MEASURED | `node scripts/enrich-market.mjs --query "home maintenance app"` row `se.homeowner` Homer: The Home Management App (3.3, 248, 50K+, IAP true) |
| Housed has 1K+ installs, 3.6★, 18 reviews and IAP declared | MEASURED | `node scripts/enrich-market.mjs --query "home maintenance app"` row `com.local.housed` Housed: Home Maintenance App (3.6, 18, 1K+, IAP true) |
| Housed's sampled critical review says only six appliance types are addable and a fridge water-filter reminder is impossible | MEASURED | `node scripts/scan-complaints.mjs --query "home maintenance tracker" --top 5` sampled review on Housed: "A lot of the features are locked... Only add the following A/C, water heater, furnace, heat pump, boiler, air handler...Cannot set up a six month reminder for fridge water filter." |
| HomeBeacon's sampled critical reviews report a forced account blocked by network failure | MEASURED | `node scripts/scan-complaints.mjs --query "home maintenance app" --top 5` sampled reviews on `com.mengarellieng.hms`: "It is forcing me to create an account... it's not working when this network error pops up"; "It will not let me into the app." |
| 7/12 top `home maintenance app` cards and 9/12 `home maintenance schedule` cards declare IAP; 0/12 and 1/12 declare ads | MEASURED | `node scripts/enrich-market.mjs --query "home maintenance app"` summary `iap declared 7 of 12, ads declared 0 of 12`; `--query "home maintenance schedule"` summary `iap declared 9 of 12, ads declared 1 of 12` |
| A paid $6.99 Home Maintenance Tracker comparable exists and is unrated with 0+ installs | MEASURED | `node scripts/enrich-market.mjs --query "home maintenance tracker"` row "Home Maintenance Tracker by Onward Software, $6.99, unrated, 0+ installs" |
| Housemindr 5K+ and Home Maintenance Planner 1K+ declare IAP | MEASURED | `node scripts/enrich-market.mjs --query "home maintenance app"` rows `com.housemindr.app` (5K+, iap true) and `com.homemaintenance.planner` (1K+, iap true) |
| The exact phrase `home maintenance log` is a 12/50-rated unrated-heavy dead end; septic 19/50 and well 35/50 are polluted/unrated at the job | MEASURED | `node scripts/scan-market.mjs` output for `home maintenance log` (12 of 50 rated, candidate), `septic tank maintenance log` (19 of 50 rated, candidate; on-job log apps unrated per `scan-titles.mjs`), `well water maintenance log` (35 of 50 rated, candidate; on-job well apps unrated) |
| Solar panel maintenance is an OEM-telemetry fortress, not a manual-log pocket | MEASURED | `node scripts/enrich-market.mjs --query "solar panel maintenance log"` (paid My Solar Panel $24.99, 133 reviews, 1K+; KOSTAL 100K+ 2.8★; Solar-Log 50K+ 3.0★; SOLARMAN 1M+ 2.8★; SOLARSYST 1M+ 4.5★); `scan-complaints.mjs --query "solar panel maintenance log"` critical reviews cite cloud load and telemetry |
| The home inspection punch-list shelf is occupied with IAP/paid money | MEASURED | `node scripts/enrich-market.mjs --query "home inspection punch list"` (BuildReport Pro $4.99, 1K+, 7/10 IAP; HomeZada 5K+ 3.0★; Happy Property 50K+ 3.7★) |
| No `apps/**` tree was opened and no queued job was duplicated | MEASURED | This session read only `docs/ideation/*.md`, `docs/ideation/plans/*.json`, `registry/apps.json` id/name/idea fields, and docs/scripts; punch list was refused for overlap with queued `unit-walk`, cleaning chore apps for overlap with `lawn-round-log` |
| A homeowner will pay $6.99 once rather than use a free spreadsheet or free tier | UNVERIFIED | No price test or conversion data exists on the shelf; the paid comparable is unrated at 0+ installs. Decide with a Play Console launch and the 60-day reading |
| Eave is free of Play title and class-9 trademark collisions | UNVERIFIED | No Play title search or trademark register search was executed; run Google Play, USPTO, EUIPO/TMview, WIPO and Russian register checks before approval |
| The 15% Play service fee applies at this revenue level | UNVERIFIED | Fee tier read from standard Play terms, not from this developer account's console; confirm in Play Console |
