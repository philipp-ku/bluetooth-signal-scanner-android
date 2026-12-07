# 0010. Dependency license check with Licensee

- Status: Accepted
- Date: 2026-12-07

## Context
The app is licensed under Apache 2.0, so every library in the APK needs a compatible license. Dependency
updates (also by Dependabot) could silently introduce an incompatible one. The in-app license list was
maintained by hand and went stale with every update.

## Decision
The Gradle plugin Licensee (`app.cash.licensee`) is applied in `:app`. It checks the runtime classpath
(`:data` and `:domain` have no third-party runtime dependencies) against an allowlist in
`app/build.gradle.kts`: Apache-2.0, MIT, BSD-2-Clause, BSD-3-Clause. GPL, LGPL, AGPL, EPL, MPL, CDDL and
unknown licenses are not allowed. Test and build-tool dependencies are not checked, as they are not shipped.
`bundleAndroidAsset` is enabled: the check runs inside `assembleDebug`/`assembleRelease` (and `check`), so CI
fails on a violation, and `LicensesDialog` reads the generated `artifacts.json` asset.

## Consequences
A rejected dependency fails the build with the artifact and its license named. Resolve it by choosing
another library; only after a legal check, add a narrowly scoped `allowDependency(group, artifact, version)`
(or `allowUrl` for POMs that only declare a URL) with a justifying comment, and explain it in the PR.
Never extend the allowlist just to make a build pass.
