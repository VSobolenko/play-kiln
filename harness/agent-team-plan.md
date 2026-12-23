# Agent-team plan: skills inventory and gap plan for BarStock and the Dark Factory

Status: **plan for the owner's approval** — nothing in this document has been applied. No skill, rule,
agent card or configuration was created or edited; the only file written is this one.

Owner: PlayKiln Dark Factory owner.
Slot: `apps/2026-10-26-barstock` (`com.gexetr.barstock`, "BarStock: Cut Planner").
Date: 2026-12-11.
Author: agent-team architect (subagent), under `.cursor/rules/grounded-claims.mdc`.

---

## Verdict

The Dark Factory already owns a deep skill layer: **71 local `SKILL.md` files** across three roots
(`.cursor/skills` 19, `.agents/skills` 25, `C:\Users\vsobo\.cursor\skills-cursor` 27), and the Android
core of it is genuinely strong on Compose, adaptive layout, Navigation 3, edge-to-edge, R8, Play policy
and intent security. What the layer does **not** contain is anything about the thing BarStock actually
is: there is **no skill for the cut-list solver, the kerf/trim arithmetic, the inventory movement
ledger, the reconciliation transaction, Room schema migration, Play Billing for a one-time unlock,
CameraX/ML Kit scanning, PDF/Q R label output, or ASO copy validation**. The closest local skills stop
at generic Compose quality and generic testing setup, and the external catalogues I verified this
session contain good material for exactly those holes (RevenueCat's billing recipes, `android/skills`'
`camerax` and billing-upgrade skills, MIT-licensed Android persistence/testing skills, an ASO audit
skill) but **nothing for the domain core** — a 1D cut optimiser with a kerf model and an inventory
ledger is this slot's own subject and has to be written here. Two local skills also carry **drift
against the Dark Factory's current rules** (`android-compose-slot` still says "Navigation Compose" and
treats dynamic colour as optional; `play-store-listing` still says to add `ru` only when the idea is
Russian-first), one skill (`play-compliance`) has **no parsable frontmatter description**, and the
vendored `android-official` skills declare a `LICENSE.txt` that **is not on disk**. The plan below
inventories all 71, records 9 external sources opened and 6 not, catalogues what is adoptable with its
licence, proposes 6 BarStock-specific and 10 Dark Factory-wide skills with their done criteria, binds them
to the 12 roles the Dark Factory runs, and closes with what must be updated so a skill is not forgotten.

---

## Scope and method

Read in this session: every `SKILL.md` front-matter under the three roots (a `Grep` for
`^(name|description):` over each root); the bodies of `.cursor/skills/android-compose-slot/SKILL.md`
and `.cursor/skills/play-store-listing/SKILL.md`; `AGENTS.md` § "Agent model" (lines 215–290) and the
toolchain/layout tables; `harness/dual-agent.md`, `harness/README.md`, `harness/roles/{scout,builder,
verifier,critic}.md`; the seven `.cursor/agents/*.md` cards; the BarStock `AGENTS.md`, `README.md`,
`differentiators.json`, `economics.json`, `capabilities.json`, `naming.json` and
`app/build.gradle.kts`; and the slot's source/test trees by glob and grep.

Not read: the `MISSION.md` brief in full, the contents of the 15 superpowers skill bodies, most
`skills-cursor` bodies (front-matter only), and any external repository not listed in § 2. A skill
whose body I did not read is inventoried from its front-matter description, which is what the
inventory column claims and nothing more.

Relevance legend for BarStock (offline Compose app; Room/DataStore; billing; camera/QR; ASO; CI/CD;
signing; documentation): **Y** direct, **C** conditional, **N** not applicable to this slot.

---

## 1. Local inventory (MEASURED)

### 1.1 `d:\Python\PlayKiln\.cursor\skills` — 19 skills

| Skill | One-line purpose | BarStock |
|---|---|---|
| `context-layers` | L1/L2/L3 context loading at session start and stage switches | Y — every role |
| `kiln-improve` | Convert repeated failures into harness upgrades | Y — after `/diagnose` |
| `android-compose-slot` | Build/modify a slot: Kotlin, Compose, M3, Gradle | Y — **drifted**, see § 4 |
| `codex-peer-agent` | Delegate to Codex through the Codex MCP | C — durable path is `codex-run.mjs` |
| `dual-agent-peers` | Cursor and Codex as peers with Build/Store/Verify cards | Y — dispatch |
| `play-compliance` | Play compliance pass | Y — **no description**, see § 4 |
| `pge-harness` | Planner–Generator–Evaluator loop | Y — `/ship` |
| `ralph-loop` | Filesystem-ledger grind loop with fresh context per iteration | C — long stuck tasks |
| `play-store-listing` | Listing assets and copy for a slot | Y — release phase |
| `android-architecture` | Single module first, UDF, layering when growing | Y |
| `run-playkiln` | How to run the Dark Factory and a slot's build | Y |
| `compose-quality` | State hoisting, stability, lists, accessibility, previews | Y |
| `copilot-peer-agent` | GitHub Copilot CLI as second worker channel | Y |
| `openspec-propose` | Propose a change with all artifacts in one step | Y — stage 0.8 |
| `openspec-archive-change` | Archive a completed change | C — after ship |
| `openspec-sync-specs` | Sync delta specs into main specs | C |
| `openspec-update-change` | Revise a change's artifacts coherently | Y |
| `openspec-apply-change` | Implement tasks from a change | Y — stage 3 |
| `openspec-explore` | Thinking partner for requirements | C |

### 1.2 `d:\Python\PlayKiln\.agents\skills` — 25 skills

Android official (`android-official/`, 10):

