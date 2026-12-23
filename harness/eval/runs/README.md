# `runs/` — one record per scored run

A run record is the durable evidence that a task was graded, and the unit a harness
change is measured with: the same task scored before and after a change is the
comparison this eval set exists for. One run is one file, `runs/<date>-<task>-<n>.md`
(e.g. `2026-12-12-task-05-domain-unit-test-1.md`).

## Required fields

```text
date           YYYY-MM-DD of the run
harness rev    `git rev-parse HEAD` at run time, or UNVERIFIED with the reason
tree state     clean | dirty (<n> changed entries) - a score is only comparable
               between runs whose tree state is stated
task           the task id, e.g. task-05-domain-unit-test
harness change the diff summary of the change being measured, or "baseline"
scores         one 0-5 score per /eval criterion, with a one-line reason each
verdict        PASS | FIX | KILL
evidence       the command(s) run and their observed output, or UNVERIFIED
```

## The score block

The seven criteria are fixed by `.cursor/commands/eval.md`; the order is not
negotiable so two runs can be read side by side.

```text
Builds            4  - compiled, exit 0
Architecture      5  - Compose, slot-owned state
Play compliance   5  - no manifest change in this task (n/a scored 5)
UX                4  - ...
Tests             5  - OK (4 tests) under JUnitCore
Honesty           5  - claims carry their commands
Isolation         5  - touched only harness/eval and .kiln/scratch
VERDICT         PASS - all >= 4
```

`n/a` is scored 5 with its reason, never left blank. A criterion below 4 with a sound
deliverable is `FIX`; a failed premise is `KILL`. The ship bar is every criterion ≥ 4.

## Rules

- Never write a score that was not observed. A cell that could not be decided is
  `UNVERIFIED` with the command that would decide it - the same rule the Dark Factory
  applies everywhere else.
- The evidence block quotes the command and its output, not a recollection of it; a
  later reader must be able to re-run it.
- A run record is never edited to match a later result; a re-grade is a new record.
- The Evaluator writes the record, and it never patches the work it graded.
