package de.btsignal.meter.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult
import de.btsignal.meter.domain.usecase.ClearDevices
import de.btsignal.meter.domain.usecase.GetDeviceOverview
import de.btsignal.meter.domain.usecase.IsScanning
import de.btsignal.meter.domain.usecase.LoadFilter
import de.btsignal.meter.domain.usecase.SaveFilter
import de.btsignal.meter.domain.usecase.SetClassicDiscovery
import de.btsignal.meter.domain.usecase.StartScanning
import de.btsignal.meter.domain.usecase.StopScanning

/**
 * Controls the scan screen: receives user actions and publishes the [ScanUiState].
 *
 * @param refreshScheduler refreshes the display periodically while the screen is visible.
 */
// TooManyFunctions: one public function per user action on the screen.
// LongParameterList: manual DI, one use case per action, no framework to group them.
@Suppress("TooManyFunctions", "LongParameterList")
class ScanViewModel(
    private val startScanning: StartScanning,
    private val stopScanning: StopScanning,
    private val isScanningNow: IsScanning,
    private val setClassicDiscovery: SetClassicDiscovery,
    private val getDeviceOverview: GetDeviceOverview,
    private val clearDevices: ClearDevices,
    loadFilter: LoadFilter,
    private val saveFilter: SaveFilter,
    private val uiStateMapper: ScanUiStateMapper,
    private val refreshScheduler: RefreshScheduler,
) : ViewModel() {

    private val mutableUiState = MutableLiveData<ScanUiState>()

    /** The current display state. */
    val uiState: LiveData<ScanUiState> get() = mutableUiState

    private val mutableEvents = MutableLiveData<OneTimeEvent<ScanEvent>>()

    /** One-time requests to the activity. */
    val events: LiveData<OneTimeEvent<ScanEvent>> get() = mutableEvents

    private var screen = ScreenModel(filter = loadFilter())
    private var resumeScanWhenVisible = false

    /** `true` while scanning is running; read from the scanner, which owns this state. */
    val isScanning: Boolean get() = isScanningNow()

    // --- Scanning ------------------------------------------------------------------------------

    /** Starts scanning. The activity has requested the permissions beforehand. */
    fun startScan() {
        when (val result = startScanning(::onScanProblem, ::onScanStopped)) {
            is ScanStartResult.Started -> update(status = ScanStatus.Scanning(result.warnings))
            is ScanStartResult.Failed -> onStartFailed(result.problem)
        }
    }

    /** Stops scanning; recorded devices are kept. */
    fun stopScan() {
        stopScanning()
        update(status = ScanStatus.Stopped)
    }

    /** The user denied the Bluetooth permissions. */
    fun onPermissionsDenied() = update(status = ScanStatus.Problem(ScanProblem.PermissionDenied))

    /** The user declined to switch Bluetooth on. */
    fun onBluetoothEnableDeclined() = update(status = ScanStatus.BluetoothEnableDeclined)

    private fun onStartFailed(problem: ScanProblem) {
        update(status = ScanStatus.Problem(problem))
        if (problem == ScanProblem.BluetoothDisabled) {
            mutableEvents.value = OneTimeEvent(ScanEvent.REQUEST_ENABLE_BLUETOOTH)
        }
    }

    /** The scanner ended by itself; its state is already updated, so the display only has to follow. */
    private fun onScanStopped(problem: ScanProblem) = onStartFailed(problem)

    private fun onScanProblem(problem: ScanProblem) = update(status = ScanStatus.Problem(problem))

    // --- Visibility -----------------------------------------------------------------------------

    /** Starts the periodic refresh and resumes a paused scan. */
    fun onScreenVisible() {
        refreshScheduler.start(REFRESH_INTERVAL_MS, ::publish)
        if (resumeScanWhenVisible) {
            resumeScanWhenVisible = false
            startScan()
        }
    }

    /** Saves battery: pauses scanning while nobody is looking. */
    fun onScreenHidden() {
        refreshScheduler.stop()
        if (isScanning) {
            stopScanning()
            resumeScanWhenVisible = true
        }
    }

    // --- Display and filter ------------------------------------------------------------------------

    /**
     * Selects the tapped device, or deselects it if it was already selected.
     *
     * @param address the tapped device, or `null` for a tap outside any device.
     */
    fun onDeviceTapped(address: String?) {
        val tapped = address?.let(::DeviceAddress)
        update(selected = if (tapped == screen.selected) null else tapped)
    }

    /** Switches between history chart and radar. */
    fun onDisplayModeSelected(mode: DisplayMode) = update(displayMode = mode)

    /** Switches Bluetooth Classic discovery on or off. */
    fun onClassicDiscoveryToggled(enabled: Boolean) {
        setClassicDiscovery(enabled)
        update(classicDiscoveryEnabled = enabled)
    }

    /** Shows only devices with an advertised name, or all devices. */
    fun onNamedOnlyToggled(namedOnly: Boolean) = changeFilter(screen.filter.copy(namedOnly = namedOnly))

    /** Advances to the next minimum signal strength step. */
    fun onMinimumRssiClicked() = changeFilter(screen.filter.withNextMinimumRssiStep())

    /** Forgets all devices seen so far. */
    fun onClearClicked() {
        clearDevices()
        update(selected = null)
    }

    private fun changeFilter(filter: DeviceFilter) {
        saveFilter(filter)
        screen = screen.copy(filter = filter)
        publish()
    }

    // --- State ------------------------------------------------------------------------------------

    private fun update(
        status: ScanStatus = screen.status,
        selected: DeviceAddress? = screen.selected,
        displayMode: DisplayMode = screen.displayMode,
        classicDiscoveryEnabled: Boolean = screen.classicDiscoveryEnabled,
    ) {
        screen = screen.copy(
            status = status,
            selected = selected,
            displayMode = displayMode,
            classicDiscoveryEnabled = classicDiscoveryEnabled,
        )
        publish()
    }

    /** Fetches the current device state and publishes it; drops a selection whose device has disappeared. */
    fun publish() {
        val overview = getDeviceOverview(screen.filter)
        val selected = screen.selected
        if (selected != null && overview.find(selected) == null) screen = screen.copy(selected = null)
        mutableUiState.value = uiStateMapper.map(overview, screen, isScanning)
    }

    override fun onCleared() {
        refreshScheduler.stop()
        stopScanning()
    }

    private companion object {
        const val REFRESH_INTERVAL_MS = 500L
    }
}
