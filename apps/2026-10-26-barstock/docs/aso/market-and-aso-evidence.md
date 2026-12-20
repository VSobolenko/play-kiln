# Market and ASO evidence — `barstock` (BarStock: Cut Planner)

- **Date:** 2026-12-11 (session start 23:58, UTC+3). The complaint scan's own timestamp is `2026-12-11T21:02:28Z`.
- **Slot brief read:** `apps/2026-10-26-barstock/docs/2026-10-23-barstock-cut-planner.md` (linear-stock cut planner + stock ledger for small fabrication shops). No other slot was opened.
- **What was run** (all from `d:\Python\PlayKiln`, PowerShell):

```text
node scripts/scan-market.mjs --query "habit tracker" --query "bjj training log" --concurrency 2
node scripts/scan-market.mjs --concurrency 4 --query "cut list optimizer" --query "cutting optimizer" \
  --query "lumber calculator" --query "board foot calculator" --query "woodworking inventory" \
  --query "offcut inventory" --query "remnant inventory" --query "bar cutting optimizer" \
  --query "pipe cutting calculator" --query "linear cut optimizer" --query "cutting stock calculator" \
  --query "metal cutting calculator" --query "saw calculator" --query "plywood cut list" \
  --query "material list calculator"
node scripts/enrich-market.mjs --top 10 --concurrency 3 --query "cut list optimizer" --query "cutting optimizer" --query "linear cut optimizer"
node scripts/enrich-market.mjs --top 10 --concurrency 3 --query "woodworking inventory" --query "saw calculator"
node scripts/scan-titles.mjs --concurrency 3 --query "cut list optimizer" --query "cutting optimizer" \
  --query "linear cut optimizer" --query "bar cutting optimizer" --query "offcut inventory" \
  --on-job "\b(cut|cutting|optimizer|optimiser|offcut|remnant|neston|saw|bar|stock|sheet|panel|plywood|wood|lumber|kerf|length|planner)\b" \
  --off-job "\b(video|photo|music|piano|guitar|hair|salon|pizza|food|cooking|recipe|workout|fitness|weight|diet|todo|notes|calendar|weather|bank|finance|loan|crypto|wallpaper|ringtone|keyboard|launcher|theme|icon pack|vpn|cleaner|antivirus|dating|chat|ai chat|story|novel|manga|comic)\b"
node scripts/scan-complaints.mjs --top 8 --concurrency 2 --query "cutting optimizer" --query "cut list optimizer"
```

- **Storefront caveat (one signed-out session):** every reading below is signed-out Google Play search (`?c=apps`, `hl=en`, `gl=US`) in a single session. Play search is personalised and geo-dependent, result sets are display-capped (~30 cards), and ratings appear/disappear between fetches — so these readings are **not byte-for-byte reproducible**. This is not hypothetical: in this session the same query, `electrician calculator`, returned `dead-zone` (10/30 rated, median 4.50) in the first run and `fortress` (11/30 rated, median 4.50) in the second run, minutes apart (`node scripts/scan-market.mjs` twice). Every verdict below should be read with that volatility in mind.

---

## 1. Calibration

Controls are the known verdicts recorded in `docs/research/2026-10-02-planners-and-optimisers-evidence.md:36-37`. They ran in the same process as the first scan.

| Control query | Expected (ON RECORD) | Observed (MEASURED) | Seen | Rated | Median | Sensor |
| --- | --- | --- | --- | --- | --- | --- |
| `habit tracker` | `fortress` | **`fortress`** | 22 | 21/22 | 4.60 | agrees |
| `bjj training log` | `dead-zone` | **`dead-zone`** | 29 | 6/29 | 4.40 | agrees |

**Calibration result: PASS** on both controls (`node scripts/scan-market.mjs --query "habit tracker" --query "bjj training log" --concurrency 2`). The sensor is not drifted; the niche readings below are usable as this tool's output. The `electrician calculator` flip noted above is session volatility on a single query, not a calibration failure.

