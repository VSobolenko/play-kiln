# Product Quality Requirements — Eave: Home Maintenance

**Slot:** `apps/2026-12-16-eave-home-maintenance` (`com.gexetr.eavehomemaintenance`)  
**Date:** 2026-12-25  
**Baseline audited:** git `4104500`, working tree clean when baseline evidence was captured; concurrent remediation edits appeared afterward and are outside the audited baseline (see `PRODUCTION_READINESS_AUDIT.md`)  
**Purpose:** measurable product requirements and acceptance criteria derived from the owner's brief, the OpenSpec change `app-eave-home-maintenance`, and the owner-approved policies of 2026-12-25. No fix is claimed unless verified on disk; statuses reflect the audited baseline and remediation queue.

**Evidence labels:** `MEASURED` (command/path:line read in audit), `ON RECORD` (owner brief/OpenSpec/spec source), `INFERRED`, `UNVERIFIED`.

**Owner-approved product policy (2026-12-25, ON RECORD):**

1. **Free tier:** free = **4 assets**, **nameplate/receipt photos**, **1 service entry**, own-data **JSON full backup/restore** and **CSV import** free. Paid one-time unlock = **unlimited assets/entries**, **recurring reminder scheduling/notifications**, **PDF/CSV formatted export**. Reminders imported/restored are **not scheduled without unlock**. Data is **never hidden or deleted on entitlement loss**.
2. **Camera:** remove `CAMERA` from the manifest; use the system camera intent (`ActivityResultContracts.TakePicture`) with no runtime permission prompt; photo picker/SAF provide image input; `POST_NOTIFICATIONS` remains for reminders. Privacy/Data Safety/listing/review notes must match once code lands.
3. **Backup:** exclude `billing_state` SharedPreferences from Android cloud backup and device transfer; ledger/photos/settings may be carried by Android Auto Backup/device transfer; privacy policy must state this truthfully (no Dark Factory server; Google handles Android backup).
4. **Release:** phase 2 is blocked until owner release approval; do not render store assets or sign release artifacts.

**Status vocabulary:** `PASS` (verified baseline behavior meets criterion), `FAIL` (verified baseline violates criterion; remediation OPEN), `BLOCKED` (cannot verify due external/phase gate), `UNVERIFIED` (not measured/executed), `NOT_APPLICABLE`. `(OPEN)` marks a remediation target not yet verified.

## 1. Scenarios (S01–S12)

