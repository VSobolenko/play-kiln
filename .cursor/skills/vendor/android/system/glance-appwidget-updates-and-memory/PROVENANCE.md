# Provenance: glance-appwidget-updates-and-memory

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `system/glance-appwidget-updates-and-memory/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

| Path | Bytes |
|---|---:|
| `references/android/about/versions/17/behavior-changes-17.md` | 24877 |
| `references/android/develop/ui/compose/glance/create-app-widget.md` | 22715 |
| `references/android/develop/ui/views/appwidgets/index.md` | 10378 |
| `references/AndroidManifest.xml` | 1127 |
| `references/ClassicWidgetImageUpdater.kt` | 2028 |
| `references/FeedCollectionGlanceWidget.kt` | 2380 |
| `references/proguard-rules.pro` | 98 |
| `references/res/xml/file_paths.xml` | 117 |
| `references/res/xml/sample_widget_info.xml` | 307 |
| `references/SampleGlanceWidget.kt` | 4063 |
| `references/WidgetBitmapUtils.kt` | 4485 |
| `references/WidgetStateAndActions.kt` | 1893 |
| `SKILL.md` | 22119 |
| **Total** | **96587** |

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/main?recursive=1`, read 2026-12-12).

## How it applies to PlayKiln

A widget is a handoff family in .cursor/rules/app-depth.mdc (depthFamily widget, proof token GlanceAppWidget/AppWidgetProvider), so Glance guidance directly serves the connective floor.