---

## 2. Shelf screen

**MEASURED** by `node scripts/scan-market.mjs --concurrency 4 --query …` (one process, 15 ad-hoc queries plus the default archetype set). `rated/seen` uses the visible-card count as denominator, because that is the display cap the tool reports; it is 30 or fewer. Verdict thresholds: weak = rating below 4.2, strong = 4.5 or above, dead-zone = fewer than 35 % of visible incumbents rated.

| Query | Verdict | Relevance | Seen | Rated/seen | Weak | Median |
| --- | --- | --- | --- | --- | --- | --- |
| `cut list optimizer` | `dead-zone` | ok | 10 | 1/10 | 0 | 4.40 |
| `cutting optimizer` | `dead-zone` | ok | 29 | 4/29 | 2 | 4.10 |
| `lumber calculator` | `dead-zone` | ok | 30 | 10/30 | 3 | 4.55 |
| `board foot calculator` | `dead-zone` | ok | 10 | 2/10 | 1 | 4.05 |
| `woodworking inventory` | **`candidate`** | ok | 30 | 19/30 | 12 | 3.80 |
| `offcut inventory` | `dead-zone` | ok | 30 | 10/30 | 6 | 3.75 |
| `remnant inventory` | `dead-zone` | **partial** | 10 | 3/10 | 1 | 4.90 |
| `bar cutting optimizer` | `dead-zone` | ok | 14 | 3/14 | 1 | 4.30 |
| `pipe cutting calculator` | `dead-zone` | ok | 29 | 7/29 | 4 | 3.90 |
| `linear cut optimizer` | `dead-zone` | ok | 30 | 5/30 | 2 | 4.20 |
| `cutting stock calculator` | `dead-zone` | ok | 30 | 9/30 | 5 | 4.10 |
| `metal cutting calculator` | **`candidate`** | ok | 30 | 12/30 | 6 | 4.15 |
| `saw calculator` | **`fortress`** | ok | 30 | 20/30 | 0 | 4.60 |
| `plywood cut list` | `dead-zone` | ok | 10 | 1/10 | 0 | 4.40 |
| `material list calculator` | `mixed` | ok | 30 | 18/30 | 7 | 4.45 |

Notes, each a fact from the run:

- **MEASURED** `remnant inventory` is the only `partial` relevance row: the shelf mixes a religious publisher (`The Remnant - Kingdom Ministry`, surfaced as an organisation-like publisher) with remnant-wood apps. Its verdict describes a polluted shelf.
- **MEASURED** `offcut inventory` is the one query where the relevance guard said `on-topic` while the hand-classified job share was low (`0.43 < 0.65`, printed by `scan-titles.mjs`): 13 of 30 visible titles were about offcuts/cut planning, the rest generic inventory, POS and home-inventory apps.
- **MEASURED** the two `candidate` shelves are `woodworking inventory` (12 weak of 19 rated, median 3.80) and `metal cutting calculator` (6 weak of 12, median 4.15).
- **MEASURED** `saw calculator` reads `fortress` (20/30 rated, 0 weak) — see §3.4 for what the enriched top 10 actually contains.

---

## 3. Enrichment (top 10 per shelf)

All tables in this section are **MEASURED** by `node scripts/enrich-market.mjs --top 10 --concurrency 3 --query …`. `reviews` is Play's displayed count with the unrounded schema.org twin in parentheses when the page exposes it; `installs` is Play's rounded bucket and `bound` its numeric lower bound; `ads`/`iap` are Play's declared badges (`true`/`false`, never flattened from unknown); `price` is the app's own offer.

### 3.1 `cut list optimizer` — dead-zone, 10 cards, top 10 enriched

