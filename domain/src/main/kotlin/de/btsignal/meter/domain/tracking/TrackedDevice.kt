package de.btsignal.meter.domain.tracking

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.DeviceIdentity
import de.btsignal.meter.domain.model.DeviceSnapshot
import de.btsignal.meter.domain.model.RssiSample
import de.btsignal.meter.domain.model.Transport
import de.btsignal.meter.domain.policy.DistanceEstimator
import de.btsignal.meter.domain.policy.TrackingPolicy
import kotlin.math.roundToInt

/**
 * Mutable measurement history of one device. Visible outside this package only as [DeviceSnapshot].
 *
 * @param address the device's Bluetooth address.
 * @param discoveryIndex sequence number in order of discovery.
 * @param policy retention and smoothing rules.
 */
internal class TrackedDevice(
    private val address: DeviceAddress,
    private val discoveryIndex: Int,
    private val policy: TrackingPolicy,
) {
    private val samples = ArrayDeque<RssiSample>()
    private val transports = mutableSetOf<Transport>()
    private var advertisedName: String? = null
    private var identity = DeviceIdentity.UNKNOWN
    private var txPowerDbm: Int? = null
    private var lastRssi = 0
    private var minRssi = Int.MAX_VALUE
    private var maxRssi = Int.MIN_VALUE
    private var sampleCount = 0
    private var lastSeenMs = 0L

    /**
     * Adds a measurement and merges the information it carries.
     *
     * @param advertisement the received measurement.
     * @param newIdentity the identity derived from this measurement.
     */
    fun record(advertisement: Advertisement, newIdentity: DeviceIdentity) {
        advertisement.advertisedName?.takeIf { it.isNotBlank() }?.let { advertisedName = it }
        advertisement.txPowerDbm?.let { txPowerDbm = it }
        identity = identity.mergedWith(newIdentity)
        transports += advertisement.transport
        addSample(RssiSample(advertisement.timestampMs, advertisement.rssi))
    }

    /** @return `true` if the device has been silent for longer than [TrackingPolicy.forgetAfterMs]. */
    fun isForgotten(nowMs: Long): Boolean = nowMs - lastSeenMs > policy.forgetAfterMs

    /** Removes measurements taken before [cutoffMs]; statistics such as min/max are kept. */
    fun dropSamplesBefore(cutoffMs: Long) {
        while (samples.isNotEmpty() && samples.first().timestampMs < cutoffMs) samples.removeFirst()
    }

    /**
     * @param nowMs the current time, used to determine staleness.
     * @param distanceEstimator converts the smoothed signal strength into a distance.
     * @return an immutable copy of the current state.
     */
    fun snapshot(nowMs: Long, distanceEstimator: DistanceEstimator): DeviceSnapshot {
        val smoothed = smoothedRssi()
        return DeviceSnapshot(
            address = address,
            discoveryIndex = discoveryIndex,
            advertisedName = advertisedName,
            identity = identity,
            transports = transports.toSet(),
            txPowerDbm = txPowerDbm,
            history = samples.toList(),
            lastSeenMs = lastSeenMs,
            smoothedRssi = smoothed,
            minRssi = minRssi,
            maxRssi = maxRssi,
            sampleCount = sampleCount,
            estimatedDistanceMeters = distanceEstimator.estimateMeters(smoothed, txPowerDbm),
            isStale = nowMs - lastSeenMs > policy.staleAfterMs,
        )
    }

    private fun addSample(sample: RssiSample) {
        samples.addLast(sample)
        if (samples.size > policy.maxSamplesPerDevice) samples.removeFirst()
        lastSeenMs = sample.timestampMs
        lastRssi = sample.rssi
        minRssi = minOf(minRssi, sample.rssi)
        maxRssi = maxOf(maxRssi, sample.rssi)
        sampleCount++
    }

    /** Moving average of the latest measurements; falls back to the last value once the history is empty. */
    private fun smoothedRssi(): Int {
        if (samples.isEmpty()) return lastRssi
        val window = samples.takeLast(policy.smoothingWindow)
        return window.map { it.rssi }.average().roundToInt()
    }
}
