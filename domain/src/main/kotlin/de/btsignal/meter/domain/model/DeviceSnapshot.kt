package de.btsignal.meter.domain.model

/** Unveränderlicher Stand eines verfolgten Geräts zu einem Zeitpunkt. */
data class DeviceSnapshot(
    val address: DeviceAddress,
    /** Fortlaufende Nummer in Reihenfolge der Entdeckung; stabil, solange das Gerät verfolgt wird. */
    val discoveryIndex: Int,
    val advertisedName: String?,
    val identity: DeviceIdentity,
    val transports: Set<Transport>,
    val txPowerDbm: Int?,
    val history: List<RssiSample>,
    val lastSeenMs: Long,
    val smoothedRssi: Int,
    val minRssi: Int,
    val maxRssi: Int,
    val sampleCount: Int,
    val estimatedDistanceMeters: Double,
    val isStale: Boolean,
) {
    val hasAdvertisedName: Boolean get() = !advertisedName.isNullOrBlank()
    val quality: SignalQuality get() = SignalQuality.of(smoothedRssi)
}
