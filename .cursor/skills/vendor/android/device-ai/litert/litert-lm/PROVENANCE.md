# Provenance: litert-lm

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `device-ai/litert/litert-lm/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/google/play/on-device-ai.md` | 37766 |
| `references/get-a-model.md` | 2225 |
| `SKILL.md` | 18224 |
| **Total** | **58215** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

On-device language models are a local, free capability a slot may use as its core; the guide matters for packaging and runtime cost of LiteRT-LM, which a slot must state in its revenue arithmetic before adopting.
