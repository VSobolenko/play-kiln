# Provenance: anti-ui-slop

- **Source repository**: https://github.com/github/awesome-copilot
- **Source directory**: https://github.com/github/awesome-copilot/tree/main/skills/anti-ui-slop
- **Upstream author (per SKILL.md metadata)**: UIZZE <business@uizze.com>, skill version 1.2.13 (https://uizze.com)
- **Fetch date**: 2026-12-12
- **Fetch method**: `Invoke-WebRequest` against `raw.githubusercontent.com` (files written to disk unmodified)
- **Verification**: every vendored file was hashed with SHA-256 and matched the upstream `CHECKSUMS.sha256` published in the same directory (13 of 13 match, 0 mismatches).

## Licence

**Apache License 2.0**, Copyright 2025 Paul Bakaus. The skill's own `LICENSE` file is vendored verbatim as both `LICENSE` and `LICENSE.txt`; the Apache-2.0 NOTICE obligation is met by the vendored upstream `NOTICE` file (which credits ehmo's `platform-design-skills`, MIT, for material distilled into `reference/ios.md`). The awesome-copilot repository root is separately MIT (GitHub, Inc.), recorded here as `../LICENSE`.

## Vendored file list (verbatim copies)

| File | Bytes |
|---|---|
| `SKILL.md` | 3244 |
| `LICENSE` | 10766 |
| `NOTICE` | 401 |
| `MODIFICATIONS.md` | 275 |
| `MANIFEST.json` | 448 |
| `CHECKSUMS.sha256` | 1089 |
| `agents/openai.yaml` | 235 |
| `reference/audit.md` | 827 |
| `reference/distill.md` | 1103 |
| `reference/ios.md` | 1244 |
| `reference/new-work.md` | 1735 |
| `reference/operate.md` | 1341 |
| `reference/polish.md` | 1095 |
| `references/uizze-reference-policy.md` | 1175 |

Plus this provenance file and `LICENSE.txt` (a copy of the upstream `LICENSE`). No upstream file was modified.

## How it applies to a Kotlin/Compose Android slot

What transfers: the core discipline of grounding a UI in the product's own objects and workflow instead of generic patterns; defining a design contract before styling; covering required states (empty, loading, error, long content); auditing for clipping, overlap, inaccessible controls and inert interactions; and keeping the product's existing components and tokens authoritative over the skill. In Compose these map onto a slot-owned theme and component vocabulary, state modelling in the screen composables, and a pre-ship pass with `visual-qa`-style measurement.

What does not transfer: the playbook selector offers web and iOS playbooks only (there is no Android/Compose playbook), the Uizze MCP reference service is a hosted web service not used by this factory, and any CSS/React/iOS-implementation examples inside the reference files are web/native-iOS specifics. Read them for design judgement, not for code patterns.
