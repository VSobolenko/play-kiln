# Proposal: app-eave-home-maintenance

**Product:** Eave: Home Maintenance — `com.gexetr.eavehomemaintenance`
**Contracts (pre-scaffold):** `docs/ideation/plans/eave-home-maintenance.{economics,differentiators,naming}.json`
**Evidence:** `docs/ideation/2026-12-16-eave-home-maintenance.md`
**Owner approval:** checkpoint 1 — the owner approved the recon proposal on 2026-12-16 (offline home equipment/appliance service-record ledger; $6.99 one-time unlock; jobs: bring-home-inventory-in, log-service-and-warranty, due-date-reminders, share-home-history, local-backup-undo).

## Why

A homeowner keeps service, filter, warranty and repair records for the house's appliances and systems, and the measured incumbents on the shelf fail on the same three points: rigid appliance catalogs that cannot track a fridge water filter, sump pump, water softener, septic or well; forced accounts whose network requests can fail and block the local record; and cluttered interfaces. Eave is a private, offline ledger of any home equipment or system the owner actually has, with nameplate and receipt photos, local due-date reminders, and a clean PDF/CSV service history a buyer, technician or warranty desk can read — bought once, with no account and no server.

## What Changes

- New isolated PlayKiln slot `apps/<date>-eave-home-maintenance/` (Kotlin + Jetpack Compose + Material 3 + Gradle KTS), package/applicationId `com.gexetr.eavehomemaintenance`.
- New capability `home-maintenance-ledger`: homes and arbitrary custom assets, service/warranty entries with undo, recurring due-date reminders through local notifications, PDF/CSV export and share, JSON backup/restore through SAF, and paid-tier gating.
- `billing` capability enabled for one non-consumable Play Billing unlock at **$6.99**; free tier: one home, up to four assets, one service entry and viewing that history.
- Camera (`ActivityResultContracts.TakePicture`) and Photo Picker (`ActivityResultContracts.PickVisualMedia`) for nameplate and receipt photos; WorkManager + `NotificationChannel` for local reminders; `PdfDocument` + `FileProvider` + `ACTION_SEND` + SAF for export/backup; `dataExtractionRules`/`fullBackupContent` for Android backup.
- Slot-owned visual identity declared in `store/studio.json` before the UI is styled: the **eave-corner** mark, slate-blue / limewash-cream / copper-verdigris palette with ember reserved for due/overdue, and the **Service Spine** per-asset timeline component.
- Born multilingual: en-US default and ru-RU, every user-facing string a resource; a settings surface (in-app AppCompat language picker, light/dark/system theme, real behaviour preference) with persisted preferences.
- In-app privacy policy link to the Dark Factory-hosted policy; no collection — the record stays on the device (billing path is the only network-capable component).
- **No** account, server, cloud sync, ads, subscription, analytics SDK, location, contacts, microphone, Bluetooth, widget or client-side paid API key.

## Capabilities

### New Capabilities

- `home-maintenance-ledger`: offline home equipment/appliance ledger — custom assets and import, service and warranty log with undo, local due-date reminders, PDF/CSV export and share, local backup/restore, free-tier paywall, privacy and multilingual/settings baseline.

### Modified Capabilities

- (none)

## Monetization and kill criteria

- **Archetype:** `purchase_led_single_unlock` (`billing` required).
- **Paying user:** homeowner or renter responsible for the house's appliances and systems who wants an offline phone ledger without a forced account, or a buyer-ready service history at sale time.
- **What is bought:** permanent one-time unlock for unlimited homes and custom assets, recurring filter/service due-date reminders, warranty and service history, PDF/CSV export and manual backup/restore.
- **Price:** **$6.99** one-time. Net per sale ≈ **$5.94** after Play's 15% fee. Target **$200/month** → `ceil(200 / 5.9415) = 34` net sales/month.
- **Moment of payment:** when the owner adds a fifth asset, sets their first recurring filter/service reminder, or exports the home service history as PDF or CSV.
- **Rejected alternatives:** `purchase_led_repeat_sales` (static records, no honest recurring consumable, no measured repeat-sale comparable); `ads_led_utility` (occasional job, shelf monetizes by IAP, ads worsen the privacy/clutter complaints); `purchase_only_no_ads` (no discovery funnel — the one measured paid comparable is unrated at 0+ installs); subscription banned by Dark Factory rule.
- **Kill criteria:** `windowDays 60`, `minInstalls 400`, `minRevenueUsd 200` — read with `node scripts/check-outcomes.mjs --slot eave-home-maintenance`.

## Demand evidence

Full record and labels: `docs/ideation/2026-12-16-eave-home-maintenance.md`.

- **MEASURED**: `home maintenance tracker` is a rated working shelf (24/28 rated, on-topic 0.86; hand classification 17/28 strict maintenance-log apps, 21/28 with adjacents).
- **MEASURED**: Homer (`se.homeowner`) has 50K+ installs, 3.3★, 248 reviews, IAP declared; Housed (`com.local.housed`) has 1K+ installs, 3.6★, 18 reviews, IAP declared; Housemindr (5K+) and Home Maintenance Planner (1K+) declare IAP; a paid $6.99 comparable exists (Onward Software, unrated, 0+ installs).
- **MEASURED**: sampled critical reviews on Housed say only six HVAC/water-heater types can be added and a six-month fridge water-filter reminder is impossible; sampled critical reviews on HomeBeacon report a forced account whose network request fails and blocks adding a home.
- **UNVERIFIED**: willingness to pay $6.99 one-time versus a free spreadsheet or incumbent free tier; the 8.5% implied free-to-paid conversion; "Eave" Play title and class-9 trademark clearance.

## Non-goals

No account, server, cloud sync or analytics; no ads or subscription; no invoice/accounting suite; no map/routing; no solar/inverter telemetry integration; no home-inspection punch-list walk (overlaps queued `unit-walk`); no home-screen widget in v1.

## Impact

- New isolated Android slot only; harness, scripts, docs and other slots unchanged.
- Dependencies: Compose, Navigation 3, DataStore, WorkManager, Play Billing capability. No paid AI SDK, no client secret.
- Permissions: `CAMERA` (optional, for nameplate/receipt capture) and `POST_NOTIFICATIONS` (Android 13+, for local due-date reminders); gallery uses the Photo Picker, files use SAF, export uses `FileProvider`/`ACTION_SEND`. No other dangerous permission.
- Device testing on the A40 (`R58MB3SGZVL`) before checkpoint 1.5; `/release` and Play work stay in phase 2 behind the recorded owner approval.