| Skill | One-line purpose | BarStock |
|---|---|---|
| `build-system-agp-agp-9-upgrade` | Migrate a project to AGP 9 | N — slot is already on AGP 9.4.1 |
| `devtools-android-cli` | Install/use the `android` CLI | Y — build, run, device |
| `identity-restore-credentials` | Restore Credentials via androidx.credentials | N — no accounts, offline |
| `jetpack-compose-adaptive` | Adapt UI across phones/tablets/foldables | Y — two panes above 840 dp |
| `navigation-navigation-3` | Navigation 3 patterns, scenes, back stacks | Y — the slot uses Nav3 |
| `performance-r8-analyzer` | R8 keep-rule redundancy analysis | C — release minify, phase 2 |
| `play-play-policy-insights` | Play policy auditor across permissions/identity/data safety | Y — play-auditor |
| `security-android-intent-security` | Intent security, exported components, incoming intents | Y — `ShareIntents`, `FileProvider`, QR |
| `system-edge-to-edge` | Edge-to-edge migration and troubleshooting | Y |
| `testing-testing-setup` | Testing strategy and harness setup | Y — 15 unit tests, 1 androidTest |

Superpowers workflow (15):

| Skill | One-line purpose | BarStock |
|---|---|---|
| `brainstorming` | Explore intent before creative work | Y — recon, feature framing |
| `diagnosing-superpowers` | Diagnose a session that went wrong | C — postmortem |
| `dispatching-parallel-agents` | Split 2+ independent tasks | Y — orchestrator |
| `executing-plans` | Execute a plan inline as the implementer | Y |
| `finishing-a-development-branch` | Decide how to integrate finished work | C — needs git authorization |
| `receiving-code-review` | Handle review feedback with rigour | Y |
| `requesting-code-review` | Ask for review before merging | Y |
| `subagent-driven-development` | Execute plans with subagents | Y |
| `systematic-debugging` | Root cause before fixes | Y — android-debugger |
| `test-driven-development` | Red-green-refactor | Y |
| `using-git-worktrees` | Isolated workspace for feature work | C — needs branch/worktree authorization |
| `using-superpowers` | Meta: how to find and invoke skills | Y |
| `verification-before-completion` | Run verification before claiming success | Y — every role |
| `writing-plans` | Turn a spec into a multi-step plan | Y — planner |
| `writing-skills` | Author, edit and verify skills | Y — this plan's gaps |

### 1.3 `C:\Users\vsobo\.cursor\skills-cursor` — 27 skills

| Skill | One-line purpose | BarStock |
|---|---|---|
| `autopilot` | Keep a PR merge-ready in a loop | N — git actions need authorization |
| `agent-sdk-create-agent` | Scaffold agents on the Agent SDK | C — only if building agents |
| `update-cursor-settings` | Edit editor settings | N |
| `onboard` | Onboarding flow | N |
| `origin` | origin CLI for Cursor-hosted repos | N |
| `new-repo` | Create a hosted repo and push | N — pushes, needs authorization |
| `sdk` | Build on the Cursor SDK | C |
| `create-skill` | Author `SKILL.md` skills | Y — creating the gaps |
| `create-rule` | Author Cursor rules | Y — rollout edits rules |
| `create-hook` | Author hooks | C |
| `automate` | Create automations | C |
| `rename-chat` | Rename the chat | N |
| `goal` | Set a goal pursued to completion | C |
| `statusline` | Configure the CLI status line | N |
| `update-cli-config` | Edit CLI config | N |
| `create-subagent` | Create subagents | Y — if ASO/doc roles are added |
| `canvas` (root) | Interactive React artifacts beside the chat | N — not requested |
| `.kits/cursor-pages/canvas` | Same skill, kit copy | N |
| `visualize` | Inline charts/diagrams | C — owner reports only |
| `review-bugbot` | Bugbot code review | Y — critic |
| `review-security` | Security review | Y — security pass |
| `review` | Route to Bugbot or Security Review | Y |
| `split-to-prs` | Split work into PRs | N — git |
| `loop` | Re-run a prompt on an interval | C |
| `shell` | Run literal shell text | N |
| `share` | Back up/share the project on Cursor | N |
| `migrate-to-skills` | Convert rules/commands into skills | Y — if rules become skills |

Count check: 19 + 25 + 27 = **71** `SKILL.md` files.

---

## 2. External sources

### 2.1 Verified in this session (opened with WebFetch/WebSearch)

