# Provenance: ml-kit-genai-prompt-api

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `device-ai/ml-kit-genai-prompt-api/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/function-calling.md` | 4296 |
| `references/get-started.md` | 10761 |
| `references/prefix-caching.md` | 5627 |
| `references/prompt-design.md` | 3612 |
| `references/prompt-optimization.md` | 4653 |
| `references/structured-output.md` | 10320 |
| `references/system-instructions.md` | 3339 |
| `SKILL.md` | 4995 |
| **Total** | **47603** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

The ML Kit prompt API is a way to run on-device generative features without a client secret, which aligns with .cursor/rules/client-secrets.mdc; the guide is the authority for using it correctly.
