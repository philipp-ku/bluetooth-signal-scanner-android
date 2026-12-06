package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.DeviceOverview
import de.btsignal.meter.domain.model.DeviceSnapshot
import de.btsignal.meter.domain.port.Clock
import de.btsignal.meter.domain.tracking.DeviceRegistry

/**
 * Provides the current state of all devices, filtered and sorted by signal strength.
 * Expired devices and measurements are removed as a side effect.
 *
 * @param registry the tracked devices.
 * @param clock the time base of the measurements.
 */
class GetDeviceOverview(
    private val registry: DeviceRegistry,
    private val clock: Clock,
) {
    /**
     * @param filter the user's restriction of the displayed devices.
     * @return the visible devices (active first, then strongest first) and counts.
     */
    operator fun invoke(filter: DeviceFilter): DeviceOverview {
        val nowMs = clock.nowMs()
        registry.removeExpired(nowMs)
        val all = registry.snapshots(nowMs).sortedWith(ACTIVE_FIRST_THEN_STRONGEST)
        return DeviceOverview(visibleDevices = all.filter(filter::accepts), trackedCount = all.size)
    }

    private companion object {
        val ACTIVE_FIRST_THEN_STRONGEST: Comparator<DeviceSnapshot> =
            compareBy<DeviceSnapshot> { it.isStale }.thenByDescending { it.smoothedRssi }
    }
}
