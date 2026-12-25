# Performance Report — Eave: Home Maintenance

**Slot:** `apps/2026-12-16-eave-home-maintenance` (`com.gexetr.eavehomemaintenance`)  
**Date:** 2026-12-25  
**Baseline:** git `4104500`, debug APK 17,513,531 bytes (SHA-256 `5fb9f3c159d4b6be80a1242259b0fd2c2a317f76f5f7d94a1a87e8d64ff8943d`)  
**Runtime status:** **BLOCKED / UNVERIFIED** — no physical device or emulator is attached (`adb devices` empty), so no cold/warm start, jank, memory, ANR or large-dataset runtime numbers were measured. This report records build measurements, static/source findings and the measurement protocol; it does **not** invent runtime numbers.

## 1. Methodology

| Aspect | Decision | Label / evidence |
|---|---|---|
| Primary runtime target | Physical phone per `.cursor/rules/device-testing.mdc`; the designated test phone is Galaxy A40 `R58MB3SGZVL` (SM-A405FM, Android 11 / API 30) when attached. Emulator is not a substitute. | ON RECORD `.cursor/rules/device-testing.mdc` |
| Build host measurements | Gradle build/test wall-clock from the baseline evidence run, single Gradle invocation per question, JDK 17, repo-local scratch. | MEASURED `.kiln/scratch/eave-audit/baseline.md:174-246` |
| Runtime instruments planned | Macrobenchmark (`StartupBenchmark`/`StartupTimingMetric` already present in `baselineprofile/.../StartupBenchmarks.kt:60`), baseline profile generation (`:app:generateBaselineProfile`), StrictMode/logcat, Android Studio profiler / Perfetto, `adb shell dumpsys`/`am start -W` for supporting observations. | MEASURED build files; ON RECORD tool docs |
| Build under test | For performance evidence, use the same debug build for development evidence only; release-like/minified signed build performance is **not measured** and remains blocked until phase 2 approval/signing. Any debug-only reading must be labelled as debug. | INFERRED from `.cursor/rules/release-gate.mdc` |
| Measurement hygiene | Each run records device serial/model/API, build hash, ambient conditions, fresh-install vs warm state, dataset seed and raw output path under `.kiln/scratch/eave-perf/`. Do not quote numbers without raw evidence. | Protocol |

### Tooling already present in the project (MEASURED)

| Item | Fact | Evidence |
|---|---|---|
| Baseline Profile Gradle plugin | `androidx.baselineprofile` plugin 1.5.0 applied in `app/build.gradle.kts:12`; `baselineprofile` module wired at `app/build.gradle.kts:166-175` | `app/build.gradle.kts`; `gradle/libs.versions.toml:14,27` |
| Profile Installer | `androidx.profileinstaller:profileinstaller` 1.4.1 in `implementation(libs.androidx.profileinstaller)` (`app/build.gradle.kts:151`) | `app/build.gradle.kts` |
| Macrobenchmark module / tests | `baselineprofile/src/main/java/.../StartupBenchmarks.kt` has `baselineProfileRule` and `add(StartupTimingMetric())`; library `benchmark-macro-junit4` 1.4.1 declared (`gradle/libs.versions.toml:24,67`) | file read; `rg` |
| Generated baseline profile artifact | No `baseline-prof.txt` found in the slot sources (`rg` found none); `:app:generateBaselineProfile` requires a device/emulator and was not run; no claim that a baseline profile is packaged. | MEASURED `rg`; `app/build.gradle.kts:7,169-175` |
| R8/release optimization | Release build has `isMinifyEnabled = true`, `isShrinkResources = true` with `proguard-android-optimize.txt` and slot keep rules (`app/build.gradle.kts:73-88`); release build was not compiled. | MEASURED build file; release blocked |

## 2. Build measurements observed (baseline)

