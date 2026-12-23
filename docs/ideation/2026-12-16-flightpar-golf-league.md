# FlightPar: Golf League — proposal

**Date:** 2026-12-16  
**Slug:** `flightpar-golf-league`  
**Application ID:** `com.gexetr.flightpargolfleague`  
**Plans:** `docs/ideation/plans/flightpar-golf-league.{economics,differentiators,naming}.json`

## Decision input

**Category and job.** A volunteer league secretary runs a small weekly golf league season — roster, weekly score cards, league-defined handicaps, points standings, dues and weekly results — on one phone, without a league website or member accounts.

**Paying user, unit, price and moment.** The paying user is the league secretary or commissioner of a workplace, church, club or neighborhood golf league (typically 8–40 players). The paid unit is a permanent one-time unlock for unlimited seasons, members, weekly score cards, handicap/points computation, dues ledger, backup and export, at **$9.99**. Payment is taken after the secretary sets up one league and enters the first weekly card for free, when starting week two, adding more than the free player limit, tracking dues, or sharing/exporting the weekly results sheet.

**Wedge, in one sentence.** FlightPar runs a full weekly golf league season offline on one phone — roster import from a CSV or clipboard, weekly gross/net score entry, automatic league-defined handicap and points standings, a dues ledger, and a shareable weekly results sheet — without a league website, forced member accounts, or a subscription.

## Market evidence

All measurements below were run from the repository root on 2026-12-16.

**Shelf screen and hand-classified job share (MEASURED).** `node scripts/scan-titles.mjs --query "golf league organizer"` returned `verdict=candidate guard=partial (27/29, share 0.93) visible=29`. The relevance guard is not the evidence; hand classification of the 29 visible cards gives **14/29 (0.48)** strict golf-league scoring/administration titles — *The Golf League, League Golfer, Golf League Manager: Pro, Golf League Tracker, Golf League Guru, My Golf League, Unknown Golf, GolfLeagueSite, Golf League Expert, Par Golf League Manager, EZ Golf League, Tapin: Golf League Manager, GemGolfers: Golf Leagues, Big Golf League* — and **20/29 (0.69)** including adjacent golf-tournament, multi-sport league-manager and club-manager tools. The visible long tail also contains games (`Golfing Over It`, `Golf Rival`, `Idle Golf Club Manager Tycoon`), a swing analyzer (`GolfFix`), a football league app (`League Dominator`) and a major-golf event app (`The Masters`); those are off-job and excluded.

**Shelf verdict: `pocket` (mixed screen with demand proven and weak incumbents).** `node scripts/scan-complaints.mjs --query "golf league organizer" --top 6 --concurrency 2` printed `screen: mixed — demand proven, 8 weak incumbent(s), but 0.41 of rated are strong — enter only with a specific angle`. The top enriched cards are on-job even though the long tail is diluted: 8/8 on-card titles in `golf league software` and 7/8 in `golf league organizer` (the eighth is the multi-sport `Tournament & league manager` from Competize).

| Query | "Golf league software" top 8 (MEASURED) |
|---|---|
| `com.thriwe.golfone` — The Golf League | unrated, 50K+ |
| `com.leaguegolfer.leaguegolfermobileapp` — League Golfer | 4.1★, 16 reviews, 5K+ |
| `com.golfleague.guru` — Golf League Guru | **2.7★**, 34 reviews, 10K+ |
| `areddy.GolfLeagueTrackerPWA` — Golf League Tracker | 4.5★, 13 reviews, 5K+ |
| `com.ychung86.mygolfleague` — My Golf League | unrated, 5+ |
| `com.Golf.App` — Golf League Manager: Pro | unrated, 10+, **paid $9.99** |
| `com.golfleaguesite.livescoring` — GolfLeagueSite | 4.7★, 36 reviews, 1K+ |
| `com.ezgolfleague.golfapp` — EZ Golf League | **3.5★**, 34 reviews, 1K+ |

