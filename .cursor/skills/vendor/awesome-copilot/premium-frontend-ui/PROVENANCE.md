# Provenance: premium-frontend-ui

- **Source repository**: https://github.com/github/awesome-copilot
- **Source directory**: https://github.com/github/awesome-copilot/tree/main/skills/premium-frontend-ui
- **Upstream author (per SKILL.md metadata)**: Utkarsh Patrikar (https://github.com/utkarsh232005)
- **Fetch date**: 2026-12-12
- **Fetch method**: `Invoke-WebRequest` against `raw.githubusercontent.com` (file written to disk unmodified)
- **Verification**: upstream publishes no `CHECKSUMS.sha256` for this skill; the fetched `SKILL.md` is 7188 bytes, matching the size reported by the GitHub contents API for commit `35922e088cd4f02a4171ebd8534bbb3ec3f9101e`, with local sha256 `b7edf35b33931d15ea0c1d271f3c05d469e2b6923ed4df1c955d4da86287d9fb`.

## Licence

The skill declares no licence of its own. It is distributed in a repository whose root `LICENSE` is **MIT**, Copyright GitHub, Inc. — the text is kept here as `LICENSE.txt` verbatim.

## Vendored file list (verbatim copies)

| File | Bytes |
|---|---|
| `SKILL.md` | 7188 |

Plus this provenance file and `LICENSE.txt` (the repository's MIT text). `SKILL.md` is unmodified.

## How it applies to a Kotlin/Compose Android slot

What transfers: commit to a strong, intentional visual identity before writing layout code; treat motion as part of the design system rather than an afterthought; enforce a real type hierarchy; use atmospheric texture deliberately; and treat performance and accessibility as part of the quality bar (animate only cheap properties, respect reduced-motion, degrade gracefully on touch devices). These map onto Compose's `Modifier.animateContentSize`/`AnimatedVisibility`, `MotionScheme`, typography scale, and the `LocalAccessibilityManager`/reduced-motion equivalents.

What does not transfer: nearly all concrete implementation guidance is web-only — CSS (`clamp()`, `backdrop-filter`, `mix-blend-mode`, `@media (hover: hover)`, `will-change`), scroll libraries (GSAP ScrollTrigger, Lenis), React/Next.js ecosystem advice (Framer Motion, React Three Fiber), custom cursor logic, preloader sequences and `100vh` hero layouts. Compose has no DOM, no CSS, no cursor, and different motion primitives; do not translate those sections literally.

This skill is aesthetic guidance only and does not override the slot's own `store/studio.json` identity or the rules in `.cursor/rules/visual-identity.mdc`.
