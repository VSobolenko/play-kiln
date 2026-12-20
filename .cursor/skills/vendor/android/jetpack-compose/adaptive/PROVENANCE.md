# Provenance: adaptive

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `jetpack-compose/adaptive/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/develop/ui/compose/layouts/adaptive/flexbox/container-behavior.md` | 9349 |
| `references/android/develop/ui/compose/layouts/adaptive/flexbox/get-started.md` | 2638 |
| `references/android/develop/ui/compose/layouts/adaptive/flexbox/index.md` | 6132 |
| `references/android/develop/ui/compose/layouts/adaptive/flexbox/item-behavior.md` | 8504 |
| `references/android/develop/ui/compose/layouts/adaptive/grid/container-properties.md` | 16219 |
| `references/android/develop/ui/compose/layouts/adaptive/grid/get-started.md` | 2147 |
| `references/android/develop/ui/compose/layouts/adaptive/grid/index.md` | 4253 |
| `references/android/develop/ui/compose/layouts/adaptive/grid/item-properties.md` | 5756 |
| `references/android/develop/ui/compose/layouts/adaptive/mediaquery/index.md` | 14317 |
| `references/android/guide/navigation/navigation-3/recipes/material-listdetail.md` | 6513 |
| `references/android/guide/navigation/navigation-3/save-state.md` | 6011 |
| `references/android/studio/preview/compose-screenshot-testing-with-testsuites.md` | 7389 |
| `references/custom_cursors.md` | 4351 |
| `references/foldable-tabletop.md` | 3875 |
| `references/keyboard_shortcuts.md` | 6166 |
| `references/letterboxing.md` | 1570 |
| `references/tooltips.md` | 4266 |
| `SKILL.md` | 22597 |
| **Total** | **132053** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Adaptive layouts are part of PlayKiln's UI baseline (.cursor/rules/uiux-baseline.mdc via scripts/core/uiux.mjs: a multi-destination slot reads the window size class), so this is directly applicable guidance next to the already-vendored jetpack-compose-performance skill.
