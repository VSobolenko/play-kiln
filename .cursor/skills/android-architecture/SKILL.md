---
name: android-architecture
description: Canonical architecture for every PlayKiln slot - layers, unidirectional data flow, coroutines, Navigation 3, durability, DI and testing. Use when designing, building or reviewing a slot under apps/, or when deciding where a piece of code belongs.
---

# Canonical slot architecture

Every slot has the same architecture. A slot that wants a different one needs an OpenSpec design note and the owner's approval; "this app is different" is not a reason, and a one-off architecture per slot is the defect this skill exists to end.

The scaffold (`scaffold/android-compose/`) already ships this shape. Copy it, then grow inside it.

## 1. Modules and packages

Single `:app` module by default. A second module is added only when its OpenSpec change says why (a measured build-time or boundary reason), because every module costs configuration time on every build.

```text
app/src/main/java/<namespace>/
  MainActivity.kt        one activity: enableEdgeToEdge(), theme, app shell
  ui/
    <feature>/           <Feature>Screen.kt, <Feature>ViewModel.kt, <Feature>UiState.kt
    navigation/          @Serializable NavKey destinations (the scaffold keeps them in PlayKilnApp.kt)
    theme/               Color.kt, Type.kt, Theme.kt - the slot's own identity
    components/          brand mark, hero panels, shared vocabulary
  domain/                pure Kotlin: models, repository interfaces, use cases
  data/                  repository implementations, Room DAOs/entities, DataStore stores
  di/                    AppContainer (manual DI) or Hilt modules
```

Dependency direction is fixed: **`ui -> domain <- data`**. The UI never imports a class from `data`; `domain` never imports `android.*` and holds no `Context`, `Uri` or `Bitmap`; `data` implements the interfaces `domain` declares; `di` is the only package that knows all three, and `MainActivity` is the only class that touches the Android framework on the app's behalf. The scaffold's `SettingsStore` contract still lives in `data/` because the slot has one feature - a slot with a second feature moves its contracts to `domain/` instead of copying the shortcut.

## 2. Unidirectional data flow

- **One immutable `@Immutable data class <Feature>UiState` per screen**, every field with a default so `UiState()` is the initial state and previews need no ViewModel factory. Derived values are properties (`val canSubmit: Boolean get() = name.isNotBlank()`), never stored duplicates.
- **Events are a sealed interface**: `sealed interface <Feature>Event { data object SaveClicked : Event; data class NameChanged(val name: String) : Event }`. The screen's signature is exactly `state: UiState` in, `onEvent: (Event) -> Unit` out - the scaffold's `HomeScreen` / `HomeEvent`.
- **The ViewModel owns the state**: private `MutableStateFlow`, public `asStateFlow()`, mutated only through `update { it.copy(...) }`. State derived from repository streams is `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Initial)` - it survives rotation without keeping work alive off-screen (`SettingsViewModel` is the scaffold example).
- **Compose collects lifecycle-aware**: `collectAsStateWithLifecycle()` from `lifecycle-runtime-compose`, never `collectAsState()`.
- **One-shot effects are the last resort.** A ViewModel event should reduce to state - the message field the UI shows and then clears. When an effect genuinely cannot be state (a share sheet, a permission request, a snackbar whose text is a resource), expose `Channel(Channel.BUFFERED).receiveAsFlow()` and consume it in `LaunchedEffect`. **Navigation is not an effect**: it is a UI callback the host passes down (`onNavigateToAbout`), because navigation is UI logic.

## 3. Coroutines and Flow

- `viewModelScope` for UI work; the ViewModel starts coroutines instead of exposing `suspend` functions where a stream is the better API.
- **Dispatchers are injected**, never hardcoded in domain or UI: `class X(private val io: CoroutineDispatcher = Dispatchers.IO)`. Suspend functions are main-safe; the class doing blocking work moves it with `withContext(io)`.
- Every scope has an owner (`viewModelScope`, `lifecycleScope`, an injected application scope). `SupervisorJob` only where a failed child must not cancel its siblings. **No `GlobalScope`, no `runBlocking` in app code.**
- Never catch `CancellationException`; rethrow it when a broad catch is unavoidable.
- `flowOn(dispatcher)` moves upstream work; `stateIn` makes a cold stream hot; `shareIn` shares one upstream among collectors; `callbackFlow { ...; awaitClose { unregister() } }` wraps a platform callback and releases the registration in `awaitClose`.
- Do not launch work in a ViewModel's `init` block; seed the pipeline from the UI or lazily through `stateIn`.

## 4. Navigation

