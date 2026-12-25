# Play Console data safety answers — Eave: Home Maintenance

Complete before Play Console submission. Must match the privacy policy and actual code/SDK
behaviour. Even an app that collects no user data must file the form.

## Does the app collect user data?

**Yes — one data type, transmitted by the bundled Google Play Billing Library.**

"Collect" in Data safety means transmitting data off the device. Three layers, and each matters:

- **The app's own code collects and sends nothing.** Every home, custom asset, service entry,
  reminder and attached nameplate or receipt photo stays in the app's private storage on the device.
  The app has no account, no analytics, no ads and no server of its own, and it works fully offline.
- **The Google Play Billing Library does transmit**, and a bundled SDK that transmits must be
  declared. It sends the purchase it is completing to Google Play so the one-time `eave_unlock`
  purchase can be completed and restored. The developer receives no copy.
- **Android Auto Backup / device-to-device transfer is an operating-system feature.** When the user
  enables it, Android may copy the app's ledger, photos and settings to the user's own Google
  account or new device; the developer receives nothing, and the app does not control that copy.
  The local purchase cache (`billing_state`) is excluded from both backup and device transfer.

## Data types (check all that apply)

| Category | Collected? | Shared? | Purpose | Ephemeral? |
|----------|------------|---------|---------|------------|
| App activity | No | No | — | — |
| Location | No | No | — | — |
| Personal info | No | No | — | — |
| Financial info | Yes | No | App functionality | No |
| Photos / videos | No | No | — | — |
| Files / docs | No | No | — | — |
| Device IDs | No | No | — | — |
| Diagnostics / crash | No | No | — | — |

**Financial info — purchase history.** The product ID (`eave_unlock`) the user bought and its
entitlement state, transmitted by the Google Play Billing Library to Google Play so the one-time
unlock can be completed and restored. Payment instruments are handled entirely by Google Play and
never reach the app. The developer has no server and receives no copy of the transaction. Not shared,
not ephemeral. `store/listing.json`'s `dataSafety` block carries this same row, purpose
`App functionality`.

**Photos / videos — not collected.** Nameplate and receipt photos are captured with the system
camera intent (`ActivityResultContracts.TakePicture`) or chosen through the Android Photo Picker,
copied into the app's private storage, and never transmitted off the device except when the user
themself shares an exported or backed-up file.

**Files / docs — not collected.** CSV/text imports, PDF/CSV exports and manual backup ZIP or JSON
archives are read or written only through the system file picker or share sheet at the user's
request.

## Manifest permissions, as the shipped artifact declares them

The slot's own manifest (`app/src/main/AndroidManifest.xml`) declares one runtime permission:

- `android.permission.POST_NOTIFICATIONS` — Android 13+ only, requested at runtime from the
  Reminders screen; used solely for local due-date and warranty reminders scheduled with
  `WorkManager` and `NotificationChannel` (`NotificationManagerCompat`). No remote push, no exact
  alarm and no server. Denial leaves the Reminders list showing due/overdue/warranty tasks and the
  rest of the app usable.

The app does **not** declare `android.permission.CAMERA` and never requests it: photographing a
nameplate or receipt uses the system camera intent (`ActivityResultContracts.TakePicture`) or the
system Photo Picker, so no camera runtime permission is needed. A `uses-feature`
`android.hardware.camera required="false"` declaration keeps the app installable on devices without a
camera.

Neither permission is used by the app's own code to transmit anything.

The bundled libraries merge these normal permissions/declarations into the packaged manifest:

- `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` — merged by the Google
  Play libraries and used only for Play Billing (purchase/restore) and Play In-App Review.
- `com.android.vending.BILLING` — Google Play Billing permission.
- `android.permission.WAKE_LOCK`, `android.permission.RECEIVE_BOOT_COMPLETED` and
  `android.permission.FOREGROUND_SERVICE` — merged by AndroidX WorkManager for local reminder
  scheduling (measured in the last generated debug merged manifest; the release merged manifest
  must be re-read in phase 2).
- `com.gexetr.eavehomemaintenance.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` — merged by Play
  library/AndroidX components as a signature-level internal permission.

No code under `app/src/main/java` opens a socket; the only network-capable components are the
bundled Play libraries. No location, microphone, contacts, storage or advertising-ID permission is
declared or requested. Gallery selection uses the system Photo Picker (`PickVisualMedia`), and
exports, imports and backups use the Storage Access Framework, so no storage permission is required.

## Third-party SDKs

1. Google Play Billing Library 9.1.0 — transmits purchase data to Google Play to complete and
   restore the one-time `eave_unlock` unlock; <https://developer.android.com/google/play/billing>
2. Google Play In-App Review (Play Core KTX) — opens Google Play's review flow when the user taps
   Rate app; the app passes it no ledger, photo, account or usage data.
   <https://developer.android.com/guide/playcore/in-app-review>

## Security practices

- [x] Data encrypted in transit (HTTPS) — the Play Billing call to Google Play is over TLS, and
      `res/xml/network_security_config.xml` sets `cleartextTrafficPermitted="false"` for the app.
      No developer server exists and no app data is sent.
- [ ] Users can request deletion (if accounts exist) — not applicable, the app has no accounts.
- [x] Account deletion path documented — the app has no accounts, so no account-deletion mechanism
      is required; local data is removed by clearing app storage or uninstalling the app, and the
      user can delete individual records in the app.
- [x] Backup rules (`res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`) keep
      `billing_state` out of cloud backup and device-to-device transfer; ledger, photos and settings
      are included because they belong to the user's own Android backup.

## Ads and content declarations

- **Ads:** No — no advertising SDK is present and no ads appear on any screen.
- **Content rating questionnaire branch:** "All other app types" (`notes`); no age-restricted
  content, no user-to-user content sharing, no gambling, no location sharing.
- **In-app purchases:** Yes — one digital good, the one-time non-consumable `eave_unlock` ($6.99
  base price; Google Play displays localized price and taxes). A free tier exists with up to 4
  assets (photos included) and 1 service entry; manual backup/restore and CSV/text import are free.
- **Target audience:** adults only (18+); not directed at children or enrolled in Families.

## Agent note

Run `.agents/skills/android-official/play-play-policy-insights/` before marking ready.
