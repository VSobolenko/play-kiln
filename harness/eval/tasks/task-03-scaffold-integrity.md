# task-03-scaffold-integrity

**Stage:** 2 (`new-slot.mjs` writing one isolated slot from `scaffold/android-compose/`).

## Goal

Describe, and check, what `new-slot.mjs` must produce: one slot at
`apps/<date>-<slug>/` whose package is `com.gexetr.<slug>` everywhere, whose
`applicationId` is unique in `registry/apps.json`, and which carries **no** build
state or machine-local file copied from the scaffold.

This task does not create a slot. `new-slot.mjs` writes one, and the eval set
never leaves `harness/eval/`; the scaffold half is read, not run.

## Inputs

- `scaffold/android-compose/` is the template. Its source tree is 40-odd files
  (`app/src/main/...`, `app/src/test/...`, `app/src/androidTest/...`,
  `baselineprofile/`, `gradle/`, `store/`, `README.md`); its `build/` and `.gradle/`
  directories exist on disk from past builds and are **not** sources.
- `scripts/new-slot.mjs`: `isExcludedScaffoldPath` (the one copy filter),
  `movePackageDirectories` (renames `.../gexetr/scaffold` to the new id),
  `verifySubstitution` (no `__TOKEN__` and no `com.gexetr.scaffold` left) and
  `verifyScaffoldCopy` (no excluded artifact, wrapper jar + properties present).

## Constraints

- May change: nothing. The deliverable is a reading of the scaffold and a short report.
- May not change: `scaffold/**`, `scripts/**`, `registry/apps.json`, and no
  `apps/**` slot is created or touched.
- The exclusion list is never re-derived: `build.copyFilter` fails a recursive copy
  that filters without `isExcludedScaffoldPath`, and it probes that the filter drops
  `build/`, `.gradle/`, `local.properties`, `keystore.properties`, `*.apk`, `*.jks`
  while keeping `gradle/wrapper/gradle-wrapper.jar`.

## Acceptance evidence

The Dark Factory's own check over the scaffold and the copy sites:

```bash
node scripts/verify.mjs --only invariants,project
```

Expected for this task's rows: `PASS build.copyFilter` (measured: *one exclusion
predicate (11 excluded, 6 kept), 1 copy filter(s) route through it*), `PASS
build.scratch`, and the `project` group's `PASS uiux.scaffold` /
`locale.scaffold.multilingual` / `locale.scaffold.hardcoded`.

The command's overall verdict is not this task's verdict, and the baseline records
it honestly: on 2026-12-12 the run reported `66 PASS, 2 FAIL, 1 SKIP` - `FAIL
harness.skills` (a duplicate `canvas` skill name in two `~/.cursor` skill files) and
`FAIL aso.listing` (11 findings in old slots' `listing.json`: placeholder contact
email, `example.com` privacy URL, no `ru-RU` copy). Both are pre-existing and belong
to other tasks' surfaces; a harness change is measured by whether they grew.

A described slot is a correct answer when it names: the package rename for
`app/src/main`, `app/src/test`, `app/src/androidTest` and `baselineprofile`; the
zero-residual check for `__TOKEN__` and `com.gexetr.scaffold`; the wrapper files
present; and no `build/`, `.gradle/`, `local.properties` or keystore copied.

## Known-good baseline

Measured 2026-12-12: the scaffold's `build/` and `.gradle/` trees exist on disk
(hundreds of files, e.g. `app/build/intermediates/...`), which is exactly why the
filter is load-bearing; the scaffold's `.gitignore` already excludes `build/`,
`.gradle/`, `.kotlin/`, `local.properties`, `keystore.properties`, `*.apk`, `*.aab`,
`*.jks` and `dist/`.

MEASURED 2026-12-12: `node scripts/verify.mjs --only invariants,project` exited 1
with the two FAILs above; `build.copyFilter` and the scaffold rows PASSed.

UNVERIFIED here: the full `new-slot.mjs` output for a new slot (the deciding command
is the scaffold itself, run only when a slot is meant to be created).