- Navigation 3 (`navigation3 = 1.1.7` in the scaffold catalog) with `rememberNavBackStack` and `NavDisplay`. **The host owns the back stack** - a hand-rolled `mutableStateListOf` + `listSaver` disables transitions, predictive back, scene strategies and deep links at once.
- Destinations are `@Serializable` objects or classes implementing `NavKey`; arguments are typed fields on the key. **No string routes.**
- One `entry<T>` per destination in `entryProvider {}`; back is `onBack = { backStack.pop() }`, and predictive back is the platform's (`android:enableOnBackInvokedCallback="true"`).
- Read the window size class or a scene strategy (e.g. `ListDetailSceneStrategy`) instead of assuming one column.
- ViewModels are scoped to their destination, not to the activity.

## 5. State and durability

- `rememberSaveable` for UI element state that must survive recreation and process death (text input, selection, filter); `remember` only for values that can be rebuilt. The Bundle is small - save IDs, not object graphs.
- `SavedStateHandle` for ViewModel state that must survive process death. Screen data is re-derived from the data layer, never cached in the handle.
- **Room** for durable records: entities and DAOs in `data/`, schema exported and committed, a written migration for every version bump, an in-memory instrumented test.
- **DataStore** for preferences and settings (the scaffold's `DataStoreSettingsStore`), read through a repository interface, never by a composable.
- Files for large blobs, written off the main thread.
- The repository is the single source of truth: writes go to it, reads stream from it.

## 6. Dependency injection

Default: **manual constructor injection** - one `di/AppContainer` and a `ViewModelProvider.Factory` per ViewModel (the scaffold's `SettingsViewModel.factory(context)`). Justification: Google recommends Hilt for complex apps and manual DI for simple ones; a single-module slot of a few screens does not earn Hilt's KSP step, plugin and generated graph.

Escalate to Hilt when the slot has WorkManager, ViewModels scoped to the navigation back stack, or outgrows a handful of features. Never a service locator, never a ViewModel constructing its own dependencies, never two DI mechanisms in one slot.

## 7. Testing

- **ViewModel**: JUnit4 + `kotlinx-coroutines-test`, `runTest`, a **fake repository** implementing the domain interface (no mocking framework - Google recommends fakes over mocks), `Dispatchers.setMain(StandardTestDispatcher())` in `@Before`. Assert on `uiState.value`; for `stateIn` state keep a collector in `backgroundScope`.
- **Compose UI**: `createComposeRule()` for a screen, `createAndroidComposeRule<MainActivity>()` when resources or the activity are needed (the scaffold's `HomeScreenTest`), under `androidTest`. Match semantics first; `testTag` only when a matcher is unwieldy.
- **Room**: in-memory database, instrumented.
- **One behavioural test per promise-critical path**: every `core` claim in `differentiators.json` names a test that fails if the promise regresses.
- Run with `node scripts/run-slot-tests.mjs --slot <slug> --rerun`; `STALE` is not a pass.

## 8. Bans

Each line is a defect the Dark Factory has shipped or nearly shipped.

- **Business logic in a composable** - branching on domain rules, deciding data, computing totals.
- **Mutable state shared across screens** - a ViewModel or singleton holding another screen's state, a global holder, a second copy of the truth.
- **`remember` where `rememberSaveable` is needed** - user input, selection or a filter that vanishes on rotation.
- **A ViewModel constructing its own dependencies** - `HomeViewModel(SomeStore(context))` inside the class.
- **`Dispatchers.IO` sprinkled through UI or domain code** - dispatchers belong at the boundary doing the work, injected.
- **A repository returning Android types** - `Uri`, `Cursor`, `Bitmap`, `Context`, or raw Room entities crossing into `domain` or `ui`.
- **A ViewModel holding `Context`, `Activity` or `Resources`**, or extending `AndroidViewModel`.
- **A hand-rolled back stack, or string routes.**
- **`GlobalScope`, `runBlocking`, a swallowed `CancellationException`, `collectAsState()`.**
- **A one-off "creative" architecture** - unread layers, an event bus, a bespoke base class, a second DI mechanism. Deviation is an OpenSpec design note, not a preference.

## Evidence

Opened 2026-12-12 while writing this:

- developer.android.com/topic/architecture - guide, UI layer, UI events, data layer, domain layer, recommendations, state holders, UI state production
- developer.android.com/kotlin/flow, /kotlin/flow/test, /kotlin/coroutines/coroutines-best-practices
- developer.android.com/develop/ui/compose/state-saving, /testing, /libraries
- github.com/android/nowinandroid - docs/ArchitectureLearningJourney.md
- Vendored skills under `.cursor/skills/vendor/android/`: `navigation/navigation-3`, `testing/testing-setup`, `jetpack-compose/adaptive`, `jetpack-compose-performance`
- Dark Factory state: `scaffold/android-compose/app/src/main/java/com/gexetr/scaffold/ui/` (HomeScreen, HomeUiState, HomeViewModel, SettingsViewModel, PlayKilnApp), `scaffold/android-compose/gradle/libs.versions.toml`
