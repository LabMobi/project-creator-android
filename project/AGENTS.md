# ProjectCodeName Android Architecture Guide

This document describes the architecture, conventions, and verification workflow for `ProjectCodeName` (`mobi.lab.sample`).

## Module Structure

The project uses a 4-module Clean Architecture layout:

- `:app` — Presentation layer and Android entry point. Single `MainActivity`, Jetpack Compose UI (`*Screen.kt`), Jetpack Navigation 3 destinations (`*Route.kt`, `navigation/`), ViewModels, DI wiring, and build-variant modules (`src/debug`, `src/release`).
- `:app-domain` — Business logic: Use Cases, domain entities, `DomainException`/`ErrorCode`, and `Gateway`/`Storage` interfaces. Pure domain boundaries with no UI or Retrofit/storage implementation details.
- `:app-infrastructure` — Implementations of domain `Gateway` and `Storage` interfaces (Retrofit, OkHttp, Moshi + Kotshi, SharedPreferences, Glide `ImageLoader`, error mappers). Annotate DTO classes with `@Keep` for R8 full mode.
- `:app-common` — Small utilities and extensions shared across modules.

Keep dependencies flowing inward (`:app` → `:app-domain`, `:app-infrastructure` → `:app-domain`). Avoid depending on `:app-infrastructure` implementation classes directly from UI/ViewModels.

## Single-Activity & Jetpack Navigation 3

The app uses a **single Activity** (`mobi.lab.sample.MainActivity`) and **Jetpack Navigation 3** (`androidx.navigation3`) with no screen Fragments:

- **`MainActivity`** (`AppCompatActivity`):
  - Installs AndroidX SplashScreen (`installSplashScreen()`) and keeps it on screen via `setKeepOnScreenCondition` until `SplashViewModel` resolves the initial session check (`AppRoute.Main` vs `AppRoute.Login`).
  - Distinguishes a fresh session check (`event.getContentIfNotHandled()`) from a configuration-change replay (`event.peekContent()`) so process-death restoration reconciles any restored stack against fresh session validation while configuration changes preserve the active stack.
  - Calls `enableEdgeToEdge()` once at Activity startup; Compose `Scaffold` / `LabTopAppBar` handle system insets.
  - Extends `AppCompatActivity` directly (no `BaseActivity` inheritance) so `supportFragmentManager` remains available for `DialogFragment` utilities.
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
  - `*Route.kt` registers the `EntryProviderScope<NavKey>` extension (`loginEntry`, `mainEntry`), acquires the Hilt ViewModel via `hiltViewModel()`, observes one-off actions via `ObserveSingleEvent`, and handles platform/navigation side effects.
  - `*Screen.kt` stays a pure, previewable `@Composable` taking state and callbacks.
- **Passing Route Arguments to ViewModels**:
  - When a destination needs typed route arguments in its ViewModel, annotate the ViewModel with `@HiltViewModel(assistedFactory = MyViewModel.Factory::class)` and `@AssistedInject`, then instantiate it inside the route composable using:
    ```kotlin
    val viewModel = hiltViewModel<MyViewModel, MyViewModel.Factory>(
        creationCallback = { factory -> factory.create(route.arg) }
    )
    ```
- **Build-Variant Destinations (`common/debug/DebugNavigation.kt`, `di/BuildVariantModule.kt`)**:
  - Debug-only routes are registered via `DebugNavigation` bound in `src/debug/.../BuildVariantModule.kt` (`DevDebugNavigation`) and stubbed out in `src/release/.../BuildVariantModule.kt` (`ReleaseDebugNavigation`).
  - Scrolls (`mobi.lab.scrolls:scrolls`) logs are opened from `DebugScreen` via `LogViewBuilder().defaultLogs()` (no separate launcher icon) and themed via debug-only `AppTheme.Scrolls` (`src/debug/res/values/styles.xml`) for dialog button contrast and edge-to-edge system-bar legibility.

## MVVM, Coroutines, Events & Dialogs

