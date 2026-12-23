---
name: play-store-listing
description: Produce and audit a PlayKiln slot's Google Play listing pack (listing.json/listing.md copy, privacy, graphics, checklist) against Play's metadata rules and the Dark Factory ASO playbook. Use in the /release phase, after the owner has approved the revision.
---

# Play Store listing pack

Release-phase work. Rendering assets and capturing screenshots requires the owner's recorded
approval (`.cursor/rules/release-gate.mdc`); drafting copy with `scripts/store/render.py --init` and
validating an existing pack with `scripts/store/validate.py` are safe during development.

Create `apps/<slot>/store/`:

| File | Content |
|------|---------|
| `listing.json` | The machine contract: `defaultLocale`, per-locale `title` / `shortDescription` / `fullDescription`, `contactEmail`, `privacyPolicyUrl`. Read by `scripts/store/model.py`, measured by `scripts/store/validate.py` |
| `listing.md` | The human-readable copy beside it: title, short and full description, category, tags |
| `privacy.md` | Privacy policy text (data collected, permissions, contact); hosted by `node scripts/publish-privacy.mjs --slot <slug>` |
| `data-safety.md`, `review-notes.md`, `release-notes.md` | Play declarations, reviewer access, and Play's multi-language release-note block (500 chars per language) |
| `graphics.md` | Specs for the icon 512×512, feature graphic 1024×500 and the screenshot sets |
| `checklist.md` | Pre-upload checklist (content rating, target audience, declarations) |
| `assets/` | Rendered images per the store-pack contract in `AGENTS.md` |

## Locales

- `en-US` is the default store locale; `ru-RU` is the supported additional one
  (`scripts/lib/play-assets.json` → `locales`). Both are written from the first commit: a slot is
  born multilingual (`.cursor/rules/localization.mdc`), never "ru only when the idea is
  Russian-first".
- Title, short and full description are per-language fields; author each by hand, never
  machine-translate the title (`docs/app-naming.md`).
- Play Console's automatic string translation stays OFF for every language the slot already
  translates: enabling it *overrides* the existing translations ("Any existing translations for
  these languages will be overridden",
  <https://support.google.com/googleplay/android-developer/answer/9844778?hl=en>) and switching it
  back off discards them.

## Rules

- No trademarked third-party brand names in titles unless the human owns them.
- Descriptions must match the shipped build (no vaporware claims).
- Finished-product tone, never "first release" / "coming soon" / "WIP" (`.cursor/rules/store-copy.mdc`).
- Prefer Codex peer for image generation; Cursor peer for accuracy vs code.

## Before you call it done

- [ ] Title measured per locale: ≤ 30 characters including spaces (full-width counts as half-width), with ≥ 5 characters of slack for the longer locale.
- [ ] Short description ≤ 80 characters; full description ≤ 4000 characters.
- [ ] No emoji, no ALL CAPS beyond the brand, no ranking/price/promo tokens (`#1`, "Best of Play", "Free", "10% off"), no keyword stuffing.
- [ ] Every feature the copy describes exists in the shipped build.
- [ ] `contactEmail` is `v.sobolenko.vs@gmail.com` (`contactEmail` in `scripts/lib/play-assets.json`, read as `DEFAULT_CONTACT_EMAIL` by `scripts/store/model.py`).
- [ ] `privacyPolicyUrl` is a real public HTTPS URL from `node scripts/publish-privacy.mjs --slot <slug>` (never `example.com` or localhost), and the app opens the same URL (`node scripts/check-in-app-policy.mjs --slot <slug>`).

The limits are defined once in `scripts/lib/play-assets.json` (`listing`) and resolved by
`scripts/store/model.py`; never restate a number in a copy review.

## Where the depth lives

- `apps/2026-10-26-barstock/docs/aso/aso-playbook.md` is a working ASO playbook written for this
  Dark Factory: title policy with its sources, short/full-description structure, localisation, graphics
  requirements, moderation issues and pre/post-upload checklists. Read it instead of re-deriving the
  rules here.
- `python scripts/store/validate.py --slot <slug>` is the pack's read path: text limits, tone,
  placeholder hosts, assets and provenance, as PASS/FAIL rows.
- `node scripts/verify.mjs --slot <slug>` is the slot gate. The ASO listing check, when present in
  `scripts/core/`, has no separate entry point and runs there with the rest.
