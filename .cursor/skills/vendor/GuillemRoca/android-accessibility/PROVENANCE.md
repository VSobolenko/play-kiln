# Provenance

Vendored verbatim. Do not edit the upstream files; record any local change in a
`MODIFICATIONS.md` beside this record instead.

| Field | Value |
|---|---|
| Upstream repository | https://github.com/GuillemRoca/agent-skills-android |
| Source URL | https://github.com/GuillemRoca/agent-skills-android/tree/main/skills/android-accessibility |
| Ref | branch `main`, pinned at commit `68fd141eec5ad2029ae8393e510dbe46dea48c36` (commit date 2026-10-03) |
| Raw base | https://raw.githubusercontent.com/GuillemRoca/agent-skills-android/68fd141eec5ad2029ae8393e510dbe46dea48c36/ |
| Fetch date | 2026-12-12 |
| Licence | MIT (upstream `LICENSE`, 1069 bytes) — full text in `LICENSE.txt` |
| Owner | Guillem Roca |

## Files

| File | Bytes | SHA-256 |
|---|---|---|
| `SKILL.md` | 11352 | `f223e8db3bd4ecb237095022413afbde86c99fb0465ad1693c483917e3536059` |
| `LICENSE.txt` | 1069 | `3f436c67add85be180bf06770152a32686cd7de817613b11f49ec5e718426882` |

Both byte counts match the size GitHub's contents API reports for the same blob.

## Note on references

`SKILL.md` points at `../../references/android-cli-reference.md` (lines 285 and
287), a repo-level reference outside the skill directory. Only `SKILL.md` was
vendored, so those two links do not resolve locally; fetch them from
https://github.com/GuillemRoca/agent-skills-android/tree/main/references if the
`android layout` / `render-compose-preview` sections are needed. Every other
section of the skill is self-contained.

## How it applies to PlayKiln slots

This is the accessibility depth behind `.cursor/rules/ui-ux-baseline.mdc`'s
"every interactive element has a name and a 48 dp target": content-description
rules, `semantics { heading() }`, `liveRegion`, `mergeDescendants`, focus order,
and a TalkBack/Accessibility Scanner test checklist, all in Compose. It
complements `.cursor/rules/visual-identity.md`-governed work by keeping the
contrast and touch-target requirements visible while a slot designs its own
components, and it is the checklist a `play-auditor` pass can cite. Its
`android layout --pretty` automation section assumes the external `android` CLI,
which a PlayKiln slot does not have by default; on this factory the equivalent
evidence is a Compose UI test or a device run per `.cursor/rules/device-testing.mdc`.
Nothing in it covers settings or localisation, which remain with
`.cursor/rules/app-settings.mdc` and `.cursor/rules/localization.mdc`.
