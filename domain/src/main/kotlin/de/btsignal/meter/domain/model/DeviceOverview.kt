package de.btsignal.meter.domain.model

/**
 * Result of a device query.
 *
 * @property visibleDevices devices that pass the filter: active devices first, each group sorted by
 * descending signal strength.
 * @property trackedCount number of all tracked devices, including those hidden by the filter.
 */
data class DeviceOverview(
    val visibleDevices: List<DeviceSnapshot>,
    val trackedCount: Int,
) {
    /** Number of devices hidden by the filter. */
    val hiddenCount: Int get() = trackedCount - visibleDevices.size

    /** Number of visible devices that are not stale. */
    val activeCount: Int get() = visibleDevices.count { !it.isStale }

    /** The visible, non-stale device with the strongest signal, if any. */
    val strongestActive: DeviceSnapshot? get() = visibleDevices.firstOrNull { !it.isStale }

    /**
     * @param address the address to look up.
     * @return the visible device with the given address, or `null` if it is not visible.
     */
    fun find(address: DeviceAddress): DeviceSnapshot? = visibleDevices.firstOrNull { it.address == address }
}
