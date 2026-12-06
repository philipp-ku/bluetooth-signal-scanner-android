package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.port.FilterSettingsStore
import de.btsignal.meter.domain.tracking.DeviceRegistry

/**
 * Forgets all devices seen so far.
 *
 * @param registry the tracked devices.
 */
class ClearDevices(private val registry: DeviceRegistry) {
    operator fun invoke() = registry.clear()
}

/**
 * Loads the user's last filter settings.
 *
 * @param store persistent storage of the filter.
 */
class LoadFilter(private val store: FilterSettingsStore) {
    /** @return the stored filter, or the default filter. */
    operator fun invoke(): DeviceFilter = store.load()
}

/**
 * Persists the user's filter settings.
 *
 * @param store persistent storage of the filter.
 */
class SaveFilter(private val store: FilterSettingsStore) {
    /** @param filter the filter to store. */
    operator fun invoke(filter: DeviceFilter) = store.save(filter)
}