| Measurement | Value | Label | Evidence |
|---|---:|---|---|
| `assembleDebug` | **4,412 ms**, PASS under JDK 17 (`PLAYKILN_JAVA_HOME`) | MEASURED | `.kiln/scratch/eave-audit/baseline.md:192-203` |
| `testDebugUnitTest` | **52,887 ms**, 36 tests, 0 failed/errors/skipped | MEASURED | `.kiln/scratch/eave-audit/baseline.md:180-184` |
| `verify.mjs --slot eave-home-maintenance --build` | **16,877 ms**, 130 PASS / 1 FAIL (project-wide `aso.listing` in other slots) / 3 UNVERIFIED / 4 SKIP; one subprocess (`gradlew.bat assembleDebug --console=plain`) | MEASURED | `.kiln/scratch/eave-audit/baseline.md:192-226` |
| Debug APK size | 17,513,531 bytes (staged; Gradle did not rewrite it on the verify run) | MEASURED | `.kiln/scratch/eave-audit/baseline.md:203`; `Get-Item`; `Get-FileHash` |
| Debug APK native libraries | 8 `.so` entries, `p_align 0x4000`; 16 KB readiness PASS for debug | MEASURED | `python scripts/check-16k.py ...`; report `security-billing-release.md` |
| Release APK/AAB size, build time, R8 impact | Not measured — release build not run (phase gate, no keystore) | UNVERIFIED | `.cursor/rules/release-gate.mdc`; slot has no `keystore.properties` |
| Cold/warm start, jank, ANR, memory, large-dataset timings | **No runtime measurements** | UNVERIFIED / BLOCKED | `adb devices` empty; no `device-verification.json` |

**Interpretation (INFERRED):** build times above describe the build host loop only. They are not device performance evidence and must never be presented as startup or UI performance.

## 3. Static/performance risk findings from the audit (baseline, OPEN)

| Risk | Source finding | Why it matters | Status |
|---|---|---|---|
| Image decode/EXIF and loading on main thread / unbounded decode | `product-data-architecture.md` P-02 (`PhotoStore`/photo UI) | Can block UI, cause jank or OOM on large camera photos; violates main-thread I/O/decode requirement PERF-03. | OPEN |
| Non-lazy list rendering / no search-filter-sort | `product-data-architecture.md` H-01 (`HomeScreen.kt`) | Large asset/entry sets compose all rows and are slow to scan; violates PERF-04/FUN-04. | OPEN |
| Large import/backup/restore validation and memory | `product-data-architecture.md` D-07/SEC-02/X-10 | Unbounded files/rows/strings can cause OOM/ANR; limits must be enforced before parse/apply. | OPEN |
| Duplicate/rapid operations and save races | `product-data-architecture.md` D-03/D-04 | Double-tap save/import can duplicate work and run concurrent I/O; violates PERF-05. | OPEN |
| Reminder scheduling WorkManager work | `product-data-architecture.md` R-05 / `security-billing-release.md` REM-09 | Inexact scheduling and potential duplicate/resync work; correctness/performance of scheduler reconciliation. | OPEN |
| Baseline profile not generated | Build files + `rg` | Startup/jank improvement from profile unmeasured; target cold start ≤2 s remains unverified. | UNVERIFIED |
| In-app review / billing network paths | `ui/review/InAppReview.kt:61-66`; `BillingRepository.kt:80` | Network waits without timeout/sticky retry can delay UI; review flow must stay non-blocking. | OPEN |

**Source-level positives observed (MEASURED):** import/export/backup ViewModels have busy/progress/disabled states (report cites utility UI strength); `PhotoStore` writes with safe UUID paths and a 64 MiB cap; `LedgerStore` uses atomic temp+rename; Billing state is cached locally so confirmed access works offline. These are not runtime performance passes.

## 4. Planned synthetic datasets

All datasets are generated under `.kiln/scratch/eave-perf/` (never system temp) and seeded deterministically; record generator seed and checksum.

| Dataset | Composition | Purpose | Status |
|---|---|---|---|
| DS-0 | Empty ledger | Empty-state rendering/startup baseline | BLOCKED |
| DS-10 | 1 home, 10 assets, 5 entries each (50 entries), ~10 representative photos | Small real-world baseline | BLOCKED |
| DS-100 | 1 home, 100 assets, ~10 entries each (1,000 entries), representative photos | Typical heavy home | BLOCKED |
| DS-500 | 500 assets, ~10 entries each (5,000 entries), representative photos | Stress scroll/search/export/backup | BLOCKED |
| DS-1000 | 1,000 assets, ~10 entries each (10,000 entries), representative photos | Upper stress target from owner brief | BLOCKED |
| DS-10000-entries | 10,000 entries distributed across assets (with DS-500/1000) | Large history/export/backup/restore | BLOCKED |
| DS-photos | Representative camera photos: 12 MP JPEG, rotated EXIF, large PNG/WebP, corrupt/truncated file, near-limit file | Decode/OOM/error-handling stress | BLOCKED |
| DS-import | CSV/paste files: 0 rows, 100 rows, 10,000 rows, BOM, malformed quote, formula-leading values, oversize file | Import/backup limits and progress | BLOCKED |

