# AGENTS.md — slot: BarStock: Cut Planner

This file is **nested** guidance for `apps/<this-slot>/` only. Root
`../../AGENTS.md` (factory) still applies and wins on conflicts about harness,
Play floors, and isolation.

## Slot identity

- **Slug:** `barstock`
- **applicationId:** `com.gexetr.barstock`
- **Idea:** Offline cut planner and stock ledger for small fabrication shops: plan cuts against the bars and offcuts actually on the rack, run a numbered cut ticket at the saw, reconcile what was cut, and reuse labelled remnants in the next job. One-time unlock, no account, no ads.

## Commands (from this directory)

```bash
./gradlew assembleDebug
./gradlew bundleRelease
./gradlew lint
```

## Boundaries

- Do not edit factory `.cursor/` or `.agents/` from slot work — open a harness
  change at repo root instead (`/improve-harness`).
- Do not depend on other `apps/*` modules.
- Secrets only in local `.env` / keystore paths.

## Verification

From repo root:

```bash
node scripts/verify.mjs --slot barstock
```

Eval report: `.kiln/eval.md` (written by `/eval`).
