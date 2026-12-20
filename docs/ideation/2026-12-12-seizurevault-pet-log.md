# SeizureVault: Dog Diary - pet seizure and epilepsy care log

Proposal for `seizurevault-pet-log` · scout shelf: narrow-angle health & care tracking · 2026-12-12

**Method note, disclosed rather than papered over:** the scout session ran read-only, so
`scan-market.mjs`, `scan-titles.mjs`, `scan-complaints.mjs` and `enrich-market.mjs` could not
execute. The shelf was read by hand from live Google Play pages and third-party Play data pages
through web fetch/search. No relevance-guard verdict is claimed; the hand classification is the
method `docs/research/2026-09-24-market-decision.md` §2.1 already adopted.

## Category and job

A dog owner managing epilepsy must record every seizure as it happens and hand the veterinarian a
dated, readable record - and the Android shelf serves that job with one dormant, account-based app
that users say has eaten years of their data.

## Demand evidence

| App | Rating | Ratings | Installs | Ads / IAP | Price |
|---|---|---|---|---|---|
| `com.rvc.phonegap` - RVC Pet Epilepsy Tracker | 2.7 | 187 | 10K+ (third-party est. ~21.5K) | no ads, no IAP | free |
| `com.mobikode.dog` - DogLog | 4.52 | 1,242 | 100K+ (est. ~130K) | ads + IAP | free; a reviewer names $40/yr for search |
| `com.ollytreeapplications.epilepsyjournal` - Epilepsy Journal (human) | 3.91 | 981 | 100K+ (est. ~108K) | ads + IAP | free |
| `com.felova.app` - Felova: Dog Seizure Tracker | unrated | 0 | ~101 | IAP | 14-day trial, then subscription |
| `app.ellika.mobile` - Ellika: Pet Seizure Diary | unrated | 0 | ~14 | none | free |
| `com.jamesclement.liberis` - MediPaws | unrated | 0 | ~147 | removed from Play 2026-08-09 | - |

**The incumbent that decides the pocket.** RVC Pet Epilepsy Tracker is the only rated
seizure-specific app: 2.7 stars from 187 ratings, 32 % of them one-star, free, last updated on
Play 2024-12-20. Its complaints name the failure precisely:

> "App was brilliant until there was some kind of update... I have been locked out... I have now
> lost 5yrs of data!" - Karina Cull, 2026-09-18
> "When you enter the day for the medication log... the day is wrong... Today is Sunday, June 8th...
> The medication log shows 'Saturday'." - Karen G, 2026-08-21
> "Lost YEARS of seizure tracking with an update that forced me out of my account." - Jessy
> Glandon, AppRecs sample

**The counter-evidence, stated not buried.** The seizure sub-shelf is a graveyard: every
seizure-specific entrant other than the incumbent is unrated, at 14-406 installs, and one was
removed. People tried the job and nobody gained traction. That is why the wedge is not "another
log" but reliability plus a vet handoff, and why the proposal rests on the *one rated incumbent's*
install base rather than on the empty sub-shelf.

**Where the money is visible.** The seizure shelf itself has no paying product; the adjacent
shelves do: DogLog earns from 130K-install pet owners (a reviewer names a $40/yr subscription for
search), the human Epilepsy Journal from 108K users, PetVitality from 37K. Pet-owner willingness to
pay is proven one shelf over, not on this one.

## The paying user, the unit and the price

- **Paying user:** the owner of a dog with epilepsy who already pays for medication and neurology
  visits and keeps a diary the vet reads.
- **Paid unit:** a permanent on-device unlock for unlimited seizure history, attached video, the
  dated vet packet (PDF + CSV) and a restorable backup file.
- **Price:** $6.99 once.
- **Moment of payment:** after the first logged seizure, when the owner asks for the vet packet or
  for more than the free 7-day history.
- **Day-1 revenue path:** a free week demonstrates the log; the owner buys the unlock from Play
  Billing before the next vet visit or when the free window fills.

## Archetype, and why the others lost

| Archetype | Verdict | Revenue reason |
|---|---|---|
| `purchase_led_single_unlock` | **chosen** | one premium capability (the durable record + vet packet), bought once by a user whose data is valuable and static |
| `ads_led_utility` | rejected | the app is used mid-seizure and at a vet visit; an interstitial over a running timer makes a medical log unusable, and a 21K-install niche cannot carry the target on ad CPMs |
| `purchase_led_repeat_sales` | rejected | nothing is consumed per use: the PDF is generated on-device, no server, no credit to re-sell |
| `purchase_only_no_ads` | rejected | a paid-only listing has no discovery against a free incumbent, and this audience is not proven ad-hostile enough to pay that price |
| `subscription` | banned | the owner's standing instruction |

Capability required: `billing`.

## The wedge, in one sentence

For a dog with epilepsy, one tap during a seizure starts an exact timer, holds the rescue dose and
the before/during/after phases on that same event, and attaches the video afterwards - and the dated
vet PDF and CSV come out of a local, account-free vault that an app update cannot empty.

## Promise contract (all `deferred` at recon)

