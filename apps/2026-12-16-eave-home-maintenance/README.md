# Eave: Home Maintenance

**Slug:** `eave-home-maintenance`  
**applicationId:** `com.gexetr.eavehomemaintenance`  
**Idea:** Offline home equipment service-record ledger: custom assets, nameplate and receipt photos,
service history, local due-date reminders, PDF/CSV handoff, and manual backup/import — free tier up
to 4 assets with photos and 1 service entry, one-time unlock `eave_unlock` for unlimited assets and
entries, reminders and formatted export; no account, no ads, no developer server.

PlayKiln slot — isolated Android project. Factory harness lives at the repo root.

## Status (2026-12-25)

- **Current phase: phase 1 — development.** Only a debug build and source-level gates belong to this
  phase.
- **Release phase is BLOCKED** pending the owner's product review and recorded approval in their own
  words (`node scripts/approve-release.mjs --slot eave-home-maintenance --note "<owner words>"`).
  After that approval a separate publish yes is still required for Play Console submission.
- **Not yet produced:** signed release APK/AAB and release manifest, `store/assets/` store images,
  real-device screenshots, `store/provenance.json`, and the `device-verification.json` on-device
  verification record. No claim in this repository says they exist.
- The hosted privacy policy page (currently referenced by `store/listing.json`) was published from
  an earlier text. Because `store/privacy.md` changed on 2026-12-25, it must be republished in
  phase 2 with `node scripts/publish-privacy.mjs --slot eave-home-maintenance` and re-opened before
  release.

## Architecture

- **UI:** Kotlin + Jetpack Compose + Material 3 with Navigation 3; package root
  `com.gexetr.eavehomemaintenance`.
- **Packages under `app/src/main/java/com/gexetr/eavehomemaintenance/`:**
  - `ui/` — screens and state holders: `home`, `asset`, `entry`, `reminders`, `export`, `settings`,
    `unlock`, `about`, plus slot-owned `components` (`ServiceSpine`, shared primitives), `theme` and
    navigation (`PlayKilnApp.kt`).
  - `domain/` — pure logic and contracts: `Model`, `DueDates`, `ReminderPlan`, `Csv`,
    `ImportParser`, `BackupCodec`, `Validation`, `PdfStrings`, serialization and repository/service
    interfaces.
  - `data/` — local persistence and platform adapters: `LedgerStore` (file-backed JSON store with
    temp/recovery files), `SettingsStore` (Preferences DataStore),
    `PhotoStore`/`PhotoFiles`/`PhotoDecode`, `BackupArchive`, `PdfExporter`, `ReminderScheduler`,
    `ReminderRescheduleReceiver`, `BillingRepository`, `ReviewPromptStore`.
  - `di/AppContainer.kt` — dependency wiring.
- **Monetization and capabilities:** `capabilities.json` enables `billing` only. The one-time
  non-consumable product is `eave_unlock` (base price $6.99; Google Play displays localized price and
  taxes). Uses `com.android.billingclient:billing-ktx` 9.1.0 and the shared capability modules.
- **Reminders:** local WorkManager jobs + `NotificationChannel` (`work-runtime-ktx`); no exact
  alarms and no remote push. Android may delay delivery (Doze/App Standby); due/overdue/warranty
  tasks remain visible in the in-app Reminders list even when notifications are denied.
- **Review:** Google Play In-App Review (`play-review-ktx`) from the Rate app action in Settings.
- **Build:** Gradle wrapper 9.7.1, AGP 9.4.1 built-in Kotlin, Kotlin/Compose Compiler 2.3.21,
  Compose BOM 2026.09.00, `compileSdk 37`, `targetSdk 36`, `minSdk 26`, `versionName 0.1.0`,
  `versionCode 1`, R8 minify + resource shrinking on release, baseline-profile module.

## Product policy reflected in the app and copy

- **Free tier:** up to 4 assets (nameplate and receipt photos included), 1 service entry, and
  unlimited use of the local ledger; no time limit, no trial clock, no ads.
- **Paid one-time unlock (`eave_unlock`):** unlimited assets and service entries, recurring service
  reminders with local notifications, PDF and CSV formatted service-history export. One-time
  purchase, no subscription.
- **Own-data portability is free:** manual full backup/restore (ZIP with ledger and referenced
  photos; legacy plain-JSON backups accepted) and CSV or pasted-text import work without the unlock.
  Reminders restored or imported are stored, but are not scheduled until the unlock is active.
- **No entitlement loss means no data loss:** data is never hidden or deleted when the unlock is not
  active.
- **Recurrence rule (`domain/DueDates.kt`):** completing a task on date D sets the next due date to
  D + interval months, clamped to the end of a shorter month; an explicit next-due date anchors a new
  task until it is completed.
