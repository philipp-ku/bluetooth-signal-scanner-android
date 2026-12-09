package de.btsignal.meter

import de.btsignal.meter.R
import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.LowEnergyScanFailure
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult
import de.btsignal.meter.domain.model.ScanWarning
import de.btsignal.meter.domain.model.Transport
import de.btsignal.meter.domain.port.AssignedNumbers
import de.btsignal.meter.domain.tracking.DeviceRegistry
import de.btsignal.meter.domain.usecase.ClearDevices
import de.btsignal.meter.domain.usecase.GetDeviceOverview
import de.btsignal.meter.domain.usecase.IdentifyDevice
import de.btsignal.meter.domain.usecase.IsScanning
import de.btsignal.meter.domain.usecase.LoadFilter
import de.btsignal.meter.domain.usecase.RecordAdvertisement
import de.btsignal.meter.domain.usecase.SaveFilter
import de.btsignal.meter.domain.usecase.SetClassicDiscovery
import de.btsignal.meter.domain.usecase.StartScanning
import de.btsignal.meter.domain.usecase.StopScanning
import de.btsignal.meter.presentation.DeviceTextFormatter
import de.btsignal.meter.presentation.DisplayMode
import de.btsignal.meter.presentation.ScanEvent
import de.btsignal.meter.presentation.ScanUiStateMapper
import de.btsignal.meter.presentation.ScanViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Tests [de.btsignal.meter.presentation.ScanViewModel] with real use cases and fake adapters.
 * Runs with the default (English) resources.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanViewModelTest {

    private object NoAssignedNumbers : AssignedNumbers {
        override fun companyName(companyId: Int): String? = null
        override fun serviceName(uuid16: Int): String? = null
        override fun memberUuidOwner(uuid16: Int): String? = null
        override fun appearanceName(appearance: Int): String? = null
    }

    private var nowMs = 1_000L
    private val scanner = FakeScanner()
    private val filterStore = InMemoryFilterStore()
    private val scheduler = ManualRefreshScheduler()
    private val registry = DeviceRegistry()
    private val resources = RuntimeEnvironment.getApplication().resources
    private val clock = { nowMs }

    private val viewModel by lazy {
        ScanViewModel(
            startScanning = StartScanning(scanner, RecordAdvertisement(registry, IdentifyDevice(NoAssignedNumbers))),
            stopScanning = StopScanning(scanner),
            isScanningNow = IsScanning(scanner),
            setClassicDiscovery = SetClassicDiscovery(scanner),
            getDeviceOverview = GetDeviceOverview(registry, clock),
            clearDevices = ClearDevices(registry),
            loadFilter = LoadFilter(filterStore),
            saveFilter = SaveFilter(filterStore),
            uiStateMapper = ScanUiStateMapper(resources, DeviceTextFormatter(resources), clock, historyWindowMs = 60_000),
            refreshScheduler = scheduler,
        )
    }

    private val state get() = viewModel.uiState.value!!

    private fun emit(address: String, rssi: Int, name: String? = null) =
        scanner.emit(Advertisement(DeviceAddress(address), Transport.LOW_ENERGY, rssi, nowMs, advertisedName = name))

    @Test
    fun `start shows scanning state and recorded devices`() {
        viewModel.startScan()
        emit("AA", -50, name = "Box")
        emit("BB", -70)
        viewModel.publish()

        assertTrue(state.isScanning)
        assertEquals("Scanning …", state.status.text)
        assertEquals(listOf("Box", "Unknown device"), state.devices.map { it.title })
        assertEquals("2 active · 2 shown · strongest: Box (-50 dBm)", state.summary)
    }

    @Test
    fun `warnings and problems become status texts`() {
        scanner.startResult = ScanStartResult.Started(setOf(ScanWarning.LOCATION_SERVICES_OFF))
        viewModel.startScan()
        assertTrue(state.status.text.contains("location is off"))

        scanner.fail(ScanProblem.ClassicDiscoveryNotPermitted)
        assertEquals("No permission for Classic scanning", state.status.text)

        viewModel.onPermissionsDenied()
        assertTrue(state.status.opensAppSettings)
    }

    @Test
    fun `disabled bluetooth asks the activity once to enable it`() {
        scanner.startResult = ScanStartResult.Failed(ScanProblem.BluetoothDisabled)
        viewModel.startScan()
        assertFalse(state.isScanning)
        val event = viewModel.events.value!!
        assertEquals(ScanEvent.REQUEST_ENABLE_BLUETOOTH, event.consume())
        assertNull(event.consume())
    }

    @Test
    fun `bluetooth switched off while scanning stops scanning and offers to enable it`() {
        viewModel.startScan()
        scanner.stopBy(ScanProblem.BluetoothDisabled)

        assertFalse(state.isScanning)
        assertFalse(viewModel.isScanning)
        assertEquals(resources.getString(R.string.problem_bluetooth_disabled), state.status.text)
        assertEquals(ScanEvent.REQUEST_ENABLE_BLUETOOTH, viewModel.events.value!!.consume())
    }

    @Test
    fun `low energy failure ends scanning and start restarts the scanner`() {
        viewModel.startScan()
        scanner.stopBy(ScanProblem.LowEnergyScanFailed(LowEnergyScanFailure.INTERNAL_ERROR))
        assertFalse(state.isScanning)

        viewModel.startScan()
        assertTrue(state.isScanning)
        assertEquals(2, scanner.startCount)
    }

    @Test
    fun `degradation keeps scanning`() {
        viewModel.startScan()
        scanner.fail(ScanProblem.ClassicDiscoveryNotPermitted)
        assertTrue(state.isScanning)
    }

    @Test
    fun `pauses scanning while hidden and resumes when visible again`() {
        viewModel.onScreenVisible()
        viewModel.startScan()
        viewModel.onScreenHidden()
        assertFalse(scanner.isScanning)
        assertFalse(scheduler.running)

        viewModel.onScreenVisible()
        assertTrue(scanner.isScanning)
        assertTrue(scheduler.running)
    }

    @Test
    fun `filters are applied and persisted`() {
        viewModel.startScan()
        emit("AA", -50, name = "Box")
        emit("BB", -60)
        emit("CC", -85, name = "Far")

        viewModel.onNamedOnlyToggled(true)
        assertEquals(listOf("AA", "CC"), state.devices.map { it.address })
        repeat(2) { viewModel.onMinimumRssiClicked() }
        assertEquals(listOf("AA"), state.devices.map { it.address })
        assertEquals("Signal ≥ -80 dBm", state.filter.minimumRssiLabel)
        assertEquals(DeviceFilter(namedOnly = true, minimumRssi = -80), filterStore.stored)
        assertTrue(state.summary.contains("2 filtered out"))
    }

    @Test
    fun `selecting toggles and is cleared when the device disappears`() {
        viewModel.startScan()
        emit("AA", -50, name = "Box")
        viewModel.onDeviceTapped("AA")
        assertTrue(state.devices.single().isSelected)
        assertTrue(state.selectionDetail!!.startsWith("▶ Box: now -50 dBm"))
        assertTrue(state.selectionDetail!!.endsWith(" · 1 measurement"))

        viewModel.onDeviceTapped("AA")
        assertNull(state.selectionDetail)

        viewModel.onDeviceTapped("AA")
        viewModel.onClearClicked()
        assertTrue(state.devices.isEmpty())
        assertNull(state.selectionDetail)
    }

    @Test
    fun `display mode and classic discovery are forwarded`() {
        viewModel.onDisplayModeSelected(DisplayMode.RADAR)
        assertEquals(DisplayMode.RADAR, state.displayMode)
        viewModel.onClassicDiscoveryToggled(false)
        assertFalse(scanner.classicDiscoveryEnabled)
        assertFalse(state.classicDiscoveryEnabled)
    }
}
