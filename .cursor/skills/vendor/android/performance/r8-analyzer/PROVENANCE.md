# Provenance: r8-analyzer

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `performance/r8-analyzer/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/topic/performance/app-optimization/enable-app-optimization.md` | 16604 |
| `references/CONFIGURATION.md` | 2265 |
| `references/FULL_BUILD_CONFIG_ANALYZER.md` | 4163 |
| `references/INSPECT-RULES.md` | 10139 |
| `references/REPORT_FORMAT.md` | 4124 |
| `scripts/analyze.py` | 8818 |
| `scripts/convert_pb_to_json.py` | 2365 |
| `scripts/keep_radius_pb2.py` | 7899 |
| `SKILL.md` | 6311 |
| **Total** | **62688** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

R8 keep-rule analysis directly supports AGENTS.md's release configuration (full mode, refined keep rules, proguard-android-optimize.txt); it is guidance for keeping minification honest.
