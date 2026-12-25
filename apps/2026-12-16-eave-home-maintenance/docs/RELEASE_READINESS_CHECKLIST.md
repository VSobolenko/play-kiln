# Release Readiness Checklist — Eave: Home Maintenance

**Slot:** `apps/2026-12-16-eave-home-maintenance` (`com.gexetr.eavehomemaintenance`)  
**Audit date:** 2026-12-25  
**Baseline:** git `4104500`, clean working tree at audit snapshot; debug APK built; no release artifact.  
**Post-remediation verification (2026-12-25):** `node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun` → 117 JVM tests, 0 failures; `node scripts/verify.mjs --slot eave-home-maintenance --build` → 130 PASS, 1 FAIL (`aso.listing` in unrelated legacy slots), 3 UNVERIFIED (`pack.inventory`, `pack.media`, `slot.device`), 4 SKIP; `build` PASS (`assembleDebug` 7,199 ms, JDK 17); `:app:compileDebugAndroidTestKotlin` BUILD SUCCESSFUL. Item rows below marked from the baseline snapshot remain as the audit trail; code defects referenced there were remediated and are recorded in `FINAL_QUALITY_REPORT.md` §7.

**Overall verdict:** **NOT RELEASE-READY — PHASE 2 BLOCKED BY DESIGN.**

> **Explicit phase gate:** Phase 2 (`prepare-release.mjs`, `scripts/store/render.py`, `scripts/store-studio.py`, `media-capture.mjs`, `sign-release.mjs --generate`, Play Console submission/Publish) **cannot run without the owner's recorded release approval** in their own words (`node scripts/approve-release.mjs --slot eave-home-maintenance --note "<owner words>"`), and publishing additionally needs a separate publish yes. `apps/2026-12-16-eave-home-maintenance/release-approval.json` is absent. Nothing in this checklist authorizes release work.

**Status legend:** `PASS` (verified), `FAIL` (violates condition), `BLOCKED` (external/phase gate), `UNVERIFIED` (not measured/absent evidence), `NOT_APPLICABLE`.

## 1. Build identity and SDK levels

| Check | Requirement / evidence source | Result | Status |
|---|---|---|---|
| `applicationId` | `com.gexetr.eavehomemaintenance`; matches registry/namespace rule (`app/build.gradle.kts:34`) | MEASURED source: matches `namespaces.mjs` rule `com.gexetr.<slug>`; `new-slot`/`verify` scope | PASS |
| Debug variant id | Debug adds suffix `.debug` + versionName suffix `-debug` (`app/build.gradle.kts:67-70`) | MEASURED source; debug package `com.gexetr.eavehomemaintenance.debug` | PASS (source) |
| `minSdk` | 26 (`app/build.gradle.kts:35`) | MEASURED | PASS |
| `targetSdk` | 36 (`app/build.gradle.kts:36`) | MEASURED | PASS |
| `compileSdk` | 37 (`app/build.gradle.kts:29`); buildToolsVersion `36.0.0` (`:31`) | MEASURED | PASS |
| `versionCode` / `versionName` | `versionCode = 1`, `versionName = "0.1.0"` (`app/build.gradle.kts:38-39`); release notes expect `0.1.0 (1)` | MEASURED source; release manifest absent so release-notes cross-check UNVERIFIED | PASS (source) / UNVERIFIED (release manifest) |
| Play target API requirement | Task brief states as of 2026-08-31 new submissions require target API 36 (`ON RECORD` in task brief). Official Play policy page was **not fetched** in this audit. | Source targetSdk 36 matches the stated requirement; official source verification pending | PASS (source) / UNVERIFIED (official policy live check) |
| Toolchain versions | Gradle 9.7.1, AGP 9.4.1, Kotlin/Compose compiler 2.3.21, Compose BOM 2026.09.00, JDK 17 requirement (`AGENTS.md`; `gradle/libs.versions.toml:1-14`) | MEASURED baseline build used JDK 17 and passed `assembleDebug` | PASS |
| Debug build | `node scripts/verify.mjs --slot eave-home-maintenance --build` → `assembleDebug` PASS, 4,412 ms; APK 17,513,531 bytes SHA-256 `5fb9f3c1…ff8943d` | MEASURED `.kiln/scratch/eave-audit/baseline.md:192-203` | PASS (debug only) |
| Release build | No signed release APK/AAB; release signing falls back to debug signing when `keystore.properties` absent (`app/build.gradle.kts:82-87`) | Release must not be produced before phase gate/signing decision; artifact absent | BLOCKED |
| Source gates | `verify.mjs --slot eave-home-maintenance --build`: 130 PASS / 1 FAIL / 3 UNVERIFIED / 4 SKIP. The 1 FAIL is project-wide `aso.listing` in other slots (11 findings), not Eave. UNVERIFIED: `pack.inventory`, `pack.media`, `slot.device`; SKIP: `pack.provenance`, `apk.sixteenKb`, `deps.artifact`, `slot.outcomes`. | MEASURED `.kiln/scratch/eave-audit/baseline.md:192-306` | PASS (slot checks) / UNVERIFIED (listed rows) / FAIL (unrelated project-wide aso.listing in other slots) |
| Unit tests | 36 tests, 0 failures/errors/skipped, 52,887 ms (`run-slot-tests.mjs`, `testDebugUnitTest`) | MEASURED baseline; instrumented 3 tests unexecuted | PASS (JVM) / UNVERIFIED (androidTest) |

