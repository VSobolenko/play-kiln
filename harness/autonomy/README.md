# The autonomous contour

This is the autonomous contour of PlayKiln, the **Dark Factory**: the part of the Dark Factory's loop
that runs with no chat in the loop. The Dark Factory's working model is that the chat orchestrates and
the work runs in workers (`.cursor/rules/parallel-execution.mdc`); this directory holds the part
that runs without that chat: three roles, one orchestrator script, and the memory that makes the
loop close.

```
FACTORY.md                              the root manifest: the goal and the autonomy policy
harness/autonomy/roles/setup.md          role 1 - configures the project, environment, dependencies
harness/autonomy/roles/writer.md         role 2 - writes the app
harness/autonomy/roles/checker.md        role 3 - verifies, hunts, fixes, records the lesson
harness/autonomy/lib/autonomy.mjs        the pure rules: report and lesson validation, the round decision
harness/autonomy/memory/lessons.jsonl    every recorded defect and its prevention (committed)
harness/autonomy/memory/decisions.jsonl  every round's decision (committed)
scripts/run-autonomy.mjs                the orchestrator that runs the loop
scripts/test-autonomy.mjs               the offline suite for the rules above
```

## How one round runs

1. The orchestrator reads the last `--memory` lessons (default 8) and composes a **self-contained
   brief** per role: the goal from `FACTORY.md`, the slot's contracts, the memory, the rules that
   bind the role, and the role card itself. A worker never sees this chat, so the brief is the only
   place its scope is communicated.
2. It dispatches the briefs in order - setup, writer, checker - through a worker channel
   (`scripts/codex-run.mjs`, or `scripts/copilot-run.mjs` as the fallback), waiting for each.
3. Each worker writes its round artifact (`setup.json`, `writer.json`, `checker.json`) and the
   checker writes `lessons.json`. The orchestrator **validates** them: a report with an unlabelled
   claim is refused, and a lesson missing any of its five fields is rejected rather than stored.
4. The orchestrator re-runs the gate itself - `node scripts/verify.mjs --slot <slug> --build` - and
   reads the exit code. A worker's "PASS" is input to this, never the verdict.
5. On a failing gate it re-dispatches the checker to fix, up to `--fix-rounds` times, re-running the
   gate after each.
6. Accepted lessons are appended to `lessons.jsonl`, the round's decision to `decisions.jsonl`, and
   the next round starts with the memory the previous one grew.

## Running it

```bash
node scripts/run-autonomy.mjs --slot <slug> --dry-run     # print the three briefs, spawn nothing
node scripts/run-autonomy.mjs --slot <slug> --rounds 3
node scripts/run-autonomy.mjs --all --forever             # cycle every live slot, forever
node scripts/run-autonomy.mjs --resume <run-id>           # continue an interrupted run
node scripts/test-autonomy.mjs                            # the offline rules suite
```

Per-run state (briefs, round artifacts, gate logs) is under `.kiln/autonomy/<run-id>/` and is
disposable. Only the two memory ledgers under `memory/` are meant to survive.

## What it deliberately does not do

- **It moves no git ref, mints no signing key and uploads nothing to Play.** This is the current
  **temporary debug-stop boundary**, enforced by `.cursor/rules/authorization.mdc` and
  `.cursor/rules/release-gate.mdc`, kept while the process is tuned and to be removed when the
  Dark Factory proves self-sufficient; a role that needs one records `needsOwner` with its proposed
  remedy and continues with the next best action.
- **It cannot run without a worker channel.** The roles are model workers; when neither Codex nor
  Copilot is usable the round stops with the channel's signal. There is no hidden "agent" in this
  script that writes code by itself.
- **A `PASS` from a role is never the round's verdict.** The orchestrator's own gate decides.

## The honest limits

- The loop is only as good as the gate: a defect no check can see is not prevented by a lesson,
  however well it is written. `preventionLivesIn` is required precisely so that a "prevention" that
  lives nowhere is visible.
- `--forever` runs until something stops it (an escalation, a blocked channel, or the process being
  killed). "To infinity" means "no round limit", not "guaranteed progress": each round's value is
  read from its `round.json`, not assumed.
- The memory is committed text, so it can grow without bound; prune it deliberately, never silently.
