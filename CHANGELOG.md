# Changelog for Mobi Lab Android Template

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/). This project does not use semantic versioning.

## 07.12.2026

### Added

- Added Gradle dependency caching (`~/.gradle/caches` and `~/.gradle/wrapper`) across all workflows in `project/codemagic.yaml`, `projectlib/codemagic.yaml`, and root `codemagic.yaml`.
- Added dedicated multi-module unit test steps (`./gradlew testDebugUnitTest`) with Codemagic JUnit XML `test_report` publishing and cross-module report artifacts (`**/build/reports/**`, `**/build/test-results/**/*.xml`) across all workflows (including `merge-requests`).
- Added `when: changeset` exclusions for Markdown-only (`**/*.md`) changes on automatic workflows in `project/codemagic.yaml` and `projectlib/codemagic.yaml`.
- Documented CI build steps and the reminder to enable commented-out emulator / instrumentation test steps in `project/AGENTS.md`.

### Changed

- Enabled Gradle JVM heap (`org.gradle.jvmargs=-Xmx4096m ...`) and parallel multi-module builds (`org.gradle.parallel=true`) in `project/gradle.properties` and `projectlib/gradle.properties`.
- Removed redundant `./gradlew clean` after `checkCode` in `project/codemagic.yaml` and passed `-x test` on the subsequent `buildAllDebug` / `buildAllRelease` / `buildAll` steps so `detekt`, `ktlint`, and unit tests are not executed twice while keeping Release + R8 verification on all workflows.
- Modernized emulator/instrumentation test anchors (`$ANDROID_SDK_ROOT/emulator/emulator`, `adb emu kill`, `set +e` for logcat capture, `connectedDebugAndroidTest`) and kept them commented out in workflows until `androidTest` suites are added.
- Updated Codemagic workflows to use `$CM_BUILD_DIR` / `$CM_BRANCH`, `main` branch release guard, `instance_type: linux_x2` (added to `projectlib/codemagic.yaml`), `max_build_duration: 60`, `push`-only triggers on `develop` workflows, and `cancel_previous_builds: true`.

### Fixed

- Fixed `project/app/build.gradle` `isRelease` task detection to match both unqualified (`buildAllRelease`) and qualified (`:app:buildAllRelease`) Gradle invocations.
- Fixed `ci/run_lib_creator.sh` to enable `set -e` and write `local.properties` inside `p42lib/` rather than `$FCI_BUILD_DIR/`.
- Fixed `ci/run_tests.sh` to disable `set -e` around `connectedDebugAndroidTest` so `emulator.log` is captured on test failures, and fixed the `p42lib/sample/build/outputs/androidTest-results` artifact path typo in root `codemagic.yaml`.

## 06.12.2026

### Added

- Added build-variant `DebugMenu` overlay abstraction (`DebugMenu`, `DebugMenuContext`, `DebugAction`, `LocalDebugMenu`) with `DevDebugMenu` / `DebugMenuSheet` (`ModalBottomSheet`) in `src/debug` and `ReleaseDebugMenu` no-op in `src/release`, provided via `BuildVariantModule` and `CompositionLocalProvider` in `MainActivity`.
- Added `AppTopAppBar` wrapper around `LabTopAppBar` that enables long-clicking the toolbar title in debug builds to open the debug bottom sheet on top of the active screen with screen/build info, optional context-specific actions, and global debug actions (View logs, Force crash, and Invalidate session when authenticated).

### Changed

- Updated `LoginScreen` and `MainScreen` to use `AppTopAppBar` with screen debug context, removing the debug overflow menu from `MainScreen`'s toolbar.
- Moved debug menu strings (`title_debug` and section/info labels) exclusively into `app/src/debug/res/values/strings.xml`.
- Updated `NavigatorTest` and `MainViewModelTest` to reflect removal of `AppRoute.Debug` and `MainViewModel.Action.OpenDebug`.
- Updated `project/AGENTS.md` and root `README.md` to document the toolbar title long-click debug bottom sheet overlay.

### Removed

- Removed the dedicated `AppRoute.Debug` destination, `DebugNavigation`, `DevDebugNavigation`, `ReleaseDebugNavigation`, `DebugScreen`, and `MainViewModel.onDebugClicked()` / `Action.OpenDebug`.
- Removed the unused `menu_more_options` string resource and deprecated `androidx.compose.material:material-icons-core` dependency.

