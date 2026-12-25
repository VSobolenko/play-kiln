# Device Test Matrix — Eave: Home Maintenance

**Slot:** `apps/2026-12-16-eave-home-maintenance` (`com.gexetr.eavehomemaintenance`)  
**Date:** 2026-12-25  
**Baseline:** git `4104500` debug APK `app/build/outputs/apk/debug/app-debug.apk` (17,513,531 bytes, SHA-256 `5fb9f3c159d4b6be80a1242259b0fd2c2a317f76f5f7d94a1a87e8d64ff8943d`) — build evidence only; not a device run.

## 1. Environment and current status

| Check | Result | Label | Evidence |
|---|---|---|---|
| `adb devices` | **none attached** (empty list) | MEASURED | `.kiln/scratch/eave-audit/baseline.md:262-274`; repo-local `.kiln/scratch/android-sdk/platform-tools/adb.exe devices` |
| `device-verification.json` | **absent**; `slot.device` UNVERIFIED | MEASURED | slot directory check; `.kiln/scratch/eave-audit/baseline.md:302-306` |
| Instrumented tests | 3 tests present in `HomeScreenTest.kt`, **not executed** | MEASURED | `.kiln/scratch/eave-audit/baseline.md:276-298` |
| Android emulator | **not used / not to be started** by policy | ON RECORD | `.cursor/rules/device-testing.mdc` ("no AVD is started to make a rule green") |
| Play Billing license testing | **unavailable** (no Play Console access / license tester / active product) | MEASURED | `store/checklist.md:40-50`; `.kiln/scratch/eave-audit/security-billing-release.md` BIL-TEST |
| Designated physical test target (when attached) | Galaxy A40 `R58MB3SGZVL` (SM-A405FM, Android 11 / API 30, 1080×2340 @ 480 dpi) — verify model before driving | ON RECORD | `.cursor/rules/device-testing.mdc` ("the A40 is the test phone") |

**Rule:** no behavior row can become `PASS` from source inspection or emulator output; a physical device run is required. A row with no device is `BLOCKED`/`UNVERIFIED`, never `PASS`. The second device (`RF8Y703DR2D` Galaxy A16) must not be driven without the owner's word in the current conversation (ON RECORD, `.cursor/rules/device-testing.mdc`).

## 2. Planned matrix

All rows are `BLOCKED` at baseline because no device is attached; rows requiring Play Billing are additionally blocked by the unavailable Play Console/license-testing environment. API/OS coverage below names required coverage targets; concrete hardware availability for each API level must be confirmed when devices are added (no emulator substitution).