| ID | Scenario | Steps / trigger | Expected outcome | Baseline status |
|---|---|---|---|---|
| S01 | First launch and home overview | Fresh install, grant/deny notifications later, open app with empty ledger; kill and reopen. | Empty state explains next action; no login/account; app opens offline; process restart preserves data; cold start target measured on reference device. | **FAIL (OPEN)** — source has home UI but no device/run evidence; launch/perf UNVERIFIED; corrupt-store P0 exists. |
| S02 | Add/edit custom asset | Add custom types (fridge water filter, sump pump, septic, roof) with make/model/serial/install/warranty; edit; delete/undo; attempt 5th asset free. | Any custom type accepted; required fields validated; currency/date inputs localized; 4 assets free; 5th triggers unlock; unsaved edits protected; deleted asset undo/archive. | **FAIL (OPEN)** — free limit 1 asset vs target 4, date/cost input issues, archive/delete gaps, dirty-back loss. |
| S03 | Nameplate/receipt photos | From asset/entry tap photo; system camera opens with no runtime permission prompt; pick from gallery; cancel; process death; large/rotated image. | No `CAMERA` permission prompt; photo stored in private storage with safe filename; EXIF rotation correct; bounded decode off main thread; cancel/draft safe; missing photo placeholder. | **FAIL (OPEN)** — `CAMERA` declared/runtime requested; decode/EXIF/draft/lifecycle issues. |
| S04 | Service entry lifecycle | Log entry with date, cost (local decimal), vendor, note, receipt; edit; delete; undo; double-tap save; service advances due date. | Entry saved once; cost/date localized; undo durable/accessible; deleting/editing recomputes due date and cancels stale work; no main-thread stall. | **FAIL (OPEN)** — R-01/R-02 sync, undo timing, cost parsing, save concurrency, date display. |
| S05 | Reminders lifecycle | Create recurring interval/warranty reminder; edit/disable/delete interval; deny notifications then recover; complete due task. | Create/edit/disable/delete reflected in WorkManager; denial shows recovery path; in-app due list still works; notification/channel copy matches; stale notifications cancel. | **FAIL (OPEN)** — reminder CRUD sync, permission recovery, posted notification cancel, copy issues. |
| S06 | Recurrence and notification delivery | Service early/late, timezone change, reboot, app start after restore; tap notification cold/warm; airplane mode. | Next due date computed correctly; unique work resyncs; no duplicates; notification tap routes to asset/reminder; in-app overdue state works offline; inexact timing documented. | **FAIL (OPEN)** — anchor/sync, deep link, timezone/resync, channel recovery. |
| S07 | Export and import | Free user imports CSV/paste; paid exports PDF and CSV, shares via `ACTION_SEND`/saves via SAF; Russian locale; re-import CSV; malformed/large file. | Import free with localized skipped reasons; PDF/CSV formatted export requires unlock; PDF in active locale; round-trip preserves documented fields; limits reject bad files without mutation. | **FAIL (OPEN)** — PDF/import English, CSV round-trip/injection, import gating/limits, Export UI polish. |
| S08 | Backup / restore / Android backup | Free user creates JSON backup and restores on fresh install (merge/replace); inspect Android backup rules; simulate cloud backup/device transfer. | Manual JSON backup/restore free and complete for ledger/settings/photos per policy; preflight counts; invalid backup rejected; `billing_state` excluded from Auto Backup and device transfer; privacy states Google handles backup. | **FAIL (OPEN)** — backup completeness, restore semantics, `billing_state` inclusion, doc mismatch. |
| S09 | Purchase / restore / offline billing | Paid unlock purchase, cancel, pending, transient network failure, offline access, reinstall restore, already-owned. | Paywall shows Play localized price; pending/error states localized; transient failure retry without restart; confirmed entitlement works offline and same session; restore after reinstall; client-side limits documented. | **FAIL / BLOCKED** — sticky billing error, state/ack gaps, Play Console product/license testing unavailable. |
| S10 | Entitlement loss / policy change | Simulate entitlement false/refund/restore state change; check free limits and imported reminders. | No user data hidden or deleted; reminders imported/restored remain stored but unscheduled while locked; schedule after unlock; locked due list fully visible read-only with unlock CTA. | **FAIL (OPEN)** — import/restore schedules without unlock; due list hidden/truncated; photos/limits mismatch. |
| S11 | Settings, language, accessibility | Switch en/ru and theme; toggle haptics; set max font 200%; TalkBack walkthrough; open privacy policy; delete all data. | Every preference changes real behavior and persists; RU strings/plurals/terminology consistent; no clipping/duplicate announcements; policy reachable; delete-all clears ledger/photos/preferences/reminders. | **FAIL (OPEN)** — RU app_name/plurals/terminology, font scale/TalkBack/errors, delete-all gap, settings completeness. |
| S12 | Privacy, security and release readiness | Inspect manifest/exported/FileProvider/network/backup; scan client secrets; go offline for full journey; verify release gates. | No `CAMERA`; `POST_NOTIFICATIONS` only app permission; no secrets/ads/analytics; HTTPS-only; policy truthful and reachable; `verify.mjs --build` green; release phase blocked until owner approval. | **FAIL / BLOCKED** — CAMERA and privacy contradictions; release phase blocked by design. |

## 2. Measurable requirements

