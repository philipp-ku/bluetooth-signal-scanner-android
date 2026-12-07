# 0008. Robolectric runtime resolved by Gradle

- Status: Accepted
- Date: 2026-12-06

## Context
Robolectric downloads its Android runtime (`android-all-instrumented`) from Maven Central when the
first test runs. In sandboxed cloud environments this download was rate-limited (HTTP 429) or blocked,
so tests failed for reasons unrelated to the code.

## Decision
The runtime is declared as a dependency of the `robolectricRuntime` configuration in
`app/build.gradle.kts`, resolved (and cached) by Gradle; tests run with `robolectric.offline=true`
and point `robolectric.dependency.dir` at the resolved file.

## Consequences
Tests are reproducible and work wherever Gradle can resolve dependencies. When Robolectric or
`compileSdk` is updated, the `robolectric-android-all` version in the version catalog must be updated too.
Robolectric hard-codes which runtime belongs to which SDK, so a newer runtime proposed by Dependabot
breaks every app test. Dependabot therefore ignores `android-all-instrumented`
(`.github/dependabot.yml`); the version is updated by hand together with Robolectric.
