package de.btsignal.meter.domain.model

/**
 * Immutable state of a tracked device at a point in time.
 *
 * @property address the device's Bluetooth address.
 * @property discoveryIndex sequence number in order of discovery; stable as long as the device is tracked
 * and therefore suitable for assigning colors or positions.
 * @property advertisedName the name the device broadcasts itself, if any.
 * @property identity what is known about a device without a name.
 * @property transports all radio technologies the device has been seen on.
 * @property txPowerDbm the advertised transmit power, if any.
 * @property history measurements within the history window, oldest first.
 * @property lastSeenMs time of the latest measurement on the monotonic clock.
 * @property smoothedRssi moving average of the latest measurements in dBm.
 * @property minRssi weakest measured signal in dBm since the device was first seen.
 * @property maxRssi strongest measured signal in dBm since the device was first seen.
 * @property sampleCount number of measurements since the device was first seen.
 * @property estimatedDistanceMeters rough distance estimate derived from [smoothedRssi].
 * @property isStale `true` if the device has not been seen for a while.
 */
data class DeviceSnapshot(
    val address: DeviceAddress,
    val discoveryIndex: Int,
    val advertisedName: String?,
    val identity: DeviceIdentity,
    val transports: Set<Transport>,
    val txPowerDbm: Int?,
    val history: List<RssiSample>,
    val lastSeenMs: Long,
    val smoothedRssi: Int,
    val minRssi: Int,
    val maxRssi: Int,
    val sampleCount: Int,
    val estimatedDistanceMeters: Double,
    val isStale: Boolean,
) {
    /** `true` if the device broadcasts a non-blank name itself. */
    val hasAdvertisedName: Boolean get() = !advertisedName.isNullOrBlank()

    /** Quality level of [smoothedRssi]. */
    val quality: SignalQuality get() = SignalQuality.of(smoothedRssi)
}
