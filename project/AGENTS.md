# ProjectCodeName Android Architecture Guide

This document describes the architecture, conventions, and verification workflow for `ProjectCodeName` (`mobi.lab.sample`).

## General Guidelines

- Be direct and objective; avoid flattery or superlatives.
- Always base proposed or applied edits on the current state of files on disk—never assume prior content or re-introduce code that has since been removed.
- Refer to official Android documentation for platform and Jetpack guidance.
- Avoid magic numbers and strings by extracting recurring, meaningful, or spec-defined values (e.g., HTTP status codes) into descriptive constants or enums; keep self-explanatory one-off values inline.
- Reduce nesting and avoid the arrow anti-pattern by using early returns and `continue`.
- When fixing a bug in functionality that has tests (and writing a test is practical), write a failing test first, observe it fail, then implement the fix and verify it passes.
- Keep all user-facing text in string resource files (`strings.xml`) so it is localizable (add to the default English resource file first; translations can follow later).
- Declare all dependencies in `gradle/libs.versions.toml`.
- When addressing code review feedback where the high-level advice is sound but specific implementation details or component constraints conflict or look unfeasible, discuss the approach with the user before making code changes.
- **GitHub PR Summary**: Whenever an implementation task is finished, automatically provide a copy-pasteable GitHub PR summary inside a Markdown code block. When handling code review follow-ups, only provide an updated PR summary if the previous one is now inaccurate or outdated; otherwise omit it unless explicitly requested.

## Module Structure

The project uses a 4-module Clean Architecture layout:

- `:app` — Presentation layer and Android entry point. Single `MainActivity`, Jetpack Compose UI (`*Screen.kt`), Jetpack Navigation 3 destinations (`*Route.kt`, `navigation/`), ViewModels, DI wiring, and build-variant modules (`src/debug`, `src/release`).
- `:app-domain` — Business logic: Use Cases, domain entities, `DomainException`/`ErrorCode`, and `Gateway`/`Storage` interfaces. Pure domain boundaries with no UI or Retrofit/storage implementation details.
- `:app-infrastructure` — Implementations of domain `Gateway` and `Storage` interfaces (Retrofit, OkHttp, Moshi + Kotshi, SharedPreferences, Glide `ImageLoader`, error mappers). Annotate DTO classes with `@Keep` for R8 full mode.
- `:app-common` — Small utilities and extensions shared across modules.

Keep dependencies flowing inward (`:app` → `:app-domain`, `:app-infrastructure` → `:app-domain`). Avoid depending on `:app-infrastructure` implementation classes directly from UI/ViewModels.

## Single-Activity & Jetpack Navigation 3

The app uses a **single Activity** (`mobi.lab.sample.MainActivity`) and **Jetpack Navigation 3** (`androidx.navigation3`) with no screen Fragments:

- **`MainActivity`** (`ComponentActivity`):
  - Installs AndroidX SplashScreen (`installSplashScreen()`) and keeps it on screen via `setKeepOnScreenCondition` while `SplashViewModel.uiState` is `UiState.Loading`.
  - Collects `SplashViewModel.uiState` via `collectAsStateWithLifecycle()` and distinguishes a fresh session check (`isFreshAuthCheck == true`, acknowledged via `onFreshAuthCheckConsumed()`) from a configuration-change replay (`isFreshAuthCheck == false`), so process-death restoration reconciles any restored stack against fresh session validation while configuration changes preserve the active stack.
  - Calls `enableEdgeToEdge()` once at Activity startup; Compose `Scaffold` / `LabTopAppBar` handle system insets.
  - Extends `ComponentActivity` directly (no `BaseActivity` inheritance). Projects that need `AppCompatDelegate` per-app locale switching on API 28–32 can switch back to `AppCompatActivity`.
- **Type-Safe Routes (`navigation/AppRoute.kt`)**:
  - Define destinations as `@Serializable` types implementing `NavKey` inside `sealed interface AppRoute : NavKey`.
  - Routes are protected by default (`requiresAuth = true`); explicitly override `override val requiresAuth: Boolean get() = false` on unauthenticated destinations (e.g., `AppRoute.Login`).
  - `rememberNavBackStack(startDestination)` persists the back stack across configuration changes and process death via Kotlin Serialization.