Evidence command: `node scripts/enrich-market.mjs --query "golf league software" --query "golf league organizer" --top 8 --concurrency 3`. The same run measured `com.unknowngolf` (Unknown Golf) at **3.9★**, 50 reviews, **10K+**, with declared IAP. A third enrichment, `node scripts/enrich-market.mjs --query "golf league secretary" --top 8 --concurrency 3`, returned `com.golfleague.guru` and `com.unknowngolf` again at the same ratings/installs, plus the adjacent (non-golf-classified) `League Secretary` at 4.8★ / 1,540 reviews / 100K+.

**Money on display.** The shelf shows a paid golf-league app (`Golf League Manager: Pro`, $9.99), an IAP-enabled 10K+ league app (`Unknown Golf`), and two web-league-platform companions with real reach: `com.golftripgenius.android.leaguegenius` at **4.7★ / 500K+** and `com.golfsoftware.weblmappandroid` at **4.0★ / 10K+**. Most enriched cards declare neither ads nor IAP (0 ads and 0 IAP across the 8 `golf league software` cards), which is a declared-badge reading and not evidence that nobody pays; the paid comparable and IAP card show money is attempted on the shelf.

**Weak-incumbent complaints (MEASURED).** `node scripts/scan-complaints.mjs --query "golf league organizer" --top 6 --concurrency 2` read 18 reviews, 11 critical, with 3 ads complaints coming from the game `Idle Golf Club Manager Tycoon` (27% of critical) and single counts for account, broken, confusing-ui, crash, notifications, paywall, performance and value. The direct package reading `node scripts/scan-complaints.mjs --package com.golfsoftware.weblmappandroid --package com.golftripgenius.android.leaguegenius --package com.ezgolfleague.golfapp --package com.rbwsoftware.imagappforms --package com.Golf.App --package com.golfleaguesite.livescoring` read 15 reviews, 9 critical:

- **Golf League Guru** (`com.golfleague.guru`, 2.7★, 10K+): sampled 1★ — *"The primary reason I use this app is for a golf league to keep score. This app literally won't let me put my score in because it thinks it's the 2nd w…"*; another 1★ calls the app and website *"terribly designed."*
- **EZ Golf League** (`com.ezgolfleague.golfapp`, 3.5★, 1K+): sampled 2★ — *"Results and leader board never load. Don't get notification about birdies, etc. Some in league do, most don't."*
- **Unknown Golf** (`com.unknowngolf`, 3.9★, 10K+, IAP): sampled 1★ — *"Not a golfgame, registration with USGA required, etc.. Uninstalked"*; sampled 2★ — *"Simply couldn't login"*; sampled 3★ — *"Very user unfriendly…"*
- **GolfSoftware.com** (`com.golfsoftware.weblmappandroid`, 4.0★, 10K+): 2 of 3 sampled reviews critical on notifications/support — *"Arrogant customer support. Just horrible service. Did not read or understand the email…"*
- **LeagueGenius** (`com.golftripgenius.android.leaguegenius`, 4.7★, 500K+): sampled 1★ cites a forced email/password reset loop; sampled 2★ cites poor network performance; sampled 1★ mentions a confusing Android experience.
- **GolfLeagueSite** (`com.golfleaguesite.livescoring`, 4.7★, 1K+): sampled 2★ — *"Was working ok but locked up after trying to save a score. I tried force stopping the app twice before uninstalling and reinstalling. It still won't l…"*

The reachable pocket is the 1K+–10K+ league app at 2.7–3.9★ whose score entry, results loading, or forced-account path fails a volunteer secretary — not the 500K+ tournament platform and not the unrated tiny attempts (My Golf League 5+, Golf League Manager: Pro 10+). The wedge is a phone-first season ledger that does not depend on a league website, a USGA/GHIN account, or a member install base.

**Screened and refused this run (revenue reasons).** Other clubs/classes/teams queries were screened with `scan-market.mjs` / `scan-titles.mjs` on 2026-12-16 and refused before this pick:

