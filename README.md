# BT Signalmesser – Bluetooth Signal Meter (Android)

Measures the signal strength (RSSI, in dBm) of all nearby Bluetooth devices and displays it graphically.

The app's user interface is in German; UI labels below are quoted as they appear in the app, with their English meaning.

## Features
- **Scanning** of Bluetooth Low Energy (continuous, several measurements per second) **and** Bluetooth Classic (discovery rounds of ~12 s each, can be switched off via „Klassisch“ / *Classic*).
- **History**: line chart of the last 60 s for the 8 strongest devices, with colored quality bands (excellent … very weak).
- **Radar**: devices as dots, distance from the center = estimated distance (logarithmic scale 1–20 m). The direction cannot be measured and only serves to tell devices apart.
- **List**: name, address, type, estimated distance, strength bar, dBm value and signal bars, sorted by strength. Devices without a signal for 10 s are grayed out and removed after 60 s.
- **Name resolution via the official Bluetooth SIG database** (Assigned Numbers): devices without a name are labeled based on their advertising data:
  - Device category (appearance) + manufacturer, e.g. „Smartwatch · Garmin International“, „Earbud · Sony“
  - Manufacturer from more than 4000 company IDs, e.g. „Gerät von Samsung Electronics“ (*device by Samsung Electronics*)
  - Standard services and member UUIDs, e.g. „Battery“, „Dienst von GN Netcom“ (*service by GN Netcom*)
  - Special cases with a more specific meaning: „Apple · iPhone/iPad/Mac“, „Apple · AirTag/Wo ist?“ (*Find My*), „Google Fast Pair“, „Microsoft · Windows-Gerät“, „Tile-Tracker“
  - Derived labels are not shown in bold. Tapping a device shows the full official manufacturer name in the detail line.
- **Filters**: „Nur mit Namen“ (*named only*) hides devices that do not advertise a name. „Signal“ cycles through the minimum strength (all / −90 / −80 / −70 / −60 dBm). The settings are persisted.
- **Tapping** a device (in the list or radar) highlights it everywhere and shows min/max/number of measurements.

The distance is only a rough estimate (log-distance path loss model, reference −59 dBm at 1 m or the TX power from the advertisement). Walls, bodies and antenna orientation distort it considerably.

## Building
Requirements: Android SDK (e.g. via Android Studio) and JDK 17+.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Or in Android Studio: *Open* → folder `BtSignalMeter` → ▶ Run.

## Installing
Copy the APK to the phone and open it (allow "install from unknown sources"), or run `adb install app/build/outputs/apk/debug/app-debug.apk`.

On first launch, grant the **"Nearby devices"** and **location** permissions. Up to Android 11, location services must also be switched on, otherwise Android delivers no BLE results.

## Technology
- Kotlin, UI built in code (custom views drawing on a canvas), AndroidX only for ViewModel/LiveData/ActivityResult.
- minSdk 23 (Android 6), targetSdk 35 (Android 15).
- Structure: see section "Architecture".

## Architecture (Clean Architecture)

Three Gradle modules; dependencies only point inwards (`app → data → domain`, `app → domain`):

```
┌──────────────────────── :app ────────────────────────┐
│ ui/            MainActivity, ScanScreen, widgets      │  platform & presentation
│ presentation/  ScanViewModel, ScanUiState, formatter  │  (no Android Bluetooth APIs)
│ di/            AppContainer (composition root)        │  wires everything together
└───────────────────────────────────────────────────────┘
┌──────────────────────── :data ───────────────────────┐
│ scanner/          AndroidSignalScanner (BLE+Classic)  │  implements the ports
│ assignednumbers/  AssetAssignedNumbers (SIG tables)   │  of the domain
│ settings/, time/  SharedPreferences, system clock     │
└───────────────────────────────────────────────────────┘
┌─────────────────────── :domain ──────────────────────┐
│ model/          Advertisement, DeviceSnapshot, …      │  pure Kotlin,
│ usecase/        StartScanning, IdentifyDevice, …      │  no Android dependency
│ port/           SignalScanner, AssignedNumbers, …     │
│ policy/, tracking/, identification/                   │
└───────────────────────────────────────────────────────┘
```

- **domain**: business rules (smoothing, distance estimation, signal quality, filters, device identification) and use cases. Accesses the outside world only through interfaces (`port/`).
- **data**: Android adapters (Bluetooth scanning, assets, SharedPreferences). Translates Android objects into domain models.
- **app**: `ScanViewModel` calls the use cases and produces a fully formatted `ScanUiState`; `ScanScreen` and the widgets only display it. All texts live in `res/values/strings.xml`.

Tests per layer: `./gradlew test` (domain: plain JUnit tests with fakes; data: parser and the real SIG tables; app: view model, formatting and screenshots under Robolectric).

The source code is documented with KDoc.

## Updating the Bluetooth SIG database
The tables are located in `data/src/main/assets/sig/` (companies, member UUIDs, services, appearance values) and are bundled with the app for offline use. To reload them from the official repository https://bitbucket.org/bluetooth-SIG/public:

```bash
./gradlew :data:updateSigDatabase
```

Source and retrieval date are recorded in `data/src/main/assets/sig/SOURCE.txt`. The data is © Bluetooth SIG, Inc. Before publishing the app (e.g. on the Play Store), check the Bluetooth SIG's terms of use.

## Screenshot test
`./gradlew testDebugUnitTest` launches the app under Robolectric with simulated measurements and saves screenshots to `app/build/screenshots/`.
