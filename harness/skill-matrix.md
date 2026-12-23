# Skill matrix: which skills each stage must load

PlayKiln is a **Dark Factory**; the checkpoint stages in this matrix (rows 2 and 12) are temporary
**debug checkpoints** kept while the process is tuned, to be removed when self-sufficient.

Status: **wiring document**. This file is the single source of truth mapping
`pipeline stage → role → mandatory skills → optional skills → the artifact that proves the stage
used them → the check that exists → the check that should exist`. It edits no command, rule, role
card or script; the wiring into those files is a separate change.

Owner's instruction (2026-12-12): every needed skill must be considered at its own stage of the
`/forge` → `/ship` → `/release` chain. The Dark Factory's skills exist on disk, but nothing in the
pipeline reads them today, so a stage can run without the skill it needs.

## How to read this file

- **`exists`** means a `SKILL.md` with that `name:` is on disk under `.cursor/skills/**` or
  `.agents/skills/**` at the time this file was written.
- **`(planned)`** means the skill is named by `harness/agent-team-plan.md` § 5 or by the owner's
  2026-12-12 instruction but is **not on disk yet**. The exact planned name is used, never an
  invented one.
- Skill names are the `name:` values from each `SKILL.md` frontmatter, not directory names
  (e.g. the directory `performance-r8-analyzer` is the skill `r8-analyzer`).
- A stage's **mandatory** list means *read before the role's first action*, not *available*.
- `harness/roles/` holds 5 cards (`builder`, `verifier`, `critic`, `scout`, `money-owner`);
  `.cursor/agents/` holds 7 (`generator`, `planner`, `evaluator`, `play-auditor`,
  `android-debugger`, `scout`, `money-owner`). Roles with no card are marked **no card yet**.

### Inventory snapshot (measured when this file was written)

| Root | Count | Notes |
|---|---:|---|
| `.cursor/skills/*/SKILL.md` | 21 | includes `android-room-schema-and-migration` and `play-billing-one-time-unlock`, added this hour |
| `.cursor/skills/vendor/**/SKILL.md` | 6 | `android-compose-design`, `android-testing-best-practices`, `android-accessibility`, `compose-best-practices`, `premium-frontend-ui`, `anti-ui-slop` |
| `.agents/skills/**/SKILL.md` | 25 | 10 `android-official` + 15 superpowers workflow skills |
| **Repo-local total** | **52** | the machine-level `skills-cursor` root is outside the repository and not counted here |

Two planned names have alternate spellings across the inputs: the plan says
`aso-play-listing-writer` and `play-signing-aab-runbook`, while the owner's 2026-12-12 list says
`aso-and-listing` and `play-signing-runbook`. This file uses the **plan's** names as authoritative
until a skill lands; when one does, its real `name:` replaces the planned one here and in the check.

## The matrix