| Candidate shelf | Shelf finding | Revenue reason refused |
|---|---|---|
| `dance studio class management` | `dead-zone`, mostly unrated white-label studio apps | No rated demand with money on display; an unrated-only shelf is evidence of failure, not vacancy. |
| `youth sports team roster attendance` | `dead-zone`, 2 of 29 rated | No proven paid demand reading to anchor a price. |
| `club membership dues tracker` | `dead-zone`, 2 of 8 rated | Unrated shelf; no money on display. |
| `scouting troop advancement tracker` | `POLLUTED`, mostly generic scout games or unrated custom troop portals | Shelf answers a different job; no reachable paying pocket. |
| `choir rehearsal planner` / `choir director app` | `mixed`, dominated by singer part-playback apps (`Choir App`, `ChoirMate`, `ChoraLine`) | The money on display serves singers learning parts, not directors planning rehearsals; adjacent job with no director-paying evidence. |
| `martial arts belt tracker` / `dojo management` | `mixed`/`dead-zone`, polluted by general workout apps and `ClassDojo` | No on-job money; query tokens collide with unrelated apps. |

No overlap with the already-queued jobs (teacher gradebook, swim set builder, swing review, guitar studio, oud tuner, crew scheduling, framing/woodworking planners, pilot logbook, amateur-radio logbook) or the killed list in `docs/research/2026-09-24-market-decision.md` §3 / dead zones in `docs/niche-selection.md`. `docs/ideation/plans/` carries no golf-league plan; FrameCoach is a swing-video review tool for a coach and is a different job from league season scoring/administration.

## Revenue model and alternatives

**Chosen archetype: `purchase_led_single_unlock`.** The job is one durable local capability bought once by a volunteer secretary and reused across seasons; the shelf's only paid golf-league app lists at $9.99, giving a measured price anchor. Required capability: `billing` (`capabilities.json` must enable `billing`). Server required: **no**; serving cost **$0** (no backend, no API, on-device data, PDF/CSV export).

**Revenue arithmetic, division shown.**

| Line | Amount |
|---|---|
| Price (one-time unlock) | **$9.99** |
| Play service fee (assumed 15% small-developer tier) | **−$1.50** (`$9.99 × 0.15 = $1.4985`) |
| **Net per sale** | **$8.49** (`$9.99 − $1.4985 = $8.4915`) |
| Serving cost (server/API) | **$0** — on-device ledger and local PDF/CSV export; no account backend |
| Monthly net target | **$200** |
| **Sales per month needed** | **24** (`ceil($200 ÷ $8.49) = ceil(23.56) = 24`) |
| Net at 24 sales/month | `24 × $8.49 = $203.76` |

Before any applicable sales tax/VAT remitted by Play. UNVERIFIED: the account's exact Play fee tier/tax treatment; the 15% assumption follows the Dark Factory's existing small-developer arithmetic (`docs/ideation/2026-10-08-framecoach-swing-review.md`) and must be confirmed in Console.

**Rejected alternatives (revenue terms).**

- **`purchase_led_repeat_sales`** — rejected because a season ledger is durable local data with no honest recurring consumable to resell; adding credits or a server to create repeat sales would invent a cost this audience's price cannot fund.
- **`ads_led_utility`** — rejected because the secretary enters scores at the course or after play, the measured shelf shows 0 ads on the 8 enriched `golf league software` cards, and the complaint pain is paywall/account/loading friction rather than ads; at 1K+–10K+ installs a banner would add negligible revenue while degrading the score-entry moment and undercutting the trust promise.
- **`purchase_only_no_ads`** — rejected because paid-upfront has no discovery funnel; the one measured paid comparable (`Golf League Manager: Pro`, $9.99) sits at only 10+ installs and is unrated, while the shelf's reachable incumbents rely on a free download; a free first-week path tests conversion at the handoff moment.
- **Subscription** — banned outright by Dark Factory rule (`.cursor/rules/ideation-gate.mdc`), and recurring entitlement does not fit a once-a-season volunteer ledger that runs offline.

## Demand evidence

