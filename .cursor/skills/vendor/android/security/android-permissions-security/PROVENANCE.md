# Provenance: android-permissions-security

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `security/android-permissions-security/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/guide/topics/manifest/permission-element.md` | 6501 |
| `references/android/guide/topics/permissions/overview.md` | 10610 |
| `references/android/privacy-and-security/risks/sender-of-pending-intents.md` | 3819 |
| `references/android/training/data-storage/shared/photo-picker/index.md` | 16317 |
| `references/android/training/permissions/requesting.md` | 38685 |
| `SKILL.md` | 30096 |
| **Total** | **106028** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Permission minimisation is an explicit PlayKiln rule (AGENTS.md "Play compliance floor", .cursor/rules/security-devsecops.mdc), and the play-auditor role audits it; this guide supports that audit with no gate change.
