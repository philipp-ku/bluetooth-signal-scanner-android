# 0013. Scan only while the screen is visible

- Status: Accepted (records the existing design; review of 2026-12-09)
- Date: 2026-12-09

## Context
Continuous Bluetooth LE scanning in low-latency mode plus repeated Classic discovery drains the battery and
can disturb other Bluetooth connections. The app's purpose is a live view; there is no use case for collecting data
in the background. Background scanning would also require a foreground service, a notification and additional
permissions (and closer Play Store scrutiny).

## Decision
Scanning runs only while the screen is visible. `MainActivity.onStop` calls `ScanViewModel.onScreenHidden()`,
which stops the scanner and the refresh loop and remembers that a scan was running; `onStart` resumes it. While
scanning, the screen is kept on (`FLAG_KEEP_SCREEN_ON`). Measurements live only in memory.

## Consequences
- No foreground service, no background location, no notification; low battery impact when the app is not in use.
- Data gathered before the pause is kept (as long as the process lives); devices may go stale or be forgotten during
  long pauses.
- A future "record in background" feature needs a new ADR (foreground service of type `connectedDevice`,
  permissions, storage).