## 05.12.2026

### Added

- Added reusable Jetpack Compose `ConfirmationDialog` and `ProgressDialog` composables in `common/dialog/` styled with Material 3 `AlertDialogDefaults`, `LabTextButton`, and `AppTheme` / `LabTheme` with light and dark theme `@Preview`s.
- Added an on-screen Log out button (`LabOutlinedButton`) and state-driven two-button logout confirmation dialog flow to `MainScreen` / `MainRoute` / `MainViewModel` (`showLogoutConfirmation`, `onLogoutConfirmed()`, `onLogoutDismissed()`), with unit test coverage in `MainViewModelTest`.

### Changed

- Migrated `LoginRoute` and `LoginScreen` from imperative `DialogFragment` / `DialogUtil` management to declarative Compose `ProgressDialog` and `ConfirmationDialog` driven directly by `LoginViewModel.state`, adding `LoginViewModel.onErrorDismissed()` and unit test coverage in `LoginViewModelTest`.
- Switched `MainActivity` from `AppCompatActivity` to `ComponentActivity`.
- Updated `AppTheme.Base` in `styles.xml` to `Theme.Material3.DayNight.NoActionBar`, kept debug `AppTheme.Scrolls` explicitly parented to `Theme.Material3.Light.NoActionBar`, and set `surfaceContainer` / `surfaceContainerHigh` colors in `AppTheme.kt` for consistent light and dark theme rendering.
- Restricted the `MainScreen` toolbar overflow menu to debug builds only (containing the Debug menu entry until moved out of the toolbar in a follow-up change).
- Updated `project/AGENTS.md` and `README.md` to document Compose state-driven dialogs, `ComponentActivity`, and Navigation 3 `DialogSceneStrategy` guidance.

### Removed

- Removed legacy `DialogFragment` and `EventBus` implementations (`ConfirmationDialogFragment`, `ProgressDialogFragment`, `ProgressDialogScreen`, `DialogEvent`, `DialogUtil`, `Bus`, `Event`, `DataEvent`).
- Removed `org.greenrobot:eventbus` (including its ProGuard keep rules) and `androidx.fragment:fragment-ktx` dependencies.

### Fixed

- Fixed dark-mode dialog theming mismatch where XML `MaterialAlertDialogBuilder` dialogs rendered with light surfaces over dark Compose screens.
- Fixed `LoginRoute` error dialog re-opening on configuration changes after dismissal, and prevented `ProgressDialog` dismissal from desynchronizing with `LoginViewModel.State.Progress`.

## 04.12.2026

### Added

- Added explicit `androidx.lifecycle:lifecycle-runtime-compose` dependency for lifecycle-aware `StateFlow` collection via `collectAsStateWithLifecycle()`.

### Changed

- Migrated ViewModel UI state and one-off UI events from `LiveData` / `SingleEvent` to Kotlin `StateFlow` following Google's recommended Unidirectional Data Flow (UDF) pattern (state + explicit consume callbacks, matching `LogoutMonitor`).
- Migrated `SplashViewModel`, `MainActivity`, and `AppNavigation` to `StateFlow<UiState>` (`Loading` / `Ready(isAuthenticated, isFreshAuthCheck)` + `onFreshAuthCheckConsumed()`), driving `SplashScreen.setKeepOnScreenCondition` directly from `SplashViewModel.uiState`.
- Migrated `LoginViewModel` to `SavedStateHandle.getMutableStateFlow(...)` with `State.Success` + `onOpenApplicationHandled()`, and updated `LoginRoute` / `LoginScreen` to collect state via `collectAsStateWithLifecycle()`.
- Migrated `MainViewModel` and `MainRoute` to `StateFlow<UiState>` (`pendingAction` + `onActionHandled()`) collected via `collectAsStateWithLifecycle()`.
- Simplified ViewModel unit tests (`LoginViewModelTest`, `MainViewModelTest`, `SplashViewModelTest`) to assert `StateFlow` values directly using a real `SavedStateHandle()` without `InstantTaskExecutorRule` or `Observer` mocks, and added coverage for state restoration and event consumption.
- Updated `AGENTS.md`, `project/AGENTS.md`, `README.md`, and `project/README.md` to document `StateFlow`, `collectAsStateWithLifecycle()`, `SavedStateHandle.getMutableStateFlow`, and UI-events-as-state conventions.

