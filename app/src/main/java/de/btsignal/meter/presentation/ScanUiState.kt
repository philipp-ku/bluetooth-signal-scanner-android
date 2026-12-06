package de.btsignal.meter.presentation

import de.btsignal.meter.domain.model.SignalQuality

/**
 * Everything the screen shows, ready formatted.
 *
 * @property isScanning `true` while scanning is running.
 * @property status the status line.
 * @property summary counts and the strongest device.
 * @property selectionDetail details of the selected device, or `null` if none is selected.
 * @property devices the visible devices, active first, then strongest first.
 * @property historyWindowMs time span covered by the history chart.
 * @property displayMode the selected chart.
 * @property filter state of the filter controls.
 * @property classicDiscoveryEnabled state of the Bluetooth Classic switch.
 */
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

/**
 * The status line.
 *
 * @property text the status message.
 * @property opensAppSettings tapping the status opens the app settings (e.g. when a permission is missing).
 */
data class StatusUi(
    val text: String,
    val opensAppSettings: Boolean,
)

/**
 * State of the filter controls.
 *
 * @property namedOnly only devices with an advertised name are shown.
 * @property minimumRssiLabel button text for the minimum signal strength.
 * @property minimumRssiActive `true` if a minimum signal strength is set.
 */
data class FilterUi(
    val namedOnly: Boolean,
    val minimumRssiLabel: String,
    val minimumRssiActive: Boolean,
)

/** The chart shown above the device list. */
enum class DisplayMode {
    /** Signal strength over time per device. */
    HISTORY,

    /** Devices placed by estimated distance around the phone. */
    RADAR,
}

/**
 * One device as displayed in the list and charts.
 *
 * @property address Bluetooth address, used as stable identifier.
 * @property title name or derived description.
 * @property hasAdvertisedName `true` if [title] is the real name sent by the device, not a derived description.
 * @property subtitle address, transport, distance and age.
 * @property legendLabel short label for the chart legend.
 * @property rssi smoothed signal strength in dBm.
 * @property quality rating of the signal strength.
 * @property qualityLabel text for [quality].
 * @property distanceMeters estimated distance.
 * @property colorSlot stable index from which the UI derives the device's color in list and charts.
 * @property radarAngleDegrees fixed direction in the radar; Bluetooth provides no real direction.
 * @property isStale `true` if the device is no longer seen.
 * @property isSelected `true` if the user selected this device.
 * @property history measurements within the history window.
 */
data class DeviceUiModel(
    val address: String,
    val title: String,
    val hasAdvertisedName: Boolean,
    val subtitle: String,
    val legendLabel: String,
    val rssi: Int,
    val quality: SignalQuality,
    val qualityLabel: String,
    val distanceMeters: Double,
    val colorSlot: Int,
    val radarAngleDegrees: Double,
    val isStale: Boolean,
    val isSelected: Boolean,
    val history: List<HistoryPoint>,
)

/**
 * One point of the history chart.
 *
 * @property ageMs age of the measurement relative to now.
 * @property rssi measured signal strength in dBm.
 */
data class HistoryPoint(val ageMs: Long, val rssi: Int)
