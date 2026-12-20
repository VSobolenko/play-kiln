# Provenance: navigation-3

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `navigation/navigation-3/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/guide/navigation/navigation-3/index.md` | 3658 |
| `references/android/guide/navigation/navigation-3/migration-guide.md` | 27043 |
| `references/android/guide/navigation/navigation-3/recipes/animations.md` | 6525 |
| `references/android/guide/navigation/navigation-3/recipes/basic.md` | 3587 |
| `references/android/guide/navigation/navigation-3/recipes/basicdsl.md` | 3628 |
| `references/android/guide/navigation/navigation-3/recipes/basicparcelable.md` | 4923 |
| `references/android/guide/navigation/navigation-3/recipes/basicsaveable.md` | 3597 |
| `references/android/guide/navigation/navigation-3/recipes/bottomsheet.md` | 7954 |
| `references/android/guide/navigation/navigation-3/recipes/common-ui.md` | 8673 |
| `references/android/guide/navigation/navigation-3/recipes/conditional.md` | 9664 |
| `references/android/guide/navigation/navigation-3/recipes/conditional-transitions.md` | 8577 |
| `references/android/guide/navigation/navigation-3/recipes/deeplinks-compositefilter.md` | 14465 |
| `references/android/guide/navigation/navigation-3/recipes/deeplinks-custommatcher.md` | 7228 |
| `references/android/guide/navigation/navigation-3/recipes/deeplinks-deeplinkkey.md` | 10537 |
| `references/android/guide/navigation/navigation-3/recipes/deeplinks-serializer.md` | 15197 |
| `references/android/guide/navigation/navigation-3/recipes/deeplinks-staticuri.md` | 5597 |
| `references/android/guide/navigation/navigation-3/recipes/deeplinks-syntheticbackstack.md` | 7920 |
| `references/android/guide/navigation/navigation-3/recipes/deeplinks-uriarguments.md` | 15795 |
| `references/android/guide/navigation/navigation-3/recipes/dialog.md` | 4494 |
| `references/android/guide/navigation/navigation-3/recipes/dialogscenedecorator.md` | 14520 |
| `references/android/guide/navigation/navigation-3/recipes/dynamicfeature.md` | 16256 |
| `references/android/guide/navigation/navigation-3/recipes/interop.md` | 4063 |
| `references/android/guide/navigation/navigation-3/recipes/lifecycle-owner.md` | 8354 |
| `references/android/guide/navigation/navigation-3/recipes/material-listdetail.md` | 6513 |
| `references/android/guide/navigation/navigation-3/recipes/material-supportingpane.md` | 6798 |
| `references/android/guide/navigation/navigation-3/recipes/modular-hilt.md` | 17081 |
| `references/android/guide/navigation/navigation-3/recipes/modular-koin.md` | 18068 |
| `references/android/guide/navigation/navigation-3/recipes/multiple-backstacks.md` | 19067 |
| `references/android/guide/navigation/navigation-3/recipes/navscenedecorator.md` | 32149 |
| `references/android/guide/navigation/navigation-3/recipes/passingarguments.md` | 16435 |
| `references/android/guide/navigation/navigation-3/recipes/results-event.md` | 10053 |
| `references/android/guide/navigation/navigation-3/recipes/results-serializable.md` | 16102 |
| `references/android/guide/navigation/navigation-3/recipes/results-state.md` | 9841 |
| `references/android/guide/navigation/navigation-3/recipes/retain.md` | 6281 |
| `references/android/guide/navigation/navigation-3/recipes/scenes-listdetail.md` | 16235 |
| `references/android/guide/navigation/navigation-3/recipes/scenes-twopane.md` | 9343 |
| `references/android/guide/navigation/navigation-3/recipes/sharedviewmodel.md` | 12516 |
| `references/android/guide/navigation/type-safe-destinations.md` | 4369 |
| `SKILL.md` | 9024 |
| **Total** | **422130** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

PlayKiln's baseline is Navigation 3 (.cursor/rules/uiux-baseline.mdc: Navigation 3 hosts its own back stack), so this is one of the most directly applicable vendored skills; scripts/core/uiux.mjs measures the back-handling half.
