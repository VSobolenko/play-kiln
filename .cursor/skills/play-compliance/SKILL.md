---
name: play-compliance
description: Audit a PlayKiln slot against Google Play's policy floor before it is marked ready, before release approval, and before a Play submission - use it whenever a slot adds permissions, SDKs, AI features, ads or billing.
---

# Play compliance pass

One pass over the slot's declarations, its manifest and its shipped client, so a policy gap is
found before the console finds it. The rules are `.cursor/rules/play-compliance.mdc` (the floors),
`AGENTS.md` § "Play compliance floor" (the full list) and `docs/play-console-checklist.md` § "The ten
App-content declarations" (what each console page asks). This skill does not restate them.

## When it runs

- Before a slot's status moves to `ready` (phase 1, `node scripts/verify.mjs --slot <slug>`).
- Before the owner's release approval (checkpoint 1.5) - the approval is recorded only after this pass.
- At submission, walking `docs/play-console-checklist.md` for each declaration answer.

## What it checks

| Policy area | The artifact that answers it |
|---|---|
| Data safety form vs SDK data transport | `store/data-safety.md`, reconciled with every bundled SDK (Billing transports purchase history) and the public policy. "Collect" means transmitted off the device |
| Privacy policy in BOTH places | listing URL (`listing.json` `privacyPolicyUrl`) and an in-app openable link; prose in About is not the policy |
| Permissions minimal, each justified | `app/src/main/AndroidManifest.xml`; prefer the Photo Picker; a runtime permission that buys nothing is a defect |
| Ads declaration | `store/listing.json` / the console answer; `verify.mjs` fails when it disagrees with the enabled capabilities |
| Target audience and content rating | `store/listing.json` `contentRating`, answered in the console questionnaire |
| AI content declarations | the listing/console declarations and `store/review-notes.md`, kept truthful |
| Account deletion | only when the app has accounts (`Аккаунты` = yes in data safety); an offline, no-account slot answers no and needs nothing |
| Billing disclosure for the one-time unlock | `economics.json`, `capabilities.json`, the activated in-app product, and the `Платежи…` line of the credentials declaration |
| targetSdk / compileSdk floor | `app/build.gradle.kts`: both ≥ 36 for new submissions (from 2026-08-31) |
| 16 KB page size if native | pure Kotlin is safe; a native `.so` is measured by `python scripts/check-16k.py` on the built artifact |
| Exported components / intents | `AndroidManifest.xml`: no exported component without a reason and a guard |
| Client secrets | nothing key-shaped in `app/src/main/` - no provider key, no paid-provider SDK |

## Where the evidence lives

- The store pack: `apps/<slot>/store/data-safety.md`, `store/privacy.md`, `store/checklist.md` (plus
  `listing.json` and `review-notes.md` when the question is a console field).
- The app: `apps/<slot>/app/src/main/AndroidManifest.xml` and the shipped sources under `app/src/main/`.
- The gates, from the repo root:

```powershell
node scripts/verify.mjs --slot <slug>
node scripts/check-client-secrets.mjs --slot <slug>
node scripts/check-in-app-policy.mjs --slot <slug>
python scripts/check-16k.py apps/<slot>/dist/*.apk apps/<slot>/dist/*.aab   # native artifacts only
node scripts/publish-privacy.mjs --slot <slug>   # publish the policy, record its URL
```

A real audit (`apps/2026-10-26-barstock/docs/aso/store-audit.md`) shows the usual findings: a blank
data-safety form beside Billing, the policy missing from both places, an About screen claiming a link
that does not exist, and camera/ML Kit dependencies with no consumer.

## Honest limits

A static check proves a declaration exists and is well-formed - never that it is true. The
client-secret scan cannot claim an APK is secret-free (a key fetched at launch is beyond a
line-oriented scan), 16 KB readiness is measured only from a built artifact, and the data-safety
answers still need a human to confirm them against the merged manifest and SDK list. The owner's
release approval is the decision point; this pass only makes sure he is asked with the evidence on
the table.
