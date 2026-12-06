package de.btsignal.meter.domain.tracking

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.DeviceIdentity
import de.btsignal.meter.domain.model.DeviceSnapshot
import de.btsignal.meter.domain.policy.DistanceEstimator
import de.btsignal.meter.domain.policy.TrackingPolicy

/**
 * Keeps track of all devices seen recently.
 *
 * Not thread-safe: callers must use it from a single thread (the main thread).
 *
 * @param policy retention and smoothing rules.
 * @param distanceEstimator converts signal strengths into distances for the snapshots.
 */
class DeviceRegistry(
    private val policy: TrackingPolicy = TrackingPolicy(),
    private val distanceEstimator: DistanceEstimator = DistanceEstimator(),
) {
    private val devices = LinkedHashMap<DeviceAddress, TrackedDevice>()
    private var nextDiscoveryIndex = 0

    /** Number of currently tracked devices. */
    val size: Int get() = devices.size

    /**
     * Records a measurement, starting to track the device if it is new.
     *
     * @param advertisement the received measurement.
     * @param identity what could be derived about the device from this measurement.
     */
    fun record(advertisement: Advertisement, identity: DeviceIdentity) {
        devices
            .getOrPut(advertisement.address) { TrackedDevice(advertisement.address, nextDiscoveryIndex++, policy) }
            .record(advertisement, identity)
    }

    /**
     * Forgets devices without a recent signal and measurements outside the history window.
     *
     * @param nowMs the current time on the monotonic clock.
     */
    fun removeExpired(nowMs: Long) {
        devices.values.removeAll { it.isForgotten(nowMs) }
        devices.values.forEach { it.dropSamplesBefore(nowMs - policy.historyWindowMs) }
    }

    /**
     * @param nowMs the current time on the monotonic clock.
     * @return immutable snapshots of all tracked devices in order of discovery.
     */
    fun snapshots(nowMs: Long): List<DeviceSnapshot> = devices.values.map { it.snapshot(nowMs, distanceEstimator) }

    /** Forgets all devices and restarts the discovery numbering. */
    fun clear() {
        devices.clear()
        nextDiscoveryIndex = 0
    }
}
