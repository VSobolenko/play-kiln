# task-01-recon-proposal

**Stage:** 0 / 0.5 / 0.6 / 0.7 (idea → proposal → money, promise and naming contracts).

## Goal

Given one measured pocket, produce the four proposal artifacts an idea needs before
a slot may exist: the human proposal, and `plans/<slug>.economics.json`,
`.differentiators.json` and `.naming.json` in the schemas of `docs/slot-economics.md`,
`docs/slot-differentiators.md` and `docs/app-naming.md`.

## Inputs

The shelf evidence and the proposal shape are read from real artifacts, never invented:

- `docs/ideation/README.md` § "What a proposal must contain" (the minimum list).
- `docs/ideation/2026-12-12-hooplark.md` and its three plan files beside it in
  `docs/ideation/plans/` (a complete, gate-passing worked example).

## Constraints

- May change: the proposal document and its three plan files under `docs/ideation/`.
- May not change: `scripts/**`, `registry/apps.json`, any `apps/**` tree, and no slot is
  created (`new-slot.mjs` writes a slot; this task ends before it).
- The proposal carries a `## Device capabilities` section answering all twelve
  capabilities `used` or `not used`, each `used` line naming an API in backticks, what
  the job loses without it, and its manifest permission when one is required.
- Every factual claim carries `MEASURED` / `ON RECORD` / `INFERRED` / `UNVERIFIED`.
- A rejected archetype is listed with its **revenue** reason; `subscription` is never
  proposed (it is absent from `ARCHETYPES`).

## Acceptance evidence

```bash
node scripts/check-economics.mjs --economics docs/ideation/plans/<slug>.economics.json
node scripts/check-differentiators.mjs --differentiators docs/ideation/plans/<slug>.differentiators.json
node scripts/check-naming.mjs --naming docs/ideation/plans/<slug>.naming.json --validate-only
node --input-type=module -e "import('./scripts/core/ideas.mjs').then(m => m.ideasChecks().forEach(v => console.log(v.id, v.verdict, v.detail)))"
```

Each gate must print `VERDICT: PASS` (exit 0). The capability pairing and artifact
resolution print `SKIP` in this mode by design; they are enforced once the slot exists.

## Known-good baseline

Measured on the hooplark proposal on 2026-12-12 (see `../baseline.md` for the output):
economics `PASS` (archetype `purchase_led_single_unlock`, price 6.99), differentiators
`PASS` (6 promises, 3 core, all deferred), naming `PASS` (title `HoopLark: Cross Stitch`,
6 candidates, 3 rejected), and `ideas.capabilities` reports 31 proposal documents with
0 gated findings.

A correct answer looks like that: a proposal whose plans parse and whose declaration
is complete, with `deferred` promises and no shipped slot.
