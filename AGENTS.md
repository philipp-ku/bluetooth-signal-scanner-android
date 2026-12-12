# AGENTS.md

Guidance for AI coding agents (and humans) working on this repository, in the tool-independent
[AGENTS.md](https://agents.md) format. Read `README.md` for what the app does; this file covers how to
work on it. Architecture overview (runtime flows, threading, known technical debt):
`docs/architecture/README.md`; background for design decisions: `docs/adr/`. Update both when a change affects them.

## Project in one paragraph
Android app (Kotlin, minSdk 23, targetSdk 35) that measures the signal strength of nearby Bluetooth
LE and Classic devices and shows it as history chart, radar and list. Unnamed devices are identified
via the official Bluetooth SIG "Assigned Numbers", bundled as TSV tables. UI in English and German.

## Commands
Requires JDK 17+ and the Android SDK (`ANDROID_HOME`, platform 35, build-tools 35).
On a fresh Linux machine or cloud container, `scripts/setup-android-sdk.sh` installs the SDK.

| Purpose | Command |
|---|---|
| Build debug APK | `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk` |
| All tests | `./gradlew test` |
| Single module / class | `./gradlew :domain:test`, `./gradlew :app:testDebugUnitTest --tests '*ScanViewModelTest'` |
| Architecture tests | `./gradlew :konsist-test:test` |
| Android lint | `./gradlew lintDebug` (must report 0 errors) |
| Code style | `./gradlew ktlintCheck`; fix automatically with `./gradlew ktlintFormat` |
| Static analysis | `./gradlew detekt` (config: `config/detekt/detekt.yml`) |
| License check | `./gradlew :app:licenseeAndroidRelease` (also runs inside `assembleDebug`, `assembleRelease` and `check`) |
| Full check (as CI) | `./gradlew assembleDebug test lintDebug ktlintCheck detekt` |
| Update SIG database | `./gradlew :data:updateSigDatabase` (network access to bitbucket.org) |

Run `./gradlew ktlintFormat` and then the full check before declaring a change done.
CI (`.github/workflows/ci.yml`) runs the same.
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
- **Dependencies**: versions only in `gradle/libs.versions.toml`; never inline in build files.
- **Licenses**: new runtime dependencies must pass the Licensee check (allowlist in `app/build.gradle.kts`,
  ADR 0010). Never extend the allowlist to make a build pass without a justification in the PR.
  The in-app library list is generated; do not maintain it by hand.
- **Static analysis**: fix detekt findings in code. A suppression needs a reason in a comment;
  rule changes go into `config/detekt/detekt.yml` with a justification.
- **Branches**: descriptive English names `<type>/<short-kebab-case-topic>`, e.g. `feat/radar-zoom`,
  `fix/scan-restart-after-permission`, `docs/architecture-overview`, `release/2.3`. Types: `feat`, `fix`,
  `docs`, `refactor`, `test`, `build`, `ci`, `chore`, `release`. No random or session-generated names.
  One branch per topic.
- **Commits**: English, imperative subject line, body explains the why. Add user-visible changes to
  `CHANGELOG.md` (section "Unreleased").
- **Decisions**: record architecturally significant decisions as a new ADR in `docs/adr/`.

## Automated pull request review
Non-draft pull requests are reviewed by Claude (`.github/workflows/claude-review.yml`, instructions in
`.github/prompts/pr-review.md`, ADR 0011) against this file. The result is a summary comment plus the label
`review: approve`, `review: minor-changes` or `review: changes-needed`: a recommendation only, a human
approves and merges. Keep the review prompt in sync when conventions here change.

## Pitfalls
- Robolectric runs offline: its Android runtime comes from the `robolectricRuntime` Gradle
  configuration in `app/build.gradle.kts` (version `robolectric-android-all` in the version catalog).
  When updating Robolectric or `compileSdk`, update that artifact too, or tests try to download it at runtime.
- Finding the right `robolectric-android-all` version: if app tests fail with
  "Path is not a file: …android-all-instrumented-<version>.jar", that file name is the version Robolectric
  expects for the SDK. Put exactly that into the version catalog. Dependabot ignores this artifact
  (`.github/dependabot.yml`), so it is only changed by hand together with Robolectric.
- AGP 9 has Kotlin built in: do not add the `org.jetbrains.kotlin.android` plugin (`kotlin-android`) again.
  Configure the JVM target with `kotlin { compilerOptions { … } }`.
- Unit tests run only for the debug build type (`testDebugUnitTest`).
- Bluetooth only works on a real device; tests use `FakeScanner` (`app/src/test/.../TestDoubles.kt`).
- RSSI values come with a monotonic timestamp (`SystemClock.elapsedRealtime`); keep `Clock` and
  measurement timestamps on the same time base.
- `BLUETOOTH_SCAN` is requested deliberately **without** `neverForLocation`, otherwise Android
  filters out beacons.
- `data/src/main/assets/sig/*.tsv` are generated files: change them only via `updateSigDatabase`.
