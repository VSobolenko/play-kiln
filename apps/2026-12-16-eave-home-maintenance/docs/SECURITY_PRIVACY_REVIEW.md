# Security & Privacy Review — Eave: Home Maintenance

**Slot:** `apps/2026-12-16-eave-home-maintenance` (`com.gexetr.eavehomemaintenance`)  
**Date:** 2026-12-25  
**Baseline:** git `4104500`, working tree clean when baseline evidence was captured; concurrent remediation edits appeared afterward and are outside the audited baseline. `CAMERA`/backup/privacy fixes are owner-approved targets recorded 2026-12-25 and were **not yet verified on disk** at this baseline.  
**Evidence labels:** `MEASURED` (command/file read), `ON RECORD` (owner decision/rule/spec), `INFERRED`, `UNVERIFIED`.

## 1. Scope and audited artifacts

MEASURED files: `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/res/xml/{backup_rules,data_extraction_rules,file_paths,network_security_config,locales_config}.xml`, `app/proguard-rules.pro`, `data/BillingRepository.kt`, `data/ReminderScheduler.kt`, `ui/review/InAppReview.kt`, `store/{listing.json,privacy.md,data-safety.md,review-notes.md,checklist.md}`, and the security report `.kiln/scratch/eave-audit/security-billing-release.md`.

Commands measured in audit session:

- `node scripts/check-client-secrets.mjs --slot eave-home-maintenance` → **PASS, 94 files scanned**.
- `node scripts/check-in-app-policy.mjs --slot eave-home-maintenance` → **PASS**.
- Public privacy policy `GET https://telegra.ph/Eave-Home-Maintenance--privacy-policy-12-16` → **HTTP 200**, body 14,017 bytes.
- `python scripts/store/validate.py --slot eave-home-maintenance --validate-only` → **137 blocking rows** (store assets absent in phase 1; not a release-ready pack).

Threat model (INFERRED from architecture and spec): a **local-only home ledger** storing homes, assets, service history, nameplate/receipt photos and settings in app-private storage, exported/imported/backed up only through user-initiated Android intents/SAF, plus a **local cached one-time entitlement** backed by Google Play Billing. No Dark Factory server, no account, no sync, no ads/analytics. Main risks: local data loss/corruption (M-01), over-broad permission/disclosure (M-02), entitlement tampering/backup transfer (M-03), malicious export/import content (M-32/M-36), accidental private file sharing through `FileProvider`, and inaccurate store privacy declarations.

## 2. Manifest, components and permissions

| Item | Current baseline state | Target / assessment | Status |
|---|---|---|---|
| App permissions | `POST_NOTIFICATIONS` (`AndroidManifest.xml:8`) and `CAMERA` (`AndroidManifest.xml:10`) | `CAMERA` to be **removed**; `POST_NOTIFICATIONS` remains for reminders. `CAMERA` may be supplied transitively by system? The app must not request it; verify merged manifest after fix. | **FAIL (OPEN)** |
| `uses-feature` camera | `android.hardware.camera`, `required="false"` (`AndroidManifest.xml:13-16`) | Keep optional feature declaration as needed for capture intent compatibility; no hard dependency. | PASS (source) |
| `MainActivity` | `exported="true"` with `MAIN`/`LAUNCHER` filter, `adjustResize` (`AndroidManifest.xml:34-44`) | Required launcher entry; no other extras/intents exported by app code. Validate intent handling after deep-link fix (M-25) so extras cannot cause unintended navigation/crash. | PASS (source; deep-link robustness OPEN) |
| Locale metadata service | `AppLocalesMetadataHolderService`, `enabled="false"`, `exported="false"` (`AndroidManifest.xml:49-55`) | Metadata-only holder, not runnable; safe. | PASS (source) |
| `FileProvider` | `${applicationId}.fileprovider`, `exported="false"`, `grantUriPermissions="true"`, scoped `cache-path exports/` and `files-path photos/` (`AndroidManifest.xml:58-68`; `file_paths.xml`) | Not exported; read grant per share intent (`FLAG_GRANT_READ_URI_PERMISSION` at `ExportScreen.kt:792`). Verify no path traversal/arbitrary files and test share intent on device. | PASS (source; device UNVERIFIED) |
| `PendingIntent` | Notification content intent uses `FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT`, explicit `MainActivity` target (`ReminderScheduler.kt:187-196`) | Immutable flags safe; explicit intent prevents hijack. Verify deep link extras validation. | PASS (source) |
| `network_security_config` | `cleartextTrafficPermitted="false"` with system trust anchors (`network_security_config.xml:4-8`) | HTTPS-only for app/Billing; no custom trust anchors/user CA. | PASS (source) |
| Backup flags | `allowBackup="true"`, `fullBackupContent="@xml/backup_rules"`, `dataExtractionRules="@xml/data_extraction_rules"` (`AndroidManifest.xml:25-29`) | Explicit cloud and device-transfer rules required; target excludes `billing_state` while keeping ledger/photos/settings. Currently includes all `sharedpref` (defect M-03). | **FAIL (OPEN)** |
| Backup rule exclusions | Legacy and API 31+ rules exclude `secrets.xml`, `auth_tokens.xml`, `secrets/`, `tokens/`, `secrets.db`, `tokens.db` (`backup_rules.xml:7-12`; `data_extraction_rules.xml:8-27`) | No `billing_state` exclusion; exclusions do not match real slot files (placeholder hygiene) and miss entitlement cache. | **FAIL (OPEN)** |
| Merged Billing permissions | Billing Library 9.1.0 merges `INTERNET` + `ACCESS_NETWORK_STATE` and billing service/permission components | Disclosed in `store/data-safety.md:60-70` and `store/privacy.md:40-42`; verify merged manifest on release artifact when built. No `QUERY_ALL_PACKAGES`, location, storage, microphone, contacts or AD ID detected in app manifest. | PASS (source disclosure; merged artifact UNVERIFIED) |
| Export/SAF | CSV/paste/JSON use `OpenDocument`/`CreateDocument`/`ClipboardManager`; no broad storage permission | Minimal permission model; user-chosen destinations. | PASS (source) |

