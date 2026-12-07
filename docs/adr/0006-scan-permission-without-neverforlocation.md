# 0006. Bluetooth scan permission without `neverForLocation`

- Status: Accepted
- Date: 2026-12-04

## Context
On Android 12+, `BLUETOOTH_SCAN` can be declared with `usesPermissionFlags="neverForLocation"`,
which avoids the location permission. Android then filters out some advertisements, notably beacons.

## Decision
We declare `BLUETOOTH_SCAN` without `neverForLocation` and also request `ACCESS_FINE_LOCATION`.
Scanning still starts if only the Bluetooth permissions are granted; the UI then shows a warning.

## Consequences
The app sees all advertisements, which is the purpose of a signal meter. Users are asked for the
location permission, which needs explaining (e.g. in a store listing).
