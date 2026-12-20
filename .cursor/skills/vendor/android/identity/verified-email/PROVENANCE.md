# Provenance: verified-email

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `identity/verified-email/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/identity/credential-manager/index.md` | 5366 |
| `references/android/identity/digital-credentials/credential-verifier/request-credential.md` | 9623 |
| `references/android/identity/digital-credentials/email-verification.md` | 9322 |
| `references/android/identity/digital-credentials/email-verification-implementation.md` | 14529 |
| `references/android/identity/digital-credentials/index.md` | 9387 |
| `references/android/identity/passkeys/create-passkeys.md` | 20104 |
| `references/android/identity/sign-in/credential-manager-webview.md` | 3974 |
| `SKILL.md` | 19943 |
| **Total** | **92248** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Verified email is the other common account handoff; a slot with accounts also owes in-app and web account deletion under AGENTS.md "Play compliance floor". The guide covers the credential side only.
