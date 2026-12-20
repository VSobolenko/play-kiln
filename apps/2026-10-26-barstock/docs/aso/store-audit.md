# BarStock: Cut Planner — publication-readiness audit

Audited: `apps/2026-10-26-barstock` (applicationId `com.gexetr.barstock`), 2026-12-11, against the current tree.
Method: files read directly; read-only gates run (`node scripts/verify.mjs --slot barstock`, `check-economics`, `check-naming`, `check-differentiators`, `check-client-secrets`, `check-in-app-policy`). **No Gradle, release, signing or store-render command was run, and no code or asset was modified.** Temporary extractions (AAR manifests) were written under `.kiln/scratch/` only.

## Verdict

The slot is **not publication-ready**. It is a substantial, well-structured phase-1 app (76 Kotlin files, real Room/Compose/Navigation-3 code, en+ru resources), but nothing that a Play upload needs exists yet: there is **no upload key and no `keystore.properties`** (release falls back to the debug signing config), **no release approval record**, **no AAB** (`dist/` is empty), and **no store pack** (`store/listing.json` is absent, the listing copy is `TODO`, `privacy.md` and `data-safety.md` are unfilled templates, `store/assets/` does not exist). The privacy policy is missing in both places Play requires it, and the in-app policy link does not exist even though the About screen says it does. The factory's own gates also fail: all 13 promise claims are still `deferred` with no shipped connective handoff, the launcher icon is still the scaffold placeholder, the studio has no registered mark for this slot, and the declared palette exceeds the hue-family rule. The objective gates report **8 FAIL, 12 UNVERIFIED, 4 SKIP** in `node scripts/verify.mjs --slot barstock`.

## Findings

