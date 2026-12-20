# Agentic factory harness audit

Scope: five questions, web evidence first, then PlayKiln's own tree (`d:\Python\PlayKiln`). Every source below was opened 2026-12-12 unless a publication date is given. Verdicts are MATCH, PARTIAL or GAP.

## 1. Multi-agent orchestration

**What the sources say.** Claude Code's docs: a subagent "runs in its own context window" and "starts with a fresh, isolated context window. It doesn't see your conversation history" (https://code.claude.com/docs/en/sub-agents, 2026-12-12). Its best-practices page lists when subagents pay off: parallel independent work, keeping long output out of the main conversation, and "getting a reviewer that hasn't seen how the code was written" (https://code.claude.com/docs/en/best-practices, 2026-12-12). The Academy lesson gives the reason: "The session that wrote the code isn't the best judge of it" (https://academy.claude.com/courses/introduction-to-subagents/using-subagents-effectively, 2026-12-12). Codex documents subagent workflows with per-role files under `.codex/agents/*.toml` and a PR-review example of three focused agents (https://learn.chatgpt.com/docs/agent-configuration/subagents, 2026-12-12). Anthropic's engineering writing names orchestrator-workers and evaluator-optimizer as the durable patterns (https://www.anthropic.com/engineering/building-effective-agents, opened 2026-12-12), and its multi-agent research system describes a lead agent delegating to parallel workers (https://www.anthropic.com/engineering/multi-agent-research-system, opened 2026-12-12). Google's ADK documents multi-agent composition primitives (https://google.github.io/adk-docs/agents/multi-agents/, opened 2026-12-12). SWE-agent and OpenHands describe the same agent-plus-environment shape (https://arxiv.org/abs/2405.15793, https://arxiv.org/abs/2407.16741, opened 2026-12-12). Devin and Aider were not opened in this pass; no claim is made about them.

**How PlayKiln does it.** Five channel-agnostic role cards under `harness/roles/` (builder, verifier, critic, scout, money-owner). `harness/skill-matrix.md` maps stage to role. `.cursor/rules/parallel-execution.mdc` makes the main chat an orchestrator that "does not build", and states that a subagent never sees the conversation. `/eval` is an independent Evaluator that "never self-grade"s against a 0–5 rubric with a ship bar of all ≥ 4 (`.cursor/commands/eval.md`).

**Verdict: MATCH** on the principle. **GAP** in the plumbing: the documented Codex role format is TOML, while every file under `.codex/agents/` is Markdown, and no `.codex/config.toml` exists.

**Smallest change.** Add `.codex/config.toml` and one TOML role mirroring an existing card, then observe it in `/subagents`; keep Markdown as the source only if the probe shows it loads.

## 2. Harness design for coding agents