### 2.1 Target vs baseline permission statement

- **Baseline (MEASURED):** manifest declares `CAMERA` + `POST_NOTIFICATIONS`; code requests `CAMERA` at runtime for capture; privacy/Data Safety/listing/review notes claim a runtime camera permission.
- **Owner target (ON RECORD, 2026-12-25):** remove `CAMERA`; system camera capture via `ActivityResultContracts.TakePicture` needs no `CAMERA` permission and no runtime prompt; `POST_NOTIFICATIONS` remains. After code lands, update `store/privacy.md`, `store/data-safety.md`, `store/listing.json`, `store/review-notes.md`, `store/checklist.md` and `store/listing.md` to remove the false claim and clearly describe system camera/gallery/SAF use. **Status: OPEN.**

## 3. Secrets, SDKs, network and code hygiene

| Check | Result | Label | Evidence |
|---|---|---|---|
| Client-secrets scan | **PASS** — 94 files, no key-shaped literals, no paid-provider SDK, no paid host call, no keyed `google-services.json` | MEASURED | `node scripts/check-client-secrets.mjs --slot eave-home-maintenance` |
| Banned provider SDKs | None observed in dependencies (`billing-ktx`, `review-ktx`, `work-runtime-ktx`, Compose/Navigation/DataStore/capability/core) | MEASURED | `app/build.gradle.kts:124-166`, `gradle/libs.versions.toml` |
| Ads/analytics/crash SDKs | No ad, analytics or crash-reporting SDK observed; no AD_ID permission | MEASURED | dependency list; manifest; `store/listing.json:93-98` |
| Network-capable paths | App code has no developer server calls; Play Billing uses network for purchase/restore; **Google Play In-App Review** (`InAppReview.kt:35-81`) is network-capable and not disclosed in privacy policy/review notes | MEASURED (code/policy read) | `InAppReview.kt:61-66`; `store/privacy.md:8-10,40-42`; `store/review-notes.md:68-70` |
| Logging/PII | No secret/PII logging observed in audit; release artifact not built/scanned | partial UNVERIFIED | `security-billing-release.md` §2.3; release build absent |
| Debug settings/WebView | No WebView or exported debug activity in app manifest; no `usesCleartextTraffic`; `debugImplementation` tooling only (`app/build.gradle.kts:156-157`) | MEASURED | manifest/build file |
| ProGuard/R8 | Release minify + shrink resources with `proguard-android-optimize.txt` + `app/proguard-rules.pro`; release build not compiled/scanned | MEASURED source / UNVERIFIED artifact | `app/build.gradle.kts:73-88`; `app/proguard-rules.pro` |

## 4. Privacy policy reachability and Data Safety draft

