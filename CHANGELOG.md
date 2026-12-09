# Changelog

All notable changes to this app. Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
versions follow [Semantic Versioning](https://semver.org/) (`versionName` in `app/build.gradle.kts`).

## [Unreleased]

### Fixed
- Switching Bluetooth off while scanning now stops the scan, shows the "Bluetooth is off" problem and offers to
  switch it on again, instead of showing "Scanning …" forever.
- After a failed Bluetooth LE scan, tapping Start restarts the scan.

## [2.2] - 2026-12-08

### Added
- The project is licensed under the Apache License 2.0 (`LICENSE`, `NOTICE`). The bundled Bluetooth SIG
  data is explicitly excluded and stays under the copyright of Bluetooth SIG, Inc.
- In-app "Open-source licenses" screen (link at the bottom of the main screen) with the bundled
  libraries, the app's license, the Apache License 2.0 text and the Bluetooth SIG copyright.

### Changed
- The library list in "Open-source licenses" is now generated automatically from the bundled
  dependencies (name, version, license). The build fails if a dependency has a license that is not
  on the allowlist (Apache-2.0, MIT, BSD-2-Clause, BSD-3-Clause).
- Development tooling: automated Claude pull request review with recommendation labels, version catalog, ktlint, detekt, Dependabot, agent skills, Claude GitHub
  workflow, issue and pull request templates, architecture decision records. No change for users.
- Dependency updates: Android Gradle plugin 9.5.3 (built-in Kotlin), Kotlin 2.5.0, Robolectric 4.18.1,
  Konsist 0.18.1, ktlint-gradle 14.2.0, detekt 1.23.8.

## [2.1] - 2026-12-06

### Added
- English user interface; the app follows the device language automatically (English or German).
- Per-app language setting on Android 13+.

### Changed
- Correct plural for the number of measurements ("1 measurement" / "1 Messung").
- Decimal separator follows the language (`1.6 m` / `1,6 m`).

## [2.0] - 2026-12-06

### Added
- Name resolution via the official Bluetooth SIG database: device category, manufacturer
  and services for devices without a name.

### Changed
- Restructured according to Clean Architecture (modules `domain`, `data`, `app`).

## [1.0] - 2026-12-04

### Added
- Bluetooth LE and Classic scanning with signal strength (RSSI) per device.
- History chart, radar with estimated distance, and sorted device list.
- Manufacturer detection for unnamed devices; filters for named devices and minimum signal strength.