### Removed

- Removed `LiveData` and `mobi.lab.mvvm` dependencies (`lifecycle-livedata-ktx`, `compose-runtime-livedata`, `mobi.lab.mvvm:mvvm`, and `androidx.arch.core:core-testing`).
- Removed `ObserveSingleEvent.kt`.

## 03.12.2026

### Added

- Added Kotlin Coroutines (`kotlinx-coroutines-core`, `kotlinx-coroutines-android`, `kotlinx-coroutines-test` `1.11.0`) across all modules.
- Added `DispatcherProvider` / `DefaultDispatcherProvider` and cancellation-safe `suspendRunCatching` in `:app-common`.
- Added `CoroutineErrorHandler`, `ViewModel.launchSafe`, and `CoroutinesModule` (providing `DispatcherProvider`, `CoroutineExceptionHandler`, and `@ApplicationScope CoroutineScope`) in `:app`.
- Added `ErrorCallAdapterFactory` in `:app-infrastructure` to transparently transform HTTP and network failures on Retrofit `suspend` endpoints into `DomainException` while preserving `CancellationException` and explicit `Response<T>` endpoints.
- Added coroutine unit test utilities (`MainDispatcherRule`, `TestDispatcherProvider`) and unit tests covering `suspendRunCatching`, `launchSafe`, `LoginUseCase`, `MyErrorTransformer`, and `ErrorCallAdapterFactory`.

### Changed

- Replaced RxJava with Kotlin Coroutines across `:app-domain` (`AuthGateway`, `HasValidSessionUseCase`, `LoginUseCase`, `LogoutUseCase`), `:app-infrastructure` (`AuthResource`, `AuthProvider`, `RetrofitFactory`), and `:app` (`LoginViewModel`, `MainViewModel`, `SplashViewModel`, `App`).
- Updated `App.initLogPostHandler()` to wrap `Thread.setDefaultUncaughtExceptionHandler` instead of only the main thread handler so fatal uncaught exceptions from background coroutine threads also trigger Scrolls crash log posting in debug builds.
- Updated `AGENTS.md`, `project/AGENTS.md`, `README.md`, and `project/README.md` to document Kotlin Coroutines architecture, error-handling rules, and testing patterns.

### Removed

- Removed RxJava3 (`rxjava`, `rxjava-android`, `retrofit-adapter-rxjava`), RxJava3 ProGuard keep rules, `RxErrorCallAdapterFactory`, `SchedulerProvider`, `AndroidSchedulerProvider`, `RxUtil`, `SchedulerModule`, and `TestSchedulerProvider`.

### Fixed

- Fixed `MyErrorTransformer.transformHttpException()` variable shadowing where a JSON parse error was returned instead of the original `HttpException`, and guarded `MyErrorTransformer.transform()` against transforming `CancellationException`.

## 02.12.2026

### Added

- Added Jetpack Navigation 3 (`navigation3-runtime`, `navigation3-ui`, `lifecycle-viewmodel-navigation3`) with Kotlin Serialization for type-safe `@Serializable NavKey` routes (`AppRoute`), `Navigator`, and `AppNavigation`.
- Added `androidx.hilt:hilt-lifecycle-viewmodel-compose` and `ObserveSingleEvent` for Hilt ViewModels and `SingleEvent` LiveData observation in Compose.
- Added `DebugNavigation` via `BuildVariantModule` to register the `DebugScreen` destination only in debug builds.
- Added `NavigatorTest` unit tests.
- Added `AGENTS.md` files for both the template repository and generated Android projects.
- Added debug-only `AppTheme.Scrolls` theme (`app/src/debug/res/values/styles.xml`) with legible dialog button styles and light system-bar icon styling for Scrolls viewer/post activities.

### Changed