| Claim | Label | Evidence |
|---|---|---|
| `golf league organizer` screen is candidate with guard partial 27/29 (0.93). | MEASURED | `node scripts/scan-titles.mjs --query "golf league organizer"` (2026-12-16). |
| Hand-classified on-job share is 14/29 strict (0.48) and 20/29 including adjacent golf/league tools (0.69). | MEASURED | Same visible 29-card list, hand-classified in `#market-evidence` above. |
| Top cards on the shelf are golf-league apps: 8/8 on-job in `golf league software`, 7/8 in `golf league organizer`. | MEASURED | `node scripts/enrich-market.mjs --query "golf league software" --query "golf league organizer" --top 8 --concurrency 3`. |
| Money is on display: paid $9.99 app, IAP on Unknown Golf, 500K+ LeagueGenius companion, 10K+ GolfSoftware companion. | MEASURED | Same enrichment plus `node scripts/scan-complaints.mjs --package ...` ratings/installs above. |
| Weak incumbents fail on score entry, results loading, forced accounts/support. | MEASURED | `node scripts/scan-complaints.mjs --query "golf league organizer" --top 6 --concurrency 2` and the package run above. |
| A $9.99 one-time unlock converts at 24 sales/month. | UNVERIFIED | No live listing or conversion test exists; inferred from the measured paid comparable and weak-pocket complaints. |

## Promise contract

All promises start `deferred`; the gate-ready file is [`plans/flightpar-golf-league.differentiators.json`](plans/flightpar-golf-league.differentiators.json). Job coverage: **before** → `import-league-roster` (`data_in`, core); **during** → `weekly-score-handicap-standings` (`core_operation`, core); **after** → `share-weekly-results` (`data_out`, core), with `season-ledger-durability` (`durability`, supporting) also in `after`.

| id | weight | jobStage | depthFamily | promise |
|---|---|---|---|---|
| `import-league-roster` | core | before | `data_in` | Import an existing roster/schedule from CSV or pasted spreadsheet text and set course rating/slope once, without an account-bound portal. |
| `weekly-score-handicap-standings` | core | during | `core_operation` | Enter weekly gross scores, mark subs/no-shows, and update league-defined course handicaps, net results and season points with undo. |
| `share-weekly-results` | core | after | `data_out` | Share a clean weekly results sheet (PDF/CSV with net scores, standings and notes) through Android share/save. |
| `season-ledger-durability` | supporting | after | `durability` | Keep the whole season locally with Android backup/restore rules, undoable revision and a manual backup file. |

The connective handoff floor is carried by `import-league-roster` (`ACTION_OPEN_DOCUMENT` / clipboard / `ClipboardManager`) and `share-weekly-results` (`PdfDocument`, `FileProvider`, `ACTION_SEND`), with `season-ledger-durability` proving `dataExtractionRules`/`fullBackupContent`; a deferred promise has no proof field until it ships.

## Naming

Gate-ready file: [`plans/flightpar-golf-league.naming.json`](plans/flightpar-golf-league.naming.json). **Chosen title: `FlightPar: Golf League`** (`carrier_job_noun`, **89/100**, no dimension below 4.0). The field of six scored candidates spans five archetypes:

| Candidate | Archetype | Score | Note |
|---|---|---:|---|
| **FlightPar: Golf League** | carrier_job_noun | **89** | Chosen: golf carrier + explicit organizer job noun, 22 chars. |
| TeeLedger | compound | 85 | Compact ledger name, drops explicit league-admin job phrase. |
| LeagueTee | compound | 80 | Golf + league, but reversed phrase and weaker natural radio test. |
| SundayFoursome | evocative | 76 | Evokes weekly golf, no searchable job noun. |
| PinHigh | coined | 67 | Golf term, describes a shot not league administration. |
| Golf League Manager | descriptive | 66 | Negative control: generic category phrase already used by incumbent `Golf League Manager: Pro`. |

