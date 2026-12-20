# Play Console data safety answers — Eave: Home Maintenance

Complete before Play Console submission. Must match the privacy policy and actual code/SDK
behaviour. Even an app that collects no user data must file the form.

## Does the app collect user data?

**Yes — one data type, transmitted by the bundled Google Play Billing Library.**

"Collect" in Data safety means transmitting data off the device. Two halves, and both matter:

- **The app's own code collects and sends nothing.** Every home, custom asset, service entry,
  reminder and attached nameplate or receipt photo stays in the app's private storage on the device.
  The app has no account, no analytics, no ads and no server of its own, and it works fully offline.
- **The Google Play Billing Library does transmit**, and a bundled SDK that transmits must be
  declared. It sends the purchase it is completing to Google Play so the one-time `eave_unlock`
  purchase can be completed and restored. The developer receives no copy.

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

**Photos / videos — not collected.** Nameplate and receipt photos are captured with the camera or
chosen through the Android Photo Picker, copied into the app's private storage, and never transmitted
off the device except when the user themself shares an exported file.

**Files / docs — not collected.** CSV/text imports, PDF/CSV exports and manual JSON backups are
read or written only through the system file picker or share sheet at the user's request.

## Manifest permissions, as the shipped artifact declares them

The slot's own manifest (`app/src/main/AndroidManifest.xml`) is expected to declare two runtime
permissions:

- `android.permission.CAMERA` — requested at runtime only when the user taps to photograph a
  nameplate or receipt (`ActivityResultContracts.TakePicture` through `FileProvider`). Denial leaves
  the rest of the app and the Photo Picker usable.
- `android.permission.POST_NOTIFICATIONS` — Android 13+ only; used solely for local due-date and
  warranty reminders scheduled with `WorkManager` and `NotificationChannel`
  (`NotificationManagerCompat`). No remote push, no server. Denial disables reminders only.

Neither permission is used by the app's own code to transmit anything.

The Google Play Billing Library merges two network permissions into the packaged manifest and adds
the billing permission/services it needs to reach Google Play:

- `android.permission.INTERNET`
- `android.permission.ACCESS_NETWORK_STATE`
- `com.android.vending.BILLING`

These are used only by Play Billing for the one-time purchase; no code under `app/src/main/java`
opens a socket. No location, microphone, contacts, storage or advertising-ID permission is declared
or requested. Gallery selection uses the system Photo Picker (`PickVisualMedia`), and exports,
imports and backups use the Storage Access Framework, so no storage permission is required.

## Third-party SDKs

1. Google Play Billing Library 9.1.0 — transmits purchase data to Google Play to complete and
   restore the one-time `eave_unlock` unlock; <https://developer.android.com/google/play/billing>

## Security practices

- [x] Data encrypted in transit (HTTPS) — the Play Billing call to Google Play is over TLS, and
      `res/xml/network_security_config.xml` sets `cleartextTrafficPermitted="false"` for the app.
      No developer server exists and no app data is sent.
- [ ] Users can request deletion (if accounts exist) — not applicable, the app has no accounts.
- [x] Account deletion path documented — the app has no accounts, so no account-deletion mechanism
      is required; local data is removed by clearing app storage or uninstalling the app, and the
      user can delete individual records in the app.

## Ads and content declarations

- **Ads:** No — no advertising SDK is present and no ads appear on any screen.
- **Content rating questionnaire branch:** "All other app types" (`notes`); no age-restricted
  content, no user-to-user content sharing, no gambling, no location sharing.
- **In-app purchases:** Yes — one digital good, the one-time non-consumable `eave_unlock` ($6.99).
- **Target audience:** adults only (18+); not directed at children or enrolled in Families.

## Agent note

Run `.agents/skills/android-official/play-play-policy-insights/` before marking ready.
