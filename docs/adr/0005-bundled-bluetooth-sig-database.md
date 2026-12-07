# 0005. Bundled Bluetooth SIG database

- Status: Accepted
- Date: 2026-12-06

## Context
Most nearby BLE devices advertise no name. Their manufacturer, device category and services can be
derived from numbers assigned by the Bluetooth SIG ("Assigned Numbers"). The app must work offline.

## Decision
We generate compact TSV tables from the official repository with the Gradle task
`:data:updateSigDatabase` and bundle them as assets. They are loaded lazily and preloaded in the
background at app start.

## Consequences
- Name resolution works offline and without permissions beyond Bluetooth.
- The data ages; it has to be updated deliberately (skill `/update-sig-db`). Source and date are
  recorded in `SOURCE.txt`.
- The data is © Bluetooth SIG, Inc.; its terms must be checked before a store release.
