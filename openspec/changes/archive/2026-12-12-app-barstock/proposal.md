# Proposal: app-barstock

> **KILLED — archived without merging the delta spec.**  
> Owner decision, 2026-12-12 (own words): полный провал, закрываем. Потратили кучу времени на приложение раскроя/дерева, которое никому не нужно. Релиз не утверждается.  
> Registry: `barstock` status `killed`. Slot directory left at `apps/2026-10-26-barstock/`. No further work on this change.

**Product:** BarStock — `com.gexetr.barstock`, slug `barstock`, title *BarStock: Cut Planner*
**Product source of truth:** `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md` v1.0 (research snapshot
2026-10-23), promoted to `docs/ideation/2026-10-23-barstock-cut-planner.md` before the recon
contracts are authored.
**Brand and positioning:** supplied by the owner 2026-10-23 — *BarStock — Cut Planner & Inventory*,
"Plan every cut. Track every offcut".
**Owner approval:** checkpoint 1 is still to come; this change authorises **specification only**.

## Why

A small fabrication shop does not need another cut calculator. It needs the loop a calculator stops
short of: plan against the material actually on the rack, cut it, and end up with an accurate record
of what is left. Measured demand exists for both halves separately — linear-stock optimisers are a
live Play category, and a fabrication-management vendor sells stock-on-hand with cutting stations and
remnant reclassification — but nothing measured shows the closed loop delivered simply, offline, for
one saw and one phone. **That loop is the wedge** (`annex/A-normative-decisions.md` §A.2), and it is a
hypothesis to test against hands-on competitor use, not to advertise.

## What changes

- A new isolated slot `apps/<date>-barstock/` with Kotlin/Compose, Room and DataStore.
- Seven capabilities: `cut-planning`, `job-workbook`, `stock-ledger`, `cut-ticket-execution`,
  `reports-and-backup`, `pro-unlock`, `workshop-experience`.
- Contracts to author before scaffold: `barstock.{economics,differentiators,naming}.json`.
- The brief's §2.2 out-of-scope list and §13.6 never-list hold unchanged. Additions are labelled
  `ADD-*` and never replace a brief requirement.

## Monetization (archetype, in revenue terms)

`purchase_led_single_unlock`, **US$19.99** one-time, no subscription, no ads, no account. Paying
user: the owner/operator of a small linear-stock shop. Bought: permanent Pro — the inventory ledger,
cut-ticket execution and reconciliation, offcut QR labels, CSV, full reports and notebook backup.
Moment: after a complete free plan is on screen, at the first Pro workflow. Kill criteria:
90 days, 500 installs, US$500 net (≈30 sales at a $16.99 net). Rejected: ads-led (the persona is at
a saw; ads are a measured complaint theme and the brief forbids them), repeat-sales (nothing to
re-sell), purchase-only (the category's leaders are free-to-install with IAP), subscription (banned
by standing owner instruction).

## Impact

- New Android slot only; the factory harness is unchanged.
- Permissions: `BILLING` and `CAMERA` for label scanning on demand. No account, backend, analytics or
  ad SDK. Core workflows run in airplane mode.
- Evidence labels: market claims are `ON RECORD` from the brief's own source register; the wedge is
  `INFERRED`; conversion and willingness-to-pay are `UNVERIFIED` and named as such in the contracts.
- **Traceability limit.** The product brief the header names —
  `.kiln/LINEAR_SHOP_LEDGER_PRODUCT_BRIEF.md`, and its promoted copy
  `docs/ideation/2026-10-23-barstock-cut-planner.md` — is **absent from this workspace** (annex D
  §D.5), so the 86 `FR-*` identifiers exist here only through `annex/C-coverage-matrix.md`'s first
  column. A claim of full traceability requires the brief to be restored, or the owner's
  confirmation in his own words that the matrix is the complete record of the brief.

## Revision history

**2026-10-25 — revised against a second strict audit.** The defect register for this revision is
`annex/D-second-audit-findings.md` — its §D.2 register (findings `D23`–`D39`) together with the
reconciliation corrections `D2-a`–`D2-d` in its §D.3 — and the UI contract it adds is
`annex/E-modern-ui-acceptance-gate.md`, which is **binding** and blocks feature build-out until the
owner's own recorded verdict. **No requirement was dropped**: requirement titles are unchanged, and
the revision adds obligations to the seven capability specifications and to `design.md`. The audit
validated documents only — no Android build, KSP run, device run, screenshot, Billing transaction or
AAB inspection was performed — so every build, runtime, store and screenshot claim in this change
remains `NOT RUN`.
