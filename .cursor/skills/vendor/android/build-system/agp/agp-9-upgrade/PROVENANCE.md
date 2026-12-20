# Provenance: agp-9-upgrade

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `build-system/agp/agp-9-upgrade/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/build/migrate-to-built-in-kotlin.md` | 17587 |
| `references/android/build/releases/agp-9-0-0-release-notes.md` | 54270 |
| `references/buildconfig.md` | 1470 |
| `references/ksp-kapt.md` | 1799 |
| `references/paparazzi-gradle-9.md` | 1160 |
| `references/recipes.md` | 2242 |
| `SKILL.md` | 3529 |
| **Total** | **82057** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

PlayKiln pins AGP 9.4.1 with built-in Kotlin (AGENTS.md "Required toolchain"), so an AGP 9 upgrade guide is the authority a builder consults before touching a slot build script; it is guidance only and changes no gate.