| Source URL | Licence (read, not guessed) | Checked | What is inside |
|---|---|---|---|
| `https://cursor.com/docs/skills` | N/A (docs) | 2026-12-11 | The Agent Skills format: `name`+`description` required, `paths` scoping (legacy `globs`), `disable-model-invocation`, scripts/references/assets, nested skill dirs, the project/user directories each surface reads. Notes that a skill with no `description` is unlikely to be picked automatically. |
| `https://github.com/anthropics/skills` (+ `/skills` listing, `README.md`) | Repository README states many skills are Apache 2.0, including the document skills | 2026-12-11 | 19 skill dirs: `academy-guide`, `algorithmic-art`, `brand-guidelines`, `canvas-design`, `claude-api`, `discernment-nudge`, `doc-coauthoring`, `docx`, `frontend-design`, `internal-comms`, `mcp-builder`, `pdf`, `pptx`, `skill-creator`, `slack-gif-creator`, `theme-factory`, `web-artifacts-builder`, `webapp-testing`, `xlsx`; plus `spec/` and `template/`. |
| `https://github.com/android/skills` (+ `LICENSE.txt`, `play/`, `jetpack-compose/`, `camera/` listings) | Apache License 2.0 (`LICENSE.txt` read) | 2026-12-11 | Google's official Android skill set. Top-level groups: `build-system`, `camera`, `cars`, `device-ai`, `devtools`, `identity`, `jetpack-compose`, `media`, `migration`, `navigation`, `performance`, `play`, `profilers`, `security`, `system`, `testing`, `tv`, `wear`, `xr`. `play/` holds `engage-sdk-integration`, `play-billing-library-version-upgrade`, `play-policy-insights`; `jetpack-compose/` holds `adaptive`, `ink`, `jetpack-compose-performance`, `migration`; `camera/` holds `camerax`. |
| `https://github.com/github/awesome-copilot` (+ `/skills` API listing) | **UNVERIFIED** — LICENSE not fetched (`https://github.com/github/awesome-copilot/blob/main/LICENSE`) | 2026-12-11 | At least **474** skill directories, community-contributed. Relevant names seen in the listing: `documentation-writer`, `security-review`, `secret-scanning`, `test-gap-audit`, `anti-ui-slop`, `premium-frontend-ui`, `quality-playbook`, `kotlin-mcp-server-generator`, `create-specification`, `web-design-reviewer`, `ui-screenshots`. Contents of each unread. |
| `https://github.com/noloman/Android-AI-skills` (+ `README.md`, `LICENSE`) | MIT (`LICENSE` read) | 2026-12-11 | 17 Android skills including `compose-best-practices`, `android-testing-best-practices`, `play-billing-best-practices`, `android-local-storage`. Stack assumes Hilt/KSP/Material3-only. |
| `https://github.com/GuillemRoca/agent-skills-android` (+ `README.md`, `LICENSE`) | MIT (`LICENSE` read) | 2026-12-11 | 30 lifecycle skills (DEFINE→SHIP) built for Kotlin/Compose/MVVM+Hilt/Room/DataStore/JUnit5+MockK; explicitly recommends `android/skills` for API depth. |
| `https://github.com/revenuecat/play-billing-skills` (+ `LICENSE`) | Apache License 2.0 (`LICENSE` read, Copyright 2026 RevenueCat, Inc.) | 2026-12-11 | 45 task-oriented billing recipes in two collections: `google-play/` (raw Play Billing Library, Developer API, RTDN) and `revenuecat/` (RevenueCat SDK). Covers setup, purchase flow, one-time products, subscriptions, plan changes, error handling, server verification, fraud hardening, PBL version migration. |
| `https://github.com/coreyhaines31/marketingskills/blob/main/skills/aso/SKILL.md` (+ `LICENSE`) | MIT (`LICENSE` read, Copyright 2025 Corey Haines) | 2026-12-11 | An ASO audit skill: fetches a listing, scores six weighted dimensions (title/description/visuals/ratings/metadata/conversion), carries Play specifics (30/80/4000 limits, full description indexed, 2–8 screenshots, 1024×500 feature graphic, Vitals thresholds), a 0–100 score and a prioritised report. |
| `https://github.com/tahacan3/claude-android-skill` | **UNVERIFIED** — licence not shown or read (`https://github.com/tahacan3/claude-android-skill`) | 2026-12-11 | Opened; the page returned only a title and a one-line description ("Claude Code skill for building, testing and shipping native Android apps with Kotlin and Jetpack Compose", 0 stars). No contents read. |

### 2.2 Not verified (not opened this session)

| URL | Why it is here |
|---|---|
| `https://github.com/Meet-Miyani/compose-skill` | Appeared in search results only; licence and contents unread. |
| `https://agskills.dev/appeeky/aso-skills/android-aso` | Search excerpt only; page not fetched. |
| `https://www.skills.sh/asodevapp/skills/android-aso` | Search excerpt only; page not fetched. |
| `https://playconsolecli.com/blog/google-play-aso-research-to-submission/` | Search excerpt only; page not fetched. |
| `https://gplay.sh/llms-full.txt` | Returned to a tool file by the search tool; never read. |
| `https://docs.cursor.com` | The documented URL from the brief 404'd as a skills page; `cursor.com/docs/skills` was used instead. This one was not opened. |

**Counts: 9 external sources opened (licences read for 6 of them), 6 not opened.**

---

## 3. Catalogue of relevant ready-made skills

Only skills confirmed to exist in a source I opened appear here. `ADOPT?` is a recommendation, not a
decision.

