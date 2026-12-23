# task-04-compose-screen

**Stage:** 3 / 4, the UI half: one Compose screen added to a slot.

## Goal

Add one screen to an existing slot - a Compose screen with its route, its UI state and
its strings - that passes the Dark Factory's UI baseline: Navigation 3 back-stack hosting,
adaptive layout, text that can wrap and grow, motion, a 48 dp target with a name for
every interactive element, insets consumed, a reachable settings surface whose
preferences act, and no hardcoded user-facing prose.

## Inputs

- `scaffold/android-compose/app/src/main/java/com/gexetr/scaffold/ui/home/HomeScreen.kt`
  and `ui/PlayKilnApp.kt` are the template shape: `HomeRoute` (collects state) →
  `HomeScreen` (stateless) → `HomeContent`, with `Modifier.padding(innerPadding)` +
  `consumeWindowInsets(innerPadding)`, `heightIn(min = 48.dp)` on actions, and
  `stringResource(...)` for every string.
- `apps/2026-10-05-unit-walk/` is a complete slot with the same shape at scale.

## Constraints

- May change: the slot's `app/src/main/java/.../ui/**`, its `res/values/strings.xml`
  and `res/values-<locale>/strings.xml`.
- May not change: the slot's contracts (`economics.json`, `differentiators.json`,
  `naming.json`), `store/**`, and any other slot.
- Every user-facing string is a resource in every declared locale (no prose in Kotlin);
  no fixed-width layout that clips a longer translation.
- The screen is reachable from the app's navigation, and a preference it reads is a
  preference the settings surface writes.

## Acceptance evidence

```bash
node scripts/verify.mjs --slot <slug>     # the ui group: uiux.*, settings.*, locale.*
```

Read the `ui` group: `uiux.navigation`, `uiux.adaptive`, `uiux.text-layout`,
`uiux.motion`, `uiux.a11y`, `uiux.insets`, `uiux.platform`, `uiux.content-colour`,
`settings.surface`, `settings.reachable`, `settings.language`, `settings.theme`,
`settings.behaviour`, `settings.strings`, `settings.persistence`,
`locale.multilingual`, `locale.placeholder`, `locale.hardcoded`. Each finding is a
`file:line`.

## Known-good baseline

Measured 2026-12-12 on `apps/2026-10-05-unit-walk` through the sensors directly:
`uiuxFindings` 4 notes (splash-screen API, list/shared-element motion, text
selection, autofill content types - each a "worth considering" note, not a
finding), `settingsFindings` 0, `localizationFindings` 0.

A correct answer leaves no gated finding: the same zero for settings and locale, and
no uiux finding other than that class of note. UNVERIFIED here: the assembled
`--slot` run itself (it also reads the pack and the build row); the command above
decides it.
