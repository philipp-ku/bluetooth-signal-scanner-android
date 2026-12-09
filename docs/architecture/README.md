# Architecture documentation

Overview of how BT Signal Meter is built and why, loosely following [arc42](https://arc42.org/). It complements
the decisions in [`docs/adr/`](../adr/README.md), the working rules in [`AGENTS.md`](../../AGENTS.md) and the
KDoc in the code. Diagrams are [Mermaid](https://mermaid.js.org/) and render on GitHub.

Status: reviewed against the code on 2026-12-09 (version 2.2). Known deviations are listed in
[section 11](#11-risks-and-technical-debt). Update this document whenever a change affects one of its sections.

## 1. Goals and quality requirements

The app shows, live and offline, how strong the Bluetooth signals of nearby devices are: as a history chart, a radar
and a list. It also identifies unnamed devices.

| Priority | Quality goal | What it means here |
|---|---|---|
| 1 | **Correctness of measurements** | RSSI values and timestamps are shown as received; smoothing and distance estimation are documented, deterministic rules. |
| 2 | **Responsiveness** | Display refreshes every 500 ms without jank, also with many devices. |
| 3 | **Maintainability / testability** | Business rules are testable without Android; architecture rules are enforced automatically. |
| 4 | **Privacy** | No network access, no data leaves the device, nothing is stored except the filter settings. |
| 5 | **Battery** | Scanning runs only while the screen is visible (ADR [0013](../adr/0013-scan-only-while-visible.md)). |
| 6 | **Accessibility and i18n** | English and German; accessibility still has gaps (see [#32](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/32)). |

## 2. Constraints

- Android, minSdk 23 (6.0) to targetSdk 35 (15). Bluetooth works only on real devices; LE results depend on the
  Android version (location services up to Android 11, runtime permissions from Android 12).
- Kotlin only, no backend, no network. The Bluetooth SIG data is bundled ([ADR 0005](../adr/0005-bundled-bluetooth-sig-database.md)).
- Minimal dependencies: AndroidX ViewModel/LiveData/Activity only; UI built in code ([ADR 0004](../adr/0004-ui-built-in-code.md)).
- Runtime dependencies must have Apache-2.0-compatible licenses ([ADR 0010](../adr/0010-dependency-license-check-with-licensee.md)).

## 3. Context

```mermaid
flowchart LR
    user([User]) -- taps, reads --> app[BT Signal Meter]
    devices([Nearby Bluetooth devices<br/>LE advertisers, Classic devices]) -- advertisements / inquiry responses --> stack
    stack[Android Bluetooth stack<br/>BluetoothLeScanner, discovery broadcasts] -- ScanResult, ACTION_FOUND --> app
    app -- permissions, enable Bluetooth --> os[Android OS<br/>permissions, settings, location]
    sig[(Bluetooth SIG Assigned Numbers<br/>bundled TSV assets)] -- name lookup --> app
    app -- filter settings --> prefs[(SharedPreferences)]
```

The SIG tables are refreshed at build time by `./gradlew :data:updateSigDatabase` (bitbucket.org), never at runtime.

## 4. Solution strategy

- **Clean Architecture in Gradle modules** ([ADR 0002](../adr/0002-clean-architecture-with-gradle-modules.md)): a pure
  Kotlin `:domain` holds the rules, `:data` adapts Android, `:app` presents. The dependency rule is enforced by
  `:konsist-test` ([ADR 0009](../adr/0009-import-based-layer-check.md)).
- **Ports and adapters**: the domain talks to the outside world only through interfaces in `domain/port/`.
- **Manual DI** in one composition root, `di/AppContainer` ([ADR 0003](../adr/0003-manual-dependency-injection.md)).
- **Single-threaded, pull-based UI** ([ADR 0012](../adr/0012-pull-based-ui-refresh-on-main-thread.md)): measurements are
  recorded as they arrive; the screen pulls a fresh, fully formatted state every 500 ms.
- **Passive views**: the view model produces a formatted `ScanUiState`; custom canvas views only draw it.

## 5. Building blocks

### 5.1 Modules and allowed dependencies

```mermaid
%%{init: {"flowchart": {"curve": "linear"}}}%%
flowchart TB
    ui["<b>app: ui/</b><br/>MainActivity, ScanScreen, widgets"]
    di["<b>app: di/</b><br/>AppContainer (composition root)"]
    presentation["<b>app: presentation/</b><br/>ScanViewModel, ScanUiStateMapper,<br/>DeviceTextFormatter"]
    data["<b>:data</b> (Android adapters)<br/>scanner/, assignednumbers/,<br/>settings/, time/"]
    domain["<b>:domain</b> (pure Kotlin)<br/>model/, port/ (interfaces), usecase/,<br/>tracking/, policy/, identification/"]
    ui --> presentation
    di --> presentation
    di --> data
    presentation --> domain
    data --> domain
```

For readability the diagram omits the arrows `ui` → `domain` and `di` → `domain`; both are allowed as well.
`:data` only uses the ports and models of `:domain`.

`:konsist-test` checks these arrows on every build (`LayerDependencyTest`), plus conventions (`ConventionTest`).

### 5.2 Domain (`:domain`)

| Package | Responsibility | Key types |
|---|---|---|
| `model/` | Immutable value types | `Advertisement`, `DeviceSnapshot`, `DeviceOverview`, `DeviceFilter`, `DeviceIdentity`, `ScanStartResult`, `ScanProblem` |
| `port/` | Interfaces to the outside world | `SignalScanner` + `ScanListener`, `AssignedNumbers`, `FilterSettingsStore`, `Clock` |
| `tracking/` | In-memory state of all seen devices | `DeviceRegistry` (main thread only), `TrackedDevice` (internal, mutable) |
| `policy/` | Tunable rules | `TrackingPolicy` (windows, smoothing), `DistanceEstimator` (log-distance model), `CompanyNames` |
| `identification/` | Product recognition from payloads | `KnownProducts` |
| `usecase/` | One class per user/system action | `StartScanning`, `StopScanning`, `SetClassicDiscovery`, `RecordAdvertisement`, `IdentifyDevice`, `GetDeviceOverview`, `ClearDevices`, `LoadFilter`, `SaveFilter` |

### 5.3 Data (`:data`)

| Adapter | Implements | Notes |
|---|---|---|
| `AndroidSignalScanner` | `SignalScanner` | Combines `LowEnergyScanner` (continuous, `SCAN_MODE_LOW_LATENCY`, no filters, extended advertising where supported) and `ClassicDiscovery` (~12 s inquiry rounds, restarted while running); computes `ScanWarning`s. |
| `ScanResultMapper` | – | Translates `ScanResult`/discovery intents into `Advertisement`; parses appearance and 16-bit UUIDs (`AdvertisingData`). |
| `AssetAssignedNumbers` | `AssignedNumbers` | Loads `assets/sig/*.tsv` lazily; preloaded on a background thread at app start. |
| `SharedPreferencesFilterStore` | `FilterSettingsStore` | Persists only the device filter. |
| `ElapsedRealtimeClock` | `Clock` | `SystemClock.elapsedRealtime()`, the time base of all measurements. |

### 5.4 App (`:app`)

- `presentation/ScanViewModel`: receives user actions, calls use cases, keeps the unformatted `ScreenModel`
  (status, filter, selection, display mode) and publishes `ScanUiState` via LiveData; one-time events (enable
  Bluetooth) via `OneTimeEvent`.
- `presentation/ScanUiStateMapper` and `DeviceTextFormatter`: turn domain results into localized, display-ready text.
- `ui/MainActivity`: platform concerns (runtime permissions, enable-Bluetooth intent, keep screen on, lifecycle → view model).
- `ui/ScanScreen` and `ui/widget/*`: layout in code; `RssiChartView`, `RadarView`, `DeviceRowView` draw on a canvas.
- `ui/LicensesDialog`, `ui/LicenseNotices`: open-source notices generated by Licensee (data access in `ui/` is a known deviation, [#29](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/29)).
- `di/AppContainer`: creates the object graph once per process; owned by `BtSignalApplication`.

## 6. Runtime view

### 6.1 Start scanning

```mermaid
sequenceDiagram
    actor User
    participant A as MainActivity
    participant VM as ScanViewModel
    participant UC as StartScanning
    participant S as AndroidSignalScanner
    User->>A: launch / tap Start
    A->>A: request missing permissions (BluetoothPermissions)
    A->>VM: startScan()
    VM->>UC: invoke(onProblem)
    UC->>S: start(listener)
    S-->>UC: Started(warnings) | Failed(problem)
    UC-->>VM: ScanStartResult
    alt Failed(BluetoothDisabled)
        VM-->>A: event REQUEST_ENABLE_BLUETOOTH
        A->>User: system dialog "Turn on Bluetooth?"
    else Started
        VM-->>A: uiState (status "Scanning", warnings)
    end
```

### 6.2 Measurement flow and refresh loop

```mermaid
sequenceDiagram
    participant BT as Android Bluetooth stack
    participant S as LowEnergyScanner / ClassicDiscovery
    participant R as RecordAdvertisement
    participant I as IdentifyDevice
    participant Reg as DeviceRegistry
    participant T as RefreshScheduler (500 ms)
    participant VM as ScanViewModel
    participant G as GetDeviceOverview
    participant M as ScanUiStateMapper
    participant UI as ScanScreen
    BT->>S: ScanResult / ACTION_FOUND (main thread)
    S->>R: onAdvertisement(Advertisement)
    R->>I: identify(advertisement)
    R->>Reg: record(advertisement, identity)
    loop every 500 ms while visible
        T->>VM: publish()
        VM->>G: invoke(filter)
        G->>Reg: removeExpired(now), snapshots(now)
        G-->>VM: DeviceOverview (filtered, sorted)
        VM->>M: map(overview, screen)
        M-->>VM: ScanUiState (formatted)
        VM-->>UI: LiveData → render(state)
    end
```

Recording and display are decoupled: measurements can arrive many times per second, while the screen is rebuilt at
a fixed rate ([ADR 0012](../adr/0012-pull-based-ui-refresh-on-main-thread.md)).

### 6.3 Lifecycle

- `onStart` → `onScreenVisible()`: the refresh loop starts; a scan paused by `onStop` resumes.
- `onStop` → `onScreenHidden()`: the refresh loop stops; a running scan is paused ([ADR 0013](../adr/0013-scan-only-while-visible.md)).
- Configuration changes keep the `ScanViewModel` and therefore all tracked devices; process death loses them (by design: live data only).
- `onCleared()` stops scanning.

## 7. Deployment

One APK (`de.btsignal.meter`), no server, no network permission. Release builds are currently signed with the debug
key (sideloading only), see `.claude/skills/release/SKILL.md`. CI (`.github/workflows/ci.yml`) builds and checks every
push and pull request.

## 8. Cross-cutting concepts

- **Threading:** single-threaded. Scan callbacks and broadcasts arrive on the main thread (contract of `ScanListener`);
  `DeviceRegistry` is not thread-safe by design. The only background work is the preload of the SIG tables (`lazy` is
  synchronized).
- **Time base:** all timestamps are `SystemClock.elapsedRealtime()` milliseconds (`Clock`); never mix with wall-clock time.
- **Signal processing:** moving average over the last 5 samples, history window 60 s, stale after 10 s, forgotten
  after 60 s, max. 2000 samples per device (`TrackingPolicy`). Distance by the log-distance path loss model with n = 2.5
  (`DistanceEstimator`): an order of magnitude only.
- **Device identification:** precedence product (Apple/Microsoft message types, known service UUIDs) → GAP appearance
  category → company (manufacturer data) → service / member UUID; Classic devices by major device class. Identity
  information is merged across packets, never erased.
- **Error handling:** start failures are `ScanStartResult.Failed(ScanProblem)`; degradations are `ScanWarning`s; runtime
  problems arrive via `ScanListener`: `onProblem` for degradations that keep scanning (`ScanProblem.isTerminal` is
  `false`, e.g. `ClassicDiscoveryNotPermitted`), `onStopped` for terminal ones after which the scanner has already
  stopped itself (Bluetooth switched off, LE scan failed). The scanner owns the "is scanning" state
  (`SignalScanner.isScanning`, read via `IsScanning`); the ViewModel keeps no copy. `AndroidSignalScanner` watches
  `ACTION_STATE_CHANGED` (`BluetoothStateWatcher`) while scanning. Every problem has a localized status text.
- **Permissions:** Android 12+: `BLUETOOTH_SCAN` (without `neverForLocation`, [ADR 0006](../adr/0006-scan-permission-without-neverforlocation.md)),
  `BLUETOOTH_CONNECT` for names, `ACCESS_FINE_LOCATION` optional but recommended; up to Android 11: location.
- **Internationalization:** all texts in `strings.xml` (EN default, DE), `TranslationCompletenessTest`
  ([ADR 0007](../adr/0007-english-default-language.md)); SIG names are shown untranslated.
- **Persistence:** only `DeviceFilter` (SharedPreferences). Measurements are never stored.
- **Licensing:** project Apache 2.0; bundled SIG data excluded (`data/SIG-DATA-NOTICE.md`); dependency licenses
  checked at build time ([ADR 0010](../adr/0010-dependency-license-check-with-licensee.md)).

## 9. Architecture decisions

See the [ADR index](../adr/README.md).

## 10. Quality assurance

| Level | Scope | Tooling |
|---|---|---|
| Unit (JVM) | `:domain` rules and use cases with fakes (`Fixtures.kt`) | JUnit |
| Adapter | `:data` parser and SIG tables; adapters largely untested ([#31](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/31)) | JUnit |
| Presentation/UI | View model, formatting (EN/DE), translation completeness, licenses dialog, screenshots | Robolectric (offline runtime, [ADR 0008](../adr/0008-offline-robolectric-runtime.md)) |
| Architecture | Dependency rule, conventions | Konsist (`:konsist-test`) |
| Static | Style, smells, Android lint, licenses | ktlint, detekt, lint, Licensee |
| Review | Every non-draft PR | Claude review recommendation ([ADR 0011](../adr/0011-automated-pr-review-by-claude.md)) + human merge |

## 11. Risks and technical debt

Result of the architecture review of 2026-12-09 (label [`architecture`](https://github.com/philipp-ku/bluetooth-signal-scanner-android/labels/architecture)):

| Issue | Topic | Principle | Priority |
|---|---|---|---|
| [#27](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/27) | Scan state not reconciled when Bluetooth turns off / LE scan fails | Single source of truth, port contract (LSP) | High |
| [#28](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/28) | Full history copied on every refresh | Performance, separation of display resolution | Medium |
| [#29](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/29) | Asset reading and JSON parsing in `ui/` | SRP, layer responsibilities | Medium |
| [#30](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/30) | Identification closed for extension, static dependencies | OCP, DIP | Medium |
| [#31](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/31) | Android adapters untested, collaborators created internally | Testability, DIP | Medium |
| [#32](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/32) | Canvas views not accessible | Accessibility (ADR 0004 consequence) | Medium |
| [#33](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/33) | Composition root exposes `:data` types and test-only API | Information hiding, architecture-test blind spot | Low |
| [#34](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/34) | Query with side effect; UI concerns in domain model; several use cases per file | CQS, SRP, conventions | Low |
| [#35](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/35) | Presentation depends on `Resources`/`Handler` | DIP, testability | Low |
| [#36](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/36) | SDK levels/JVM target duplicated in build files | DRY (build) | Low |

What works well: strict inward dependencies with automated checks; small, single-purpose use cases; immutable
snapshots at the domain boundary; explicit domain error model; ports with fakes; thorough KDoc and ADRs.

## 12. Glossary

| Term | Meaning |
|---|---|
| Advertisement | One received BLE advertising packet or one Classic discovery hit (`Advertisement`). |
| RSSI | Received signal strength indicator in dBm; closer to 0 is stronger (typically −100 … −30). |
| LE / Classic | Bluetooth Low Energy (advertising) vs. Bluetooth BR/EDR (inquiry/discovery). |
| TX power | Transmit power a device advertises; improves the distance estimate. |
| Appearance | GAP value describing the device category (e.g. "Smartwatch"). |
| Company identifier | SIG-assigned 16-bit ID at the start of manufacturer-specific data (e.g. `0x004C` Apple). |
| Member UUID | 16-bit service UUID assigned to a member company (e.g. `0xFEED` Tile). |
| Stale | Device not seen for more than 10 s; shown dimmed and sorted last. |
| Snapshot | Immutable copy of a tracked device's state (`DeviceSnapshot`). |