### 2.1 Free tier, entitlement and policy (POL)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| POL-01 | Free tier asset limit | Free state permits exactly **4** active assets; attempting a 5th opens unlock sheet; paid state unlimited. | Unit test on central limits constants/use case; UI test; device S02/S10. | **FAIL (OPEN)** — baseline limit drift (1 asset copy; enforcement needs alignment). |
| POL-02 | Free tier entry limit | Free state permits exactly **1** service entry; second entry opens unlock sheet; paid unlimited. | Unit test `FreeTierLimitsTest`; UI test; device S04. | **FAIL (OPEN)** — baseline E-03 free-entry limit discrepancy. |
| POL-03 | Free photos | Nameplate/receipt photo attach/replace/remove works without unlock; no paywall on photo actions; no `CAMERA` permission. | UI/source check; device S03. | **FAIL (OPEN)** — baseline gates photos and requests `CAMERA`. |
| POL-04 | Free own-data portability | JSON full backup/restore and CSV import work free with no paywall; imported/restored reminders are stored but not scheduled until unlock. | Unit test scheduler call count; UI test; device S07/S08/S10. | **FAIL (OPEN)** — baseline schedules from import/restore and has doc/UI gating mismatch. |
| POL-05 | Paid value only at target gates | Only unlimited assets/entries, recurring reminder scheduling/notifications, formatted PDF/CSV export require unlock; no other core record action is gated. | Code gate audit; UI tests for every gated/ungated action; device S10. | **FAIL (OPEN)** — copy/gating drift; export UI-only gate. |
| POL-06 | No hidden/deleted data on entitlement loss | Toggling entitlement to locked never deletes or hides homes/assets/entries/reminders; locked UI remains readable with unlock CTA; notifications unscheduled only. | Unit state test comparing ledger before/after; UI test; device S10. | **FAIL (OPEN)** — due list hidden/truncated, reminders state handling. |
| POL-07 | No ads and no subscription | No ad SDK or ad UI; no subscription/renewal string or product; only one non-consumable `eave_unlock`. | `rg`/manifest/SDK audit; `verify.mjs`; copy sweep. | **UNVERIFIED** — no ads observed in source/pack; full Play/product verification BLOCKED. |

### 2.2 Core product behavior (FUN)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| FUN-01 | Custom asset types | Any free-text asset type accepted (no fixed enum); name/make/model/serial/install/warranty persisted and restored. | Unit round-trip test; device S02. | **PASS** (source + unit tests cover custom type; device UNVERIFIED). |
| FUN-02 | Asset lifecycle | Edit/delete undo/archive behavior is predictable; archived asset hidden from active list but history retained; last service visible on asset card/detail. | Unit/UI tests; device S02/S04. | **FAIL (OPEN)** — archive/last-service/durable undo gaps. |
| FUN-03 | Service entry lifecycle | Add/edit/delete entry with date, cost, vendor, note, receipt; undo/confirm; duplicate save impossible. | Unit/UI tests; concurrency test; device S04. | **FAIL (OPEN)** — save/idempotency/undo findings. |
| FUN-04 | Search/filter/sort and lazy lists | Home/asset/entry lists use lazy layout; search/filter/sort available; 1,000 assets remain navigable without non-lazy composition. | Source inspection; UI/perf test; `PERFORMANCE_REPORT.md` protocol. | **FAIL (OPEN)** — no search/filter/sort; non-lazy evidence. |
| FUN-05 | Date/cost localization | Storage ISO-compatible; display localized in en/ru; input accepts locale decimal separator and rejects invalid values with localized error; date picker/hint provided. | Unit parse/format tests en/ru; UI test; device S11. | **FAIL (OPEN)** — ISO display, dot-only cost input. |
| FUN-06 | Settings behavior | Theme, language, haptics and confirm-before-delete/due-window preference persist and change observable behavior; privacy policy row works. | `scripts/core/settings.mjs`; device S11; unit persistence test. | **FAIL (OPEN)** — haptics/settings completeness findings. |
| FUN-07 | Multi-home consistency | Multiple homes can coexist; export/import/restore preserve home membership and distinguish same-name assets. | Unit round-trip test; device S07/S08. | **FAIL (OPEN)** — X-11 ambiguity. |