| # | PROBLEM | EVIDENCE (file:line or command) | RISK | PRIORITY | RECOMMENDATION |
|---|---|---|---|---|---|
| 1 | No upload keystore and no `keystore.properties`; release build silently signs with the debug config | `Get-ChildItem apps\2026-10-26-barstock` (no `keystore.properties`); `~/.playkiln/keystores/` has no `com.gexetr.barstock.jks` (MEASURED); `app/build.gradle.kts:99-104` falls back to `signingConfigs.getByName("debug")` | A release AAB would carry a throwaway debug identity; losing it loses the app's upload identity | P0 | With the owner's explicit authorisation, run `node scripts/sign-release.mjs --slot barstock --generate` (needs a recorded release approval) and back the `.jks` + password up off-machine |
| 2 | No `store/listing.json`; listing copy is unfinished | `Glob apps/2026-10-26-barstock/store/**` → no `listing.json`; `store/listing.md:7` (`TODO: ≤80 characters`), `:12` (`TODO: expand…`), `:15` (category `TODO`), `:18` (tags `TODO`); verify rows `pack.listing`, `pack.placeholders` UNVERIFIED | Play cannot be given a title, short/full description, category or tags | P0 | Author `store/listing.json` (en-US + ru-RU), then `python scripts/store/render.py --slot barstock` in phase 2 |
| 3 | No privacy policy: no HTTPS URL in the pack, and the policy document is a stub | `store/privacy.md:3` (`Last updated: TODO`), `:6`, `:9`, `:12`; no `privacyPolicyUrl` anywhere (no `listing.json`); no URL string in `app/src/main/res` (rg `https?://` found only XML namespaces) | Play requires a policy URL on the listing and inside the app; a stub is refused by `publish-privacy.mjs` | P0 | Complete `store/privacy.md`, then `node scripts/publish-privacy.mjs --slot barstock` (runbook `docs/privacy-policy-hosting.md`) |
| 4 | No recorded release approval | `apps/2026-10-26-barstock/release-approval.json` absent (MEASURED); `.cursor/rules/release-gate.mdc` makes six release entry points refuse without it | Every phase-2 script refuses; signing `--generate` refuses too | P0 | Owner reviews the app, then `node scripts/approve-release.mjs --slot barstock --note "<owner's own words>"` |
| 5 | All 13 promises are `deferred`; no shipped connective handoff | `differentiators.json:17,31,45,59,73,87,101,115,129,143,157,171,185` all `"status": "deferred"`; `node scripts/check-differentiators.mjs --slot barstock` → `BLOCKED … no shipped claim names a connective depth family`; verify `slot.differentiators` FAIL | The factory would ship the middle of the job without the promise that made it distinct | P1 | Finish the handoffs (PDF/CSV/JSON export, backup/restore, remnant search) and move each claim to `shipped` with a proof, or narrow/drop it in writing |
| 6 | In-app privacy link does not exist, but the About screen says it does | `about_privacy_note` shown at `ui/about/AboutScreen.kt:62`; `settings_privacy` declared at `res/values/strings.xml:541` and referenced nowhere in Kotlin (`rg settings_privacy app/src/main/java` → no matches); no privacy row in `ui/settings/SettingsScreen.kt` (rows at `:248-346`) | Play requires the policy reachable in-app; the current text is also false to the user | P1 | Add a Settings/About row that opens the policy URL (`ACTION_VIEW`/`LocalUriHandler`) from a `translatable="false"` string, or remove the claim |
| 7 | Data-safety form is an empty template although Billing transports purchase data | `store/data-safety.md:8-9` (unticked), `:14-26` (empty table), `:28-29` (`1. …`, `2. …`); `capabilities/billing/capability.json:18-25` declares Financial info (purchase history) and `:28` `networkRequired: true` | A wrong or empty Data safety declaration is a Play policy risk and can be rejected | P1 | Declare Financial info (purchase history, not shared, app functionality), no ads, no analytics; confirm against the merged manifest and SDK list |
| 8 | Reviewer access is a placeholder; no way for a reviewer to reach Pro workflows | `store/review-notes.md:7-9` (`…`), `:17`; Pro is purchase-gated (`capabilities.json` enables `billing`) and `.env.example:15-17` only names `REVIEWER_PROMO_CODE` | Reviewers cannot exercise paid features → review rejection or long delay | P1 | Fill the notes, issue a promo code, and describe exactly how to unlock Pro |
| 9 | Pro sheet advertises QR scanning that the app does not implement; camera/ML Kit dependencies have no consumer; no CAMERA permission | `ui/common/ProSheet.kt:66` references `pro_feature_qr` (`strings.xml:555`); no scanner code (`rg "import androidx.camera\|import com.google.mlkit" app/src` → none); deps at `app/build.gradle.kts:195-199`; no `<uses-permission>` in `AndroidManifest.xml` (rg) | A paid benefit that does not exist is misleading purchase copy; dead deps enlarge the APK | P1 | Either implement the scanner (with `CAMERA` permission declared) or remove the QR benefit line and the unused dependencies |
| 10 | Launcher icon is the scaffold placeholder and the studio has no mark for this slot | verify `icons.mark` FAIL (`mark-barstock` absent from `MARK_REGISTRY` in `scripts/lib/icon_design.py`); `icons.launcher` FAIL (`ic_launcher_foreground.xml:10` identical geometry to the scaffold) | The store identity cannot be rendered; the shipped icon is not the app's | P1 | Register the mark in the studio's registry and render the launcher vectors from `store/studio.json` |
| 11 | No on-device verification record | `apps/2026-10-26-barstock/device-verification.json` absent; verify `slot.device` UNVERIFIED | A claim about the app on a phone is unaccounted for | P1 | Install the debug APK on the attached phone and record the journey (`device-verification.json`, with `buildDigest`) |
| 12 | `dist/` is empty: no AAB, so the artifact-level checks cannot run | `Get-ChildItem -Recurse apps\2026-10-26-barstock\dist` → nothing; verify `deps.artifact` SKIP (`no dist/release-manifest.json`), `apk.sixteenKb` SKIP, `build` UNVERIFIED | Dependency floors, signature and 16 KB readiness are all unproven for the artifact | P1 | After approval: `node scripts/prepare-release.mjs --slot barstock`, then `node scripts/verify.mjs --slot barstock` decides `deps.artifact`; `python scripts/check-16k.py apps/2026-10-26-barstock/dist/*.apk apps/2026-10-26-barstock/dist/*.aab` |
| 13 | No pack media and no ru-RU store copy | `store/assets` absent (MEASURED); `pack.media` UNVERIFIED; `store/listing.md` is English-only; `store/graphics.md:3-5` is a three-line template | No icon, feature graphic or screenshots to upload; Russian users get no localized listing | P1 | In phase 2, render the pack from `studio.json` and add ru-RU listing fields |
| 14 | `settings.theme` FAILs although the app has a wired theme picker | verify `settings.theme` FAIL; source shows `ThemeMode` at `data/settings/AppSettings.kt:56`, rows at `ui/settings/SettingsScreen.kt:222-226`, applied at `MainActivity.kt:42` | A gate failure that reads like a product defect while the feature exists | P2 | Re-read `scripts/core/settings.mjs`'s surface detection (INFERRED: it is not scoring a `data/settings` declaration as the surface's own); fix the sensor or the declaration placement, never the requirement |
| 15 | `settings.persistence` FAIL: DataStore declared inside the settings surface file | verify `settings.persistence` FAIL at `data/settings/AppSettings.kt:220` (`preferencesDataStore(...)`) | Untestable/preview-hostile settings wiring | P2 | Move the store into the data layer behind a repository, expose it through a ViewModel |
| 16 | Declared palette has 4 chromatic hue families, rule allows 3 | verify `palette.families` FAIL (`store/studio.json:1`: H27.8 oxide, H78.1 amber, H143.9 green, H216.7 accent) | Identity rule violation; weakens the one-accent design | P2 | Merge or demote one family (e.g. make oxide a tint of amber) and re-check with `palette.mjs` |
| 17 | `build.toolchain` FAIL is caused by a comment, not a plugin | verify `build.toolchain` FAIL citing `app/build.gradle.kts:18`; lines 17-18 are a comment ("never mixed with the external `org.jetbrains.kotlin.android` plugin"); the `plugins {}` block (`:9-22`) declares no such plugin | A false positive that keeps verify red and hides real findings | P2 | Reword the comment, or make the check strip Kotlin comments before matching (the check owns the rule) |
| 18 | Registry and state still say `scaffolded` while the app is fully built out | `registry/apps.json:135` `"status": "scaffolded"`; `.kiln-state.json` `"status": "scaffolded"` | Lifecycle reporting is misleading for the operator | P2 | Update the slot state when the build stage advances (not part of this audit) |
| 19 | The Pro entitlement cache is inside the backup include scope, and the backup exclusions name template files the app does not have | `res/xml/backup_rules.xml:5-13` and `data_extraction_rules.xml:5-15` include `domain="file" path="."` and exclude `secrets.xml`, `auth_tokens.xml`, `secrets/`, `tokens/`, `secrets.db`, `tokens.db`; the real sensitive store is `preferencesDataStore(name = "pro_entitlement")` at `domain/pro/EntitlementRepository.kt:444` (DataStore lives under `files/datastore/` — INFERRED) | A restored cloud backup could surface a Pro entitlement on another device until Play re-verifies (monetization leak) | P2 | Exclude the entitlement DataStore from cloud backup/device transfer and replace the template exclusions with this app's real file names |
| 20 | Unused strings and a bundled ML Kit model with no consumer | `settings_privacy`/`settings_privacy_unavailable` at `values/strings.xml:541-542` unreferenced; QR strings at `:470-474` unreferenced; `com.google.mlkit:barcode-scanning` at `app/build.gradle.kts:199` (bundled model ships in the APK) | Dead resources and APK weight; confusing inventory of behaviour | P2 | Remove or wire them; decide the QR feature before phase 2 |
| 21 | Checklist and graphics docs are generic templates | `store/checklist.md` (18 unticked `- [ ]` items); `store/graphics.md:3-5` | Nothing records what was actually done for this slot | P2 | Replace with the slot's real, dated checklist before the release review |

