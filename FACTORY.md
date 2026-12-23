# FACTORY.md — PlayKiln, a Dark Factory

> **PlayKiln is a Dark Factory** — an autonomous Dark Factory for Android / Google Play apps.
> The goal: the Dark Factory turns nothing (a blank brief) or one idea into a published release,
> without a human in the middle.
>
> **Цель тёмной фабрики: выпускать качественные приложения для публикации — автономно.**
> The goal of the Dark Factory: it produces quality apps for publication.

This is the root manifest of the PlayKiln Dark Factory. The canonical identity document is
[`DARK_FACTORY.md`](DARK_FACTORY.md). [`AGENTS.md`](AGENTS.md) is the L1 working contract (how the
Dark Factory is laid out, built and verified); this file states **what the Dark Factory is for** and **how
the autonomous contour that pursues it is staffed**. Every agent in the contour reads this file
first, then its own role card, then the memory it was handed.

## The input and the loop

Input is **nothing** (a blank brief, through `/forge`) or a single idea (through `/ship`). From
there the Dark Factory runs the whole job end to end: measured market recon → economic plan + promise
contract + naming contract → OpenSpec specification → isolated slot → Kotlin/Compose
implementation → unit tests + source and on-device verification → signed APK/AAB + store pack +
screenshots → `/eval` grading → Play Console submission and Publish → post-ship outcome reading,
kill/iterate, and lessons written to committed memory so the next round starts smarter.

The product of the repository is the Dark Factory itself — an autonomous loop — not any single app.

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
- **Today the contour stops at the temporary debug-stop boundary: it does not move git refs, mint
  signing keys or upload to Play.** That is a temporary debug stop enforced today by
  `.cursor/rules/authorization.mdc` and `.cursor/rules/release-gate.mdc` (and by
  `scripts/approve-release.mjs` / `scripts/lib/release-approval.mjs` for release work), not a
  permanent limit of the Dark Factory; it is removed once the process proves self-sufficient. Until
  then, an agent that needs one records `needsOwner` and continues with the next best action.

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

## Honest limits

- **No clean end-to-end autonomous round without the debug stops is recorded yet.** The contour
  and the loop exist and run, but a full round that also clears signing, store media, publication
  and post-ship reading with no human stop has not yet been observed and recorded. The three stops
  (plan, release, publish) are **temporary debug checkpoints**; they remain machine-enforced until
  the owner removes them once the process is self-sufficient.
- **A worker's `PASS` is never the verdict.** Only the orchestrator's own re-run of
  `node scripts/verify.mjs --slot <slug> --build` decides a round.
- **The memory is committed text and can grow without bound**; prune it deliberately, never
  silently.