Representative photos must be sourced/generated inside the repo scratch area (e.g., generated images or copies of sample fixtures), not from private user photos; record hashes.

## 5. Measurement plan and targets

### 5.1 Cold and warm start

- **Target:** cold start **≤ 2,000 ms** on the designated reference physical device; warm start separately recorded (no invented target without baseline). Report median and spread over ≥5 iterations after fresh install (cold) and after warm-up; use `StartupTimingMetric` (`StartupBenchmarks.kt`) and `adb shell am start -W` as supporting observation.
- **Build:** debug build may be used only for development evidence; final performance evidence should use the release-like signed build when phase 2 is approved. Any debug reading is labelled `DEBUG ONLY`.
- **Status:** **UNVERIFIED / BLOCKED** (no device).

### 5.2 Frame timing, ANR, memory, large datasets

| Metric / flow | Protocol | Pass criterion | Status |
|---|---|---|---|
| Home/asset/entry list scroll with DS-100/500/1000 | Macrobenchmark frame timing or profiler; record jank/missed frames; logcat/strict mode for IO. | No sustained jank/ANR; list is lazy; main thread not blocked. | BLOCKED |
| Search/filter/sort (after fix) | Type/filter DS-1000, measure response. | No ANR; UI remains responsive; result correct. | BLOCKED |
| Photo decode (DS-photos) | Capture/pick each fixture; StrictMode/logcat; memory profiler. | No OOM/ANR; correct orientation; main thread I/O absent. | BLOCKED |
| CSV/paste import (DS-import) | Import each file; observe progress/disabled controls; measure time/memory. | Progress shown; no duplicate ops; limits reject invalid/oversize without crash; report counts. | BLOCKED |
| PDF/CSV export, JSON backup/restore | Run on DS-100/500/1000; measure time, file size, peak memory, UI progress, cancellation. | Progress shown; no ANR/OOM; result validates; restore round-trip consistent. | BLOCKED |
| Startup with DS-0 vs DS-1000 | Cold/warm start for both datasets. | Startup target met; large ledger does not cause launch failure/ANR. | BLOCKED |
| No main-thread I/O | StrictMode `detectDiskReads/detectDiskWrites` in debug + logcat/profiler; source audit after fixes. | No main-thread disk/network/decode hits in core flows. | BLOCKED / code risk OPEN |
| No crash/ANR/OOM | Full S01–S12 + DS matrix; capture logcat; Android Vitals after release (outside this environment). | No app-caused crash/ANR/OOM in run; eventually crash-free sessions ≥99.9%. | BLOCKED |

### 5.3 Commands when a device is attached

```powershell
$env:JAVA_HOME = (Resolve-Path .kiln\scratch\jdk).Path   # use existing repo-local JDK if present
$env:ANDROID_HOME = (Resolve-Path .kiln\scratch\android-sdk).Path
Set-Location apps\2026-12-16-eave-home-maintenance
# Generate baseline profile (needs attached device; not run yet)
.\gradlew.bat :app:generateBaselineProfile --console=plain
# Run startup macrobenchmark; capture results to scratch artifacts
.\gradlew.bat :baselineprofile:connectedBenchmarkAndroidTest --console=plain
Set-Location ..\..
node scripts/adb.mjs -s R58MB3SGZVL shell am start -W -n com.gexetr.eavehomemaintenance.debug/com.gexetr.eavehomemaintenance.MainActivity
node scripts/adb.mjs -s R58MB3SGZVL shell dumpsys meminfo com.gexetr.eavehomemaintenance.debug
```

Exact Gradle task names must be confirmed against `baselineprofile/build.gradle.kts` when a device is attached (not executed here). All outputs/logs under `.kiln/scratch/eave-perf/`.

## 6. What remains unverified

- Cold/warm start, frame timing, memory, ANR/OOM, IO/StrictMode and battery for every synthetic dataset.
- Release build performance (R8/shrinking, baseline profile packaging, app size) — blocked by phase 2.
- Android Vitals post-ship data — no release or outcomes readings exist (`check-outcomes.mjs` = NO-DATA).
- Whether generating/merging a baseline profile improves measured startup — unmeasured.
- Whether crash-free session threshold is met — no runtime data.

**Verdict:** performance is **NOT VERIFIED**. Runtime evidence is `BLOCKED` until a physical device is attached and the planned protocol is executed; build-host timings in §2 are the only measured numbers.
