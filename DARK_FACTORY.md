# PlayKiln — a Dark Factory

> A **Dark Factory** is a factory that runs without a human in the middle. The input is a brief
> or nothing at all; the loop does the whole job — research, decision, build, verification,
> release, publication, and the reading of outcomes — and writes down what it learned so the next
> round starts smarter. PlayKiln is a Dark Factory for Android / Google Play apps.
>
> The product of this repository is the Dark Factory itself — an autonomous loop — not any single app.

## What a Dark Factory is

The name is a metaphor from real lights-out manufacturing: the dark factory still builds things, it
simply does not need anyone standing at the machines to do it. A **dark factory** in software is
the same idea applied to the pipeline: instead of an agent that helps a human do the work, a dark
factory is an autonomous loop that accepts an input, executes every stage end to end, proves its
own output with sensors, and records its own decisions and lessons in durable memory.

PlayKiln is that loop for Android / Google Play. It is not one product repository and it is not a
single app.

## Input → autonomous loop → published app

```
(blank brief) ──▶ measured market recon
       or         ──▶ economic plan + promise contract + naming contract
   one idea     ──▶ OpenSpec specification
                ──▶ isolated slot under apps/<date>-<slug>/
                ──▶ Kotlin / Compose implementation
                ──▶ unit tests + source and on-device verification
                ──▶ signed APK/AAB + store pack + screenshots
                ──▶ /eval grading
                ──▶ Play Console submission and Publish
                ──▶ post-ship outcome reading → kill / iterate
                ──▶ lessons written to committed memory → next round starts smarter
```

- **Input is nothing or one idea.** `/forge` starts from a blank brief: recon picks the topic by
  *measured demand*, never by taste. `/ship <idea>` enters the same pipeline when an idea is already
  in hand. Both walk the identical stages.
- **Every stage is a contract before it is code.** `economics.json`, `differentiators.json`,
  `naming.json` and an OpenSpec change are authored before any app source exists, and
  `scripts/new-slot.mjs` refuses to scaffold without them. The contracts are what make the job
  finishable; the gates are what stop them from being quietly dropped.
- **The output is a published release, not a folder of source.** Signed artifacts, a complete and
  truthful store pack, real-device screenshots, an independent grade, and a console submission all
  belong to one run.
- **The outcome is read.** `scripts/check-outcomes.mjs` verdicts the plan's own kill criteria
  against dated readings; a missed slot is archived and the reason is recorded, not abandoned.

## The autonomous contour

The part that runs with no chat in the middle lives under `harness/autonomy/` and is driven by
`scripts/run-autonomy.mjs`:

| # | Role | Card | What it does |
|---:|---|---|---|
| 1 | **setup** | `harness/autonomy/roles/setup.md` | brings the slot's project, environment and dependencies to a buildable state |
| 2 | **writer** | `harness/autonomy/roles/writer.md` | writes the app: Kotlin/Compose, resources, tests, the promises' proofs |
| 3 | **checker** | `harness/autonomy/roles/checker.md` | runs the gates, finds defects, fixes them, and records each one |

Each round is **setup → writer → checker**, then the orchestrator **re-runs the gate itself**
(`node scripts/verify.mjs --slot <slug> --build`) rather than trusting any worker's report. A
failing gate re-dispatches the checker and re-runs the gate again, bounded by `--fix-rounds`. On a
passing round the checker's validated lessons are appended to `harness/autonomy/memory/lessons.jsonl`
and the round's decision to `harness/autonomy/memory/decisions.jsonl`. Every later round's brief
carries the recent lessons, so the memory closes the loop and the next app starts already knowing
not to repeat a defect.

Operational detail: [`harness/autonomy/README.md`](harness/autonomy/README.md).

## Orchestrator and worker channels

- **The chat is a control plane, not a workbench** (`.cursor/rules/parallel-execution.mdc`). It
  decomposes the task into independent units, dispatches them, and adjudicates what comes back
  against the repository on disk. It does not own the production work.
- **Workers:** Codex is the co-lead engineer channel (`scripts/codex-run.mjs`); GitHub Copilot CLI
  is a second peer channel (`scripts/copilot-run.mjs`); Cursor subagents are the last fallback.
  Long tasks run through the runner scripts, several at once, each with a bounded, self-contained
  brief and a disjoint file list.
- **The filesystem is the bus.** A subagent never sees the conversation and subagents cannot talk
  to each other; they exchange artifacts and memory through files, and the orchestrator routes.

## Sensors and gates instead of human code review

Code review by a person is replaced by **programs that can fail**: every check carries inline
fixtures with a known verdict, and `node scripts/verify.mjs` runs them before any slot is read.
A sensor that has stopped being able to fail is visible in the same report as the artifact it
judges. Independent grading (`/eval`) and the adversarial reviewer roles (bug hunter, verifier,
policy auditor) replace the second pair of eyes.

`node scripts/verify.mjs --slot <slug> --build` is the authoritative verification; a worker's
`PASS` is input to it, never the verdict. The evidence discipline is
`.cursor/rules/grounded-claims.mdc`: every claim carries a label (`MEASURED`, `ON RECORD`,
`INFERRED`, `UNVERIFIED`) and the command or `path:line` behind it.

## Temporary debug checkpoints (to be removed)

While the Dark Factory is being tuned, three **debug checkpoints** still stop the loop. They are
debugging features, not the definition of the Dark Factory, and they will be removed once the process
proves self-sufficient. Today they are enforced by code:

| # | Debug stop | Enforced by |
|---|---|---|
| 1 | Plan / idea approval | Human checkpoint at stage 0.5 |
| 1.5 | Product / release approval | `scripts/approve-release.mjs`, `scripts/lib/release-approval.mjs`, `.cursor/rules/release-gate.mdc` |
| 2 | Publish authorization | `.cursor/rules/authorization.mdc`, `scripts/play-upload.mjs` |

## Honest limits

- **No clean end-to-end autonomous round without the debug stops is recorded yet.** The contour
  and the loop exist and run; a full round that also clears signing, store media, publication and
  post-ship reading with no debug stop has not yet been observed and recorded. That is stated as a
  limit, not claimed as done.
- **The debug stops are still machine-enforced.** `scripts/approve-release.mjs` and
  `scripts/lib/release-approval.mjs` refuse release work without a recorded revision-bound
  approval; `.cursor/rules/release-gate.mdc` defines the boundary. They are removed on the owner's
  decision when the process is self-sufficient, not before.
- **A sensor sees only what it measures.** The gates prove form and contract, not that an app
  will earn or is beautiful; the revenue reading stays with `scripts/check-outcomes.mjs` and the
  money owner.

## Read next

- [`FACTORY.md`](FACTORY.md) — the root manifest: the goal, the autonomous contour and its policy.
- [`AGENTS.md`](AGENTS.md) — the L1 working contract: layout, stack, checks and defaults.
- [`MISSION.md`](MISSION.md) — the Russian operator brief.
- [`harness/autonomy/README.md`](harness/autonomy/README.md) — how the autonomous contour runs.
- [`scripts/run-autonomy.mjs`](scripts/run-autonomy.mjs) — the orchestrator that runs it.