| Check | Result | Label | Evidence |
|---|---|---|---|
| Public policy URL | `https://telegra.ph/Eave-Home-Maintenance--privacy-policy-12-16`; HTTP 200, 14,017 bytes | MEASURED | `store/listing.json:18`; live GET |
| In-app policy link | PASS — declared HTTPS URL opened from app via `ACTION_VIEW`/resource; `check-in-app-policy.mjs` PASS | MEASURED | `node scripts/check-in-app-policy.mjs --slot eave-home-maintenance` |
| Data Safety draft exists | `store/data-safety.md` and `store/listing.json.dataSafety` present; declares Financial info → Purchase history from Google Play Billing 9.1.0, not shared, app functionality, encrypted in transit | MEASURED | `store/data-safety.md:6-90`; `store/listing.json:61-84` |
| Own data collected by app | Declared none; app has no server/account/analytics/ads; local ledger/photos stay in app-private storage except user-initiated export/share and Android OS backup | MEASURED source/docs | `store/privacy.md:8-26`; `store/data-safety.md:12-14,39-44` |
| Data Safety draft completeness | Not submitted; CAMERA permission claim and backup/privacy inconsistencies must be corrected; console form unavailable | BLOCKED / FAIL (OPEN) | `store/validate.py`; no Play Console access |

## 5. Privacy / Data Safety consistency matrix

| Topic | Policy claim | Code / manifest / backup fact | Verdict | Action (status) |
|---|---|---|---|---|
| Camera permission | `store/privacy.md:29-31` says `CAMERA` requested at runtime only to photograph; `store/data-safety.md:51-53`, `store/listing.json:85-88`, `store/review-notes.md:70-72` repeat; listing says photos from camera/gallery | `AndroidManifest.xml:10` declares `CAMERA`; code requests runtime permission; owner decision 2026-12-25 removes permission and uses system camera intent | **FAIL (contradiction with target; baseline code matches baseline claim but target must change)** | Remove permission/request (OPEN); update all docs to say system camera intent needs no runtime permission (OPEN until code lands). |
| Device-only storage vs Android backup | `store/listing.json` full description says ledger/photos stay in app's private storage "on this phone"; `store/privacy.md:22-26` says Android backup may copy app data to user's Google account; `store/data-safety.md:12-14` says stays on device; `store/review-notes.md:68-74` says local data only and manual JSON backup is the only way to carry ledger between devices | `allowBackup="true"`; `backup_rules.xml`/`data_extraction_rules.xml` include `sharedpref`, `file`, `database` for cloud backup and device transfer; photos in `filesDir/photos` and ledger in files/prefs are therefore OS-backup eligible | **FAIL (overstated "device only"/"only manual backup")** | Owner target: state truthfully that Android Auto Backup/device transfer may carry ledger/photos/settings under user/OS control, no Dark Factory server, Google handles backup; update privacy, Data Safety, listing and review notes (OPEN). |
| Billing entitlement in backup | Policy: entitlement tied to Google account/device; `store/privacy.md:62-63` says app keeps entitlement on device; no statement that entitlement cache is excluded from OS backup | `BillingRepository.kt:169` stores `billing_state` SharedPreferences; backup XML includes all `sharedpref` with no exclusion → cached entitlement could be restored | **FAIL (privacy/security)** | Exclude `sharedpref/billing_state.xml` from cloud backup **and** device transfer; document exclusion and that restore requires Play (OPEN). |
| In-App Review network | `store/privacy.md:9-10,40-42` says only network contact is purchase/restore; `store/review-notes.md:68-70` says only network user is Google Play Billing | `ui/review/InAppReview.kt:35-81` calls `ReviewManagerFactory`/`requestReviewFlow()`/`launchReviewFlow()`; Google Play review flow can contact Play services/network. Report Q-01 says currently dead/unwired; if ever triggered, disclosure is incomplete. | **FAIL / UNVERIFIED (gap)** | Either disclose Play services/In-App Review network path in privacy and review notes/Data Safety as applicable, or disable/remove review flow; wire only with timeout and truthful disclosure (OPEN). |
| Permissions list in Data Safety | `store/data-safety.md:46-58` lists `CAMERA` + `POST_NOTIFICATIONS`; `store/listing.json.permissions` lists same | After target fix only `POST_NOTIFICATIONS` (plus merged Billing permissions) will exist | **FAIL (OPEN)** | Update permissions sections after code lands; verify against merged manifest and `adb dumpsys package`. |
| Financial info / Billing | Data Safety declares Financial info → Purchase history via Google Play Billing 9.1.0, not shared, app functionality, encrypted in transit; no accounts/data deletion n/a | Build uses Billing KTX 9.1.0; no developer server; policy explains Google processes payments; `data-safety.md:60-80` lists Billing transitives and TLS | **PASS (draft consistency)** | Re-verify merged manifest/Data Safety at upload; console submission BLOCKED. |
| No analytics/ads | Policy says no analytics/advertising/tracking; listing says no ads | No ad/analytics SDK observed; `containsAds:false`; no AD_ID permission | **PASS (source)** | Keep as-is; re-run secret/dependency checks after fixes. |
| Privacy URL / in-app policy | Policy live at Telegra.ph URL; About opens it | HTTP 200; in-app check PASS | **PASS (reachability)** | Re-check content after edits and confirm live page still describes shipped app (owner reading per privacy rule). |
| Review notes free tier / camera claims | `review-notes.md:22-49` says free one asset, no photos, paid reminders/export; `review-notes.md:70-72` describes `CAMERA` runtime permission | Owner target is 4 assets, free photos, 1 entry, free JSON backup/restore and CSV import; no `CAMERA` | **FAIL (OPEN)** | Rewrite review notes (and listing/listing.md/economics copy) to match final build; reviewer test should exercise correct free tier (OPEN). |