- **Permissions:** `POST_NOTIFICATIONS` only (requested at runtime on Android 13+). No `CAMERA`
  permission is declared or requested — photos use `ActivityResultContracts.TakePicture` (system
  camera intent) or the system Photo Picker (`PickVisualMedia`).
- **Storage and backup:** no account, no developer server, no analytics, no ads SDK. Ledger, photos
  and settings live in app-private storage. `res/xml/backup_rules.xml` and
  `res/xml/data_extraction_rules.xml` include ledger/photos/settings in the user's Android
  Auto Backup and device-to-device transfer, and exclude `billing_state`; entitlement is always
  confirmed through Google Play Billing. Android/Google handles that copy, not the app. Network is
  used only by Google Play Billing (purchase/restore) and Play In-App Review.

## CSV format (brief)

CSV export is RFC 4180 with CRLF rows and a **UTF-8 BOM** by default (the importer accepts with or
without BOM). It contains three sections in this order:

- `# Assets` — header `home,asset,type,make,model,serial,installDate,warrantyEnd,location,notes,archived`
- `# Reminders` — header `asset,taskLabel,intervalMonths,lastDoneDate,nextDueDate,enabled`
- `# Service entries` — header `asset,date,kind,cost,vendor,note,receiptPhoto`

Dates are ISO (`yyyy-MM-dd`), cost uses a decimal dot, booleans are `true`/`false`, and text cells
whose first character is `=`, `+`, `-`, `@`, tab or carriage return are prefixed with `'` to
neutralize spreadsheet formulas. The importer resolves headers by English or Russian aliases in any
column order and supports round-trip import of exported CSV; it rejects invalid dates/costs, duplicate
asset names and rows referencing unknown assets with typed import issues. Manual backup/restore uses
a ZIP archive (`ledger.json` schema v2 + `photos/<ref>`) written/read by `data/BackupArchive.kt`;
older plain-JSON backups are still accepted on restore.

## Build and verification

Run from this slot directory (Windows: `.\gradlew.bat`; JDK 17+, Android SDK required):

```powershell
.\gradlew.bat assembleDebug            # phase-1 debug APK
```

From the repository root, the harness commands for this slot:

```bash
node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun
node scripts/verify.mjs --slot eave-home-maintenance            # source gates, no build
node scripts/verify.mjs --slot eave-home-maintenance --build    # phase-1 gates + assembleDebug
python scripts/store/validate.py --slot eave-home-maintenance --validate-only
```

Release-phase commands (`prepare-release.mjs`, `store/render.py`, `store-studio.py`,
`media-capture.mjs`) refuse to run without the recorded owner release approval and must not be run in
phase 1.

### Testing state

- Pre-audit baseline recorded in `.kiln/scratch/eave-audit/baseline.md`: `run-slot-tests.mjs
  --rerun` reported 36 unit tests across 8 suites passing.
- Current test source tree (measured 2026-12-25): `app/src/test` has **18 Kotlin files with 91
  `@Test` methods**, plus 1 instrumentation test class (`ui/home/HomeScreenTest.kt` under
  `app/src/androidTest`). Re-run the test and verify commands above to confirm the current revision;
  this README does not claim a result that has not been re-run.

## Audit and quality documents

Slot-owned durable documents live under `docs/`:

- `docs/PRODUCTION_READINESS_AUDIT.md`, `docs/SECURITY_PRIVACY_REVIEW.md`,
  `docs/QUALITY_TRACEABILITY_MATRIX.md`, `docs/PRODUCT_QUALITY_REQUIREMENTS.md`,
  `docs/RELEASE_READINESS_CHECKLIST.md`, `docs/FINAL_QUALITY_REPORT.md`,
  `docs/KNOWN_LIMITATIONS.md`, `docs/DEVICE_TEST_MATRIX.md`, `docs/PERFORMANCE_REPORT.md`,
  `docs/2026-12-16-eave-home-maintenance.md`.

The detailed specialist audit reports from the 2026-12-25 review live under
`.kiln/scratch/eave-audit/` (disposable local scratch, not committed):
`baseline.md`, `product-data-architecture.md`, `security-billing-release.md`,
`ui-ux-a11y-l10n.md`, `verify-source.txt`.

## Store pack

See `store/` for the authored Play listing and declarations (`listing.json`, `listing.md`,
`privacy.md`, `data-safety.md`, `review-notes.md`, `release-notes.md`, `checklist.md`, `graphics.md`,
`studio.json`). Store images under `store/assets/` and `store/provenance.json` do not exist yet;
they are produced in phase 2 after release approval. The current release name is `0.1.0 (1)`.

`.env.example` holds placeholders only; never commit `.env`, keystores or service-account files.