| # | Package | Title | Developer | Rating | Reviews (exact) | Installs | Bound | Ads | IAP | Price |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `com.cutlistoptimizer` | CutList Optimizer | Cloptimizer | 4.4 | 9,790 (9,794) | 1M+ | >= 1,000,000 | true | true | free |
| 2 | `com.vinsho.doska` | Cut List Optimizer: Doska | Vinsho | unrated | unknown | 100+ | >= 100 | false | true | free |
| 3 | `com.heyisoft.truepanel` | Cut List Optimizer - TruePanel | Hey I Soft | unrated | unknown | 100+ | >= 100 | false | true | free |
| 4 | `xyz.devnerd.cutlist` | Cut List Planner: Optimizer | NerdDev | unrated | unknown | 0+ | >= 0 | true | true | free |
| 5 | `com.asilarslan.cutforge` | CutForge: Cut List Optimizer | Asil ARSLAN | unrated | unknown | 0+ | >= 0 | false | true | free |
| 6 | `com.zeroxstudio.cutplan` | 0X Cut: Cut List Optimizer | 0X Studio | unrated | unknown | 1K+ | >= 1,000 | false | true | free |
| 7 | `com.zedercabinets.zedercut` | Cut List Optimizer - Zeder Cut | Veeme Media marketing | unrated | unknown | 500+ | >= 500 | false | true | free |
| 8 | `com.cutlist.optimizer` | Kerfo: Cut List Optimizer | Shun Qian Studio | unrated | unknown | 1K+ | >= 1,000 | false | true | free |
| 9 | `pk.edgecraft.cuttingplan` | Cutting Plan: Sheet Optimizer | Edge Craft | unrated | unknown | 1K+ | >= 1,000 | false | false | free |
| 10 | `br.com.planodecorte.mdf` | Plywood Cut List Optimizer | Rafael de Carvalho | unrated | unknown | 50+ | >= 50 | false | true | free |

Summary printed by the tool (MEASURED): ads declared 2, declared absent 8; IAP declared 9, declared absent 1; largest install bucket 1M+.

### 3.2 `cutting optimizer` — dead-zone, 29 cards, top 10 enriched

| # | Package | Title | Developer | Rating | Reviews (exact) | Installs | Bound | Ads | IAP | Price |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `com.cutlistoptimizer` | CutList Optimizer | Cloptimizer | 4.4 | 9,790 (9,794) | 1M+ | >= 1,000,000 | true | true | free |
| 2 | `com.cuttingoptimizer.himoucut.cutting_optimizer` | Cutting Optimizer | allinoneCode | unrated | unknown | 10K+ | >= 10,000 | true | true | free |
| 3 | `com.easycutapp.easycut` | Easy Cut - Cutting Optimizer | Easy Cut Official | unrated | unknown | 1K+ | >= 1,000 | false | true | free |
| 4 | `com.se.cuttingoptimizer` | Cutting Optimizer | S.E. | unrated | unknown | 5K+ | >= 5,000 | false | false | free |
| 5 | `com.gmail.fomichov.m.linearcutting` | Cut Optimizer: Linear Cut List | Maksym Fomichov | unrated | unknown | 5K+ | >= 5,000 | true | true | free |
| 6 | `com.embarcadero.OptimizaCorte` | Cutter - Cutlist Optimizer | Soldier Developer | 3.3 | 2,670 (2,668) | 100K+ | >= 100,000 | true | true | free |
| 7 | `pk.edgecraft.cuttingplan` | Cutting Plan: Sheet Optimizer | Edge Craft | unrated | unknown | 1K+ | >= 1,000 | false | false | free |
| 8 | `com.antinucleus.cutlistoptimizer` | Cutlist Optimizer: Cut List | LoopLab App | unrated | unknown | 10K+ | >= 10,000 | true | true | free |
| 9 | `com.steel.bar.cut.list.optimizer` | Bar Cutting Optimizer | INTELLIGENT SOLUTIONS | 4.0 | 117 (117) | 5K+ | >= 5,000 | true | true | free |
| 10 | `xyz.devnerd.cutlist` | Cut List Planner: Optimizer | NerdDev | unrated | unknown | 0+ | >= 0 | true | true | free |

