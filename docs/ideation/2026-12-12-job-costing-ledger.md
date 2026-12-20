# Jobful: job-costing ledger for the one-person trade

Proposal for `jobful` · scout shelf: solo-professional workflows · 2026-12-12

## Category and job

Freelancer/solo-trade money workflow: quote -> job -> receipts/hours -> live per-job profit ->
invoice and tax-season pack. **Paying user:** the one-person contractor or tradesperson (handyman,
electrician, painter, landscaper, installer) who prices and bills their own jobs and has no office
staff. **What is bought:** one permanent unlock of the whole ledger (unlimited jobs, clients,
receipt photos, exports, no ads). **Price:** $14.99; **moment of payment:** after the first two or
three real jobs, when the free job limit stops them mid-season.

## The wedge, one sentence

A job-costing ledger for the one-person trade that turns an estimate into a job, books every
receipt and hour against it, and shows that job's live profit - with the whole book owned after one
purchase, offline, no account, exporting an accountant-ready CSV plus a PDF invoice.

## Archetype and rejected alternatives

Chosen: `purchase_led_single_unlock` (requires `billing`).

- `ads_led_utility` rejected: the shelf's loudest complaints are about being monetized, and ads
  inside a money tool opened at a client's table damage the trust the unlock depends on; the
  one-time price already clears the target without a second unmeasured stream.
- `purchase_led_repeat_sales` rejected: nothing here is consumable and there is no server cost to
  fund.
- `purchase_only_no_ads` rejected: an up-front paid app gets no trial and no discovery; a
  free-to-try unlock converts after the user has priced a real job.

## Demand evidence (labelled)

- MEASURED: Invoice Simple Play page - 4.9 stars, 5M+ downloads, IAP; subscription caps invoices
  at 3/10/unlimited on $6.99/$14.99/$21.99 per month or $69.99/$149.99/$219.99 per year.
- MEASURED: Joist Play page - 4.6 stars, 13.7K reviews, 1M+ downloads; a Play reviewer: "after I
  subscribed it sent me an email of a price increase... not cool."
- MEASURED: Workyard's coding of 1,400 Joist reviews - 279 price/tier complaints, 88 "past records
  locked without a subscription"; Billgami's coding of post-2023 1-2 star Joist reviews - 58.7 %
  price, 19.0 % lost access to own records.
- MEASURED: Smart Receipts Play page - 4.5 stars, 10.1K reviews, 1M+; developer reply: "Version 5
  requires ... a Pro Subscription for Data Recovery and Backup."
- MEASURED: MileIQ/Milelance price ladder $5.99 -> $8.99 -> $13.99/month, $60 -> $90 -> $140/year.
- ON RECORD: Knowify's job costing is absent from its $99 Core plan and present on Advanced.
- INFERRED: the one-person trade values per-job profit because incumbents sell exactly that to
  offices with 2+ staff at $49-$329/month (Contractor Foreman $49+, Knowify $99/329+).
- UNVERIFIED: that the pay-once cohort on this shelf converts (InvoiceWright $39.99, Fair Invoice
  $19.99, SubTotal Pro, Foreman Pro, Vanquote, Moonlighter $69) - their install counts were not
  measured.

## The revenue arithmetic, with the division shown

- Price: $14.99
- Play fee 15 % = $2.25; refund allowance 2 % = $0.30; currency/tax allowance 2 % = $0.30
- Net per sale: 14.99 - 2.25 - 0.30 - 0.30 = **$12.14**
- Target $3,000/month: 3000 / 12.14 = 247.1 -> **248 sales/month**
- At 2 % install->purchase: 248 / 0.02 = **12,400 installs/month**
- Kill floor: $200 / 12.14 = 16.5 -> **17 sales in 90 days**

## Kill criteria

90 days, 1,500 installs, $200 revenue.

## Job shape (before / during / after)

- before = bring in price list, client list, receipt photos (`data_in`)
- during = receipts and hours land on the job and its margin runs live (`core_operation`)
- after = invoice PDF + tax CSV + restorable backup leave the phone (`data_out`, `durability`)

## Device capabilities

- camera: not used in v1 - the Photo Picker covers receipt photos without a runtime permission;
  adding `ACTION_IMAGE_CAPTURE`/`TakePicture` later would need `CAMERA`.
- photo picker / gallery: used - `PickVisualMedia`, no runtime permission; without it the user
  retypes receipts the phone already holds.
- media playback or capture: not used.
- microphone: not used.
- location: not used - no automatic mileage in v1.
- motion sensors: not used.
- contacts / calendar: not used.
- notifications / reminder: used - `NotificationChannel`, `POST_NOTIFICATIONS`; without it an
  unpaid invoice is forgotten.
- home-screen widget: not used.
- share / export: used - `ACTION_SEND`, `ACTION_CREATE_DOCUMENT`, `FileProvider`, `PdfDocument`;
  without it the invoice cannot reach the client.
- Bluetooth / USB: not used.
- files / SAF: used - `ACTION_OPEN_DOCUMENT` to import a client/price CSV and restore a backup.

## Nearest neighbours (ours, identity fields only)

lawn-round-log records mowing round visits and owed balances; barstock plans cuts for a
fabrication shop; open proposal market-day-book records market-day takings, stock and supplier
balances. This slot's unit is a **job's margin** (estimate vs receipts + hours), not a round, a cut
or a day's takings.

## Naming

Chosen: **Jobful: Job Costing** (19 chars en, 11 slack; ru "Jobful: учёт заказов" 20 chars, 10
slack), score **85.5** (jobFit 4.5, search 4.0, distinct 4.0, radio 4.5, unique 4.0, length 5.0,
locale 4.0). Field: Ledgerline: Job Cost (80.5), Costbook (74), Jobpit (72), Site Margin (70.5),
Profit Pocket (69), Job Costing (73, descriptive), Invoice (62.5, negative control). Rejected:
Ledgerline: Job Cost (carrier less familiar in ru, duplicates the generic ledger word); Costbook
(names spending only, not profit); Job Ledger (an existing Play app carries the exact title).
Collisions: UNVERIFIED - no Play search for Jobful was run; this is not trademark clearance.

## Visual direction

Mark: a squared tally glyph, a job card with a filled margin bar, in ink-green; palette: workshop
green with amber reserved for jobs under margin; slot-owned components: a margin strip on every job
card whose fill is cost against quoted, and a receipt stack that peels. Unlike any stock Material
list.

## Build estimate (information only)

~70-100 agent hours: domain model with money arithmetic, job detail with margin, receipt capture,
PDF invoice, CSV export/backup, tests, en/ru. No server, no account, no paid API. Permissions:
`POST_NOTIFICATIONS` only if due-date reminders ship; the Photo Picker needs none.

## Honest unknowns

- Conversion rate (2 %) unverified.
- Whether solo trades pay for software or keep a spreadsheet.
- OCR is not in v1 (receipts are photographed, totals typed).
- The 1M+ fortress incumbents (Joist, Invoice Simple) are reachable only through the pay-once wedge.
- ru localisation needs a native review.
- The earlier killed "field service work order app" was a crew-dispatch fortress - a different job
  from a solo ledger.
