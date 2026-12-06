# BT Signalmesser (Android)

Misst die Signalstärke (RSSI, in dBm) aller Bluetooth-Geräte in der Nähe und stellt sie grafisch dar.

## Funktionen
- **Scan** von Bluetooth Low Energy (kontinuierlich, mehrere Messungen/s) **und** klassischem Bluetooth (Discovery-Runden à ~12 s, abschaltbar über „Klassisch“).
- **Verlauf**: Liniendiagramm der letzten 60 s für die 8 stärksten Geräte, farbige Qualitätsbänder (sehr gut … sehr schwach).
- **Radar**: Geräte als Punkte, Abstand zur Mitte = geschätzte Entfernung (log. Skala 1–20 m). Die Richtung ist nicht messbar und dient nur der Unterscheidung.
- **Liste**: Name, Adresse, Typ, geschätzte Entfernung, Stärkebalken, dBm-Wert, Signalstufen. Nach Stärke sortiert. Geräte ohne Signal seit 10 s werden ausgegraut, nach 60 s entfernt.
- **Namensauflösung über die offizielle Bluetooth-SIG-Datenbank** (Assigned Numbers): Geräte ohne Namen werden anhand ihrer Advertising-Daten benannt:
  - Gerätekategorie (Appearance) + Hersteller, z. B. „Smartwatch · Garmin International“, „Earbud · Sony“
  - Hersteller aus über 4000 Company-IDs, z. B. „Gerät von Samsung Electronics“
  - Standard-Dienste und Mitglieds-UUIDs, z. B. „Battery“, „Dienst von GN Netcom“
  - Sonderfälle mit genauerer Bedeutung: „Apple · iPhone/iPad/Mac“, „Apple · AirTag/Wo ist?“, „Google Fast Pair“, „Microsoft · Windows-Gerät“, „Tile-Tracker“
  - Abgeleitete Bezeichnungen erscheinen nicht fett. Beim Antippen zeigt die Detailzeile den vollen offiziellen Herstellernamen.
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
- Dateien: `SigDatabase.kt` (SIG-Tabellen), `Vendors.kt` (Namensauflösung), `BtScanner.kt` (Scan), `DeviceStore.kt` (Messwerte, Glättung, Entfernung), `RssiChartView.kt`, `RadarView.kt`, `DeviceRowView.kt`, `MainActivity.kt`.

## Bluetooth-SIG-Datenbank aktualisieren
Die Tabellen liegen in `app/src/main/assets/sig/` (Hersteller, Mitglieds-UUIDs, Dienste, Gerätekategorien) und sind offline in der App enthalten. Neu laden aus dem offiziellen Repository https://bitbucket.org/bluetooth-SIG/public:

```bash
./gradlew :app:updateSigDatabase
```

Datenstand und Quelle stehen in `app/src/main/assets/sig/SOURCE.txt`. Die Daten sind © Bluetooth SIG, Inc. Für eine Veröffentlichung der App (z. B. im Play Store) vorher die Nutzungsbedingungen der Bluetooth SIG prüfen.

## Screenshot-Test
`./gradlew testDebugUnitTest` startet die App unter Robolectric mit simulierten Messwerten und legt Screenshots in `app/build/screenshots/` ab.