**What the sources say.** SWE-bench's harness is a reproducible evaluator: layered base, environment and instance Docker images, patch application, test execution, and grading against `FAIL_TO_PASS` and `PASS_TO_PASS` lists (https://github.com/SWE-bench/SWE-bench/blob/main/docs/reference/harness.md and https://arxiv.org/html/2310.06770v3, 2026-12-12). Anthropic's harness-design research argues for context resets over compaction in long-running agent work (https://www.anthropic.com/research/harness-design-long-running-apps, published 2026-03-24, opened 2026-12-12). Codex documents hooks, subagents and instruction-file discovery as harness surfaces (https://learn.chatgpt.com/docs/agent-configuration/subagents).

**How PlayKiln does it.** `scripts/verify.mjs` is one entry point over `scripts/core/index.mjs`; every check carries inline fixtures with known verdicts; `scripts/core/lib.mjs` makes `UNVERIFIED` a first-class verdict that is never printed as PASS. `.cursor/hooks.json` wires seven hook events: sessionStart, preToolUse (secret-guard, parallel-guard), subagentStart, beforeShellExecution (git-guard), beforeMCPExecution (mcp-audit), afterFileEdit (ledger), stop (stop-gate). `scripts/lib/gradle.mjs` is the only Gradle route and `scripts/lib/scratch.mjs` the only temp-file route. Context isolation is the `Task` dispatch plus self-contained briefs.

**Verdict: MATCH** on verification, isolation, hooks and reproducibility. **GAP** on the instruction budget: `AGENTS.md` is 74,210 bytes across 874 lines, while Codex "stops adding files once the combined size reaches the limit defined by `project_doc_max_bytes` (32 KiB by default)" (https://learn.chatgpt.com/docs/agent-configuration/agents-md, 2026-12-12). The L1 contract alone is more than twice that, and no `.codex/config.toml` raises it.

**Smallest change.** Raise `project_doc_max_bytes` in `.codex/config.toml`, or split `AGENTS.md` into root plus nested files; then measure what Codex actually loads.

## 3. Spec-driven development and agent memory

**What the sources say.** Codex "reads `AGENTS.md` files before doing any work", layering global guidance with project-specific overrides (https://learn.chatgpt.com/docs/agent-configuration/agents-md, 2026-12-12). The AGENTS.md convention was donated to the Linux Foundation's Agentic AI Foundation (https://agents.md/ and https://www.linuxfoundation.org/press/linux-foundation-announces-the-formation-of-the-agentic-ai-foundation, opened 2026-12-12). Spec-driven tooling puts a change proposal and tasks before code (https://raw.githubusercontent.com/github/spec-kit/main/README.md and https://raw.githubusercontent.com/Fission-AI/OpenSpec/main/README.md, opened 2026-12-12). Claude Code keeps memory in CLAUDE.md files, with an auto-memory variant that it writes itself (https://code.claude.com/docs/en/memory, opened 2026-12-12).

**How PlayKiln does it.** `AGENTS.md` is the L1 contract. Every slot is born inside an OpenSpec change at `openspec/changes/app-<slug>/` with a proposal, tasks and a delta spec, and `scripts/new-slot.mjs` refuses before `mkdirSync` without one (`.cursor/rules/spec-first.mdc`; `slot.spec`). Memory is written, not inferred: `harness/lessons.md`, `docs/research/measured-facts.json` read by `facts.ledger`, and `docs/self-learning.md`.

**Verdict: MATCH** on spec-first and on explicit memory. **PARTIAL** on what actually loads: the convention is followed, but the file exceeds the default Codex budget, so guidance may be truncated exactly where the newest text sits.

**Smallest change.** None beyond section 2; keep one source of truth and make the loaded size measurable.

## 4. Quality gates in agentic pipelines

**What the sources say.** Claude Code's `/code-review` "runs as a background subagent with its own context window" and reports findings without the authoring history (https://code.claude.com/docs/en/code-review-local, 2026-12-12). The best-practices page warns that "a reviewer that's asked to find problems will always find something", and recommends reviewing against the spec instead (https://code.claude.com/docs/en/best-practices, 2026-12-12). SWE-bench counts a task solved only when every FAIL_TO_PASS and PASS_TO_PASS test passes (https://arxiv.org/html/2310.06770v3). Codex's review rules are guidance, and OpenAI states they "don't replace tests, branch protections, or required approvals" (https://learn.chatgpt.com/docs/third-party/github, 2026-12-12).

**How PlayKiln does it.** Objective gates are deep: `verify.mjs` groups (invariants, assets, icon, palette, apk, build, manifest, policy, project, ui), an independent `/eval` on a fixed rubric, `harness/roles/critic.md`, and on-device records at `apps/<slot>/device-verification.json`, present in 6 of 11 slots. Newer slots carry Compose `androidTest` journeys (for example `apps/2026-10-26-barstock/app/src/androidTest/java/com/gexetr/barstock/ui/home/HomeScreenTest.kt`), but `scripts/core/` has no check that requires one. A repo-wide search for "golden set", "eval set" or "regression eval" returns no file. `maestro` is named only in `.cursor/commands/ui-verify.md`, and no Maestro flow exists. `media-capture.mjs`, the one automated journey replay, requires the release approval and runs only in phase 2 (`.cursor/rules/release-gate.mdc`).

**Verdict: GAP**, and it is the one that matches the owner's report: apps shipped unusable while every gate was green. The gates measure form (build, pack, palette, presence of an API) and none measure whether the primary user journey can be completed.

**Smallest change.** A `ui.journey` check in `scripts/core/` that fails a slot with no executable primary-journey test, plus one Compose UI test or Maestro flow per slot, run on the A40 and recorded in `device-verification.json`. Ranked first because it is the only gate whose failure would have prevented the observed defect.

## 5. Agent skills ecosystems

**What the sources say.** The SKILL.md specification requires YAML frontmatter with `name` (1–64 chars, lowercase, matching the directory) and `description` (1–1024 chars, what it does and when to use it), and defines progressive disclosure: metadata at startup, the body on activation, and bundled scripts and references only as needed (https://agentskills.io/specification and https://platform.claude.com/docs/en/agents-and-tools/agent-skills/overview, 2026-12-12). Anthropic describes the same three levels and advises keeping the body under 500 lines (https://www.anthropic.com/research/equipping-agents-for-the-real-world-with-agent-skills, published 2025-10-16, opened 2026-12-12; https://platform.claude.com/docs/en/agents-and-tools/agent-skills/best-practices, 2026-12-12).

**How PlayKiln does it.** Skills are vendored under `.cursor/skills/`, `.agents/skills/` and a user root. `scripts/core/skills.mjs` checks frontmatter, a non-empty description and body, licence files and provenance; it exists because a 2-byte `SKILL.md` had silently disabled the Play compliance skill. `harness/skill-matrix.md` names the skills per stage, and dispatch briefs must name them because a subagent cannot infer them.

**Verdict: MATCH** on the skill format and its disclosure model. **GAP** next door: 33 `.mdc` rule files totalling 224,493 bytes are loaded with `alwaysApply: true`, which is the opposite of progressive disclosure and the largest always-on context cost in the repo.

**Smallest change.** Move the two or three least-frequently-relevant rules from `alwaysApply: true` to glob-scoped loading, one at a time, and measure the effect.

## Ranked improvements

| # | Priority | Change | Why |
|---|---|---|---|
| 1 | P0 | `ui.journey` gate: one executable primary-journey test per slot, run on the A40 | The only missing gate that matches the observed failure |
| 2 | P0 | A golden eval set of 3–5 seeded build tasks scored by `/eval` | Nothing measures whether a harness change improves output |
| 3 | P1 | Raise `project_doc_max_bytes` or split `AGENTS.md` | 72.5 KiB of instructions against a 32 KiB default |
| 4 | P1 | Convert the least relevant always-on rules to glob-scoped | 219 KiB always in context |
| 5 | P1 | Require `device-verification.json` in the phase-1 handoff | 5 of 11 slots have no record |
| 6 | P1 | Give `/eval` findings a machine-readable evidence field | The rubric is prose only |
| 7 | P1 | Per-worker token accounting in the Codex and Copilot ledgers | No cost control exists |
| 8 | P2 | Probe the `.codex/agents/*.md` format against a real `/subagents` listing | The documented format is TOML |
| 9 | P2 | Trace each dispatch under `.kiln/` with start, end and artifact | Observability is a ledger only |
| 10 | P2 | One Maestro flow per slot as the journey's executable spec | `maestro` is named but absent |

## Claim ledger

CLAIM / LABEL / EVIDENCE

- `AGENTS.md` is 74,210 bytes across 874 lines / MEASURED / `Get-Item AGENTS.md`
- 33 rule files total 224,493 bytes / MEASURED / `Get-ChildItem .cursor/rules/*.mdc | Measure-Object -Property Length -Sum`
- No golden or eval set exists in the repo / MEASURED / repo search for "golden set|eval set|regression eval" returned no file
- `device-verification.json` exists in 6 of 11 slots / MEASURED / `apps/*/device-verification.json` glob against the 11 directories under `apps/`
- Compose `androidTest` journeys exist in newer slots / MEASURED / `apps/2026-10-26-barstock/app/src/androidTest/.../HomeScreenTest.kt`
- `scripts/core/` has no journey or UI-test check / MEASURED / grep of `scripts/core/*.mjs` for `androidTest`
- `maestro` is named only in `ui-verify.md` / MEASURED / repo grep for "maestro" across md, kts, mjs and json
- `media-capture.mjs` requires release approval / ON RECORD / `.cursor/rules/release-gate.mdc`
- Codex default instruction budget is 32 KiB / ON RECORD / https://learn.chatgpt.com/docs/agent-configuration/agents-md
- Subagents run in an isolated context / ON RECORD / https://code.claude.com/docs/en/sub-agents
- SKILL.md requires `name` and `description` / ON RECORD / https://agentskills.io/specification
- `.codex/agents/` holds Markdown, not TOML / MEASURED / directory listing; whether Codex loads it is UNVERIFIED / run `/subagents` after adding a TOML role
- Whether any app's journey is usable by a real user / UNVERIFIED / needs a device run on the A40 per slot