- **ViewModels & Coroutines**:
  - ViewModels expose `LiveData` state (using `SavedStateHandle` where state should survive process death) and `LiveData<SingleEvent<Action>>` (from `mobi.lab.mvvm`).
  - Launch ViewModel coroutines via `ViewModel.launchSafe(...)` (`common/coroutines/ViewModelCoroutines.kt`). It runs on `viewModelScope`, always rethrows `CancellationException`, lets fatal JVM `Error`s propagate, automatically triggers `LogoutMonitor.logout()` on `DomainException(ErrorCode.LOCAL_UNAUTHORIZED)` (pass `checkUnauthorized = false` for unauthenticated checks like `SplashViewModel`), and routes uncaught errors to `CoroutineErrorHandler`.
  - Track in-flight `Job`s (`loginJob?.cancel()`) when repeated user actions should replace an active request; `viewModelScope` handles cleanup on `onCleared()`.
- **Main-Safe Use Cases & Dispatchers**:
  - Domain Use Cases and Gateways expose `suspend` functions that are main-safe. Inject `DispatcherProvider` (`app-common/.../coroutines/DispatcherProvider.kt`, provided by `di/CoroutinesModule.kt`) and switch to `dispatchers.io` via `withContext(dispatchers.io)` for blocking I/O (such as `SharedPreferences` reads/writes). Retrofit `suspend` functions are already main-safe.
  - Never hardcode `Dispatchers.*` in Use Cases/ViewModels and never use `GlobalScope`; inject `@ApplicationScope CoroutineScope` from `CoroutinesModule` for application-scoped background work.
- **Cancellation & Error-Handling Rules**:
  - Never use stdlib `runCatching` or `catch (e: Throwable)` inside suspending code without rethrowing `CancellationException`. Use `suspendRunCatching` (`app-common/.../coroutines/CoroutinesExt.kt`), which always rethrows `CancellationException` and only wraps `Exception`.
  - Retrofit `suspend` endpoints automatically transform HTTP and network failures into `DomainException` via `ErrorCallAdapterFactory` + `MyErrorTransformer`, while leaving `CancellationException` and explicit `Response<T>` endpoints untouched.
  - Unhandled coroutine exceptions are routed to `CoroutineErrorHandler` (configured in `App.onCreate()`: logs via Timber, reports non-fatal to Crashlytics, and fails fast in debug builds/tests). `App.initLogPostHandler()` wraps `Thread.setDefaultUncaughtExceptionHandler` so fatal crashes on any coroutine thread pool also trigger Scrolls log posting in debug builds.
- **Observing `SingleEvent` in Compose**: Use `ObserveSingleEvent(viewModel.action) { ... }` (`common/ui/ObserveSingleEvent.kt`) rather than `observeAsState()` so rapid one-off events are consumed reliably and scoped to `LocalLifecycleOwner`.
- **Dialogs & EventBus**: The template currently retains `DialogFragment` (`ConfirmationDialogFragment`, `ProgressDialogFragment`), `DialogUtil` (`FragmentActivity` overloads via `LocalActivity.current as? FragmentActivity`), and `EventBus` (`common/eventbus/Bus.kt`) for compatibility with existing team patterns.
- **UI & Theming**: Wrap UI in `AppTheme` (`common/ui/AppTheme.kt`), which configures `LabTheme` (`mobi.lab.components.compose`) and Material 3 color schemes.

## Verification & Code Quality

Always run static analysis and tests after making changes:

- **Code style & static analysis (ktlint + detekt):**
  ```bash
  ./gradlew checkCode
  ```
  Note detekt rules in `config/detekt/detekt-config.yaml` (e.g., `BracesOnWhenStatements` requires consistent braces across all branches of a `when`, `BracesOnIfStatements` requires braces on multi-line `if`, `MaxLineLength = 150`).
- **Unit tests (use `runTest`, `MainDispatcherRule`, and `TestDispatcherProvider` for coroutines):**
  ```bash
  ./gradlew :app-common:testDebugUnitTest :app-domain:testDebugUnitTest :app-infrastructure:testDebugUnitTest :app:testDebugUnitTest
  ```
- **Debug & release verification:**
  ```bash
  ./gradlew :app:buildAllDebug
  ./gradlew :app:buildAllRelease
  ```