- **Navigation Controller (`navigation/Navigator.kt`)**:
  - Wraps `MutableList<NavKey>` with `navigateTo(route)`, `goBack()`, `replaceAll(route)` (used for auth transitions such as Login → Main and Logout → Login), and `reconcileAuth(isAuthenticated)` (strips protected entries on invalid fresh session checks).
  - Keep navigation logic in `Navigator` so it remains straightforward to unit test on the JVM (`NavigatorTest`).
- **Navigation Host (`navigation/AppNavigation.kt`)**:
  - Uses `NavDisplay` with both `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()` so every back-stack entry gets its own scoped `ViewModelStoreOwner`.
  - Reconciles fresh auth state and any pending `LogoutMonitor` logout synchronously before `NavDisplay` composes, and collects `LogoutMonitor.logoutPending` (acknowledged via `consumePendingLogout()`) so logouts triggered while no collector is active (e.g., during Activity recreation) are never lost.
- **Route + Screen Split**:
  - `*Route.kt` registers the `EntryProviderScope<NavKey>` extension (`loginEntry`, `mainEntry`), acquires the Hilt ViewModel via `hiltViewModel()`, collects `StateFlow` state via `collectAsStateWithLifecycle()`, and handles platform/navigation side effects via `LaunchedEffect` + ViewModel consume callbacks.
  - `*Screen.kt` stays a pure, previewable `@Composable` taking state and callbacks.
- **Passing Route Arguments to ViewModels**:
  - When a destination needs typed route arguments in its ViewModel, annotate the ViewModel with `@HiltViewModel(assistedFactory = MyViewModel.Factory::class)` and `@AssistedInject`, then instantiate it inside the route composable using:
    ```kotlin
    val viewModel = hiltViewModel<MyViewModel, MyViewModel.Factory>(
        creationCallback = { factory -> factory.create(route.arg) }
    )
    ```
- **Build-Variant Debug Overlay (`common/debug/DebugMenu.kt`, `common/ui/AppTopAppBar.kt`, `di/BuildVariantModule.kt`)**:
  - Debug options are presented in a Material 3 `ModalBottomSheet` (`DebugMenuSheet`) on top of the active screen without navigating away, implemented via `DebugMenu` bound in `src/debug/.../BuildVariantModule.kt` (`DevDebugMenu`) and stubbed out in `src/release/.../BuildVariantModule.kt` (`ReleaseDebugMenu`), and provided at the root in `MainActivity` via `LocalDebugMenu`.
  - Screens using `AppTopAppBar` with a `debugContext: () -> DebugMenuContext` enable a long-click trigger on the toolbar title in debug builds (in release builds, `AppTopAppBar` delegates directly to `LabTopAppBar` with no click/long-click modifier or overlay state).
  - `DebugMenuContext` carries the active screen name, authentication state (controls whether session invalidation is shown), screen-specific key-value `info`, and optional screen-specific `actions` (`DebugAction`).
  - Scrolls (`mobi.lab.scrolls:scrolls`) logs are opened from `DebugMenuSheet` via `LogViewBuilder().defaultLogs()` (no separate launcher icon) and themed via debug-only `AppTheme.Scrolls` (`src/debug/res/values/styles.xml`) for dialog button contrast and edge-to-edge system-bar legibility.

## MVVM, Coroutines, Events & Dialogs

