package de.btsignal.meter.domain.tracking

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.DeviceIdentity
import de.btsignal.meter.domain.model.DeviceSnapshot
import de.btsignal.meter.domain.policy.DistanceEstimator
import de.btsignal.meter.domain.policy.TrackingPolicy

/**
 * Hält alle aktuell verfolgten Geräte.
 * Nicht thread-sicher: Aufrufer verwenden sie nur von einem Thread (dem Main-Thread).
 */
class DeviceRegistry(
    private val policy: TrackingPolicy = TrackingPolicy(),
    private val distanceEstimator: DistanceEstimator = DistanceEstimator(),
) {
    private val devices = LinkedHashMap<DeviceAddress, TrackedDevice>()
    private var nextDiscoveryIndex = 0

    val size: Int get() = devices.size

    fun record(advertisement: Advertisement, identity: DeviceIdentity) {
        devices
            .getOrPut(advertisement.address) { TrackedDevice(advertisement.address, nextDiscoveryIndex++, policy) }
            .record(advertisement, identity)
    }

    /** Vergisst Geräte ohne aktuelles Signal und Messungen außerhalb des Verlaufsfensters. */
    fun removeExpired(nowMs: Long) {
        devices.values.removeAll { it.isForgotten(nowMs) }
        devices.values.forEach { it.dropSamplesBefore(nowMs - policy.historyWindowMs) }
    }

    fun snapshots(nowMs: Long): List<DeviceSnapshot> = devices.values.map { it.snapshot(nowMs, distanceEstimator) }

    fun clear() {
        devices.clear()
        nextDiscoveryIndex = 0
    }
}
