package de.btsignal.meter

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult
import de.btsignal.meter.domain.port.FilterSettingsStore
import de.btsignal.meter.domain.port.ScanListener
import de.btsignal.meter.domain.port.SignalScanner
import de.btsignal.meter.presentation.RefreshScheduler

/** [SignalScanner] controlled by the test; measurements are injected via the captured listener. */
class FakeScanner(var startResult: ScanStartResult = ScanStartResult.Started(emptySet())) : SignalScanner {
    private var listener: ScanListener? = null
    override var isScanning = false
    override var classicDiscoveryEnabled = true

    override fun start(listener: ScanListener): ScanStartResult {
        this.listener = listener
        isScanning = startResult is ScanStartResult.Started
        return startResult
    }

    override fun stop() {
        isScanning = false
        listener = null
    }

    /** Delivers a measurement as if it had been received. */
    fun emit(advertisement: Advertisement) = listener!!.onAdvertisement(advertisement)

    /** Reports a problem as if it had occurred while scanning. */
    fun fail(problem: ScanProblem) = listener!!.onProblem(problem)
}

/** [FilterSettingsStore] keeping the filter in memory. */
class InMemoryFilterStore(var stored: DeviceFilter = DeviceFilter()) : FilterSettingsStore {
    override fun load() = stored
    override fun save(filter: DeviceFilter) {
        stored = filter
    }
}

/** [RefreshScheduler] that only refreshes when the test says so. */
class ManualRefreshScheduler : RefreshScheduler {
    var running = false
    override fun start(intervalMs: Long, action: () -> Unit) {
        running = true
    }
    override fun stop() {
        running = false
    }
}
