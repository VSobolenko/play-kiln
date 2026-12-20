# Provenance: android-profiler

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `profilers/android-profiler/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/env_setup.md` | 484 |
| `references/perfetto/bin/trace_processor` | 11073 |
| `references/perfetto/setup.md` | 1502 |
| `references/perfetto/sql.md` | 8109 |
| `SKILL.md` | 3204 |
| `workflows/perfetto-trace-recording/perfetto-trace-recording.md` | 4914 |
| `workflows/perfetto-trace-recording/references/example-configs/app_jank.pftxt` | 1040 |
| `workflows/perfetto-trace-recording/references/example-configs/cpu_profile.pftxt` | 773 |
| `workflows/perfetto-trace-recording/references/example-configs/java_heap_dump.pftxt` | 566 |
| `workflows/perfetto-trace-recording/references/example-configs/long_background.pftxt` | 1006 |
| `workflows/perfetto-trace-recording/references/example-configs/memory_counters.pftxt` | 1069 |
| `workflows/perfetto-trace-recording/references/example-configs/native_heap.pftxt` | 589 |
| `workflows/perfetto-trace-recording/references/example-configs/sched_cpu.pftxt` | 836 |
| `workflows/perfetto-trace-recording/references/trace_config_reference.md` | 4921 |
| `workflows/system-trace-analysis/references/compose.md` | 5571 |
| `workflows/system-trace-analysis/system-trace-analysis.md` | 4498 |
| **Total** | **50155** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

Profiling is how a builder verifies performance claims rather than asserting them; it complements the device-testing discipline. Guidance only.
