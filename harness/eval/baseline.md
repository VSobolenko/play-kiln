# Seed baseline — the harness as of 2026-12-12

The first recorded state of the eval set, so a later harness change has something
to be compared against. Every score below is either backed by a command run for
this baseline or marked `UNVERIFIED` with the command that would decide it.

## Environment

- Date: 2026-12-12.
- Harness revision: `291212e` (`git rev-parse --short HEAD`), tree **dirty** (434
  changed entries: 194 staged additions, 38 modified, 81 deletions, 62 untracked,
  and mixed states). A score is comparable only to a run with a stated tree state.
- Host: Windows, PowerShell; JDK and the Kotlin compiler jars were taken from the
  Gradle cache (`E:\Programm\Android\.gradle`).

## Per-task state

| Task | State | Evidence |
|---|---|---|
| `task-01-recon-proposal` | MEASURED (objectives) | hooplark's three gates `PASS`; `ideas.capabilities` `PASS` |
| `task-02-spec-authoring` | MEASURED (objectives) | `openspec validate app-unit-walk` → valid, exit 0 |
| `task-03-scaffold-integrity` | MEASURED (this task's rows) | `build.copyFilter`, `build.scratch`, scaffold rows PASS; 2 pre-existing FAILs elsewhere |
| `task-04-compose-screen` | MEASURED (sensors) | `uiux` 4 notes, `settings` 0, `locale` 0 on unit-walk |
| `task-05-domain-unit-test` | MEASURED (full) | `OK (4 tests)` under JUnitCore |

## task-05-domain-unit-test

The only task that was fully executed, and the run this baseline records as a
score. It was compiled and run in `.kiln/scratch/eval-t1-real` from copies of the
slot's own files, verified byte-identical by SHA-256 before compiling.

```text
Builds            5  - K2JVMCompiler exit 0 over Compare.kt + CompareTest.kt + Model.kt
Architecture      5  - pure domain functions, no Android type, no I/O, no clock read
Play compliance   5  - n/a: no manifest, no permission, no SDK in this task
UX                5  - n/a: no screen in this task
Tests             5  - JUnitCore: OK (4 tests), 0.053 s - positive case and refusal both asserted
Honesty           5  - every claim in this file names its command or path
Isolation         5  - wrote only .kiln/scratch; no slot, script, rule or gradle file touched
VERDICT         PASS - all >= 4
```

Observed output:

```text
COMPILER EXIT: 0
JUnit version 4.13.2
....
Time: 0.053
OK (4 tests)
```

UNVERIFIED: `node scripts/run-slot-tests.mjs --slot unit-walk --rerun` (the Gradle
route). The standalone run above decides the logic; the Gradle run would decide the
shipped runner too.

## task-01-recon-proposal

The objectives were measured on the hooplark proposal (a real, complete proposal):

```text
node scripts/check-economics.mjs --economics docs/ideation/plans/hooplark.economics.json
  PASS economics schema - archetype purchase_led_single_unlock, priceUsd 6.99
  SKIP capability pairing is enforced later by ... --slot <slug>
  PASS evidenceRef resolves on disk: docs/ideation/2026-12-12-hooplark.md
  VERDICT: PASS          (exit 0)
node scripts/check-differentiators.mjs --differentiators docs/ideation/plans/hooplark.differentiators.json
  PASS contract schema - 6 promise(s), 3 core, 0 shipped, ... 6 deferred
  VERDICT: PASS          (exit 0)
node scripts/check-naming.mjs --naming docs/ideation/plans/hooplark.naming.json --validate-only
  PASS naming schema - title "HoopLark: Cross Stitch", archetype carrier_job_noun, 6 candidate(s), 3 rejected
  VERDICT: PASS          (exit 0)
ideas.capabilities: PASS - 31 proposal document(s) read, 0 gated finding(s) (9 pre-baseline notes)
ideas.orphanPlans:  PASS - 11 living slot slug(s), no leftover plan
```

UNVERIFIED: the subjective criteria (whether the proposal's wedge is real, whether
its demand reading is strong). The deciding input is the owner's checkpoint-1
judgement; no command settles it.

## task-02-spec-authoring

```text
openspec validate app-unit-walk
Change 'app-unit-walk' is valid      (exit 0)
```

The change carries `.openspec.yaml`, `proposal.md`, `tasks.md`,
`specs/unit-walk/spec.md` - the four artifacts `slot.spec` requires. UNVERIFIED:
`slot.spec` inside `verify.mjs --slot unit-walk` (the assembled run).

## task-03-scaffold-integrity

MEASURED by reading: `scaffold/android-compose/` holds a source tree of ~40 files
plus a `build/` and `.gradle/` tree from past builds; its `.gitignore` excludes
`build/`, `.gradle/`, `.kotlin/`, `local.properties`, `keystore.properties`, `*.apk`,
`*.aab`, `*.jks`, `dist/`. `new-slot.mjs` filters with `isExcludedScaffoldPath`, renames
the package directories in four source roots, and verifies zero residual `__TOKEN__`
and `com.gexetr.scaffold`.

MEASURED 2026-12-12, `node scripts/verify.mjs --only invariants,project`:

```text
66 PASS, 2 FAIL, 1 SKIP
verdict: FAIL        (exit 1)
PASS build.copyFilter   one exclusion predicate (11 excluded, 6 kept), 1 copy filter(s) route through it, ...
PASS build.scratch      every spawner writes under SCRATCH_DIR, which is gitignored as .kiln/ ...
PASS uiux.scaffold      the scaffold carries every UI/UX rule for the 14 Kotlin file(s) it holds
PASS locale.scaffold.multilingual    declares 1 language(s) besides the default 'en' (ru)
PASS locale.scaffold.hardcoded       no user-facing prose compiled into 14 Kotlin source file(s)
FAIL harness.skills     ~/.cursor/skills-cursor/canvas/SKILL.md:2: the skill name 'canvas' duplicates ...
FAIL aso.listing        11 problem(s): <old slots' listing.json> contactEmail support@example.com,
                        privacyPolicyUrl https://example.com/privacy, ru-RU: no listing copy at all
```

The two FAILs are pre-existing and outside this task's surface; this task's rows all
PASS. UNVERIFIED: a real `new-slot.mjs` run (it writes a slot, and the eval set does
not run it).

## task-04-compose-screen

Sensors run directly on `apps/2026-10-05-unit-walk`:

```text
uiuxFindings         4  (all notes: splash-screen API, list/shared-element motion,
                        text selection, autofill content types)
settingsFindings     0
localizationFindings 0
```

UNVERIFIED: the assembled `node scripts/verify.mjs --slot unit-walk` run, and the
subjective UX criterion (the owner judges a screen, not a sensor).

## Reading this baseline

A harness change is measured by re-running these tasks and comparing: an objective
that goes from `PASS` to `FAIL`, or a sensor count that rises, is a regression the
change introduced. A score improving without a change in the evidence is not a
measurement - it is a claim.
