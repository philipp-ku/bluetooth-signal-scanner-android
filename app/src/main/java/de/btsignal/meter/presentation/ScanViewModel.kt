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
import de.btsignal.meter.domain.usecase.LoadFilter
import de.btsignal.meter.domain.usecase.SaveFilter
import de.btsignal.meter.domain.usecase.SetClassicDiscovery
import de.btsignal.meter.domain.usecase.StartScanning
import de.btsignal.meter.domain.usecase.StopScanning

/** Steuert den Scan-Bildschirm: nimmt Nutzeraktionen entgegen und veröffentlicht den [ScanUiState]. */
class ScanViewModel(
    private val startScanning: StartScanning,
    private val stopScanning: StopScanning,
    private val setClassicDiscovery: SetClassicDiscovery,
    private val getDeviceOverview: GetDeviceOverview,
    private val clearDevices: ClearDevices,
    loadFilter: LoadFilter,
    private val saveFilter: SaveFilter,
    private val uiStateMapper: ScanUiStateMapper,
    private val refreshScheduler: RefreshScheduler,
) : ViewModel() {

    private val mutableUiState = MutableLiveData<ScanUiState>()
    val uiState: LiveData<ScanUiState> get() = mutableUiState

    private val mutableEvents = MutableLiveData<OneTimeEvent<ScanEvent>>()
    val events: LiveData<OneTimeEvent<ScanEvent>> get() = mutableEvents

    private var screen = ScreenModel(filter = loadFilter())
    private var resumeScanWhenVisible = false

    val isScanning: Boolean get() = screen.isScanning

    // --- Scan ---------------------------------------------------------------------------------

    /** Startet den Scan. Berechtigungen hat die Activity vorher eingeholt. */
    fun startScan() {
        when (val result = startScanning(::onScanProblem)) {
            is ScanStartResult.Started -> update(isScanning = true, status = ScanStatus.Scanning(result.warnings))
            is ScanStartResult.Failed -> onStartFailed(result.problem)
        }
    }

    fun stopScan() {
        stopScanning()
        update(isScanning = false, status = ScanStatus.Stopped)
    }

    fun onPermissionsDenied() = update(status = ScanStatus.Problem(ScanProblem.PermissionDenied))

    fun onBluetoothEnableDeclined() = update(status = ScanStatus.BluetoothEnableDeclined)

    private fun onStartFailed(problem: ScanProblem) {
        update(isScanning = false, status = ScanStatus.Problem(problem))
        if (problem == ScanProblem.BluetoothDisabled) {
            mutableEvents.value = OneTimeEvent(ScanEvent.REQUEST_ENABLE_BLUETOOTH)
        }
    }

    private fun onScanProblem(problem: ScanProblem) = update(status = ScanStatus.Problem(problem))

    // --- Sichtbarkeit ---------------------------------------------------------------------------

    /** Aktualisiert regelmäßig und setzt einen pausierten Scan fort. */
    fun onScreenVisible() {
        refreshScheduler.start(REFRESH_INTERVAL_MS, ::publish)
        if (resumeScanWhenVisible) {
            resumeScanWhenVisible = false
            startScan()
        }
    }

    /** Spart Akku: Scan pausieren, solange niemand hinsieht. */
    fun onScreenHidden() {
        refreshScheduler.stop()
        if (screen.isScanning) {
            stopScanning()
            screen = screen.copy(isScanning = false)
            resumeScanWhenVisible = true
        }
    }

    // --- Anzeige und Filter ------------------------------------------------------------------------

    fun onDeviceTapped(address: String?) {
        val tapped = address?.let(::DeviceAddress)
        update(selected = if (tapped == screen.selected) null else tapped)
    }

    fun onDisplayModeSelected(mode: DisplayMode) = update(displayMode = mode)

    fun onClassicDiscoveryToggled(enabled: Boolean) {
        setClassicDiscovery(enabled)
        update(classicDiscoveryEnabled = enabled)
    }

    fun onNamedOnlyToggled(namedOnly: Boolean) = changeFilter(screen.filter.copy(namedOnly = namedOnly))

    fun onMinimumRssiClicked() = changeFilter(screen.filter.withNextMinimumRssiStep())

    fun onClearClicked() {
        clearDevices()
        update(selected = null)
    }

    private fun changeFilter(filter: DeviceFilter) {
        saveFilter(filter)
        screen = screen.copy(filter = filter)
        publish()
    }

    // --- Zustand ----------------------------------------------------------------------------------

    private fun update(
        isScanning: Boolean = screen.isScanning,
        status: ScanStatus = screen.status,
        selected: DeviceAddress? = screen.selected,
        displayMode: DisplayMode = screen.displayMode,
        classicDiscoveryEnabled: Boolean = screen.classicDiscoveryEnabled,
    ) {
        screen = screen.copy(
            isScanning = isScanning,
            status = status,
            selected = selected,
            displayMode = displayMode,
            classicDiscoveryEnabled = classicDiscoveryEnabled,
        )
        publish()
    }

    /** Holt den aktuellen Gerätestand und veröffentlicht ihn. */
    fun publish() {
        val overview = getDeviceOverview(screen.filter)
        val selected = screen.selected
        if (selected != null && overview.find(selected) == null) screen = screen.copy(selected = null)
        mutableUiState.value = uiStateMapper.map(overview, screen)
    }

    override fun onCleared() {
        refreshScheduler.stop()
        stopScanning()
    }

    private companion object {
        const val REFRESH_INTERVAL_MS = 500L
    }
}
