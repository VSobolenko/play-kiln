# Reviewer notes — Eave: Home Maintenance

Everything a Play reviewer needs to reach the free and paid parts of the app. No credentials are
needed anywhere in this file.

## App access declaration

**No login or account exists.** Eave has no sign-in, no email/password, no Google sign-in and no
2FA. The demo-account fields of the App access dialog do not apply, and reviewer demo credentials
are **not applicable** — there is no account to provide and none to create.

The app does sell a one-time in-app product (`eave_unlock`, $6.99). For the console's App access
question about restricted sections, the paid features are reachable through the app's unlock screen
and Play Billing. Reviewers cannot be asked to buy; Google Play's standard route for granting paid
content in review is a **promo code** for the one-time product (created by the account owner under
Monetization with Play → Promotions once `eave_unlock` exists), entered in the access-credentials
dialog's free-form field `Другие данные, которые требуются для входа`. No promo code is stored in
this repository. A reviewer who redeems nothing can still exercise the whole free tier described
below.

## What works with no purchase (free tier)

- **Home overview:** opens on launch and shows the home with its assets and upcoming due dates.
- **One custom asset:** add a single asset of any type (for example a fridge water filter, boiler,
  sump pump, septic, roof or gutters) with name, make, model, serial, install date and warranty end.
  Adding a second asset prompts the one-time unlock.
- **Service timeline:** log service, repair, filter-change or inspection entries on that asset with
  date, kind, cost, vendor and note, view them on the asset's timeline, edit or delete with undo.
- **Settings:** change theme (system/light/dark), in-app language (English / Russian), and haptic
  feedback.
- **About:** shows the app information and opens the privacy policy link.
- **Unlock screen:** opens for free, shows what the one-time purchase includes, and offers
  **Restore a purchase** for an account that already owns it.

## Gated by the one-time purchase (`eave_unlock`, $6.99)

The single product is a non-consumable one-time unlock. It is not a subscription, has no trial, and
does not renew. Buying it once unlocks permanently:

- **Unlimited custom assets** (the free tier is limited to one).
- **Nameplate and receipt photos** — capture with the system camera or pick from the gallery.
- **Recurring intervals and warranty due-date reminders** — local notifications scheduled on the
  device with WorkManager/NotificationChannel; no account, no server and no remote push. Android 13+
  asks for notification permission the first time a reminder is created.
- **PDF and CSV export** — a PDF service-history report and a CSV of every asset and entry, shared
  through Android's share sheet or saved to a folder with the system file picker.

Without the unlock the app intentionally hides or routes these actions to the unlock screen.

## How to test import, backup and restore

- **Import from pasted text:** open the import action, paste one asset per line and confirm. Each
  line's first field is the asset name; fields may be separated by `|`, a tab, `;` or `,`. Optional
  tokens are ISO dates (`yyyy-MM-dd`, first becomes install date and second warranty end), a positive
  month count (`6`, `6 months`, `6mo`) for a recurring interval, and make/model text. For example:
  `Fridge water filter | 6 months | 2026-01-15 | 2027-01-15`
  The import creates a new home for the parsed assets and reports skipped lines with reasons.
- **CSV import:** the same screen accepts a CSV file through the system file picker, including the
  two-section format exported by the app (`# Assets` and `# Service entries`).
- **Backup and restore:** the app exposes manual JSON backup and restore through the system file
  picker (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`). Restore merges records by id; a
  backup made on one device can be restored on another.

## Other review notes

- **No ads.** No advertising SDK is present and no ads appear on any screen.
- **Offline by construction.** All records, photos and reminders live only in the app's private
  storage on the device. The app's own code opens no network connection and sends nothing to the
  developer; the only network user is Google Play Billing when the one-time product is purchased or
  restored.
- **Permissions:** `CAMERA` (only when photographing a nameplate or receipt, with a gallery picker
  that needs no permission) and `POST_NOTIFICATIONS` on Android 13+ (local reminders only). Denying
  either leaves the rest of the app usable.
- **No cloud sync, no OCR scanning, no AI, no account and no home-screen widget.** Copy and
  screenshots describe only the features listed above.
- **Local data only:** uninstalling the app or clearing its storage removes the local ledger and
  photos; a manual JSON backup is the way to carry the ledger between devices.
- **Evidence of build under review:** screenshots and the store pack are produced from the signed
  release build in the release phase; the app was exercised on the attached test device during
  development.