## 6. OWASP MASVS applicability (industry standard; not a Play gate)

OWASP MASVS is an engineering/security standard, not a Google Play submission requirement. Applicability is assessed against the local-ledger threat model:

| MASVS area | Applicability | Baseline evidence | Verdict |
|---|---|---|---|
| Storage | High — local ledger, photos, settings, cached entitlement in app-private storage; no encryption at rest specified by product/spec. | App-private files/prefs; `allowBackup` rules; no external storage write; photos in `filesDir/photos`. No SQLCipher/encrypted store in baseline (not promised in brief). | Partial — private app sandbox is baseline protection; root/backup threat and backup entitlement inclusion need decision/review. |
| Crypto | Moderate — TLS to Play Billing; no custom crypto/keys in app. | `network_security_config` HTTPS-only; no app-managed secrets; signing key absent. | Partial — no client crypto secrets observed; release signing/keystore hygiene BLOCKED. |
| Authentication | Low/None — no account/login. | No auth code; entitlement via Play Billing. | Not applicable (no account); entitlement authentication handled by Play. |
| Network communication | Moderate — only Play Billing (and possibly In-App Review) network paths. | No developer endpoints; cleartext disabled; Billing SDK; review flow undisclosed. | Partial — Billing/config is sound; review disclosure gap open. |
| Platform interaction | High — manifest components, intents, `FileProvider`, `PendingIntent`, permissions, backup/SAF. | Exported launcher only; FileProvider non-exported with scoped paths/grants; immutable PendingIntent; `CAMERA` over-declaration open; deep-link extras need validation; `allowBackup` rules need fix. | Partial / FAIL (OPEN) — fix `CAMERA` and backup; validate deep links. |
| Code quality / resilience | High — local data integrity, imports/backups, concurrency. | Corrupt ledger silent reset (M-01), import/restore limits (M-32/M-36), concurrency (M-31/M-32). | FAIL (OPEN) |
| Privacy | High — user data, photos, store disclosures, policy. | No server/secrets/analytics; policy reachable; contradictions in §5. | Partial / FAIL (OPEN) |
| Anti-tampering / billing | Moderate — local entitlement is client-side; no server authority. | Billing state cached locally; no server verification; Play purchase/restore authoritative at Play, local cache is trust boundary. | Limited by design — documented in `KNOWN_LIMITATIONS.md`; no server required by one-time local unlock, but client-side bypass/backup risk accepted/documented. |
| Penetration test / MobSF / dynamic analysis | Not performed in this environment; no release artifact. | No device, no release build. | UNVERIFIED |

**OWASP verdict:** no critical secret/exported-provider finding in the source snapshot; however the `CAMERA` over-permission, truthful-disclosure contradictions and data-integrity P0 must be fixed before a security sign-off. No dynamic/static security tool beyond the repo secret gate was executed, so this is **not** a penetration-test certificate.

## 7. Client-side billing verification limits

- The app uses Google Play Billing 9.1.0 (`billing-ktx`) and caches the confirmed entitlement locally in SharedPreferences `billing_state` (`BillingRepository.kt:41,132-169`), so confirmed access survives offline and process restart (`INFERRED` from code/report).
- There is **no Dark Factory server** and no server-side `PurchaseAuthority`; entitlement is verified by Play Billing on purchase/restore and then trusted locally. A modified device/backup could tamper with local state; the mitigations are Play purchase validation at acquisition/restore, keeping the app data non-sensitive (records are local), excluding the cache from backup, and documenting the limit. This is acceptable for a local one-time unlock only if the limitation is recorded (`KNOWN_LIMITATIONS.md`), which it is; do not claim server-grade entitlement enforcement.
- Pending purchases, acknowledge retries, offline reconnect and restore require Play Billing state-machine tests and license testing — currently `FAIL / BLOCKED` (BIL-02, BIL-01/03/05, BIL-TEST). The local cache must never grant access before a confirmed purchase and never be the sole evidence after a restore request; the exact reconciliation policy must be verified on device.