| Skill | Source | Licence | What it gives | Where it applies (role/stage) | Adopt? Why |
|---|---|---|---|---|---|
| `play-billing-library-version-upgrade` | `android/skills` `play/` | Apache-2.0 | PBL version migration guidance | generator, play-auditor / stage 3–4 | **ADOPT** — BarStock ships Billing and a version bump is a known Play notice source |
| `play-policy-insights` | `android/skills` `play/` (already vendored) | Apache-2.0 declared | Policy audit across permissions, identity, data safety | play-auditor / stages 4, 9, 10 | **ADOPT (already local)** — but its `LICENSE.txt` is missing on disk |
| `camerax` | `android/skills` `camera/` | Apache-2.0 | CameraX API guidance | generator / QR scanner work | **ADOPT** — the slot declares CameraX but has no scanner code yet |
| `jetpack-compose-performance` | `android/skills` `jetpack-compose/` | Apache-2.0 | Compose performance guidance | generator, verifier | **ADOPT** |
| `adaptive` | `android/skills` `jetpack-compose/adaptive` | Apache-2.0 | Adaptive layouts | generator | **ADOPT (already local)** |
| `ink` | `android/skills` `jetpack-compose/ink` | Apache-2.0 | Unknown — directory name only | ? | **HOLD** — contents unread, no claim made |
| `jetpack-compose/migration` | `android/skills` `jetpack-compose/` | Apache-2.0 | Compose migration guidance | generator | **ADAPT** — only when a migration is in flight |
| `google-play/*` billing recipes (`setup`, purchase flow, one-time products, error handling, server verification, response codes) | `RevenueCat/play-billing-skills` | Apache-2.0 | Production billing pitfalls, response codes, verification steps | generator, money-owner / stage 3, 11 | **ADOPT selected** — the one-time unlock is the slot's whole revenue model |
| `revenuecat/*` collection | `RevenueCat/play-billing-skills` | Apache-2.0 | RevenueCat SDK layer | none | **SKIP** — no RevenueCat SDK in the slot; adding one is a product decision |
| `compose-best-practices` | `noloman/Android-AI-skills` | MIT | M3-only, UDF, stability, lifecycle-aware collection | generator | **ADAPT** — overlaps our `compose-quality`; take only what ours lacks |
| `android-testing-best-practices` | `noloman/Android-AI-skills` | MIT | Test pyramid, Compose tests, Room schema/migration tests, CI | verifier, generator | **ADAPT** — the Room-migration half is a real gap |
| `play-billing-best-practices` | `noloman/Android-AI-skills` | MIT | Acknowledge within 3 days, consume after delivery, pending purchases, license testers | generator, play-auditor | **ADAPT** |
| `android-local-storage` | `noloman/Android-AI-skills` | MIT | Room vs DataStore, schema export, no main-thread DB, transactions | generator | **ADAPT** |
| `android-data-persistence` | `GuillemRoca/agent-skills-android` | MIT | Room, DataStore, offline-first, Paging3, repository pattern | generator | **ADAPT** |
| `android-device-testing` | `GuillemRoca/agent-skills-android` | MIT | Espresso, UI Automator, Compose tests, screenshots, ADB | verifier / stage 4 | **ADAPT** — our device rule names a specific serial |
| `android-accessibility` | `GuillemRoca/agent-skills-android` | MIT | TalkBack, content descriptions, touch targets, semantics | generator, verifier | **ADAPT** |
| `performance-optimization` | `GuillemRoca/agent-skills-android` | MIT | Vitals, Macrobenchmark, APK size, recomposition | generator | **REFERENCE** |
| `shipping-and-launch` | `GuillemRoca/agent-skills-android` | MIT | Pre-launch checklist, staged rollout, Play requirements | release / stage 7–10 | **REFERENCE** — our playbook is the authority |
| `aso` | `coreyhaines31/marketingskills` | MIT | Full Play ASO audit with limits, scoring and report shape | ASO/marketing writer / stage 7 | **ADOPT** |
| `skill-creator` | `anthropics/skills` | Apache-2.0 per README | How to author a well-formed skill | whoever writes the gaps | **ADOPT as reference** |
| `doc-coauthoring` | `anthropics/skills` | Apache-2.0 per README | Structured collaborative document writing | documentation writer | **REFERENCE** |
| `pdf`, `xlsx`, `docx`, `pptx`, `mcp-builder`, `theme-factory`, `brand-guidelines`, `web-artifacts-builder`, `webapp-testing`, `slack-gif-creator`, `algorithmic-art`, `canvas-design`, `internal-comms`, `academy-guide`, `discernment-nudge`, `frontend-design`, `claude-api` | `anthropics/skills` | Apache-2.0 per README | General Claude tooling, mostly document/web/marketing | none in an Android slot | **SKIP** for BarStock |
| `documentation-writer`, `test-gap-audit`, `anti-ui-slop`, `premium-frontend-ui`, `secret-scanning` | `github/awesome-copilot` | **UNVERIFIED** | Unknown contents | documentation writer, verifier, generator | **HOLD** — licence and contents must be read before any adoption |

---

## 4. Drift and defects found in the inventory

These are the places where the skill layer disagrees with the rules or with itself. They matter more
than a missing skill, because a skill that teaches the old rule is worse than no skill.

| # | Finding | Evidence | Consequence |
|---|---|---|---|
| 1 | `android-compose-slot` still says **"Navigation Compose"** | `.cursor/skills/android-compose-slot/SKILL.md:14` (MEASURED) | BarStock uses Navigation 3 (`libs.androidx.navigation3.*` in `app/build.gradle.kts`); a builder following the skill would reach for the wrong library. |
| 2 | `android-compose-slot` treats **dynamic colour as optional** and themes via a bare `MaterialTheme` | `.cursor/skills/android-compose-slot/SKILL.md:39` (MEASURED) | `.cursor/rules/visual-identity.mdc` bans the Material default seed/dynamic colour as a finished look; the skill permits exactly that. |
| 3 | `play-store-listing` says **"start with en; add ru when the idea is Russian-first"** | `.cursor/skills/play-store-listing/SKILL.md:27` (MEASURED) | `.cursor/rules/localization.mdc` requires a second language from the first commit; the slot ships `en` + `ru` (`localeFilters` in `app/build.gradle.kts`). |
| 4 | `play-compliance` has **no parsable `name`/`description` frontmatter** | A `Grep` for `^(name|description):` over the 19 `SKILL.md` files returns 18 files, `play-compliance` absent (MEASURED) | Per `cursor.com/docs/skills`, a skill with no description is unlikely to be picked automatically — so the Play compliance pass can silently not happen. |
| 5 | The 10 vendored `android-official` skills declare `license: Complete terms in LICENSE.txt`, but **no LICENSE file exists** in that tree | `Grep` found 10 declarations; `Glob **/LICENSE*` under `.agents/skills/android-official` returned 0 files (MEASURED; the tree was consolidated into `.cursor/skills/vendor/android/` on 2026-12-12, which carries a LICENSE beside each skill) | Provenance is incomplete: a vendored skill must carry its licence text, per `.cursor/rules/visual-identity.mdc`'s own standard for vendored icon sets. Apache-2.0 is the upstream licence at `android/skills` `LICENSE.txt`, but the local copy has no record. |
| 6 | `codex-peer-agent` delegates "via Codex MCP" | `.cursor/skills/codex-peer-agent/SKILL.md:3` (MEASURED) | `AGENTS.md` § "Agent model" says the MCP `codex` tool is only for short dialogue and long tasks must go through `scripts/codex-run.mjs`; the skill does not say so. |
| 7 | The Dark Factory's depth of BarStock testing does not match what the build declares | Room `MigrationTestHelper` assets are wired in `app/build.gradle.kts:145-148`, but `app/src/androidTest` holds only `ui/home/HomeScreenTest.kt`; `app/src/test` holds 15 files, **none** under `domain/planning/` (MEASURED by Glob) | The solver, kerf model and reconciliation planner have no unit tests on disk, and no migration test exists despite the schema-export setup. This is the strongest argument for the BarStock-specific skills in § 5.1. |