- Made the `project/` Android template directly runnable and buildable (`./gradlew buildAllRelease`) out-of-the-box by committing template-only debug/release keystores (`project/app/signing/`), tracking `project/app/google-services.json`, and replacing ERB signing placeholders in `project/app/build.gradle` with `TEMPLATE_*_PASS` tokens.
- Hardened `lib/android.rb` to exclude template signing/Firebase/build artifacts during generation, fail fast on `keytool` errors, generate random passwords with `SecureRandom`, and verify generated projects receive fresh keystores without template placeholders.
- Simplified `ci/run_app_creator.sh` to remove the `sed` signing override so Codemagic validates the generator's real keystore creation.
- Migrated the project template to a single-activity architecture (`MainActivity` handling AndroidX SplashScreen, edge-to-edge, and hosting `AppNavigation`).
- Updated `LogoutMonitor` to emit reactive logout events that reset the Navigation 3 back stack to `AppRoute.Login`.
- Updated Hilt, Compose BOM, Activity Compose, and Navigation dependencies.
- Updated Scrolls to `2.1.1` (default `.zip` log compression, Android 15+ edge-to-edge `WindowInsets` & fallback `Toolbar`, `LogReaderActivity` scroll-to-top/bottom actions) and simplified `DevDebugNavigation` to use `LogViewBuilder().defaultLogs()`.

### Removed

- Removed obsolete `ProjectCodeName-debug.keystore`, `ci/debug.keystore`, `ci/signing.keystore`, and root `google-services.json` duplicates.
- Removed separate Activities (`SplashActivity`, `LoginActivity`, `demo.main.MainActivity`, `PrototypeActivity`, `DebugActivity`), `PrototypeViewModel`, and screen Fragments (`LoginFragment`, `MainFragment`).
- Removed `BaseActivity`, `BaseFragment`, `BaseFragmentActivity`, `ViewBindingHolder`, `ViewModelExtensions`, `EdgeToEdgeUtil`, `viewBinding`, and unused XML layouts/menus/view dependencies.
- Removed legacy Scrolls log post tag calls (removed in Scrolls `2.1.0`) and the separate `LogListActivity` debug launcher icon (Scrolls logs are opened from `DebugScreen`).

### Fixed

- Fixed `App.isLogPostProcess()` process-name detection to use `Application.getProcessName().endsWith(".LogPostProcess")` so `App.onCreate()` properly halts in the crash log-posting process.

## 09.04.2025

- Updated project and projectlib template build scripts
- Updated project and projectlib template dependencies
- Updated project and projectlib templates to target API 36
- Removed some minor lint warnings

## 19.02.2025

### Changed

- Updated min SDK to 28
- Updated project dependencies

## 03.06.2024

### Changed

- Removed deprecated material dialogs lib and migrated to use material dialogs from Google's material lib.
- Updated the project to Kotlin 2.0


## 18.04.2024

### Changed

- Updated ktlint and detekt to get along with Compose. Updated SchedulerProvider to get along with the version in example/ui-tests branch. This makes adding instrumentation tests easier.

## 05.02.2024

### Changed

- Updated dependencies.

## 10.12.2023

### Changed

- Updated dependencies.
- Migrated from Dagger to Hilt.
- Added new assisted injection extension functions to `package mobi.lab.sample.common.assistedViewModels()`.

## 22.11.2023

### Changed

- Updated dependencies.
- Change `LiveData.onEachEvent` usages to return Boolean values.
- Removed Codemagic workflows that directly build the template projects.

## 06.11.2023

### Added

Added CI builds.

## 29.10.2023

### Changed

Moved the repository to Mobi Lab's GitHub.

## 04.10.2023

### Changed

- Updated dependencies.

### Removed

- Removed unnecessary util and extension functions.

## 31.09.2023

### Changed

- Changed MVVM to a local maven artefact instead of a submodule.
- Updated dependencies.

## 22.05.2023

### Added

- Added additional rules for R8 full mode (AGP 8).
- Added KSP instead of kapt for all depedencies except for Dagger.

### Changed

- Updated Gradle and AGP to version 8+.

## 17.04.2023

### Added

- Various improvements.
- Improved DI comments.

### Changed

- Migrated to Gradle plugin DSL.

## 15.11.2022

### Added

- Added instrumentation test improvements.
- Improved ConditionIdlingResource to check Conditions in the proper order.

### Removed

- Removed IdlingResource reusage.

## 11.11.2022

### Added

- Added an additional check for UnknownHostException.

### Fixed

- Fixed an issue with the MyErrorTransformer and NetworkUtil where the lack of network connection was not correctly detected.

## 04.10.2022

### Changed

