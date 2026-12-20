# Herpwright: Reptile Log

Proposal for `herpwright-reptile-log` · scout shelf: hobby & enthusiast tools · 2026-12-12

## The idea

**Category and job, in one sentence:** a keeper or small breeder of reptiles records what each
animal ate, weighed, shed, laid and was treated for, and gets that record back out as a vet-ready
sheet or a sale card without trusting it to somebody else's server.

**Paying user:** a keeper or small breeder with several animals who already pays for this job
today (ReptiCare sells a $5.99/month tier, Herpfiles $2.99/month, Reptile Keeper $3.99/month or
$19.99/year) and whose records are the animal's medical history.

**What is bought and when:** one permanent unlock of the whole ledger (unlimited animals, vet PDF,
sale card, restorable backup), taken once after the free tier (5 animals, feeding log, basic
export) has been used.

**Price:** $7.99 one-time (`purchase_led_single_unlock`, capability `billing`).

**The wedge, one sentence:** the native Android husbandry ledger whose every write is journaled
and whose backup is a file the keeper owns, which turns the record into a one-page vet PDF and a
sale card shared from the phone, at one price instead of a monthly fee.

## Demand evidence

Measured on live pages on 2026-12-12; labelled per `grounded-claims.mdc`.

| Fact | Value | Label |
|---|---|---|
| Reptile Scan (`dk.centic.reptilescanner`) | header 3.4★ / 232 reviews, review block 3.3 / 221 reviews; web system + Excel/PDF export advertised; updated 2025-12-05 | MEASURED (Play page) |
| Reptile Buddy (`com.reptilebuddy.app`) | 3.8★ from 340 reviews; genetics calculator; updated 2024-10-12 | MEASURED (Play page) |
| ReptiCare (`com.repticare.app`) | 4.2★ from 70 reviews, 1K+ downloads; $5.99/month for unlimited animals, photos and cloud sync; free tier local storage, PDF export | MEASURED (Play page) |
| RepTool (`com.RepTool`) | 3.9★ from 15 reviews; QR label generation and scanning; updated 2026-11-26 | MEASURED (Play page) |
| Herpfiles (`com.soloapplab.Herpfiles`) | ad-supported; Pro $2.99/month, lifetime $69.99 | MEASURED (Play page + herpfiles.com) |
| Reptile Keeper: Feeding Log | 73 installs, 0 reviews, 59 days old; Pro $3.99/month or $19.99/year | MEASURED (AppBrain/apppage) |
| HerpFolio (herpfolio.com) | local-first journal, no account, portable JSON backup, import of CSV/TSV/SpreadsheetML, sitter card, QR enclosure code, **$29 once, no subscription**; a browser app installed to the home screen | MEASURED (site) |
| HerpFolio on Google Play | unknown | UNVERIFIED (Play search not run this session) |

**Strength reading:** four sampled incumbents sit between 3.3★ and 4.2★ and carry **646 reviews
between them (221 + 340 + 70 + 15)**, and every one of them monetises by subscription or ads. That
is an occupied shelf with a weak mid-tier - demand evidence, not a refusal reason.

**Complaints, verbatim (MEASURED on the pages above unless noted):**

- Reptile Scan, Brennan Nowlin (2026-09-15): *"Paid for a lifetime subscription, used it for
  years, and it has completely kicked me out. I can no longer log in with my credentials…"*
- Reptile Scan, Kaĵiko (2025-03-29): *"…I have to close out the app every time I open it for the
  first time in a while otherwise no data populates at all, no animals show."*
- Reptile Scan, a Google user (2021-09-20): *"…it has not changed in over 5 years."*
- Reptile Buddy, Megan Riley (2025-02-18): *"My animals won't load… I've lost SO MUCH info from
  the past years with my animals. I'm livid."*
- Reptile Buddy, Amy Larson (2026-12-09): *"It constantly leaves out some animals from my list…"*
- ReptiCare, Mark White (2026-09-24): *"I hate that you have to pay to sync across devices, if I so
  happen to ever lose my phone… I lost everything"*
- Herpfiles (iOS), AingealDracaena (2025-01-03): *"every time I close the app it deletes it"*
  (ON RECORD, App Store page)
- RepTool, Tiffany Hines (2024-07-13): *"I really need the ability to track feedings as much as I
  do weights…"*

**What they say in common:** the record is not the user's. It lives on someone's server, it
vanishes or locks out, and the export that would rescue it sits behind a subscription.

## The strongest reason to refuse (stated, not buried)

