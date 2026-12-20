# InningKeeper: dugout lineup and cross-team pitch-rest ledger

Proposal for `inningkeeper-dugout-lineup` · scout shelf: sports-club logistics (travel/outdoors
group was skipped: the whole outdoors group is killed) · 2026-12-12

## Category and job

Sports-team logistics for youth baseball and softball: the coach decides who plays where each
inning and must not overuse a pitcher.

**Paying user:** a volunteer or parent youth coach (recreational or travel) managing a roster of
9-15 kids. **What is bought and when:** one lifetime unlock (multi-team, season totals, rest
ledger, card exports) after a free single-team game. **Price:** $4.99.

## The wedge, one sentence

A volunteer youth coach gets tonight's lineup card in one tap, a fair-play fielding rotation, and
a pitch-count rest ledger that follows each pitcher across every team he plays on - so a kid is
never quietly over the limit - instead of a subscription team platform or a single-purpose lineup
app.

## Archetype and rejected alternatives

Chosen: `purchase_led_single_unlock` (requires `billing`).

- `purchase_led_repeat_sales` rejected: nothing consumable; roster and season data are static per
  season.
- `ads_led_utility` rejected: the user is a coach on a phone in the dugout next to parents; a
  banner is worth nothing there, and TeamSnap's 2.9 stars shows what ads cost in this audience.
- `purchase_only_no_ads` rejected: not ad-hostile enough to give up discovery, and a paid-upfront
  app without a free game has no way in.

## Demand evidence (labelled)

- MEASURED: TeamSnap is 5M+ installs, 30.1K reviews and **2.9 stars**, with top reviews
  complaining about full-screen ads that play with sound and a paid "ad-free" tier that does not
  stay ad-free (Play listing, fetched 2026-12-12).
- MEASURED: the lineup shelf is crowded with paid tools rated below 4.2: Baseball Line-Up
  (Manager) 3.4 stars / 241 reviews with ads and IAP; Baseball Softball Lineups 3.7 stars / 10K+;
  Baseball Fielding Rotation App 4.0-4.28 stars / 10K+ with IAP.
- MEASURED: shared complaints - missing batting-order rotation, no enforcement of league rules
  such as consecutive outfield innings, no way to add or remove players mid-game.
- ON RECORD: MLB Pitch Smart sets mandatory rest days by age and pitch count
  (mlb.com/pitch-smart, 2026) - rest tracking is a real rule, not a nicety.
- MEASURED (the falsifier): Fair Innings (com.fernhartlabs.youthbaseballlineup) shipped
  2026-10-29 with rotation, batting order, pitch counts, rest days, a 7-day pitcher calendar and
  a PDF lineup card, and chrome-stats records **3 downloads** on 2026-12-07.

## What would flip it to FAIL

If the cross-team rest ledger and mid-game re-plan do not measurably convert where that free app
did not, the pocket is a FAIL; zero paid sales after 60 days confirms it.

## The revenue arithmetic, with the division shown

- Price: $4.99
- Play fee 15 % on in-app transactions: 4.99 x 0.15 = $0.75
- Net per sale: 4.99 - 0.75 = **$4.24**
- Monthly target $150: 150 / 4.24 = **35.4 -> 36 sales/month** (~432/year)

## Kill criteria

60 days, at least 300 installs, at least $30 revenue.

## Job shape (before / during / after)

- before `roster-and-schedule-in` (`data_in`) - import the roster and the season's games.
- during `fair-rotation-and-rest-guard` (`core_operation`) - one tap builds a fair rotation that
  respects league position rules, and the pitch ledger keeps a resting pitcher off the mound
  across all his teams.
- after `share-the-lineup-card` (`data_out`) + `remind-the-rest-days` (`reminder`) - printable
  lineup and umpire pitch-record PDFs through Android share; a notification when a pitcher is
  eligible again.

## Device capabilities

- camera: not used
- photo picker / gallery: not used
- media playback or capture: not used
- microphone: not used
- location: not used
- motion sensors: not used
- contacts / calendar: used - `READ_CALENDAR`/`WRITE_CALENDAR` optional, to put games on the
  coach's calendar; without it the coach retypes the schedule.
- notifications / reminder: used - `NotificationChannel`, `POST_NOTIFICATIONS`; without it a
  rested pitcher is forgotten.
- home-screen widget: used - `GlanceAppWidget`, tonight's lineup at a glance.
- share / export: used - `ACTION_SEND`, `FileProvider`, `PdfDocument`; without it the card cannot
  reach the assistant coach.
- Bluetooth / USB: not used
- files / SAF: used - `ACTION_CREATE_DOCUMENT`, roster CSV import and season backup.

## Visual direction

Deep field-green and chalk-white with a clay-orange accent. Mark: a stylised dugout cap with an
inning tick. Slot-owned component: a live diamond showing every fielder's name by inning,
readable in the sun, instead of a grid of cards.

## Build estimate (information only)

About 60-90 agent hours. Server: none, all local.

## Honest unknowns

- Willingness to pay beside free apps.
- Whether coaches value the cross-team rest ledger enough to pay.
- Whether the 2.9-star leader's unhappy users leave the platform.
