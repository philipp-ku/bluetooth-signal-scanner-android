package de.btsignal.meter.domain.model

/**
 * User-selected restriction of the displayed devices.
 *
 * @property namedOnly show only devices that broadcast a name themselves.
 * @property minimumRssi minimum signal strength in dBm; `null` shows devices of any strength.
 */
data class DeviceFilter(
    val namedOnly: Boolean = false,
    val minimumRssi: Int? = null,
) {
    /**
     * @param device the device to check.
     * @return `true` if the device passes all filter criteria.
     */
    fun accepts(device: DeviceSnapshot): Boolean =
        (!namedOnly || device.hasAdvertisedName) &&
            (minimumRssi == null || device.smoothedRssi >= minimumRssi)

    /**
     * Cycles to the next step of [MINIMUM_RSSI_STEPS]; after the last step it starts over.
     * A value that is not one of the steps is treated as unknown and resets the cycle.
     *
     * @return a copy of this filter with the next minimum signal strength.
     */
    fun withNextMinimumRssiStep(): DeviceFilter {
        val next = (MINIMUM_RSSI_STEPS.indexOf(minimumRssi) + 1) % MINIMUM_RSSI_STEPS.size
        return copy(minimumRssi = MINIMUM_RSSI_STEPS[next])
    }

    companion object {
        /** Selectable minimum signal strengths in dBm; `null` means "all". */
        val MINIMUM_RSSI_STEPS: List<Int?> = listOf(null, -90, -80, -70, -60)
    }
}
