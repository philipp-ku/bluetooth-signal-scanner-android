package de.btsignal.meter.presentation

import de.btsignal.meter.domain.model.SignalQuality

/** Alles, was der Bildschirm anzeigt, fertig formatiert. */
data class ScanUiState(
    val isScanning: Boolean,
    val status: StatusUi,
    val summary: String,
    val selectionDetail: String?,
    val devices: List<DeviceUiModel>,
    val historyWindowMs: Long,
    val displayMode: DisplayMode,
    val filter: FilterUi,
    val classicDiscoveryEnabled: Boolean,
)

data class StatusUi(
    val text: String,
    /** Tippen auf den Status öffnet die App-Einstellungen (z. B. bei fehlender Berechtigung). */
    val opensAppSettings: Boolean,
)

data class FilterUi(
    val namedOnly: Boolean,
    val minimumRssiLabel: String,
    val minimumRssiActive: Boolean,
)

enum class DisplayMode {
    HISTORY,
    RADAR,
}

data class DeviceUiModel(
    val address: String,
    val title: String,
    /** Echter, vom Gerät gesendeter Name (sonst abgeleitete Beschreibung). */
    val hasAdvertisedName: Boolean,
    val subtitle: String,
    val legendLabel: String,
    val rssi: Int,
    val quality: SignalQuality,
    val qualityLabel: String,
    val distanceMeters: Double,
    val color: Int,
    /** Feste Richtung im Radar; Bluetooth liefert keine echte Richtung. */
    val radarAngleDegrees: Double,
    val isStale: Boolean,
    val isSelected: Boolean,
    val history: List<HistoryPoint>,
)

data class HistoryPoint(val ageMs: Long, val rssi: Int)
