package de.btsignal.meter.data.settings

import android.content.Context
import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.port.FilterSettingsStore

/**
 * Stores the [DeviceFilter] in the app's private [android.content.SharedPreferences].
 *
 * @param context any context; only its application context is kept.
 */
class SharedPreferencesFilterStore(context: Context) : FilterSettingsStore {

    private val preferences = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun load() = DeviceFilter(
        namedOnly = preferences.getBoolean(KEY_NAMED_ONLY, false),
        minimumRssi = preferences.getInt(KEY_MINIMUM_RSSI, NO_MINIMUM).takeIf { it != NO_MINIMUM },
    )

    override fun save(filter: DeviceFilter) {
        preferences.edit()
            .putBoolean(KEY_NAMED_ONLY, filter.namedOnly)
            .putInt(KEY_MINIMUM_RSSI, filter.minimumRssi ?: NO_MINIMUM)
            .apply()
    }

    private companion object {
        const val FILE_NAME = "filter"
        const val KEY_NAMED_ONLY = "namedOnly"
        const val KEY_MINIMUM_RSSI = "minRssi"

        /** Stored instead of `null`, since 0 dBm never occurs as a real minimum. */
        const val NO_MINIMUM = 0
    }
}
