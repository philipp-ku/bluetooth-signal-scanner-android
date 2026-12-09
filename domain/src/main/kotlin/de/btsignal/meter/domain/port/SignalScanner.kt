package de.btsignal.meter.domain.port

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult

/** Source of signal strength measurements from nearby devices, e.g. Bluetooth LE and Bluetooth Classic. */
interface SignalScanner {

    /**
     * `true` while scanning is running. The scanner is the only owner of this state: it becomes `false` on [stop]
     * and before [ScanListener.onStopped] is called.
     */
    val isScanning: Boolean

    /**
     * Whether Bluetooth Classic discovery takes part in scanning.
     * Discovery can disturb Bluetooth LE scanning on some devices and is therefore optional.
     */
    var classicDiscoveryEnabled: Boolean

    /**
     * Starts scanning. Starting a running scanner has no effect; after [ScanListener.onStopped] the scanner
     * is not running any more, so that a new start really restarts it.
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

    /**
     * Called when scanning continues in a degraded way, i.e. for a [ScanProblem] that is not
     * [ScanProblem.isTerminal].
     */
    fun onProblem(problem: ScanProblem)

    /**
     * Called when the scanner has stopped by itself because of a [ScanProblem.isTerminal] problem. The scanner
     * is already stopped ([SignalScanner.isScanning] is `false`) and calls the listener no more.
     */
    fun onStopped(problem: ScanProblem)
}
