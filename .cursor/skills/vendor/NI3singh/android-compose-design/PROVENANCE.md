# Provenance

Vendored verbatim. Do not edit the upstream files; record any local change in a
`MODIFICATIONS.md` beside this record instead.

| Field | Value |
|---|---|
| Upstream repository | https://github.com/NI3singh/android-compose-design-skill |
| Source URL | https://github.com/NI3singh/android-compose-design-skill |
| Ref | branch `main`, pinned at commit `9a9f6c4f7afff72a4d38304add19b2eb740693e5` (commit date 2026-06-04) |
| Raw base | https://raw.githubusercontent.com/NI3singh/android-compose-design-skill/9a9f6c4f7afff72a4d38304add19b2eb740693e5/ |
| Fetch date | 2026-12-12 |
| Licence | MIT (upstream `LICENSE`, 1068 bytes) — full text in `LICENSE.txt` |
| Owner | NI3singh |

## Files

| File | Bytes | SHA-256 |
|---|---|---|
| `SKILL.md` | 9840 | `304dcae45c22d8a3af8b8466e09c4fa0cba71d374c3f6bfa8d0e32c951124471` |
| `references/theming.md` | 7183 | `bb80a49f698620b02d640afeb66685fc3d2c0baa70b2685294257714409e47b5` |
| `references/composition.md` | 6052 | `4c5b81491022f926f13be9b3986f27f434144886bd0f0f27aa33f5cf2c45e7b6` |
| `references/motion.md` | 3196 | `8f904ab6c6ad4fc8d5cfc01f78f0f7c95277d23fa1dc54c4d1bc0fb00cd09ecb` |
| `LICENSE.txt` | 1068 | `f016877389f42aca07856395c91afef4b25c14bfa2802d8b2c490b69b5b2dbf3` |

Every byte count was cross-checked against the size GitHub's contents API reports
for the same blob; all match.

## How it applies to PlayKiln slots

This is the design-intent counterpart to `.cursor/rules/visual-identity.mdc`: its
"generic-Compose tell" list (one accent on everything, untouched Roboto
typography, one corner radius, a column of identical cards, stock glyphs as the
whole language, flat and static) is a checklist of exactly the failures that rule
bans, and its theming/composition/motion references give a generator concrete
Compose moves for escaping them while keeping Material 3's accessibility wins.
It is a useful companion when a slot declares `store/studio.json` and then has to
carry that identity into the app's own `Color.kt`/`Type.kt`/`Shapes.kt`.
`references/motion.md` supports `ui-ux-baseline.mdc`'s "screens animate"
requirement. It does not address settings surfaces or localisation
(`.cursor/rules/app-settings.mdc`, `.cursor/rules/localization.mdc`), and its
advice is design judgement, not a gate: `scripts/core/palette.mjs` and
`visual-qa.py` remain the measurable checks.