Rejected: **Golf League Manager** (generic head term owned by an existing paid title, no distinctiveness), **TeeLedger** (strong but loses the explicit league organizer search phrase), **SundayFoursome** (weak searchability and no job noun). Localized titles: `en-US` `FlightPar: Golf League` is 22 characters (8 slack); `ru-RU` `FlightPar: Гольф-лига` is 21 characters (9 slack), both inside Play's 30-character cap with at least 5 characters of slack. Collision check: **UNVERIFIED** — no exact Play title search or trademark-register search was run.

## Build honesty

INFERRED estimate: **35–55 agent hours** for the local domain model (leagues, players, weeks, scores, dues, league-defined handicap/points rules), CSV/clipboard import, Scorecard Strip score-entry UI, handicap/standings engine with unit tests, PDF/CSV results export through `PdfDocument`/`FileProvider`/`ACTION_SEND`, backup/restore rules plus manual backup file, Play Billing one-time unlock, settings, en-US/ru-RU localisation and a device journey. **No server required**; serving cost $0. The handicap rule must be presented as the league's own configured rule, not an official USGA/GHIN index; the engine's formula and points/dues arithmetic need explicit unit tests. Estimate is information only, never a selection or kill criterion.

## Permissions and capabilities

- **Capabilities required:** `billing` only (one-time in-app unlock); no `ads`, no backend service, no paid API.
- **Permissions:** no dangerous runtime permissions are requested. Play Billing declares the billing permission and uses network access for purchase/restore; `FileProvider` is declared for sharing exported files. No camera, microphone, location, contacts/calendar, motion-sensor or notification permission is used.
- **Data safety:** season data, scores, dues and backups stay on the device; nothing is transmitted off the device by FlightPar itself, while Play Billing's own purchase data flow must be declared truthfully on the Data safety form.

## Device capabilities

Each capability is answered `used` or `not used`; a `used` line names the API and what the job loses without it.

- camera: not used — the job imports roster text and enters scores; no step in the weekly season ledger is a photograph.
- photo picker / gallery: not used — no photo enters the league ledger; roster import is CSV or pasted text.
- media playback or capture: not used — no video, audio or media capture is part of league scoring.
- microphone: not used — all score and dues input is typed; no voice capture.
- location: not used — the course is a named venue typed by the secretary; no GPS is needed to score a league night.
- motion sensors: not used — no swing or step tracking; the app is a season record, not a sensor tool.
- contacts / calendar: not used — the roster is imported from CSV/clipboard and results are shared through Android share, not address-book or calendar writes.
- notifications / reminder: not used — v1 keeps the weekly workflow inside the app and avoids adding a runtime notification permission for a once-a-week ledger.
- home-screen widget: not used — there is no meaningful partial score entry for a home-screen widget in v1.
- share / export: used — `PdfDocument` for the weekly results sheet plus `FileProvider` and `ACTION_SEND`; without it the secretary cannot send results to the league, and the handoff stays trapped on one phone. Manifest permission: none.
- Bluetooth / USB: not used — no course hardware, launch monitor or external sensor is paired.
- files / SAF: used — `ACTION_OPEN_DOCUMENT` to import a CSV roster and `ACTION_CREATE_DOCUMENT` to save a backup or results file to a user-chosen folder; without it the secretary retypes every player and cannot keep a durable off-app backup. Manifest permission: none.

## Visual direction

The mark is a slot-owned **three-ball flight** glyph — three offset dots following a shallow arc into a small flag notch — on a dawn-links palette of ink-pine, sand, chalk and a single vermilion flag accent. The slot-owned component is a **Scorecard Strip**: a nine-hole ruled score strip with net-score boxes, a running points chip and a course-handicap stamp in the margin, instead of stock Material cards.

## Kill criteria

Three finite numbers, encoded in `flightpar-golf-league.economics.json`: **60 days**, **300 installs**, **$200 revenue**. Read at the 60-day window; missing any one is a `MISSED` verdict and the slot is archived with the reason.

## Honest unknowns