Summary printed by the tool (MEASURED): ads declared 7, absent 3; IAP declared 8, absent 2; largest install bucket 1M+.

### 3.3 `linear cut optimizer` — dead-zone, 30 cards, top 10 enriched

| # | Package | Title | Developer | Rating | Reviews (exact) | Installs | Bound | Ads | IAP | Price |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `com.gmail.fomichov.m.linearcutting` | Cut Optimizer: Linear Cut List | Maksym Fomichov | unrated | unknown | 5K+ | >= 5,000 | true | true | free |
| 2 | `com.cutlistoptimizer.linearcutlistoptimizer` | Linear Cut List Optimizer | SodCode | unrated | unknown | 50+ | >= 50 | false | false | free |
| 3 | `com.steel.bar.cut.list.optimizer` | Bar Cutting Optimizer | INTELLIGENT SOLUTIONS | 4.0 | 117 (117) | 5K+ | >= 5,000 | true | true | free |
| 4 | `com.bigapps.cut.optimizer` | Cut Optimizer - Cut List | Göksel Pırnal | unrated | unknown | 500+ | >= 500 | true | true | free |
| 5 | `com.cutlistoptimizer` | CutList Optimizer | Cloptimizer | 4.4 | 9,790 (9,794) | 1M+ | >= 1,000,000 | true | true | free |
| 6 | `com.heyisoft.truepanel` | Cut List Optimizer - TruePanel | Hey I Soft | unrated | unknown | 100+ | >= 100 | false | true | free |
| 7 | `com.easycutapp.easycut` | Easy Cut - Cutting Optimizer | Easy Cut Official | unrated | unknown | 1K+ | >= 1,000 | false | true | free |
| 8 | `com.embarcadero.OptimizaCorte` | Cutter - Cutlist Optimizer | Soldier Developer | 3.3 | 2,670 (2,668) | 100K+ | >= 100,000 | true | true | free |
| 9 | `com.awaytix.raskroy` | Cut List Optimizer: Sheets | Awaytix | unrated | unknown | 100+ | >= 100 | true | false | free |
| 10 | `com.cuttingpro.app` | Cutting Optimizer Pro | Devmatrix | unrated | unknown | 1K+ | >= 1,000 | true | false | free |

Summary printed by the tool (MEASURED): ads declared 7, absent 3; IAP declared 7, absent 3; largest install bucket 1M+.

### 3.4 `woodworking inventory` (candidate) and `saw calculator` (fortress)

`node scripts/enrich-market.mjs --top 10 --concurrency 3 --query "woodworking inventory" --query "saw calculator"`.

#### `woodworking inventory` — candidate, 30 cards, top 10 enriched

| # | Package | Title | Developer | Rating | Reviews (exact) | Installs | Bound | Ads | IAP | Price |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `com.patchmedia.woodworkingcutlist` | Woodworking Cut List | PatchMedia | unrated | unknown | 500+ | >= 500 | false | true | free |
| 2 | `com.badowltool` | Bad Owl Tool: Woodworking | Bad Owl Tool | 5.0 | 21 (21) | 100+ | >= 100 | false | false | free |
| 3 | `com.rosebudswood.ai_woodworkers_companion` | AI Woodworker: Design & Build | Rosebud's Wood | 3.5 | 14 (14) | 5K+ | >= 5,000 | false | true | free |
| 4 | `com.triactivemedia.wpandp` | Woodworking Crafts Magazine | Pocketmags.com | 2.3 | 60 (60) | 10K+ | >= 10,000 | false | true | free |
| 5 | `com.pop.woodworking` | Popular Woodworking Magazine | Active Interest Media | 3.2 | 11 (11) | 1K+ | >= 1,000 | true | true | free |
| 6 | `com.Modeling.Labs.Experiments.Studio.Woodworking.Projects` | Woodworking | Modeling Labs Exper... | unrated | unknown | 100+ | >= 100 | true | false | free |
| 7 | `com.finewoodworking` | Fine Woodworking Magazine | Active Interest Med... | unrated | unknown | 1K+ | >= 1,000 | true | true | free |
| 8 | `com.shopcalcpro.app` | ShopCalcPro - Woodworking Calc | KB3Tools | unrated | unknown | 10+ | >= 10 | false | false | paid ($2.99) |
| 9 | `com.hannataylorapps.woodworkingtutorials` | Woodworking Projects | Hanna Taylor Apps | 4.1 | 475 (475) | 50K+ | >= 50,000 | true | true | free |
| 10 | `com.timberly.wood.plans` | Timberly: Woodworking Plans | HUNG VUONG INTERNAT... | unrated | unknown | 10K+ | >= 10,000 | true | false | free |