Priority counts in this table: **P0 = 4, P1 = 9, P2 = 8** (21 findings).

## 1. Dependencies and toolchain

**Pins vs `AGENTS.md` "Required toolchain" (MEASURED, `gradle/libs.versions.toml` + `app/build.gradle.kts`):**

| Item | Slot value | AGENTS.md contract | Verdict |
|---|---|---|---|
| Gradle | 9.7.1 (`gradle/wrapper/gradle-wrapper.properties:3`) | 9.7.1 | matches |
| AGP | 9.4.1 (`libs.versions.toml:2`) | 9.4.1 | matches |
| Kotlin | 2.3.21 (`:3`) | 2.3.21 | matches |
| Compose BOM | 2026.09.00 (`:4`) | 2026.09.00 | matches |
| compileSdk / targetSdk / minSdk | 37 / 36 / 26 (`app/build.gradle.kts:34,46,41`) | 37 / 36 / 26 | matches |
| Build Tools | 36.0.0 (`:37`) | 36.0.0 | matches |
| JDK | 17 (`compileOptions`, `:108-112`) | 17 minimum | matches |

- **Fragment floor:** the catalog pins `fragment = "1.9.1"` (`:27`) and the app constrains it (`app/build.gradle.kts:212-215`). This equals the floor in `scripts/lib/play-dependency-floors.json` (MEASURED). The **artifact** is unverified because no AAB exists.
- **Billing:** `billing = "9.1.0"` (`:26`), matching `capabilities/billing/capability.json:10` (MEASURED).
- **Camera / ML Kit:** `cameraX = "1.6.2"` (`:32`), `mlkitBarcode = "17.3.0"` (`:33`), declared at `app/build.gradle.kts:195-199`, with **no importer anywhere** in `app/src` (MEASURED by rg).
- **`dist/` holds no AAB** (MEASURED: `Get-ChildItem -Recurse dist` printed nothing). The artifact check is therefore **UNVERIFIED**; the command that decides it, after a release build, is `node scripts/verify.mjs --slot barstock` (its `deps.artifact` row reads `dist/release-manifest.json`).

