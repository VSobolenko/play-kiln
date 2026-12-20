# Provenance: testing-setup

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `testing/testing-setup/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/develop/ui/compose/testing/common-patterns.md` | 15171 |
| `references/android/studio/preview/compose-screenshot-testing.md` | 12988 |
| `references/android/studio/preview/compose-screenshot-testing-with-testsuites.md` | 7389 |
| `references/android/training/dependency-injection/hilt-testing.md` | 14864 |
| `SKILL.md` | 10232 |
| **Total** | **60644** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Testing setup underlies scripts/run-slot-tests.mjs and the .cursor/rules/device-testing.mdc device run; it is guidance for a slot's own test sources, not a replacement for the factory runner.