| # | STAGE | ROLE CARD | MANDATORY SKILLS (read before work) | OPTIONAL | PROOF THE STAGE LOADED THEM | EXISTING CHECK | GAP CHECK |
|---:|---|---|---|---|---|---|---|
| 1 | **Recon / proposal** — `/forge` step A, `/ship` step 1; AGENTS stages 0, 0.5, 0.6, 0.7 | `scout` (`.cursor/agents/scout.md`, `harness/roles/scout.md`); `money-owner` (`.cursor/agents/money-owner.md`, `harness/roles/money-owner.md`) | scout: `brainstorming`, `writing-plans`, `context-layers` · money-owner: `context-layers`, `play-billing-one-time-unlock` (only when the proposed archetype is a purchase) | `openspec-explore`, `ralph-loop` | the dispatch brief (skill line), `docs/ideation/<date>-<topic>.md`, `docs/ideation/plans/<slug>.{economics,differentiators,naming}.json`, the claim ledger in the worker report | `ideas.*` (`ideas.orphanPlans`, `ideas.capabilities`), `check-economics`, `check-differentiators`, `check-naming` | `harness.skills` (planned): no check reads a brief, so nothing proves the scout was told to read `brainstorming` |
| 2 | **Checkpoint 1** *(temporary debug checkpoint — Dark Factory tuning; removed when self-sufficient)* — the owner approves the plan and price | orchestrator (main chat) + owner | none beyond the orchestrator's own `context-layers`, `dual-agent-peers` | — | the conversation only; **no artifact by design** | none, and none should exist: a human decision is not machine-checkable | none: a check here would be a check on the owner, not on the Dark Factory |
| 3 | **Spec + scaffold** — `openspec-propose`, `new-slot.mjs`; AGENTS stage 0.8 | `planner` (`.cursor/agents/planner.md`), read-only; the orchestrator writes the file | `openspec-propose`, `writing-plans`, `openspec-apply-change`, `slot-doc-writer` (planned) | `openspec-explore`, `openspec-update-change`, `openspec-archive-change` | `openspec/changes/app-<slug>/{proposal.md,tasks.md,specs/**/spec.md}`; `new-slot.mjs` refusal names the expected path | `slot.spec` (`checkSpec`), `specFixtures`, the scaffold's pre-creation refusal | `harness.skills` (planned): `slot.spec` proves a change exists, not that `openspec-propose` was used to write it |
| 4 | **Implementation** — `/ship` step 3; AGENTS stage 3 | `generator` (`.cursor/agents/generator.md`), `builder` (`harness/roles/builder.md`); Codex/Copilot workers run the same card | `android-compose-slot`, `android-architecture`, `compose-quality`, `test-driven-development`, `executing-plans`, `subagent-brief-authoring` (planned, orchestrator side) | `compose-best-practices`, `ralph-loop`, `android-compose-design` | the worker brief under `.kiln/prompts/`, the diff, the claim ledger; `differentiators.json` proofs resolving to real symbols | `policy` (`slot.differentiators`), `ui`, `project`, `build` groups | `harness.skills` (planned): nothing asserts the brief named a single skill |
| 5 | **UI work** — screens, theme, components | `generator` / `builder` | `compose-quality`, `android-compose-slot`, `adaptive`, `navigation-3`, `edge-to-edge`, `android-accessibility`, `anti-ui-slop`, `premium-frontend-ui` | `android-compose-design`, `compose-best-practices`, `testing-setup` | `store/studio.json`, `ui/theme/Color.kt`, `file:line` findings from the `ui` group, later the captured screenshots | `ui` group (`uiux.*`, `settings.*`, `localization.*`), `palette` group, `icon` group | none for the shape (the sensors gate what the skills teach); `harness.skills` (planned) for the brief |
| 6 | **Domain math / optimizer work** — the app's own subject | `generator` / `builder`, then `verifier` | `test-driven-development`, `android-architecture`, `barstock-optimizer` (planned) | `systematic-debugging` | the property/unit test that encodes the arithmetic, and the promise proof that names it | `run-slot-tests.mjs` (STALE is not PASS), `slot.differentiators` | no skill exists for the domain core; a solver skill is the plan's own gap (§ 5.1) |
| 7 | **Data / Room work** | `generator` / `builder` | `android-room-schema-and-migration` | `android-testing-best-practices` | `app/schemas/**` committed, the migration test, and the absence of `fallbackToDestructiveMigration` | none specific: `run-slot-tests.mjs` only runs what exists | `room.schema` (proposed): nothing checks that a schema is exported, committed, or that destructive fallback is absent |
| 8 | **Billing work** | `generator` / `builder`, then `play-auditor` | `play-billing-one-time-unlock` | `play-compliance` | `capabilities.json` enabling `billing`, the entitlement test, the purchase flow observed on a licence-tester device | `check-economics` (capability pairing), `build.fragmentConstraint`, `deps.artifact` | no check for the acknowledge window or a second `BillingClient`; `harness.skills` (planned) for the brief |
| 9 | **Camera / QR work** | `generator` / `builder` | `camerax-mlkit-qr-scan` (planned) | `android-intent-security` | a scan test on the device, the CAMERA rationale and denial path | `manifest` group (permissions), `policy` | the skill does not exist yet; nothing checks the bundled (offline) model is the one used |
| 10 | **Tests** | `generator` writes, `verifier` reproduces | `test-driven-development`, `verification-before-completion`, `android-testing-best-practices`, `testing-setup` | `requesting-code-review` | `app/build/test-results/**` XML, `run-slot-tests.mjs --rerun` stdout, the `/eval` rubric row 5 | `run-slot-tests.mjs` (STALE detection), `/eval` rubric | `harness.skills` (planned): the tests exist or not, but the brief that asked for them is unread |
| 11 | **On-device run** — `/ui-verify`, AGENTS stage 4 | `verifier` (`harness/roles/verifier.md`, run as `evaluator` in `.cursor/agents/evaluator.md`); `android-debugger` (`.cursor/agents/android-debugger.md`) | `verification-before-completion`, `device-verification-record` (planned), `android-cli`, `run-playkiln`, `systematic-debugging` | `ralph-loop`, `diagnosing-superpowers` | `apps/<slot>/device-verification.json` (serial, artifact sha256/`buildDigest`, ≥3 observations) | `slot.device` (`deviceChecks`, `deviceFixtures`) | `slot.device`'s stated limit: it proves a record exists and agrees with the artifact, not that the taps happened |
| 12 | **Checkpoint 1.5** *(temporary debug checkpoint — Dark Factory tuning; removed when self-sufficient)* — the owner approves the product | orchestrator + owner | `verification-before-completion` (for the handoff report) | — | `apps/<slot>/release-approval.json` recorded by `approve-release.mjs --note "<owner words>"` | `approve-release.mjs --check`, the build-input and pack digests | none: whether the owner's words are his cannot be checked (the record's `approvedBy` is a constant) |
| 13 | **Release build + signing** — `/release` steps 1 and 4; AGENTS stage 6 | `play-auditor` (`.cursor/agents/play-auditor.md`), `android-debugger` | `play-signing-aab-runbook` (planned), `play-compliance`, `play-policy-insights`, `r8-analyzer` | `android-intent-security`, `agp-9-upgrade` | `dist/release-manifest.json` (artifacts, signing fingerprint, commit), `store/provenance.json` | `build` group (`deps.artifact`, `build.fragmentConstraint`), `apk`, `manifest`, `assets`; `prepare-release.mjs` refuses a below-floor bundle | `harness.skills` (planned): the artifact is gated, the runbook that produced it is not |
| 14 | **Store pack + ASO** — `/release` step 2; AGENTS stage 7 | ASO writer (**no card yet**) | `play-store-listing`, `aso-play-listing-writer` (planned), `slot-doc-writer` (planned) | `play-compliance` | `store/listing.json`/`listing.md`, `store/assets/**`, `store/provenance.json` | `assets` group (pack limits), `slot.naming` (title caps and agreement), `python scripts/store/validate.py` | no ASO audit check: the caps are measured, the copy's quality and truthfulness are not |
| 15 | **Submission / publish** — `/release` step 5; AGENTS stage 10 | `play-auditor` + orchestrator | `play-compliance`, `play-policy-insights`, `play-store-listing` | `android-intent-security` | the Console state, the walk of `docs/play-console-checklist.md`, the two recorded approvals | `release-approval` gate, `play-upload.mjs` refusal, `harness.publishAssists` | none: the console validates its own forms; `harness.skills` (planned) cannot see a browser session |
| 16 | **Post-ship outcomes** — AGENTS stage 11 | `money-owner` | `context-layers` | — | `apps/<slot>/store/outcomes.json` (dated readings with `source`) | `check-outcomes` (`ON-TRACK`/`TOO-EARLY`/`NO-DATA`/`MISSED`), `scripts/lib/outcomes.mjs` | no skill for reading console numbers exists; the plan names this gap ("a slot-economics reading skill — none exists") |
| 17 | **Standalone ASO audit** (`/aso-audit`) | **no card yet** | `aso-play-listing-writer` (planned) | `play-store-listing` | none today: the command itself does not exist under `.cursor/commands/` | none | the command, the skill and any audit artifact are all missing; this row is the plan's § 5.2 ASO gap |
| 18 | **Harness self-improvement** — `/improve-harness`, `/diagnose` | `critic` (`harness/roles/critic.md`) + orchestrator | `kiln-improve`, `writing-skills`, `verify-sensor-authoring` (planned), `systematic-debugging` | `create-skill`, `writing-plans`, `diagnosing-superpowers`, `review-bugbot`, `review-security` | a `harness/lessons.md` entry (symptom → root cause → fix class) plus a new inline fixture in `scripts/core/*.mjs` that fails on the old behaviour | `harness.rules`, `harness.groundedClaims`, `harnessFixtures`, `rulesFixtures` | `harness.skills` (planned) is exactly what this row builds: the matrix itself is unread today |