### 2.3 Reminders and recurrence (REM)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| REM-01 | Recurrence math | Next due = last done + interval (or install/warranty anchor per spec); early/late service, deletion and warranty expiry covered. | `DueDatesTest` expanded; device S06. | **FAIL (OPEN)** — R-01 anchor defect. |
| REM-02 | Reminder CRUD and sync | Create/edit/disable/delete interval updates unique WorkManager work and posted notifications; entry edits/cancel recompute. | Unit scheduler tests; WorkManager dump on device S05/S06. | **FAIL (OPEN)** — R-02/R-03/R-04/R-05. |
| REM-03 | Notification permission and delivery | First reminder requests `POST_NOTIFICATIONS`; denial shows recovery link; in-app due list works regardless; WorkManager inexactness documented; no exact alarm permission. | Source/manifest; device S05/S06 with permission denied/granted. | **FAIL (OPEN)** — permission recovery/copy findings; device UNVERIFIED. |
| REM-04 | Notification deep link | Cold and warm notification tap opens the correct asset/reminder or due list; back stack sane. | `adb` intent test + device S06. | **FAIL (OPEN)** — R-04/EAVE-19. |
| REM-05 | Resync and stale notifications | Reboot/timezone change/app start/restore re-syncs work; completed/deleted reminders cancel posted notification and work; no duplicates. | Unit + device S06 (reboot/timezone/channel off); `dumpsys` evidence. | **FAIL (OPEN)** — REM-01/03/04/05/06. |
| REM-06 | Entitlement-aware scheduling | No reminder notification/work scheduled while locked; imported/restored reminders scheduled only after unlock; locking unschedules notifications without deleting records. | Unit scheduler call count before/after unlock; device S10. | **FAIL (OPEN)** — E-05/BIZ-01. |

### 2.4 Data integrity, photos, backup and handoffs (DAT, PHO, EXP)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| DAT-01 | Atomic persistence and recovery | Writes are atomic; corrupt ledger never silently overwritten; recovery UI offers backup restore/start fresh; quarantine retained with unique name. | Unit corrupt-file test; UI recovery test; device fault simulation if feasible. | **FAIL (OPEN)** — M-01 P0. |
| DAT-02 | Schema migration | Versioned schema read/migration tested; newer unsupported version rejected without destructive write; backup round-trip. | Unit tests v1/v2/newer; `run-slot-tests --rerun`. | **FAIL (OPEN)** — D-02. |
| DAT-03 | Concurrency and single-writer | Concurrent/rapid saves/imports/restores serialize; double-tap creates one record; failed save leaves previous state. | Unit concurrency tests; device S04. | **FAIL (OPEN)** — D-03/D-04. |
| DAT-04 | Delete all data | Confirmed action clears ledger, photos, settings and cancels all reminder work; app returns to clean empty state. | Unit/instrumentation test; file/prefs inspection; device S11. | **FAIL (OPEN)** — S-01. |
| PHO-01 | Camera path without CAMERA | Manifest declares no `CAMERA`; tapping capture launches system camera via `TakePicture` with no runtime prompt; cancel returns safely; `PickVisualMedia` works without storage permission. | Manifest `rg`; merged manifest; device S03. | **FAIL (OPEN)** — M-02 P0. |
| PHO-02 | Photo decode and orientation | Decode off main thread with bounds/sampling; EXIF rotation applied; no OOM on stress; invalid format rejected gracefully. | Source/StrictMode; large-image test; device S03. | **FAIL (OPEN)** — P-02/P-03. |
| PHO-03 | Photo lifecycle and draft safety | Orphan photos cleaned after commit; missing files render placeholder; draft fields/photo path survive process death or cancellation. | Unit/UI tests; device S02/S03. | **FAIL (OPEN)** — D-05/P-04/P-05/Q-05. |
| EXP-01 | Localized PDF export | PDF labels/dates/costs follow active locale; Russian PDF has no English-only labels; receipt references valid. | Unit PDF exporter test; device S07 in en/ru. | **FAIL (OPEN)** — EAVE-01. |
| EXP-02 | CSV export/import round-trip | Documented asset/entry/reminder CSV round-trips; BOM handled; formula-leading cells neutralized; RFC-4180 quoting; stable headers. | `CsvTest`/`ImportParserTest` expanded; device S07. | **FAIL (OPEN)** — X-03/X-04/EAVE-12/EAVE-27. |
| EXP-03 | Import parity, validation and duplicates | Paste and CSV share parser/outcomes; skipped rows reported localized; size/count/length/reference validation; duplicate/preflight policy explicit. | Unit fixtures; device S07/S08. | **FAIL (OPEN)** — X-05/X-06/X-07/X-10/E-02/EAVE-02. |
| EXP-04 | Manual JSON backup/restore | Free full backup includes ledger/settings/reminder definitions and documented photo handling; restore preflight merge/replace; invalid/wrong-version rejected atomically; free policy honored. | `BackupCodecTest` expanded; UI/device S08; data comparison. | **FAIL (OPEN)** — X-01/X-02/E-05. |
| EXP-05 | Own-data export routing | Share uses `FileProvider` + `ACTION_SEND` with read grant; save uses `ACTION_CREATE_DOCUMENT`; cancelled/failed export reports no crash and no share of private unrelated files. | Source/instrumentation; device S07. | **PASS** (source-level: `ExportScreen.kt:792`, `file_paths.xml`; device UNVERIFIED). |