- Moved BaseMvvmActivity(Fragment) functionality to BaseActivity and BaseFragment.
- Renamed Text.P16 to Text.Body16 as Body is a common text style used in Material design, too.

### Removed

- Removed BaseViewModel.

## 26.09.2022

### Changed

- Moved MVVM lib into the project.
- Replaced ProgressButton with a ProgressDialog implementation.

### Removed

- Removed local .aar dependency support.

## 21.09.2022

### Added

- Added Espresso and Dagger support for instrumentation tests with examples.

## 20.09.2022

### Added

- Added support for the new splash screen.

### Changed

- Updated dependencies.
- Changed target API to 33.

## 13.07.2022

### Changed

- Updated Timber ScrollsTree debug tag creation.

## 06.07.2022

### Removed

- Removed unnecessary pre android 23 NetworkUtil implementations.

## 07.06.2022

### Changed

- Replaced RxSchedulers file with SchedulerProvider interface to provide RxJava Schedulers.

## 06.06.2022

### Added

- Integrated Gradle Version Catalogs feature into the template.
- Added a local Maven repo for local .aar dependencies.

## 26.05.2022

### Added

- Added checkCode as the next step after setup in CI.

## 19.05.2022

### Changed

- Updated project template module structure.

## 28.04.2022

### Added

- Added project template README improvements.

## 16.03.2022

### Changed

- Replaced finish MutableLiveData with finish() function.

### Removed

- Cleaned up BaseViewModel.
- Removed generic progress support.

## 21.02.2022

### Changed

- Made Mvvm LiveData observables depend on Fragment's View lifecycle instead of Fragment's lifecycle.

## 10.02.2022

### Changed

- Changed how .aar dependencies are included to hide gradle warnings.

## 20.01.2022

### Added

- Added checkCode gradle task that will run ktlint and detekt.

## 18.01.2022

### Removed

- Cleaned up debug menu usage and code organization.

### Fixed

- Fixed Scrolls log posting dialog not appearing issue.

## 17.01.2022

### Added

- Added dependencyUpdate task to library template.

### Changed

- Updated dependencies.
- Updated Gradle version and Gradle wrapper.

## 28.10.2021

### Added

- Enabled non transitive R class.

### Changed

- Updated dependencies. 

### Removed

- Disabled jetifier.

## 13.09.2021

### Added

- Added debug activity with options to see logs and create crash.

### Changed

- Moved debug content outside release build.

## 19.08.2021

### Changed

- Changed target API to 31.

## 19.08.2021

### Changed

- Updated dependencies.
- Updated build tooling.

## 21.07.2021

### Added

- Added tasks to build bundles for release.

### Changed

- Updated dependencies.

## 30.04.2021

### Changed

- Updated dependencies.
- Moved to java.time.* for time handling.

### Removed

- Removed generic Jcenter repository.

## 04.03.2021

### Changed

- Updated the minSDK to API 23 for both templates.

## 18.12.2020

### Changed

- Replaced Gson with Moshi + Kotshi.

## 11.11.2020

### Changed

- Updated ProgressButton library.

## 07.10.2020

### Changed

- Updated the section about the CI. We use Codemagic now.

## 21.04.2020

### Changed

- Updated README wording.
- Moved script dev section to the end of the README.

## 16.12.2019

### Changed

- Updated project and dependency versioning logic.

## 01.10.2019

### Added

- Added support for creating a new Android library project.

## 12.09.2019

### Added

- Added a Splash + Login + Main screen base implementation.

## 06.08.2019

### Added

- Added a more opinionated base project that leverages Clean Architecture ideas and MVVM on the UI side.

## 20.11.2018

### Added

- Added example tests for a Presenter and a UseCase.

## 19.11.2018

### Added

- Added in example usage of the MVP + UseCases architecture.

## 19.11.2018

### Added

- Added in the newer MVP library.

### Changed

- Update tools.

## 07.09.2018

### Changed

- Updated this README to make it clearer where the project is created.

## 07.09.2018

### Added

- Added examples for tests and instrumentation tests.
- Added the "lib_" prefix for the MVP library.

## 07.09.2018

### Changed

- Updated to a Kotlin version.
- Moved the Java one to "java" branch.

## 04.04.2018

### Added

- Created README file.

### Changed

- Moved the project creation script to Mobi Lab's GitLab.
