# Pro unlock — entitlement, purchase and restore

## Purpose

Let a shop that has already seen a complete cut plan turn the notebook into the durable tool the wedge promises — saved jobs, a material ledger, cut tickets, labels, full reports, backup — with **one** Google Play payment that never repeats and never expires, and with a free tier that stays a real calculator rather than a demo. The purchase is the only network-dependent thing in the app: the engine, the ledger and every file the user made stay readable whatever the store answers.

**Brief ids owned here** (annex A §A.16): brief §5.7 `FR-BILL-001…008`; **brief §9 in full** — §9.1 principles, §9.2 free/Pro split, §9.3 price, §9.4 value story; brief §0.5 #7 (no subscription, no ads); the billing rows of brief §10.3; the monetization rows of brief §11.2; brief §8.7 (billing implementation, the single policy, the debug-only path); and brief §13.6 as it binds money — no subscription, no fake billing, no hidden always-Pro flag, no invented metric or claim.

**Not owned here, cited never restated.** The boundary's content is annex A §A.10 and its numbers are `OD-002`/`OD-003` in annex A §A.18. Each gate's moment and wording belongs to the capability that owns the action — `job-workbook` (fourth job, templates, CSV import), `stock-ledger` (ledger, offcuts, labels, stocktake), `cut-ticket-execution` (start of an execution), `reports-and-backup` (footer-free PDF, CSV export, notebook backup) — all of them asking this spec's policy. `workshop-experience` owns the Settings surface, the privacy page, the Data safety form and the in-app policy link. Identity and package are annex A §A.1/§A.13.

## Normative decisions

| Source | How it binds here | Deliberately not restated |
| --- | --- | --- |
| annex A §A.5 | `Entitlement = FREE \| PRO \| UNKNOWN_OFFLINE`, closed — no stored or passed `isPro` boolean | the other closed sets |
| annex A §A.10 | one **non-consumable**, the free/Pro table, price **US$19.99**, moment of payment, "Pro never locks created data" | the revenue arithmetic and kill criteria (economics contract) |
| annex A §A.18 | `OD-002` price and `OD-003` free saved-job count are the owner's to confirm; this spec binds the mechanism, not the number's finality | the rest of the open-decision register |
| annex A §A.1 | `en-US` default + `ru-RU`; paywall, state and error copy, and the price interpolation, are resources | title and listing copy |
| annex A §A.3 | money is integer minor units (`Long` cents); `1999` is arithmetic, never rendered | length, quantity and precision rules |
| annex A §A.13 | policy interface in `domain/`, Billing in `platform/`; `domain/` imports no Android, Room, Compose or Billing type | the rest of the layer map |
| brief §0.5 #7, §9.1 | no subscription product, no ads, no account, no paywall on the first calculation | the product's other principles |
| brief §9.4, §13.6 | paywall claims are the shipped workflow only — no saving, testimonial, logo, rating or metric | the listing's own claims |

**Localisation is not optional.** Every string this capability shows — sheet headline and bullets, pending, restore and mismatch copy, errors, the free-tier PDF footer, the debug banner — is an Android string resource with an `en-US` default and a `ru-RU` value (annex A §A.1, `DEV-002`). The price is interpolated as `%1$s` from the string Play returned and is never concatenated with a currency symbol chosen in code; a literal in Kotlin or Compose is a defect and a missing `ru-RU` value fails the build.

**What Pro may mean, and nothing else.** A permanent entitlement on the purchaser's Google Play account (annex A §A.10): no licence server, seat, expiry, device limit, cloud component or future feature. Any sentence implying more is a claim this spec forbids.

## ADDED Requirements

### Requirement: One non-consumable product, one permanent entitlement (FR-BILL-001, brief §0.5 #7, §9.1)

Pro SHALL be exactly **one** Google Play one-time product, non-consumable, id `pro_lifetime`, declared once as `ProProduct` in `platform/billing/` (brief §8.7). No subscription SHALL exist in code, catalogue or Console — `ProductType.SUBS`, `SubscriptionOfferDetails` and any subscription id absent, with a source test that fails if one appears (`DEC-bill-01`) — and there SHALL be no ads, ad SDK, account, login, email field, trial, promo-code redemption or second paid product; a second product is a new OpenSpec delta, not an edit here.

