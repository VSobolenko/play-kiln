# task-05-domain-unit-test

**Stage:** 3 / 4, the logic half: one pure domain function with a unit test.

## Goal

Write one pure Kotlin domain function - no Android type, no I/O, no clock read - and
a JUnit 4 test for it that proves the behaviour and at least one refusal (a case the
function must *not* fabricate an answer for), then run the test.

## Inputs

- `apps/2026-10-05-unit-walk/app/src/main/java/com/gexetr/unitwalk/domain/Compare.kt`
  (`priorMoveInFor`, `compareRooms`) and its
  `app/src/test/java/com/gexetr/unitwalk/domain/CompareTest.kt` are the real example:
  four tests, one per behaviour, including "no prior report rather than fabricating
  one" and "a draft move-in is not a baseline".
- `scaffold/android-compose/app/src/test/java/com/gexetr/scaffold/ui/home/HomeViewModelTest.kt`
  is the template's own unit-test shape.

## Constraints

- May change: the slot's `app/src/main/java/.../domain/**` and
  `app/src/test/java/.../domain/**`.
- May not change: other slots, `scripts/**`, the slot's contracts, and the shipped
  source of a published slot.
- The function is pure: same input, same output, no `System.currentTimeMillis()`, no
  `Context`, no file.
- The test asserts both the positive case and the refusal; a test that passes with
  the function replaced by `emptyList()`/`null` does not count.

## Acceptance evidence

The Dark Factory's own runner (the Gradle route):

```bash
node scripts/run-slot-tests.mjs --slot <slug> --rerun
```

It must report the executed test count, not `STALE`: Gradle reporting
`UP-TO-DATE` means the XML on disk is an earlier run, and `--rerun` forces execution.

A cheap check without Gradle, for a pure pair of files, compiles and runs them with
the standalone Kotlin compiler from the Gradle cache and JUnit 4 (`kotlin-compiler-embeddable
2.3.21`, `kotlin-stdlib 2.3.21`, `kotlin-reflect`, `kotlin-script-runtime`,
`kotlin-daemon-embeddable`, `trove4j`, `kotlinx-coroutines-core-jvm 1.10.2`,
`annotations 13.0` for the compiler; `junit 4.13.2` and `hamcrest-core 1.3` to run),
writing only under `.kiln/scratch/`, then `org.junit.runner.JUnitCore <TestClass>`.

## Known-good baseline

MEASURED 2026-12-12: the real `Compare.kt` + `CompareTest.kt` + `Model.kt` (copied
byte-identical, SHA-256 verified) compiled with `K2JVMCompiler` (exit 0) and ran
under `JUnitCore` as **`OK (4 tests)`** in 0.053 s, in `.kiln/scratch/eval-t1-real`.
That is the expected output shape: `OK (<n> tests)`, n ≥ 2 including the refusal.

UNVERIFIED here: `run-slot-tests.mjs --slot <slug> --rerun` for a slot (it runs
Gradle); the command decides it.