- **ViewModels, `StateFlow` & Coroutines**:
  - ViewModels expose immutable `StateFlow` state (`asStateFlow()`), using `SavedStateHandle.getMutableStateFlow(...)` where state should survive process death (e.g., `LoginViewModel`). Collect state in Compose with `collectAsStateWithLifecycle()` (`androidx.lifecycle:lifecycle-runtime-compose`).
  - **One-Off UI Events as State**: Follow Google's recommended UDF pattern by modeling ViewModel-originated one-off actions (navigation, opening external links, dialogs) as part of UI state and acknowledging them with a ViewModel callback (`onActionHandled()`, `onOpenApplicationHandled()`, `onFreshAuthCheckConsumed()`, matching `LogoutMonitor.consumePendingLogout()`). For screens that can emit multiple concurrent events, scale to an immutable `List<UiEvent>` queue (`events.firstOrNull()` + `onEventHandled(id)`).
  - Launch ViewModel coroutines via `ViewModel.launchSafe(...)` (`common/coroutines/ViewModelCoroutines.kt`). It runs on `viewModelScope`, always rethrows `CancellationException`, lets fatal JVM `Error`s propagate, automatically triggers `LogoutMonitor.logout()` on `DomainException(ErrorCode.LOCAL_UNAUTHORIZED)` (pass `checkUnauthorized = false` for unauthenticated checks like `SplashViewModel`), and routes uncaught errors to `CoroutineErrorHandler`.
  - Track in-flight `Job`s (`loginJob?.cancel()`) when repeated user actions should replace an active request; `viewModelScope` handles cleanup on `onCleared()`.
- **Main-Safe Use Cases & Dispatchers**:
  - Domain Use Cases and Gateways expose `suspend` functions that are main-safe. Inject `DispatcherProvider` (`app-common/.../coroutines/DispatcherProvider.kt`, provided by `di/CoroutinesModule.kt`) and switch to `dispatchers.io` via `withContext(dispatchers.io)` for blocking I/O (such as `SharedPreferences` reads/writes). Retrofit `suspend` functions are already main-safe.
  - Never hardcode `Dispatchers.*` in Use Cases/ViewModels and never use `GlobalScope`; inject `@ApplicationScope CoroutineScope` from `CoroutinesModule` for application-scoped background work.
- **Cancellation & Error-Handling Rules**:
  - Never use stdlib `runCatching` or `catch (e: Throwable)` inside suspending code without rethrowing `CancellationException`. Use `suspendRunCatching` (`app-common/.../coroutines/CoroutinesExt.kt`), which always rethrows `CancellationException` and only wraps `Exception`.
  - Retrofit `suspend` endpoints automatically transform HTTP and network failures into `DomainException` via `ErrorCallAdapterFactory` + `MyErrorTransformer`, while leaving `CancellationException` and explicit `Response<T>` endpoints untouched.
  - Unhandled coroutine exceptions are routed to `CoroutineErrorHandler` (configured in `App.onCreate()`: logs via Timber, reports non-fatal to Crashlytics, and fails fast in debug builds/tests). `App.initLogPostHandler()` wraps `Thread.setDefaultUncaughtExceptionHandler` so fatal crashes on any coroutine thread pool also trigger Scrolls log posting in debug builds.
- **Compose State-Driven Dialogs (`common/dialog/`)**:
  - Use reusable Jetpack Compose dialogs styled via `AppTheme` / `LabTheme` (automatically supporting light and dark themes with `@Preview`s) instead of `DialogFragment` or an event bus:
    - `ConfirmationDialog`: Compose `Dialog` styled with Material 3 `AlertDialogDefaults` and `LabTextButton` actions, supporting single-button alerts (e.g., login errors in `LoginScreen`) and two-button confirmations (e.g., logout confirmation in `MainScreen`).
    - `ProgressDialog`: Compose `Dialog` hosting `LabIndeterminateCircularIndicator` and message text, non-dismissible by default (`DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)`).
  - Drive dialog visibility and callbacks directly from ViewModel `StateFlow` state (e.g., `LoginViewModel.onErrorDismissed()`, `MainViewModel.showLogoutConfirmation` with `onLogoutConfirmed()` / `onLogoutDismissed()`) so dialogs stay in sync across configuration changes and process death.
  - For complex, multi-step, or deep-linkable dialogs that require their own `ViewModel` on the navigation back stack, register Navigation 3's `DialogSceneStrategy` in `AppNavigation`.

## Compose UI Conventions

