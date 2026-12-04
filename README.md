# BT Signalmesser (Android)

Misst die Signalstärke (RSSI, in dBm) aller Bluetooth-Geräte in der Nähe und stellt sie grafisch dar.

## Funktionen
- **Scan** von Bluetooth Low Energy (kontinuierlich, mehrere Messungen/s) **und** klassischem Bluetooth (Discovery-Runden à ~12 s, abschaltbar über „Klassisch“).
- **Verlauf**: Liniendiagramm der letzten 60 s für die 8 stärksten Geräte, farbige Qualitätsbänder (sehr gut … sehr schwach).
- **Radar**: Geräte als Punkte, Abstand zur Mitte = geschätzte Entfernung (log. Skala 1–20 m). Die Richtung ist nicht messbar und dient nur der Unterscheidung.
- **Liste**: Name, Adresse, Typ, geschätzte Entfernung, Stärkebalken, dBm-Wert, Signalstufen. Nach Stärke sortiert. Geräte ohne Signal seit 10 s werden ausgegraut, nach 60 s entfernt.
- **Hersteller-Erkennung**: Geräte ohne Namen werden anhand der Advertising-Daten benannt (z. B. „Apple · iPhone/iPad/Mac“, „Apple · AirTag/Wo ist?“, „Google Fast Pair“, „Microsoft · Windows-Gerät“, „Tile-Tracker“). Abgeleitete Bezeichnungen erscheinen nicht fett.
- **Filter**: „Nur mit Namen“ blendet Geräte ohne gesendeten Namen aus. „Signal“ schaltet die Mindeststärke um (alle / −90 / −80 / −70 / −60 dBm). Die Einstellungen bleiben gespeichert.
- **Antippen** eines Geräts (Liste oder Radar) hebt es überall hervor und zeigt Min/Max/Anzahl der Messungen.

Die Entfernung ist nur eine grobe Schätzung (Log-Distance-Modell, Referenz −59 dBm in 1 m bzw. TX-Power aus dem Advertising). Wände, Körper und Antennen verfälschen sie stark.

## Bauen
Voraussetzung: Android SDK (z. B. über Android Studio) und JDK 17+.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Oder in Android Studio: *Open* → Ordner `BtSignalMeter` → ▶ Run.

## Installieren
APK aufs Handy kopieren und öffnen („Installation aus unbekannten Quellen“ erlauben) oder `adb install app/build/outputs/apk/debug/app-debug.apk`.

Beim ersten Start die Berechtigungen **„Geräte in der Nähe“** und **Standort** erteilen. Bis Android 11 muss außerdem der Standortdienst eingeschaltet sein, sonst liefert Android keine BLE-Treffer.

## Technik
- Kotlin, keine externen Bibliotheken, UI komplett im Code (Custom Views mit Canvas).
- minSdk 23 (Android 6), targetSdk 35 (Android 15).
- Dateien: `BtScanner.kt` (Scan), `DeviceStore.kt` (Messwerte, Glättung, Entfernung), `RssiChartView.kt`, `RadarView.kt`, `DeviceRowView.kt`, `MainActivity.kt`.

## Screenshot-Test
`./gradlew testDebugUnitTest` startet die App unter Robolectric mit simulierten Messwerten und legt Screenshots in `app/build/screenshots/` ab.