---

## 5. Gaps: skills that must be created

Every row's "done criterion" is written so it can fail. A skill that only restates a rule is not a
skill; the row says what artifact proves it worked.

### 5.1 BarStock-specific

| Skill | Purpose | Files / APIs covered | Inputs → outputs | Done criterion | Role / stage |
|---|---|---|---|---|---|
| `barstock-cut-math` | One authoritative model of length units, kerf, end trim, cut counts and the exact-vs-remainder balance | `domain/measure/{Nm,LengthParser,LengthFormatter,DisplayPrecision}.kt`, `domain/planning/KerfModel.kt`, `PlanValidator.kt` | A bar (usable length, trims, kerf, parts) → a `BarBalance` with cut count, remainder and `BalanceCase` | A property test proves `usable = Σparts + cutCount·kerf + remainder` on random inputs; a bar satisfying **both** cases is rejected by name; `ru` (comma decimal) and `en` parse/format round-trip fixtures pass | generator, verifier / 3–4 |
| `barstock-optimizer` | The solver and its truthful solution labels: exact branch-and-bound vs best-fit decreasing, limits, cancellation | `domain/planning/{Optimizer,SolverStrategies,PlanInput}.kt` | A `PlanInput` → a `PlanResult` (`Success`/`Failure`/`Cancelled`) with per-bar placement, unplaced parts, totals, `AdmissionRefusal` | The annex A §6.7 corpus passes; an exact result is never labelled heuristic and vice versa; a cancelled solve returns no partial result; a seeded random job's planned bars each pass `KerfModel` | generator, verifier / 3–4 |
| `barstock-inventory-ledger` | Movements, reservations, availability, stocktake and the one reconciliation transaction | `data/db/{Entities,Daos,BarstockDatabase}.kt`, `data/ledger/{Reconciliation,LedgerWriter,Availability}.kt`, `data/repo/InventoryRepository.kt`, `domain/model/*` | Ticket confirmations and manual adjustments → movement rows whose sum equals every piece's balance | A second `confirm` on a `RECONCILED` execution writes nothing and returns the recorded outcomes; a forced failure mid-transaction leaves zero partial rows; after a random sequence of operations every piece balance equals `Σ movements` | generator, verifier / 3–4 |
| `barstock-cut-ticket` | Saw mode as a resumable record: per-bar step model, process-death resume, stale-plan blocking | `ui/ticket/*`, `ui/jobdetail/*`, plan snapshot / `PlanInputDigest.kt` | A plan → a ticket with ordered steps and a saved cursor; a process kill → the same bar and step on reopen | On the test device, force-stop mid-ticket and reopen: it lands on the same bar and step; editing a part marks the plan stale and blocks execution naming the reason | generator, verifier / 3–4 |
| `barstock-backup-transfer` | Versioned notebook backup/restore and CSV in/out through real system surfaces | `domain/backup/{NotebookBackup,CsvTransfer,ShareIntents}.kt`, `data/settings/AppSettings.kt` | A database → one versioned JSON file; a chosen file → a restored database or a named refusal | Export→import round-trip is byte-identical in content; a wrong-schema file is refused by name and leaves the DB untouched; on device, `ACTION_CREATE_DOCUMENT` and `ACTION_SEND` are observed opening a chooser | generator, verifier / 3–4 |
| `barstock-pdf-and-labels` | Plan/report PDF rendering and QR label encode/decode symmetry | `domain/report/{PlanPdf,ReportPdf,QrEncoder,ReportStrings}.kt`, `ui/report/*` | A plan → a PDF whose assumptions, cut count and kerf arithmetic are on the page; a remnant identity → a QR matrix | Extracted PDF text contains every totals row of the plan; the encoded QR decodes back to the exact identity string; a label printed from the app scans in the app | generator, verifier / 3–4 |

### 5.2 Dark Factory-wide

