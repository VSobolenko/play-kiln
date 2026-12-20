# Provenance: play-policy-insights

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `play/play-policy-insights/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `resources/common_mandates.md` | 6127 |
| `resources/compliance_report_template.md` | 3204 |
| `resources/critic.md` | 4293 |
| `resources/goal_data_safety.md` | 10420 |
| `resources/goal_permissions_and_apis.md` | 26352 |
| `resources/goal_user_account.md` | 5262 |
| `resources/policies.json` | 13159 |
| `resources/scanner_config.json` | 26066 |
| `scripts/generate_report.py` | 28402 |
| `scripts/orchestrator.py` | 51501 |
| `scripts/play_store_scraper.py` | 12303 |
| `scripts/scanner.py` | 9287 |
| `scripts/template_engine.py` | 7129 |
| `SKILL.md` | 8519 |
| **Total** | **212024** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Play policy is the compliance floor every slot must clear (AGENTS.md "Play compliance floor"), and the play-auditor role exists for it; this guide is a second authority beside docs/play-console-checklist.md. It changes no gate.