## 2. Signing

- `keystore.properties` **does not exist** in the slot (MEASURED); only `keystore.properties.example` is present, with its fields commented out (`:22-26`).
- `~/.playkiln/keystores/` holds no `com.gexetr.barstock.jks` (MEASURED, names listed only; no key material read).
- `app/build.gradle.kts:99-104` uses the debug signing config when no keystore is configured, so a release build today would not carry the app's upload identity.
- Play App Signing **is described**: `docs/signing.md:108-112` (upload key vs Google's app-signing key) and `keystore.properties.example:22-23`. Gaps: no upload key for this slot, example file only, no config, and no backup recorded (the backup is the owner's act, `docs/signing.md` § "The backup").
- Nothing was created or rotated; no secret was read or printed.

## 3. Listing and ASO coverage

| Field | State | Evidence |
|---|---|---|
| `listing.json` | **missing entirely** | `Glob store/**` has no `listing.json`; `pack.listing` UNVERIFIED |
| Title | `BarStock: Cut Planner` — 21 chars, ≤ 30, matches `naming.json` | `store/listing.md:4`; `naming.json:4`, `:140-143`; `check-naming.mjs` PASS |
| Short description | `TODO` | `store/listing.md:7` |
| Full description | internal "Idea:" text + `TODO` | `store/listing.md:10-12` |
| Category / tags | `TODO` | `store/listing.md:15,18` |
| ru-RU copy | **absent** (naming has a ru title, the pack has nothing) | `store/listing.md` is English-only; `naming.json:142` |
| `privacyPolicyUrl` | **absent** (no listing.json) | `check-in-app-policy.mjs` → `UNVERIFIED no store/listing.json` |
| Contact email | **absent** (no listing.json); the app's own copy has no email either | `store/listing.md`; `res/values/strings.xml` (no address) |
| Store media | none | `store/assets` absent; `pack.media` UNVERIFIED |
| Graphics doc | generic template | `store/graphics.md:3-5` |

## 4. Permissions, Data safety and privacy

- **Declared permissions in the app manifest: none** (MEASURED: `rg uses-permission app/src` → no matches; `AndroidManifest.xml` has no `<uses-permission>`).
- **Merged manifest is UNVERIFIED** (no build run). What the dependencies bring, measured from their AARs: `com.android.billingclient:billing:9.1.0` declares `com.android.vending.BILLING`; CameraX `camera-camera2` declares only an internal service; bundled ML Kit declares no permission. So the merged set is expected to be `BILLING` alone (INFERRED). Decided by a build and reading the merged-manifest intermediate.
- **Camera/QR use:** the app has a QR *encoder* (`domain/report/QrEncoder.kt`) for printed labels, but **no camera use and no scanner** (no CameraX/ML Kit imports, no `CAMERA` permission). Only Pro-sheet copy and unused strings mention scanning (`ui/common/ProSheet.kt:66`; `strings.xml:470-474,555`).
- **Billing:** enabled in `capabilities.json`; purchase UI in Home/Plan/Reconcile/Settings; the billing capability declares Financial info (purchase history) and network access (`capabilities/billing/capability.json:18-28`).
- **Data-safety doc vs SDKs:** the doc is blank (`store/data-safety.md:14-26`) and declares nothing, while Billing transports purchase history (ON RECORD, capability.json). ML Kit's bundled model runs on-device; whether it emits diagnostics is **UNVERIFIED** here. Play Review KTX is used (`ui/review/InAppReview.kt`).
- **In-app privacy link:** absent. `node scripts/check-in-app-policy.mjs --slot barstock` exits 2 (`no store/listing.json`), and independently there is no policy URL resource and `settings_privacy` is referenced nowhere (MEASURED).
- Backup: `allowBackup=true`, `dataExtractionRules` + `fullBackupContent` present and separate cloud-backup from device-transfer (`AndroidManifest.xml:15-18`), but their exclusions do not cover the entitlement store (finding 19).

