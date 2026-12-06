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
class StartScanning(
    private val scanner: SignalScanner,
    private val recordAdvertisement: RecordAdvertisement,
) {
    /**
     * @param onProblem called for problems that occur after scanning has started.
     * @return whether scanning was started, including any limitations.
     */
    operator fun invoke(onProblem: (ScanProblem) -> Unit): ScanStartResult =
        scanner.start(object : ScanListener {
            override fun onAdvertisement(advertisement: Advertisement) = recordAdvertisement(advertisement)
            override fun onProblem(problem: ScanProblem) = onProblem(problem)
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
