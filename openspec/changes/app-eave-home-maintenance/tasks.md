# Tasks: app-eave-home-maintenance

## Recorded decisions

- [ ] 0.1 Scaffold `apps/<date>-eave-home-maintenance/` with `scripts/new-slot.mjs --economics docs/ideation/plans/eave-home-maintenance.economics.json --differentiators docs/ideation/plans/eave-home-maintenance.differentiators.json --naming docs/ideation/plans/eave-home-maintenance.naming.json --spec app-eave-home-maintenance`; verify the slot exists with `com.gexetr.eavehomemaintenance` and copies of the three plans; move the proposal and plan files into `apps/<slot>/docs/` and re-point the contract refs per `docs/ideation/README.md`.
- [ ] 0.2 Enable `billing` in `capabilities.json` (and only `billing`) and verify `node scripts/check-economics.mjs --slot eave-home-maintenance` passes.
- [ ] 0.3 Author `store/studio.json` before any UI styling: eave-corner mark, slate-blue / limewash-cream / copper-verdigris palette with ember reserved for due/overdue, per-shot headlines/kickers, `featureTagline`, `featurePill`; verify the file is present and names the full palette block.

## 1. Domain core, data layer and tests

- [ ] 1.1 `[Build]` `domain/Model.kt` — `Home(id, label, address, createdAt)`, `Asset(id, homeId, name, typeLabel, make, model, serial, installDate, warrantyEnd, photoRefs, intervals)`, `ServiceEntry(id, assetId, date, kind, cost, vendor, note, receiptPhotoRef)`, `ReminderSpec` and `DueTask`; no fixed appliance-type enum restricting new assets. Verify with a JVM unit test creating a "Fridge water filter" custom asset and compiling.
- [ ] 1.2 `[Build]` `data/LedgerStore.kt` — versioned JSON document in app-private files, atomic write (temp + rename), tolerant read of missing/corrupt file returning empty ledger; verify with unit tests for round-trip, corrupt-file read and process-restart identity.
- [ ] 1.3 `[Build]` `domain/DueDates.kt` — derive next due date from interval + last done date or warranty end, overdue detection; verify unit tests cover six-month filter, annual boiler, warranty expiry and advance-by-interval after a logged service.
- [ ] 1.4 `[Build]` `domain/Csv.kt`, `domain/ImportParser.kt`, `domain/BackupCodec.kt` — RFC-4180 CSV export of assets and entries, CSV/clipboard import reporting imported/skipped counts and never silently dropping unparseable rows, JSON backup encode/decode; verify with unit tests for export row counts, delimiter variants, partial import counts and backup round-trip.
- [ ] 1.5 `[Build]` `data/SettingsStore.kt` — `preferencesDataStore` preferences for theme mode and a real behaviour preference (e.g. confirm-before-delete / due-soon window), exposed through a repository/ViewModel flow; verify with unit test that defaults persist and edits survive re-read.
- [ ] 1.6 `[Gate]` `node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun` passes and the unit tests include failing-leg fixtures for corrupt store, skipped import rows and backup mismatch.

## 2. Theme, components, shell and settings

- [ ] 2.1 `[Build]` `ui/theme/Color.kt`, `Shape.kt`, `Type.kt`, `Theme.kt` — slot palette matching `store/studio.json` (slate-blue, limewash-cream, copper-verdigris, ember), explicit light and dark mappings, no dynamic colour and no default purple seed; verify `scripts/core/palette.mjs`/`verify.mjs --slot eave-home-maintenance` palette checks after scaffold.
- [ ] 2.2 `[Build]` `ui/components/Brand.kt`, `ServiceSpine.kt`, `StatTile.kt`, `StatusPill.kt`, `EmptyState.kt` — slot-owned eave-corner mark, Service Spine timeline with nameplate strip, warranty tag, due-date tabs (text + shape, not colour alone) and fold-out entry cards; UI iconography sourced from the Dark Factory's allowlisted set with `icons/provenance.json` and licence text. Verify components render in a preview/test and `uiux.*`/`icons.*` checks are clean.
- [ ] 2.3 `[Build]` `MainActivity.kt`, `ui/PlayKilnApp.kt` — Navigation 3 `NavDisplay` with `rememberNavBackStack`, root `Surface` for `contentColor`, edge-to-edge, `safeDrawing` + `imePadding` handling, `adjustResize`, predictive back, window size class / list–detail scene for wide screens; verify `uiux.*` findings clean and the app launches on the device.
- [ ] 2.4 `[Build]` `ui/settings/SettingsScreen.kt` + `SettingsViewModel.kt` — reachable settings surface with in-app AppCompat language picker (en-US, ru-RU; `AppCompatDelegate.setApplicationLocales`, no `ACTION_APP_LOCALE_SETTINGS`, no `android:localeConfig`), light/dark/system theme, and the real behaviour preference; privacy-policy row opens the declared HTTPS URL. Verify `settings.*` checks are clean and the preference changes observable behaviour.
- [ ] 2.5 `[Build]` `res/values/strings.xml` + `res/values-ru/strings.xml`, `res/xml/locales_config.xml` — every user-facing string and accessibility label is a resource, real Russian translation with no placeholders, no pseudolocale; verify `locale.*` checks are clean and `node scripts/check-locales.mjs --slot eave-home-maintenance` passes.

