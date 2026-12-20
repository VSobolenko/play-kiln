---
name: play-billing-one-time-unlock
description: Implement or review a one-time non-consumable in-app purchase (a permanent Pro unlock) with Play Billing. Use when a slot sells a single unlock, wires a paywall, acknowledges purchases, or caches entitlement for offline use.
---

# Play Billing: one-time unlock

One product, bought once, owned forever. Consumables (credits, packs) are a different shape, and
subscriptions are banned outright (`.cursor/rules/ideation-gate.mdc`).

## Use the capability; do not re-implement Billing

The integration lives in `capabilities/billing` (`BillingController`, `PlayBillingController`,
`PurchaseLedger`, `Entitlements`). A slot wraps it in one repository - BarStock's
`EntitlementRepository` is the reference - and never owns a second `BillingClient`, a second
acknowledgement path or a second entitlement store. `capabilities/AGENTS.md` states the rule:
wrap the SDK, never replace it.

## Client lifecycle

- Build once:
  `BillingClient.newBuilder(context).setListener(listener).enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).enableAutoServiceReconnection().build()`.
  Pending purchases must be enabled or Play refuses to sell; the one-time-products form is the one
  a non-consumable needs.
- Connect with retry and a timeout - the service disconnects during normal use. On `READY`, run
  `queryPurchasesAsync` **before** the UI offers to sell anything.
- `endConnection()` on shutdown. The client is not a singleton to leave running.
- `launchBillingFlow` needs a foreground `Activity`, and the product must already be resolved with
  `queryProductDetailsAsync`.

## The purchase

1. `queryProductDetails` for `pro_lifetime`, and show Play's own `formattedPrice` from the answer.
   Never print a price literal: Play localises the amount to the account's country, and a fallback
   states a number Play will not charge.
2. `launchBillingFlow(activity, params)`; the outcome arrives in the `PurchasesUpdatedListener`.
3. Grant only on `PurchaseState.PURCHASED`. A `PENDING` purchase grants **nothing** until it
   resolves.
4. Acknowledge a non-consumable immediately with `acknowledgePurchase`. Play refunds anything left
   unacknowledged for **three days**, and a refund looks like a lost sale. `consumeAsync` is for
   consumables only - consuming an unlock makes it buyable again.
   If acknowledgement fails, keep the entitlement, mark it pending, and retry on the next connect.

## On every start

- `queryPurchasesAsync(INAPP)` and re-derive entitlement from the answer. This is also "Restore".
- Retry any unacknowledged purchase.
- A purchase gone from a **successful** query was refunded or revoked: drop the entitlement and
  keep the user's data readable.

## The offline cache

- Cache only the last **verified** answer, in the entitlement's own DataStore file - never in the
  Room notebook, so a restored backup cannot grant Pro and a handed-over database carries no
  purchase state.
- A failed query is **not** a downgrade. If the cache says Pro, show an "unknown, offline" reading
  and keep Pro features readable; a device that never verified is Free, not Pro.
- The cache is a UX shortcut, not the proof: re-verify on start and before a valuable grant.

## Licence testers

Add testers under Play Console -> Settings -> Licence testing. Their purchases are free and still
need acknowledgement, and only tester accounts see that behaviour - the real price and payment
flow is what users meet. Test with a tester account on the attached device.

## Trust boundary

The client-side check is a UX gate. For anything valuable or server-costed, the purchase token is
verified server-side (`PurchaseAuthority`; `docs/monetization-strategy.md` §3.7) because a rooted
device can fake a local boolean. For a local-only unlock, write the limit down instead of implying
security: the app grants what Play's query said.

## Dependency hygiene

Billing pulls `androidx.fragment:fragment` transitively; keep the constraint at or above the floor
in `scripts/lib/play-dependency-floors.json`. `.cursor/rules/dependency-freshness.mdc` explains why
a source constraint is not proof about the shipped bundle.

## Done criterion (it must be able to fail)

On a licence-tester device, with the built APK installed:

1. Buy the unlock and see the entitlement in the UI.
2. Kill the app, enable airplane mode, reopen: Pro is still on (the cache answered).
3. A pending purchase is not granted until it resolves.
4. Refund the purchase in Console, then run the app's query: Pro is gone on the next query.

If a row cannot be shown, the work is `UNVERIFIED`, not done.
