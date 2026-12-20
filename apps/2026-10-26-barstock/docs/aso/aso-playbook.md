# ASO playbook — BarStock: Cut Planner

**Slot:** `apps/2026-10-26-barstock` · **applicationId:** `com.gexetr.barstock`
**Written:** 2026-12-11 · **Purpose:** one working document for writing and auditing this slot's Google Play
listing (title, short and full description, localisation, graphics) and for the moderation issues a
first upload of this app can meet.

Every rule below carries a source. The sources are, in order of preference:

- an official Play URL quoted in `docs/research/2026-10-01-play-title-policy-and-aso.md` (cited there as
  **MEASURED** against the live page, and labelled as such in that document),
- a path:line in this repository (`AGENTS.md`, `.cursor/rules/*.mdc`, `docs/*.md`).

Where a rule cannot be sourced, it is marked **UNVERIFIED** with the URL or command that would decide it.
Labels used throughout: **MEASURED** (read on the cited source), **ON RECORD** (a named secondary source
asserts it), **INFERRED** (reasoning from labelled facts), **UNVERIFIED** (not checked).

---

## 1. Title rules

### 1.1 The hard limit

| Rule | Source |
|---|---|
| Title ≤ **30 characters including spaces** | MEASURED, Play Console Help *Create and set up your app*: *"30 character limit"*; Metadata policy: *"Your app title must be 30 characters or less."* — <https://support.google.com/googleplay/android-developer/answer/9859152>, <https://support.google.com/googleplay/android-developer/answer/9898842> (quoted at `docs/research/2026-10-01-play-title-policy-and-aso.md:13-17`) |
| **Full-width characters count the same as half-width** | MEASURED, same page: *"Character limits apply to both full-width and half-width characters — the numbers listed above are the maximum limits regardless of what type of characters you are using."* (`docs/research/2026-10-01-play-title-policy-and-aso.md:13`) |
| The limit applies to **each localised title**, not only the default | MEASURED, best-practices page: *"Remember that the Metadata policy and our other policies apply to all translations of your Google Play store listing."* (`docs/research/2026-10-01-play-title-policy-and-aso.md:130`) |
| The factory's own gate checks the title in every declared locale against 30 chars with ≥ 5 chars of slack | ON RECORD, `docs/app-naming.md:90-93` (§ "The bar"), and `docs/app-naming.md:399` (the `chosen.titles` field rule) |

### 1.2 The prohibitions, each with its policy text

| Prohibited | Policy text | Source |
|---|---|---|
| Emoji, emoticons, repeated special characters | *"Don't use emojis, emoticons, or repeated special characters in these metadata elements."* | MEASURED, Metadata policy, `docs/research/2026-10-01-play-title-policy-and-aso.md:20-27` |
| ALL CAPS (unless the brand itself is capitalised) | *"Avoid ALL CAPS unless it is part of your brand name."* / *"Don't use CAPS unless your brand is capitalized."* | MEASURED, Metadata policy and best-practices page, same range |
| Ranking, price or promotional text | *"Don't use text or image in the app title, icon, or developer name that indicate store performance or ranking, price or promotional information, or that suggests relations to existing Google Play programs."* Disallowed examples: *"'App of the year,' '#1,' 'Best of Play 20XX,' 'Popular,' award icons … '10% off,' '$50 cash back,' 'free for a limited time only'"* | MEASURED, Metadata policy and best-practices page; the App Promotion policy repeats it (`docs/research/2026-10-01-play-title-policy-and-aso.md:20-34`) |
| Another app's or entity's name | *"Don't use another app or entity's title or name in a manner that may mislead users."* / *"Don't falsely claim to be the 'official' app of an established entity."* | MEASURED, **Impersonation** policy, not Metadata (`docs/research/2026-10-01-play-title-policy-and-aso.md:36`) |
| Repetitive or unrelated keywords | *"Avoid using repetitive or unrelated keywords or references."* and *"Don't use special characters or all caps to manipulate search ranking."* | MEASURED, Metadata policy, `docs/research/2026-10-01-play-title-policy-and-aso.md:28-30` |
| 'Free' / 'No Ads' style deal words | *"Words like 'Free' and 'No Ads' promote deals and don't belong in app titles or developer names."* | MEASURED, best-practices page (`docs/research/2026-10-01-play-title-policy-and-aso.md:29`) |

Google's own counter-example of a bad title is *"Crane: travel PLANNER!! 🌞"* (`docs/research/2026-10-01-play-title-policy-and-aso.md:30`).

### 1.3 The recommended shape