## 8. Android Auto Backup / device-transfer decision (owner policy 2026-12-25)

| Data | Cloud backup (Android Auto Backup) | Device transfer | Rationale | Baseline implementation | Status |
|---|---|---|---|---|---|
| Ledger (homes/assets/entries/reminders JSON), settings | Allowed | Allowed | User's own records; OS backup is convenient and user-controlled; no Dark Factory server; Google handles backup. | Included (`file`/`sharedpref`/`database` include rules). | Baseline includes; target matches after docs updated (OPEN). |
| Photos (`filesDir/photos`) | Allowed (subject to OS limits/network) | Allowed | User's own photos; privacy text must disclose OS backup. | Included via `file` include. | Baseline includes; docs overstate device-only (OPEN). |
| Billing entitlement cache (`billing_state` SharedPreferences) | **Excluded** | **Excluded** | Avoid carrying entitlement across devices outside Play validation; restore must go through Play on that account/device. | **Included** because all `sharedpref` are included and no exclusion exists (`backup_rules.xml`, `data_extraction_rules.xml`). | **FAIL (OPEN)** |
| Secrets/auth placeholders | Excluded | Excluded | Existing hygiene exclusions (`secrets.xml`, `auth_tokens.xml`, etc.) remain; keep them. | Excluded (`backup_rules.xml:7-12`; `data_extraction_rules.xml:8-27`). | PASS |

Implementation target: add explicit `<exclude domain="sharedpref" path="billing_state.xml" />` (verify exact SharedPreferences file name: `PREFS_NAME = "billing_state"`, so Android stores `billing_state.xml`) under both `<cloud-backup>` and `<device-transfer>` in `data_extraction_rules.xml`, and under legacy `<full-backup-content>` in `backup_rules.xml`. Then update `store/privacy.md`, `store/listing.json`, `store/listing.md`, `store/data-safety.md` and `store/review-notes.md` to say truthfully: no Dark Factory server; Android/Google may back up or transfer ledger/photos/settings under user/OS control; entitlement cache is excluded and purchase restore goes through Google Play. **Status: OPEN until code/XML/docs verified on disk.**

## 9. Action items

| ID | Action | Priority | Status | Verification |
|---|---|---|---|---|
| SP-01 | Remove `CAMERA` from manifest and runtime request; switch capture to no-permission system camera intent; keep `POST_NOTIFICATIONS`. | P0 | OPEN | `rg android.permission.CAMERA app/src/main` empty; merged manifest/device `dumpsys`; device S03. |
| SP-02 | Update privacy policy, Data Safety, listing/listing.md, review-notes, checklist to remove `CAMERA` claim and match target free tier/camera/backup behavior; re-read live hosted policy. | P0 | OPEN | doc consistency matrix grep; `store/validate.py`; owner/live policy read. |
| SP-03 | Exclude `billing_state` from cloud backup and device transfer; keep ledger/photos/settings; add fixture test. | P1 | OPEN | XML read; `verify.mjs`/fixtures; privacy text. |
| SP-04 | Resolve In-App Review network disclosure gap (disclose or disable); add timeout if kept. | P1 | OPEN | privacy/review-notes text; source `InAppReview.kt`; unit/device offline S12. |
| SP-05 | Fix data-integrity P0 (corrupt ledger recovery) and import/restore validation/limits; restore preflight. | P0/P2 | OPEN | Unit regression tests; device S07/S08. |
| SP-06 | Validate notification deep-link extras and no crash/arbitrary navigation; keep PendingIntent immutable. | P2 | OPEN | Intent tests + device S06. |
| SP-07 | Verify merged manifest, Data Safety console form, and release artifact secrets after phase 2 when approval/signing exist. | P2 | BLOCKED | `prepare-release`/artifact scan; Play Console; no phase-2 work before owner approval. |
| SP-08 | Run `check-client-secrets`, `check-in-app-policy`, `verify.mjs --build`, and (optional) MobSF/pen-test on release build once available. | P2 | PASS baseline checks / UNVERIFIED dynamic scan | Commands named in §1; release scan blocked. |