| ID | Environment / condition | What to verify | Baseline status | Reason / dependency |
|---|---|---|---|---|
| D-01 | Minimum API **26** (Android 8.0) | Install/launch, add 4 assets/1 entry, photo picker/SAF, reminders permissionless (pre-33) path, backup rules legacy `fullBackupContent`, layout. | BLOCKED | No API 26 device attached. |
| D-02 | API 30 (A40 target) | Full S01–S12 journey, legacy backup rules, permissions, notification channel, locale switch, rotation. | BLOCKED | A40 not attached. |
| D-03 | API 33 (Android 13) | `POST_NOTIFICATIONS` first-request/denial/recovery; notification channel; no `CAMERA` runtime prompt after fix; photo picker. | BLOCKED | No API 33 device attached. |
| D-04 | API 35/36 (Android 15/16) | Edge-to-edge insets/nav bar/IME, predictive back, `dataExtractionRules` cloud vs device transfer, 16 KB-compatible install. | BLOCKED | No API 35/36 device attached. |
| D-05 | Phone portrait (standard) | S01–S12 functional/accessibility journey and screenshots. | BLOCKED | No device attached. |
| D-06 | Phone landscape and split-screen | No clipped fields/buttons; IME resize; lists/detail navigation preserve state. | BLOCKED | No device attached. |
| D-07 | Tablet / large screen (7" and 10" class) | Navigation 3 list-detail two-pane behavior; dialog/editor sizing; no stretched phone column; store tablet evidence limitation documented. | BLOCKED / UNVERIFIED | No tablet device; no AVD per policy; store graphics currently plan framed phone captures (`store/graphics.md:55-65`). |
| D-08 | Light and dark theme | Palette/contrast, status/due indicators readable by text/shape not color alone, splash/theme transition. | BLOCKED | No device attached. |
| D-09 | Max font scale (200%) in en-US and ru-RU | No clipped essential text/overlap/truncation; scrollable forms; buttons remain reachable. | BLOCKED | No device attached. |
| D-10 | TalkBack walkthrough (en-US + ru-RU) | Each control/item announced once, roles/states correct, labels present, undo/errors announced, focus order sane. | BLOCKED | No device attached. |
| D-11 | Airplane mode / no network | Full local journey: add/edit asset+entry, photos, import, JSON backup/restore, reminders/in-app due list, no error/retry prompt; Billing shows recoverable state. | BLOCKED | No device attached. |
| D-12 | Reboot, Doze, timezone/date change | Reminder work survives reboot/resync; no duplicate notifications; in-app due/overdue correct after timezone/date change. | BLOCKED | No device attached. |
| D-13 | Notification tap (cold and warm start) | Due reminder notification opens correct asset/reminder or due list; back stack sane. | BLOCKED | No device attached. |
| D-14 | Notification permission denied / channel disabled | In-app explanation and settings recovery link; in-app due list still works; channel-disabled warning shown. | BLOCKED | No device attached. |
| D-15 | System camera capture and cancel | Tapping capture launches system camera without any runtime permission prompt after `CAMERA` removal; capture saves photo and EXIF is honored; cancel returns safely; picker works. | BLOCKED | No device attached; code fix OPEN. |
| D-16 | Large/rotated photo and stress | Large image decode off main thread, no OOM/ANR, orientation correct, draft survives process death. | BLOCKED | No device attached; perf protocol. |
| D-17 | Import/export/backup via SAF | OpenDocument/CreateDocument, share sheet `FileProvider` URI read grant, save to Downloads, restore merge/replace preflight; en-US and ru-RU PDF/CSV. | BLOCKED | No device attached. |
| D-18 | Android Auto Backup / device transfer | Ledger/photos/settings included; `billing_state` excluded in both cloud backup and device transfer; privacy text matches; restore fresh install behavior. | BLOCKED | No device + no second test device/backup environment; XML inspection only until run. |
| D-19 | Purchase, cancel, pending, restore, reinstall, offline recovery | Play Billing with license tester on active `eave_unlock`: localized price, pending UI, cancel, transient offline→online recovery without restart, same-session unlock, reinstall restore, already-owned. | BLOCKED | No Play Console/active product/license tester; debug build `.debug` variant and release signing also absent. |
| D-20 | Entitlement loss simulation | Simulate locked state after purchase/import: records remain visible/not deleted; imported reminders stored but unscheduled; unlock reschedules. | BLOCKED | Requires instrumented/test hook or Play test flow on device. |
| D-21 | Settings, privacy, delete-all data | Theme/language/haptics behavior, policy link opens same HTTPS URL, delete-all clears ledger/photos/prefs/reminders, app returns to empty state. | BLOCKED | No device attached. |
| D-22 | Long-dataset performance | 0/10/100/500/1,000 assets and up to 10,000 entries: cold/warm start, scroll, search/filter, export/backup, no ANR/OOM; StrictMode/logcat clean. | BLOCKED | No device attached; see `PERFORMANCE_REPORT.md`. |

## 3. When a device is attached — exact command and checklist

Run from repository root `c:\Users\us4879\work\play-kiln` in PowerShell. Use the repository-local JDK/SDK paths recorded by the harness; do not start an emulator. Gradle is serial per slot: do not run Gradle concurrently with the concurrent remediation worker; confirm the slot is free first.

### 3.1 Preflight

```powershell
# 1. Confirm device visibility and identity (address every command by serial)
.\.kiln\scratch\android-sdk\platform-tools\adb.exe devices
node scripts/adb.mjs -s R58MB3SGZVL shell getprop ro.product.model
node scripts/adb.mjs -s R58MB3SGZVL shell getprop ro.build.version.sdk
node scripts/adb.mjs -s R58MB3SGZVL shell getprop ro.build.version.release

# Expected model for the designated target: SM-A405FM. If a different serial/device is attached,
# confirm with the owner before driving it. Any serial in "offline" state is not a target.
```

Record: serial, model, API, build fingerprint, device date/time/timezone.

### 3.2 Authoritative build and tests (single Gradle route, after remediation code lands)

```powershell
node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun
node scripts/verify.mjs --slot eave-home-maintenance --build
Get-FileHash apps\2026-12-16-eave-home-maintenance\app\build\outputs\apk\debug\app-debug.apk -Algorithm SHA256
(Get-Item apps\2026-12-16-eave-home-maintenance\app\build\outputs\apk\debug\app-debug.apk).Length

# Instrumented Compose tests (requires attached device; single Gradle invocation)
Set-Location apps\2026-12-16-eave-home-maintenance
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
Set-Location ..\..\..
```

### 3.3 Install and clean-state launch

```powershell
$apk = "apps\2026-12-16-eave-home-maintenance\app\build\outputs\apk\debug\app-debug.apk"
node scripts/adb.mjs -s R58MB3SGZVL install -r $apk
node scripts/adb.mjs -s R58MB3SGZVL shell am force-stop com.gexetr.eavehomemaintenance.debug
node scripts/adb.mjs -s R58MB3SGZVL shell pm clear com.gexetr.eavehomemaintenance.debug
node scripts/adb.mjs -s R58MB3SGZVL shell monkey -p com.gexetr.eavehomemaintenance.debug -c android.intent.category.LAUNCHER 1
node scripts/adb.mjs -s R58MB3SGZVL logcat -c
```