HerpFolio already sells a local-first, one-payment, no-subscription reptile journal with import,
backup and a sitter card, for $29 once. It is a browser app rather than a Play listing (UNVERIFIED
whether a Play listing exists), it publishes no rating, and it is not native Android. But the
"offline-first, no subscription, own your data" wedge is **partly already served in this niche**,
and this proposal's distinctness rests on native-Android delivery, the vet PDF/sale card as the
primary output, and the price. If a Play-shelf app already ships that combination with a good
rating, this proposal FAILs.

## Alternatives considered (monetization)

- **`purchase_led_single_unlock` (chosen):** one premium capability bought once; the audience keeps
  animals for years and the incumbents' subscription is the complaint.
- **`purchase_led_repeat_sales` rejected:** nothing is consumed or re-served; there is no server
  cost to fund, and repeat items would cannibalise the unlock.
- **`ads_led_utility` rejected:** the shelf's complaint is about a private record being monetised;
  ads over a husbandry log trade the wedge for pennies.
- **`purchase_only_no_ads` rejected:** paid-up-front with no discovery is dead outside ad-hostile
  audiences (`docs/monetization-strategy.md` §4); the free tier is what can be found.
- **Subscription:** banned by the owner (`ideation-gate.mdc`) and the incumbents' model the
  complaints target.

## The revenue arithmetic, with the division shown

- Price **$7.99**; Play's cut 15 % -> net **7.99 × 0.85 = $6.79** per sale (at 30 %: $5.59).
- Target from the kill criteria: **$500 in 90 days**.
- Sales needed: **500 / 6.79 ≈ 74 sales** (or **500 / 5.59 ≈ 90** at 30 %).
- At an assumed 2 % install->unlock, 74 sales need **≈ 3,700 installs**; at 1 %, ≈ 7,400.
- No server, no per-user cost: the per-sale margin is the whole price minus Play's fee.

## Build estimate (information only)

Roughly 40 agent hours: Compose app, Room-backed animal/entry ledger with a journaled write path,
CSV/JSON import and backup/restore through SAF, PdfDocument vet sheet and sale card via
FileProvider, QR label per animal, reminder scheduling, tests. Estimate only.

## Kill criteria

`windowDays` 90 · `minInstalls` 3700 · `minRevenueUsd` 500

## Device capabilities

- camera: used - `ActivityResultContracts.TakePicture`; photograph each animal and its enclosure
  card; without it the sale card is text only. Manifest: `android.permission.CAMERA`.
- photo picker / gallery: used - `ActivityResultContracts.PickVisualMedia`, no runtime permission;
  without it an existing photo cannot be attached.
- media playback or capture: not used
- microphone: not used
- location: not used
- motion sensors: not used
- contacts / calendar: not used
- notifications / reminder: used - `NotificationChannel` + `WorkManager`; `POST_NOTIFICATIONS`;
  without it a feeding interval is a number the keeper must remember.
- home-screen widget: not used - the notification already reaches the keeper when care is due.
- share / export: used - `ACTION_SEND` + `FileProvider` for the vet PDF and sale card.
- Bluetooth / USB: not used
- files / SAF: used - `ACTION_CREATE_DOCUMENT` / `OpenDocument` for backup and restore.

**Permissions:** `CAMERA` (photos only), `POST_NOTIFICATIONS` (reminders),
`com.android.vending.BILLING` (the unlock). No internet, location, contacts, microphone or
Bluetooth.

**Server:** none. The ledger is local; backup is a user-chosen file through SAF.

## Job shape

- **before** -> `import-existing-collection` (`data_in`)
- **during** -> `record-each-animal` (`core_operation`)
- **after** -> `vet-ready-export` (`data_out`) and `crash-safe-backup` (`durability`)

## Name

**Herpwright: Reptile Log** (82/100), chosen over Herpfolio (collides with a live reptile
journal), Moltscape, Shedline, and the negative controls Reptile Log / Reptile Tracker.

## Visual direction

Mark: a keeper's hook over three overlapping scale shapes, read at 48dp. Palette: dark earth
charcoal with a warm ochre accent for "due now" and a cool sage for growth. The slot's own
component is a per-animal timeline card whose spine is the animal's weight curve drawn from its own
records, not a stock Material list.

## Honest unknowns

- One-time purchase vs subscription willingness: the incumbents all rent, and HerpFolio's $29-once
  price is the only one-time comparison.
- Whether the 3.3-4.2★ complaints convert to purchases rather than to silence or spreadsheets.
- That $7.99 is right; no Play app in this niche sells a one-time unlock.
- Breeder-scale needs (clutch, genetics, QR rack scanning) may pull the product larger.

## What would flip this proposal to FAIL

A hand-classified Play search showing the weak incumbents are unrated or unreachable (a dead zone
rather than a weak mid-tier), or a Play app already shipping a local-first, one-price reptile
ledger with a good rating and a large install base.
