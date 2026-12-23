# PlayKiln — a Dark Factory for Android / Google Play

PlayKiln is a **Dark Factory**: an autonomous Dark Factory for Android / Google Play apps. Input is
**nothing** (a blank brief) or a single idea; the loop does the whole job end to end —
measured market recon → economic plan + promise contract + naming contract → OpenSpec
specification → isolated slot → Kotlin/Compose implementation → unit tests + source and
on-device verification → signed APK/AAB + store pack + screenshots → `/eval` grading →
Play Console submission and Publish → post-ship outcome reading, kill/iterate, and lessons
written to committed memory so the next round starts smarter. It is not a single app
repository; the product is the Dark Factory itself.

The canonical identity document is [`DARK_FACTORY.md`](DARK_FACTORY.md).

## Two-minute path

```bash
node scripts/kiln-status.mjs
# Then ask the agent:
# /forge [<brief>]           from nothing (or a brief) to a published app
# /ship <your app idea>      the same pipeline when an idea is already in hand
```

| Stage | What happens | Owner |
|---|---|---|
| Recon | measured demand → idea proposal | Agent, per `.cursor/rules/ideation-gate.mdc` |
| Plan | `economics.json`, `differentiators.json`, `naming.json` | Agent |
| **Debug checkpoint 1 (temporary)** | approve the plan and its price | Human (temporary debug stop) |
| Spec | OpenSpec change at `openspec/changes/app-<slug>/` | Agent |
| Build | `scripts/new-slot.mjs` → isolated slot → Codex workers implement (GitHub Copilot CLI is a second worker channel) | Dark Factory |
| Verify | unit tests plus `verify.mjs --build` (debug APK, no signing) | Dark Factory |
| **Debug checkpoint 1.5 (temporary)** | approve the product / release | Human (temporary debug stop) |
| Release | `prepare-release.mjs` → `store/render.py` → `media-capture.mjs` | Dark Factory |
| Grade | `verify.mjs --build` → `/eval` | Dark Factory |
| **Debug checkpoint 2 (temporary)** | authorize publish; after a yes the agent walks Play Console and presses Publish | Human (temporary debug stop) |
| Earn | outcome reading vs the plan's kill criteria — land or archive | Money owner |

## Debug checkpoints (temporary)

While the Dark Factory is being tuned, three **debug checkpoints** — temporary debugging features,
not the definition of the Dark Factory — still stop the loop:

1. **Plan / idea approval.**
2. **Product / release approval**, recorded by `approve-release.mjs` and bound to a digest of the
   app's build inputs.
3. **Publish authorization** — the agent asks whether it may publish, and on a yes drives Play
   Console itself.

They are enforced by code today (`scripts/approve-release.mjs`,
`scripts/lib/release-approval.mjs`, `.cursor/rules/release-gate.mdc`) and will be removed once
the process proves self-sufficient. The autonomous contour (`scripts/run-autonomy.mjs`, role
cards under `harness/autonomy/roles/`, committed memory under `harness/autonomy/memory/`) is the
loop they will stop interrupting.

**The product of this Dark Factory is revenue, not green gates.** Stages after the plan check that
the APK builds and that the store pack is complete and truthful; none of them can tell you
whether anyone will pay. That is why a slot cannot be scaffolded without a validated
`economics.json`:

```bash
node scripts/check-economics.mjs --slot <slug>      # is there a real revenue mechanism
node scripts/check-economics.mjs --economics docs/ideation/plans/<slug>.economics.json
```

The debug stop is one command today, and it is the owner's:

```bash
node scripts/approve-release.mjs --check  --slot <slug>   # is this revision approved?
node scripts/approve-release.mjs --slot <slug> --note "<owner's own words>"
node scripts/approve-release.mjs --revoke --slot <slug>   # always safe
```

The approval is bound to a digest of the app's build inputs, so editing the app after approving
it invalidates the approval automatically — `prepare-release.mjs`, `store/render.py`'s rendering
paths and `media-capture.mjs` all refuse until you approve the revision you actually reviewed.
The rule is [`.cursor/rules/release-gate.mdc`](.cursor/rules/release-gate.mdc).

The contract is [`docs/slot-economics.md`](docs/slot-economics.md), and candidate ideas
awaiting a decision live in [`docs/ideation/`](docs/ideation/).

An example the owner gives describes a **shape**, never a topic. The Dark Factory's first real slot
failed because a calculator offered as an illustration became the strategy:
[`docs/reviews/2026-09-26-slot-1-economics-postmortem.md`](docs/reviews/2026-09-26-slot-1-economics-postmortem.md).

New slots come from [`scaffold/android-compose/`](scaffold/android-compose/) and are
created under `apps/<date>-<slug>/` with a unique `com.gexetr.<slug>`
`applicationId` — the developer account's existing Play namespace.

The Dark Factory tests itself, so a broken script cannot reach a slot:

```bash
node scripts/verify.mjs              # every project-wide check, in one process
node scripts/verify.mjs --slot <slug> # the same, plus the slot's pack, icon, apk and project checks
```

Every check and every surviving regression suite, with the exact command that runs it, is listed in
[`docs/factory-checks.md`](docs/factory-checks.md). The knowledge lives there rather than in a runner:
the old `scripts/selftest.mjs` was itself a test runner running test runners, and it was retired on
2026-09-30 (`openspec/changes/reduce-factory-to-core/`).

Read the agent contract in [`AGENTS.md`](AGENTS.md), the Russian operator brief in
[`MISSION.md`](MISSION.md), the Dark Factory manifest in [`FACTORY.md`](FACTORY.md), the Dark Factory
identity in [`DARK_FACTORY.md`](DARK_FACTORY.md), and the live-release handoff in
[`docs/play-publishing-playbook.md`](docs/play-publishing-playbook.md).
