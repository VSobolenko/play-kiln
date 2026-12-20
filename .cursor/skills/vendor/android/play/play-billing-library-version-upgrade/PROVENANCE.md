# Provenance: play-billing-library-version-upgrade

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `play/play-billing-library-version-upgrade/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/google/play/billing/release-notes.md` | 80434 |
| `references/migration-logic.md` | 4577 |
| `references/version-checklist.md` | 3405 |
| `SKILL.md` | 5656 |
| **Total** | **94072** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Billing is a first-class capability (capabilities/billing, .cursor/rules/dependency-freshness.mdc: never downgrade Billing to escape a Fragment notice), so this upgrade guide is directly applicable; the floor is still declared in scripts/lib/play-dependency-floors.json.