Summary printed by the tool (MEASURED): ads declared 5, absent 5; IAP declared 6, absent 4; largest install bucket 50K+.

#### `saw calculator` — fortress, 30 cards, top 10 enriched

| # | Package | Title | Developer | Rating | Reviews (exact) | Installs | Bound | Ads | IAP | Price |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `com.emergent.mobilebuild.k9kh7l` | Miter Saw Angle Calculator | Cool25 | unrated | unknown | 1+ | >= 1 | false | false | paid ($3.39) |
| 2 | `com.michaelmurr.sawmillapp` | Sawmill Calculator & Log Cut | Michael Murr | unrated | unknown | 1K+ | >= 1,000 | false | true | free |
| 3 | `com.makeordiestudios.mitersawcalculator` | Miter Angle Calculator | MakeOrDie Studios | unrated | unknown | 10+ | >= 10 | false | false | paid ($8.99) |
| 4 | `com.theo.sawbuck` | Sawbuck: Wood Shop Calculator | ZOMBEE APPS | unrated | unknown | 0+ | >= 0 | false | false | paid ($6.99) |
| 5 | `com.kingcalculator` | King Calculator | Calculator Inc | 4.5 | 13,600 (13,586) | 500K+ | >= 500,000 | false | true | free |
| 6 | `com.sec.android.app.popupcalculator` | Samsung Calculator | Samsung Electronics... | 4.4 | 999,000 (998,644) | 1B+ | >= 1,000,000,000 | false | false | free |
| 7 | `com.hearthborn.studios.ncalc` | N Calc: A Fun Calculator | Hearthborn | 4.6 | 330 (330) | 10K+ | >= 10,000 | false | false | free |
| 8 | `my.android.calc` | Calculator MobiCalc | IP | 4.7 | 87,500 (87,523) | 5M+ | >= 5,000,000 | false | true | free |
| 9 | `macos.log.yield` | Log Yield Calculator: Sawmill | Easy Drawing | unrated | unknown | 10+ | >= 10 | true | false | free |
| 10 | `com.digitalchemy.calculator.freefraction` | Fraction Calculator Plus | Digitalchemy, LLC | 4.9 | 205,000 (204,806) | 10M+ | >= 10,000,000 | true | true | free |

Summary printed by the tool (MEASURED): ads declared 2, absent 8; IAP declared 4, absent 6; largest install bucket 1B+.

**MEASURED** on `saw calculator`, 6 of the enriched top 10 are general-purpose calculators (`Samsung Calculator` 1B+, `Fraction Calculator Plus` 10M+, `Calculator MobiCalc` 5M+, `King Calculator` 500K+, `N Calc` 10K+) and only 4 are saw-specific (`Miter Saw Angle Calculator`, `Sawmill Calculator & Log Cut`, `Miter Angle Calculator`, `Sawbuck: Wood Shop Calculator`, `Log Yield Calculator: Sawmill`), all unrated, three of them paid. The `fortress` verdict is therefore a reading of a shelf dominated by the generic-calculator job, not of the saw job.

---

## 4. Title structure

**MEASURED** by classifying the 45 distinct titles printed by the `scan-titles` and `enrich-market` runs (classification computed in PowerShell over those printed titles: split on `:` or ` - `, length in characters).

