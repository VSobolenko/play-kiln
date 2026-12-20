# Provenance: android-jni-security

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `security/android-jni-security/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/ndk/guides/jni-tips.md` | 43532 |
| `references/android/privacy-and-security/risks/hardcoded-cryptographic-secrets.md` | 5531 |
| `references/android/privacy-and-security/risks/use-of-native-code.md` | 4579 |
| `SKILL.md` | 30481 |
| **Total** | **84123** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

JNI security matters for any slot shipping native code, which also has to clear the 16 KB page-size check; guidance only.
