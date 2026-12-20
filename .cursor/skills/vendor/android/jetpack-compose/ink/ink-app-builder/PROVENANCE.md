# Provenance: ink-app-builder

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `jetpack-compose/ink/ink-app-builder/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/develop/ui/compose/touch-input/stylus-input/ink-api-brush-apis.md` | 5135 |
| `references/android/develop/ui/compose/touch-input/stylus-input/ink-api-draw-stroke.md` | 2038 |
| `references/android/develop/ui/compose/touch-input/stylus-input/ink-api-geometry-apis.md` | 1184 |
| `references/android/develop/ui/compose/touch-input/stylus-input/ink-api-setup.md` | 1174 |
| `references/android/develop/ui/compose/touch-input/stylus-input/ink-api-state-preservation.md` | 11662 |
| `references/drawing-and-brushes.md` | 9197 |
| `references/editing-and-architecture.md` | 10463 |
| `references/persistence-and-advanced.md` | 10949 |
| `SKILL.md` | 15370 |
| **Total** | **67172** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Ink is a newer Compose drawing library; it is relevant if a slot draws (a chart, a sketch, a signature), and .cursor/rules/visual-identity.mdc already expects slot-owned components rather than library defaults. It changes no gate.