`<Carrier>: <Job noun>` is the factory's default for a small utility: a short ownable carrier, a separator,
and the two-to-three-word phrase a user actually types (`docs/app-naming.md:88-90`, `:266-288`). The
carrier goes first because long titles are truncated in search cards and the launcher:
**MEASURED** *"Keep your title focused. Long titles may be shortened on some devices that your users are
browsing on."* (<https://support.google.com/googleplay/android-developer/answer/4448378>, quoted at
`docs/research/2026-10-01-play-title-policy-and-aso.md:113-118`); **ON RECORD** Appmetra: *"write for the
front of the string, not the end."*

The title is not the place for keywords that do not come from real user phrasing: **MEASURED**, *Add
preview assets*: *"Unnecessary keywords in an attempt to improve search results; it will not impact
ranking and provides a bad user experience."*
(<https://support.google.com/googleplay/android-developer/answer/9866151>, `docs/research/2026-10-01-play-title-policy-and-aso.md:80`).

### 1.4 One localised name per language

**MEASURED**, Play Console field note: *"You can add one localized name per language."*
(<https://support.google.com/googleplay/android-developer/answer/9859152>, `docs/research/2026-10-01-play-title-policy-and-aso.md:15`).
The title may be a different string per locale, hand-authored, not a machine translation
(`docs/research/2026-10-01-play-title-policy-and-aso.md:126-133`). For a locale that is not translated,
Play may show a labelled machine translation with an option to view the default language
(same range, citing <https://support.google.com/googleplay/android-developer/answer/9844778?hl=en>).

`naming.json` records this slot's chosen titles: `en-US` **BarStock: Cut Planner** (21 characters) and
`ru-RU` **BarStock: Раскрой и склад** (25 characters) (`apps/2026-10-26-barstock/naming.json:140-143`,
measured again in this session with a character count, §8 below).

---

## 2. Short description (≤ 80 characters)

| Rule | Source |
|---|---|
| Limit is **80 characters** | MEASURED, Console help; `AGENTS.md:356` store-pack contract; `docs/research/2026-10-01-play-title-policy-and-aso.md:73` |
| It is *"the first text users see when looking at your app's detail page"* | MEASURED, Console help (`docs/research/2026-10-01-play-title-policy-and-aso.md:73`) |
| It appears in search results, so it is indexed | MEASURED that it appears in search results; ON RECORD that it is indexed (`docs/research/2026-10-01-play-title-policy-and-aso.md:73`, §5) |
| Its job here: carry the half of the job the title leaves out | INFERRED from this slot's own naming rationale: *"leaves the stock-ledger half to the 80-character short description"* (`apps/2026-10-26-barstock/naming.json:135`) |

What belongs there, for this slot:

- the one sentence a fabricator would recognise: what the app does for the cuts, the stock, and the
  remnants;
- the words a user actually types that are not already in the title (`bar stock inventory`, `offcut`,
  `cut list`) without stuffing: three keywords jammed together is a suspension risk
  (`docs/research/2026-10-01-play-title-policy-and-aso.md:28-30`);
- truthful differentiators only: offline, no account, one-time unlock are all true of the shipped app
  (`apps/2026-10-26-barstock/app/src/main/res/values/strings.xml:79` *"Everything stays on this phone.
  No account, no ads."*; `:549` *"One purchase, kept on your Play account. No subscription."*);
- **not** a price, a rank, an emoji, or a claim the build cannot prove.

---

## 3. Full description (≤ 4000 characters)

### 3.1 Limits and structure

| Rule | Source |
|---|---|
| Limit is **4000 characters** | MEASURED, Console help; `AGENTS.md:356`; `docs/research/2026-10-01-play-title-policy-and-aso.md:74` |
| Whether Play indexes it for search is **ON RECORD, not stated by Google** | `docs/research/2026-10-01-play-title-policy-and-aso.md:74` — secondary sources agree it is indexed (unlike iOS) |

Recommended structure (INFERRED; it is the shape `docs/app-naming.md` and `store-copy.mdc` imply, not a
Google rule):

1. **Hook** (one or two lines): the job in the user's words, e.g. plan the cuts from the bars you
   actually own, then cut them at the saw.
2. **Benefits** (3–5 bullets): what changes for the user, one benefit per line.
3. **Feature list**: the shipped capabilities, grouped (jobs and parts · stock and offcuts · cut ticket ·
   reports and backup).
4. **How it works** (short numbered flow): create a job → enter parts → plan against stock → cut the
   ticket → reconcile → reuse the offcut.
5. **What is offline / private**: local storage, no account, no ads; billing needs Play at purchase time
   (`apps/2026-10-26-barstock/docs/2026-10-23-barstock-cut-planner.md:735`; `strings.xml:79`).
6. **Who it is for**: the small fabrication shop owner or saw operator (brief §0.3,
   `docs/2026-10-23-barstock-cut-planner.md:42-44`).

### 3.2 Banned phrasing

- **Keyword stuffing.** *"Don't use repetitive keywords or deceptive claims like 'best game ever.'"*
  (MEASURED, Metadata policy, `docs/research/2026-10-01-play-title-policy-and-aso.md:28-30`). The Console
  itself warns that *"Repetitive or irrelevant use of keywords in the app name, description, or
  promotional description can create an unpleasant user experience and result in an app being suspended
  on Google Play."* (`docs/research/2026-10-01-play-title-policy-and-aso.md:56-58`).
- **Misleading claims.** The Metadata policy's *"misleading, improperly formatted, non-descriptive,
  irrelevant, excessive, or inappropriate metadata"* sentence covers the description too
  (`docs/research/2026-10-01-play-title-policy-and-aso.md:20-23`). This slot's brief bans the specific
  claims it cannot prove: *"Do not claim 'optimal', 'zero waste', 'never lose stock',
  'industry-certified', or a guaranteed financial saving unless the product can prove the exact claim
  under stated conditions."* (`docs/2026-10-23-barstock-cut-planner.md:52-54`).
- **Ranking / price / promo text.** The App Promotion policy and the best-practices page list it for the
  title; the same discipline applies to the description (#1, Best of Play, discount lines)
  (`docs/research/2026-10-01-play-title-policy-and-aso.md:32-34`).

### 3.3 Release-notes tone rule

`release-notes.md` (and the listing copy) ships **finished-product tone**. Banned: "First release",
"initial release", "первый выпуск", "первый релиз", "coming soon", "still in development", "under
development", "WIP", "we will add", "скоро добав", "в разработке" (`.cursor/rules/store-copy.mdc:14-17`,
`AGENTS.md:362-363`). Release notes carry a fenced block in Play's own multi-language format, one
`<locale>` tag per language, each language capped at 500 characters and measured at pack validation
(`AGENTS.md:363`). Invite feedback (wishes and issues) in the release notes, in the pack's own languages
(`.cursor/rules/store-copy.mdc:19-22`).

---

## 4. Localization

| Rule | Source |
|---|---|
| Minimum: `en` (default) and `ru`; `en-US` is the default store locale and `ru-RU` the supported additional one | `AGENTS.md:382-383`; `docs/app-naming.md:92-93`; `.cursor/rules/localization.mdc` ("en and ru are the minimum this factory ships") |
| The title, short and full description are **per-language fields**, hand-authored | MEASURED, <https://support.google.com/googleplay/android-developer/answer/9844778?hl=en>, `docs/research/2026-10-01-play-title-policy-and-aso.md:126-133` |
| **Measure the title per locale.** The 30-character cap applies to every translation, and full-width characters count the same | `docs/app-naming.md:90-93`; `docs/research/2026-10-01-play-title-policy-and-aso.md:15,130` |
| Declare a locale only when a `values-<locale>/` tree backs it | `.cursor/rules/localization.mdc:66-69`; this slot declares `en` and `ru` in `app/src/main/res/xml/locales_config.xml` and ships `res/values-ru/strings.xml` |
| The repository is the source of truth for a translation | `.cursor/rules/localization.mdc:47-52` |
| **Play Console automatic string translation MUST stay OFF for every language the slot already translates** | `.cursor/rules/localization.mdc:50-54` and `:85`; `AGENTS.md:386-393`; `docs/play-console-checklist.md:365-377`. Enabling it *overrides* existing translations: *"Any existing translations for these languages will be overridden"* (<https://support.google.com/googleplay/android-developer/answer/9844778?hl=en>) and switching the feature back off discards them |

Bootstrap exception: using the feature for a language the slot does **not** translate is coherent only if
the output is reviewed and frozen into `values-<locale>/` afterwards (`AGENTS.md:390-393`,
`docs/play-console-checklist.md:372-375`). A single-language listing over a multi-language app is
legitimate and needs no fix (`AGENTS.md:393-394`).

**Per-language checklist for this slot:** title (`en-US`, `ru-RU`), short description (both),
full description (both), graphics text if any is baked into screenshots (both locale sets). The ru title
is authored, not machine-translated (`apps/2026-10-26-barstock/naming.json:137`); a native-speaker review
of its search quality is recorded as an open unknown (`naming.json:161`).

---

## 5. Graphics requirements

### 5.1 The requirements

| Asset | Requirement | Source |
|---|---|---|
| App icon | 512×512, **32-bit PNG with alpha**, sRGB, ≤ 1024 KB, **no drawn rounded mask or shadow** | `AGENTS.md:357` store-pack contract |
| Feature graphic | **exactly 1024×500**, JPEG or **24-bit PNG without alpha**, ≤ 15 MB | `AGENTS.md:358` |
| Phone screenshots | **exactly 6** at **1080×1920** (9:16); field accepts 2–8, 16:9 or 9:16, each side 320–3840, ≤ 8 MB each | `AGENTS.md:359`; measured live in the RU console 2026-09-29 (`AGENTS.md:364-370`) |
| 7-inch tablet set | **exactly 4** at 1080×1920; field accepts 2–8, each side **320–3840**, ≤ 8 MB each | `AGENTS.md:360` |
| 10-inch tablet set | **exactly 4** at **1440×2560**; field accepts 2–8, each side **1080–7680**, ≤ 8 MB each | `AGENTS.md:361` |
| All screenshot sets are 9:16 | MEASURED console prose in every screenshot field: *"Соотношение сторон изображения должно составлять 16:9 или 9:16"* | `AGENTS.md:364-368` |
| Every committed asset must match `store/provenance.json` | the record is written by `media-capture.mjs` and checked by `scripts/store/validate.py` | `AGENTS.md:760-766` |
| Desktop and Android XR screenshot fields are deliberately left empty | owner's instruction 2026-09-29 | `AGENTS.md:370-374`; `docs/play-console-checklist.md:380-391` |

The slot's own `store/graphics.md` is a TODO stub (at least 2 phone screenshots) and is **superseded** by
the contract above; the generated pack is what ships.

### 5.2 Copy guidance for this slot

- **The first screenshot carries the value proposition.** The first phone shot should read as the
  plan screen or the home screen with its plainest promise; the title's job noun is already in the
  title, so the shot adds the stock-ledger half.
- **Captions are short and true of the shipped build.** The slot's declared headlines are
  `Every bar balances`, `Type a length, any way`, `Plan from the stock you own`, `Cut at the saw, not the
  desk`, `Offcuts stay on the ledger`, `One price, no subscription`
  (`apps/2026-10-26-barstock/store/studio.json:22-29`), and `studio.json`'s own claim bound says every
  headline must be true of the shipped build (`studio.json:7`). A caption is not marketing licence: a
  claim the APK cannot show is a misleading-metadata risk (Metadata policy,
  `docs/research/2026-10-01-play-title-policy-and-aso.md:20-27`).
- **No device frames that misrepresent the app.** A frame around a real screen is decoration; a frame
  around a mocked-up screen that the app does not render is a false claim (INFERRED from the same
  metadata rule; the factory's own position is that synthetic captures must be labelled as synthetic,
  `AGENTS.md:382-384`).
- Text in screenshots must survive `ru-RU` lengths; the layout rule is `.cursor/rules/ui-ux-baseline.mdc`
  and the localisation half is `.cursor/rules/localization.mdc`.
- The mark and palette are the slot's own, declared in `store/studio.json` and rendered by
  `scripts/store-studio.py` (`.cursor/rules/visual-identity.mdc`); no stock glyph as the mark.

---

## 6. Typical Google Play moderation issues

Each row: what it is, how it can bite this slot, and the label for the source.

| Issue | What Play looks at | This slot | Label / source |
|---|---|---|---|
| **Outdated libraries / SDK** | Play flags outdated SDKs in the uploaded bundle | Billing is on the classpath (`app/build.gradle.kts:204-205`); `deps.artifact` decodes the release AAB's `dependencies.pb` and fails a coordinate below its floor; `build.fragmentConstraint` requires a Fragment constraint when Billing is present | ON RECORD, `.cursor/rules/dependency-freshness.mdc:6-12,54-62,89-97`. The exact library versions this slot resolves are UNVERIFIED here: `./gradlew :app:dependencyInsight --dependency androidx.fragment:fragment --configuration releaseRuntimeClasspath` would decide it |
| **Signing key problems** | upload certificate must match what Console expects; Play App Signing re-signs | `prepare-release.mjs` verifies the release APK's cert against the configured upload cert and records the SHA-256 in `dist/release-manifest.json`; the upload key lives outside the repo at `~/.playkiln/keystores/com.gexetr.barstock.jks`. No key exists for this slot until the owner authorises `--generate` | ON RECORD, `docs/signing.md:12-17,70-107,160-166`; `.cursor/rules/signing-keys.mdc`. That a **lost upload key is resettable while a lost app-signing key is not** is NEEDS-VERIFICATION (`docs/signing.md:117-121`) |
| **Data safety mismatch** | the form must match the SDKs, storage, permissions and billing behaviour, and the privacy policy | The form is mandatory even when nothing is collected; on-device storage is not "collection", but a bundled SDK that transmits is. Play Billing's `datatransport` forced a Financial-info row into another slot | ON RECORD, `docs/research/2026-09-22-android-play-requirements.md:259-281`; `AGENTS.md:413-415`; `apps/2026-10-26-barstock/store/data-safety.md` is still a draft. The exact rows this slot's bundle needs are UNVERIFIED until the merged manifest and SDK list are read |
| **Permissions that buy nothing** | a runtime permission with no job behind it is a trust and compliance defect | The brief adds the camera only for QR scanning, requested on demand (`docs/2026-10-23-barstock-cut-planner.md:729-734`); the manifest's declared permissions must be read from the built app | ON RECORD, `AGENTS.md:423-424`; `.cursor/rules/ideation-gate.mdc` ("A runtime permission that buys nothing remains a defect"). Exact manifest permissions: UNVERIFIED in this document |
| **Privacy policy missing (listing or in-app)** | it is required in **both** places | The store URL is published by the factory (`node scripts/publish-privacy.mjs --slot barstock`), and the app must open it: `scripts/check-in-app-policy.mjs` is the gate. `store/privacy.md` here is still a TODO draft | ON RECORD, `AGENTS.md:415-422`; `.cursor/rules/privacy-policy.mdc`; `docs/research/2026-09-22-android-play-requirements.md:284-296`. Whether this slot's in-app link exists: UNVERIFIED here, decided by `node scripts/check-in-app-policy.mjs --slot barstock` |
| **Ads declaration** | must match the built app | The brief says no ads (`docs/2026-10-23-barstock-cut-planner.md:65`); answer `Нет` and keep it true. `verify.mjs` compares the declaration with the enabled capabilities | ON RECORD, `docs/play-console-checklist.md:171-177` |
| **Target audience / content rating** | the five-step wizard and the IARC questionnaire; a substituted branch ticks age groups the app does not target | The app is a professional workshop tool, but the questionnaire is a real form; answer from this slot's own listing, not another slot's | ON RECORD, `docs/play-console-checklist.md:211-243` |
| **AI-content declarations** | if the app generates AI content, Play requires an in-app report/flag and that it is not a thin wrapper | This brief's v1 explicitly excludes AI features (`docs/2026-10-23-barstock-cut-planner.md:164-166`), so the declaration should say no AI generation | ON RECORD, `docs/research/2026-09-20-android-play-ai-agents.md:22`; <https://support.google.com/googleplay/android-developer/answer/14094294> |
| **Repetitive content / spam** | *"We don't allow apps that merely provide the same experience as other apps already on Google Play."* and *"Creating multiple apps with highly similar functionality, content, and user experience."* | The slot's wedge is the plan → physical stock → cut execution → remnant loop (`economics.json:8` `distinctnessSentence`), and the catalogue must not grow a second app one sentence can describe | MEASURED policy text, `docs/research/2026-10-01-play-title-policy-and-aso.md:38`; <https://support.google.com/googleplay/android-developer/answer/9899034>; factory reading `.cursor/rules/ideation-gate.mdc` |
| **Impersonation** | another app or entity's title/name, or claiming to be the "official" app | Do not use StockCut or CutLedger as the public name: a live web product and an iOS app use them (`naming.json:115-127`; `docs/2026-10-23-barstock-cut-planner.md:32-41`) | MEASURED policy text, `docs/research/2026-10-01-play-title-policy-and-aso.md:36` |
| **Misleading metadata** | title, description, icon, screenshots must describe the app | Listing copy must match the shipped APK; no "optimal"/"zero waste"/savings claims (`docs/2026-10-23-barstock-cut-planner.md:52-54`) | MEASURED policy text, `docs/research/2026-10-01-play-title-policy-and-aso.md:20-23` |

**Enforcement is not a warning.** The escalation ladder is Rejection → Removal → Suspension → Account
Termination (all apps in the catalogue removed), and *"Google is not required to send you a warning prior
to suspending or terminating your account."* (MEASURED, Enforcement Process and account-help pages,
`docs/research/2026-10-01-play-title-policy-and-aso.md:44-58`).

**Target API level.** The brief's snapshot says new apps and updates must target API 36 from
2026-08-31 (`docs/2026-10-23-barstock-cut-planner.md:779`, citing
<https://support.google.com/googleplay/android-developer/answer/11926878>). This slot's build declares
`compileSdk = 37`, `targetSdk = 36` (`app/build.gradle.kts:34,46`). Whether the console's live requirement
has moved past 36 since is UNVERIFIED: check the Play Console before submission.

---

## 7. Checklists

### 7.1 Pre-upload (before the AAB goes to Console)

Listing copy
- [ ] Title `en-US` and `ru-RU` measured ≤ 30 chars (with ≥ 5 slack) — see §8 drafts.
- [ ] Short description ≤ 80 chars in both locales.
- [ ] Full description ≤ 4000 chars in both locales; no banned tone words; no unproven claim.
- [ ] Contact email is `v.sobolenko.vs@gmail.com` (`AGENTS.md:401-405`).
- [ ] Privacy policy URL is a real HTTPS URL from `node scripts/publish-privacy.mjs --slot barstock`,
      and the app opens it (`node scripts/check-in-app-policy.mjs --slot barstock`).
- [ ] Category and tags chosen (the slot's `store/listing.md` still says TODO).

Graphics
- [ ] Icon 512×512 32-bit PNG with alpha, sRGB, ≤ 1024 KB, no mask or shadow.
- [ ] Feature graphic exactly 1024×500, JPEG or 24-bit PNG without alpha, ≤ 15 MB.
- [ ] Phone: exactly 6 at 1080×1920 · 7-inch: exactly 4 at 1080×1920 · 10-inch: exactly 4 at 1440×2560,
      each ≤ 8 MB, both locale sets.
- [ ] `store/provenance.json` validates (`python scripts/store/validate.py --slot barstock`).

Build and declarations
- [ ] `node scripts/verify.mjs --slot barstock --build` green.
- [ ] Data safety answers match the merged manifest, SDKs and the privacy policy.
- [ ] Ads = no; content rating questionnaire answered; target audience answered.
- [ ] App access: this app sells an unlock, so the `Да` branch applies on the `Платежи…` line
      (`docs/play-console-checklist.md:178-209`); reviewer access instructions in `store/review-notes.md`.
- [ ] In-app product `pro_lifetime` created and **active** (`EntitlementRepository.kt:86`;
      `docs/play-publishing-playbook.md:538-545`).
- [ ] Upload key exists or is authorised (`node scripts/sign-release.mjs --slot barstock`).
- [ ] Release approval recorded in the owner's words
      (`node scripts/approve-release.mjs --slot barstock --note "<owner words>"`) before any release
      script runs (`.cursor/rules/release-gate.mdc`).
- [ ] Two first-publication declarations ticked by the agent once the approval is recorded
      (`docs/play-console-checklist.md:29-45`).
- [ ] Staged release bundle has no below-floor dependency (`deps.artifact` row in `verify.mjs`).

### 7.2 Post-upload (submission and after)

Console
- [ ] Release form: name `<versionName> (<versionCode>)`, release notes pasted as the whole `<locale>`
      block (console should answer `Примечания к выпуску предоставлены на 2 языке`), countries chosen
      (`docs/play-console-checklist.md:245-268`).
- [ ] **Do not enable automatic string translation** for `ru-RU` (`docs/play-console-checklist.md:365-377`).
- [ ] Save → `Перейти к обзору` → `Отправить N изменений на проверку` → confirm dialog → terminal state
      `Изменения на проверке` (`docs/play-console-checklist.md:90-141`).
- [ ] Internal test first (`docs/play-publishing-playbook.md:489-528`): upload is not a release; the
      opt-in link exists only after `Start rollout`, and the first internal rollout can itself be
      reviewed for up to seven days.

Rollout
- [ ] After approval, roll out the production release; a staged rollout is the playbook's choice
      (`docs/play-publishing-playbook.md:589-600`), but its exact console controls and percentages are
      **NEEDS-VERIFICATION** in this repo.
- [ ] Watch Android Vitals ceilings: crash < 1.09%, ANR < 0.47% overall
      (`docs/play-publishing-playbook.md:612-625`); `play-upload.mjs --halt` exists to stop a rollout
      (`docs/research/2026-09-29-app-factory-prior-art.md:71`).

Reading the outcome (90 days)
- [ ] `apps/2026-10-26-barstock/store/outcomes.json` gets dated readings from Play Console.
- [ ] `node scripts/check-outcomes.mjs --slot barstock` verdicts them against this slot's own kill
      criteria: window **90 days**, **500** installs, **500 USD** revenue
      (`apps/2026-10-26-barstock/economics.json:11-15`).
- [ ] `NO-DATA` and `TOO-EARLY` are honest states; `MISSED` is a decision:
      `node scripts/kiln-status.mjs --kill barstock --reason "<why>"` (`AGENTS.md:52`, `AGENTS.md:176-179`).

---

## 8. What to write for BarStock

**Everything in this section is a DRAFT. It must be checked against the shipped build before it is
pasted into Console** (brief §13.1, `docs/2026-10-23-barstock-cut-planner.md:1019-1029`). The brief is
the product source of truth; a draft that describes a feature the build does not have is a defect, not
copy.

Character counts below were measured in this session by counting the strings.

### 8.1 Title

| Locale | Candidate (from `naming.json`) | Length | Verdict |
|---|---|---:|---|
| en-US | `BarStock: Cut Planner` | 21 | DRAFT — recorded title (`naming.json:141`), 9 chars of slack |
| ru-RU | `BarStock: Раскрой и склад` | 25 | DRAFT — recorded title (`naming.json:142`), 5 chars of slack; native-speaker search review open (`naming.json:161`) |

Rules checked: no emoji, no repeated specials, no ALL CAPS beyond the brand's own capital `B`/`S`, no
ranking/price text, no other entity's name (StockCut and CutLedger rejected, `naming.json:119-127`).

### 8.2 Short description (≤ 80)

| Locale | Draft | Length |
|---|---|---:|
| en-US | `Plan from bars you own, cut at the saw, keep offcuts on the ledger.` | 67 |
| en-US alt | `Offline cut planner and stock ledger for small fabrication shops.` | 65 |
| ru-RU | `Офлайн-раскрой и склад для мастерских. Одна покупка, без подписки.` | 66 |
| ru-RU alt | `Планируйте раскрой по своим пруткам, пилите по билету, храните обрезки.` | 71 |

Each claims only what the brief and the slot's own strings state: planning against owned stock
(`strings.xml` home/plan copy), the cut ticket, the remnant ledger, offline use, one purchase
(`strings.xml:549`). The ru drafts need a native review before use.

### 8.3 Full description (≤ 4000) — en-US skeleton, DRAFT

```text
Plan the cuts, cut the parts, keep the stock honest.

BarStock is an offline cut planner and stock ledger for small shops that cut tube, pipe, bar, angle,
channel, conduit or lumber. You enter the parts a job needs, and it plans them against the bars and
offcuts you actually have on the rack, then hands you a numbered cut ticket at the saw.

WHAT YOU GET
• A plan for every bar, with kerf, end trim and the remainder shown for each one
• A clear list of the parts it could not place, and why
• A cut ticket you follow step by step, then reconcile: what was cut, what is left, what became scrap
• Offcuts that stay on the ledger, so a remnant from one job can be found and used by the next
• PDF reports and CSV exports, and a full backup file you own

HOW IT WORKS
1. Create a job and enter the parts, by hand or from a pasted list.
2. Pick the material and the stock you have. Kerf and end trim are visible before you plan.
3. Read the plan bar by bar, then cut it at the saw.
4. Confirm the result. Stock moves through a recorded ledger, not a silent edit.
5. Keep the reusable remnants, and use them next time.

YOUR DATA STAYS ON YOUR PHONE
No account, no ads, no cloud. Jobs, stock and history live in local storage, and the backup file is
yours to move. Buying Pro is the one thing that talks to Google Play.

FOR SHOP OWNERS AND SAW OPERATORS
Built for the person who plans at the desk and cuts at the saw: one device, no team setup, no
subscription.

Planning record. Verify physical stock, dimensions, kerf and machine setup before cutting.
```

Claims to check before shipping: *"pasted list"* and CSV import are P1 features in the brief
(`docs/2026-10-23-barstock-cut-planner.md:322-324`); the cut ticket, reconciliation, QR remnants and
backup are Pro features (`strings.xml:551-556`), so the description must say which are free and which
are Pro, or it promises a workflow a free user does not get. The final marketing line
*"Planning record only…"* matches the brief's required non-certification note
(`docs/2026-10-23-barstock-cut-planner.md:650`).

### 8.4 Full description — ru-RU skeleton, DRAFT (needs native review)

```text
Раскрой, порезка и честный учёт остатков.

BarStock — офлайн-планировщик раскроя и склад для небольших мастерских, где режут трубу, профиль,
пруток, уголок, швеллер, кабель-канал или пиломатериал. Вы вводите детали задания, а приложение
планирует их по пруткам и обрезкам, которые реально лежат на стеллаже, и выдаёт нумерованный
билет на порезку.

ЧТО ВНУТРИ
• План по каждому прутку: пропил, торцовка и остаток видны для каждого
• Список деталей, которые не удалось разместить, и причина
• Билет на порезку по шагам, затем сверка: что отрезано, что осталось, что ушло в брак
• Обрезки остаются в учёте и доступны следующему заданию
• PDF-отчёты, выгрузка CSV и файл резервной копии, который принадлежит вам

КАК ЭТО РАБОТАЕТ
1. Создайте задание и введите детали вручную или вставкой списка.
2. Выберите материал и имеющийся склад. Пропил и торцовка видны до расчёта.
3. Прочитайте план по каждому прутку и пилите на станке.
4. Подтвердите результат. Склад меняется через журнал операций, а не тихой правкой.
5. Сохраните годные обрезки и используйте их в следующий раз.

ДАННЫЕ ОСТАЮТСЯ НА ТЕЛЕФОНЕ
Без аккаунта, без рекламы, без облака. Задания, склад и история хранятся локально, а резервная
копия принадлежит вам. С Google Play связывается только покупка Pro.

ДЛЯ ВЛАДЕЛЬЦА МАСТЕРСКОЙ И ОПЕРАТОРА
Сделано для того, кто планирует за столом и режет у станка: одно устройство, без команды и без
подписки.

Это планировочный документ: проверьте склад, размеры, пропил и настройку станка перед порезкой.
```

The same claim check applies; the ru text must be reviewed by a native speaker before use
(`naming.json:161` records that the ru title's search quality is unreviewed).

### 8.5 What not to write

- "Optimal", "zero waste", "never lose stock", "industry-certified", guaranteed savings
  (`docs/2026-10-23-barstock-cut-planner.md:52-54`).
- "AI optimized" or any AI claim: the v1 excludes AI features (`docs/2026-10-23-barstock-cut-planner.md:164-166`).
- "First release", "coming soon", "WIP" (`.cursor/rules/store-copy.mdc:14-17`).
- Any price in the text: the price is Play's localized value shown at purchase (`strings.xml:568`), and the economics plan's $19.99 is a hypothesis, not a market fact (`economics.json:18-20`).
- StockCut or CutLedger as the name (`naming.json:119-127`).

---

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| The title limit is 30 characters and full-width counts as half-width | MEASURED | Metadata policy and Console help, quoted `docs/research/2026-10-01-play-title-policy-and-aso.md:13-17`; <https://support.google.com/googleplay/android-developer/answer/9859152> |
| The same limit and policy apply to every localised title | MEASURED | best-practices page, `docs/research/2026-10-01-play-title-policy-and-aso.md:130`; <https://support.google.com/googleplay/android-developer/answer/13393723?hl=en> |
| Competitor names fall under Impersonation, not Metadata | MEASURED | `docs/research/2026-10-01-play-title-policy-and-aso.md:36` |
| Short description limit is 80, full description 4000 | MEASURED | `docs/research/2026-10-01-play-title-policy-and-aso.md:73-74`; `AGENTS.md:356` |
| Play indexes the short description; full-description indexing is not a Google statement | MEASURED / ON RECORD | `docs/research/2026-10-01-play-title-policy-and-aso.md:73-74`, §5 |
| Unnecessary keywords do not improve ranking | MEASURED | *Add preview assets*, `docs/research/2026-10-01-play-title-policy-and-aso.md:80` |
| Icon, feature graphic and screenshot specs | ON RECORD | `AGENTS.md:357-364` store-pack contract, measured live in the RU console 2026-09-29 |
| Automatic string translation must stay off for translated languages | ON RECORD | `.cursor/rules/localization.mdc:50-54`; `AGENTS.md:386-394`; Play support <https://support.google.com/googleplay/android-developer/answer/9844778?hl=en> |
| The slot declares en and ru and ships a ru tree | MEASURED | `app/src/main/res/xml/locales_config.xml`; `app/src/main/res/values-ru/strings.xml` exists (glob) |
| Recorded titles: en-US 21 chars, ru-RU 25 chars | MEASURED | `apps/2026-10-26-barstock/naming.json:141-142`; re-counted this session (shell length output: 21 and 25) |
| Draft short descriptions are 65-71 chars | MEASURED | shell character count this session |
| The app sells a one-time `pro_lifetime` unlock and has Billing on the classpath | MEASURED | `app/src/main/java/com/gexetr/barstock/domain/pro/EntitlementRepository.kt:86`; `app/build.gradle.kts:204-205` |
| Kill criteria: 90 days, 500 installs, 500 USD | MEASURED | `apps/2026-10-26-barstock/economics.json:11-15` |
| The build targets SDK 36 | MEASURED | `app/build.gradle.kts:46` |
| The manifest opts into predictive back and declares data extraction rules | MEASURED | `app/src/main/AndroidManifest.xml:14-15` |
| The live target-API requirement is still 36 | UNVERIFIED | would be decided by the Play Console at submission; <https://support.google.com/googleplay/android-developer/answer/11926878> |
| The exact dependencies and their versions in the release bundle have no Play-flagged coordinate | UNVERIFIED | `./gradlew :app:dependencyInsight --dependency androidx.fragment:fragment --configuration releaseRuntimeClasspath`; `deps.artifact` row of `node scripts/verify.mjs --slot barstock` once a release AAB exists |
| The manifest's declared permissions are minimal | UNVERIFIED | `rg "uses-permission" apps/2026-10-26-barstock/app/src/main/AndroidManifest.xml` |
| The in-app privacy policy link exists and opens | UNVERIFIED | `node scripts/check-in-app-policy.mjs --slot barstock` |
| Data safety rows this slot's SDKs require | UNVERIFIED | read the merged manifest and the SDK list, then `apps/2026-10-26-barstock/store/data-safety.md`; <https://support.google.com/googleplay/android-developer/answer/10787469> |
| Draft listing copy describes only shipped features | UNVERIFIED | the drafts in §8 must be read against the built APK; the brief is `docs/2026-10-23-barstock-cut-planner.md` |
| Staged-rollout controls and percentages in the console | UNVERIFIED | `docs/play-publishing-playbook.md:589-600` records them as NEEDS-VERIFICATION |
| The upload key for this slot exists | UNVERIFIED | `node scripts/sign-release.mjs --slot barstock` (no `keystore.properties` was read in this session) |
