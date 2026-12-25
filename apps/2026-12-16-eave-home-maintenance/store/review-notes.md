# Reviewer notes — Eave: Home Maintenance

Everything a Play reviewer needs to reach the free and paid parts of the app. No credentials are
needed anywhere in this file.

## App access declaration

**No login or account exists.** Eave has no sign-in, no email/password, no Google sign-in and no
2FA. The demo-account fields of the App access dialog do not apply, and reviewer demo credentials
are **not applicable** — there is no account to provide and none to create.

The app does sell a one-time in-app product (`eave_unlock`, $6.99 base price; Google Play displays
the localized price). For the console's App access question about restricted sections, the paid
features are reachable through the app's unlock screen and Play Billing. Reviewers cannot be asked to
buy; Google Play's standard route for granting paid content in review is a **promo code** for the
one-time product (created by the account owner under Monetization with Play → Promotions once
`eave_unlock` exists), entered in the access-credentials dialog's free-form field
`Другие данные, которые требуются для входа`. No promo code is stored in this repository. A reviewer
who redeems nothing can still exercise the free tier described below, including taking a full backup
and importing their own records. For internal or license-tester accounts, the unlock can also be
activated with a Google Play test purchase / license testing; purchase state is always confirmed
through Google Play Billing and is never restored from a backup file.

## What works with no purchase (free tier)

- **Home overview:** opens on launch and shows the home with its assets and upcoming due dates.
- **Up to 4 custom assets:** add assets of any type (for example a fridge water filter, boiler, sump
  pump, septic, roof or gutters) with name, make, model, serial, install date and warranty end.
  Nameplate photos are available on the free tier too, using the system camera intent or the system
  Photo Picker. Adding a fifth asset prompts the one-time unlock.
- **Up to 1 service entry:** log a service, repair, filter-change or inspection entry with date,
  kind, cost, vendor, note and an optional receipt photo; view entries on the asset's timeline,
  edit or delete with undo.
- **Your ledger stays readable:** the local ledger is not hidden or deleted when an entitlement is
  missing or lost.
- **Free own-data portability:** manual full backup and restore (a ZIP archive with the ledger and
  referenced photos; older plain-JSON backups are still accepted) and CSV or pasted-text import are
  free. Reminders carried in a backup or import are stored, but are not scheduled until the unlock
  is active.
- **Reminders list:** due, overdue and warranty tasks remain visible in the in-app Reminders list
  even if notification permission is denied; creating new recurring reminders and receiving local
  notifications are part of the unlock.
- **Settings:** change theme (system/light/dark), in-app language (English / Russian), haptic
  feedback, and open the privacy policy.
- **About:** shows the app information and opens the privacy policy link.
- **Unlock screen:** opens for free, shows what the one-time purchase includes, and offers
  **Restore a purchase** for an account that already owns it.

## Included in the one-time purchase (`eave_unlock`, $6.99 base price)

The single product is a non-consumable one-time unlock. It is not a subscription, has no trial, and
does not renew. Buying it once unlocks permanently:

- **Unlimited custom assets and service entries** (the free tier allows up to 4 assets and 1
  service entry).
- **Recurring service reminders and warranty due-date reminders** — local notifications scheduled
  on the device with WorkManager and a NotificationChannel; no account, no server, no remote push
  and no exact alarms. Android does not guarantee exact-second delivery: Doze or App Standby may
  delay a notification, while due and overdue tasks stay visible in the Reminders list. Android 13+
  asks for notification permission when reminders are used.
- **PDF and CSV formatted service-history export** — a readable PDF service-history report
  (English or Russian, following the app language) and a UTF-8 CSV of assets, reminders and service
  entries, shared through Android's share sheet or saved to a folder with the system file picker.
  The CSV can be imported back; manual backup/restore and CSV or pasted-text import stay free.

Without the active unlock, paid actions route to the unlock screen; existing data is never hidden or
deleted because of entitlement state.

## How to test import, backup and restore

- **Import from pasted text:** open the import action, paste one asset per line and confirm. Each
  line's first field is the asset name; fields may be separated by `|`, a tab, `;` or `,`. Optional
  tokens are ISO dates (`yyyy-MM-dd`, first becomes install date and second warranty end), a positive
  month count (`6`, `6 months`, `6mo`) for a recurring interval, and make/model text. For example:
  `Fridge water filter | 6 months | 2026-01-15 | 2027-01-15`
  The import creates a new home for the parsed assets and reports skipped lines with reasons.
- **CSV import:** the same screen accepts a CSV file through the system file picker, including the
  format exported by the app (`# Assets`, `# Reminders` and `# Service entries` sections). Exported
  text is formula-neutralized (`=`, `+`, `-`, `@`, tab, carriage return) and dates are ISO.
- **Backup and restore:** manual backup writes a ZIP archive containing `ledger.json` (schema v2)
  and the referenced photos, and restore reads either that ZIP or a legacy plain-JSON backup through
  the system file picker (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`). Restore merges records
  by id; a backup made on one device can be restored on another. A backup never carries or restores
  purchase entitlement.

## Other review notes

- **No ads.** No advertising SDK is present and no ads appear on any screen.
- **Local storage with OS-managed backup.** All records, photos, reminders and settings live in the
  app's private storage on the device. There is no account, no developer server, no analytics and no
  cloud sync. The app's own code opens no network connection and sends nothing to the developer. The
  only network-capable components are Google Play Billing (buying or restoring the one-time unlock)
  and Google Play In-App Review when the user taps Rate app. If the user enables Android's own
  backup or device-to-device transfer, Android/Google may copy the ledger, photos and settings to
  the user's own Google account or device; the local purchase cache (`billing_state`) is excluded
  from both, so entitlement is confirmed through Google Play.
- **Permissions:** only `POST_NOTIFICATIONS` on Android 13+ (local reminders only); denying it
  leaves the Reminders list and the rest of the app usable. The app does **not** request the
  `CAMERA` permission: nameplate/receipt photos use the system camera intent
  (`ActivityResultContracts.TakePicture`) or the system Photo Picker, so no runtime camera prompt
  appears.
- **No cloud sync, no OCR scanning, no AI, no account and no home-screen widget.** Copy and
  screenshots describe only the features listed above.
- **Local data only:** uninstalling the app or clearing its storage removes the local ledger and
  photos; a manual backup is the way to carry the ledger between devices.
- **Evidence of build under review:** this build is in phase 1 (development). The store pack and
  screenshots are produced from the signed release build in phase 2 after the owner's recorded
  release approval; the on-device verification record (`device-verification.json`) has not been
  produced yet, and neither phase-2 store assets nor the signed release build exist yet in this
  repository state.
