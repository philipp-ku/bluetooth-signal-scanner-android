package de.btsignal.meter.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.btsignal.meter.data.assignednumbers.AssetAssignedNumbers
import de.btsignal.meter.data.scanner.AndroidSignalScanner
import de.btsignal.meter.data.settings.SharedPreferencesFilterStore
import de.btsignal.meter.data.time.ElapsedRealtimeClock
import de.btsignal.meter.domain.policy.TrackingPolicy
import de.btsignal.meter.domain.port.Clock
import de.btsignal.meter.domain.port.FilterSettingsStore
import de.btsignal.meter.domain.port.SignalScanner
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
import de.btsignal.meter.presentation.MainThreadRefreshScheduler
import de.btsignal.meter.presentation.ScanUiStateMapper
import de.btsignal.meter.presentation.ScanViewModel

/**
 * Composition root: creates and wires all dependencies (manual dependency injection).
 *
 * The only place where the presentation layer meets the data layer.
 *
 * @param context any context; only its application context is kept.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val trackingPolicy = TrackingPolicy()
    private val clock: Clock = ElapsedRealtimeClock()

    /** Bluetooth SIG tables; exposed so that they can be preloaded at startup. */
    val assignedNumbers = AssetAssignedNumbers(appContext)
    private val scanner: SignalScanner = AndroidSignalScanner(appContext, clock)
    private val filterStore: FilterSettingsStore = SharedPreferencesFilterStore(appContext)
    private val registry = DeviceRegistry(trackingPolicy)

    /** Shared by all scans, so that measurements end up in the same registry. */
    val recordAdvertisement = RecordAdvertisement(registry, IdentifyDevice(assignedNumbers))

    /** Creates the [ScanViewModel] with all its use cases. */
    val scanViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ScanViewModel(
                startScanning = StartScanning(scanner, recordAdvertisement),
                stopScanning = StopScanning(scanner),
                isScanningNow = IsScanning(scanner),
                setClassicDiscovery = SetClassicDiscovery(scanner),
                getDeviceOverview = GetDeviceOverview(registry, clock),
                clearDevices = ClearDevices(registry),
                loadFilter = LoadFilter(filterStore),
                saveFilter = SaveFilter(filterStore),
                uiStateMapper = ScanUiStateMapper(
                    resources = appContext.resources,
                    formatter = DeviceTextFormatter(appContext.resources),
                    clock = clock,
                    historyWindowMs = trackingPolicy.historyWindowMs,
                ),
                refreshScheduler = MainThreadRefreshScheduler(),
            )
        }
    }
}