## 2. Release configuration, R8 and dependencies

| Check | Evidence | Result | Status |
|---|---|---|---|
| Release minification/resource shrinking | `isMinifyEnabled = true`, `isShrinkResources = true` (`app/build.gradle.kts:73-75`) | MEASURED source | PASS (config) / UNVERIFIED (release build) |
| ProGuard/R8 keep rules | `proguard-android-optimize.txt` + `proguard-rules.pro` (`app/build.gradle.kts:76-79`); `proguard-rules.pro` present | MEASURED source; release build not compiled/scanned | PASS (config) / UNVERIFIED (artifact) |
| `packaging.jniLibs.useLegacyPackaging` | `false` (`app/build.gradle.kts:111-114`) | MEASURED source; no legacy JNI packaging | PASS (source) |
| Native 16 KB readiness | Debug APK: 8 `.so` libraries, `p_align 0x4000`; `check-16k.py` PASS | MEASURED command; release APK/AAB absent | PASS (debug) / UNVERIFIED (release) |
| Dependencies | Compose/M3/Navigation3/DataStore/Billing/WorkManager/ProfileInstaller/Play Review/AppCompat/capability/core+billing; no ads/analytics/crash SDK observed | MEASURED `app/build.gradle.kts:124-166`, `gradle/libs.versions.toml` | PASS (source) |
| Debug-only dependencies | `ui-tooling`, `ui-test-manifest` are `debugImplementation` (`app/build.gradle.kts:156-157`); test libs `testImplementation`/`androidTestImplementation` | MEASURED source; release build not inspected | PASS (source) / UNVERIFIED (release artifact) |
| Client secrets | `node scripts/check-client-secrets.mjs --slot eave-home-maintenance` → PASS, 94 files | MEASURED | PASS |
| Play Billing library | `billing-ktx` 9.1.0 (`gradle/libs.versions.toml:16,58`); capability `billing` enabled (`capabilities.json`) | MEASURED source | PASS (library/config) |
| Billing product `eave_unlock` | Must exist active at $6.99 non-consumable in Play Console; license tester added; `store/checklist.md:40-50` | No Play Console access / license-testing environment available | BLOCKED / UNVERIFIED |
| Dependency metadata artifact gate | `deps.artifact` SKIPPED in `verify.mjs --build` baseline because no release artifact | MEASURED baseline | UNVERIFIED / BLOCKED |

## 3. Store pack, privacy and declarations