- **Theming**: Wrap UI in `AppTheme` (`common/ui/AppTheme.kt`), which configures `LabTheme` (`mobi.lab.components.compose`) and Material 3 color schemes. Reference colors, typography, and shared UI components via `LabTheme` / `AppTheme` rather than hardcoding styles directly in screen Composables.
- **Scrollability**: Make new screens vertically scrollable unless the spec or design explicitly states otherwise (confirm if in doubt).
- **Responsive Sizing**: When translating Figma specs into Compose, treat dimensions on text-bearing components (tabs, buttons, badges, cards) as minimum sizes (`heightIn(min = ...)`, `widthIn(min = ...)`, `IntrinsicSize.Min`, or `weight`) rather than rigid fixed sizes so layouts adapt to longer translations and larger system font scales. Confirm with the user if unsure whether a dimension must be exact.
- **Custom Layouts**: Default to standard Compose layouts (`Column`, `Row`, `Box`) with standard modifiers. Consider a custom `Layout` only when you need exact measurement order, multi-element space negotiation, or space-budgeted anchoring.

## Verification, Code Quality & Tooling

Run static analysis and tests when finishing changes (skip during rapid debugging iterations or temporary debug logging, and run once the issue is solved):

- **Code style & static analysis (ktlint + detekt):**
  ```bash
  ./gradlew checkCode
  ```
  - Do **not** run `ktlintFormat` without confirming with the user first (it can create broad diffs); fix violations individually or ask before formatting.
  - If `checkCode` issues cannot be resolved within 2 iterations, stop retrying, finish remaining tasks, and report the unresolved linter errors to the user.
  - Note detekt rules in `config/detekt/detekt-config.yaml` (`BracesOnWhenStatements` requires consistent braces across all branches of a `when`, `BracesOnIfStatements` requires braces on multi-line `if`, `MaxLineLength = 150`).
  - **ktlint `standard:class-signature` hint**: If ktlint reports *"No whitespace expected between opening/last parenthesis"* or *"Single whitespace expected before parameter"* on a multi-line class constructor that fits within `MaxLineLength`, collapse the constructor parameters onto a single line.
- **Unit tests across all modules (use `runTest`, `MainDispatcherRule`, and `TestDispatcherProvider` for coroutines):**
  ```bash
  ./gradlew testDebugUnitTest
  ```
- **Debug & release verification (builds debug + release APKs with R8, plus AAB for `buildAllRelease`):**
  ```bash
  ./gradlew :app:buildAllDebug
  ./gradlew :app:buildAllRelease
  ```
- **CI (`codemagic.yaml`) & Instrumentation Tests**:
  - `codemagic.yaml` caches `~/.gradle/caches` and `~/.gradle/wrapper`, runs `./gradlew checkCode`, `./gradlew testDebugUnitTest` (publishing JUnit XML results across all modules), and `./gradlew buildAllDebug -x test` / `./gradlew buildAllRelease -x test` (including R8), and skips Markdown-only (`**/*.md`) changes on automatic workflows.
  - **When adding instrumentation tests (`src/androidTest`)**: Uncomment `*stepStartEmulator`, `*stepRunInstrumentedTests`, and `*stepStopEmulator` in the relevant workflows in `codemagic.yaml` so instrumented tests run automatically on Codemagic Linux emulators.
- **Windows Gradle hint**: If `.\gradlew checkCode` or `.\gradlew test` fails with `AndroidLocationsException` (when both `ANDROID_PREFS_ROOT` and `ANDROID_USER_HOME` are set), unset `ANDROID_PREFS_ROOT` for the session (`$env:ANDROID_PREFS_ROOT = $null; .\gradlew checkCode`).
- **Git commands without pager hangs**: Always pass `--no-pager` (e.g., `git --no-pager diff`, `git --no-pager log -n 5`) or set `GIT_PAGER=cat` in non-interactive sessions so Git never hangs waiting for pager input.
- **File encoding (UTF-8 without BOM)**: Always write files as UTF-8 without BOM. Prefer built-in file editing tools over raw PowerShell redirects (`>`, `Set-Content`, `Out-File`), since BOM bytes at the start of a `.kt` file can break Kotlin/Detekt annotation parsing on Windows.
