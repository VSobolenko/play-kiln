# BarStock UI/UX audit

**Slot:** `apps/2026-10-26-barstock` · **Package:** `com.gexetr.barstock` · **Date:** 2026-12-12
**Mode:** read-only. No code, Gradle or git was touched; the only file written is this report.
**Bar:** `.cursor/rules/ui-ux-baseline.mdc`, `visual-identity.mdc`, `app-settings.mdc`, `localization.mdc`, `.cursor/rules/app-depth.mdc`, `docs/research/2026-10-02-visual-hierarchy-and-attention.md`.

---

## Verdict

BarStock is **not** an unstyled Material demo: it has a real, declared workshop identity (warm paper fields, a blue-teal saw accent, squared 10 dp panels, a 4 dp spacing scale, a hand-drawn `BarDiagram`, a seven-stage section strip, 48/64 dp targets) and its information design is genuinely strong — the plan screen opens on solver status, yield, bars, waste and offcut value, and the cut ticket opens on the bar, the part, the planned length and the three saw actions. What keeps it below the factory's modern-UI bar is that **several of the identity's own promises are declared and never delivered**: the monospaced tabular numeric voice (`Type.kt:113`, `Type.kt:123`) is used nowhere, there is not one animation in the whole app, the settings surface offers a dynamic-colour switch against a theme whose comment says it deliberately has no dynamic colour, and a haptics switch that no code ever reads. Back navigation is a text button on every one of thirteen screens because the app ships no icon set at all. These are fixable, and most of them are wiring rather than redesign.

## Scoreboard

| Area | Verdict | Worst finding |
|---|---|---|
| Design identity | **STRONG** | Numeric type voice declared and never used (`Type.kt:113`) |
| Anti-slop | **MIXED** | Zero motion in the entire UI; text-only "Back" on 13 screens |
| Information design | **STRONG** | `ReadingRow` values have no `maxLines`, so long readings wrap under their label |
| Usability | **MIXED** | Dialog/editor state on `remember` only, lost on rotation (`TicketScreen.kt:124`) |
| Consistency | **MIXED** | `MaxMeasure` / `RailWidth` tokens defined and unused; raw `.dp` beside `Dimens` |
| Localization survival | **GOOD** | Fixed 3-button and 3-chip rows that cannot hold `ru` at large font |
| Metric summary | **4 sensors** | 6 uiux notes · 5 settings findings · 0 localization · 1 palette |

---

## What was read and run

Read: `AGENTS.md`, `store/studio.json`, `app/src/main/AndroidManifest.xml`, `res/values/themes.xml`, `res/values/colors.xml`, `res/values-night/colors.xml`, `res/mipmap-anydpi-v26/ic_launcher.xml`, `app/build.gradle.kts`, `MainActivity.kt`, `PlayKilnApp.kt`, all of `ui/theme/*` (`Color.kt`, `Theme.kt`, `Type.kt`, `Shape.kt`, `Dimens.kt`), `ui/common/Components.kt`, `ui/common/ProSheet.kt`, and representative screens `HomeScreen.kt`, `PlanScreen.kt`, `TicketScreen.kt`, `StockScreen.kt`, `InventoryScreen.kt`, `PartsScreen.kt`, `JobDetailScreen.kt`, `SettingsScreen.kt`; plus targeted greps across the whole `ui/` tree (40 Kotlin files).

Run (outputs verbatim in §7): `uiux.mjs`, `settings.mjs`, `localization.mjs`, `palette.mjs`.

Not verified: on-device rendering, font-scale behaviour, dark-theme screenshots, TalkBack order. Those rows are labelled `INFERRED` or `UNVERIFIED` in the ledger.

---

## 1. Design identity

**Measured:** the identity is real and mostly single-sourced. `store/studio.json`'s palette (`paper #F4F1EA`, `ink #1B1D1F`, `accent #0E5A6B`, `green #4C6B45`, `amber #7A5300`, `oxide #A83A2B`) is the same set in `Color.kt:23-43`; `BarstockTheme` (`Theme.kt:141-155`) wires a full light *and* dark scheme plus a `BarstockTokens` extension for warning and diagram inks; `Shape.kt` and `Dimens.kt` exist and are used. This is the "one decision in two places" the factory asks for, with the drift the gate measures.