### 2.5 Billing (BIL)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| BIL-01 | Single product / no subscription | Only product `eave_unlock`, non-consumable one-time purchase, $6.99 base display via Play localized price; no subscription strings/API. | Source + pack audit; Play Console product config BLOCKED. | **UNVERIFIED** — source shows single product; Console setup BLOCKED. |
| BIL-02 | Same-session purchase | Successful purchase updates entitlement immediately and proceeds with gated action; confirmed access persists offline. | Unit/ViewModel test; Play license test device S09. | **FAIL (OPEN)** — BIL lifecycle findings BIL-01/03/05; device BLOCKED. |
| BIL-03 | Restore after reinstall | Settings/Unlock restore queries Play and restores entitlement without paying again; already-owned handled. | Unit test; device reinstall scenario S09 with license tester. | **FAIL (OPEN)** — restore UI gaps; Play BLOCKED. |
| BIL-04 | Transient billing recovery | Offline/transient error does not stick; reconnect/resume retries purchase/restore without process restart; last confirmed entitlement retained offline. | State-machine unit test; device S09 airplane mode. | **FAIL (OPEN)** — BIL-02 P1. |
| BIL-05 | Pending/cancel/error UX | Pending purchase visible with guidance; cancel/timeout/user-canceled handled; errors localized/actionable; entitlement acknowledge retried safely. | Unit state tests; Play license test S09. | **FAIL (OPEN)** — BIL-01/03/05. |
| BIL-06 | Local entitlement/backup boundary | Local entitlement cache is excluded from Auto Backup/device transfer; restore relies on Play, not backed-up prefs; client-side verification limit documented. | XML read; fixture; `KNOWN_LIMITATIONS.md`. | **FAIL (OPEN)** — M-03. |

