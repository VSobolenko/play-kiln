# Serialwise: appliance record, filter clock, warranty vault, claim pack

Proposal for `serialwise` · scout shelf: home & family life admin · 2026-12-12

## Category and job

Home records / maintenance (Play: House & Home, Lifestyle). The job: keep every appliance's
identity, service history, filter sizes and warranty dates in one offline file; know what is due;
and produce a claim-ready pack when something breaks or a warranty is invoked.

**Paying user:** the owner-occupier or landlord with 10-40 appliances who has once needed a receipt
and could not find it; secondary buyer: someone filing an insurance claim after water damage.
**What is bought and when:** one-time unlock ($9.99) at the moment the user needs the claim pack
or the second appliance set. Free tier: 3 appliances, no PDF pack.

## The wedge, one sentence

An offline appliance vault that reads each data plate and receipt on the phone itself, keeps a
per-appliance filter/service clock, and exports a claim-ready PDF pack with receipt scans and
serial numbers embedded for insurance or repair claims - one-time price, no account, no cloud.

## Archetype and rejected alternatives

Chosen: `purchase_led_single_unlock` (requires `billing`).

- `ads_led_utility` rejected: users handle private receipts and serial numbers; ad SDKs would
  transmit exactly what the wedge promises stays on-device, and a records app is opened rarely -
  poor ad inventory.
- `purchase_led_repeat_sales` rejected: nothing to re-sell; the claim pack is generated on-device
  with no per-use cost.
- `purchase_only_no_ads` rejected: a paid-up-front records app has no discovery surface; the free
  tier is what lets the user enter three appliances and meet the paywall at the claim pack.

## Demand evidence (labelled)

- ON RECORD: HearthLog is live on Play, free + Premium at $29.99/yr for this exact job
  (hearthlog.cyberboon.app, read 2026-12-12) - money on display.
- ON RECORD: Paperkeep (iOS) sells Pro at CHF 49 one-time / 19.90 per year for document +
  warranty reminders (neo-horizon.com/apps/paperkeep, read 2026-12-12).
- ON RECORD: Hearthfile ships appliance/serial/receipt/warranty/filter/reminder/export records
  (apps.dartscreative.com support page, dated 2026-06-06).
- ON RECORD: Coffer is building an eleven-app local-first suite including Upkeep (home
  maintenance), not yet released (cofferapps.com, read 2026-12-12).
- MEASURED: HouseBook 100K+ installs / 4.5 stars / 1.14K reviews; Find my stuff 50K+ / 4.79 stars /
  954 reviews; HomeZada 10K+ / 2.3 stars / 56 reviews with subscription and lockout complaints
  (Play listing cards, this recon run).
- ON RECORD: Centriq shut down 2026-01-31, orphaning users' PDFs and receipts.
- Strength: **strong for the job, mixed for the price point** - the shelf proves owners pay for this
  job, not that they prefer one-time pricing.

## The revenue arithmetic, with the division shown

- Price: $9.99
- Play service fee 15 % (first $1M/yr): -$1.4985
- Net per sale: **$8.4915**
- Target $500/month: 500 / 8.4915 = 58.9 -> **59 sales/month**
- At an assumed 2.5 % install->sale (INFERRED, unverified): ~2,360 installs/month.

## Kill criteria

120 days, at least 400 installs, at least $120 revenue.

## Job shape (before / during / after)

- before `capture-receipt-and-plate` (`data_in`) - import receipt scans and data-plate photos.
- during `appliance-record` (`core_operation`) + `filter-schedule` (`reminder`) + `find-anything`
  (`find`) - the vault, the service clock, search by room/brand/serial.
- after `claim-pack` (`data_out`) + `warranty-clock` (`reminder`) + `never-lose-it` (`durability`)
  - the claim-ready PDF, the warranty countdown, a backup that survives a lost phone.

## Device capabilities

- camera: used - `CAMERA` runtime permission, to photograph data plates and paper receipts when
  the user chooses the camera instead of the picker.
- photo picker / gallery: used - `PickVisualMedia`, no permission; the primary receipt import.
- media playback or capture: not used.
- microphone: not used.
- location: not used.
- motion sensors: not used.
- contacts / calendar: not used (an ICS export is a file, not the calendar provider).
- notifications / reminder: used - `POST_NOTIFICATIONS`, filter and warranty reminders via
  `WorkManager`.
- home-screen widget: not used.
- share / export: used - `ACTION_SEND` to hand the claim pack to insurance or email.
- Bluetooth / USB: not used.
- files / SAF: used - `ACTION_CREATE_DOCUMENT` for the PDF pack, `ACTION_OPEN_DOCUMENT` for backup
  restore.

## Naming

Field scored 0-5 (weights jobFit 20 / search 15 / distinct 15 / radio 15 / unique 15 / length 10 /
locale 10): **Serialwise** (coined compound, 81.5) chosen; Homestead Ledger (74, reads as
accounting), Hearthwright (71, radio test wright/rite), Claimpack (68), Nookvault (66, "vault" is
the shelf's word), Warranty Warden (63, rejected: keyword-led, radio test), Home Maintenance (28,
negative control). Collisions avoided: Paperkeep, HearthLog, Hearthfile, Coffer, Upkeep are taken
on this shelf (ON RECORD).

## Visual direction

"Workshop manual" identity: graphite #1C1B18 field, parchment #F4EFE6 surfaces, safety amber
#E0A100 reserved for due/overdue, plate-steel blue-grey secondary. Condensed grotesque headings
over tabular mono for serials. Slot-owned components: an engraved data-plate card, a service
timeline, a filter gauge ring, and a claim-pack preview with page thumbnails and an embossed stamp
for claim status.

## Build estimate (information only)

Roughly 2-4 weeks of Dark Factory work including OCR wiring and PDF composition.

## Honest unknowns

- Whether owners prefer one-time $9.99 over HearthLog's $29.99/yr (UNVERIFIED).
- Install->sale conversion (UNVERIFIED).
- OCR legibility of stamped data plates (UNVERIFIED).
- Whether the claim pack is used or merely appreciated (UNVERIFIED).
