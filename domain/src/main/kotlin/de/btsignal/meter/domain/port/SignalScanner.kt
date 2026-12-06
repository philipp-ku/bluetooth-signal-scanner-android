package de.btsignal.meter.domain.port

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult

/** Quelle für Signalmessungen in der Nähe (z. B. Bluetooth LE und klassische Discovery). */
interface SignalScanner {
    val isScanning: Boolean

    /** Klassische Discovery kann den BLE-Scan auf manchen Geräten stören und ist deshalb abschaltbar. */
    var classicDiscoveryEnabled: Boolean

    fun start(listener: ScanListener): ScanStartResult

    fun stop()
}

interface ScanListener {
    fun onAdvertisement(advertisement: Advertisement)

    fun onProblem(problem: ScanProblem)
}
