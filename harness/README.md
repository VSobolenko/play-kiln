# Harness notes

PlayKiln's agent runtime lives at the **repo root**. App slots under `apps/` are
products of the kiln, not copies of it.

Read **`ambition.md`** — the Dark Factory must surpass prior in-house harnesses.

## Canonical loop

PlayKiln is a **Dark Factory** — an autonomous Android / Google Play app Dark Factory. Its loop is the
whole pipeline from nothing (or an idea) to a shipped, measured app, with no chat in the loop:
recon → plan → spec → slot → implementation → tests/device verification → signed release + store
pack → `/eval` → Play Console publish → post-ship outcomes and lessons in committed memory.

The **autonomous contour** is that no-chat part: `scripts/run-autonomy.mjs`, the three role cards
under `harness/autonomy/roles/` (`setup`, `writer`, `checker`) and the committed memory in
`harness/autonomy/memory/{lessons,decisions}.jsonl`. The chat orchestrates and dispatches workers;
gates replace human code review.

The two-phase split below and its checkpoints (plan, release/product, publish) are **temporary debug
checkpoints** kept while the process is being tuned, to be removed when the Dark Factory is
self-sufficient. The scripts enforce them today (`.cursor/rules/release-gate.mdc`,
`approve-release.mjs`).

**Phase 1 — development (`/forge` or `/ship`)** — the debug-build half

1. **Plan** — OpenSpec; **temporary debug checkpoint 1** (plan/price approval) (`context-layers` L1/L2)
2. **Generate** — Cursor ∥ Codex peers (Build); SDD; optional Ralph
3. **Observe** — `verify.mjs --build`, `run-slot-tests`, DroidAgentKit, Gradle
4. **Approve** — **temporary debug checkpoint 1.5** (product/release); the agent has installed the debug APK on the connected phone and exercised the app
   itself, and its observed evidence (device serial, artifact hash, what appeared) is the handoff; the
   owner decides the product and says yes; recorded by
   `approve-release.mjs --note` and bound to a digest of the app's sources

**Phase 2 — release (`/release`)**

5. **Build and sign** — `prepare-release.mjs`
6. **Store pack and screenshots** — `scripts/store/render.py`, `media-capture.mjs`
7. **Verify** — `verify.mjs --build`
8. **Evaluate** — `/eval` + `/review` (independent; no self-PASS)
9. **Repair** — Generator only; ≤5 rounds
10. **Integrate** — **temporary debug checkpoint 2** (publish authorization), then the human Play/merge decision
11. **Improve** — `/improve-harness` → `lessons.md`

## Commands

`/forge` `/ship` `/release` `/eval` `/review` `/ui-verify` `/diagnose` `/improve-harness`
`/kiln-status` `/opsx-*`

## Health

```bash
node scripts/kiln-status.mjs
node scripts/harness-inventory.mjs
```
