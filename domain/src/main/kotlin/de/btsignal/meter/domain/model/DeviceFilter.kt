package de.btsignal.meter.domain.model

/** Vom Nutzer gewählte Einschränkung der angezeigten Geräte. */
data class DeviceFilter(
    val namedOnly: Boolean = false,
    /** Mindest-Signalstärke in dBm; null zeigt alle Geräte. */
    val minimumRssi: Int? = null,
) {
    fun accepts(device: DeviceSnapshot): Boolean =
        (!namedOnly || device.hasAdvertisedName) &&
            (minimumRssi == null || device.smoothedRssi >= minimumRssi)

    /** Schaltet zyklisch zur nächsten Stufe in [MINIMUM_RSSI_STEPS]. */
    fun withNextMinimumRssiStep(): DeviceFilter {
        val next = (MINIMUM_RSSI_STEPS.indexOf(minimumRssi) + 1) % MINIMUM_RSSI_STEPS.size
        return copy(minimumRssi = MINIMUM_RSSI_STEPS[next])
    }

    companion object {
        val MINIMUM_RSSI_STEPS: List<Int?> = listOf(null, -90, -80, -70, -60)
    }
}