## 5. Locales

- `res/values/` and `res/values-ru/` both exist; `locales_config.xml:6-7` declares `en` and `ru`; `androidResources.localeFilters` is `en, ru` (`app/build.gradle.kts:61`) (MEASURED).
- Key parity: 812 shared string keys; the only keys without a ru counterpart are non-translatable (`app_name`) or theme/colour names. No ru-only keys (MEASURED by comparing resource files).
- Translation quality: 5 shared values are byte-identical between en and ru, and all 5 are format-only strings or a brand (`%1$s · %2$s × %3$d`, `BarStock Pro`, …). Sampled ru values are genuine Russian (`Главная`, `Заказы`, `Склад`). No `TODO`/`[translate]`/`Lorem ipsum`/U+FFFD in `values-ru` (rg, MEASURED).
- No pseudolocale is declared or shipped (verify `locale.pseudolocale` PASS).

## 6. Version and SDK fields

- `versionCode = 1`, `versionName = "0.1.0"` (`app/build.gradle.kts:47-48`).
- `minSdk 26`, `targetSdk 36`, `compileSdk 37`, `buildToolsVersion 36.0.0` (`:34,37,41,46`).
- Against the Play floor (targetSdk/compileSdk ≥ 36 for new submissions, ON RECORD — `.cursor/rules/play-compliance.mdc`): **satisfied**.
- The slot's own comment (`:42-45`) keeps targetSdk at 36 until an API-37 behaviour gate is recorded; that is a deliberate choice, not a Play defect.

## 7. Objective verification snapshot

`node scripts/verify.mjs --slot barstock` → **106 PASS, 8 FAIL, 12 UNVERIFIED, 4 SKIP**, verdict FAIL (MEASURED).

- **FAIL:** `build.toolchain` (comment false positive, finding 17), `icons.mark`, `icons.launcher`, `palette.families`, `slot.buildConfig` (same cause as `build.toolchain`), `slot.differentiators`, `settings.theme`, `settings.persistence`.
- **UNVERIFIED:** `pack.inventory`, `pack.media`, `pack.listing`, `pack.releaseNotes`, `pack.placeholders`, `icons.provenance`, `icons.licence`, `slot.locales`, `slot.uiCoverage`, `slot.device`, `slot.inAppPolicy`, `build`.
- **SKIP:** `pack.provenance`, `apk.sixteenKb`, `deps.artifact`, `slot.outcomes`.

Other gates run: `check-economics` PASS; `check-naming` PASS (with `SKIP no listing.json`); `check-differentiators` BLOCKED (exit 1); `check-client-secrets` PASS (101 files, no key-shaped literal or paid-provider SDK); `check-in-app-policy` UNVERIFIED (exit 2).

## What was not done, and what would decide the open questions

