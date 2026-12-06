package de.btsignal.meter.presentation

import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanWarning

/** Zustand des Scans aus Sicht des Bildschirms. */
sealed interface ScanStatus {
    data object Idle : ScanStatus
    data class Scanning(val warnings: Set<ScanWarning>) : ScanStatus
    data object Stopped : ScanStatus
    data object BluetoothEnableDeclined : ScanStatus
    data class Problem(val problem: ScanProblem) : ScanStatus
}

/** Einmalige Aufforderungen an die Activity. */
enum class ScanEvent {
    REQUEST_ENABLE_BLUETOOTH,
}

/** Ein Ereignis, das genau einmal verarbeitet wird (überlebt Konfigurationswechsel ohne Wiederholung). */
class OneTimeEvent<T>(private val content: T) {
    private var consumed = false

    fun consume(): T? = if (consumed) null else content.also { consumed = true }
}
