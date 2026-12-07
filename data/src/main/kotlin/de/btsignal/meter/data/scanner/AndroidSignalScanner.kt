package de.btsignal.meter.data.scanner

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult
import de.btsignal.meter.domain.model.ScanWarning
import de.btsignal.meter.domain.port.Clock
import de.btsignal.meter.domain.port.ScanListener
import de.btsignal.meter.domain.port.SignalScanner

/**
 * [SignalScanner] combining Bluetooth LE scanning and Bluetooth Classic discovery of the Android Bluetooth adapter.
 *
 * @param context any context; only its application context is kept.
 * @param clock time base for the measurements.
 */
class AndroidSignalScanner(context: Context, clock: Clock) : SignalScanner {

    private val appContext = context.applicationContext
    private val adapter = (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager?)?.adapter
    private val lowEnergy = adapter?.let { LowEnergyScanner(it, clock) }
    private val classic = adapter?.let { ClassicDiscovery(appContext, it, clock) }

    override var isScanning = false
        private set

    override var classicDiscoveryEnabled = true
        set(value) {
            field = value
            classic?.enabled = value
        }

    override fun start(listener: ScanListener): ScanStartResult {
        if (isScanning) return ScanStartResult.Started(currentWarnings(lowEnergyActive = lowEnergy?.isRunning == true))
        val adapter = adapter ?: return ScanStartResult.Failed(ScanProblem.BluetoothUnavailable)
        if (!adapter.isEnabled) return ScanStartResult.Failed(ScanProblem.BluetoothDisabled)
        return try {
            val lowEnergyActive = lowEnergy?.start(listener) == true
            classic?.start(listener)
            isScanning = true
            ScanStartResult.Started(currentWarnings(lowEnergyActive))
        } catch (_: SecurityException) {
            stop()
            ScanStartResult.Failed(ScanProblem.PermissionDenied)
        }
    }

    override fun stop() {
        lowEnergy?.stop()
        classic?.stop()
        isScanning = false
    }

    /** Limitations that reduce or prevent results although scanning has started. */
    private fun currentWarnings(lowEnergyActive: Boolean): Set<ScanWarning> = buildSet {
        if (!lowEnergyActive) add(ScanWarning.LOW_ENERGY_UNAVAILABLE)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !isLocationServiceEnabled()) add(ScanWarning.LOCATION_SERVICES_OFF)
        if (!hasFineLocationPermission()) add(ScanWarning.LOCATION_PERMISSION_MISSING)
    }

    private fun hasFineLocationPermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Up to Android 11, scans deliver no results while location services are switched off. */
    private fun isLocationServiceEnabled(): Boolean {
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }
}
