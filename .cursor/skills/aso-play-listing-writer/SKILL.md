---
name: aso-play-listing-writer
description: Write or audit a Google Play listing (title, short and full description, per-locale) for a finished app. Use in the release phase or whenever store copy must be written, localised or checked against what the app actually ships.
---

# ASO: writing a Play listing

Input: the shipped app (its strings, capabilities, and `naming.json`) - not the idea. Every sentence
must be true of the APK in `dist/`, in every locale.

## Sources of truth

- Caps and asset windows: `scripts/lib/play-assets.json` (`listing.title` 30, `shortDescription` 80,
  `fullDescription` 4000, counted as code points; release notes 500). Never restate a number in copy
  guidance - read it there.
- The title: the recorded decision, one entry per locale in `naming.json` `chosen.titles`. The listing
  title **equals** that string; do not re-invent it.
- The slot's own ASO playbook (`apps/<slot>/docs/aso/aso-playbook.md` when present) for this app's
  keyword reasoning, banned claims and moderation risks.
- Policy text and its sources: `docs/research/2026-10-01-play-title-policy-and-aso.md`,
  `docs/app-naming.md`, `.cursor/rules/store-copy.mdc`.

## Title (<= 30, every locale)

- Exactly the `naming.json` title for that locale, e.g. `BarStock: Cut Planner`.
- No emoji, no repeated special characters, no ALL CAPS beyond the brand, no ranking/price/promo text,
  no competitor's name, no keyword stuffing.
- Measure each locale; full-width characters count the same as half-width. Keep slack.

## Short description (<= 80, every locale)

- The one sentence shown first and in search results: the job in the user's words, carrying what the
  title left out. One claim, no keyword pile.
- No price, no rank, no emoji, no "free"/"no ads" as a hook.

## Full description (<= 4000, every locale)

Recommended shape:

1. Hook - one or two lines, the job and the outcome.
2. Benefits - 3-5 bullets, one benefit each, what changes for the user.
3. Feature list - grouped by the app's real areas, naming only shipped capabilities, and saying
   which are free and which are behind the unlock.
4. How it works - a short numbered flow.
5. Privacy/offline paragraph - what stays on the device, what talks to Play.
6. Who it is for.
7. A truthful disclaimer line if the app's output is a plan rather than a guarantee.

## Banned tone and claims

- Unfinished tone: "first release", "coming soon", "WIP", "under development", "скоро добавим",
  "в разработке". Describe what works now (`.cursor/rules/store-copy.mdc`).
- Unprovable superlatives: "optimal", "zero waste", "industry-certified", "best", "#1", or a
  guaranteed saving. If the app cannot show it under stated conditions, do not write it.
- Any AI claim when the app has no AI feature.
- A price in the text - Play shows the localised price itself.

## Localisation

- `en-US` is the default; `ru-RU` is the additional locale the Dark Factory ships (`play-assets.json`
  `locales`). Author each locale by hand; never paste a machine translation.
- A locale is listed only when the app has a `values-<locale>/` tree behind it
  (`.cursor/rules/localization.mdc`).
- Keep Play Console's automatic string translation **off** for every language the slot translates.

## Write, then validate

1. Author `store/listing.json` (and the human-readable `store/listing.md`).
2. `python scripts/store/render.py --init` writes a draft when none exists.
3. `python scripts/store/validate.py --slot <slug>` is the validator: caps, tone, placeholder hosts
   and title agreement. A TODO in the listing is a failing row, not a draft.
4. `node scripts/check-naming.mjs --slot <slug>` checks the shipped name against the pack.

## Done criterion (it must be able to fail)

- Every locale fits title/short/full caps with slack, measured.
- No prohibited token (`best`, `#1`, `free`, emoji, ALL CAPS beyond the brand) in title or short.
- Every described feature maps to something the shipped app actually does - read it against the
  build, and drop or mark anything unshipped.
- The title equals `naming.json`'s entry for that locale.
- `python scripts/store/validate.py --slot <slug>` reports no listing failure.

Length alone is not the bar: a listing that fits and describes a different app is the defect.
