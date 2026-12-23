# HARNESS.md — the one-file map of PlayKiln's agent harness

PlayKiln is a **Dark Factory** — an autonomous Android / Google Play app Dark Factory whose loop runs
recon → plan → spec → slot → implementation → tests/device verification → signed release + store
pack → `/eval` → Play Console publish → post-ship outcomes/lessons, with the autonomous contour
(`scripts/run-autonomy.mjs` + `harness/autonomy/`) as the no-chat-in-the-loop part. The human stop
points in this map are temporary **debug checkpoints** kept while the process is tuned.

The Dark Factory's agent runtime, read from the tree on 2026-12-12. Every path below is real;
the anatomy in §1 is the audit document's, the rest is measured here.

## 1. What a coding-agent harness is

The anatomy, from `docs/research/2026-12-12-agentic-factory-harness-audit.md`:

- **Instructions / rules** — the contract an agent reads before acting (`AGENTS.md` is the L1 one; `.cursor/rules/*.mdc` the scoped detail).
- **Tools** — the verbs an agent can use: shell, file edit, search, MCP servers, browser, device control.
- **Sandboxing** — what a spawned process may touch: writable paths, temp dirs, credentials, the phone (audit §2, SWE-bench's reproducible evaluator).
- **Context isolation and subagent dispatch** — a subagent "runs in its own context window" and "doesn't see your conversation history" (audit §1, quoting Claude Code's docs).
- **Verification loops** — gates with known-verdict fixtures, so a sensor that stopped failing is visible (audit §2, §4).
- **Evaluation** — an independent grade of the output against a fixed rubric or task set (audit §4; Anthropic's evaluator-optimizer pattern).
- **Memory / self-learning** — durable journals the next run reads, plus the ledger of measured facts (audit §3).
- **Observability** — what happened, traceable: worker ledgers, hook logs, claim ledgers.
- **Human checkpoints** — the decisions an agent may not take: approve the plan, approve the product, authorise publish.

## 2. How PlayKiln implements it

| Component | Where it lives | What it does | Verdict |
|---|---|---|---|
| Instructions | `AGENTS.md`, `MISSION.md`, `.cursor/rules/*.mdc` (33 rules, `harness.rules`) | L1 contract + scoped rules; `rulesFixtures` proves a rule without frontmatter fails | solid (budget thin: 74,210 bytes vs Codex's 32 KiB default, audit §2) |
| Commands | `.cursor/commands/*.md` (16: forge, ship, release, eval, review, ui-verify, diagnose, improve-harness, kiln-status, aso-audit, opsx-*) | the pipeline stages as callable prompts | solid |
| Tools | `.cursor/mcp.json`, `scripts/**`, `scripts/adb.mjs`, `.cursor/skills/**`, `.agents/skills/**` | shell, edit, search, MCP (DroidAgentKit, codex), device via adb, skills as on-demand knowledge | solid |
| Sandboxing | `scripts/lib/scratch.mjs` (only temp route), `scripts/lib/gradle.mjs` (only Gradle route), `.cursor/hooks/secret-guard.cjs`, `git-guard.cjs` | nothing writes to the system temp dir; one Gradle process per slot; secrets and git writes are guarded by hooks | solid |
| Context isolation | `Task` dispatch; `harness/roles/*.md` (5 cards); `.cursor/agents/*.md` (7); `.cursor/rules/parallel-execution.mdc` | the chat orchestrates, workers build; briefs are self-contained because a subagent sees nothing else | solid (plumbing thin: `.codex/agents/` is Markdown where Codex documents TOML, audit §1) |
| Subagent dispatch | `harness/skill-matrix.md` (18 stage rows), `scripts/codex-run.mjs`, `scripts/copilot-run.mjs`, `harness/autonomy/` | stage → role → skills; two worker channels with one shared ledger vocabulary | solid |
| Verification loops | `scripts/verify.mjs` → `scripts/core/index.mjs` (10 groups), `scripts/core/lib.mjs` (`UNVERIFIED` is never PASS) | every check carries inline fixtures of known verdict; one process, one report | solid |
| Evaluation | `.cursor/commands/eval.md` (7-criterion rubric, ship bar all ≥ 4), `harness/eval/` (5 seeded tasks; `runs/` holds only its README so far) | an independent Evaluator grades; never self-grades | thin: 5 tasks, one pipeline, no scored run recorded yet |
| Memory / self-learning | `harness/lessons.md`, `docs/research/measured-facts.json`, `harness/autonomy/memory/*.jsonl`, `docs/self-learning.md` | defect journal, fact ledger, autonomy memory | thin: the lesson journal is read, not gated (see §4) |
| Observability | `.kiln/` worker state, `scripts/lib/codex-ledger.mjs`, `scripts/watch-subagents.mjs`, claim ledgers | durable worker verdicts (DONE/FAILED/BLOCKED/LOST) and liveness | thin: a per-dispatch trace is still missing (audit ranked #9) |
| Debug checkpoints (temporary) | `scripts/approve-release.mjs` (`release-approval.json`), `.cursor/rules/release-gate.mdc` | the three pause points (checkpoint 1 plan, 1.5 product, 2 publish) are temporary debug features of the Dark Factory while the process is tuned; today they are recorded in the owner's words, never inferred | solid |

## 3. The loop, end to end

1. **Recon** → `docs/ideation/<date>-<topic>.md`, by `scripts/scan-market.mjs`, `scan-titles.mjs`, `scan-complaints.mjs`, `enrich-market.mjs` (rule: `.cursor/rules/ideation-gate.mdc`).
2. **Proposal** → the ideation doc plus `docs/ideation/plans/<slug>.economics.json`, `.differentiators.json`, `.naming.json`; validated by `scripts/check-economics.mjs`, `check-differentiators.mjs`, `check-naming.mjs`.
3. **Checkpoint 1 (temporary debug checkpoint)** → the owner approves the plan and price in his own words (no artifact by design; `harness/skill-matrix.md` row 2); a debug feature of the Dark Factory while tuning, to be removed when self-sufficient.
4. **Spec** → `openspec/changes/app-<slug>/{proposal.md,tasks.md,specs/**/spec.md}`, written with `openspec-propose`, checked by `openspec validate app-<slug>` (`slot.spec`).
5. **Scaffold** → `node scripts/new-slot.mjs --economics <plan> --differentiators <contract> --naming <contract> --spec app-<slug>`; it refuses before writing without all four.
6. **Build (workers)** → one `Task` per disjoint file list through `scripts/codex-run.mjs` / `scripts/copilot-run.mjs`; promises move `deferred` → `shipped|narrowed|dropped` in `differentiators.json`.
7. **Verify** → `node scripts/verify.mjs --slot <slug> --build` (10 groups) and `node scripts/run-slot-tests.mjs --slot <slug> --rerun` (a `STALE` is not a PASS).
8. **Eval** → `/eval`, the Evaluator's 7-criterion rubric; findings only, never a patch.
9. **Device run** → the debug APK on the A40 (`R58MB3SGZVL`), recorded in `apps/<slot>/device-verification.json`, read by `slot.device`.
10. **Checkpoint 1.5 (temporary debug checkpoint)** → the owner decides the product; `node scripts/approve-release.mjs --slot <slug> --note "<owner words>"`, bound to a digest of the build inputs; a debug feature of the Dark Factory while tuning, to be removed when self-sufficient.
11. **Release** → `node scripts/prepare-release.mjs --slot <slug>` (signing, APK/AAB, manifest), `python scripts/store/render.py --slot <slug>`, `node scripts/media-capture.mjs --slot <slug>`; each refuses without the approval.
12. **Publish** → checkpoint 2 (temporary debug checkpoint; a separate yes), then the agent walks `docs/play-publishing-playbook.md` §5.1 through `play-upload.mjs` and Play Console Publish.
13. **Earn / outcomes** → `apps/<slot>/store/outcomes.json` read by `node scripts/check-outcomes.mjs --slot <slug>` (ON-TRACK, TOO-EARLY, NO-DATA, MISSED); `node scripts/kiln-status.mjs --kill <slug> --reason "<why>"` records a kill.
14. **Lessons** → `harness/lessons.md` gains Symptom / Root cause / Fix class / Change made / Sensor; `harness/autonomy/memory/lessons.jsonl` carries the autonomous contour's own.
15. **Sensors** → the new regression check lands in `scripts/core/<module>.mjs` as an inline fixture, run by `scripts/verify.mjs`.
16. **Back to recon** → `docs/research/measured-facts.json` is re-dated by `facts.ledger` when a window elapses, and the next recon starts from what the last one measured.

## 4. Self-learning

Five journals, and what reads each one:

| Journal | What it holds | Read by |
|---|---|---|
| `docs/research/measured-facts.json` | every external rule with `verifiedAt`, `expiresAfterDays` and `enforcedBy` | `facts.ledger` in `scripts/verify.mjs` (`scripts/core/facts.mjs`): a named check that is gone is FAIL, an elapsed window is UNVERIFIED, a `null` enforcement is UNENFORCED, never a pass |
| `harness/lessons.md` | one entry per defect that cost the Dark Factory time, with its sensor | a reader, not a program: the gate that checked it was retired 2026-09-30 because it only proved a filename exists (`docs/self-learning.md`) |
| `harness/eval/` | 5 seeded tasks and the rubric; `runs/` is empty but for its README | the Evaluator by hand; `baseline.md` holds the seed scores |
| `harness/autonomy/memory/lessons.jsonl`, `decisions.jsonl` | the autonomous contour's accepted lessons and round decisions | `scripts/run-autonomy.mjs`, validated by `harness/autonomy/lib/autonomy.mjs` |
| `harness/lessons.md` + `docs/factory-checks.md` | the inventory of which sensor runs where | the builder, before repeating a mistake |

**The one honest limit:** a lesson becomes a sensor only when someone writes the check. `facts.ledger` can prove a named enforcement exists; nothing can prove a lesson was acted on, and the journal has no backstop against an entry whose sensor was deleted (`docs/self-learning.md` § "What the loop cannot do").

## 5. Script inventory

`scripts/` top level: **67 files** (64 `.mjs`/`.py` + 3 market-query `.json`). Reference counts below are `rg -l --hidden -F <name>` over the repo excluding `apps/`, `.kiln/`, `.git/` and the file itself, measured 2026-12-12. `docs/` here means a doc citation; `factory-checks` means `docs/factory-checks.md`.

| Script | Purpose (header) | Who calls it | Verdict |
|---|---|---|---|
| `adb.mjs` | the only route to adb from a Dark Factory process (sandboxed home) | **nothing** (0 refs) | **KEEP-WIRE** → `.cursor/rules/device-testing.mdc` |
| `approve-release.mjs` | record/inspect the owner's release approval | 35 refs (AGENTS.md, docs, kiln-status, render.py) | KEEP |
| `check-16k.py` | measure 16 KB page-size readiness from the artifact | 22 refs (AGENTS.md, docs, prepare-release) | KEEP |
| `check-adaptive-icon.py` | assert the mark survives the adaptive-icon masks | 16 refs (AGENTS.md, docs, test-icon-design) | KEEP |
| `check-annex-traceability.mjs` | every requirement citation in an OpenSpec coverage matrix resolves | 6 refs (docs/factory-checks) | KEEP |
| `check-client-secrets.mjs` | CLI for the client-side secret sensor | 23 refs (AGENTS.md, docs, kiln-status, test) | KEEP |
| `check-differentiators.mjs` | hard gate: every chosen reason delivered or dropped | 32 refs (AGENTS.md, docs, new-slot) | KEEP |
| `check-economics.mjs` | hard gate: the monetization plan matches capabilities | 51 refs (AGENTS.md, docs, new-slot, kiln-status) | KEEP |
| `check-in-app-policy.mjs` | CLI for the in-app privacy-policy sensor | 20 refs (AGENTS.md, docs, kiln-status) | KEEP |
| `check-locales.mjs` | is every offered language complete | 14 refs (AGENTS.md, docs, test-locale-dedup) | KEEP |
| `check-naming.mjs` | hard gate: the name is derived, legal, and the one shipped | 15 refs (AGENTS.md, docs, new-slot) | KEEP |
| `check-outcomes.mjs` | hard gate: measured outcome vs declared kill criteria | 36 refs (AGENTS.md, docs, kiln-status, tests) | KEEP |
| `check-ui-coverage.mjs` | every claimed operation has a control | 6 refs (docs/factory-core, core/policy) | KEEP |
| `codex-run.mjs` | the Codex worker runner | 26 refs (AGENTS.md, docs, harness, run-autonomy) | KEEP |
| `copilot-run.mjs` | the GitHub Copilot CLI worker runner | 13 refs (AGENTS.md, docs, harness, run-autonomy) | KEEP |
| `enrich-market.mjs` | turn the ratings screen into a competitive picture | 71 refs (AGENTS.md, docs, scan-plant-vertical) | KEEP |
| `harness-inventory.mjs` | print the agent-harness inventory so mirrors cannot drift | 7 refs (docs, harness/README) | KEEP |
| `kiln-status.mjs` | Dark Factory health and each slot's phase; `--kill` records a kill | 33 refs (package.json, AGENTS.md, docs, tests) | KEEP |
| `media-capture.mjs` | capture the store journey over ADB | 44 refs (AGENTS.md, docs, store scripts, tests) | KEEP |
| `new-slot.mjs` | create an isolated slot (refuses without 4 contracts) | 76 refs (package.json, AGENTS.md, docs, checkers) | KEEP |
| `play-upload.mjs` | upload a release through Play Developer API v3 | 20 refs (AGENTS.md, docs, sign-release, test) | KEEP |
| `prepare-release.mjs` | build, sign, verify, stage APK/AAB | 47 refs (package.json, AGENTS.md, docs, sign, upload) | KEEP |
| `publish-privacy.mjs` | give a slot a real public privacy-policy URL | 31 refs (docs, new-slot, store scripts) | KEEP |
| `run-autonomy.mjs` | orchestrate setup → writer → checker → gate rounds | 3 refs (AGENTS.md, FACTORY.md, harness/autonomy) | KEEP |
| `run-slot-tests.mjs` | sanctioned unit-test entry for one slot (STALE ≠ PASS) | 33 refs (AGENTS.md, docs, harness) | KEEP |
| `scan-ai-niches.mjs` | AI-utility niche screen | 4 refs (AGENTS.md, docs, scan-market) | KEEP |
| `scan-complaints.mjs` | what incumbents' users say is wrong | 57 refs (AGENTS.md, docs) | KEEP |
| `scan-market.mjs` | market screen over a query set | 62 refs (AGENTS.md, docs, scan-ai-niches) | KEEP |
| `scan-plant-vertical.mjs` | screen one vertical and enrich its top cards | 7 refs (AGENTS.md, docs, harness) | KEEP |
| `scan-titles.mjs` | print the result set so a human classifies it by job | 62 refs (AGENTS.md, docs) | KEEP |
| `setup-mcp.mjs` | write the MCP configuration | 4 refs (docs/factory-core, README_RU) | KEEP |
| `sign-release.mjs` | the keystore's location, alias and parameters; signing | 21 refs (AGENTS.md, docs, prepare-release, new-slot) | KEEP |
| `store-studio.py` | the composed store identity from `studio.json` | 19 refs (docs, visual-qa, render.py) | KEEP |
| `test-apk-provenance.mjs` | failure-injection tests for the APK provenance chain | 11 refs (AGENTS.md, docs, core/lib) | KEEP |
| `test-autonomy.mjs` | offline suite for the autonomous contour's rules | 1 ref (verify.mjs dispatches it) | KEEP |
| `test-capture-assertions.mjs` | tests for the capture's asserted readings | 5 refs (docs, media-capture) | KEEP |
| `test-capture-locale.mjs` | tests for the device-language guard | 5 refs (docs, harness) | KEEP |
| `test-capture-publish.mjs` | tests for transactional capture publication | 9 refs (AGENTS.md, docs, lib) | KEEP |
| `test-checklist-products.py` | regression for the billing console steps | 8 refs (docs, render.py, core/lib) | KEEP |
| `test-client-secrets.mjs` | offline suite for the secret detector | 9 refs (AGENTS.md, docs, check-client-secrets) | KEEP |
| `test-codex-signals.mjs` | tests for the Codex failure classifier | 8 refs (docs, core/lib) | KEEP |
| `test-copilot-signals.mjs` | tests for the Copilot provider seam and classifier | 2 refs (harness/lessons.md, core/budget.json) | KEEP |
| `test-icon-design.py` | regression for the icon design system and both renderers | 12 refs (docs, visual-qa, store-studio) | KEEP |
| `test-in-app-policy.mjs` | offline suite for the in-app policy sensor | 6 refs (docs, check-in-app-policy) | KEEP |
| `test-kill-path.mjs` | prove the kill path fires, refuses, and leaves the repo alone | 7 refs (docs, core/lib) | KEEP |
| `test-listing-reasons.py` | regression for the two authored reasons in listing.json | 2 refs (test-store-privacy, core/lib) | KEEP |
| `test-locale-dedup.mjs` | reproduce the translatable="false" leak | 8 refs (AGENTS.md, docs, test-stop-gate) | KEEP |
| `test-outcomes.mjs` | offline suite for the outcomes contract and gate | 10 refs (AGENTS.md, docs, check-outcomes) | KEEP |
| `test-pack-approval.mjs` | offline suite for the pack half of the approval | 7 refs (AGENTS.md, docs, core/lib) | KEEP |
| `test-play-reviews.mjs` | offline tests for the review-text sensor | 7 refs (AGENTS.md, docs) | KEEP |
| `test-play-scan.mjs` | offline tests for the Play search screen | 7 refs (docs, test-play-reviews) | KEEP |
| `test-release-notes.py` | regression for release-name and release-note fields | 9 refs (docs, test-stop-gate, test-checklist) | KEEP |
| `test-slot-lock.mjs` | tests for the per-slot lease | 9 refs (AGENTS.md, docs, core/lib) | KEEP |
| `test-stop-gate.mjs` | regression for the stop-gate hook | 5 refs (docs, core/lib) | KEEP |
| `test-store-privacy.py` | regression for the privacy-policy URL, seed, checks, verdict | **0 refs** | **KEEP-WIRE** → `docs/factory-checks.md` §4 |
| `test-store-provenance.py` | regression for the `store/provenance.json` trigger | 1 ref (core/budget.json) | KEEP |
| `test-store-release-tone.py` | regression for finished-product copy tone | 2 refs (docs/factory-checks, a dotdir) | KEEP |
| `test-store-studio-completeness.py` | failure-injection tests for the studio's all-or-nothing rule | 8 refs (AGENTS.md, docs, store-studio) | KEEP |
| `test-subagent-liveness.mjs` | regression for the subagent liveness sensor | 1 ref (core/budget.json) | KEEP |
| `test-visual-qa-discovery.py` | regression for the two slot assumptions visual-qa baked in | 7 refs (AGENTS.md, docs, test-stop-gate) | KEEP |
| `test-win-sandbox-path.mjs` | tests for sanitising the MSIX execution-alias PATH | 2 refs (docs/factory-checks, harness) | KEEP |
| `validate-play-scan.mjs` | validate the market-scan sensor against hand verdicts | 7 refs (docs, market-queries) | KEEP |
| `verify-play-scan-defects.mjs` | verify the reported defects in play-scan | 7 refs (docs, test-play-*) | KEEP |
| `verify-reviews-sensor.mjs` | verify the review sensor against live Play pages | 8 refs (AGENTS.md, docs, test-play-reviews) | KEEP |
| `verify.mjs` | the verification entry point: every check, one process | 129 refs (package.json, AGENTS.md, docs, core) | KEEP |
| `visual-qa.py` | independent visual QA report over the pack's pixels | 38 refs (AGENTS.md, docs, store-studio) | KEEP |
| `watch-subagents.mjs` | report whether dispatched subagents are still working | 2 refs (test-subagent-liveness, core/lib) | KEEP |
| `market-queries.json`, `market-queries-2026-09-24.json`, `market-queries-2026-09-26.json` | query sets for the market screen | read by scan-market / validate-play-scan | KEEP |

**RETIRED: none.** No top-level script met the retirement bar, so nothing was deleted.

The two zero-reference scripts, and why each was kept rather than deleted:

- `adb.mjs` is the intended route for `adb` from a sandboxed worker: a Codex/Copilot worker has no writable home, adb tries `\.android` at the drive root and dies with `Cannot mkdir '\.android': Permission denied` before it reaches the phone (its own header records W23/W25 on 2026-10-18). Nothing calls it yet, and `device-testing.mdc` never names it, so the working route is invisible. The one-line citation was added to `.cursor/rules/device-testing.mdc`.
- `test-store-privacy.py` is a real suite (it holds the three listing states: absent, placeholder, real) for `publish-privacy.mjs`, `render_documents.py` and `store/validate.py`, but a dead doc citation was its only reference and no live doc names it. It was not deleted, because deleting a working sensor to satisfy a reference count is the opposite of what the count is for. It is KEEP-WIRE for `docs/factory-checks.md` §4, which should list it beside the other store suites.

### The two support trees

- `scripts/core/` — **31 files**: 30 `.mjs` + `budget.json` (the size baselines). `index.mjs` registers **10 groups**: `invariants`, `assets`, `icon`, `palette`, `apk`, `build`, `manifest`, `policy`, `project`, `ui` (each with its legs, e.g. `uiux.insets`, `slot.spec`, `review.api`).
  Unregistered as a group but imported by registered checks: `arch.mjs` (`checkArch` in `policy`), `baseline.mjs` (applicability, in `ui`), `budget.mjs` (`recordFixtures` in `invariants`), `config.mjs` (`checkConfig` in `invariants`), `deps.mjs` (`depsChecks` in `build`), `journey.mjs` (`checkJourney` in `policy`), `lib.mjs` (the verdict vocabulary), `naming.mjs` (`namingChecks` in `policy`), `signing.mjs` (`checkSigningExample` in `invariants`), `skills.mjs` (`checkSkills` in `invariants`), `spec.mjs` (`checkSpec` in `policy`).
- `scripts/lib/` — **35 files**: shared modules the checks and the top-level scripts import (Gradle, scratch, namespaces, release approval, codex ledger, client secrets, …). None is a check; none runs alone.
