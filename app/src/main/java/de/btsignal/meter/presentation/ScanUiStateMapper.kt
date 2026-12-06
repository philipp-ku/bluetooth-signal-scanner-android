package de.btsignal.meter.presentation

import android.content.res.Resources
import de.btsignal.meter.R
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.DeviceOverview
import de.btsignal.meter.domain.model.DeviceSnapshot
import de.btsignal.meter.domain.model.LowEnergyScanFailure
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanWarning
import de.btsignal.meter.domain.port.Clock
import de.btsignal.meter.ui.theme.Palette

/**
 * Screen state as kept by the view model (not yet formatted).
 *
 * @property isScanning `true` while scanning is running.
 * @property status state of scanning.
 * @property filter the active device filter.
 * @property selected address of the selected device, if any.
 * @property displayMode the selected chart.
 * @property classicDiscoveryEnabled whether Bluetooth Classic discovery is switched on.
 */
data class ScreenModel(
    val isScanning: Boolean = false,
    val status: ScanStatus = ScanStatus.Idle,
    val filter: DeviceFilter = DeviceFilter(),
    val selected: DeviceAddress? = null,
    val displayMode: DisplayMode = DisplayMode.HISTORY,
    val classicDiscoveryEnabled: Boolean = true,
)

/**
 * Translates domain results and screen state into a display-ready [ScanUiState].
 *
 * @param resources source of the localized texts.
 * @param formatter phrases device information.
 * @param clock time base for the ages in the history.
 * @param historyWindowMs time span covered by the history chart.
 */
class ScanUiStateMapper(
    private val resources: Resources,
    private val formatter: DeviceTextFormatter,
    private val clock: Clock,
    private val historyWindowMs: Long,
) {
    /**
     * @param overview the current devices.
     * @param screen the current screen state.
     * @return the complete display state.
     */
    fun map(overview: DeviceOverview, screen: ScreenModel): ScanUiState {
        val nowMs = clock.nowMs()
        val selected = screen.selected?.let(overview::find)
        return ScanUiState(
            isScanning = screen.isScanning,
            status = status(screen.status),
            summary = summary(overview),
            selectionDetail = selected?.let(::selectionDetail),
            devices = overview.visibleDevices.map { device(it, nowMs, isSelected = it == selected) },
            historyWindowMs = historyWindowMs,
            displayMode = screen.displayMode,
            filter = filter(screen.filter),
            classicDiscoveryEnabled = screen.classicDiscoveryEnabled,
        )
    }

    private fun device(device: DeviceSnapshot, nowMs: Long, isSelected: Boolean) = DeviceUiModel(
        address = device.address.value,
        title = formatter.title(device),
        hasAdvertisedName = device.hasAdvertisedName,
        subtitle = formatter.subtitle(device, nowMs),
        legendLabel = formatter.legendLabel(device),
        rssi = device.smoothedRssi,
        quality = device.quality,
        qualityLabel = formatter.qualityLabel(device.quality, device.isStale),
        distanceMeters = device.estimatedDistanceMeters,
        color = Palette.deviceColor(device.discoveryIndex),
        radarAngleDegrees = device.discoveryIndex * GOLDEN_ANGLE_DEGREES + RADAR_START_ANGLE_DEGREES,
        isStale = device.isStale,
        isSelected = isSelected,
        history = device.history.map { HistoryPoint(ageMs = nowMs - it.timestampMs, rssi = it.rssi) },
    )

    private fun summary(overview: DeviceOverview): String = buildString {
        append(resources.getString(R.string.summary_counts, overview.activeCount, overview.visibleDevices.size))
        if (overview.hiddenCount > 0) append(resources.getString(R.string.summary_hidden, overview.hiddenCount))
        overview.strongestActive?.let {
            append(resources.getString(R.string.summary_strongest, formatter.title(it), it.smoothedRssi))
        }
    }

    private fun selectionDetail(device: DeviceSnapshot): String = buildString {
        append(
            resources.getString(
                R.string.detail_selection,
                formatter.title(device),
                device.smoothedRssi,
                device.minRssi,
                device.maxRssi,
                formatter.distance(device.estimatedDistanceMeters),
            ),
        )
        append(resources.getQuantityString(R.plurals.detail_measurements, device.sampleCount, device.sampleCount))
        device.txPowerDbm?.let { append(resources.getString(R.string.detail_tx_power, it)) }
        device.identity.manufacturer?.let { append(resources.getString(R.string.detail_manufacturer, it)) }
    }

    private fun filter(filter: DeviceFilter) = FilterUi(
        namedOnly = filter.namedOnly,
        minimumRssiLabel = filter.minimumRssi
            ?.let { resources.getString(R.string.filter_minimum_rssi, it) }
            ?: resources.getString(R.string.filter_minimum_rssi_all),
        minimumRssiActive = filter.minimumRssi != null,
    )

    private fun status(status: ScanStatus) = StatusUi(
        text = statusText(status),
        opensAppSettings = status == ScanStatus.Problem(ScanProblem.PermissionDenied),
    )

    private fun statusText(status: ScanStatus): String = when (status) {
        ScanStatus.Idle -> resources.getString(R.string.status_idle)
        ScanStatus.Stopped -> resources.getString(R.string.status_stopped)
        ScanStatus.BluetoothEnableDeclined -> resources.getString(R.string.problem_bluetooth_enable_declined)
        is ScanStatus.Scanning -> scanningText(status.warnings)
        is ScanStatus.Problem -> problemText(status.problem)
    }

    /** Shows the most important warning; without warnings the normal scanning status. */
    private fun scanningText(warnings: Set<ScanWarning>): String = resources.getString(
        when {
            ScanWarning.LOW_ENERGY_UNAVAILABLE in warnings -> R.string.warning_low_energy_unavailable
            ScanWarning.LOCATION_SERVICES_OFF in warnings -> R.string.warning_location_services_off
            ScanWarning.LOCATION_PERMISSION_MISSING in warnings -> R.string.warning_location_permission_missing
            else -> R.string.status_scanning
        },
    )

    private fun problemText(problem: ScanProblem): String = when (problem) {
        ScanProblem.BluetoothUnavailable -> resources.getString(R.string.problem_bluetooth_unavailable)
        ScanProblem.BluetoothDisabled -> resources.getString(R.string.problem_bluetooth_disabled)
        ScanProblem.PermissionDenied -> resources.getString(R.string.problem_permission_denied)
        ScanProblem.ClassicDiscoveryNotPermitted -> resources.getString(R.string.problem_classic_not_permitted)
        is ScanProblem.LowEnergyScanFailed ->
            resources.getString(R.string.problem_low_energy_failed, resources.getString(failureText(problem.reason)))
    }

    private fun failureText(reason: LowEnergyScanFailure) = when (reason) {
        LowEnergyScanFailure.ALREADY_STARTED -> R.string.le_failure_already_started
        LowEnergyScanFailure.TOO_FREQUENT -> R.string.le_failure_too_frequent
        LowEnergyScanFailure.UNSUPPORTED -> R.string.le_failure_unsupported
        LowEnergyScanFailure.INTERNAL_ERROR -> R.string.le_failure_internal_error
        LowEnergyScanFailure.UNKNOWN -> R.string.le_failure_unknown
    }

    private companion object {
        /** Golden angle: spreads consecutive devices evenly around the circle. */
        const val GOLDEN_ANGLE_DEGREES = 137.508
        /** The first device appears at the top. */
        const val RADAR_START_ANGLE_DEGREES = -90.0
    }
}
