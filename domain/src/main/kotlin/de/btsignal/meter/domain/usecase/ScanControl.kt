package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult
import de.btsignal.meter.domain.port.ScanListener
import de.btsignal.meter.domain.port.SignalScanner

/**
 * Starts scanning; every measurement is recorded automatically.
 *
 * @param scanner the source of measurements.
 * @param recordAdvertisement stores each measurement.
 */
class StartScanning(private val scanner: SignalScanner, private val recordAdvertisement: RecordAdvertisement) {
    /**
     * @param onProblem called when scanning continues degraded.
     * @param onStopped called when scanning has ended by itself, e.g. because Bluetooth was switched off.
     * @return whether scanning was started, including any limitations.
     */
    operator fun invoke(onProblem: (ScanProblem) -> Unit, onStopped: (ScanProblem) -> Unit): ScanStartResult =
        scanner.start(object : ScanListener {
            override fun onAdvertisement(advertisement: Advertisement) = recordAdvertisement(advertisement)
            override fun onProblem(problem: ScanProblem) = onProblem(problem)
            override fun onStopped(problem: ScanProblem) = onStopped(problem)
        })
}

/**
 * Stops scanning. Recorded devices are kept.
 *
 * @param scanner the source of measurements.
 */
class StopScanning(private val scanner: SignalScanner) {
    operator fun invoke() = scanner.stop()
}

/**
 * Tells whether scanning is running; the scanner is the single source of this state.
 *
 * @param scanner the source of measurements.
 */
class IsScanning(private val scanner: SignalScanner) {
    /** @return `true` while scanning is running. */
    operator fun invoke(): Boolean = scanner.isScanning
}

/**
 * Switches Bluetooth Classic discovery on or off, also while scanning.
 *
 * @param scanner the source of measurements.
 */
class SetClassicDiscovery(private val scanner: SignalScanner) {
    /** @param enabled `true` to include Bluetooth Classic devices. */
    operator fun invoke(enabled: Boolean) {
        scanner.classicDiscoveryEnabled = enabled
    }
}