**Row count: 18.**

## How it is enforced

Three layers, each doing a different job. None of them can do another's.

1. **The dispatch brief names the skills.** A subagent never sees the orchestrator's conversation
   (`.cursor/rules/parallel-execution.mdc`: the brief is the only place scope is communicated), so
   a skill the brief does not name is a skill the worker cannot read. Every brief for a stage above
   carries one line per mandatory skill, and the same brief states the grounded-claims duty
   (`grounded-claims.mdc`) so the worker's report ends with a claim ledger. The authoring skill for
   this is `subagent-brief-authoring` (planned).
2. **`harness.skills` validates the names.** A parallel worker is adding it to
   `scripts/core/skills.mjs`: it reads this matrix, resolves every skill it names against the
   `name:` values on disk, and fails when a named skill does not exist, when a local `SKILL.md` has
   no `name` or `description`, or when a matrix row names a skill that was deleted. A planned name
   passes only while it is explicitly marked `(planned)` in this file. That is what stops the
   matrix from becoming prose: a rename or a deletion becomes a red row, and a stage cannot
   silently reference a skill nobody can read.
3. **The per-slot sensors already gate the shape a UI skill teaches.** `uiux.*`, `settings.*` and
   `localization.*` in the `ui` group, and `palette`/`icon`, print `file:line` findings for the
   things `compose-quality`, `adaptive`, `navigation-3`, `edge-to-edge` and `android-accessibility`
   teach. The skill is how a builder learns it; the sensor is how the Dark Factory knows it happened.
   That split is the matrix's whole premise: skills teach, checks judge.
   One precedence rule for conflicting guidance: a vendored skill is advice, the official Android
   skill and `AGENTS.md` are the authority. Where they disagree the official text wins and the
   vendored one is read only for what it adds - e.g. Google's adaptive skill says *do not use*
   `ListDetailPaneScaffold` while the vendored Compose skill still recommends it, so the window
   size class table is taken from the latter and the scaffold advice from the former.

