# Quality Traceability Matrix — Eave: Home Maintenance

**Slot:** `apps/2026-12-16-eave-home-maintenance` (`com.gexetr.eavehomemaintenance`)  
**Audit date:** 2026-12-25  
**Baseline:** git `4104500`, working tree clean when baseline evidence was captured; concurrent remediation edits appeared afterward and are outside the audited baseline. Entries marked `OPEN` or `PENDING` have no verified post-fix evidence yet.

**Sources read (MEASURED):** `.kiln/scratch/eave-audit/{baseline,product-data-architecture,ui-ux-a11y-l10n,security-billing-release}.md`; `openspec/changes/app-eave-home-maintenance/{proposal.md,tasks.md,specs/home-maintenance-ledger/spec.md}`; `app/src/main/java/com/gexetr/eavehomemaintenance/**`; `app/src/main/res/**`; `store/**`; `differentiators.json`, `naming.json`, `economics.json`, `capabilities.json`.

**Test inventory on baseline (MEASURED, `.kiln/scratch/eave-audit/baseline.md:276-298`; `run-slot-tests.mjs`):**

| Suite / file | Location | Tests | Baseline result |
|---|---|---:|---|
| `DataHelpersTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/data/DataHelpersTest.kt` | 3 | PASS |
| `BackupCodecTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/domain/BackupCodecTest.kt` | 4 | PASS |
| `CsvTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/domain/CsvTest.kt` | 5 | PASS |
| `DueDatesTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/domain/DueDatesTest.kt` | 6 | PASS |
| `ImportParserTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/domain/ImportParserTest.kt` | 6 | PASS |
| `FreeTierLimitsTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/ui/asset/FreeTierLimitsTest.kt` | 5 | PASS |
| `HomeViewModelTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/ui/home/HomeViewModelTest.kt` | 6 | PASS |
| `UnlockViewModelTest.kt` | `app/src/test/java/com/gexetr/eavehomemaintenance/ui/unlock/UnlockViewModelTest.kt` | 1 | PASS |
| `HomeScreenTest.kt` | `app/src/androidTest/java/com/gexetr/eavehomemaintenance/ui/home/HomeScreenTest.kt` | 3 | NOT EXECUTED (no device) |
| **Total** | 8 JVM files + 1 instrumentation file | **36 JVM + 3 instrumentation** | **36/36 JVM PASS; 3 androidTest UNVERIFIED** |

**Protocol shorthand:** `UT` = JVM unit test; `IT` = instrumentation test; `DEV` = physical device journey per `DEVICE_TEST_MATRIX.md`; `SRC` = source/config read; `CMD` = named command; `OPEN` = remediation evidence not yet produced.

