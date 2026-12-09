# 0012. Pull-based UI refresh on the main thread

- Status: Accepted (records the existing design; review of 2026-12-09)
- Date: 2026-12-09

## Context
Bluetooth LE advertisements arrive at irregular, often high rates (several per second and device), Classic
discovery hits in bursts. Rebuilding the screen for every measurement would waste CPU and cause jank. In addition,
devices age even without new measurements (stale after 10 s, forgotten after 60 s), so the display must change
over time anyway. The Android scan callbacks are delivered on the main thread.

## Decision
We keep everything on the main thread and separate *recording* from *display*:
- Every measurement is recorded immediately (`RecordAdvertisement` → `DeviceRegistry`); nothing is published.
- While the screen is visible, `RefreshScheduler` calls `ScanViewModel.publish()` every 500 ms, which pulls
  `GetDeviceOverview`, maps it to a fully formatted `ScanUiState` and posts it via LiveData.
- `DeviceRegistry` is deliberately not thread-safe; the `ScanListener` contract guarantees main-thread calls.

## Consequences
- Simple and deterministic: no locks, no reactive streams, easy to test with a manual scheduler.
- Constant display rate independent of the measurement rate; aging is visible without extra triggers.
- Up to 500 ms latency between measurement and display (acceptable for a signal meter).
- Each refresh rebuilds the whole state; with many devices and long histories this costs allocations on the main
  thread ([#28](https://github.com/philipp-ku/bluetooth-signal-scanner-android/issues/28)).
- Moving scanning or processing to background threads would require revisiting this ADR (thread-safe registry,
  hand-off to the main thread).
