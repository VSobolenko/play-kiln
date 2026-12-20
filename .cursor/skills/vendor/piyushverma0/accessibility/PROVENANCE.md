# Provenance: accessibility

- **Source owner:** `piyushverma0` (Piyush Verma)
- **Upstream repository:** https://github.com/piyushverma0/android-agent-skills
- **Branch:** `main`
- **Upstream path:** `skills/accessibility/`
- **Fetch date:** 2026-12-12
- **Licence:** MIT License (Copyright (c) 2026 Piyush Verma), read at https://raw.githubusercontent.com/piyushverma0/android-agent-skills/main/LICENSE and committed here verbatim as `LICENSE`.
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

```
SKILL.md
```

`SKILL.md` was fetched from `https://raw.githubusercontent.com/piyushverma0/android-agent-skills/main/skills/accessibility/SKILL.md` and written byte-for-byte; its size (6524 bytes) matches the GitHub contents API listing.

## How it applies to PlayKiln

Accessibility is part of the factory's UI bar: the `uiux` checks (`scripts/core/uiux.mjs`, `.cursor/rules/ui-ux-baseline.mdc`) already require every interactive element to have a name and a 48 dp target, and Play's listing review treats accessibility as a trust surface. This skill is a concise Android/Compose accessibility reference: content descriptions that describe the action, 48×48 dp touch targets, `mergeDescendants`/`clearAndSetSemantics`, heading and state descriptions, custom actions, focus order and live regions. A builder or reviewer of a slot's Compose screens can consult it while writing semantics, and the `play-auditor` can use it as a checklist vocabulary. It is guidance only: it changes no gate, and the factory's own `uiux` findings remain the measured verdict.
