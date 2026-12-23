---
name: android-compose-slot
description: Build or modify a PlayKiln Android app slot with Kotlin, Jetpack Compose, Material 3, Navigation 3 and modern Gradle. Use when working under apps/*/ or creating UI/domain code for a slot.
---

# Android Compose slot

## Stack

- Kotlin, Jetpack Compose, Material 3
- Gradle Kotlin DSL + `gradle/libs.versions.toml`
- Kotlin Compose Compiler plugin (Kotlin 2.x) — not the old separate compiler artifact
- coroutines / Flow; ViewModel `UiState`
- **Navigation 3** (`NavDisplay`, `rememberNavBackStack`, `NavEntry` per destination)
- KSP if annotation processing is required

Pinned versions live in `AGENTS.md` § Required toolchain — read them there, do not restate them.

## Layout (single-module starter)

```
apps/<slot>/
  settings.gradle.kts
  build.gradle.kts
  gradle/libs.versions.toml
  app/src/main/java/.../MainActivity.kt
  app/src/main/java/.../ui/theme/
  app/src/main/AndroidManifest.xml
  store/          # Play listing pack
  .env.example
  README.md
```

Grow into feature modules only when the OpenSpec design says so.

## Do

- Unique `applicationId` = `com.gexetr.<slug>`
- `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26` (`AGENTS.md` § Required toolchain)
- **Navigation 3, and the host owns the back stack**: `NavDisplay` fed by `rememberNavBackStack(...)`,
  `@Serializable` route keys implementing `NavKey`, one `NavEntry` per destination. Never hand-roll
  `rememberSaveable` + `mutableStateListOf` + `listSaver` behind `NavDisplay` — Navigation 3 keys its
  transitions, predictive back, scene strategies and deep links off the stack it is given.
- **Edge-to-edge at `targetSdk 36`**: `enableEdgeToEdge()` in the activity, and
  `android:windowSoftInputMode="adjustResize"` whenever a text field exists.
  - Consume insets with `safeDrawing` (`Modifier.safeDrawingPadding()` / `WindowInsets.safeDrawing`),
    or consume the `Scaffold` `innerPadding`. `statusBarsPadding()` alone is not enough: `systemBars`
    carries neither the display cutout nor the IME.
  - A scrollable takes the inset in its own `contentPadding`, never as `Modifier.padding()` on a parent.
  - Root the content in a `Surface` that provides the content colour
    (`Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background)`) so `Text`/`Icon`
    do not fall back to Compose's default black.
- **The slot owns its theme**: its own `Color.kt`, shapes, typography, and light/dark mapping. The
  Material 3 defaults — the purple seed and dynamic colour included — are a starting point to
  *replace*, not a finished look.
- **Born multilingual**: every user-facing string is a resource (`stringResource`), and `en` plus a
  second locale ship from the first commit.
- **A settings surface exists and is reachable**: language (in-app picker), theme, and at least one
  behaviour preference that is persisted and read outside the screen.
- `dataExtractionRules` + backup XML
- Text can wrap and grow: no fixed width/height around a label, no `maxLines = 1` without `overflow`
- Every interactive target ≥ 48 dp, with an accessible name
- Previews for non-trivial composables
- `assembleDebug` before claiming UI works; `bundleRelease` happens in `/release` after the
  owner's approval, via `scripts/prepare-release.mjs`
- Run `.cursor/skills/play-compliance/` before status `ready`

## Don't

- Flutter / RN / Expo / XML-first new screens
- A hand-rolled back stack behind `NavDisplay`
- `statusBarsPadding()` as the only inset handling, or a `Scaffold` whose `innerPadding` is dropped
- The Material default purple seed or dynamic colour as the app's look
- Hardcoded user-facing prose (`Text("…")`, `contentDescription = "…"`)
- Commit keystores or real `google-services.json`
- Copy the Dark Factory harness into the slot
- Ship without Data safety / privacy drafts in `store/`

## Where the detail lives

- `.cursor/rules/ui-ux-baseline.mdc` — Navigation 3, adaptive layout, insets, text layout, motion, a11y
- `.cursor/rules/visual-identity.mdc` — the slot's own theme, palette, components and mark
- `.cursor/rules/localization.mdc` — born multilingual, resources, pseudolocale test
- `.cursor/rules/app-settings.mdc` — the settings surface and what belongs in it
- `.cursor/skills/vendor/android/navigation/navigation-3/` and `system/edge-to-edge/` — API details