The entitlement SHALL be permanent: never re-charged, renewed, leased or conditioned on any factory server, because none exists (brief §9.1), and restoring it on another device on the same Play account SHALL cost nothing (`FR-BILL-004`).

**Two numbers are dated references and one boundary is not negotiable.** Play Billing `9.1.0` is a **dated reference** (annex A §A.23), re-verified at version freeze against the official release notes together with its support for `minSdk 26`, this project's floor — a freeze that resolves a different version re-reads this spec's state names, acknowledgement order and product types against that version rather than assuming them, and an unconfirmed version/floor pair is `UNVERIFIED`, never a pass. **Exactly one product MAY exist, in code and in Console**: `pro_lifetime`, one-time, non-consumable, and no subscription product in either — the Console half is a human reading recorded as row 13 of the release matrix, so an unread Console is `UNVERIFIED`. An owner UI-acceptance verdict under `annex/E-modern-ui-acceptance-gate.md` is a **product decision about the interface**, never an entitlement and never a purchase state: `Entitlement` stays the closed three-value set of annex A §A.5, no verdict grants, revokes, caches or gates Pro, `ProPolicy` and `EntitlementRepository` SHALL NOT read the review record, and a `REJECTED` interface is answered by fixing the interface, not by changing what may be owned.

#### Scenario: A UI verdict is not a purchase state

- **WHEN** `apps/<slot>/ui-acceptance-review.json` reads `REJECTED` or `WAITING_FOR_OWNER_REVIEW` and the entitlement is queried on a device that owns `pro_lifetime`
- **THEN** `Entitlement` is `PRO` exactly as the last successful Play query established, no Pro gate closes, and no paywall, policy call or restore path has read the review record

#### Scenario: Only one thing is for sale

- **WHEN** the paywall, Settings → Pro and the product-details query are inspected
- **THEN** `pro_lifetime` is the only identifier, and no subscription, per-period price or trial wording exists in the build

#### Scenario: Nothing else monetizes

- **WHEN** the merged manifest and dependency list of the shipped build are read
- **THEN** no ad, analytics or identity SDK is present and the only purchase-shaped permission is `com.android.vending.BILLING`

### Requirement: One entitlement policy answers every Pro question (brief §8.7, §13.3)

The app SHALL expose exactly one decision surface: `ProPolicy` in `domain/`, backed by one `EntitlementRepository` in `data/`+`platform/` that owns the Billing client, the cache and the refresh. No composable, screen, view model or use case SHALL query Billing, name `pro_lifetime`, or read a persisted flag directly (`DEC-bill-04`); a source test SHALL fail when `com.android.billingclient` appears outside `platform/billing/`, when `pro_lifetime` appears outside `ProProduct`, or when `ui/` reads `BuildConfig` or a DataStore entitlement key.

```kotlin
enum class ProFeature { UNLIMITED_JOBS, MATERIAL_CATALOGUE, INVENTORY_LEDGER, CUT_TICKET, QR_LABELS, CSV_TRANSFER,
                        NOTEBOOK_BACKUP, SHOP_BRANDING, STOCKTAKE, FULL_PDF_REPORT, ADVANCED_TEMPLATES }

sealed interface ProDecision {
    data object Allowed : ProDecision
    data class RequiresPro(val feature: ProFeature) : ProDecision
    data class UnknownOffline(val lastVerifiedAtMillis: Long?) : ProDecision
}

interface ProPolicy {
    fun decision(feature: ProFeature): ProDecision
    fun entitlement(): Flow<Entitlement>          // annex A §A.5
}
```

`Allowed` means act now. `RequiresPro(feature)` means the action is refused **and** the sheet names that feature; it is never a bare `false` that leaves the caller to invent wording. `UnknownOffline` means a verified purchase cannot be re-verified now (below). Callers SHALL branch on the three cases exhaustively with no `else` arm, so a new case cannot be swallowed, and the free-job count (`OD-003`: 3) SHALL be configuration read by the policy and formatted into copy as a parameter — never a literal `3` in a screen, a string or a use case.

#### Scenario: A screen cannot bypass the policy

- **WHEN** a new screen needs to know whether a cut ticket may start
- **THEN** it receives a `ProDecision` from its view model, and the source test shows no Billing import and no product-id literal under `ui/`

### Requirement: The price on screen is the store's localised price (FR-BILL-007, brief §9.3)

