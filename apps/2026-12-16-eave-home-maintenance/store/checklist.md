# Google Play upload checklist — Eave: Home Maintenance

## Current status (2026-12-25)

- **Phase 1 — development only.** The app is built and verified as a debug build; no signed release
  APK/AAB, release manifest, store assets, screenshots or provenance record have been produced.
- **Release phase is BLOCKED** until the owner approves the release in their own words
  (`node scripts/approve-release.mjs --slot eave-home-maintenance --note "<owner words>"`) after the
  product review. The owner's publish yes (debug checkpoint 2) is a separate later decision.
- `store/assets/` is absent; every asset row in this checklist is pending phase 2. Device
  verification record (`device-verification.json`) is not recorded yet.
- Read-only validation on 2026-12-25 (`python scripts/store/validate.py --slot eave-home-maintenance`,
  reads only): all text/listing/release-notes rows PASS; exit 1 with 137 blocking rows, all for the
  absent store images (icon, feature graphic, screenshot inventory/aspect/window, pixels).
- The hosted privacy policy page was published from an earlier policy draft; because `store/privacy.md`
  changed on 2026-12-25 it must be republished with `node scripts/publish-privacy.mjs --slot eave-home-maintenance`
  and re-opened before release. Do not publish from this phase-1 checklist.

## Upload and verification

- [ ] Run `python scripts/store/validate.py --slot eave-home-maintenance` and resolve every FAIL.
- [ ] Inspect every captured screen for personal or test data.
- [ ] Compare listing claims and captions with the release build (`store/listing.json`, `store/listing.md`).
- [ ] Confirm `v.sobolenko.vs@gmail.com` is monitored; Play publishes it on the listing.
- [ ] Republish the privacy policy after the 2026-12-25 text change, in phase 2 after approval: `node scripts/publish-privacy.mjs --slot eave-home-maintenance`, then open the live page and confirm it still describes the shipped app.
- [ ] Confirm the same privacy policy URL is reachable from inside the app: `node scripts/check-in-app-policy.mjs --slot eave-home-maintenance`.
- [ ] Audit permissions and third-party SDK behaviour against `store/data-safety.md`.
- [ ] Run `node scripts/verify.mjs --slot eave-home-maintenance --build` after release preparation.
- [ ] Build and locally test the signed release AAB from `dist/`.
- [ ] Enrol in Play App Signing and keep upload credentials outside the repository.
- [ ] Upload phone, 7-inch tablet, and 10-inch tablet assets for every declared locale (`en-US`, `ru-RU`).
- [ ] Verify edge-to-edge, orientation, text scale (including Russian) and tablet layouts on representative devices.
- [ ] For a brand-new package, upload the first AAB and complete legal declarations manually in Play Console (Program Policies and US export laws are ticked once the owner's release approval is recorded).

## Store listing — `Магазин → Основная информация о магазине`

- [ ] **Title (en-US):** `Eave: Home Maintenance`; **Title (ru-RU):** `Eave: Журнал дома`.
- [ ] **Short description** from `store/listing.md` for both locales (≤80 characters).
- [ ] **Full description** from `store/listing.md` for both locales (≤4000 characters).
- [ ] **Category:** `HOUSE_AND_HOME` (House & Home).
- [ ] **Contact email:** `v.sobolenko.vs@gmail.com`.
- [ ] **Privacy policy URL:** live public HTTPS URL recorded in `listing.json` (currently the telegra.ph page); republished after the 2026-12-25 policy text change before release (never a reserved-host placeholder).
- [ ] **Graphics:** icon 512×512, feature graphic 1024×500, six phone shots, four 7-inch and four 10-inch tablet shots per locale.
- [ ] **Release name:** `0.1.0 (1)`; **release notes:** paste the fenced multi-language block from `store/release-notes.md` unchanged.
- [ ] **Reviewer access:** `store/review-notes.md` states no login/account and describes free tier plus the paid unlock; no demo credentials exist.

## App content declarations

- [ ] **App access:** `Нет` for sign-in (no account or login). Paid content is the one-time product below; use a Play promo code for the reviewer if paid gating is declared, as described in `store/review-notes.md`. No credentials are stored in this repository.
- [ ] **Ads:** **No** — the app contains no advertising SDK and shows no ads.
- [ ] **Content rating questionnaire:** `notes` branch ("All other app types"); no restricted content, no user-to-user content sharing, no location sharing, no gambling; answer **Yes** to "in-app digital purchases" because `eave_unlock` is sold.
- [ ] **Target audience:** adults only (18+); not enrolled in Families.
- [ ] **Data safety:** match `store/data-safety.md` and `store/listing.json.dataSafety` — Financial info → Purchase history (App functionality, not shared, not optional, not ephemeral) from the bundled Google Play Billing Library 9.1.0; all other categories **No**; encrypted in transit **Yes** (Play Billing over TLS); no accounts, so no account-deletion requirement. Declare `POST_NOTIFICATIONS` truthfully; `CAMERA` is **not** declared (system camera intent / Photo Picker). App data stays on-device; Android backup/device transfer may copy ledger, photos and settings to the user's own Google account/device, with `billing_state` excluded. Disclose Google Play In-App Review as the second bundled Google SDK.
- [ ] **Permissions declaration:** `POST_NOTIFICATIONS` only (local due-date and warranty reminders, Android 13+); the app does not declare or request `CAMERA`; no location, microphone, contacts, storage or advertising-ID permissions.
- [ ] **Privacy policy in both places:** public URL in the listing (republished after the 2026-12-25 policy change) and an in-app link reachable from About.

## Billing — create and activate what the app asks for

A purchase flow that references an unknown product fails in the reviewer's session, so every step
below has to be done, and confirmed with a real test purchase, before review submits.

- [ ] Create the one-time product `eave_unlock` in Play Console → Monetize with Play → Products → In-app products, priced at **$6.99** (local prices/taxes handled by Play).
- [ ] Activate the product's purchase option. An option left in Draft *isn't returned by the Play Billing Library*, so the app behaves as if the product does not exist.
- [ ] Confirm the product is a non-consumable one-time unlock — no subscription, no trial, no ads.
- [ ] Add the account that will test purchases to Play Console → Settings → License testing. An account added only as an internal tester on a track is **not** a license tester, and a purchase made by it is charged **real money**.
- [ ] Verify the free tier (up to 4 assets, nameplate/receipt photos, 1 service entry; free manual backup/restore and CSV/text import; reminders restored or imported are not scheduled until unlocked; no ads or trial clock; data never hidden/deleted if entitlement is lost) and every paid feature (unlimited assets/entries, recurring reminders with local notifications, PDF/CSV export) against the shipped build.
- [ ] Use `node scripts/play-upload.mjs --slot eave-home-maintenance --track internal --dry-run` before any live upload.
- [ ] Obtain explicit human approval before committing a Play edit or uploading.
