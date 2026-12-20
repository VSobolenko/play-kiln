# Provenance: credential-holder

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `identity/digital-credentials/credential-holder/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/identity/digital-credentials/credential-holder/about-storing-digital-credentials.md` | 3497 |
| `references/android/identity/digital-credentials/credential-holder/handle-credential-issuance.md` | 6842 |
| `references/android/identity/digital-credentials/credential-holder/present-credentials.md` | 13743 |
| `SKILL.md` | 14845 |
| **Total** | **38927** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Credential holder is relevant to a slot that stores or presents user credentials; it sits beside the factory's own signing identity. Guidance only; signing keys remain governed by .cursor/rules/signing-keys.mdc.
