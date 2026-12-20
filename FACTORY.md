# FACTORY.md

> **Цель завода: завод производит качественные приложения для публикации.**
> The goal of the factory: it produces quality apps for publication.

This is the root manifest of the PlayKiln factory. [`AGENTS.md`](AGENTS.md) is the L1 working
contract (how the factory is laid out, built and verified); this file states **what the factory is
for** and **how the autonomous contour that pursues it is staffed**. Every agent in the contour
reads this file first, then its own role card, then the memory it was handed.

## The autonomous contour

Three roles, run in rounds by `scripts/run-autonomy.mjs`, with no human in the middle:

| # | Role | Card | What it does | Its artifact |
|---:|---|---|---|---|
| 1 | **setup** (настройщик) | `harness/autonomy/roles/setup.md` | brings the slot's project, environment and dependencies to a buildable state | `round-<n>/setup.json` |
| 2 | **writer** (писатель) | `harness/autonomy/roles/writer.md` | writes the app: Kotlin/Compose, resources, tests, the promises' proofs | `round-<n>/writer.json` |
| 3 | **checker** (проверяющий) | `harness/autonomy/roles/checker.md` | runs the gates, finds defects (UI, logic, build), fixes them, and records each one so the next app cannot repeat it | `round-<n>/checker.json`, `round-<n>/lessons.json` |

The orchestrator runs the rounds; the roles are workers it dispatches through
`scripts/codex-run.mjs` (with `scripts/copilot-run.mjs` as the fallback channel), and it
**re-runs the gate itself** rather than trusting a worker's report.

```
round n:  setup ──▶ writer ──▶ checker ──▶ orchestrator re-runs `verify.mjs --slot <slug> --build`
                                              │
                     gate FAIL ──▶ checker fixes ──▶ gate again (bounded)
                                              │
                     gate PASS ──▶ round recorded ──▶ round n+1 on the next slot
                                              │
                     lessons.json ──▶ memory ──▶ every later brief includes the prevention
```

The loop is closed by **memory**: a defect the checker found is written to
`harness/autonomy/memory/lessons.jsonl` with its prevention, and every later round's briefs carry
the recent lessons, so the next app starts already knowing not to repeat them.

## Autonomy policy (the owner's instruction, recorded 2026-12-12)

- **An agent asks no one anything.** It decides by default, acts, and records the decision in its
  round artifact.
- **No one will point at a defect.** The agent finds its own mistakes (buttons, UI, logic) by
  running the app and reading the gates, and fixes them.
- **A new skill, a new rule, or a full rewrite is the agent's own call.** It does it and records
  why.
- **Escalation to the owner exists for exactly two conditions**: the API allowance is gone, or the
  account is banned. Even then the agent writes the proposed remedy and does everything it still
  can; it never waits silently.
- **The contour does not move git refs, signing keys or Play uploads.** Those remain the owner's by
  `.cursor/rules/authorization.mdc` and `.cursor/rules/release-gate.mdc`; an agent that needs one
  records `needsOwner` and continues with the next best action.

## Memory

`harness/autonomy/memory/` survives between runs and is committed:

| File | Holds | Written by |
|---|---|---|
| `lessons.jsonl` | one defect per line: symptom, root cause, fix class, prevention, where the prevention lives | the orchestrator, from the checker's validated `lessons.json` |
| `decisions.jsonl` | one decision per line: the round, the slot, the gate verdict, the workers, the lessons recorded | the orchestrator |

The orchestrator reads the last `--memory` entries (default 8) into every brief. A lesson is only
accepted when it names all four fields; an entry the checker cannot classify is rejected and
reported instead of being stored as a vague note.

## Running it

```bash
node scripts/run-autonomy.mjs --slot <slug> --dry-run     # print the briefs, spawn nothing
node scripts/run-autonomy.mjs --slot <slug> --rounds 3    # three rounds on one slot
node scripts/run-autonomy.mjs --all --forever             # cycle every slot, forever
node scripts/run-autonomy.mjs --resume <run-id>           # continue an interrupted run
```

Runtime state lives under `.kiln/autonomy/<run-id>/` (briefs, round artifacts, escalation notes);
it is disposable. `harness/autonomy/README.md` explains the contour in more detail.
