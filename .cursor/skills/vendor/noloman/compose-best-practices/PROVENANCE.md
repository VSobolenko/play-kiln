# Provenance

Vendored verbatim. Do not edit the upstream files; record any local change in a
`MODIFICATIONS.md` beside this record instead.

| Field | Value |
|---|---|
| Upstream repository | https://github.com/noloman/Android-AI-skills |
| Source URL | https://github.com/noloman/Android-AI-skills/tree/main/compose-best-practices |
| Ref | branch `main`, pinned at commit `cea3eccb20c4fcf844512a668547c0ea9a876520` (repo release 1.7.0, commit date 2026-02-13) |
| Raw base | https://raw.githubusercontent.com/noloman/Android-AI-skills/cea3eccb20c4fcf844512a668547c0ea9a876520/ |
| Fetch date | 2026-12-12 |
| Licence | MIT (upstream `LICENSE`, 1056 bytes) — full text in `LICENSE.txt` |
| Owner | noloman |

## Files

| File | Bytes | SHA-256 |
|---|---|---|
| `SKILL.md` | 1765 | `3cc7a731b2b062b386cad6eaf2fc6f54c456c5ba46ff766177317802822dc9e9` |
| `references/adaptive_layouts.md` | 1784 | `e9af8b495a444f9dc3e61065d64df81150c8e08f44a344069bf09a260c901188` |
| `references/compose_compiler_stability.md` | 2240 | `e7a2448a2bd7a2be0fffe85601c6337e003ca49efcfd13177eea61b1a6fe1155` |
| `references/design_tokens.md` | 1508 | `7898d98e28e4389ebca6619194bcad661395edd34de3459993e4a1975263f578` |
| `references/enterprise_mode.md` | 2033 | `483d8b7368cfa9c7f572178bfab592c026c2527b361b8d5bb20464333ebe71ea` |
| `references/examples.md` | 2048 | `736a26d0a32eb5a912e05137d7848d29e8be4d01bfa1d6485f4a9f17267dd780` |
| `references/material_migration.md` | 1447 | `01fd4411d841ae64e6644c614aeaf682562aecd2043ca3d1767b2086405e68f1` |
| `references/performance_budgets.md` | 2518 | `cdeee860de5b037add8cbdb2b5eb916e7af89aa1996110c7fee152333f6b4feb` |
| `references/review_checklist.md` | 471 | `7ba7b367f77ca2afec8d2d37e9a2e3f69e60d40955407a0cd952d2a281e412ae` |
| `references/shared_element_transitions.md` | 1896 | `558f0760ad85e167af4c6dfa8511b7b133e018bfedc1d7a1cb44ba35987b7925` |
| `LICENSE.txt` | 1056 | `1126322e2cc8d165adc4c792eeb195717de2bcc7b39be1ce77959d78e87ef685` |

Every byte count was cross-checked against the size GitHub's contents API reports
for the same blob; all match.

## How it applies to PlayKiln slots

This skill is the Compose engineering-quality layer that sits under the
factory's design rules rather than competing with them. `SKILL.md` and
`references/compose_compiler_stability.md` (strong skipping, stable Lazy keys,
`rememberUpdatedState`, compiler reports) plus `references/performance_budgets.md`
give a generator the concrete recomposition discipline that
`.cursor/rules/ui-ux-baseline.mdc` demands at the level of principle; the local
`.cursor/skills/compose-quality/SKILL.md` states the same bar in eight bullets,
and this is the long form behind it. `references/design_tokens.md` reinforces
`.cursor/rules/visual-identity.mdc`'s "palette is one source of truth" rule by
showing the token layout (`MaterialTheme.colorScheme`, theme extensions via
`CompositionLocal`) a slot-owned theme should use, and `references/material_migration.md`
is useful when a slot audits itself for mixed Material 2/3 imports. `references/adaptive_layouts.md`
overlaps `.cursor/skills/vendor/android/jetpack-compose/adaptive` but is the
older `ListDetailPaneScaffold`-era guidance, so the Google skill wins on
Navigation 3 scene strategies. `references/examples.md`'s state-hoisting and
`collectAsStateWithLifecycle` patterns match what the local compose-quality skill
requires; nothing here addresses settings surfaces or localisation, which stay
with `.cursor/rules/app-settings.mdc` and `.cursor/rules/localization.mdc`.
