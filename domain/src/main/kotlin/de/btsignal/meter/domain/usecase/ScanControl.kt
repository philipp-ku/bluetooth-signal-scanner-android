package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult
import de.btsignal.meter.domain.port.ScanListener
import de.btsignal.meter.domain.port.SignalScanner

/** Startet den Scan; jede Messung wird automatisch aufgezeichnet. */
class StartScanning(
    private val scanner: SignalScanner,
    private val recordAdvertisement: RecordAdvertisement,
) {
    operator fun invoke(onProblem: (ScanProblem) -> Unit): ScanStartResult =
        scanner.start(object : ScanListener {
            override fun onAdvertisement(advertisement: Advertisement) = recordAdvertisement(advertisement)
            override fun onProblem(problem: ScanProblem) = onProblem(problem)
        })
}

class StopScanning(private val scanner: SignalScanner) {
    operator fun invoke() = scanner.stop()
}

class SetClassicDiscovery(private val scanner: SignalScanner) {
    operator fun invoke(enabled: Boolean) {
        scanner.classicDiscoveryEnabled = enabled
    }
}
