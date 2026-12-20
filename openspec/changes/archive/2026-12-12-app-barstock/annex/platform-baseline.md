# Annex platform-baseline — dated Android, Google Play and toolchain baseline

**Status:** checked 2026-10-25. This is a **dated baseline, not proof.** Every row is a reading of a
published page or a factory pin on one day; none of it is evidence that the versions compile together,
that a dependency resolves, or that a device runs the result. Re-verify at version freeze and before
every submission.

**What a date means here.** A row's `Checked` value is the day its value was read, not the day it was
proven. A version table is a starting position for a build, and the build is what produces evidence
(`P.3`, `P.7`).

---

## P.1 The table

Two rows carry the SDK target value, because there are two different settings behind it. **They are
not the same setting and SHALL NOT be conflated**: Play's floor is a publishing requirement that moves
on Google's schedule, and this project's default is a product decision about which platform behaviour
this app chooses to run against. A build that satisfies one and not the other is a build that is either
ineligible for upload or untested on the platform it targets.

| Item | Value | Note | Checked |
| --- | --- | --- | --- |
| Compose BOM | `2026.09.00` | The live official setup page at audit time; the earlier "correction" to `2026.08.00` was a stale-cache error and is reversed | 2026-10-25 |
| `compileSdk` | `37` | Required by stable Compose 1.12 | 2026-10-25 |
| `targetSdk` — **project default** | `37` | Reached after the API-37 behaviour-change test gate passes; this is what the app is built and tested against, not what Play demands | 2026-10-25 |
| `targetSdk` — **Google Play floor** | `36` | The current Play policy minimum for new apps and updates; a publishing requirement, never this project's default | 2026-10-25 |
| `minSdk` | `26` | Factory baseline | 2026-10-25 |
| AGP | `9.4.1` (factory pin); **`9.1.1` is the floor** for Compose 1.12 + `compileSdk 37` | One Kotlin strategy: AGP built-in Kotlin **or** the external Kotlin plugin — never both | 2026-10-25 |
| Gradle | `9.7.1` | Factory pin | 2026-10-25 |
| Kotlin / Compose compiler | `2.3.21` | Must match each other and the AGP strategy | 2026-10-25 |
| Navigation 3 | `1.2.0` stable, Compose-native | Navigation 2 is maintenance-only; do not introduce it | 2026-10-25 |
| Material 3 Adaptive | `1.3.0` stable **plus** `androidx.compose.material3:material3-adaptive-navigation-suite` | `NavigationSuiteScaffold` does not resolve without the explicit artifact | 2026-10-25 |
| Room | `2.8.5` | Dated reference; re-verify at freeze; KSP must match the Kotlin strategy | 2026-10-25 |
| DataStore | `1.3.0` | Dated reference | 2026-10-25 |
| Play Billing | `9.1.0` | Dated reference | 2026-10-25 |
| QR | CameraX + bundled `com.google.mlkit:barcode-scanning` | Version pinned at freeze; never a Play-services-downloaded model | 2026-10-25 |
| Native / 16 KB | deadline 2027-02-01 | Inspect the final AAB for `.so` files | 2026-10-25 |
| Dependencies | stable only | No `+`, no alpha/beta/RC in the release graph | 2026-10-25 |

Every item whose version this table does not state — KSP, CameraX, ML Kit barcode scanning, and any
library a capability later adds — is **pinned at version freeze from the official release notes**. No
such version SHALL be guessed here, and a version appearing in a build file that is not in this table
SHALL be traceable to a release note read on a date.

## P.2 One coherent Kotlin strategy

**P.2.1 One strategy, chosen once.** The project SHALL use either **AGP's built-in Kotlin** or the
**external Kotlin Android plugin** (`org.jetbrains.kotlin.android`). It SHALL NOT use both, and it
SHALL NOT switch between them without a recorded reason. Applying the external plugin beside built-in
Kotlin is not a style choice: it produces two compiler configurations, a duplicated compiler plugin
registration, and a Compose compilation whose version resolution cannot be explained from the build
files. The factory's own default maps `org.jetbrains.kotlin.android` to AGP 9's built-in Kotlin
(`AGENTS.md`, "Defaults to suppress"), and annex A §A.13 declares built-in Kotlin as this change's
choice; the alternative is coherent only if a real constraint forces it and `design.md` records which
one and why.