## 3. Screens

- [ ] 3.1 `[Build]` `ui/home/` — home overview, asset list, due/overdue list; verify an asset added and an empty home both render, and due states show text/shape.
- [ ] 3.2 `[Build]` `ui/asset/` — add/edit custom asset with all fields, camera capture via `ActivityResultContracts.TakePicture` + `FileProvider` and nameplate via `ActivityResultContracts.PickVisualMedia`, permission request only on camera tap; verify on-device add, edit, camera and picker paths.
- [ ] 3.3 `[Build]` `ui/entry/` — log/edit/delete a service entry with date, cost, vendor, note, receipt photo and undo snackbar/action; verify edit produces no duplicate and undo restores a deleted entry.
- [ ] 3.4 `[Build]` `ui/reminders/` — recurring interval editor and reminder list, `POST_NOTIFICATIONS` request on first reminder, overdue fallback when denied; verify interval advance after service entry.
- [ ] 3.5 `[Build]` `ui/export/` — export sheet for PDF/CSV, `PdfDocument` writer, share via `FileProvider` + `ACTION_SEND`, save via `ACTION_CREATE_DOCUMENT` (SAF), import via `ACTION_OPEN_DOCUMENT` + `ClipboardManager`, JSON backup/restore via SAF with replace/merge choice; verify each handoff on the device.
- [ ] 3.6 `[Build]` `ui/unlock/` — single paywall sheet with one price, restore path, gating at fifth asset / first recurring reminder / export only; verify the free tier (1 home, 4 assets, 1 entry, view history) works without purchase and the gated actions open the sheet.
- [ ] 3.7 `[Gate]` no screen renders a hardcoded user-facing string; `locale.hardcoded` check is clean.

## 4. Platform, capabilities, reminders and store drafts

- [ ] 4.1 `[Build]` `app/src/main/AndroidManifest.xml` and `app/build.gradle.kts` — declare only `CAMERA` and `POST_NOTIFICATIONS` in the app manifest, wire the `billing` capability, WorkManager and `NotificationChannel` scheduler (`data/ReminderScheduler.kt`), `dataExtractionRules`/`fullBackupContent` with cloud backup and device transfer separated, `FileProvider` paths; verify merged manifest and build.
- [ ] 4.2 `[Store]` `store/privacy.md` and `store/data-safety.md` — record stays on device, billing path disclosed truthfully (including billing transitives measured from the merged artifact), in-app policy URL resource `translatable="false"` opening the published HTTPS policy; publish the policy with `node scripts/publish-privacy.mjs --slot eave-home-maintenance` and verify `node scripts/check-in-app-policy.mjs --slot eave-home-maintenance` passes.
- [ ] 4.3 `[Store]` draft `store/listing.json`, `store/listing.md`, `store/review-notes.md`, `store/release-notes.md` — title from `naming.json` (`Eave: Home Maintenance`, ru-RU «Eave: Журнал дома»), truthful copy, no subscription/account wording; verify `scripts/store/validate.py --validate-only` or `verify.mjs --slot eave-home-maintenance` pack checks as far as phase 1 allows.

## 5. Verification and the checkpoint

- [ ] 5.1 `[Gate]` every promise in `differentiators.json` resolved — `shipped` with a proof that resolves on disk containing its family token (`TakePicture`/`PickVisualMedia` + `ACTION_OPEN_DOCUMENT`/`ClipboardManager`; `NotificationChannel`/`WorkManager`/`NotificationManagerCompat`; `PdfDocument`/`ACTION_SEND`; `dataExtractionRules` or `fullBackupContent` + `ACTION_CREATE_DOCUMENT`) — or narrowed/dropped in writing with owner words for `core` promises.
- [ ] 5.2 `[Gate]` `node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun` passes.
- [ ] 5.3 `[Gate]` `node scripts/verify.mjs --slot eave-home-maintenance --build` compiles `assembleDebug` (no signing) and all source checks pass.
- [ ] 5.4 `[Verify]` Install the debug APK on the A40 (`R58MB3SGZVL`) and drive the journey: add home, custom asset with nameplate photo, log entry with undo, set reminder, export PDF/CSV, backup/restore, airplane-mode run, language/theme switch; record serial, artifact hash and observed screens in `device-verification.json`; verify `slot.device` PASSes.
- [ ] 5.5 `[Human]` **CHECKPOINT 1.5** — present the observed device evidence and ask the owner to approve the product; record approval only from the owner's own words with `node scripts/approve-release.mjs --slot eave-home-maintenance --note "<owner words>"`. Nothing in phase 2 (`prepare-release.mjs`, store rendering, `media-capture.mjs`, Play work) runs before this.

## Workflow follow-up

- Archive the change after the slot is approved and released, or move it to `openspec/changes/archive/` with the kill reason in its proposal if the slot is killed.
- Verify `openspec validate app-eave-home-maintenance` passes before archiving.
