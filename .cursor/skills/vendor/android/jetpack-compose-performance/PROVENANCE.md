# Provenance: jetpack-compose-performance

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `jetpack-compose/jetpack-compose-performance/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

```
SKILL.md
references/animation.md
references/effects-and-threading.md
references/graphics-performance.md
references/layouts.md
references/lazy-layouts.md
references/state-and-stability.md
references/android/develop/ui/compose/custom-modifiers.md
references/android/develop/ui/compose/performance/backwards-write.md
references/android/develop/ui/compose/performance/stability/strongskipping.md
```

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/de111213a1b68b6f28dcee2650042850a024f848?recursive=1`).

## How it applies to PlayKiln

PlayKiln slots are Kotlin + Jetpack Compose apps, and the factory's quality bar (`.cursor/rules/visual-identity.mdc`, the `compose-quality` skill) judges Compose code for stability, state hoisting and list performance. This skill is the upstream authority on Compose performance: recomposition avoidance, strong skipping and stability, lazy-layout pitfalls, backwards writes, effects and threading, and graphics/layout cost. A builder or reviewer working under `apps/<slot>/` should consult it before restructuring a composable, adding a derived state, or suspecting jank, rather than re-deriving the same guidance from memory. It is guidance only: it changes no gate and asserts no PlayKiln rule.
