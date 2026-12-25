# Final Quality Report — Eave: Home Maintenance

**Slot:** `apps/2026-12-16-eave-home-maintenance` (`com.gexetr.eavehomemaintenance`)  
**Report date:** 2026-12-25  
**Audited baseline:** git `41045009564b9eab68ad0296a38482a7277cb956` (`4104500`)  
**Remediation state:** implemented and statically/build-verified on the working tree on 2026-12-25 (JVM tests 117/117 PASS, `verify.mjs --build` 130 PASS with the only FAIL in unrelated legacy slots)  
**Verification status:** **PHASE-1 CODE REMEDIATION VERIFIED; phase-1 device/release verification NOT COMPLETE.**  
**Recommendation:** **NOT READY TO SHIP YET** — code remediation is verified by JVM tests and debug build; on-device verification, instrumented test execution, Play license testing and the phase-2 release gate remain unverified (no device attached, no Play Console, no owner approval).

## 1. Initial state (baseline)

| Area | Baseline result | Label | Evidence |
|---|---|---|---|
| Revision / tree | `4104500`; clean when baseline evidence was captured (concurrent edits appeared afterward and are not claimed as fixed) | MEASURED | `git rev-parse HEAD`; `git status --short`; `.kiln/scratch/eave-audit/baseline.md:8-35` |
| JVM tests | 36/36 PASS, 52,887 ms, 0 skipped | MEASURED | `.kiln/scratch/eave-audit/baseline.md:180-184` |
| Instrumented tests | 3 present, not run (no device) | MEASURED | `.kiln/scratch/eave-audit/baseline.md:276-298` |
| `verify.mjs --build` | 130 PASS / 1 FAIL / 3 UNVERIFIED / 4 SKIP; one project-wide `aso.listing` FAIL in other slots; Eave checks pass | MEASURED | `.kiln/scratch/eave-audit/baseline.md:192-226,302-306` |
| Debug build | `assembleDebug` PASS in 4,412 ms; APK 17,513,531 bytes SHA-256 `5fb9f3c159d4b6be80a1242259b0fd2c2a317f76f5f7d94a1a87e8d64ff8943d` | MEASURED | baseline report; `Get-FileHash`; `Get-Item` |
| Security/privacy checks | `check-client-secrets.mjs` PASS (94 files); `check-in-app-policy.mjs` PASS; policy URL HTTP 200 (14,017 bytes); 16 KB debug PASS (8 `.so`, p_align 0x4000) | MEASURED | commands in `SECURITY_PRIVACY_REVIEW.md` §1; `RELEASE_READINESS_CHECKLIST.md` |
| Device | `adb devices` empty; no `device-verification.json` | MEASURED | `.kiln/scratch/eave-audit/baseline.md:262-274` |
| Release gate | No release approval, no `keystore.properties`, no `store/assets` (137 blocking validator rows), no `dist/` captures | MEASURED | file checks; `store/validate.py`; `RELEASE_READINESS_CHECKLIST.md` |
| Outcomes | `check-outcomes.mjs` → NO-DATA | MEASURED | command in audit session |

## 2. Defect summary (baseline, all OPEN / IN PROGRESS)

Raw findings: **115** across product/data/architecture (58: 1 P0, 10 P1, 40 P2, 7 P3), UI/UX/a11y/l10n (28: 5 P1, 12 P2, 11 P3) and security/billing/release (29: 1 P0, 2 P1, 19 P2, 7 P3). Merged register: **71 rows** (2 P0, 14 P1, 42 P2, 13 P3; exact mapping in `PRODUCTION_READINESS_AUDIT.md` §3).

