package de.btsignal.meter.domain.port

import de.btsignal.meter.domain.model.DeviceFilter

/** Dauerhafte Ablage der Filtereinstellungen. */
interface FilterSettingsStore {
    fun load(): DeviceFilter

    fun save(filter: DeviceFilter)
}