## Rollout

| What | In place now | What this change wires |
|---|---|---|
| **This matrix** | written: 18 stage rows, inventory snapshot | the single source `harness.skills` reads |
| **`harness.skills`** | not on disk: `scripts/core/skills.mjs` does not exist and `scripts/core/harness.mjs` has no skill check | a new check in `scripts/core/index.mjs`'s `invariants` group, with inline fixtures |
| **Commands** (`.cursor/commands/`) | 15 files; only `ship.md` names a skill (`pge-harness`, `subagent-driven-development`) | a "Skills this stage loads" line in `forge.md`, `ship.md`, `release.md`, `eval.md`, `review.md`, `ui-verify.md`, `improve-harness.md`, `diagnose.md` |
| **Role cards** (`harness/roles/`, `.cursor/agents/`) | 12 cards list the rules that bind them, no skills | a "Which skills it reads" table beside "Which rules bind this role" |
| **`AGENTS.md`** | § "Agent model" describes the worker loop; no skill-loading duty | one pointer to this matrix from § "Agent model" and the Layout section |
| **Dispatch briefs** | no template; each orchestrator writes its own | the skill line and the claim-ledger duty, via `subagent-brief-authoring` (planned) |
| **New skills** | 2 of the planned set landed today (`android-room-schema-and-migration`, `play-billing-one-time-unlock`) | the remaining planned names are rows 6, 9, 14, 17, 18 and 4; each flips from `(planned)` to `exists` when its `SKILL.md` lands |