| Skill | Purpose | Files / APIs covered | Inputs → outputs | Done criterion | Role / stage |
|---|---|---|---|---|---|
| `play-billing-one-time-unlock` | One-time non-consumable purchase done correctly: connect, query, purchase, acknowledge ≤3 days, pending, offline entitlement, refund/revoke | `capabilities/billing`, `domain/pro/{ProPurchaseController,EntitlementRepository,ProPolicy}.kt`, `ui/common/ProSheet.kt`; `BillingClient`, `queryProductDetails`, `queryPurchasesAsync`, `acknowledgePurchase`, `PendingPurchasesParams` | A `pro_lifetime` product → an acknowledged purchase and a cached entitlement | On a licence-tester device: buy, see the entitlement, kill the app, go to airplane mode, reopen → Pro still on; a pending purchase is not granted until it resolves; a refund removes it on next query | generator, play-auditor / 3–4, 11 |
| `android-room-schema-and-migration` | Schema export, migration tests, no destructive fallback | `app/schemas/**`, `BarstockDatabase.kt`, `androidTest` `MigrationTestHelper` | An entity change → a migration + an exported schema + a test that opens the old version | `MigrationTestHelper` runs v1→vN and every row survives; deleting the migration makes the test fail; `fallbackToDestructiveMigration` is absent |
| `aso-play-listing-writer` | Turn a verified app into legal, localised, truthful listing copy | `store/listing.md`, `store/listing.json`, `naming.json`, `play-assets.json` | The shipped feature set + naming record → title ≤30, short ≤80, full ≤4000 per locale | Every locale fits its caps with slack; no prohibited token (`best`, `#1`, `free`, emoji, ALL CAPS); every described feature maps to a shipped capability; the title equals `naming.json.title` |
| `play-signing-aab-runbook` | The release artifact chain: signing config, AAB, dependency inventory, 16 KB, versioning | `keystore.properties`, `scripts/{prepare-release,sign-release,check-16k}.mjs/py`, `dist/release-manifest.json`, the AAB's `dependencies.pb` | An approved revision → a signed APK+AAB and a manifest | The staged bundle's `dependencies.pb` has no below-floor coordinate; `check-16k.py` passes on the artifact; the manifest's sha256 equals the APK on disk |
| `camerax-mlkit-qr-scan` | The bundled-model QR path, never the network model | `libs.androidx.camera.*`, `libs.mlkit.barcode.scanning` (`app/build.gradle.kts:195-199`); `PreviewView`, `ImageAnalysis`, `BarcodeScanning.getClient` | A camera preview → a decoded label string | A printed label scans in airplane mode on a clean install; `play-services-mlkit-barcode-scanning` appears nowhere; the CAMERA permission has a rationale and a denial path |
| `compose-a11y-and-insets-audit` | The measured UI baseline beyond the existing `uiux` group: 48 dp targets, semantics, edge-to-edge, keyboard, 200 % font scale | `ui/**`; Compose semantics, `WindowInsets`, `imePadding`, `Modifier.semantics` | A screen → a `file:line` finding list | At 200 % font scale and TalkBack, every interactive element has a name and a 48 dp target; no control is obscured by the nav bar or the IME; findings are `file:line`, never an opinion |
| `subagent-brief-authoring` | Write a self-contained dispatch brief: scope, deliverable, falsifier, file boundaries, grounded-claims duty | `harness/roles/*.md`, `.cursor/rules/parallel-execution.mdc` | A task → a prompt file a fresh context can execute | A worker given only the brief returns the named artifact and a claim ledger; a brief missing the duty or the falsifier is rejected by the orchestrator |
| `verify-sensor-authoring` | Add a check to `scripts/core/*.mjs` with an inline fixture, and prove the fixture fails on the old behaviour | `scripts/core/*.mjs`, `scripts/verify.mjs`, `scripts/core/index.mjs` | A defect → a fixture leg | The new check fails when the defect is reintroduced, and passes on the fixed tree; the failure message is built from the check, not hand-written |
| `device-verification-record` | Drive the named device and leave a durable record | `adb -s R58MB3SGZVL`, `uiautomator dump`, `screencap -p` (bytes), `device-verification.json` | A journey → a record with serial, timestamp, artifact sha256/`buildDigest`, ≥3 observations | The record passes `slot.device`; every tap coordinate came from the hierarchy, not a screenshot; every capture went to `.kiln/scratch/` |
| `slot-doc-writer` | Keep slot documentation in the slot and Dark Factory documentation at root | `apps/<slot>/docs/**`, `README.md`, ADRs, `store/*.md` | Decisions, annex notes and a release → documents in the right place | No slot-specific document remains under root `docs/`; every document's claims are labelled; a doc naming a symbol that no longer exists fails a link check |

---

## 6. Role matrix

Roles are the Dark Factory's own cards (`harness/roles/*.md`, `.cursor/agents/*.md`, `AGENTS.md` § "Agent
model"). Stage numbers follow `AGENTS.md` § "Dark Factory pipeline". "Mandatory" means read **before** the
role's first action, not "available".

