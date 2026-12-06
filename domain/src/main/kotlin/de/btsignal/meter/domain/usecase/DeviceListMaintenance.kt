package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.port.FilterSettingsStore
import de.btsignal.meter.domain.tracking.DeviceRegistry

/** Vergisst alle bisher gesehenen Geräte. */
class ClearDevices(private val registry: DeviceRegistry) {
    operator fun invoke() = registry.clear()
}

class LoadFilter(private val store: FilterSettingsStore) {
    operator fun invoke(): DeviceFilter = store.load()
}

class SaveFilter(private val store: FilterSettingsStore) {
    operator fun invoke(filter: DeviceFilter) = store.save(filter)
}