| Severity | Baseline status | Key examples | Evidence |
|---|---|---|---|
| **P0** | OPEN | M-01 corrupt ledger silently reset; M-02 `CAMERA` permission + false privacy/Data Safety/listing claims | `product-data-architecture.md` D-01; `security-billing-release.md` SEC-01; `AndroidManifest.xml:10`; `store/privacy.md:29-31` |
| **P1** | OPEN | Free tier/copy drift (M-05), import/restore reminder scheduling policy (M-04), backup entitlement cache (M-03), recurrence/sync/CRUD (M-06–M-08), main-thread photo decode (M-10), backup completeness (M-11), sticky billing failure (M-12), PDF/import/date/cost localization (M-13–M-16), unsaved edit loss (M-17) | `PRODUCTION_READINESS_AUDIT.md` §3.2 |
| **P2** | OPEN / BLOCKED | Free entry limit, archive/undo, search/lazy list, reminder deep link/resync, import/restore validation/round-trip, photo lifecycle, settings/delete-all, billing state/error/pending, a11y/TalkBack/font scale, RU plurals/terminology, in-app review disclosure, Play license testing | Same register |
| **P3** | OPEN | Code quality/cancellation/clock/error typing, UI motion/splash/photo semantics/validation announcements, export visual polish, About link guard, review timeout | Same register |

**Owner-approved policy recorded 2026-12-25 (target, OPEN):** free 4 assets + free nameplate/receipt photos + 1 entry + free own-data JSON backup/restore + free CSV import; paid unlimited assets/entries + recurring reminder scheduling/notifications + formatted PDF/CSV export; imported/restored reminders unscheduled without unlock; data never hidden/deleted on entitlement loss; `CAMERA` removed from manifest with system camera intent; `billing_state` excluded from Android cloud backup and device transfer; phase 2 remains blocked by design.

## 3. Planned fixes (per remediation plan)

1. **P0 stop-the-bleeding:** corrupt ledger recovery without overwrite; remove `CAMERA` and runtime permission request; update privacy/Data Safety/listing/review notes after code lands.
2. **Policy alignment:** central free-tier constants (4 assets/1 entry/photos free; backup/import free); paid gates only unlimited/reminders/export; entitlement-loss data visibility; exclude `billing_state` from both backup directions.
3. **Data integrity:** atomic store/migration/recovery, concurrency/single-writer, photo decode/EXIF/lifecycle/draft safety, backup scope/preflight, import/CSV validation/round-trip/parity, multi-home consistency.
4. **Reminder/billing reliability:** recurrence/sync/CRUD, deep link, resync/stale notifications, transient billing recovery, pending/ack/error states, localized price, domain export gate.
5. **Localization, accessibility, UX:** localized dates/costs/PDF/import, Russian plurals/terminology/app name, TalkBack/font scale/undo/errors, settings behavior/delete-all, list search/lazy loading, in-app review disclosure/timeout.
6. **Verification:** regression tests for every fix, `run-slot-tests.mjs --rerun`, `verify.mjs --slot ... --build`, full physical-device matrix and `device-verification.json`, then owner review/approval and phase 2.

## 4. Planned tests and evidence to produce

| Evidence | Planned command / protocol | Owner / status |
|---|---|---|
| JVM regression suite | `node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun`; add tests failing on baseline defects | PENDING (remediation worker) |
| Source/build gate | `node scripts/verify.mjs --slot eave-home-maintenance --build` | PENDING after fixes |
| Instrumented tests | `.\gradlew.bat :app:connectedDebugAndroidTest --console=plain` on attached device (3 existing + new) | BLOCKED (no device) |
| Device matrix | `DEVICE_TEST_MATRIX.md` S01–S12, D-01..D-22 on physical devices; record serial/APK hash/buildDigest in `device-verification.json` | BLOCKED (no device) |
| Performance | `PERFORMANCE_REPORT.md` synthetic datasets + Macrobenchmark/baseline profile/StrictMode/Profiler on reference device | BLOCKED (no device) |
| Play Billing | License tester purchase/cancel/pending/restore/reinstall on active `eave_unlock` | BLOCKED (no Play Console/license testing) |
| Store/privacy | Reconcile docs, re-read live privacy URL, `store/validate.py`, merged manifest/`dumpsys` permission dump | OPEN (docs/pack) + BLOCKED (console/assets) |
| Release phase | Approval, signing, `prepare-release.mjs`, `store/render.py`, `media-capture.mjs`, data safety form, publish yes | BLOCKED by design |

