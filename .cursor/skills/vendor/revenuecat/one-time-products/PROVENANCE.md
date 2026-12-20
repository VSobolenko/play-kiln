# Provenance: one-time-products

- **Source owner:** `revenuecat` (RevenueCat, Inc.)
- **Upstream repository:** https://github.com/revenuecat/play-billing-skills
- **Branch:** `main`
- **Upstream path:** `google-play/one-time-products/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE`, Copyright 2026 RevenueCat, Inc., committed here verbatim as `LICENSE`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.
- **Collection:** this recipe comes from the raw Google Play Billing Library collection (`google-play/`), not from the RevenueCat SDK collection (`revenuecat/`).

## Files vendored (verbatim, names unchanged)

```
SKILL.md
```

`SKILL.md` was fetched from `https://raw.githubusercontent.com/revenuecat/play-billing-skills/main/google-play/one-time-products/SKILL.md` and written byte-for-byte; its size (12214 bytes) and sha (`04f76b169531b597247bc6287a7f4443f2555925`) match the GitHub contents API listing.

## How it applies to PlayKiln

PlayKiln's `purchase_led_single_unlock` and `purchase_led_repeat_sales` monetization archetypes (`.cursor/rules/ideation-gate.mdc`, `docs/slot-economics.md`) require the slot to actually sell something with Play Billing, and the `billing` capability brings the Billing client onto the classpath (`.cursor/rules/dependency-freshness.mdc`). This recipe is the upstream authority on one-time products: querying `ProductType.INAPP` details, launching the flow from an `Activity`, routing `PURCHASED`/`PENDING`/`UNSPECIFIED_STATE`, consuming consumables versus acknowledging non-consumables inside Play's 3-day window, multi-quantity, offer tokens, catching missed purchases with `queryPurchasesAsync()`, and server-side verification. A builder wiring a paywall in a slot should follow it rather than re-deriving the purchase lifecycle. It is guidance only: it changes no gate, and any server it implies must be costed in the slot's revenue arithmetic.