| Structure | Count | Share | Examples |
| --- | --- | --- | --- |
| `Brand: Job noun` | 21 | 47 % | `CutForge: Cut List Optimizer` (28), `Kerfo: Cut List Optimizer` (25), `SmartCut: Cut List Optimizer` (28), `CutMap: Cutting Optimizer` (25) |
| Bare job noun / other | 19 | 42 % | `CutList Optimizer` (17), `Bar Cutting Optimizer` (21), `Cutting Optimizer` (17), `Offcut Rack` (11) |
| `Job noun - Brand` | 5 | 11 % | `Cutter - Cutlist Optimizer` (26), `Easy Cut - Cutting Optimizer` (28), `Cut List Optimizer - Zeder Cut` (30) |

Further facts from the same 45-title set:

- **MEASURED** length: max **30** characters, median **26**, and **0** titles over 30. Titles cluster at Play's 30-character cap rather than under it.
- **MEASURED** 42 of 45 titles contain a whole-token match from the cutting/woodworking vocabulary regex. The 3 misses are `Log Yield Calculator: Sawmill`, `Miter Angle Calculator` and `SketchCut` (the match is whole-token, so `Sawmill` and `SketchCut` do not match `saw`/`cut` inside a compound).
- **MEASURED** the strongest incumbent's title is `CutList Optimizer` (17 chars, no brand prefix); the closest direct competitor, `Cutter - Cutlist Optimizer`, puts the job first (26 chars).
- **UNVERIFIED** short/full description contents for every app above. The scripts used do not return description text: `scripts/lib/play-app-detail.mjs` parses title, developer, rating, review count, installs, ads/IAP badges and price only (`play-app-detail.mjs:48-61`). The command that would decide it is a read of each app's Play listing detail page (or adding a description parser to `play-app-detail.mjs` and re-running `node scripts/enrich-market.mjs --query "cut list optimizer" --json`). No keyword claim in this document is based on description text.

---

## 5. Complaint themes

**MEASURED** by `node scripts/scan-complaints.mjs --top 8 --concurrency 2 --query "cutting optimizer" --query "cut list optimizer"`. Play server-renders a sample of its own choosing (measured at 3 reviews per page), so this is the vocabulary of the pocket, not complaint frequency in the population.

Weakest incumbents selected: 4 for `cutting optimizer` (`Cutter - Cutlist Optimizer` 3.3★, `Bar Cutting Optimizer` 4.0★, `Cutting Optimization -Al,Glass` 4.2★, `CutList Optimizer` 4.4★) and 1 for `cut list optimizer` (`CutList Optimizer` 4.4★).

| Query group | Reviews read | Critical (<= 3★) | Without text | Unclassified | Paywall | Notifications |
| --- | --- | --- | --- | --- | --- | --- |
| `cutting optimizer` | 6 | 2 | 0 | 0 | 2 (100 % of critical) | 1 (50 %) |
| `cut list optimizer` | 3 | 1 | 0 | 0 | 1 (100 %) | 0 |

Pocket distribution: **paywall / price / subscription is the only class present in both groups**, and (INFERRED, by summing the two printed tables: paywall hits 2 + 1 over critical 2 + 1) it touches all 3 distinct critical reviews; one of them also matches `notifications`. No `crash`, `data-loss`, `accuracy` or `missing-feature` class fired in this sample.

Verbatim critical reviews (as printed, truncated by the source text itself):

- **`Cutter - Cutlist Optimizer`** (`com.embarcadero.OptimizaCorte`, 3.3★), 2★, November 14, 2026:
  > "I have used paid version, until today. I got notification for price increase, and cancelled it right away. As I mentioned before, if you give us option for one time purchase, I would buy it no questions asked."
- **`CutList Optimizer`** (`com.cutlistoptimizer`, 4.4★), 1★, February 7, 2023:
  > "The app itself is useful. But only when it's unlocked. And to get it unlocked only costs a few $ per month subscription. Plus you can put your subscription "on pause" when not using it. So far so good. I recently "un-paused" my subscription. A monthly fee payment was promptly charged to my credit card, but Cutlist Optimizer remained locked. I tried to contact product support. No answer. And still no change occurred in terms of the app being locked, despite my paying for it..."