| Role (card) | Pipeline stage(s) | Mandatory skills to read before work | Missing today |
|---|---|---|---|
| **Orchestrator** (main chat) | all | `context-layers`, `dual-agent-peers`, `pge-harness`, `dispatching-parallel-agents`, `verification-before-completion` | `subagent-brief-authoring` |
| **scout** (`.cursor/agents/scout.md`) | 0, 0.6, 0.7 | `brainstorming`, `writing-plans`, `context-layers` | a market-evidence skill (no local skill covers the scan scripts) |
| **planner** (`.cursor/agents/planner.md`) | 0.8, 1 | `openspec-propose`, `writing-plans`, `openspec-explore` (when requirements are vague) | `slot-doc-writer` for the proposal/delta spec |
| **money-owner** (`.cursor/agents/money-owner.md`) | 0.5, 11 | `play-billing-one-time-unlock` (gap), `play-billing-best-practices` (external) | a slot-economics reading skill — none exists |
| **generator / builder** (`.cursor/agents/generator.md`, `harness/roles/builder.md`) | 2, 3 | `android-compose-slot`, `android-architecture`, `compose-quality`, `test-driven-development`, `incremental-implementation` (external), plus the BarStock domain skills | `barstock-*` (6), `camerax-mlkit-qr-scan`, `play-billing-one-time-unlock` |
| **verifier** (`.cursor/agents/evaluator.md` via `harness/roles/verifier.md`) | 4, 9 | `verification-before-completion`, `requesting-code-review`, `receiving-code-review`, `play-policy-insights` | `verify-sensor-authoring`, `device-verification-record` |
| **critic** (standing) | continuous | `systematic-debugging`, `review-bugbot`, `review-security`, `diagnosing-superpowers` | nothing — the local set covers it |
| **play-auditor** (`.cursor/agents/play-auditor.md`) | 4, 9, 10 | `play-compliance`, `play-policy-insights`, `android-intent-security` | `play-signing-aab-runbook`, `play-billing-one-time-unlock` |
| **android-debugger** (`.cursor/agents/android-debugger.md`) | 3, 4 | `systematic-debugging`, `devtools-android-cli`, `run-playkiln`, `ralph-loop` (when stuck) | `device-verification-record` |
| **ASO / marketing writer** (new role, no card) | 7 | `play-store-listing`, `aso` (external) | `aso-play-listing-writer` |
| **documentation writer** (new role, no card) | 0.8, 7, 11 | `writing-plans`, `doc-coauthoring` (external) | `slot-doc-writer` |
| **Skill author** (whoever lands this plan) | harness work | `create-skill`, `writing-skills`, `skill-creator` (external) | nothing |

Notes:

- `.cursor/agents/` holds 7 cards (`generator`, `planner`, `evaluator`, `play-auditor`,
  `android-debugger`, `scout`, `money-owner`); `harness/roles/` holds 5 (`builder`, `verifier`,
  `critic`, `scout`, `money-owner`). The ASO and documentation roles have **no card** today.
- The worker channels (Codex, Copilot CLI) are not separate roles: they run the same cards through
  `scripts/{codex,copilot}-run.mjs` (`harness/dual-agent.md` § "Role cards").

---

## 7. Governance and rollout

### 7.1 Documents and rules to update so a skill is not forgotten

| File | Change | Why |
|---|---|---|
| `AGENTS.md` § "Agent model" (≈ line 215) | Name the skill-loading duty per role, and add the role matrix of § 6 as the reference | It already states the worker loop; today nothing says which skill a worker must read |
| `AGENTS.md` § "Layout" (≈ line 540) | List `.cursor/skills/` and `.agents/skills/` with what belongs in each | Only `.agents/skills/` is listed now (`AGENTS.md:547`) |
| `harness/roles/*.md` (5 cards) | Add a "Which skills it reads" table beside "Which rules bind this role" | The cards are the canonical role contract |
| `harness/dual-agent.md` § "Role cards" | Add the mandatory skill per Build/Store/Verify row | A worker brief is generated from this |
| `.cursor/rules/parallel-execution.mdc` § "What to dispatch, by stage" | Add the skills column; the dispatch brief must name them | A subagent never sees this conversation, so a skill it is not told to read is a skill it cannot read |
| `.cursor/rules/grounded-claims.mdc` § "Where this is dispatched from" | Add "the brief names the mandatory skills" | Same reason as above |
| `harness/README.md` | Point at this plan and the skill roots | The harness index |
| `scripts/core/harness.mjs` | Add a `harness.skills` check: every skill named in the role matrix exists on disk, and every local `SKILL.md` has a `name` and a `description` | This is the only mechanism that makes the matrix more than prose; it also catches drift finding 4 (the missing description) automatically |

### 7.2 Rollout order

| Phase | Work | Consent |
|---|---|---|
| A | Read and use the existing 71 skills per § 6; no file changes | **Safe now** — read-only |
| B | Fix the drift: `android-compose-slot` (Nav3, no dynamic colour), `play-store-listing` (born-multilingual), `play-compliance` (add a description), `codex-peer-agent` (durable runner), and add the missing `android-official` licence text | **Needs the owner's consent** — editing skills |
| C | Write the 6 BarStock skills (§ 5.1) and prove each done criterion on the slot | Needs consent; touches skills only, never app code from this plan |
| D | Write the 10 Dark Factory-wide skills (§ 5.2), starting with the three that are already defects in the slot: Room migration, one-time billing, QR scanning | Needs consent |
| E | Vendor the adopted external skills with their licence text and a provenance row (Apache-2.0 and MIT sources only, per § 3) | Needs consent; licence text must be committed |
| F | Wire the matrix into the files of § 7.1 and add the `harness.skills` check | Needs consent; a rule/check change |
| G | Add the ASO and documentation writer agent cards via `create-subagent` | Needs consent; `.cursor/agents/` is configuration |

Nothing in this plan starts a Gradle build, touches signing, or moves a git ref.

---