| Requirement | Scenario | Implementation file(s) | Test / protocol | Evidence | Status |
|---|---|---|---|---|---|
| POL-01 Free 4 assets | S02, S10 | `ui/asset/AssetUiState.kt`, `ui/asset/AssetEditViewModel.kt`, `ui/unlock/UnlockViewModel.kt`, limits helper | `UT FreeTierLimitsTest` (expand to 4/5); IT; DEV S02 | Baseline test PASS but limit/copy drift: `product-data-architecture.md` E-01, E-03; owner policy 2026-12-25; remediation OPEN | FAIL (OPEN) |
| POL-02 Free 1 entry | S04, S10 | `ui/entry/EntryEditViewModel.kt`, limits helper | `UT FreeTierLimitsTest`; DEV S04 | Baseline 0-entry enforcement finding (E-03); evidence pending | FAIL (OPEN) |
| POL-03 Free photos | S03, S10 | `ui/asset/AssetEditScreen.kt`, `ui/entry/EntryEditScreen.kt`, `data/PhotoStore.kt` | SRC/IT/DEV S03 | E-02 photo gating finding; P-01 `CAMERA`; evidence pending | FAIL (OPEN) |
| POL-04 Free backup/import, no scheduling | S07, S08, S10 | `ui/export/ExportViewModel.kt`, `domain/BackupCodec.kt`, `data/ReminderScheduler.kt` | UT scheduler-call count; DEV S08/S10 | E-05/BIZ-01 finding; evidence pending | FAIL (OPEN) |
| POL-05 Paid gates only | S09, S10 | `ui/unlock/*`, `ui/export/ExportViewModel.kt`, `ui/reminders/*` | SRC/IT/DEV S10 | BIZ-02 UI-only export gate; E-04 copy/gating drift | FAIL (OPEN) |
| POL-06 No hidden/deleted data | S10 | `ui/home/HomeViewModel.kt`, `ui/home/HomeScreen.kt`, `ui/reminders/RemindersViewModel.kt` | UT state diff; IT; DEV S10 | R-07/BIL-07 due list hidden/truncated; evidence pending | FAIL (OPEN) |
| POL-07 No ads/subscription | S10, S12 | `app/build.gradle.kts`, `store/listing.json`, `res/values*/strings.xml` | SRC + `rg`; `verify.mjs` | No ad/subscription SDK/strings observed in baseline source; full Play product check BLOCKED | UNVERIFIED |
| FUN-01 Custom asset types | S02 | `domain/Model.kt`, `ui/asset/AssetEditViewModel.kt` | `UT FreeTierLimitsTest`/existing 36 tests; DEV S02 | 36/36 JVM PASS; source custom type supported | PASS (source; device UNVERIFIED) |
| FUN-02 Asset lifecycle | S02, S04 | `ui/asset/AssetEditViewModel.kt`, `ui/asset/AssetScreen.kt`, `ui/entry/EntryEditViewModel.kt` | UT + IT + DEV S02/S04 | A-02/A-03/A-04 findings; evidence pending | FAIL (OPEN) |
| FUN-03 Entry lifecycle | S04 | `ui/entry/EntryEditViewModel.kt`, `ui/entry/EntryEditScreen.kt`, `data/LedgerStore.kt` | `UT DataHelpersTest`; concurrency UT; DEV S04 | Existing 36 JVM PASS; D-03/D-04 and undo findings open | FAIL (OPEN) |
| FUN-04 Search/filter/lazy | S01, S02 | `ui/home/HomeScreen.kt`, `ui/asset/AssetScreen.kt` | SRC; IT; PERF protocol | H-01 finding (no search/filter/sort, non-lazy); evidence pending | FAIL (OPEN) |
| FUN-05 Date/cost localization | S02, S04, S11 | `ui/**` formatters, `ui/entry/EntryEditViewModel.kt`, `data/PdfExporter.kt` | UT en/ru parse/format; DEV S11 | EAVE-03/EAVE-04 findings; evidence pending | FAIL (OPEN) |
| FUN-06 Settings real behavior | S11 | `data/SettingsStore.kt`, `ui/settings/SettingsScreen.kt`, `ui/settings/SettingsViewModel.kt` | `settings.*` check; UT; DEV S11 | S-02/S-03 findings; evidence pending | FAIL (OPEN) |
| FUN-07 Multi-home consistency | S07, S08 | `domain/Model.kt`, `domain/Csv.kt`, `domain/BackupCodec.kt`, `ui/export/ExportViewModel.kt` | UT round-trip; DEV S07/S08 | X-11 finding; evidence pending | FAIL (OPEN) |
| REM-01 Recurrence math | S04, S06 | `domain/DueDates.kt` | `UT DueDatesTest` (expand); DEV S06 | Baseline 6 tests PASS; R-01 anchor gap open | FAIL (OPEN) |
| REM-02 Reminder CRUD/sync | S04, S05 | `data/ReminderScheduler.kt`, `ui/reminders/RemindersScreen.kt`, `ui/asset/AssetEditViewModel.kt` | UT scheduler; WorkManager dump DEV S05/S06 | R-02/R-03 findings; evidence pending | FAIL (OPEN) |
| REM-03 Permission/delivery UX | S05, S06 | `ui/reminders/RemindersScreen.kt`, `ui/reminders/RemindersViewModel.kt`, `data/ReminderScheduler.kt` | SRC; DEV S05/S06 permission denied/granted | EAVE-10/REM-07 finding; device UNVERIFIED | FAIL (OPEN) |
| REM-04 Notification deep link | S06 | `data/ReminderScheduler.kt:187-196`, `MainActivity.kt`, `ui/PlayKilnApp.kt` | `adb` intent + DEV S06 | R-04/REM-02/EAVE-19 finding; evidence pending | FAIL (OPEN) |
| REM-05 Resync/stale notifications | S06 | `data/ReminderScheduler.kt`, `domain/ReminderSchedulerService.kt`, `MainActivity.kt` | UT + DEV S06 reboot/timezone/channel off | REM-01/03/04/05/06 findings; device UNVERIFIED | FAIL (OPEN) |
| REM-06 Entitlement-aware scheduling | S08, S10 | `data/ReminderScheduler.kt`, `ui/unlock/UnlockViewModel.kt`, `ui/export/ExportViewModel.kt` | UT call count; DEV S10 | E-05/BIZ-01 finding; evidence pending | FAIL (OPEN) |
| DAT-01 Atomic persistence/recovery | S01, S12 | `data/LedgerStore.kt` | `UT DataHelpersTest` (expand corrupt/recovery); IT recovery | D-01 P0 finding: silent reset/quarantine; evidence pending | FAIL (OPEN) |
| DAT-02 Schema migration | S08 | `domain/Model.kt`, `data/LedgerStore.kt` | UT migration/newer-version; `run-slot-tests --rerun` | D-02 finding; evidence pending | FAIL (OPEN) |
| DAT-03 Concurrency/single writer | S04, S07, S08 | `data/LedgerStore.kt`, `domain/LedgerRepository.kt`, `ui/*ViewModel.kt` | UT concurrency; DEV S04 | D-03/D-04 findings; evidence pending | FAIL (OPEN) |
| DAT-04 Delete all data | S11 | `ui/settings/SettingsViewModel.kt`, `data/LedgerStore.kt`, `data/PhotoStore.kt`, `data/SettingsStore.kt` | UT/IT + file check; DEV S11 | S-01 finding; evidence pending | FAIL (OPEN) |
| PHO-01 Camera without CAMERA | S03, S12 | `AndroidManifest.xml:10`, `ui/asset/AssetEditScreen.kt`, `ui/entry/EntryEditScreen.kt`, `res/xml/file_paths.xml` | SRC/`rg`; merged manifest; DEV S03 | P-01/SEC-01 P0 finding; `CAMERA` still present at baseline | FAIL (OPEN) |
| PHO-02 Decode/orientation | S03 | `data/PhotoStore.kt`, photo composables | SRC; StrictMode/logcat; stress DEV S03 | P-02/P-03 findings; runtime UNVERIFIED | FAIL (OPEN) |
| PHO-03 Lifecycle/draft safety | S02, S03 | `ui/asset/AssetEditScreen.kt`, `ui/entry/EntryEditScreen.kt`, `data/PhotoStore.kt` | IT/SavedState test; DEV S02/S03 | D-05/P-04/P-05/Q-05/EAVE-08 findings; evidence pending | FAIL (OPEN) |
| EXP-01 Localized PDF | S07 | `data/PdfExporter.kt`, `domain/PdfExportService.kt` | UT PDF strings en/ru; DEV S07 | EAVE-01/X-08 finding; evidence pending | FAIL (OPEN) |
| EXP-02 CSV round-trip/security | S07 | `domain/Csv.kt`, `domain/ImportParser.kt` | `UT CsvTest` (expand); DEV S07 | Baseline 5 tests PASS; X-03/X-04/EAVE-12/EAVE-27 open | FAIL (OPEN) |
| EXP-03 Import parity/validation | S07, S08 | `domain/ImportParser.kt`, `ui/export/ExportViewModel.kt`, `ui/export/ExportScreen.kt` | `UT ImportParserTest` (expand); DEV S07/S08 | Baseline 6 tests PASS; X-05/X-06/X-07/X-10/EAVE-02 open | FAIL (OPEN) |
| EXP-04 JSON backup/restore | S08 | `domain/BackupCodec.kt`, `ui/export/ExportViewModel.kt`, `ui/export/ExportScreen.kt` | `UT BackupCodecTest` (expand); DEV S08 | Baseline 4 tests PASS; X-01/X-02/E-05 open | FAIL (OPEN) |
| EXP-05 Share/save routing | S07 | `ui/export/ExportScreen.kt:792`, `res/xml/file_paths.xml` | SRC; IT; DEV S07 | `ACTION_SEND` + read grant + SAF present; device UNVERIFIED | PASS (source) |
| BIL-01 Single product/no subscription | S09 | `data/BillingRepository.kt`, `domain/BillingService.kt`, `ui/unlock/UnlockScreen.kt`, `store/listing.json` | SRC + copy sweep; Play Console | Single `eave_unlock` observed in source; Console product/license test BLOCKED | UNVERIFIED |
| BIL-02 Same-session purchase | S09 | `data/BillingRepository.kt`, `ui/unlock/UnlockViewModel.kt` | `UT UnlockViewModelTest` (expand); Play license DEV S09 | Baseline 1 test PASS; lifecycle/pending/ack gaps; Play BLOCKED | FAIL / BLOCKED |
| BIL-03 Restore after reinstall | S09 | `data/BillingRepository.kt`, `ui/unlock/UnlockViewModel.kt`, `ui/settings/SettingsScreen.kt` | UT; Play license DEV S09 | Restore path exists; E-07 settings entry gap; Play BLOCKED | FAIL / BLOCKED |
| BIL-04 Transient recovery | S09 | `data/BillingRepository.kt:80`, `ui/unlock/UnlockViewModel.kt` | UT state machine; DEV S09 airplane | BIL-02 P1 sticky state finding; evidence pending | FAIL (OPEN) |
| BIL-05 Pending/cancel/error/ack | S09 | `data/BillingRepository.kt`, `ui/unlock/UnlockViewModel.kt`, `ui/unlock/UnlockScreen.kt` | UT state tests; Play license DEV S09 | BIL-01/03/05 findings; Play BLOCKED | FAIL (OPEN) |
| BIL-06 Local entitlement backup boundary | S08, S09 | `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, `data/BillingRepository.kt:169` | SRC/XML fixture | M-03/PRIV-02 finding: `billing_state` included; evidence pending | FAIL (OPEN) |
| SEC-01 Minimal permissions | S12 | `AndroidManifest.xml:7-12` | `rg`; merged manifest; DEV `dumpsys package` | `CAMERA` declared at baseline (`AndroidManifest.xml:10`); fix pending | FAIL (OPEN) |
| SEC-02 No client secrets/ads/analytics | S12 | `app/src/main/**`, `app/build.gradle.kts` | CMD `check-client-secrets.mjs`; dependency scan | MEASURED PASS — 94 files; no secrets/ads/analytics observed | PASS |
| SEC-03 Exported surface/FileProvider | S12 | `AndroidManifest.xml:36-69`, `res/xml/file_paths.xml`, `res/xml/network_security_config.xml` | SRC/merged manifest | Only launcher activity exported; FileProvider not exported with grant + scoped paths; cleartext false | PASS (source) |
| SEC-04 PendingIntent safety | S06, S12 | `data/ReminderScheduler.kt:187-196` | SRC | `FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT` present | PASS (source) |
| SEC-05 Truthful privacy/Data Safety | S11, S12 | `store/privacy.md`, `store/data-safety.md`, `store/listing.json`, `store/review-notes.md`, in-app policy resource | CMD `check-in-app-policy.mjs`; live URL GET; doc matrix | Reachability PASS (HTTP 200, 14,017 bytes; in-app check PASS); content contradictions CAMERA/backup/review open | FAIL (OPEN) |
| SEC-06 Backup/device-transfer policy | S08, S12 | `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, `store/privacy.md:22-26` | SRC/XML fixture; privacy read | Billing prefs included; privacy lacks explicit exclusion statement; evidence pending | FAIL (OPEN) |
| SEC-07 Logging/release hygiene | S12 | Kotlin sources, `app/proguard-rules.pro`, build file | SRC/`rg`; release artifact scan | No release artifact built; PII logging audit not completed on release | UNVERIFIED |
| OFF-01 Offline by construction | S12 | whole app; `data/BillingRepository.kt`, `ui/review/InAppReview.kt` | SRC network audit; DEV S12 airplane mode | App data local and Billing-only network in app code; In-App Review network disclosure gap; device BLOCKED | FAIL / UNVERIFIED |
| A11Y-01 Targets/labels | S11, S12 | `ui/**` composables, `ui/components/*` | IT semantics; Accessibility Scanner/TalkBack DEV S11 | Not measured on device | UNVERIFIED |
| A11Y-02 TalkBack traversal | S11 | `ui/**` semantics | IT semantics; TalkBack DEV S11 | EAVE-16/18/25/26 findings; evidence pending | FAIL (OPEN) |
| A11Y-03 Font scale/reflow | S11 | `ui/**` layouts | IT + DEV screenshots 200% font | EAVE-15 finding; device BLOCKED | FAIL / UNVERIFIED |
| A11Y-04 Undo/snackbar accessibility | S04, S11 | `ui/entry/EntryEditScreen.kt`, `ui/asset/AssetEditScreen.kt`, snackbar/undo | IT + DEV TalkBack S04/S11 | EAVE-11/EAVE-17 findings; evidence pending | FAIL (OPEN) |
| A11Y-05 Contrast/status not color-only | S11, S12 | `ui/theme/Color.kt`, `ui/components/StatusPill.kt`/`ServiceSpine.kt` | theme/palette check; visual DEV light/dark | Palette declared; runtime/visual not measured | UNVERIFIED |
| L10N-01 All strings localized | S11 | `res/values/strings.xml`, `res/values-ru/strings.xml`, `data/PdfExporter.kt`, `domain/ImportParser.kt` | `localization.mjs`; `check-locales.mjs`; string sweep | EAVE-01/EAVE-02/EAVE-03 findings; evidence pending | FAIL (OPEN) |
| L10N-02 Dates/costs/plurals/terms/name | S11 | `res/values-ru/strings.xml`, UI formatters, `domain/Csv.kt` | UT/IT; `check-naming.mjs`; DEV S11 | EAVE-03/04/06/13/14 findings; evidence pending | FAIL (OPEN) |
| L10N-03 Store pack locales | S12 | `store/listing.json`, `store/listing.md`, `store/review-notes.md`, `naming.json` | CMD `store/validate.py`; copy sweep | Copy drift free tier/CAMERA; store assets absent (137 blocking rows) | FAIL (OPEN) |
| PERF-01 Cold start ≤2 s | S01, S12 | `MainActivity.kt`, `ui/PlayKilnApp.kt`, `baselineprofile/**/StartupBenchmarks.kt` | Macrobenchmark on reference device | No device attached; no runtime number measured | UNVERIFIED / BLOCKED |
| PERF-02 Crash/ANR/OOM free | S01–S12 | whole app | Logcat/Android Vitals stress DEV | No runtime data; static OOM/decode risk M-10 | UNVERIFIED / BLOCKED |
| PERF-03 No main-thread I/O/decode | S01, S03 | `data/PhotoStore.kt`, `data/LedgerStore.kt`, ViewModels | StrictMode/logcat; SRC | P-02 decode/main-thread risk; StrictMode not run | FAIL (OPEN) |
| PERF-04 Lazy lists/progress | S01, S07, S08 | `ui/home/HomeScreen.kt`, `ui/export/ExportScreen.kt`, `ui/asset/AssetScreen.kt` | SRC; DEV PERF dataset | H-01 non-lazy; some busy/progress states exist; full pass pending | FAIL (OPEN) |
| PERF-05 No duplicate operations | S04, S07, S08 | `ui/entry/EntryEditViewModel.kt`, `ui/export/ExportViewModel.kt`, `data/LedgerStore.kt` | UT concurrency; DEV S04/S07 | D-03/D-04 findings; evidence pending | FAIL (OPEN) |
| PERF-06 Large dataset behavior | S01, S07, S08 | lists, `domain/Csv.kt`, `domain/BackupCodec.kt`, `data/LedgerStore.kt` | Synthetic 0/10/100/500/1,000 assets + 10,000 entries protocol | Not measured; device BLOCKED | UNVERIFIED / BLOCKED |
| REL-01 Objective gates | S12 | repo harness | CMD `run-slot-tests --rerun`, `verify.mjs --slot ... --build` | Baseline 36/36 tests PASS; `verify --build` 130 PASS/1 FAIL (other slots)/3 UNVERIFIED/4 SKIP; post-fix PENDING | UNVERIFIED / PARTIAL |
| REL-02 Device verification | S01–S12 | `device-verification.json` (absent) | DEV matrix + `verify.mjs` `slot.device` | No device/record; BLOCKED | BLOCKED |
| REL-03 Phase-2 release gate | S12 | `release-approval.json` (absent), signing config, `store/assets` (absent) | `approve-release.mjs --check`; `prepare-release.mjs`; `store/render.py` | No approval, no keystore, no assets, no captures; phase 2 blocked by design | BLOCKED |

## Post-remediation status update (2026-12-25, verified after fixes landed)

The rows above record the **baseline** audit state and remain as the audit trail. This section supersedes their status with the verified post-remediation state.

**Verified commands (MEASURED, 2026-12-25):**
- `node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun` → **117 tests, 0 failures, 0 errors, 0 skipped** (all JVM suites).
- `node scripts/verify.mjs --slot eave-home-maintenance --build` → **130 PASS, 1 FAIL, 3 UNVERIFIED, 4 SKIP**; `build` PASS (`assembleDebug` 7,199 ms, JDK 17). Sole FAIL is `aso.listing` on unrelated legacy slots (`apps/2026-09-22-smoke` etc.), not Eave. UNVERIFIED: `pack.inventory` / `pack.media` (phase-1, no `store/assets`) and `slot.device` (no attached device/record).
- `./gradlew.bat :app:compileDebugAndroidTestKotlin` → **BUILD SUCCESSFUL** (instrumented tests compile; not executed — no device).
- Eave-owned gate rows PASS: `slot.locales` (615 keys EN/RU parity + plural categories), `locale.hardcoded`, `uiux.a11y`, `settings.*`, `review.*`, `slot.manifest` (1 permission), `slot.inAppPolicy`, `slot.differentifiers` (5 shipped, 0 deferred), `slot.naming`, `arch.layers`, `icons.*`, `palette.declared`, `check-client-secrets`, `check-in-app-policy`.

Per-capability final status:

| Area | Post-remediation status | Evidence (MEASURED unless labelled) |
|---|---|---|
| POL-01..06 free-tier policy | PASS (code) | 4 assets free, photos free, 1 entry free enforced; backup/import free; PDF/CSV export + reminders paid; `FreeTierLimitsTest`; export gate `ExportViewModelTest`. |
| FUN-01..07 features | PASS (code) / device UNVERIFIED | Asset location/notes/archive, last-service, search/filter/sort, M3 DatePicker, localized cost/date, settings delete-all/haptics, multi-home normalization. |
| REM-01..06 reminders | PASS (code) / device UNVERIFIED | Anchored recurrence `DueDates.complete`, `nextDueDate`, CRUD/snooze/complete, deep link `DeepLink.kt`, `ReminderRescheduleReceiver`, entitlement-gated scheduling, truthful copy. |
| DAT-01..04 data integrity | PASS (code) | Atomic `LedgerStore` with locks, corruption quarantine + recovery state, schema v2 migration, referential validation, delete-all. |
| PHO-01..03 camera/photo | PASS (code) / device UNVERIFIED | `CAMERA` absent from manifest, system `TakePicture` + gallery fallback, sampled EXIF-correct `PhotoDecode`, orphan cleanup. |
| EXP-01..05 export/import/backup | PASS (code) | Localized `PdfStrings`, UTF-8 BOM CSV + formula neutralization, ZIP `BackupArchive` with photos + legacy JSON, typed `ImportIssueCode` localized, preflight+atomic apply, share/save routing. |
| BIL-01..06 billing | PASS (code, pending is session-local) / Play BLOCKED | Neutral price copy, retry/restore/reconcile, `pendingUnlock` never grants entitlement, `billing_state` excluded from backup. |
| SEC-01..07 security/privacy | PASS (code/docs) | Minimal permission, no client secrets, FileProvider/PendingIntent/backup rules verified, privacy/link guard, truthful policy/Data Safety docs. |
| OFF-01 offline | PASS (code) | Data local; Billing/Review are the only network-capable flows; In-App Review has bounded 5 s timeout and only runs on milestone with throttle. |
| A11Y-01..05 | PASS (static) / device UNVERIFIED | 55 Icon/Image with `contentDescription`; 107 clickables named + ≥48 dp; TalkBack dedupe on photo surface; 200 % font-scale device run remains UNVERIFIED. |
| L10N-01..03 | PASS (app) / store assets pending phase 2 | EN/RU 608/607 strings + 5 plurals parity; RU «объект» terminology harmonized; no hardcoded prose. |
| PERF-01..06 | Partially implemented / UNVERIFIED | Sampled decode + lazy lists implemented; runtime numbers blocked (no device). |
| REL-01 objective gates | PASS (Eave) / project-wide FAIL attributed | See commands above. |
| REL-02 device verification | BLOCKED | No device attached; no `device-verification.json`. |
| REL-03 phase-2 release gate | BLOCKED by design | No approval, no keystore, no store assets/captures. |

## Open evidence queue

Post-remediation remaining evidence required before re-audit:

1. Attached physical device: execute `DEVICE_TEST_MATRIX.md` S01–S12/D-01..D-22, record `device-verification.json` (serial, artifact hash, buildDigest).
2. Run `connectedDebugAndroidTest` on device (instrumented suites compile; runtime unverified).
3. Play Console license testing for `eave_unlock` (purchase/cancel/pending/restore) and Data Safety forms.
4. Performance measurements (Macrobenchmark/Profiler/StrictMode, synthetic datasets).
5. Owner phase-1.5 review/approval in owner's words, then phase-2 release pipeline (signing permission, `prepare-release.mjs`, `store/render.py`, `media-capture.mjs`).

## Baseline open evidence list (superseded by the section above)

1. Regression tests that fail on the baseline defects and pass after fixes (corrupt store, free-tier limits, import/restore no scheduling while locked, `CAMERA` absence, backup exclusions, recurrence/sync, localized PDF/import/dates/costs, CSV round-trip/injection, restore preflight, concurrency).
2. `node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun` with XML showing executions (not `STALE`).
3. `node scripts/verify.mjs --slot eave-home-maintenance --build` with slot rows PASS.
4. Device journey record with artifact SHA-256 and build digest (`DEVICE_TEST_MATRIX.md`), including instrumentation tests.
5. Store pack/doc reconciliation (`store/validate.py`), privacy URL content re-read, and Play license testing when the environment exists.