- Willingness to pay $9.99 one-time versus a free spreadsheet or a league-funded website; the $9.99 anchor is one tiny paid incumbent (10+ installs).
- Whether 300 installs and 24 net sales/month are reachable with no paid acquisition channel; the shelf exposes badges and installs, not conversion or revenue.
- Whether secretaries will accept a single-phone secretary ledger instead of live multi-member score entry; leagues expecting every player to type scores may reject the offline boundary.
- League handicap/points rules vary widely; whether a configurable league-defined rule is enough without claiming an official USGA/GHIN index is unverified.
- No title or trademark clearance for FlightPar has been run.
- Russian-locale discoverability of the Latin carrier and the naturalness of `Гольф-лига` need native review.

## Falsifier

The proposal flips to **FAIL** if a direct Play title/enrichment/complaint read finds a reachable 10K+ incumbent that already delivers offline one-phone season scoring with roster import, league-defined handicap/points, dues and a clean share/export without account or subscription — or if the post-release reading misses the thresholds (fewer than 24 net sales/month / under $200 revenue or under 300 installs at 60 days). A trademark/title collision on FlightPar would flip the naming contract, not the job.

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| `golf league organizer` shelf returns candidate verdict with guard partial 27/29 (0.93) over 29 visible cards. | MEASURED | `node scripts/scan-titles.mjs --query "golf league organizer"`, output observed 2026-12-16. |
| Hand-classified job share is 14/29 strict (0.48) and 20/29 including adjacent tools (0.69). | MEASURED | Visible 29-card list in `#market-evidence` above, hand-classified. |
| Top cards are 8/8 on-job for `golf league software` and 7/8 for `golf league organizer`. | MEASURED | `node scripts/enrich-market.mjs --query "golf league software" --query "golf league organizer" --top 8 --concurrency 3`. |
| Golf League Guru is 2.7★/34 reviews/10K+; EZ Golf League 3.5★/34/1K+; Unknown Golf 3.9★/50/10K+ with IAP; Golf League Manager: Pro is paid $9.99 at 10+. | MEASURED | Same enrichment output. |
| LeagueGenius companion is 4.7★/500K+ and GolfSoftware.com companion 4.0★/10K+ with 2 of 3 sampled reviews critical on support. | MEASURED | `node scripts/scan-complaints.mjs --package com.golfsoftware.weblmappandroid --package com.golftripgenius.android.leaguegenius --package com.ezgolfleague.golfapp --package com.rbwsoftware.imagappforms --package com.Golf.App --package com.golfleaguesite.livescoring`. |
| Sampled reviews report blocked score entry, results/leaderboard not loading, required USGA registration and a post-save lockup. | MEASURED | Same package run plus `node scripts/scan-complaints.mjs --query "golf league organizer" --top 6 --concurrency 2`. |
| Query complaint sample has 18 reviews / 11 critical; package sample has 15 reviews / 9 critical. | MEASURED | `node scripts/scan-complaints.mjs --query "golf league organizer" --top 6 --concurrency 2` and the package command above. |
| The golf-league organizer screen is mixed with demand proven, 8 weak incumbents and 0.41 of rated strong. | MEASURED | `node scripts/scan-complaints.mjs --query "golf league organizer" --top 6 --concurrency 2` header line. |
| Other screened club/class/team shelves were refused for no on-job money/pollution. | MEASURED | `scan-market.mjs` / `scan-titles.mjs` runs on dance studio class management, youth sports roster attendance, club membership dues, scouting troop advancement, choir rehearsal planner and martial arts belt tracker, 2026-12-16. |
| Net per $9.99 sale is $8.49 at 15% fee; 24 sales/month clears $200. | INFERRED | Arithmetic in this proposal from the measured $9.99 price and assumed 15% fee; fee/tax tier UNVERIFIED. |
| A $9.99 unlock converts at 24 sales/month and 300 installs in 60 days is reachable. | UNVERIFIED | Needs a live listing and Console outcome reading; no conversion data in the marketplace scan. |
| Build estimate is 35–55 agent hours with no server. | INFERRED | Component list in `#build-honesty`; no prototype exists yet. |
| FlightPar is clear of existing titles/trademarks. | UNVERIFIED | No exact title search or trademark register query has been run. |
