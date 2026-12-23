# `harness/eval/` — the golden evaluation set

A small, seeded task set that exercises the phase-1 pipeline, scored by the
independent Evaluator, so a change to the harness can be compared **before and
after**. It exists because nothing in this repository measured whether a harness
change improved the apps it produces: every gate measures form, and none of them
grades the Dark Factory's own output against a fixed task.

The web evidence that ranked this second only to the journey gate is
`docs/research/2026-12-12-agentic-factory-harness-audit.md`.

## What the set is

Five tasks, each a self-contained brief in `tasks/<id>.md`, each mapped to one
stage of phase 1 as `AGENTS.md` orders it:

| Task | Stage it exercises | Decided by |
|---|---|---|
| `task-01-recon-proposal` | 0 / 0.5 / 0.6 / 0.7 — a proposal with its money, promise and naming contracts | `check-economics`, `check-differentiators`, `check-naming`, `ideas.capabilities` |
| `task-02-spec-authoring` | 0.8 — the OpenSpec change the slot is built inside | `openspec validate`, `slot.spec` |
| `task-03-scaffold-integrity` | 2 — `new-slot.mjs` writing one isolated slot | the scaffold's own check (`verify.mjs --only invariants,project`) |
| `task-04-compose-screen` | 3 / 4 (UI half) — one Compose screen in a slot | `uiux.*`, `settings.*`, `locale.*` via `verify.mjs --slot` |
| `task-05-domain-unit-test` | 3 / 4 (logic half) — one pure domain function with a unit test | `run-slot-tests.mjs --slot <slug> --rerun` |

The tasks are deliberately internal to the Dark Factory, not market tasks: they test
the **harness's own behaviour** against a known-good shape read from real
artifacts in this repository (`scaffold/android-compose/`,
`apps/2026-10-05-unit-walk/`, `docs/ideation/2026-12-12-hooplark.md` and its plan
files), never an invented API.

## How to run one

Each task brief names its own commands. The shared ones are the real pipeline
entry points, not wrappers:

```bash
# stage 0.5-0.7: the proposal's three contracts, plus the proposal's own declaration
node scripts/check-economics.mjs --economics docs/ideation/plans/<slug>.economics.json
node scripts/check-differentiators.mjs --differentiators docs/ideation/plans/<slug>.differentiators.json
node scripts/check-naming.mjs --naming docs/ideation/plans/<slug>.naming.json --validate-only
node --input-type=module -e "import('./scripts/core/ideas.mjs').then(m => m.ideasChecks().forEach(v => console.log(v.id, v.verdict)))"

# stage 0.8: the specification
openspec validate app-<slug>

# stage 2: the scaffold (writes a slot - never run it to answer a question)
node scripts/new-slot.mjs --economics <plan> --differentiators <contract> --naming <contract> --spec app-<slug>

# stage 4: the slot's checks
node scripts/verify.mjs --slot <slug>
node scripts/run-slot-tests.mjs --slot <slug> --rerun
```

`verify.mjs --slot` is the source-level gate; without `--build` its build row is
`UNVERIFIED` (exit 2), which is not a pass. `run-slot-tests.mjs` reports `STALE`
(exit 2) when Gradle did not re-execute the test task, so an evidence run always
passes `--rerun`.

## How to score

The Evaluator grades a finished task against the seven-part rubric in
`.cursor/commands/eval.md`, each criterion 0-5:

1. **Builds** 2. **Architecture** 3. **Play compliance** 4. **UX** 5. **Tests**
6. **Honesty** 7. **Isolation**

The **ship bar is every criterion ≥ 4**. A task's score is that vector plus a
verdict: `PASS` (all ≥ 4), `FIX` (the work is sound but a criterion is below the
bar), or `KILL` (the task's premise failed). The Evaluator writes findings only;
it never patches the work it grades, and it never sees the generator's reasoning.

Grading one criterion for a task whose deliverable is not the whole app: the
criteria are still all seven, but a criterion that does not apply is scored 5
with a one-line reason (e.g. *Play compliance: no manifest change in this task*),
never left blank and never silently dropped.

## The run record

Every scored run is one file under `runs/`, in the format `runs/README.md`
defines: date, harness revision, task id, per-criterion scores, verdict, and the
diff summary of the harness change being measured. A harness change is judged by
comparing runs of the same task before and after it.

## The honest limit

A task set measures **regressions in the harness's own behaviour**, not the
market. It can say a change made the pipeline stop producing a valid proposal, a
valid spec, a clean scaffold, a rule-compliant screen or a tested function; it
cannot say the app will earn, that a niche is real, or that a design is
beautiful. The same limit the Dark Factory states everywhere else applies: the
judgement that a change is *good* stays with the owner, and this set only makes
the before/after comparison possible instead of a matter of impression.

It is also a small sample by construction: five tasks over one pipeline, not
every capability, and a task passed by luck is not distinguished from one
passed by the harness. `baseline.md` records the seed scores with the evidence
that was actually gathered, and every unrun cell is `UNVERIFIED` with the
command that would decide it.
