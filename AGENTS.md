# Mobi Lab Android Project Creator — Repository Guide

This repository contains the Ruby-based project bootstrapper and Android project templates used by Mobi Lab.

## Repository Layout

- `project/` — Main Android application template (4-module Clean Architecture, single-activity Jetpack Compose + Jetpack Navigation 3, `StateFlow` ViewModels, Hilt, Kotlin Coroutines, Firebase, Scrolls). See `project/AGENTS.md` for detailed app architecture guidelines.
- `projectlib/` — Android library project template (library module + sample app).
- `script.rb` & `lib/android.rb` — Capistrano/Ruby generator script that copies a template and substitutes placeholders.
- `ci/` — CI helper scripts (`run_app_creator.sh`, `run_lib_creator.sh`, `run_tests.sh`).
- `README.md` & `CHANGELOG.md` — Template usage documentation and change history.

## Template Substitution Rules (`lib/android.rb`)

When `bundle exec cap android:create` runs, `lib/android.rb` excludes template-only and local build files (`project/app/signing/`, `project/app/google-services.json`, `.gradle/`, `.kotlin/`, `build/`, `local.properties`, `.artifacts/`, and local `.idea/` files except `.idea/inspectionProfiles/`), and processes every file whose extension matches:
`xml | properties | java | kt | gradle | txt | md | yaml | pro`

For those files it:
1. Evaluates ERB templates (`<%= ... %>`) — e.g. `sanitized_name` in docs/CI templates.
2. Replaces the 4 template signing password placeholders (`TEMPLATE_RELEASE_STORE_PASS`, `TEMPLATE_RELEASE_KEY_PASS`, `TEMPLATE_DEBUG_STORE_PASS`, `TEMPLATE_DEBUG_KEY_PASS`) with freshly generated random passwords.
3. Replaces `ProjectCodeName` with the new project's sanitized name (in both file contents and file paths, including `keyAlias`).
4. Replaces `mobi.lab.sample` (and `mobi/lab/sample` in paths) with the new project's package name.
5. Generates brand-new `app/signing/signing.keystore` and `app/signing/debug.keystore` with `keytool` and verifies no template signing artifacts leaked.

**Guidelines when editing files under `project/` or `projectlib/`:**
- Always use `ProjectCodeName` and `mobi.lab.sample` as the placeholder project name and base package so generator substitution continues to work.
- Avoid stray `<%` sequences in `.md`, `.kt`, `.gradle`, or `.xml` files unless they are intentional ERB tags.
- Preserve the `TEMPLATE_*_PASS` and `ProjectCodeName` signing config placeholders in `project/app/build.gradle` (they match the committed template-only keystores in `project/app/signing/`).

## Making Template Changes

1. Open `project/` (or `projectlib/`) in Android Studio to develop and test template changes directly — no manual signing or `google-services.json` edits are needed.
2. Keep `project/AGENTS.md`, `project/README.md`, root `README.md`, and `CHANGELOG.md` updated whenever the template architecture, dependencies, or conventions change.
3. Verify template builds from `project/`:
   - `./gradlew checkCode` (ktlint + detekt across all modules; do not run `ktlintFormat` without asking first)
   - `./gradlew :app-common:testDebugUnitTest :app-domain:testDebugUnitTest :app-infrastructure:testDebugUnitTest :app:testDebugUnitTest`
   - `./gradlew :app:buildAllRelease` (builds debug + release APKs, AAB, unit tests, lint, and R8 minification)
4. Keep `compileSdk` and AGP compatibility in mind when bumping AndroidX dependencies in `project/gradle/libs.versions.toml` (`checkDebugAarMetadata` enforces `compileSdk` requirements strictly).

## Working Conventions & Tooling

- Be direct and objective; avoid flattery or superlatives. Base all edits on the current state of files on disk.
- **GitHub PR Summary**: Whenever an implementation task finishes, automatically provide a copy-pasteable GitHub PR summary inside a Markdown code block. When handling code review follow-ups, only provide an updated PR summary if the previous one is now inaccurate or outdated; otherwise omit it unless explicitly requested.
- **Git commands**: Always pass `--no-pager` (e.g., `git --no-pager diff`) or set `GIT_PAGER=cat` so non-interactive sessions never hang on a pager.
- **File encoding**: Always write files as UTF-8 without BOM (prefer built-in file tools over PowerShell `>` / `Set-Content` / `Out-File`).
- **Windows Gradle hint**: If `.\gradlew` fails with `AndroidLocationsException`, unset `ANDROID_PREFS_ROOT` for the session (`$env:ANDROID_PREFS_ROOT = $null`).