### 2.6 Security, privacy and offline (SEC, OFF)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| SEC-01 | Minimal permissions | App manifest declares only `POST_NOTIFICATIONS` (no `CAMERA`, location, storage, contacts, mic, or ad ID); merged manifest shows only expected Billing transitives. | Manifest read + merged artifact check after fix; `adb dumpsys package`. | **FAIL (OPEN)** — `CAMERA` still declared (`AndroidManifest.xml:10`). |
| SEC-02 | No client secrets or ads/analytics SDKs | `check-client-secrets.mjs` PASS; no analytics/ad/crash SDK; no key literals in `app/src/main`. | `node scripts/check-client-secrets.mjs --slot eave-home-maintenance`; dependency scan. | **PASS (measured baseline: 94 files; no secrets/ads/analytics observed).** |
| SEC-03 | Exported surface and file sharing | Only `MainActivity` exported with launcher intent; `FileProvider` not exported, grants read only per intent, paths limited to `exports/` and `photos/`; no cleartext. | Manifest/XML read: `AndroidManifest.xml:36-69`, `file_paths.xml`, `network_security_config.xml:4-8`. | **PASS** (source-level; merged manifest/device UNVERIFIED). |
| SEC-04 | PendingIntent safety | Notification `PendingIntent` uses `FLAG_IMMUTABLE` (with update-current) and explicit intent. | Source read: `ReminderScheduler.kt:187-196`. | **PASS** (source-level). |
| SEC-05 | Truthful privacy/Data Safety and reachable policy | Published HTTPS URL HTTP 200; in-app policy opens same URL; policy/Data Safety/listing/review notes match actual permissions, backup behavior, network-capable SDK paths, and no-server reality. | `check-in-app-policy.mjs`; live URL GET; doc consistency matrix; `store/validate.py`. | **FAIL (OPEN)** — policy reachable PASS, content contradictions CAMERA/backup/review network. |
| SEC-06 | Backup/device transfer policy | Cloud backup and transfer rules explicit; include ledger/photos/settings; exclude `billing_state` and secrets; privacy explains Google handles backup and developer has no server. | XML read; fixture tests; privacy read. | **FAIL (OPEN)** — M-03/M-71. |
| SEC-07 | No dangerous logging/PII | No tokens/passwords/PII logged; errors do not print ledger content; debug-only tooling excluded from release. | Source/`rg` audit; `check-client-secrets`; release build review (not built). | **UNVERIFIED** — source review indicates no secrets; release artifact not built/scanned. |
| OFF-01 | Offline by construction | Fresh install with airplane mode: create home/4 assets/1 entry/photos, view history, import/backup/restore, edit/delete work with no network error/retry prompt; Billing only network-capable flow; confirm Google Play In-App Review network path is disclosed or disabled. | Device S12 airplane-mode journey; source network call audit. | **FAIL / UNVERIFIED** — code largely local; review network disclosure gap; device blocked. |

### 2.7 Accessibility and localization (A11Y, L10N)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| A11Y-01 | Touch targets and labels | Every interactive control has ≥48 dp target and accessible name; no unlabeled icon buttons. | Compose semantics/UI tests; Accessibility Scanner/TalkBack device. | **UNVERIFIED** — not measured on device. |
| A11Y-02 | TalkBack traversal | Each control/item announced once with correct role/state; form errors announced and focus moved; photo semantics complete. | TalkBack walkthrough device S11; semantics test. | **FAIL (OPEN)** — EAVE-16/EAVE-18/EAVE-25/EAVE-26. |
| A11Y-03 | Font scale and layout reflow | At 200% font in en/ru, no essential text clipped/overlapped in portrait and landscape/split-screen. | Device screenshots at 200% font; Compose UI test. | **FAIL / UNVERIFIED** — EAVE-15 risk; device absent. |
| A11Y-04 | Undo/snackbar accessibility | Undo/saved feedback is announced and reachable long enough under TalkBack/motor constraints; no occlusion by IME/nav. | Device S04/S11; UI test. | **FAIL (OPEN)** — EAVE-11/EAVE-17. |
| A11Y-05 | Contrast and status not by color alone | Text/icons meet WCAG contrast in light/dark; due/overdue uses text/shape as well as ember color. | Palette/theme checks; visual inspection; device light/dark. | **UNVERIFIED** — declared palette exists (`Color.kt`/`studio.json`); runtime/visual check not executed. |
| L10N-01 | All user-facing strings localized | No hardcoded user-facing prose in Kotlin/PDF/import/snackbar; en-US and ru-RU resource coverage complete; no unused copy drift. | `scripts/core/localization.mjs`; `check-locales.mjs`; string sweep. | **FAIL (OPEN)** — PDF/import/ISO dates hardcoded. |
| L10N-02 | Dates, costs, plurals, terminology | Dates localized on display; cost input/display/PDF locale-aware; proper Russian plurals; single glossary; RU app name matches naming contract. | Unit/UI tests; string audit; device S11; `check-naming.mjs`. | **FAIL (OPEN)** — EAVE-03/04/06/13/14. |
| L10N-03 | Store pack locales | Listing en-US/ru-RU titles/descriptions fit Play caps and agree with naming contract; review notes truthful; no `CAMERA`/wrong free tier after fix. | `store/validate.py`; naming check; copy sweep. | **FAIL (OPEN)** — free tier/CAMERA copy contradictions; store assets blocked. |

