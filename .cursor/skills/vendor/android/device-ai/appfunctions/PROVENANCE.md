# Provenance: appfunctions

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `device-ai/appfunctions/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/adb-interaction-testing.md` | 4248 |
| `references/context.md` | 1614 |
| `references/feature-discovery-analysis.md` | 3297 |
| `references/implementation-configuration.md` | 14125 |
| `references/kdoc-refinement-optimization.md` | 4770 |
| `references/migrate-to-service-entry-point.md` | 12656 |
| `SKILL.md` | 5711 |
| **Total** | **46421** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

On-device AI functions are a legitimate slot capability under .cursor/rules/ideation-gate.mdc (a server or ML backend is admissible, and a local capability is free); this is guidance for wiring them, and any model asset a slot ships is still weighed against bundle size.