## 5. Check results so far (baseline only)

| Check | Result | Status |
|---|---|---|
| `run-slot-tests.mjs` (`testDebugUnitTest`) | 36 tests, 0 failures/errors/skipped | PASS (baseline) |
| `verify.mjs --slot eave-home-maintenance --build` | 130 PASS / 1 FAIL (other slots `aso.listing`) / 3 UNVERIFIED / 4 SKIP; 16,877 ms; assembleDebug PASS 4,412 ms | PASS slot / FAIL unrelated project row / UNVERIFIED rows |
| `check-client-secrets.mjs` | PASS, 94 files | PASS |
| `check-in-app-policy.mjs` | PASS | PASS |
| Privacy URL live check | HTTP 200, 14,017 bytes | PASS (reachability) |
| `check-16k.py` debug APK | PASS, 8 `.so`, `p_align 0x4000` | PASS (debug only) |
| `check-outcomes.mjs` | NO-DATA | NOT_APPLICABLE / UNVERIFIED |
| `store/validate.py --validate-only` | 137 blocking rows | FAIL / BLOCKED (assets absent) |
| Device/ADB | no device attached; no record | BLOCKED |
| Post-fix verification | Not started in this audit snapshot | PENDING |

## 6. Blockers

1. **Remediation not verified yet:** another worker is editing core Kotlin code; baseline defects remain OPEN at this snapshot. No post-fix tests/build/device evidence exist.
2. **No physical device or emulator:** all on-device behavior, instrumentation, TalkBack/font-scale/tablet, notifications and performance evidence is `BLOCKED`; emulator is not an acceptable substitute.
3. **No Play Console/license-testing environment:** `eave_unlock` activation, purchase/restore/pending tests, Data Safety submission, mandatory declarations and console publication are `BLOCKED`.
4. **Release phase blocked by design:** no owner release approval (`release-approval.json` absent), no release keystore/config, no rendered store assets/captures/provenance. Phase 2 must not run before the owner's recorded approval.
5. **Store/docs drift:** CAMERA/free-tier/backup/review-network contradictions remain in `store/**` until code fixes land and docs are rewritten.
6. **Project-wide gate:** `aso.listing` FAIL is in other slots, not Eave; full-project release evidence must attribute/resolve it separately.

## 7. Final results (post-remediation, verified 2026-12-25)

