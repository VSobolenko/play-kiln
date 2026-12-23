# AGENTS.md — slot: __APP_NAME__

This file is **nested** guidance for `apps/<this-slot>/` only. Root
`../../AGENTS.md` (Dark Factory) still applies and wins on conflicts about harness,
Play floors, and isolation.

## Slot identity

- **Slug:** `__APP_SLUG__`
- **applicationId:** `__APPLICATION_ID__`
- **Idea:** __IDEA__

## Commands (from this directory)

```bash
./gradlew assembleDebug
./gradlew bundleRelease
./gradlew lint
```

## Boundaries

- Do not edit Dark Factory `.cursor/` or `.agents/` from slot work — open a harness
  change at repo root instead (`/improve-harness`).
- Do not depend on other `apps/*` modules.
- Secrets only in local `.env` / keystore paths.

## Verification

From repo root:

```bash
node scripts/verify.mjs --slot __APP_SLUG__
```

Eval report: `.kiln/eval.md` (written by `/eval`).