| FINDING | EVIDENCE | SEVERITY | SLOP | RECOMMENDATION |
|---|---|---|---|---|
| The numeric voice is declared but never used. Every length, kerf, quantity and total is rendered in proportional body text, so a column of cut lengths does not align digit for digit — the exact defect the comment above the style says it exists to prevent. | `Type.kt:113` (`NumericTextStyle`), `Type.kt:123` (`NumericDisplayTextStyle`); grep over `app/src/main/java` finds no other reference | **major** | **yes** | Apply `NumericTextStyle` to `ReadingRow`'s value (`Components.kt:241`), `StepRow`'s planned/actual lengths (`TicketScreen.kt:511-520`), `PlanBarCard`'s caption (`PlanScreen.kt:413`); use `NumericDisplayTextStyle` for the shop-mode big number (`TicketScreen.kt:456`). |
| The launch window paints a different colour than the theme's first frame, so every cold start flashes. | `res/values/colors.xml:11` `#FBFDF9` vs `Color.kt:43` `LightBackground #F4F1EA`; `res/values-night/colors.xml:5` `#191C1A` vs `Color.kt:94` `DarkBackground #121416` | minor | no | Set both window colours to the scheme's actual `background` hex, or generate them from `Color.kt`. |
| The launcher seed colour is a green that appears nowhere in the declared identity and is referenced by nothing. | `res/values/colors.xml:5-6` (`playkiln_seed #006C4C`, `playkiln_seed_dark #63DBA6`); studio accent is `#0E5A6B` (`studio.json:14`) | polish | no | Delete the unused seeds, or point them at `accent`/`accent_pale`. |
| Four chromatic hue families against a limit of three. | `palette.mjs`: `store/studio.json:1 palette.families` — H27.8 oxide, H78.1 amber, H143.9 green, H216.7 accent | minor | no | Fold one family: either drop `oxide` from the declared pack palette (errors can use `amber`'s deep tone) or move `green` towards the accent's hue. |

## 2. Anti-slop

| FINDING | EVIDENCE | SEVERITY | SLOP | RECOMMENDATION |
|---|---|---|---|---|
| **No motion anywhere.** No list-item animation, no content-size animation, no crossfade, no shared element, no explicit `NavDisplay` transition. Rows appear and disappear instantly; the cut list reorders with a hard cut. | grep over `ui/` for `animateItem\|AnimatedVisibility\|Crossfade\|animateContentSize\|SharedTransitionLayout` → 0 hits; `PlayKilnApp.kt:89-92` `NavDisplay` has no `transitionSpec`; sensor note in §7 | **major** | **yes** | `Modifier.animateItem()` on the ticket/parts/stock lists, `AnimatedVisibility` for banners and save lines, `animateContentSize` on the current-cut panel, and an explicit `transitionSpec` on `NavDisplay`. |
| **No icon system at all.** Back, more, settings and every action are text buttons; there is not a single `Icon(` call and no Material icon dependency. | `Icon(` → 0 hits; `app/build.gradle.kts:164-208` has no `material-icons` artifact; back as text on 13 screens, e.g. `TicketScreen.kt:134-138`, `InventoryScreen.kt:93-94`, `HistoryScreen.kt:65`, `ReportScreen.kt:160` | **major** | **yes** | Vendor one licence-cleared icon set with `docs/icon-provenance.md`, and use a back arrow / overflow glyph in every `navigationIcon`. |
| Empty states are a title, a sentence and optionally a button — no mark, no illustration, no example. Used in eleven places. | `Components.kt:252-278`; call sites `HomeScreen.kt:241`, `PartsScreen.kt:432`, `PlanScreen.kt:207`, `HistoryScreen.kt:108`, `StockScreen.kt:196`, `InventoryScreen.kt:149/165/180`, `JobsScreen.kt:181/187/193`, `ReconcileScreen.kt:125`, `ReportScreen.kt:194`, `JobDetailScreen.kt:113` | minor | **yes** | Put the slot's own mark glyph (`StageGlyph`-style, `Components.kt:139`) or a small `BarDiagram` sample in `EmptyState`, and one concrete next step. |
| `ErrorState` exists and is called nowhere, so no screen has a retry path. Failures surface as a banner or a bare loading line. | `Components.kt:281`; grep for `ErrorState(` finds only the definition | **major** | no | Route load/export failures through `ErrorState` (retry wired to the view model), or delete it so the vocabulary is honest. |
| The tablet detail placeholder is one line of text in the top-left of an empty pane. | `PlayKilnApp.kt:230-236` `DetailPlaceholder` | minor | **yes** | Give it the mark, a heading and a short body, centred in the pane. |
| `StatusPill`'s dot colour is written through a no-op expression that always evaluates to `ink`. | `Components.kt:190` `drawCircle(color = Color(0xFF000000).copy(alpha = 1f).let { _ -> ink })` | polish | no | `drawCircle(color = ink)`. |
| The stage glyph repeats every four stages across seven stages, so DETAILS and TICKET are the same circle, PARTS and RECONCILE the same square, STOCK and REPORT the same triangle — despite the function's own claim that shape carries position. | `Components.kt:137-161` (`index % 4`) | **major** | no | Give each of the seven stages its own geometry, or drop the glyph and rely on the label. |

## 3. Information design

This is the slot's strongest area, and the audit found no boilerplate first screens:

- **Plan** (`PlanScreen.kt:217-262`): solver badge, yield pill, bars used, parts placed, waste, offcut value, purchase cost, unplaced count — real numbers from the solver, before any export section.
- **Ticket** (`TicketScreen.kt:444-468`): bar *n* of *m*, part label, planned length at `headlineSmall`/`displaySmall`, remainder, and the three saw actions.
- **Home** (`HomeScreen.kt:292-316`): the bench board is three live tiles (active jobs, parts to cut, offcuts), not a marketing hero.

| FINDING | EVIDENCE | SEVERITY | SLOP | RECOMMENDATION |
|---|---|---|---|---|
| `ReadingRow`'s value has no `maxLines` or overflow, so a long reading (the plan-assumption sentence, a money value) wraps under its label instead of staying in its column. | `Components.kt:241-248`; the long value at `PlanScreen.kt:281-287` | minor | no | `maxLines = 2` + `TextOverflow.Ellipsis` on the value, `weight` on the label only. |
| The home title is a two-line `Column` inside `TopAppBar`'s title slot, which is a fixed-height single-line slot. | `HomeScreen.kt:123-133` | minor | no | Move the subtitle into the list as a first item, or use a `LargeTopAppBar`-style header. (Font-scale overflow is `INFERRED`, not measured.) |

## 4. Usability

| FINDING | EVIDENCE | SEVERITY | SLOP | RECOMMENDATION |
|---|---|---|---|---|
| **The haptics setting is theatre.** `hapticsEnabled` is read in `MainActivity` and passed into `PlayKilnApp`, where it is never used; no haptic is performed anywhere. | `MainActivity.kt:43`, `PlayKilnApp.kt:81`; grep for `LocalHapticFeedback\|performHapticFeedback` → 0 hits; `SettingsScreen.kt:261-266` | **major** | no | Perform `HapticFeedbackType` on cut-recorded / problem / destructive confirm when the flag is on, or remove the switch. |
| **The dynamic-colour switch contradicts the theme.** The settings screen offers "Use the wallpaper palette", while the theme's own comment says it deliberately has no dynamic colour and always composes the declared scheme. | `SettingsScreen.kt:230-243`; `Theme.kt:138-146` | **major** | no | Remove the switch (and `AppSettings.dynamicColor`, `AppSettings.kt:57`) — the identity is the point. |
| Editor and dialog state is on `remember`, not `rememberSaveable`, so a rotation loses it: the shop-mode toggle, the open done/problem dialog, the typed actual length, and the saw parameters typed by hand. | only `SettingsScreen.kt:187` uses `rememberSaveable`; `TicketScreen.kt:124-128`, `TicketScreen.kt:536` (`actual`), `PartsScreen.kt:178-184`, `StockScreen.kt:517-520` | **major** | no | `rememberSaveable` for every dialog flag and text field; `SavedStateHandle` where the value belongs to the view model. |
| The cut panel puts three weighted buttons in one row. At 360 dp each is ~100 dp, and the Russian labels are longer than the English ones, so they wrap or clip. | `TicketScreen.kt:469-483`; `values/strings.xml:319-321` vs `values-ru/strings.xml:318-320` (`Пропустить рез`) | **major** | no | `Done` full width, `Skip`/`Problem` as a second row or an overflow, or icon+label with `maxLines = 1`. |
| The inventory tab row is three `FilterChip`s in a plain `Row` with no scroll and no `FlowRow`, so it clips at large font scale. | `InventoryScreen.kt:125-141` | **major** | no | `horizontalScroll` (as `SectionStrip` already does at `Components.kt:98`) or `FlowRow`. |
| Inactive stage pills have no accessible name: only the selected stage renders text; the rest are a bare `Canvas` glyph. | `Components.kt:98-134` | **major** | no | `Modifier.semantics { contentDescription = stageLabel(stage) }` on every pill. |
| Three back buttons keep the default `TextButton` height (40 dp), below the 48 dp target the rest of the app honours. | `InventoryScreen.kt:94`, `HistoryScreen.kt:65`, `ReportScreen.kt:160` (no `heightIn`) | minor | no | Add `Modifier.heightIn(min = Dimens.MinTarget)` as the other ten screens do. |
| No undo anywhere; destructive actions rely on a confirm dialog only. | grep for `SnackbarHost\|undo` → 0 hits; `PartsScreen.kt:180` (`deleting`), `TicketScreen.kt:292-303` | minor | no | A `Snackbar` with Undo for part delete and stock movement. |

Positive, measured: `windowSoftInputMode="adjustResize"` (`AndroidManifest.xml:26`), `enableEdgeToEdge()` with `consumeWindowInsets` on the scrolling screens (`MainActivity.kt:35`, `HomeScreen.kt:155`), `clip48` targets (`Components.kt:165-168`), 64 dp saw actions (`Components.kt:728`), and keyboard options that match each field's grammar (`Components.kt:395-401`, `416-424`).

## 5. Consistency

| FINDING | EVIDENCE | SEVERITY | SLOP | RECOMMENDATION |
|---|---|---|---|---|
| `MaxMeasure` and `RailWidth` are declared and never used, and the shell never reads a window size class, so on a tablet text runs the full width and there is no rail. | `Dimens.kt:36,39`; only adaptive API used is `ListDetailSceneStrategy` (`PlayKilnApp.kt:7-9`) | **major** | no | Read `currentWindowAdaptiveInfo()` and cap content at `MaxMeasure` on expanded widths. |
| Raw `.dp` values sit beside `Dimens` in the settings screen. | `SettingsScreen.kt:197` (48.dp), `:211` (24.dp), `:219` (16.dp), `:565` (12.dp), `:578` (16/24.dp) | polish | no | Replace with `Dimens.MinTarget`, `Dimens.XXL`, `Dimens.Gutter`, `Dimens.M`. |
| The shape language says "nothing is a pill", but pills are used in the strip, the status pill and the Pro chip. | `Shape.kt:8-9` vs `Components.kt:116`, `:181`, `:702` (`RoundedCornerShape(50)`) | minor | no | Either allow a pill for status-only surfaces and say so in `Shape.kt`, or use `Dimens.PanelCorner`. |
| Shared vocabulary is under-used: `PreferencesRow` and `ChoiceDialog` exist but are called once or never. | `Components.kt:462` (0 call sites), `Components.kt:527` (1 call site, `PartsScreen.kt:573`) | polish | no | Fold settings rows onto `PreferencesRow`, or delete the dead component. |

Dark-theme parity is **good**: a complete dark scheme (`Color.kt:72-118`), dark tokens for warning and diagram inks (`Theme.kt:118-127`), and a `values-night` window background. The only dark defect is the window hex mismatch above.

## 6. Localization survival

Measured: `localization.mjs` returns **no findings**; every visible string is a resource (no hardcoded prose found in the greps); `values/strings.xml` has 656 keys and `values-ru/strings.xml` 655, the single difference being `app_name`, which is deliberately `translatable="false"` (`values/strings.xml:5`). The stage strip already renders inactive stages as glyphs so seven stages survive the longest locale (`Components.kt:83-87`), and the plan export buttons are deliberately stacked because the Russian label is longer (`PlanScreen.kt:310-312`).

The survivable-by-design claim stops at the two fixed rows in §4 (the three-button cut row and the three-chip inventory row) and at the two-line `TopAppBar`. With `ru` at 200 % font scale those are the places that break.

---

## 7. Metric summary — sensor output, verbatim

### `uiuxFindings('apps/2026-10-26-barstock')` → 6 notes, 0 failing findings

```
the splash-screen API (core-splashscreen + installSplashScreen()) is absent from app/src/main — worth considering, and a note rather than a finding because it is a perceived-start-up improvement, and the research rates splash continuity as needing a device and a stopwatch (see docs/ui-ux-standards.md, "The modern Android platform surface")
the Photo Picker (PickVisualMedia) is absent from app/src/main — worth considering, and a note rather than a finding because it is the recommended path only for a slot that reads the user media, and a slot that never does needs neither the picker nor the permission (see docs/ui-ux-standards.md, "The modern Android platform surface")
haptic feedback (LocalHapticFeedback / performHapticFeedback) is absent from app/src/main — worth considering, and a note rather than a finding because presence is a token while the semantic HapticFeedbackType is the actual point, and a scan cannot judge it (see docs/ui-ux-standards.md, "The modern Android platform surface")
list-item and shared-element motion (animateItem / SharedTransitionLayout) is absent from app/src/main — worth considering, and a note rather than a finding because it is load-bearing on a list whose order changes and decorative on a static one, which depends on the data (see docs/ui-ux-standards.md, "The modern Android platform surface")
text selection (SelectionContainer) is absent from app/src/main — worth considering, and a note rather than a finding because it helps only where the app output is text a user would want to copy (see docs/ui-ux-standards.md, "The modern Android platform surface")
autofill content types (Modifier.contentType(...)) is absent from app/src/main — worth considering, and a note rather than a finding because it applies only where the slot collects identity fields, and the wrong hint is worse than none (see docs/ui-ux-standards.md, "The modern Android platform surface")
```

### `settingsFindings('apps/2026-10-26-barstock')` → 5 findings

```
app/src/main/java/com/gexetr/barstock/data/AppSettings.kt:57: 'dynamicColor' is declared and persisted but never read outside the settings surface and the data layer, so the toggle would do nothing. A control that changes no behaviour is theatre
app/src/main/java/com/gexetr/barstock/data/AppSettings.kt:64: 'activeKerfProfileId' is declared and persisted but never read outside the settings surface and the data layer, so the toggle would do nothing. A control that changes no behaviour is theatre
app/src/main/java/com/gexetr/barstock/data/AppSettings.kt:74: 'logoUri' is declared and persisted but never read outside the settings surface and the data layer, so the toggle would do nothing. A control that changes no behaviour is theatre
app/src/main/java/com/gexetr/barstock/data/AppSettings.kt:75: 'largeTypeShopMode' is declared and persisted but never read outside the settings surface and the data layer, so the toggle would do nothing. A control that changes no behaviour is theatre
no ViewModel consumes the settings store, so the composable would have to talk to DataStore itself; the published pattern is repository → ViewModel → collectAsStateWithLifecycle
```

### `localizationFindings('apps/2026-10-26-barstock')` → 0 findings

```
[]
```

### `paletteFindings('apps/2026-10-26-barstock')` → 1 finding

```
store/studio.json:1 palette.families: 4 chromatic hue families (H27.8: oxide | H78.1: amber | H143.9: green+green_pale | H216.7: accent_deep+accent) exceed the 3 of rule 25 (HCT chroma >= 24 is chromatic; families merge within 30°)
```

---

## 8. Top 10 fixes, ranked

1. **Wire the numeric voice.** Use `NumericTextStyle` / `NumericDisplayTextStyle` in `ReadingRow`, the ticket step rows and the shop-mode number. It is the identity's own promise, it is one-line changes, and it makes cut lists scannable at the saw. (`Type.kt:113`, `Components.kt:241`)
2. **Make the settings honest.** Remove the dynamic-colour switch and the dead `largeTypeShopMode` / `logoUri` / `activeKerfProfileId` fields, and either implement haptics or drop the switch. (`SettingsScreen.kt:230-266`, `AppSettings.kt:57-75`, `PlayKilnApp.kt:81`)
3. **Add motion.** `animateItem()` on the ticket, parts and stock lists; `AnimatedVisibility` for banners; `animateContentSize` on the current-cut panel; an explicit `NavDisplay` transition. (0 hits today)
4. **Adopt one icon set** with provenance and use it for back, more and the saw actions. (`Icon(` → 0 hits)
5. **Persist UI state.** `rememberSaveable` for dialog flags and typed text, so rotation cannot lose a half-entered cut measurement. (`TicketScreen.kt:124-128`, `:536`, `StockScreen.kt:517-520`)
6. **Fix the two fixed rows for `ru` at 200 %.** The three-button cut row and the inventory chip row. (`TicketScreen.kt:469-483`, `InventoryScreen.kt:125-141`)
7. **Give every stage pill an accessible name**, and give the seven stages seven distinct glyphs. (`Components.kt:98-161`)
8. **Finish the adaptive shell**: read the window size class, cap content at `MaxMeasure`, and give the detail placeholder real structure. (`Dimens.kt:36-39`, `PlayKilnApp.kt:230-236`)
9. **Make empty and error states real**: a mark in `EmptyState`, and `ErrorState` wired for retry instead of a dead component. (`Components.kt:252-289`)
10. **Reconcile the small inconsistencies**: window background hexes, unused seed colours, the pill-vs-shape comment, and the 40 dp back buttons. (`colors.xml:11`, `values-night/colors.xml:5`, `Shape.kt:8`, `InventoryScreen.kt:94`)

---

## Claim ledger

| CLAIM | LABEL | EVIDENCE |
|---|---|---|
| The app has a full light and dark scheme plus extension tokens, not library defaults | MEASURED | `Theme.kt:14-88`, `Theme.kt:98-127`, `Color.kt:23-135` |
| `studio.json`'s palette and `Color.kt` declare the same light-scheme values | MEASURED | `studio.json:12-22` vs `Color.kt:23-43` |
| The numeric text styles are declared and used nowhere | MEASURED | `Type.kt:113,123`; repo-wide grep returns only those two lines |
| There is no animation API anywhere in `ui/` | MEASURED | grep for `animateItem\|AnimatedVisibility\|Crossfade\|animateContentSize\|SharedTransitionLayout` → 0 hits |
| There is no `Icon(` call and no Material icon dependency | MEASURED | grep `\bIcon\(` → 0 hits; `app/build.gradle.kts:164-208` |
| Back navigation is a text button on thirteen screens | MEASURED | `navigationIcon` grep: 13 files |
| Three back buttons have no 48 dp modifier | MEASURED | `InventoryScreen.kt:94`, `HistoryScreen.kt:65`, `ReportScreen.kt:160` |
| Four preference fields are persisted and never read by behaviour | MEASURED | `settings.mjs` output; `AppSettings.kt:57,64,74,75` |
| The dynamic-colour switch contradicts the theme's stated design | MEASURED | `SettingsScreen.kt:230-243` vs `Theme.kt:138-146` |
| `hapticsEnabled` is passed and never consumed | MEASURED | `PlayKilnApp.kt:81`; no `LocalHapticFeedback` anywhere |
| `rememberSaveable` is used only once | MEASURED | grep: `SettingsScreen.kt:187` only |
| `ErrorState` and `PreferencesRow` are never called | MEASURED | grep: definition only (`Components.kt:281`, `:462`) |
| The window background hexes disagree with `Color.kt` | MEASURED | `values/colors.xml:11` `#FBFDF9` vs `Color.kt:43` `#F4F1EA`; `values-night/colors.xml:5` `#191C1A` vs `Color.kt:94` `#121416` |
| The stage glyph repeats every four stages | MEASURED | `Components.kt:149` `index % 4` |
| Russian and English have 655/656 string keys, differing only by the non-translatable `app_name` | MEASURED | key-set comparison of both `strings.xml`; `values/strings.xml:5` |
| The palette has four chromatic hue families against a limit of three | MEASURED | `palette.mjs` output in §7 |
| The three-button row and the chip row clip at 200 % font in `ru` | INFERRED | fixed `Row` + `weight(1f)` (`TicketScreen.kt:469-483`) and no scroll (`InventoryScreen.kt:125-141`), with the `ru` labels at `values-ru/strings.xml:318-320,420-422`; not rendered on a device |
| The two-line `TopAppBar` title overflows at large font scale | INFERRED | `HomeScreen.kt:123-133`; `TopAppBar` title slots are single-line height by default |
| Inactive stage pills are silent to TalkBack | INFERRED | `Components.kt:98-134` draws a glyph with no semantics; TalkBack order was not run |
| The app is beautiful / the design is good | UNVERIFIED | no program can judge this; the owner judges at checkpoint 1 |
| `icons.provenance` / `icons.*` would pass or fail for this slot | UNVERIFIED | no `icons/provenance.json` exists in the slot; would be decided by `node scripts/verify.mjs --slot barstock` (not run in this read-only audit) |
| Dark theme renders correctly on device | UNVERIFIED | scheme and tokens exist (`Theme.kt:52-88`); no screenshot or device run |
