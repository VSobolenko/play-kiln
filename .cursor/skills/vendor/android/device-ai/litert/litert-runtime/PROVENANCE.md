# Provenance: litert-runtime

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `device-ai/litert/litert-runtime/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/google/play/on-device-ai.md` | 37766 |
| `references/migration.md` | 19065 |
| `references/play-services.md` | 11027 |
| `references/verify.md` | 3559 |
| `SKILL.md` | 27473 |
| **Total** | **98890** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

The LiteRT runtime is the foundation under any on-device ML slot; the guide informs native-library and 16 KB page-size decisions that scripts/check-16k.py measures on the built artifact.