Before a purchase is offered in a session the app SHALL query product details and display the price string Play returns for that user's country and currency, verbatim, through one `%1$s`. `19.99`, `$19.99`, `US$19.99`, `1999` and any hand-written currency symbol SHALL NOT appear in a resource, a Compose literal, an error message or listing copy (`DEC-bill-05`); the integer SHALL exist once as `PRO_PRICE_CENTS`, for agreement with the economics contract and for nothing a user reads.

When details cannot be loaded the sheet SHALL say the price is unavailable and offer retry, and SHALL NOT guess a number, present a cached price from a previous session as current, or launch a purchase the user has not seen a price for in this session (`DEC-bill-06`). The same sheet SHALL state that the purchase is one-time and name what Pro includes from the annex A §A.10 table — never more.

#### Scenario: Price is Play's, not ours

- **WHEN** the sheet opens on a US account and then on an account Play prices differently
- **THEN** each shows the string returned in that session, and no resource in either locale contains a hardcoded amount

### Requirement: Unlock only on a verified PURCHASED state (FR-BILL-002, FR-BILL-003, FR-BILL-006)

The app SHALL grant Pro only after Billing reports a `PURCHASED` purchase for `pro_lifetime` returned in that session; opening the flow, being sent to Play, returning to the app, pressing back, a `PurchasesUpdatedListener` firing without a purchase, or the sheet merely having been displayed SHALL NOT grant it (`FR-BILL-002`). Every state SHALL be handled as itself, with its own copy (`DEC-bill-07`):

| State | Grant | What the user sees | Retried |
| --- | --- | --- | --- |
| `PURCHASED` (bought now or restored), acknowledged | yes → `PRO` | Pro active; sheet closes and the blocked action continues | — |
| `PURCHASED`, unacknowledged | yes, then acknowledge | Pro active; one non-blocking note if acknowledgement fails | next foreground/launch |
| `PENDING` | **no** | payment pending; Pro turns on when Play confirms; the action stays blocked | on resume and next launch |
| user cancelled | **no** | the sheet still open at the price, no error banner | — |
| failed / declined / service error | **no** | the failure named, retry offered, no raw code | manual retry |
| `ITEM_ALREADY_OWNED` | only if the follow-up query returns `PURCHASED` | restored-or-explained; never a second charge | one query |
| service unavailable / not initialised | **no** | unavailable copy, notebook untouched | on demand |
| refunded or revoked | was `PRO`, becomes `FREE` | gates close, data stays readable | next query |

Acknowledgement SHALL follow the library's current one-time lifecycle — **verify → grant → acknowledge** — only on `PURCHASED` and idempotently: a repeated `PURCHASED` refires it, and a purchase Play still reports as unacknowledged is acknowledged again. An acknowledgement failure SHALL NOT revoke a granted entitlement, because the user paid; it SHALL be retried and reported, since Play may refund or revoke an unacknowledged purchase (brief `FR-BILL-006`, ON RECORD).

#### Scenario: Opening and leaving the flow changes nothing

- **WHEN** the user opens the sheet, Play opens, and the user backs out without buying
- **THEN** entitlement is still `FREE`, the action is still blocked, and no note claims a purchase

#### Scenario: Pending becomes purchased later

- **WHEN** a purchase is `PENDING` at buy time and Play delivers `PURCHASED` on a later launch
- **THEN** the next query grants `PRO` and acknowledges once, with no second charge and no second purchase sheet

#### Scenario: Acknowledgement fails, Pro stays

- **WHEN** the purchase verifies but the acknowledge call errors
- **THEN** Pro is active, one note says confirmation is outstanding, and the retry acknowledges the same purchase without re-charging

### Requirement: Restore from the current Play account, with no app account (FR-BILL-004)