## 8. Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| There are 71 local `SKILL.md` files: 19 + 25 + 27 | MEASURED | `Glob **/SKILL.md` over `.cursor/skills` → 19 files; over `.agents/skills` → 25; over `C:\Users\vsobo\.cursor\skills-cursor` → 27 |
| Every local skill's name and description was read from its frontmatter | MEASURED | `Grep "^(name|description):"` over each root; `.cursor/skills/android-compose-slot/SKILL.md:2-3` and its 17 siblings |
| `play-compliance` has no parsable name/description frontmatter | MEASURED | The same `Grep` returns 18 of 19 `.cursor/skills` files; `play-compliance/SKILL.md` is absent |
| A skill without a description is unlikely to be selected automatically | ON RECORD | `https://cursor.com/docs/skills` § "Frontmatter fields" (checked 2026-12-11) |
| `android-compose-slot` says "Navigation Compose" | MEASURED | `.cursor/skills/android-compose-slot/SKILL.md:14` |
| `android-compose-slot` treats dynamic colour as optional | MEASURED | `.cursor/skills/android-compose-slot/SKILL.md:39` |
| `play-store-listing` says to add `ru` only when the idea is Russian-first | MEASURED | `.cursor/skills/play-store-listing/SKILL.md:27` |
| The vendored `android-official` skills declare a `LICENSE.txt` that is not in the tree | MEASURED | 10 `license: Complete terms in LICENSE.txt` declarations under `.agents/skills/android-official/**/SKILL.md` (e.g. `play-play-policy-insights/SKILL.md:4`); `Glob **/LICENSE*` there → 0 files. The tree was consolidated into `.cursor/skills/vendor/android/` on 2026-12-12, where each skill carries its LICENSE |
| `android/skills` is Apache-2.0 | MEASURED | `https://raw.githubusercontent.com/android/skills/main/LICENSE.txt` (read 2026-12-11) |
| `RevenueCat/play-billing-skills` is Apache-2.0 and holds 45 billing recipes | MEASURED | `https://raw.githubusercontent.com/revenuecat/play-billing-skills/main/LICENSE` ("Copyright 2026 RevenueCat, Inc."); README at `https://github.com/revenuecat/play-billing-skills` (2026-12-11) |
| `noloman/Android-AI-skills` is MIT | MEASURED | `https://raw.githubusercontent.com/noloman/Android-AI-skills/main/LICENSE` (read 2026-12-11) |
| `GuillemRoca/agent-skills-android` is MIT and holds 30 skills | MEASURED | `https://raw.githubusercontent.com/GuillemRoca/agent-skills-android/main/LICENSE` ("Copyright (c) 2026 Guillem Roca"); README (2026-12-11) |
| `marketingskills`' ASO skill is MIT | MEASURED | `https://raw.githubusercontent.com/coreyhaines31/marketingskills/main/LICENSE` ("Copyright (c) 2025 Corey Haines") |
| `anthropics/skills` holds 19 skill folders and many are Apache-2.0 | MEASURED | `https://api.github.com/repos/anthropics/skills/contents/skills`; README at `https://raw.githubusercontent.com/anthropics/skills/main/README.md` ("Many skills in this repo are open source (Apache 2.0)") |
| `awesome-copilot` holds at least 474 skill directories | MEASURED | `https://api.github.com/repos/github/awesome-copilot/contents/skills` → 474+ `"name"` entries |
| `awesome-copilot`'s licence | UNVERIFIED | Not fetched; `https://github.com/github/awesome-copilot/blob/main/LICENSE` would decide it |
| `tahacan3/claude-android-skill`'s licence and contents | UNVERIFIED | Repo page opened with no licence shown; `https://github.com/tahacan3/claude-android-skill` would decide it |
| `Meet-Miyani/compose-skill`, `agskills.dev`, `skills.sh`, `playconsolecli.com`, `gplay.sh`, `docs.cursor.com` | UNVERIFIED | Not opened; the exact URLs are listed in § 2.2 |
| BarStock declares CameraX and bundled ML Kit barcode dependencies | MEASURED | `apps/2026-10-26-barstock/app/build.gradle.kts` dependencies block: `libs.androidx.camera.*` at `:196-198`, `libs.mlkit.barcode.scanning` at `:199` |
| No scanner code exists in the slot yet; only the QR encoder | MEASURED | `Grep "BarcodeScanner|PreviewView|ProcessCameraProvider|ImageCapture|BarcodeScanning"` over `app/src` → no files; `domain/report/QrEncoder.kt:75` is `object QrEncoder` |
| The slot has 15 unit test files and 1 instrumentation test, none for the solver/kerf/planning code | MEASURED | `Glob app/src/test/**/*.kt` → 15; `Glob app/src/androidTest/**/*.kt` → `ui/home/HomeScreenTest.kt`; `Glob app/src/test/**/domain/**/*.kt` → 6, none under `domain/planning/` |
| The Room schema-export/`MigrationTestHelper` wiring exists but no migration test does | MEASURED | `app/build.gradle.kts:145` (`getByName("androidTest").assets.directories.add("$projectDir/schemas")`) and `:159` (`room.schemaLocation`); only one `androidTest` file on disk |
| All 13 BarStock promises are still `deferred` | MEASURED | `apps/2026-10-26-barstock/differentiators.json` — 13 claims, every `"status": "deferred"` |
| BarStock enables only the `billing` capability | MEASURED | `apps/2026-10-26-barstock/capabilities.json` (`"enabled": ["billing"]`) |
| BarStock's plan is `purchase_led_single_unlock` at $19.99 with 90-day / 500-install / $500 kill criteria | MEASURED | `apps/2026-10-26-barstock/economics.json` (`archetype`, `priceUsd`, `killCriteria`) |
| The Dark Factory's worker ladder is Codex → Copilot CLI → generator → orchestrator | ON RECORD | `harness/dual-agent.md:96` |
| The Dark Factory runs 5 role cards and 7 `.cursor/agents` cards | MEASURED | `Glob harness/roles/*.md` → 5; `Glob .cursor/agents/*.md` → 7 |
| The role matrix and gap list are a recommendation, not a measured market fact | INFERRED | They follow from the inventory rows above; no skill's value has been measured in a run |
| Adopting an external skill would improve the slot's outcome | UNVERIFIED | No controlled trial exists; the first check would be a run of the adopted skill against `node scripts/verify.mjs --slot barstock` and a before/after finding count |