Caveat (MEASURED): the second review is from 2023 and the first from 2026; Play serves its own ranking's sample, so age is not controlled. Two paywall complaints are a smell, not a survey.

---

## 6. What the niche looks like

Facts (all MEASURED by the commands in §§2–5 unless labelled otherwise):

- **Who ranks.** One mature leader appears #1 on all three cut-optimizer queries: `com.cutlistoptimizer` (CutList Optimizer, Cloptimizer) — 4.4★, 9,790 displayed reviews (9,794 exact), 1M+ installs, ads and IAP declared, free. The only other rated incumbents on those shelves are `Cutter - Cutlist Optimizer` (3.3★, 2,670 reviews, 100K+) and `Bar Cutting Optimizer` (4.0★, 117 reviews, 5K+).
- **Most of the shelf is unrated.** Per enriched shelf: 1/10 rated on `cut list optimizer`, 3/10 on `cutting optimizer`, 3/10 on `linear cut optimizer`. The rest are unrated with small install buckets (0+ to 10K+).
- **How they monetise.** Across those 30 enriched rows: IAP declared on 24, ads on 16, and all 30 are free to install. In-app purchase is near-universal even where the app is unrated; ads are declared by a majority on two of the three shelves. Paid-upfront pricing appears only on adjacent shelves (`ShopCalcPro` $2.99; `Miter Saw Angle Calculator` $3.39, `Miter Angle Calculator` $8.99, `Sawbuck` $6.99).
- **Where the pocket is, as the screen measures it.** `woodworking inventory` is the one niche query reading `candidate` (19/30 rated, 12 weak, median 3.80): demand proven and the mid-tier weak. `metal cutting calculator` also reads `candidate` (12/30 rated, 6 weak, median 4.15). The optimizer queries read `dead-zone` by the tool's definition (fewer than 35 % of visible incumbents rated) even though a 1M+ app sits on the same shelf.
- **What users complain about.** In the sample read, the paywall/subscription is the only complaint class present in both groups; no capability complaint fired.
- **Names.** `Brand: Job noun` is the modal structure (21/45), bare job nouns are almost as common (19/45), and every title fits Play's 30-character cap with a median of 26.

**INFERRED** (from the facts above; no revenue, retention or conversion number was observed): the cut-optimizer shelf is not short of optimizers, and its rated demand is concentrated in one 1M+ leader, so a new entrant's measurable differences are more likely to come from the workflow around the cut than from the optimizer itself. The complaint evidence points at monetization friction (subscription) rather than a missing cutting capability, and the adjacent inventory shelf is where incumbents are both rated and weak (median 3.80). The `dead-zone` label on the optimizer shelves should not be read as "no demand": the screen treats an unrated app as a failed attempt, and a 1M+ 4.4★ leader on the same page is a counter-example to that reading. This paragraph is a reading of the tables, not a forecast.

---

## 7. Claim ledger

