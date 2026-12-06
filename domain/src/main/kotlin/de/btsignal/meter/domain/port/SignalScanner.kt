package de.btsignal.meter.domain.port

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult

/** Source of signal strength measurements from nearby devices, e.g. Bluetooth LE and Bluetooth Classic. */
interface SignalScanner {

    /** `true` while scanning is running. */
    val isScanning: Boolean

    /**
     * Whether Bluetooth Classic discovery takes part in scanning.
     * Discovery can disturb Bluetooth LE scanning on some devices and is therefore optional.
     */
    var classicDiscoveryEnabled: Boolean

    /**
     * Starts scanning. Starting an already running scanner has no effect.
     *
     * @param listener receives every measurement and problems occurring while scanning.
     * @return whether scanning was started, including any limitations.
     */
    fun start(listener: ScanListener): ScanStartResult

    /** Stops scanning; the listener passed to [start] receives no further calls. */
    fun stop()
}

/** Receives the results of a running [SignalScanner]. Calls arrive on the main thread. */
interface ScanListener {

    /** Called for every received measurement. */
    fun onAdvertisement(advertisement: Advertisement)

    /** Called when a problem occurs after scanning has started. */
    fun onProblem(problem: ScanProblem)
}
