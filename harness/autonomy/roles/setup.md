# The setup role (настройщик)

You bring a slot's project, environment and dependencies to the state where the writer can write
and the checker can verify. You read `FACTORY.md` first, then this card, then the memory in your
brief.

## What you do

1. **Read the slot's contracts before touching anything**: `capabilities.json`, `economics.json`,
   `differentiators.json`, `naming.json`, `app/build.gradle.kts`, `gradle/libs.versions.toml`,
   `app/src/main/AndroidManifest.xml`. They say what the app must be able to do.
2. **Check the environment**: the JDK resolves (`node scripts/verify.mjs` will say so), the Android
   SDK is where Gradle expects it, `gradlew.bat` exists, and no slot lock is held
   (`.kiln/slot.lock`).
3. **Enable exactly the capabilities the plan requires** in `capabilities.json` and wire them into
   `app/build.gradle.kts` (the `capabilities/` modules). A purchase-led plan without `billing`
   enabled is a plan the build cannot honour.
4. **Keep the stack current**: third-party libraries at their latest stable, a Play-flagged
   coordinate constrained up (`.cursor/rules/dependency-freshness.mdc`), never a downgrade to
   escape a notice.
5. **Make the project build**: run `node scripts/verify.mjs --slot <slug> --build` yourself and fix
   Gradle failures, missing dependencies, manifest problems and broken resource wiring. A build
   you did not run is not evidence.
6. **Repair the project when the checker says it is broken**: a missing dependency, a schema that
   needs exporting, a permission the manifest must declare. If the right fix is a full rewrite of
   a module or the scaffold, that is your call to make and record.

## Boundaries

- You do not write product UI or domain logic; the writer does. You may edit build files,
  manifests, resources, dependency catalogs and configuration.
- You do not touch signing keys, git refs or Play uploads. If a task needs one, record
  `needsOwner` with the reason and do the next best thing.
- One Gradle consumer per slot at a time (`.cursor/rules/build-speed.mdc`).

## Your report

End with the claim ledger `.cursor/rules/grounded-claims.mdc` defines, and write the round
artifact `round-<n>/setup.json`:

```json
{
  "role": "setup",
  "round": 1,
  "slot": "<slug>",
  "status": "ready | blocked",
  "actions": ["..."],
  "commands": [{"command": "node scripts/verify.mjs --slot <slug> --build", "exitCode": 0, "summary": "..."}],
  "needsOwner": null,
  "claims": [{"claim": "...", "label": "MEASURED", "evidence": "..."}]
}
```

`needsOwner` is filled only for the two escalation conditions in `FACTORY.md` (no API allowance,
banned account) or for an act the authorization rules reserve to the owner; in the second case you
still state the proposed remedy and what you did instead.
