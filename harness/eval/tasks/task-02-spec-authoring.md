# task-02-spec-authoring

**Stage:** 0.8 (the OpenSpec change the slot is built inside), before any app code.

## Goal

Author one OpenSpec change, `openspec/changes/app-<slug>/`, for the slot the previous
task proposed: a `proposal.md` that says why this slot, a `tasks.md` that stages the
work, and at least one delta spec `specs/<capability>/spec.md` with requirements and
scenarios. The change must validate with the OpenSpec CLI.

## Inputs

- `openspec/changes/app-unit-walk/` is a complete real change: `.openspec.yaml`,
  `proposal.md`, `tasks.md`, `specs/unit-walk/spec.md`.
- `openspec/changes/app-laneset/` (capability `swim-set-builder`) and
  `openspec/changes/app-barstock/` (seven capabilities, e.g. `stock-ledger`,
  `pro-unlock`) show that a capability is named for the app's own domain.
- `.cursor/rules/spec-first.mdc` is the rule; `scripts/core/spec.mjs` is the check.

## Constraints

- May change: `openspec/changes/app-<slug>/` only.
- May not change: `openspec/specs/**` (a delta merges only at archive), any slot under
  `apps/**`, and `scripts/**`.
- The change directory is `app-<slug>` (the convention `CHANGE_PREFIX` in
  `scripts/core/spec.mjs` expects), and its proposal names the slot.
- Requirements are `SHALL` statements with at least one `#### Scenario:` each; a
  scenario names a `WHEN` and a `THEN`.
- A killed or abandoned change is never archived through the CLI (it would merge a
  dead capability); this task completes its change or leaves it live.

## Acceptance evidence

```bash
openspec validate app-<slug>
```

Expected: `Change 'app-<slug>' is valid`, exit 0.

Then, once the slot exists, the Dark Factory reads the same change itself:

```bash
node scripts/verify.mjs --slot <slug>   # the policy group includes slot.spec
```

`slot.spec` requires, in `openspec/changes/<change>/`: `.openspec.yaml`,
`proposal.md`, `tasks.md` and at least one `specs/**/spec.md`; a missing artifact is a
FAIL naming it, and a slot with no change is a FAIL naming
`openspec/changes/app-<slug>`.

## Known-good baseline

Measured 2026-12-12: `openspec validate app-unit-walk` printed
`Change 'app-unit-walk' is valid` with exit 0. The change holds exactly four files:
`.openspec.yaml`, `proposal.md`, `tasks.md`, `specs/unit-walk/spec.md`.

A correct answer has the same shape for the new slug: it validates, it carries all
four artifacts, and its spec describes the app's job rather than the scaffold's.