### 2.8 Performance and release readiness (PERF, REL)

| ID | Requirement | Measurable criterion | Verification method | Status |
|---|---|---|---|---|
| PERF-01 | Cold start target | Cold start ≤ **2 s** on the designated reference physical device (warm start reported separately); measured release-like build on device. | Macrobenchmark `StartupTimingMetric` in `baselineprofile/.../StartupBenchmarks.kt`; device run; `PERFORMANCE_REPORT.md`. | **UNVERIFIED / BLOCKED** — no reference device attached; no runtime numbers measured here. |
| PERF-02 | Crash/ANR/OOM free | Crash-free sessions ≥ 99.9% (no app-caused crash/ANR/OOM) across defined journey and synthetic datasets. | Logcat/Android Vitals after device run; stress dataset; no runtime data now. | **UNVERIFIED / BLOCKED** — static OOM/main-thread risks (M-10); device absent. |
| PERF-03 | No main-thread I/O or decode | No disk I/O or bitmap decode on main thread in core flows; StrictMode/logcat shows none. | StrictMode/test harness; source audit; device logcat. | **FAIL (OPEN)** — P-02 image decode/main-thread risk; StrictMode not measured. |
| PERF-04 | Lazy lists and progress indicators | All potentially long lists lazy; long operations (import/export/backup/restore) show progress and disable duplicate actions. | Source/UI inspection; device S07/S08; perf dataset. | **FAIL (OPEN)** — non-lazy list finding; some progress states exist; verify after fix. |
| PERF-05 | No duplicate operations | Rapid taps/double actions cannot duplicate entries/assets/imports/exports; buttons disabled while busy; save idempotent. | Concurrency unit tests; device S04/S07. | **FAIL (OPEN)** — D-03/D-04; baseline uses busy flags in places but gaps remain. |
| PERF-06 | Large dataset behavior | 0/10/100/500/1,000 assets and up to 10,000 entries load/filter/export/backup without OOM/ANR; measurements recorded on reference device. | Synthetic dataset protocol in `PERFORMANCE_REPORT.md`; Macrobenchmark/Profiler. | **UNVERIFIED / BLOCKED** — unmeasured; no device. |
| REL-01 | Objective gates | `node scripts/verify.mjs --slot eave-home-maintenance --build` returns PASS for slot checks (project-wide FAIL must be attributed); `run-slot-tests.mjs --rerun` PASS; no deferred differentiator promises. | Commands in `RELEASE_READINESS_CHECKLIST.md`; baseline 130 PASS / 1 FAIL elsewhere / 3 UNVERIFIED / 4 SKIP. | **UNVERIFIED / PARTIAL** — baseline build passes, but 3 UNVERIFIED/4 SKIP and defect remediation open. |
| REL-02 | Device verification | Physical device journey recorded in `device-verification.json`; `slot.device` PASS; install artifact hash and buildDigest recorded. | `DEVICE_TEST_MATRIX.md` protocol; `verify.mjs --slot ...`. | **BLOCKED** — no adb device attached. |
| REL-03 | Phase-2 release gate | Owner release approval recorded in own words; signing keystore configured; store assets/captures/provenance rendered; Play data safety/declarations complete. | `approve-release.mjs --check`; `prepare-release.mjs`; `store/render.py`; `store/validate.py`. | **BLOCKED** — approval/signing/assets/captures absent; phase 2 must not run yet. |

## 3. Traceability

Every requirement above is mapped to scenarios, implementation, tests and evidence in `QUALITY_TRACEABILITY_MATRIX.md`. Defects and remediation ordering are in `PRODUCTION_READINESS_AUDIT.md`.