`Restore purchase` SHALL exist in Settings → Pro **and** on the sheet, and SHALL only query the purchases of the Google account currently signed into Play — never charge, never open a purchase flow, never ask for an email, password or sign-in (`FR-SET-001` is `workshop-experience`'s; this spec refuses the login that would make restoring need one). A reinstall, a new device or cleared data SHALL be recoverable by that action and by the launch query.

Three outcomes are distinct and separately worded: restored now; nothing owned on **this** Play account, with the instruction to switch accounts in the Play Store and retry; and not reachable right now. The app SHALL NOT select or change the Play account itself (`DEC-bill-08`), and none of the three SHALL edit a job, a stock record or a cached entitlement that a successful query did not contradict: only an `OK` response with an empty purchase list may downgrade a cached `PRO`, and an error never may (`DEC-bill-09`).

#### Scenario: Reinstall on the same account

- **WHEN** the app is uninstalled and reinstalled, the same Play account is signed in, and the user taps `Restore purchase`
- **THEN** `PRO` is restored at no cost and no purchase sheet is shown

#### Scenario: A different account is signed in

- **WHEN** a cached `PRO` exists but a successful query on the current account returns no purchase
- **THEN** entitlement becomes `FREE`, every job and ledger record stays readable and exportable, and the message names the mismatch and how to retry

### Requirement: An unverifiable entitlement never touches the notebook (FR-BILL-005, FR-SET-003)

Billing SHALL NOT be a dependency of the engine, the ledger, exports or backup: `domain/` and `data/` SHALL build and pass their tests with no Billing type on the classpath, and every core workflow SHALL run in airplane mode (brief §8.5). Entitlement is a gate on **starting new Pro work**, never a lock on files.

The cached state SHALL be the last state a successful query established, with `lastVerifiedAtMillis` — brief §8.3's `EntitlementState`, stored in DataStore beside `AppSettings` and never in the notebook database (`DEC-bill-10`). While a verified purchase cannot be re-verified — no network, no Play Store, service error — `ProPolicy` SHALL answer `UnknownOffline` and the app SHALL: allow exactly what a verified `PRO` allows (`DEC-bill-02`); keep every job, part, batch, piece, movement, plan, revision, execution, label and report readable and exportable; leave an execution already in progress completable (`cut-ticket-execution` `DEC-cut-ticket-08`); and show one non-blocking localised note that the store could not be reached and nothing was lost. It SHALL NOT delete, truncate, hide, re-key or quarantine a record, and SHALL NOT raise a destructive paywall over the user's data (brief §10.4). `UNKNOWN_OFFLINE` SHALL require a prior verified `PRO`: a device that has never verified is `FREE`, so an offline first run cannot be mistaken for ownership.

#### Scenario: Airplane launch after activation

- **WHEN** a Pro user relaunches in airplane mode
- **THEN** entitlement reads `UNKNOWN_OFFLINE`, Pro workflows behave as `PRO`, every record is present and openable, and one note explains the temporary state

#### Scenario: Offline first run is not ownership

- **WHEN** a fresh install launches with no network and no cached state
- **THEN** entitlement is `FREE`, the free tier works fully, and the sheet shows an unavailable price rather than a purchase control

### Requirement: The free / Pro boundary is annex A §A.10, expressed as policy calls (FR-BILL-005, annex A §A.10)

| Action | Free | Pro | `ProFeature` | Gate fires | Sheet names (copy angle) |
| --- | --- | --- | --- | --- | --- |
| Standalone calculation | unlimited within technical limits, full result, unplaced parts, assumptions | same engine, same rules | — | never | — |
| Saved jobs | 3 active (`OD-003`) | unlimited, full history | `UNLIMITED_JOBS` | create/duplicate beyond the count | the job book |
| Plan PDF / text share | with a footer line | full report, no footer | `FULL_PDF_REPORT` | asking for the footer-free report | the full report |
| Material specs + stock options | as many as a job needs | full catalogue | `MATERIAL_CATALOGUE` | catalogue create/duplicate with no job attached | the catalogue |
| Inventory ledger, batches, offcuts, movements | no | yes | `INVENTORY_LEDGER` | first movement write | stock on record |
| Cut ticket + reconciliation | view/print the sequence | yes | `CUT_TICKET` | `Start cutting` | cutting at the saw |
| Offcut QR labels + scanning | no | yes | `QR_LABELS` | generating or printing a label | labels that come back |
| CSV import / export (machine-readable) | no | yes | `CSV_TRANSFER` | the CSV action | lists in and out |
| JSON notebook backup / restore | no (the PDF with its footer line, the printed ticket and the text share — never a data lock) | yes | `NOTEBOOK_BACKUP` | backup or restore | the notebook backup |
| Shop name / logo on reports | no | yes | `SHOP_BRANDING` | enabling branding | your name on the report |
| Stocktake (`ADD-001`) | no | yes | `STOCKTAKE` | opening stocktake | counting the rack |
| Advanced templates | no | yes | `ADVANCED_TEMPLATES` | saving a job as a template | saved job patterns |

A gate SHALL be a policy call at the moment a new object or Pro workflow starts, never a difference in capability: free and Pro SHALL use the same engine, validator, units and rules, and no limit SHALL reduce the accuracy of a free calculation (brief §9.2). **A limit blocks creating a new job; it never blocks opening, reading, planning, printing, sharing as PDF or text, correcting or completing what already exists** (annex A §A.10, `FR-BILL-005`). The three machine-readable and automation tools — `CSV_TRANSFER` in **both** directions, `NOTEBOOK_BACKUP` and `ADVANCED_TEMPLATES` — are Pro and are refused **at the action** with the Pro explanation; refusing them never hides the record, and the free export of that record is the PDF with its footer line, its printed ticket and its text share (brief §9.2: CSV is on the Pro list, the basic PDF/text result on the Free list). A downgraded or `FREE` user holding Pro-created data SHALL therefore keep reading, printing and sharing it as PDF or text, keep an in-progress execution finishable, and keep an existing label scannable read-only — reading is not production (`DEC-bill-11`). A spec created from inside a job SHALL stay creatable free, because the free calculator must be able to plan a real material (`DEC-bill-14`).

#### Scenario: Free user gets a whole plan

- **WHEN** a free user enters parts, sets kerf and trim, optimizes, inspects every bar and exports the plan PDF
- **THEN** the full result, unplaced parts and assumptions appear, the PDF carries the footer, and no paywall appeared before or during

#### Scenario: Fourth job refused, three still usable

- **WHEN** a free user with 3 jobs taps `Create job`
- **THEN** nothing is written, the copy names the count from configuration, archive and Pro are offered, and the existing three stay open, editable and exportable

#### Scenario: Downgrade gates production, not reading

- **WHEN** a refunded user opens the inventory screen holding movements they created
- **THEN** the ledger is readable and exportable, `Receive stock` asks for Pro, and an execution in progress can still be completed

### Requirement: Payment is asked for after the first useful result (FR-BILL-008, brief §9.4)

No paywall, price chip, upsell panel or full-screen interstitial SHALL appear before the user has produced and seen a useful result: first launch, Home, the first part rows, kerf and trim entry, the first optimization, its result screen and the free plan PDF SHALL be free of any purchase prompt (`DEC-bill-12`). The entry points are exactly three: the gated action's own sheet, Settings → Pro, and one quiet line in the plan result footer that names what Pro adds.

The prompts SHALL NOT be modal over a working screen, SHALL NOT block a control a free task needs, and SHALL NOT reappear in the same session after being dismissed. Dismissing SHALL leave the triggering action in a clear, non-destructive state, naming the free alternative where one exists.

#### Scenario: First run sells nothing

- **WHEN** a new user launches, creates a job, calculates and reads the result
- **THEN** no purchase sheet, price or banner is shown anywhere on that path

#### Scenario: The gate appears at the action

- **WHEN** the free user taps `Start cutting` on a current plan
- **THEN** the sheet opens over that screen, the ticket does not start, and the plan is unchanged

### Requirement: The paywall sells the workflow, never a saving (brief §9.4, §13.6)

The sheet SHALL carry a headline and at most four bullets, each naming a capability that ships and that annex A §A.10 assigns to Pro: a searchable job book instead of one-off calculations; stock continuity — actual use recorded and offcuts reusable in the next job; QR labels that return to the same piece; full reports and a notebook backup. Each bullet SHALL map to a `ProFeature` and the proof that satisfies its shipped claim (`DEC-bill-13`).

The sheet SHALL NOT claim or imply money saved, waste eliminated, `optimal` results, `never lose stock`, certification, a user count, a rating, a testimonial, a customer logo, urgency or a discount (brief §0.4, §9.4, §13.6), and SHALL NOT imply future features, cloud, sync or ongoing updates, because one payment buys the shipped build (brief §9.1). It SHALL show the store price, say the purchase is one-time, and offer `Restore purchase` and `Not now`.

#### Scenario: Copy audit

- **WHEN** both locales' paywall strings are read against the annex A §A.10 table
- **THEN** every bullet names a Pro capability that exists, and no saving, rating, logo or urgency wording appears

#### Scenario: Translation is real

- **WHEN** `ru-RU` is selected with a long price string
- **THEN** the sheet renders fully translated copy without truncation and without an English fallback sentence

### Requirement: The debug entitlement path cannot reach a release build (brief §8.7, §13.6)

Local development MAY override entitlement, and only in this shape, all of it at once: a `BuildConfig.ALLOW_DEBUG_PRO` constant declared `true` **only** in the `debug` build type and `false` in `release`; the override reachable only from a debug-only Settings entry, never a default and never a preference in a release build; a persistent on-screen banner naming the overridden state; and a production `ProPolicy` whose only writer of `PRO` is a verified purchase. No shipping gesture, `local.properties` switch, flavour or remote value SHALL grant Pro.

Three checks SHALL hold: `assembleRelease` SHALL fail when the release build type sets the flag true or when `ALLOW_DEBUG_PRO = true` appears outside the `debug { }` block; a `testReleaseUnitTest` on a clean install with Billing unavailable SHALL observe `FREE`; and a source scan SHALL find no release-visible file writing `Entitlement.PRO` without a purchase id.

#### Scenario: Release build cannot be talked into Pro

- **WHEN** the release variant is installed with no purchase and every debug entry point is looked for
- **THEN** none exists and no sequence of taps reaches `PRO`

### Requirement: Release criteria are a billed test matrix (brief §11.2, §8.7, §13.6)

| # | Case | Produced by | Pass observation | Automatic? |
| --- | --- | --- | --- | --- |
| 1 | Fresh install, nothing owned | clean install, no purchase | `FREE`; every gate fires at its named action; price from Play | yes (fake client) |
| 2 | Real purchase | licence tester, test card | `PURCHASED` → `PRO` in the same session; acknowledgement sent | no (+ fake client) |
| 3 | Pending | licence tester / delayed method | no unlock; pending copy; a later `PURCHASED` unlocks once | partly |
| 4 | Cancellation | back out of Play's sheet | no unlock, no charge, sheet re-offers the price | yes (fake client) |
| 5 | Failure | declined test card / service error | no unlock; named failure; retry succeeds | partly |
| 6 | Reinstall / restore | uninstall → install → `Restore purchase` | `PRO` restored, nothing charged | no |
| 7 | Offline launch after activation | airplane-mode relaunch | `UNKNOWN_OFFLINE`; Pro behaviour; all data readable; note shown | yes |
| 8 | Account mismatch | Play account without the purchase, cache `PRO` | downgrade to `FREE`, message names switching accounts, data intact | no |
| 9 | Billing unavailable | Play Store disabled / service killed | no unlock; engine, ledger and files unaffected | yes |
| 10 | Acknowledgement failure | injected acknowledge error | `PRO` retained, note shown, retry acknowledges once | yes |
| 11 | Already owned | buy again on an owning account | no second charge; query grants `PRO` | no |
| 12 | Refund / revocation | refund the order in Console | next query downgrades; ledger readable; new Pro work gated | no |
| 13 | No subscription exists | Console → Monetization → Products | exactly one one-time product, zero subscriptions | no (console read) |
| 14 | No always-Pro path | release install, all debug routes | unreachable | yes + manual |

Rows 1, 4, 7, 9, 10 and 14 SHALL be automated against a fake Billing client in `domain/`+`platform/` tests; the rest are manual checklist items whose observed result is recorded in the handoff, and an unrun row is `UNVERIFIED`, never a pass.

**The matrix runs against a dated baseline, and two of its rows are about what must not exist.** Play Billing `9.1.0` and `minSdk 26` are **dated references** (annex A §A.23): the version is re-verified at version freeze from the official release notes, and a freeze that resolves a different one re-reads this table's state names, acknowledgement order and product types against that version before any row is claimed — the table records a checked date, never a compatibility proof. Rows 1–14 exercise one one-time product, so **no subscription product may exist in code or in Console**, and row 13's Console reading is the only evidence about the catalogue: an unread Console leaves that row `UNVERIFIED` rather than passing it. The owner's UI-acceptance verdict (`annex E`) is a product decision about the interface and SHALL NOT appear here as a Billing case, an entitlement or a purchase state — no row of this matrix may pass, fail or change because of it.

#### Scenario: The matrix is the release gate

- **WHEN** phase 1 hands the app over
- **THEN** every automated row passed in `node scripts/run-slot-tests.mjs --slot barstock` and every manual row is either observed on the test device or reported unrun

### Requirement: Billing's data consequences are declared, not assumed away (FR-SET-007, brief §10.2)

The Data safety answers SHALL come from the built app and its SDKs and SHALL declare what Google Play Billing processes — at minimum purchase history, and device or other identifiers where the merged manifest and the SDK's own disclosure say so — under the console's current taxonomy; `no data collected` SHALL NOT be answered while a Billing SDK is bundled. The privacy policy SHALL describe local storage, user-initiated export and sharing, and Google Play purchase handling. The page, the form and the in-app policy link are `workshop-experience`'s; this spec supplies the billing facts they must contain (`DEC-bill-15`).

Purchase tokens, order ids and raw purchase payloads SHALL NOT enter a JSON notebook backup, a PDF or a CSV (brief §8.6), SHALL NOT be shown to the user, and SHALL NOT be logged in a release build.

#### Scenario: Declaration matches the bundle

- **WHEN** the Data safety form is compared with the merged manifest and the Billing dependency
- **THEN** purchase handling is declared, no "collects nothing" answer contradicts the bundle, and the policy states the store's role

#### Scenario: Purchase data stays out of the notebook

- **WHEN** a Pro user exports a JSON backup and searches it for purchase material
- **THEN** no token, order id, price or entitlement state is present

## Error states

Owned here, shown where the failure happens, calm and actionable, never a raw code or exception (brief §10.3).

| State | Trigger | User sees | Guaranteed |
| --- | --- | --- | --- |
| Billing unavailable | init failure, Play Store missing or disabled | purchases unavailable right now, retry offered; notebook untouched | no grant, core work unaffected |
| Billing service error | disconnected / `SERVICE_UNAVAILABLE` mid-flow | the failure named, retry offered | no grant |
| Price unavailable | product details fail or empty | unavailable-with-retry, no number | no purchase control |
| Pending | `PENDING` at buy or on launch | payment pending; Pro turns on when Play confirms; the blocked action named | no grant, no second charge |
| Cancelled | user leaves Play's sheet | the sheet still open at the price, no error banner | no grant |
| Purchase failed | declined card, timeout, unknown error | the failure in plain words, retry, `Restore purchase` | no grant |
| Already owned, unconfirmed | `ITEM_ALREADY_OWNED` and the query returns nothing | owned-on-this-account-but-unconfirmed, with restore | no second charge, no grant yet |
| Purchase not restored | successful query, no purchase on this account | nothing owned here; switch account in Play and retry | cached state downgraded only on `OK` |
| Account mismatch | cached `PRO`, successful empty query | the purchase belongs to another Play account, with the switch instruction | all data kept |
| Acknowledgement failure | acknowledge error after `PURCHASED` | Pro active, confirmation outstanding, retried | `PRO` retained, retry idempotent |
| Refunded or revoked | purchase gone from a successful query | gates closed, data still readable; what Pro still does | nothing deleted |
| Unverified offline | no network or service, cached `PRO` | one non-blocking note that the store is unreachable and nothing was lost | `UnknownOffline`, full read access |
| Entitlement cache unreadable | corrupt DataStore value | `FREE` for new Pro work, all data readable, re-check promised | no data loss, no fabricated `PRO` |

## Decisions taken in this spec

- **DEC-bill-01** — `pro_lifetime` is one constant, one product, one purchase type. Rejected: per-flavour ids — a second Play product to keep in sync for no benefit, and the shape that lets a build sell what the Console does not know about.
- **DEC-bill-02** — `UnknownOffline` is **permissive** for a previously verified purchase, with no expiry window. Rejected: an expiring trust window, and a hard block offline — the persona works where signal is poor, `FR-BILL-005` forbids locking their files, and a grant the buyer already earned is not a boundary when there is no server to protect.
- **DEC-bill-03** — verify → grant → acknowledge; an acknowledgement failure keeps Pro and retries. Rejected: acknowledge-first (a failure between the calls loses the unlock for the session) and revoking on acknowledgement failure (punishing the buyer for a network error).
- **DEC-bill-04** — `ProFeature` and `ProDecision` live in `domain/`, and every gate asks `ProPolicy`. Rejected: an `isPro: Boolean` passed through screens — it cannot say *which* capability was refused, and it is the scattered check brief §13.3 forbids.
- **DEC-bill-05** — `PRO_PRICE_CENTS = 1999` is arithmetic only. Rejected: formatting it as a fallback price — Play may charge another currency amount, and a fallback states a number nobody will be billed.
- **DEC-bill-06** — no purchase without a price shown in the session. Rejected: proceeding when details fail — it charges against a price the user never saw, the complaint `FR-BILL-007` exists to prevent.
- **DEC-bill-07** — the eight Billing outcomes are distinct states with distinct copy. Rejected: one generic error handler — it cannot tell "you cancelled" from "Play is down", and `FR-BILL-003` names each.
- **DEC-bill-08** — the app instructs an account switch, never performs one. Rejected: launching Play's account management from the app — this app has no account, Play owns that surface, and a wrong switch could strand a paying user.
- **DEC-bill-09** — only an `OK` response with an empty list may downgrade; errors never do. Rejected: treating any empty result as not-owned — one interrupted query would strip a paying shop of its notebook's Pro work.
- **DEC-bill-10** — `EntitlementState` is cached in DataStore, not the notebook database, and never enters a backup, PDF or CSV. Rejected: a Room table — it would travel inside JSON backup/restore, so restoring a file could grant Pro, and brief §8.6 forbids carrying billing state.
- **DEC-bill-11** — gates fire on production, never on reading. Rejected: hiding Pro-created records on downgrade — annex A §A.10 forbids locking data the user already made, and a ledger the owner cannot read is worse than a closed `Receive stock` button.
- **DEC-bill-12** — the paywall is a sheet at the action plus one footer line, never an interstitial. Rejected: a full-screen upsell after the first result — `FR-BILL-008` and brief §9.4 both name it as the failure.
- **DEC-bill-13** — every bullet maps to a shipped `ProFeature`. Rejected: adapting the brief's marketing language into the sheet — benefit prose drifts from the build, and a bullet naming an unfinished feature is a false claim at the moment of payment.
- **DEC-bill-14** — the catalogue gate is standalone catalogue management, while a spec created from inside a job is free. Rejected: gating spec creation outright — the free tier must plan a real material (annex A §A.10, "limited to what a job needs"), and a calculator that cannot name steel is not useful.
- **DEC-bill-15** — the Data safety answer about purchases is derived from the merged manifest and the SDK, never from intent. Rejected: answering "collects nothing" because no factory server exists — the Billing SDK is still a bundled transmitter, and brief §10.2 forbids the claim until it is verified.
- **DEC-bill-16** — advanced templates are Pro under `ADVANCED_TEMPLATES`, on brief §9.2's own list and on annex A §A.10's Pro table (`FR-JOB-011`). `job-workbook` gates them, this spec supplies the `ProFeature`, and the sheet bullet maps to it; the three places name one capability and one boundary. Rejected: leaving templates ungated — the matrix and `job-workbook` would then disagree about the same action.

## Honest limits

- **There is no server-side verification.** A modified client can forge `PRO` and nothing here detects it. The Play-sanctioned remedy is a verification server; the app has no backend by design (brief §9.1), so this is a stated exposure, not an oversight.
- **Code cannot prove no subscription exists in Play Console.** The source test proves none is *used*; the console product list is a human reading, recorded in the checklist, and row 13 of the matrix can be `UNVERIFIED`.
- **The displayed price is a string Play returned**, not a calculation: whether it equals the final charge after tax and regional pricing is Play's answer, not this app's.
- **Pending completion is Play's timing.** The app can show `PENDING` and re-query; it cannot know when, or whether, Play will deliver the purchase.
- **An unacknowledged purchase may be refunded before a retry succeeds**, and the app cannot prevent or detect that; it can only keep retrying and keep Pro meanwhile.
- **The cached entitlement is per device and per Play account.** A new device with no network is `FREE` until a restore succeeds, even for a paying user; what is at stake on the old device is local and stays there.
- **Downgrade lags Play's query.** A refund or revoked purchase is noticed on the next successful query; between refund and query the device keeps Pro, which is honest rather than intrusive.
- **The manual rows of the matrix are human claims.** Rows 2, 3, 5, 6, 8, 11, 12 and 13 are observations someone records; a fabricated record passes every check this spec describes.
- **Gate completeness rests on call sites.** The source test proves Billing is confined to `platform/billing` and that one policy exists; it cannot prove a future screen calls it. One gated component plus review is the mitigation, not a proof.
- **The free tier's usefulness is a product judgement**, taken at checkpoint 1 with the app in hand, not a measurement this spec can produce.
