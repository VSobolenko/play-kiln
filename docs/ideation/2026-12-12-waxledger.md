# WaxLedger: Notary Journal

Proposal for `waxledger` · scout shelf: solo-professional workflows · 2026-12-12

**Completeness note, disclosed rather than papered over:** the scout returned a sketch for this
idea - its own file was a combined economics+naming draft with missing schema fields and no full
proposal text. This document carries what was actually returned; the 12-line capabilities
section and the derived naming field are still owed before the slot could be scaffolded.

## Category and job

Professional record-keeping for a commissioned notary. Each act must be journaled as it legally
happens - date, signer, ID evidence, document type, fee - and the journal must be producible
years later for a court, an auditor or the commissioning authority.

**Paying user:** a commissioned notary (mobile notary, loan signing agent, small office). The
audience is large: 4,442,904 commissioned US notaries (ON RECORD, NNA 2022 census).

**What is bought:** the complete journal once - the entry set, the PDF/CSV export and the backup
stay free forever after that.

**Price:** $7.99 one-time (`purchase_led_single_unlock`, capability `billing`).

## The wedge, one sentence

An offline-first notary journal bought once, where the record never leaves the phone unless the
notary exports it, and the export is free forever.

## Demand evidence

| Fact | Label | Evidence |
|---|---|---|
| The notary-journal shelf exists, rated leaders at 5K+/10K+ installs | MEASURED | play.google.com/store/search?q=notary+journal (2026-12-12) + AppBrain/Chrome-Stats |
| NotaryAct rents at $4.99/mo, $49.99/yr, $99.99/yr | MEASURED | notaryact.com/pricing |
| Notary eJournal: 5K+ installs, 4.6★ | MEASURED | Play page + AppBrain |
| Sealbook charges a subscription after 2 entries; 1+ installs, 1.8★ card | MEASURED | AppBrain (partners.format.notary), Play search card |
| A NotaryAct reviewer reports it "deleted my 17 pending entries" | MEASURED | Chrome-Stats Play review quote (com.fujitsu.ru.gdc.notaryact) |
| Pricing complaints on NotaryAct | ON RECORD | apprecs.com/ios/577611054 |
| 4,442,904 US notaries | ON RECORD | nationalnotary.org 2022 NNA census |
| US Notary Journal is $29 one-time, web-only | MEASURED | usnotaryjournal.com |
| No rated leader sells the journal one-time | MEASURED | the hand-classified shelf table |
| Notaries prefer offline custody | INFERRED | from the cloud-first leaders; no review says it in words |
| An offline journal needs no CA registration | INFERRED | Cal. Gov. Code § 8231.14 names online-notarization platforms; unconfirmed |
| The "notary" job is not taken in the registry | MEASURED | registry/apps.json id/name/idea fields |

## The revenue arithmetic, with the division shown

- Price $7.99; Play fee 15 % = $1.20; refunds allowance ≈ $0.16
- Net per sale: 7.99 − 1.20 − 0.16 ≈ **$6.63**
- Target $100/month: 100 / 6.63 = 15.1 → **16 sales/month**
- At an assumed 2 % unlock conversion: 16 / 0.02 = **≈ 800 installs/month**

## Kill criteria

`windowDays` 90 · `minInstalls` 3000 · `minRevenueUsd` 150.

## Archetype rationale

One premium capability, bought once.

- Repeat sales rejected: nothing to re-sell and no metered service.
- Ads rejected: a professional audience, ID documents on screen, no daily-active use.
- Paid-upfront rejected: no discovery outside ad-hostile audiences.

## Job shape (before / during / after)

- before `id-scan-before-act` (`data_in`) - the signer's identity evidence is captured at the table
  with the camera or a barcode scan.
- during `journal-the-act` (`core_operation`) - each act is recorded in sequence with the fields
  the notary's state requires, from a per-state rule set.
- after `export-pdf-csv` (`data_out`) + `offline-custody` (`durability`) - the journal exports as a
  dated PDF and CSV, and the record never leaves the device unless the notary exports it.

## Device capabilities

- camera: used — `ActivityResultContracts.TakePicture`, `android.permission.CAMERA`; without it the signer-ID evidence described in the before stage must be transcribed rather than captured at the table.
- photo picker / gallery: not used — the proposed ID-evidence flow captures a new image and does not select the device photo library.
- media playback or capture: not used — the journal has no audio or video feature.
- microphone: not used — the journal records structured text and images, not voice.
- location: not used — the notary enters the legally relevant place when it is needed; the app does not infer it from GPS.
- motion sensors: not used — no part of recording or exporting an act depends on device motion.
- contacts / calendar: not used — signers and appointments are not imported from personal address books or calendars.
- notifications / reminder: not used — the proposal does not promise reminders or scheduled alerts.
- home-screen widget: not used — the journal is opened directly for each act rather than operated from a widget.
- share / export: used — `Intent.ACTION_CREATE_DOCUMENT`; without it the required PDF and CSV cannot be handed to an auditor or commissioning authority as a user-owned file.
- Bluetooth / USB: not used — no proposed scanner, printer, or accessory connection is part of the job.
- files / SAF: used — `ActivityResultContracts.CreateDocument`; without it the offline record cannot be written to a user-chosen backup or export destination.

## Permissions

The camera capture flow requires `android.permission.CAMERA`; the document APIs use the Storage
Access Framework and require no broad storage permission.

## Naming

**WaxLedger: Notary Journal** - carrier plus job noun, score 80/100, en-US 25 characters (5 slack
under Play's 30), ru-RU 26 characters (4 slack; "WaxLedger: Журнал нотариуса" is a
transliteration, not a machine translation).

**The field is incomplete and is not claimed as derived:** the scout returned 4 candidates
spanning 2 archetypes (WaxLedger: Notary Journal 80; Jurat Log 62; eJournal Pro; Notary Journal as
the negative control), while the naming gate requires at least 5 candidates across at least 3
archetypes. No collision screen was run. `waxledger.naming.json` does not exist yet on purpose:
writing one from this sketch would be a field that eliminated nothing.

## Visual direction

Not returned by the scout - still owed.

## Honest unknowns

- The 2 % unlock conversion is unverified (`docs/monetization-strategy.md` §4, not measured here).
- That notaries prefer offline custody is inferred from the cloud-first leaders, not from reviews.
- That an offline journal needs no CA registration is inferred from Cal. Gov. Code § 8231.14 and is
  unconfirmed.
- Whether a professional audience pays $7.99 instead of $49.99/yr is untested.

## What would flip this proposal to FAIL

If a rated leader already sold a complete journal as a one-time purchase, or the subscription
leaders' users were measurably happy with renting (no pricing or cap complaints), the wedge would
be a rename rather than a capability, and the proposal should fail.
