package de.btsignal.meter.domain.port

import de.btsignal.meter.domain.model.DeviceFilter

/** Persistent storage of the user's filter settings. */
interface FilterSettingsStore {

    /** @return the stored filter, or the default filter if nothing was stored yet. */
    fun load(): DeviceFilter

    /** Stores the given filter so that it survives app restarts. */
    fun save(filter: DeviceFilter)
}