| id | weight | stage | family | promise |
|---|---|---|---|---|
| `seizure-timer-in-the-moment` | core | during | core_operation | One tap starts an exact-duration timer with a five-minute alert, a rescue-med dose and the before/during/after phases on the same event. |
| `vault-survives-updates` | core | during | durability | The record is a local vault with no account that exports at any time, and a reinstall restores it from the owner's own backup file. |
| `vet-packet-handoff` | core | after | data_out | A dated PDF and a CSV of every event, duration, cluster flag and medication adherence leave through the share sheet or a SAF document write. |
| `medication-reminders-correct-day` | supporting | during | reminder | Per-medication reminders with a given/skipped/refused record stamped from the phone's own date, never an app calendar that can show the wrong weekday. |
| `attach-video-or-photo` | supporting | during | data_in | An event carries a short clip or photo taken with the camera or picked from the gallery, stored beside it. |
| `carry-in-the-old-diary` | supporting | before | data_in | The owner brings the CSV or PDF diary they already keep and it becomes starting history instead of a blank app. |

`jobCoverage`: before -> `carry-in-the-old-diary`; during -> `seizure-timer-in-the-moment`; after ->
`vet-packet-handoff`. The connective floor is carried by the `data_out` handoff.

## Name

Chosen from a scored field: **SeizureVault: Dog Diary** (25 chars) / ru **SeizureVault: дневник**
(21 chars).

| Candidate | Archetype | Score |
|---|---|---|
| SeizureVault | compound | 87.5 |
| PawLedger | compound | 76 |
| EpiTrail | coined | 74 |
| Clusterline | coined | 71 |
| Pet Seizure Tracker | descriptive | 60 |
| Seizure Tracker | descriptive (negative control) | 30 |

**Rejected:** EpiKeeper - an iOS app named "EpiKeeper: Auto-Injector Log" already exists, and
Play's Impersonation policy forbids trading on another app's name.

## The revenue arithmetic, with the division shown

- Price: **$6.99**
- Play service fee, small-developer tier 15 %: 6.99 x 0.15 = **$1.05**
- Net per sale: 6.99 - 1.05 = **$5.94**
- Target $250/month: 250 / 5.94 = 42.1 -> **43 sales/month**
- Kill floor $100 over 60 days: 100 / 5.94 = 16.8 -> **17 sales**

No server, so no per-user recurring cost; the record stays on the device.

## Build estimate (information only, never a criterion)

60-90 agent hours across domain store, timer, media attach, export, reminders and UI. No server, no
account, no paid API.

## Device capabilities

- camera: used - `ActivityResultContracts.TakePicture` with the system camera app, so no CAMERA
  permission is declared; without it the owner cannot photograph the seizure or its aftermath.
- photo picker / gallery: used - `ActivityResultContracts.PickVisualMedia`, which asks for no
  runtime permission; without it an existing clip or photo cannot be attached to the event.
- media playback or capture: used - `MediaPlayer` for the owner's own attached clip; without it the
  video cannot be reviewed against the log.
- microphone: not used - a seizure log is not a recording, and no audio is captured.
- location: not used - nothing in the record depends on where the owner was.
- motion sensors: not used - an accelerometer guess would be a medical claim this app does not make.
- contacts / calendar: not used - the vet's number is typed once into the pet profile.
- notifications / reminder: used - `NotificationChannel`, and the `POST_NOTIFICATIONS` runtime
  permission; without it a missed epilepsy dose is forgotten.
- home-screen widget: not used - the next dose is a notification, and a widget would duplicate it.
- share / export: used - `ACTION_SEND` with `FileProvider` for the PDF, `ACTION_CREATE_DOCUMENT`
  for the CSV; without it the vet packet cannot leave the phone, which is the whole after stage.
- Bluetooth / USB: not used - no collar, sensor or device is paired.
- files / SAF: used - `ACTION_OPEN_DOCUMENT` to bring an old diary in; without it a new user starts
  from zero and never migrates.

**Permissions:** `POST_NOTIFICATIONS` only (runtime, API 33+), plus the camera and picker intents
above, which need none. No INTERNET permission is requested, so the record cannot leave except
through the owner's own share.

## Visual direction

The mark is a paw print whose central pad is drawn as a short EEG waveform; the palette is a
night-clinic charcoal-plum field with warm amber reserved for the running timer and cool mint for
medication states, and the slot's own component is a breathing timer ring that grows with elapsed
seconds and turns from amber to red at the five-minute mark. The palette must be re-derived against
the catalogue at scaffold, since two slots may not share one.

## Kill criteria

`windowDays` 60 · `minInstalls` 400 · `minRevenueUsd` 100.

## Honest unknowns

- Whether a $6.99 one-time unlock converts at all against a free incumbent and a $40/yr general
  tracker; no P&L exists on this shelf.
- Whether the incumbent's ~21K installs are owners who chose it or clinic referrals, which decides
  whether that base can migrate.
- Whether Play classifies a seizure diary as a plain health listing or asks for medical
  declarations.
- Whether vets read the packet the way the owners hope they will.
- Canine epilepsy prevalence was not measured in this session and is not cited.

The app records; it does not diagnose, dose or advise. It is not a medical device.
