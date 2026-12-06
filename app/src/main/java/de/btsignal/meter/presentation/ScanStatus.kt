package de.btsignal.meter.presentation

import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanWarning

/** State of scanning as seen by the screen. */
sealed interface ScanStatus {

    /** Scanning has not been started yet. */
    data object Idle : ScanStatus

    /**
     * Scanning is running.
     *
     * @property warnings limitations that may reduce the results.
     */
    data class Scanning(val warnings: Set<ScanWarning>) : ScanStatus

    /** The user stopped scanning. */
    data object Stopped : ScanStatus

    /** The user declined to switch Bluetooth on. */
    data object BluetoothEnableDeclined : ScanStatus

    /**
     * Scanning failed or was interrupted.
     *
     * @property problem the cause.
     */
    data class Problem(val problem: ScanProblem) : ScanStatus
}

/** One-time requests to the activity. */
enum class ScanEvent {
    /** Ask the user to switch Bluetooth on. */
    REQUEST_ENABLE_BLUETOOTH,
}

/**
 * An event that is handled exactly once (survives configuration changes without being repeated).
 *
 * @param content the event payload.
 */
class OneTimeEvent<T>(private val content: T) {
    private var consumed = false

    /** @return the content on the first call, `null` on every later call. */
    fun consume(): T? = if (consumed) null else content.also { consumed = true }
}