### 3.4 Evidence capture rules

- Use `scripts/adb.mjs` for every ADB call, and `--out <path>` for screenshots/bytes under `.kiln/scratch/eave-device/` (never system temp; never pipe PNG through PowerShell text `>`).
- Read taps from the UI hierarchy (`uiautomator dump`) or use `android_ui_find`; never guess coordinates.
- Capture logcat errors/crashes during the journey:
  `node scripts/adb.mjs -s <serial> logcat -d -v threadtime *:E > .kiln\scratch\eave-device\logcat-errors.txt`.
- Take screenshots in en-US and ru-RU, light/dark, default and 200% font, portrait/landscape, and every major result/error.
- Record observed tap → screen pairs for `device-verification.json` (minimum three observations required by `slot.device`), including artifact path, sha256 and `buildDigest` if the record supports it per `.cursor/rules/device-testing.mdc`.

### 3.5 Scenario execution checklist

- [ ] **S01** Fresh install offline: empty state, add/restart, no account/login. Record cold launch via Macrobenchmark or `am start -W` (report startup target separately; cold-start target is measured with Macrobenchmark where possible).
- [ ] **S02** Add custom asset types; edit; delete/undo; verify 4 free assets allowed, 5th opens unlock; dirty Back prompts/retains draft.
- [ ] **S03** Tap nameplate/receipt capture: verify **no runtime CAMERA permission prompt**; capture, cancel, pick from gallery; verify photo persists and orientation correct; rotate during camera; kill process and confirm draft safety.
- [ ] **S04** Add/edit/delete entry with ru decimal cost and localized date; double-tap Save → one entry; undo; verify due date advances and WorkManager changed (`adb shell dumpsys jobscheduler`/WorkManager dump). Confirm exact device/ADB command used in log.
- [ ] **S05** Create/edit/disable/delete interval; deny notification permission and verify recovery link/copy; re-enable; verify in-app due list still works when denied.
- [ ] **S06** Notification tap cold/warm; reboot device; change timezone/date; verify resync/no duplicates; channel disabled warning; airplane mode overdue display.
- [ ] **S07** Free CSV/paste import (localized skipped reasons); paid PDF/CSV export in en/ru; share and save; inspect PDF for English-only labels; re-import CSV and compare reminders; malformed/large file rejected.
- [ ] **S08** Free JSON backup and restore merge/replace on fresh install; wrong/corrupt backup rejected without overwrite; compare ledger/settings/photos/reminders.
- [ ] **S09** With license tester and active `eave_unlock`: purchase, cancel, pending (if testable), airplane mode then restore connectivity without restart, reinstall restore; verify localized Play price and offline confirmed access.
- [ ] **S10** Entitlement loss/locked state: confirm no data hidden/deleted; imported reminders stored but unscheduled; unlock reschedules; Home due list complete.
- [ ] **S11** Settings: theme, language (en/ru), haptics, privacy URL opens in browser, delete-all clears data/photos/prefs/reminders; TalkBack walkthrough; 200% font both locales; landscape/split-screen.
- [ ] **S12** Privacy/backup: dump merged manifest/permissions via `adb shell dumpsys package com.gexetr.eavehomemaintenance.debug`; verify no `android.permission.CAMERA`; `POST_NOTIFICATIONS` present; inspect backup behavior notes; `check-client-secrets.mjs`; full offline journey.
- [ ] **D-22** Performance dataset and Macrobenchmark run per `PERFORMANCE_REPORT.md`; collect logcat/StrictMode and startup timings.
- [ ] Write/verify `device-verification.json` and run `node scripts/verify.mjs --slot eave-home-maintenance`; confirm `slot.device` PASS and `pack.*` UNVERIFIED/SKIP statuses are expected for phase 1.
- [ ] Do **not** run `prepare-release.mjs`, `store/render.py`, `media-capture.mjs`, `sign-release.mjs --generate`, Play upload or any console action: phase 2 requires the owner's recorded release approval.

### 3.6 Play Billing purchase test prerequisites (currently BLOCKED)

1. Play Console access and `eave_unlock` created/activated at a test price; license testing account added (not merely internal-track tester) — `store/checklist.md:40-48`.
2. A build eligible for Play Billing testing (release-signed internal track / Play-distributed test build); current debug build is `.debug` and release signing is absent, and phase 2 is blocked until owner approval.
3. Record product details, Play-provided localized price, purchase token handling/acknowledgement, restore/cancel/pending observations and any blocker in `FINAL_QUALITY_REPORT.md` / `device-verification.json`.

## 4. Current verdict

**BLOCKED / UNVERIFIED.** No physical device is attached and no `device-verification.json` exists; all 22 matrix rows are unexecuted. No emulator substitute is permitted. The Play Billing row additionally depends on Console/license-testing access that this environment does not have.