| Check | Evidence | Result | Status |
|---|---|---|---|
| Listing JSON/MD | `store/listing.json`, `store/listing.md`, `store/release-notes.md`, `store/checklist.md`, `store/graphics.md`, `store/review-notes.md`, `store/privacy.md`, `store/data-safety.md` present | MEASURED; copy has free-tier/CAMERA contradictions (`PRODUCTION_READINESS_AUDIT.md` M-02/M-05) | FAIL (OPEN) |
| Naming contract | `naming.json` present; title en `Eave: Home Maintenance`, ru «Eave: Журнал дома»; `naming.json` check PASS at baseline | MEASURED `verify --build`; RU `app_name` drift open (M-44) | PASS (contract) / FAIL (OPEN app resource) |
| Contact email / privacy URL | `v.sobolenko.vs@gmail.com`; `https://telegra.ph/Eave-Home-Maintenance--privacy-policy-12-16`; `store/listing.json:14,18` | MEASURED | PASS |
| Public policy live | HTTP 200, 14,017 bytes | MEASURED audit GET | PASS (reachability) / FAIL (content contradictions OPEN) |
| In-app policy | `node scripts/check-in-app-policy.mjs --slot eave-home-maintenance` → PASS | MEASURED | PASS |
| Store assets | `store/assets/` absent; `store/validate.py` reports **137 blocking rows** | MEASURED; assets are phase 2 only | BLOCKED (phase 2) |
| Icon/feature graphics/screenshots/provenance | `store/studio.json` declares identity; no rendered assets, no captures, no `store/provenance.json`; `pack.media`/`pack.inventory` UNVERIFIED, `pack.provenance` SKIP | MEASURED; `store/graphics.md` says none exist yet | BLOCKED (phase 2) |
| Data Safety draft | Draft exists declaring Billing Financial info/purchase history; must be updated after CAMERA removal/backup docs and entered in console; console unavailable | MEASURED docs; contradictions in `SECURITY_PRIVACY_REVIEW.md` §5 | FAIL/BLOCKED |
| Mandatory declarations (app access, ads, content rating, target audience, financial features, first-publication policy/export attestations) | Drafts in `store/listing.json`, `store/checklist.md`, `store/review-notes.md`; no console submission done; first-publication declarations ticked only by agent under recorded release approval | MEASURED docs; no approval and no console access | BLOCKED |
| Review notes | `store/review-notes.md` present but wrong free tier and CAMERA claim; no promo code stored; reviewer demo access n/a no account | MEASURED; fix OPEN | FAIL (OPEN) |
| Release notes | `store/release-notes.md` release name `0.1.0 (1)`; multi-language block en-US/ru-RU | MEASURED; release manifest absent → cross-check UNVERIFIED; copy mentions paid unlock/reminders; re-verify | PASS (draft present) / UNVERIFIED (manifest match) |
| Store validation | `python scripts/store/validate.py --slot eave-home-maintenance --validate-only` → 137 blocking rows (assets absent + copy issues) | MEASURED | FAIL / BLOCKED |
| Visual identity declaration | `store/studio.json` declares `mark-eave`, palette, headlines/kickers/tagline/pill | MEASURED file read; visual QA not run on rendered assets | PASS (declaration) / BLOCKED (render) |

## 4. Phase-2 release gate and operational readiness

| Check | Evidence | Result | Status |
|---|---|---|---|
| Owner release approval | `apps/2026-12-16-eave-home-maintenance/release-approval.json` absent; `approve-release.mjs --check --slot eave-home-maintenance` would refuse | MEASURED directory check; `.cursor/rules/release-gate.mdc` | BLOCKED |
| Release signing keystore/config | `keystore.properties` absent; no release keystore configured; do not generate signing key without explicit owner permission | MEASURED file check; `.cursor/rules/authorization.mdc` | BLOCKED |
| Release APK/AAB/manifest | `dist/` absent; `prepare-release.mjs` not run (refuses without approval) | MEASURED | BLOCKED |
| Device screenshots/captures | No device attached (`adb devices` empty); no captures; `media-capture.mjs` not run | MEASURED; `.kiln/scratch/eave-audit/baseline.md:262-274` | BLOCKED |
| Device verification record | `device-verification.json` absent; `slot.device` UNVERIFIED; debug APK not exercised on device | MEASURED | BLOCKED |
| Play Console / license testing | No access; product `eave_unlock` not confirmed active; no license tester; no promo code file | MEASURED environment limitation | BLOCKED |
| Outcomes / earn gate | `node scripts/check-outcomes.mjs --slot eave-home-maintenance` → **NO-DATA** (no `store/outcomes.json`) | MEASURED | NOT_APPLICABLE (pre-ship) / UNVERIFIED |
| Phase 2 prohibition | Release scripts, store render, media capture, signing key generation and console upload must not run until owner records approval in own words; publish requires separate explicit yes | ON RECORD `.cursor/rules/release-gate.mdc`, `authorization.mdc` | ENFORCED (no work performed) |

## 5. What must be true before release can even be proposed

1. All P0/P1 merged defects closed with regression tests and `verify.mjs --slot eave-home-maintenance --build` clean for the slot (the project-wide `aso.listing` FAIL belongs to other slots and must be resolved/attributed separately before a release-grade full-project run).
2. Owner release approval recorded in the owner's own words after the agent has installed and exercised the debug build on an attached physical device and recorded `device-verification.json`.
3. Signing decision/keystore handled with explicit owner permission; no key generated or printed by this audit.
4. Phase 2 rendering/capture after approval: `prepare-release.mjs`, `python scripts/store/render.py`, `media-capture.mjs`, then full `store/validate.py` and `visual-qa.py` report read.
5. Play Console setup: active `eave_unlock`, license tester, Data Safety and mandatory declarations reconciled with the shipped manifest/policy; separate publish authorization before submission/Publish.

**Bottom line:** the slot is in development phase 1 with a working debug build, passing JVM tests and open P0/P1/P2 remediation. **Release is BLOCKED by design and cannot proceed without the owner's recorded approval and the missing signing/store/device/billing environment.**
