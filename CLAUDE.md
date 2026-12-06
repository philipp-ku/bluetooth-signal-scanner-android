# CLAUDE.md

Guidance for AI coding agents (and humans) working on this repository.
Read `README.md` for what the app does; this file covers how to work on it.

## Project in one paragraph
Android app (Kotlin, minSdk 23, targetSdk 35) that measures the signal strength of nearby Bluetooth
LE and Classic devices and shows it as history chart, radar and list. Unnamed devices are identified
via the official Bluetooth SIG "Assigned Numbers", bundled as TSV tables. UI in English and German.

## Commands
Requires JDK 17+ and the Android SDK (`ANDROID_HOME`, platform 35, build-tools 35).

| Purpose | Command |
|---|---|
| Build debug APK | `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk` |
| All tests | `./gradlew test` |
| Single module / class | `./gradlew :domain:test`, `./gradlew :app:testDebugUnitTest --tests '*ScanViewModelTest'` |
| Architecture tests | `./gradlew :konsist-test:test` |
| Lint | `./gradlew lintDebug` (must report 0 errors) |
| Full check (as CI) | `./gradlew assembleDebug test lintDebug` |
| Update SIG database | `./gradlew :data:updateSigDatabase` (network access to bitbucket.org) |

Run the full check before declaring a change done. CI (`.github/workflows/ci.yml`) runs the same.
The screenshot test writes `app/build/screenshots/{en,de}_*.png`: look at them after UI changes.

## Architecture (enforced by `konsist-test`)
Clean Architecture with three Gradle modules; dependencies only point inwards.

- `:domain` – pure Kotlin, **no Android imports**. Models (`model/`), rules (`policy/`, `tracking/`,
  `identification/`), use cases (`usecase/`) and ports (`port/`, interfaces only).
- `:data` – Android adapters implementing the ports (Bluetooth scanning, assets, SharedPreferences).
  Translates Android types into domain models; never leaks them.
- `:app` – `presentation/` (ViewModel, UI state, text formatting; no views, no Bluetooth APIs),
  `ui/` (activity, screen and custom views; only displays state), `di/AppContainer` (composition root,
  the only place that knows `:data`).

Allowed dependencies: data → domain; presentation → domain; ui → presentation, domain;
di → domain, data, presentation. Fix a violation by moving code, not by weakening the test.

## Conventions
- **Use cases**: one class per action, no `UseCase` suffix, exactly one public `operator fun invoke`.
- **Dependency injection**: manual, via constructor parameters, wired in `AppContainer`. No DI framework.
- **UI**: built in code (custom views drawing on a canvas), no XML layouts, no Compose.
  Colors in `ui/theme/Palette`, sizes via `dp()`/`sp()`.
- **Texts**: never hard-code user-visible text. English in `res/values/strings.xml`, German in
  `res/values-de/strings.xml`; both must contain the same translatable strings
  (`TranslationCompletenessTest`). Use `<plurals>` for counts and `translatable="false"` for
  language-independent strings (product names, units). Strings with leading spaces need quotes.
- **Documentation**: English KDoc on every public declaration (`@property`, `@param`, `@return`);
  comments explain *why*, not *what*.
- **Tests**: every behavior change comes with a test. Domain: plain JUnit with fakes (`Fixtures.kt`).
  App: Robolectric (`@Config(sdk = [35])`, `qualifiers = "de"` for German).
  Test classes end with `Test`; test names are descriptive backtick sentences.
- **Commits**: English, imperative subject line, body explains the why.

## Pitfalls
- Robolectric runs offline: its Android runtime comes from the `robolectricRuntime` Gradle
  configuration in `app/build.gradle.kts`. When changing the Robolectric version, update that
  artifact too, or tests try to download it at runtime.
- Bluetooth only works on a real device; tests use `FakeScanner` (`app/src/test/.../TestDoubles.kt`).
- RSSI values come with a monotonic timestamp (`SystemClock.elapsedRealtime`); keep `Clock` and
  measurement timestamps on the same time base.
- `BLUETOOTH_SCAN` is requested deliberately **without** `neverForLocation`, otherwise Android
  filters out beacons.
- `data/src/main/assets/sig/*.tsv` are generated files: change them only via `updateSigDatabase`.