**P.2.2 The processor matches the strategy.** KSP SHALL be the release built against the pinned Kotlin
version, and the Compose compiler SHALL be the one that matches that same Kotlin version. A KSP
artifact built for a different Kotlin, or a Compose compiler pinned to a different one, fails at
configuration time with an error that looks like a plugin problem; the cause is a strategy that was
half-switched.

**P.2.3 Three things before feature code.** A clean debug build, Room/KSP processing and one minimal
Compose UI test are **prerequisites**, not milestones: they are what proves the graph is coherent, and
annex A §A.23 fixes them in that order. Deep feature work SHALL NOT begin until all three have been
observed on the pinned stack (`P.3`).

## P.3 Prerequisites before feature code

Each row is a prerequisite with the **exact observation** that satisfies it. A prerequisite is not
satisfied by reading a build file, by a green CI badge whose job is not the one named, or by an agent's
statement that it worked.

| # | Prerequisite | The exact observation |
| --- | --- | --- |
| 1 | **A clean `assembleDebug`** | one Gradle invocation builds the debug variant from a clean tree and reports success, and the APK named by the task exists at `app/build/outputs/apk/debug/app-debug.apk`. The command and its output are recorded; a cached task reported `UP-TO-DATE` on a clean tree is not a build |
| 2 | **KSP generates the Room schema** | the KSP task for the debug variant ran in that build, and the exported schema JSON appears in `schemas/`, containing the entity tables of annex A §A.6 rather than an empty or previous file; a migration test exists from v1 (annex A §A.23) |
| 3 | **One Compose UI test runs** | at least one test composes a screen and asserts a node, executed by a Gradle test task, and its XML result reports one test executed with no failures and no skips. A skipped test is not a run; a `STALE` result from a previous invocation is not evidence (`AGENTS.md`, `run-slot-tests.mjs`) |
| 4 | **Exact versions, stable graph** | the version catalog declares exact versions — no `+`, no `latest.release`, no `[1.0,2.0)` range — and the resolved release runtime configuration contains no `alpha`, `beta` or `rc` coordinate. The resolved list is read, not assumed from the catalog |
| 5 | **The merged manifest is read and its permissions recorded** | the manifest produced by the manifest merge for the debug variant is opened, and every `<uses-permission>` it contains is transcribed into the slot's verification record with the component or dependency that contributed it. The source manifest is not a substitute: a dependency's capability merges permissions the app never wrote (`annex A §A.12`) |

A prerequisite that cannot be observed is reported as `NOT RUN` or `BLOCKED`, never as satisfied. A
successful compile is not UI acceptance and not release readiness (`annex E`).

## P.4 Play obligations

**P.4.1 The target API floor moves, so it is re-read rather than remembered.** The floor is Play's,
published on its target-API page, and it is checked in two places before a submission: the published
requirements page, and the Play Console's own release page for the app, which states the requirement in
the form that will actually block an upload. The value read, and the date it was read, SHALL be recorded
beside the release; if it differs from this table's floor the pin is raised deliberately, with the change
recorded, never patched silently. This change's own project default (`targetSdk 37`) is a separate
setting (`P.1`) and does not discharge the floor question.

**P.4.2 The 16 KB native-page-size deadline.** The deadline is **2027-02-01**. It matters **only when
the final release AAB contains `.so` files**: an app with no native libraries has nothing to align, and
an app whose dependencies ship native code inherits their alignment. The obligation is therefore
conditional and read from the artifact: the built AAB is inspected for native libraries, and if any
exist, their ELF `p_align` per `PT_LOAD` and the container offset are measured
(`python scripts/check-16k.py` on the built artifacts). Until that measurement is read, the readiness is
`confirmation-required`, never assumed from the absence of source-level native code.

**P.4.3 No paid API key in the client.** No secret SHALL ship in the app. A key literal in
`app/src/main/` — Kotlin, a string resource, JSON, ProGuard rules, the version catalog — is inside the
APK and readable by anyone who installs it; obfuscation does not change that, and a provider SDK whose
only useful form needs a server-side secret is the same defect one step earlier. A capability that needs
a keyed service is served from a server-side environment — factory-written or the provider's own — and
its serving cost is stated in the revenue arithmetic. The gate is
`node scripts/check-client-secrets.mjs --slot barstock`; rule
`.cursor/rules/client-secrets.mdc`. A clean run is a sensor's report, not a certificate that no key
exists in a form the sensor cannot see.

## P.5 Offline and permission consequences

