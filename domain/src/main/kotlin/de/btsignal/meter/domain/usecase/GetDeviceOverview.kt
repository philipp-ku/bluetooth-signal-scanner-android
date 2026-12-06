package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.DeviceOverview
import de.btsignal.meter.domain.model.DeviceSnapshot
import de.btsignal.meter.domain.port.Clock
import de.btsignal.meter.domain.tracking.DeviceRegistry

/** Liefert den aktuellen Stand aller Geräte, gefiltert und nach Stärke sortiert. */
class GetDeviceOverview(
    private val registry: DeviceRegistry,
    private val clock: Clock,
) {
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