- **No Gradle run** (constraint): the merged manifest, the compiled build and the AAB dependency inventory are unproven. Decided by `node scripts/verify.mjs --slot barstock --build` (build + source checks), and after a release build by `node scripts/verify.mjs --slot barstock` (`deps.artifact`) and `python scripts/check-16k.py apps/2026-10-26-barstock/dist/*.apk apps/2026-10-26-barstock/dist/*.aab`.
- **No signing action**: no key was created or inspected beyond file existence.
- **No store render**: `store/assets` does not exist and rendering is a phase-2 action.

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| `dist/` holds no APK/AAB | MEASURED | `Get-ChildItem -Recurse apps\2026-10-26-barstock\dist` → no output |
| `keystore.properties` does not exist for this slot | MEASURED | directory listing of `apps/2026-10-26-barstock` |
| No `com.gexetr.barstock.jks` exists in the factory keystore directory | MEASURED | `Get-ChildItem "$HOME\.playkiln\keystores" -Name` (names only) |
| Release builds fall back to debug signing without a keystore | MEASURED | `app/build.gradle.kts:99-104` |
| The slot declares no permission of its own | MEASURED | `rg uses-permission app/src` → no matches |
| Billing AAR declares `com.android.vending.BILLING` | MEASURED | extracted `AndroidManifest.xml` from `billing-9.1.0.aar` (Gradle cache) |
| Merged manifest permission set is `BILLING` only | INFERRED | from the three AAR manifests read + the empty app manifest |
| CameraX and bundled ML Kit are declared but never imported | MEASURED | `rg "import androidx.camera\|import com.google.mlkit" app/src` → none; `app/build.gradle.kts:195-199` |
| Fragment pin 1.9.1 equals the factory floor | MEASURED | `libs.versions.toml:27`; `scripts/lib/play-dependency-floors.json` |
| The shipped AAB's Fragment version is at or above the floor | UNVERIFIED | needs a release build, then `node scripts/verify.mjs --slot barstock` (`deps.artifact`) |
| Toolchain pins match the `AGENTS.md` table | MEASURED | `libs.versions.toml:2-4`; `app/build.gradle.kts:34-48`; wrapper properties |
| `store/listing.json` is absent | MEASURED | `Glob store/**`; verify `pack.listing` |
| Listing short/full description, category and tags are TODOs | MEASURED | `store/listing.md:7,12,15,18` |
| Title is 21 characters and matches the naming record | MEASURED | `naming.json:4,140-143`; `check-naming.mjs` PASS |
| No privacy-policy URL exists anywhere in the slot | MEASURED | no `listing.json`; `rg https?:// res` → XML namespaces only |
| The About screen claims the policy is openable from Settings | MEASURED | `ui/about/AboutScreen.kt:62`; string at `values/strings.xml:706` |
| Nothing in Kotlin opens a privacy URL | MEASURED | `rg settings_privacy app/src/main/java` → no matches |
| `check-in-app-policy` cannot decide without a listing | MEASURED | `node scripts/check-in-app-policy.mjs --slot barstock` → UNVERIFIED, exit 2 |
| The Data safety form is unfilled | MEASURED | `store/data-safety.md:8-9,14-29` |
| Billing transports purchase history | ON RECORD | `capabilities/billing/capability.json:18-28` |
| ML Kit's bundled model does not need network | ON RECORD | `libs.versions.toml:30-31` comment; bundled artifact `com.google.mlkit:barcode-scanning` |
| Whether ML Kit emits diagnostics | UNVERIFIED | needs its own data-safety review of the SDK |
| All 13 promises are deferred | MEASURED | `differentiators.json` statuses; `check-differentiators.mjs` BLOCKED |
| No shipped connective handoff exists | MEASURED | `check-differentiators.mjs` → `BLOCKED no shipped claim names a connective depth family` |
| ru translation is real, with 812 shared keys | MEASURED | resource-file comparison; `locales_config.xml:6-7` |
| The launcher icon is the scaffold placeholder | MEASURED | verify `icons.launcher` FAIL, `ic_launcher_foreground.xml:10` |
| The studio cannot render this slot's mark | MEASURED | verify `icons.mark` FAIL (`mark-barstock` absent from `MARK_REGISTRY`) |
| `build.toolchain` fails on a comment | MEASURED | verify detail citing `app/build.gradle.kts:18`; lines 17-18 are a comment |
| `settings.theme` fails although a theme picker is wired | MEASURED (gate) / INFERRED (cause) | verify FAIL; `AppSettings.kt:56`; `SettingsScreen.kt:222-226`; `MainActivity.kt:42` |
| targetSdk 36 meets the Play floor | ON RECORD | `.cursor/rules/play-compliance.mdc` ("≥ 36 … from 2026-08-31"); `app/build.gradle.kts:46` |
| A release can be approved and signed today | UNVERIFIED | no `release-approval.json`, no key; would need the owner's decision |