## The honest limit

A matrix is a document, and a rule only a document asserts is a rule nobody follows
(`AGENTS.md`, self-learning loop). `harness.skills` can prove that every skill named here exists and
is well-formed; it cannot prove that a worker read one. Nothing in this repository observes a
worker's reading, so "the stage used its skills" is evidenced by the brief that named them and the
artifact they shaped, never by a sensor. What the matrix removes is the *unnoticed* omission: the
stage that ran with no skill named at all, which today leaves no trace anywhere.

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| 52 repo-local `SKILL.md` files exist: 21 + 6 + 25 | MEASURED | `Glob .cursor/skills/*/SKILL.md` → 21; `Glob .cursor/skills/vendor/**/SKILL.md` → 6; `Glob .agents/skills/**/SKILL.md` → 25 |
| `android-room-schema-and-migration` and `play-billing-one-time-unlock` exist now | MEASURED | `.cursor/skills/android-room-schema-and-migration/SKILL.md:2`, `.cursor/skills/play-billing-one-time-unlock/SKILL.md:2` |
| The remaining planned skills are not on disk | MEASURED | `Grep "^name:"` over `.cursor/skills/**` and `.agents/skills/**` returns 52 names, none of which is `camerax-mlkit-qr-scan`, `aso-play-listing-writer`, `subagent-brief-authoring`, `verify-sensor-authoring`, `slot-doc-writer`, `device-verification-record`, `play-signing-aab-runbook`, `barstock-optimizer` or `barstock-inventory-ledger` |
| `harness.skills` does not exist yet | MEASURED | `Glob scripts/core/skills.mjs` → 0 files; `Grep skill scripts/core/harness.mjs` → no matches |
| There is no `/aso-audit` command | MEASURED | `Glob .cursor/commands/*.md` → 15 files: forge, ship, kiln-status, eval, diagnose, ui-verify, review, improve-harness, release, opsx-propose, opsx-archive, opsx-sync, opsx-update, opsx-apply, opsx-explore |
| `harness/roles/` holds 5 cards and `.cursor/agents/` holds 7 | MEASURED | `Glob harness/roles/*.md` → 5; `Glob .cursor/agents/*.md` → 7 |
| The registry's check groups are `invariants`, `assets`, `icon`, `palette`, `apk`, `build`, `manifest`, `policy`, `project`, `ui` | MEASURED | `scripts/core/index.mjs` `CHECKS` (ids at `:104`–`:240`) |
| The role matrix drafted earlier is at plan § 6 | ON RECORD | `harness/agent-team-plan.md:270` (heading `## 6. Role matrix`) |
| A subagent does not see the orchestrator's conversation, so the brief must carry scope | ON RECORD | `.cursor/rules/parallel-execution.mdc:56` |
| Every dispatch brief must name the grounded-claims duty and require a claim ledger | ON RECORD | `.cursor/rules/parallel-execution.mdc:73` |
| `play-compliance` now has a parsable `description` (the plan recorded it missing) | MEASURED | `.cursor/skills/play-compliance/SKILL.md:3` |
| The per-slot UI sensors gate what the UI skills teach | MEASURED | `scripts/core/index.mjs` `ui` group (`uiuxChecks`, `settingsChecks`, `localizationChecks`), `palette` group |
| The two alternate planned spellings (`aso-and-listing`, `play-signing-runbook`) come from the owner's list, not the plan | MEASURED | owner instruction 2026-12-12 (this conversation) vs `harness/agent-team-plan.md` § 5.2 |
| Naming the skills in briefs will stop a stage running without its skill | INFERRED | follows from the rows above: the brief is the only channel to a subagent, and today no brief field exists for it |
| `harness.skills` will land in `scripts/core/skills.mjs` this hour | UNVERIFIED | another worker owns it; the deciding observation is `Glob scripts/core/skills.mjs` returning a file, run after that worker reports |
