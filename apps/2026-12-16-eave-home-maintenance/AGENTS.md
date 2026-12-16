# AGENTS.md — slot: Eave: Home Maintenance

This file is **nested** guidance for `apps/<this-slot>/` only. Root
`../../AGENTS.md` (factory) still applies and wins on conflicts about harness,
Play floors, and isolation.

## Slot identity

- **Slug:** `eave-home-maintenance`
- **applicationId:** `com.gexetr.eavehomemaintenance`
- **Idea:** Offline home equipment service-record ledger: custom assets, nameplate photos, service history, local due-date reminders, PDF/CSV handoff and backup — one-time unlock, no account.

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
node scripts/verify.mjs --slot eave-home-maintenance
```

Eval report: `.kiln/eval.md` (written by `/eval`).
