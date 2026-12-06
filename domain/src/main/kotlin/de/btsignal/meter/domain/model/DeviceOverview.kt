package de.btsignal.meter.domain.model

/** Ergebnis einer Abfrage: die sichtbaren Geräte, sortiert, plus Zählwerte. */
data class DeviceOverview(
    /** Aktive Geräte zuerst, darin nach Signalstärke absteigend. */
    val visibleDevices: List<DeviceSnapshot>,
    val trackedCount: Int,
) {
    val hiddenCount: Int get() = trackedCount - visibleDevices.size
    val activeCount: Int get() = visibleDevices.count { !it.isStale }
    val strongestActive: DeviceSnapshot? get() = visibleDevices.firstOrNull { !it.isStale }

    fun find(address: DeviceAddress): DeviceSnapshot? = visibleDevices.firstOrNull { it.address == address }
}
