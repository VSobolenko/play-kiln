# Provenance: migrate-xml-views-to-jetpack-compose

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `jetpack-compose/migration/migrate-xml-views-to-jetpack-compose/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/analysis-of-the-project-and-layout.md` | 3133 |
| `references/android/develop/ui/compose/designsystems/migrate-xml-theme-to-compose.md` | 8259 |
| `references/android/develop/ui/compose/migrate/interoperability-apis/compose-in-views.md` | 12304 |
| `references/android/develop/ui/compose/migrate/interoperability-apis/views-in-compose.md` | 12528 |
| `references/android/develop/ui/compose/setup-compose-dependencies-and-compiler.md` | 7286 |
| `references/identify-optimal-xml-candidate.md` | 1667 |
| `references/xml-layout-migration.md` | 3564 |
| `SKILL.md` | 5434 |
| **Total** | **54175** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

PlayKiln never ships XML View layouts for new screens (AGENTS.md "Defaults to suppress"), so this migration guide is mainly useful when reading an incumbent or a legacy snippet; guidance only.
