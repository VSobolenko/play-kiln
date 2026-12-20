---
name: "/aso-audit"
id: "aso-audit"
category: "Review"
description: "ASO audit for one slot: listing copy, machine checks, Play policy risks, ranked actions"
---

# /aso-audit — App Store Optimisation audit

Audits one slot's Play listing and reports. It **never edits the listing, renders store assets,
signs or uploads** as part of the audit: a fix is a separate, approved change
(`.cursor/rules/release-gate.mdc`).

Usage: `/aso-audit <slug>`

## 1. Read the inputs

- `.cursor/skills/play-store-listing/SKILL.md` (and
  `.cursor/skills/aso-play-listing-writer/SKILL.md` for the copy rules).
- The slot's ASO docs when present: `apps/<slug>/docs/aso/aso-playbook.md`,
  `apps/<slug>/docs/aso/market-and-aso-evidence.md`,
  `apps/<slug>/docs/aso/store-audit.md`.
- `apps/<slug>/store/listing.json` and `store/listing.md`, `apps/<slug>/naming.json`,
  `apps/<slug>/store/privacy.md`, `store/data-safety.md`, `store/review-notes.md`.

Caps are never restated: they live in `scripts/lib/play-assets.json` (`listing`: title,
shortDescription, fullDescription, counted as code points) and are resolved once by
`scripts/store/model.py`. The listing title must equal the string `naming.json` recorded.

## 2. Run the machine checks and paste their real output

Never hand-write a PASS. Paste the command and its actual stdout/stderr.

```bash
# Preferred once aso.listing is wired into the policy group in scripts/core/index.mjs.
# Check first: rg "aso" scripts/core/index.mjs
node scripts/verify.mjs --slot <slug> --only policy

# Fallback while aso.listing is not wired: name the module directly.
# checkAso() walks every slot that has a listing; read the row(s) for <slug>.
node --input-type=module -e "import('./scripts/core/aso.mjs').then(m=>console.log(JSON.stringify(m.checkAso(),null,2)))"

# When the pack exists (apps/<slug>/store/):
python scripts/store/validate.py --slot <slug>
```

If `store/` does not exist yet, record that check as **UNVERIFIED** with the reason, never as a pass.
`UNVERIFIED` and `SKIP` are not `PASS`.

## 3. Dispatch two subagents in ONE message

Only when subagents are available; otherwise run both reviews yourself and say so.

- **ASO copy reviewer** (general-purpose, reference
  `.cursor/skills/aso-play-listing-writer/SKILL.md`): compare `store/listing.json` / `listing.md`
  with the competitors measured in `docs/aso/market-and-aso-evidence.md`, then propose title /
  short / full drafts **with measured character counts per locale** (count code points:
  `[...text].length`) against the caps in `scripts/lib/play-assets.json`. Every described feature
  must exist in the shipped app.
- **Play policy auditor** (the `play-auditor` role, `.cursor/agents/play-auditor.md`, read-only):
  read the pack for Metadata policy violations (title cap, emoji, ALL CAPS beyond the brand,
  ranking/price text, keyword stuffing), Data safety mismatches against code and SDKs, and privacy
  policy gaps (public HTTPS URL + reachable inside the app).

Each brief is self-contained: repo path, target files, the exact command that proves a claim, and
the claim-ledger duty of `.cursor/rules/grounded-claims.mdc`.

## 4. Write the report

Path: `apps/<slug>/docs/aso/aso-audit-<YYYY-MM-DD>.md` (create the directory if needed). Sections:

1. **Verdict** — one of `READY`, `NOT READY`, `BLOCKED`, citing the rows it rests on. A green
   verdict needs green machine output; a TODO in the listing is a failing row, not a draft.
2. **Machine-check output** — verbatim, per command, with the exit status.
3. **Copy recommendations** — title / short / full drafts per locale with measured lengths and the
   slack left against each cap; rejected alternatives with the reason.
4. **Policy risks** — Metadata policy, Data safety, privacy policy, each with `file:line` evidence.
5. **Ranked action list** — P0 / P1 / P2, one row per finding: problem, evidence, risk,
   recommendation.

No claim without its evidence: a row without a `path:line` or a command is labelled `UNVERIFIED`.

## 5. Stop

The audit ends with the report. Do not edit the listing, render assets, build, sign or upload;
hand the ranked list to the owner and wait for an explicit instruction.