**P.5.1 The barcode model is bundled and proven offline.** QR decoding SHALL use the **bundled**
`com.google.mlkit:barcode-scanning` model, not a model downloaded through Google Play services. The
observation that proves it is a real one: on a **clean install** on the test device, in **airplane
mode**, a label is scanned and resolves. A scan that only works after the device has been online has
proved the opposite of the requirement, and the scan requirement SHALL NOT be marked delivered until
the offline observation exists (`annex D §D38`).

**P.5.2 The QR dependency's merged manifest is read, and what it declares is disclosed.** The QR stack
may contribute permissions the slot never wrote. Those SHALL be read from the merged manifest (`P.3`
row 5) and **disclosed in the Play Data safety declaration** — not denied, not removed by a manifest
edit that fights the merge, and not assumed absent because the source manifest does not name them. The
declaration describes the **built** app and its merged SDKs, including Play Billing's own data handling
(`annex A §A.12`).

**P.5.3 `CAMERA` is asked for at the moment of use, with a fallback that works.** `CAMERA` SHALL be
requested only when the operator taps `Scan label`, never at launch, on Home or during reconciliation. A
denial SHALL leave manual ID lookup fully usable, explain that it remains available, offer the system
app-settings path for a permanent denial, and SHALL NOT re-prompt in a loop. A runtime permission that
buys nothing remains a defect even when it is disclosed.

**P.5.4 The notebook stays local, and the platform is told so.** The local-only contract of annex A
§A.12 and §A.22 — `allowBackup="false"`, `dataExtractionRules` excluding the notebook from **both**
cloud backup and device transfer, and a legacy `fullBackupContent` for older devices — is the platform
consequence of this baseline: the OS's default is to include app-private data, so silence is a backup
nobody chose. The final attribute values are read from the merged manifest and from the built artifact,
not from the source manifest.

## P.6 Official sources

The links below are the pages this baseline was read from on 2026-10-25, reproduced exactly as the
audit records them. Re-reading a page is a dated reading, not a compatibility proof (`P.7`).

- Compose setup and compile SDK: https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- Compose BOM: https://developer.android.com/develop/ui/compose/bom
- Navigation 3: https://developer.android.com/jetpack/androidx/releases/navigation3
- Material 3 Adaptive: https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive
- AGP/Gradle compatibility: https://developer.android.com/build/releases/about-agp
- Kotlin built-in AGP migration: https://developer.android.com/build/migrate-to-built-in-kotlin
- Google Play target API: https://support.google.com/googleplay/android-developer/answer/11926878
- Android Auto Backup: https://developer.android.com/identity/data/autobackup
- 16 KB page size: https://developer.android.com/guide/practices/page-sizes
- Compose screenshot testing: https://developer.android.com/training/testing/ui-tests/screenshot
- Compose accessibility testing: https://developer.android.com/develop/ui/compose/accessibility/testing
- Room: https://developer.android.com/jetpack/androidx/releases/room
- DataStore: https://developer.android.com/jetpack/androidx/releases/datastore
- Play Billing: https://developer.android.com/google/play/billing/release-notes

## P.7 What this baseline does not prove

- **A dated reading of a published page is not compatibility evidence.** Two libraries can each be
  stable and still disagree with each other, and a BOM can be current while a transitive resolution is
  not. Only a clean build and a test run on the pinned graph are evidence, and they are `P.3`'s subject.
- **The graph is coherent only as a whole.** AGP, Gradle, the Kotlin strategy, the Compose compiler,
  KSP, the BOM, Navigation 3, Material 3 Adaptive, Room, DataStore and Billing are one resolution, not
  ten independent pins. A version changed in isolation is a graph change with a build to re-prove.
- **No row here was measured on a device.** The two device facts this change relies on — the offline
  scan and the recorded frame readings — are `annex D §D38` and `annex E`'s evidence, and neither exists
  yet.
- **Every version named here is re-verified at freeze.** A pinned version is a candidate until the
  build proves it; a version read in October and shipped in December is a version nobody re-checked.
- **The floor is a moving target.** Play's target-API requirement changes on Google's schedule, not on
  this document's, so a release that trusts this table without re-reading the published page is a
  release that may be ineligible to upload (`P.4.1`).
- **Nothing in this annex has been built, resolved or run.** The audit that produced it validated
  documents, not an Android project; the environment had no application source. Every row is therefore
  a starting position, and every build, KSP, test, device and AAB claim in this change remains
  `NOT RUN` or `BLOCKED` until an implementation produces the observation.
