# Provenance

Vendored verbatim. Do not edit the upstream files; record any local change in a
`MODIFICATIONS.md` beside this record instead.

| Field | Value |
|---|---|
| Upstream repository | https://github.com/noloman/Android-AI-skills |
| Source URL | https://github.com/noloman/Android-AI-skills/tree/main/android-testing-best-practices |
| Ref | branch `main`, pinned at commit `cea3eccb20c4fcf844512a668547c0ea9a876520` (repo release 1.7.0, commit date 2026-02-13) |
| Raw base | https://raw.githubusercontent.com/noloman/Android-AI-skills/cea3eccb20c4fcf844512a668547c0ea9a876520/ |
| Fetch date | 2026-12-12 |
| Licence | MIT (upstream `LICENSE`, 1056 bytes) — full text in `LICENSE.txt` |
| Owner | noloman |

## Files

| File | Bytes | SHA-256 |
|---|---|---|
| `SKILL.md` | 1609 | `8632d8da2d50f406bab0896b128e783959ece7d6e79671cec106c360e0168dfb` |
| `references/ci_testing.md` | 1410 | `00b51543b7da6e0b30d20d2be8c2378e357e650ffe339cac0de3cf8142c0d926` |
| `references/compose_ui_testing.md` | 2097 | `8c8185db9b04b2123e3811423b26a12281eccc7feee87abd0767162d47218f4d` |
| `references/instrumented_testing.md` | 1933 | `b44725e9070d5ab8d4dc61af6c67aa08265e77a89fd43723a090812dac368618` |
| `references/room_migration_testing.md` | 1572 | `b8d116bba1100d0d544ed0853ca6f72cacdd7b512d72af8b78ec80496b9cef39` |
| `references/screenshot_testing.md` | 1401 | `7edb1eff2a647fca3cf45fe8a58790318a9cdda705bbd849b1ef69a53f493c2c` |
| `references/test_architecture.md` | 1451 | `6d9ef1f2069d0cc970346d425ec50d7ac612b6bf6ef004db13ca2fd13f44082a` |
| `references/test_fixtures.md` | 1684 | `324f6cc62a19cbfd516f2e335eb314367ea15fd7e81fe670f8754850d172ac1c` |
| `LICENSE.txt` | 1056 | `1126322e2cc8d165adc4c792eeb195717de2bcc7b39be1ce77959d78e87ef685` |

Every byte count was cross-checked against the size GitHub's contents API reports
for the same blob; all match.

## How it applies to PlayKiln slots

This is the testing depth behind a slot's Compose work: `references/compose_ui_testing.md`
is the Compose testing API set a slot's UI tests should use, and it states one
rule that matters directly to `.cursor/rules/localization.mdc`-driven codebases
— prefer `testTag` over displayed text for stable selectors in multi-locale apps,
because a selector keyed on English text breaks the moment a `values-ru/` string
lands. `references/test_architecture.md` and `test_fixtures.md` give the fakes-over-mocks
and testFixtures layout for the JVM tests `node scripts/run-slot-tests.mjs` runs,
`screenshot_testing.md` is the JVM (Paparazzi/Roborazzi) route to the previews
`compose-quality` asks for, and `instrumented_testing.md` speaks to device runs
that `.cursor/rules/device-testing.mdc` governs (though its Gradle Managed
Devices and Firebase Test Lab advice targets emulators/cloud, which that rule
does not use). It complements rather than replaces the factory's own gates:
`scripts/verify.mjs` and `run-slot-tests.mjs` decide, this only improves what is
written.