| Claim | Label | Evidence |
| --- | --- | --- |
| `habit tracker` reads `fortress` and `bjj training log` reads `dead-zone` on the calibrated invocation | MEASURED | `node scripts/scan-market.mjs --query "habit tracker" --query "bjj training log" --concurrency 2` (21/22 rated, 4.60; 6/29 rated, 4.40) |
| Those two verdicts are the expected calibration controls | ON RECORD | `docs/research/2026-10-02-planners-and-optimisers-evidence.md:36-37` |
| The sensor showed no drift, so the niche verdicts are usable as the tool's output | INFERRED | the calibration table above, both controls agreeing |
| `electrician calculator` flipped from `dead-zone` (10/30) to `fortress` (11/30) between two runs minutes apart | MEASURED | two `node scripts/scan-market.mjs` outputs in this session |
| A verdict near a threshold is volatile because the rated set changes between fetches | INFERRED | the flip above: 10/30 = 0.333 below 0.35, 11/30 = 0.367 above it |
| The 15 niche queries' verdicts are as tabulated (§2) | MEASURED | `node scripts/scan-market.mjs --concurrency 4 --query …` (15 queries) |
| `woodworking inventory` is `candidate` (19/30 rated, 12 weak, median 3.80) | MEASURED | same scan, `woodworking inventory` row |
| `metal cutting calculator` is `candidate` (12/30 rated, 6 weak, median 4.15) | MEASURED | same scan, `metal cutting calculator` row |
| `saw calculator` is `fortress` (20/30 rated, 0 weak, median 4.60) | MEASURED | same scan, `saw calculator` row |
| `remnant inventory` has `partial` relevance and surfaces a religious publisher | MEASURED | same scan, relevance column + organisation hint `The Remnant - Kingdom Ministry` |
| `offcut inventory` guard said on-topic while hand job-share was 0.43 (13/30) | MEASURED | `node scripts/scan-titles.mjs … --query "offcut inventory" --on-job … --off-job …` |
| CutList Optimizer is 4.4★ with 9,790 displayed (9,794 exact) reviews, 1M+ installs, ads and IAP, free | MEASURED | `node scripts/enrich-market.mjs --top 10 --query "cut list optimizer" --query "cutting optimizer" --query "linear cut optimizer"`, row 1 of each |
| Cutter - Cutlist Optimizer is 3.3★, 2,670 (2,668) reviews, 100K+, ads+IAP | MEASURED | same enrichment, `com.embarcadero.OptimizaCorte` |
| Bar Cutting Optimizer is 4.0★, 117 reviews, 5K+, ads+IAP | MEASURED | same enrichment, `com.steel.bar.cut.list.optimizer` |
| Across the 30 enriched cut-optimizer rows, IAP is declared on 24, ads on 16, and all are free | MEASURED | sums over the three tables in §3.1–3.3 (9+8+7; 2+7+7; 30 free rows) |
| On `saw calculator`'s top 10, 6 are general calculators and the 4 saw-specific apps are unrated, 3 of them paid | MEASURED | `node scripts/enrich-market.mjs --top 10 --query "woodworking inventory" --query "saw calculator"` |
| The `saw calculator` fortress verdict is dominated by the generic-calculator job | INFERRED | the enriched table above: 6/10 cards are general calculators, 5 of them rated 4.4–4.9 |
| `woodworking inventory`'s top 10 has 5 ads, 6 IAP, one paid app ($2.99), largest bucket 50K+ | MEASURED | same enrichment, summary lines |
| Title structures over 45 distinct titles: 21 `Brand: Job`, 19 bare, 5 `Job - Brand` | MEASURED | PowerShell split/length over the titles printed by `scan-titles.mjs` and `enrich-market.mjs` |
| Title lengths: max 30, median 26, 0 over 30 | MEASURED | same computation |
| 42/45 titles contain a whole-token cutting/woodworking vocabulary match | MEASURED | same computation against the `--on-job` regex |
| Paywall is the only complaint class in both groups and touches all 3 critical reviews | MEASURED | `node scripts/scan-complaints.mjs --top 8 --query "cutting optimizer" --query "cut list optimizer"`; 2+1 paywall hits over 2+1 critical reviews |
| No `crash`, `data-loss`, `accuracy` or `missing-feature` complaint fired | MEASURED | same report, complaint profile tables |
| Short/full description text of the incumbents | UNVERIFIED | not returned by `scripts/lib/play-app-detail.mjs` (parses rating, reviews, installs, badges, price only, `play-app-detail.mjs:48-61`); deciding command: read each Play listing detail page, or add a description parser and re-run `node scripts/enrich-market.mjs --query "cut list optimizer" --json` |
| The niche's revenue potential, conversion or willingness to pay | UNVERIFIED | not observable from ratings, badges or review samples; would need Play Console data or a paid test after shipping |