| Final check | Target | Actual | Label / evidence | Status |
|---|---|---|---|---|
| Merged P0/P1 defects closed | 0 open P0/P1 | All P0 and P1 code defects in the merged register addressed: corrupt-ledger recovery + quarantine, `CAMERA` removed and system camera intent used, approved free-tier policy (4 assets/photos free/1 entry; backup/import free; PDF/CSV export + reminders paid), anchored recurrence, backup ZIP with photos + schema v2, atomic ledger store, gated export scheduling, sampled EXIF-correct decode, localized PDF/import/date/cost, unsaved-edit guards, export entitlement defense-in-depth, truthful reminder copy, RU terminology harmonized | MEASURED: edits under `app/src/main/**`; JVM 117/117 PASS; see `QUALITY_TRACEABILITY_MATRIX.md` §Post-remediation | PASS (code) |
| Regression tests added and passing | 36+ JVM; instrumentation executed | **117 JVM tests, 0 failures, 0 errors, 0 skipped** (`node scripts/run-slot-tests.mjs --slot eave-home-maintenance --rerun`). Instrumented suite **compiles** (`:app:compileDebugAndroidTestKotlin` BUILD SUCCESSFUL) but is not executed (no device) | MEASURED: command output 2026-12-25 | PASS (JVM) / UNVERIFIED (instrumented runtime) |
| `verify.mjs --slot ... --build` | slot checks PASS; project-wide FAIL attributed/resolved | **130 PASS, 1 FAIL, 3 UNVERIFIED, 4 SKIP** (18,158 ms). `build` PASS (`assembleDebug` 7,199 ms, JDK 17). Sole FAIL is `aso.listing` on unrelated legacy slots (`2026-09-22-smoke` etc. placeholder contact email/privacy URL), not Eave. UNVERIFIED = `pack.inventory`, `pack.media` (phase-1: no `store/assets`), `slot.device` (no record/device). Eave-owned checks PASS: `slot.locales` (615 keys, plural parity), `locale.hardcoded`, `uiux.a11y`, `settings.*`, `review.*`, `slot.manifest` (1 permission), `slot.inAppPolicy`, `slot.differentifiers` (5 shipped, 0 deferred), `slot.naming`, `arch.layers`, `check-client-secrets`, `check-in-app-policy` | MEASURED: command output | PASS (Eave slot) / FAIL (unrelated project row) |
| Device matrix D-01..D-22 | executed with evidence; `slot.device` PASS | Not executed: no physical device/emulator attached (`adb` unavailable); no `device-verification.json` | UNVERIFIED / BLOCKED: requires attached device + `DEVICE_TEST_MATRIX.md` run | **BLOCKED** |
| Performance targets | cold start ≤2 s; no crash/ANR/OOM; datasets 0–1,000 assets / 10,000 entries | No runtime numbers: sampled decode + lazy/searchable lists implemented, but Macrobenchmark/Profiler/StrictMode and large datasets not measured | UNVERIFIED / BLOCKED: requires physical device | **BLOCKED** |
| Privacy/security/Data Safety consistency | no contradictions; policy live + in-app; `CAMERA` absent; `billing_state` excluded | `CAMERA` absent from manifest; `billing_state.xml` excluded from both backup XMLs; store/docs rewritten to approved policy; `slot.inAppPolicy` + `check-client-secrets` PASS; policy URL reachable (HTTP 200, measured pre-edit; re-read after doc edits recommended) | MEASURED: source/XML checks + commands | PASS (code/docs) |
| Play Billing/license testing | purchase/cancel/pending/restore verified | Pending state surfaced in code (`pendingUnlock`) and never grants entitlement; restore/retry handled; real Play license-tester flows not executed (no Play Console/device) | UNVERIFIED / BLOCKED | **BLOCKED** |
| Release approval/signing/store pack/captures | recorded approval + signed artifacts + rendered pack/captures | No `release-approval.json`, no signing keystore, no `store/assets`, no captures/provenance; phase-2 forbidden until owner approval (`release-gate.mdc`) | MEASURED: file absence checks | **BLOCKED (by design)** |
| **Final recommendation** | **GO only if all above verified and owner approves** | **Code remediation verified; phase-1 device verification + phase-2 release gate outstanding** | — | **WITHHELD (not a ship verdict)** |

**Residual code items explicitly left open or shortened** (recorded rather than claimed fixed):

- Export screen card rhythm / list animations / splash screen (`EAVE-22`, `EAVE-23`, `EAVE-28`) — P3 polish; splash needs a new dependency (not added).
- CSV machine tokens remain English (`EAVE-27`); CSV export exports whole ledger, no per-home picker (`X-11`).
- Undo snapshot is in-memory, not durable across process death (`A-04`).
- Pending-purchase state is session-local (`MutableStateFlow`), not persisted across process death; inferred from a non-owning purchase result (`BIL-01` residual).
- TalkBack traversal, 200 % font-scale RU layouts, notification tap, camera intent, WorkManager reschedule and instrumentation runtime remain `UNVERIFIED` (device-only).
- `aso.listing` FAIL lies in unrelated pre-existing legacy slots and was not touched.
