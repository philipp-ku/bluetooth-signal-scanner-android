package de.btsignal.meter.data.scanner

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.Build
import de.btsignal.meter.domain.model.LowEnergyScanFailure
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.port.Clock
import de.btsignal.meter.domain.port.ScanListener

/**
 * Continuous Bluetooth LE scan at the highest measurement rate. The caller checks permissions.
 *
 * @param adapter the device's Bluetooth adapter.
 * @param clock time base for the measurements.
 */
@SuppressLint("MissingPermission")
internal class LowEnergyScanner(private val adapter: BluetoothAdapter, private val clock: Clock) {
    private var listener: ScanListener? = null

    /** `true` between a successful [start] and [stop] or a scan failure. */
    var isRunning = false
        private set

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) = deliver(result)

        override fun onBatchScanResults(results: MutableList<ScanResult>) = results.forEach(::deliver)

        override fun onScanFailed(errorCode: Int) {
            isRunning = false
            listener?.onProblem(ScanProblem.LowEnergyScanFailed(failureOf(errorCode)))
        }
    }

    /**
     * Starts scanning without filters, so that every advertisement is reported.
     *
     * @param listener receives measurements and scan failures.
     * @return `false` if the device provides no Bluetooth LE scanner.
     * @throws SecurityException if a required permission is missing.
     */
    fun start(listener: ScanListener): Boolean {
        val scanner = adapter.bluetoothLeScanner ?: return false
        this.listener = listener
        scanner.startScan(null, scanSettings(), callback)
        isRunning = true
        return true
    }

    /** Stops scanning; safe to call when not running. */
    fun stop() {
        if (isRunning) {
            try {
                adapter.bluetoothLeScanner?.stopScan(callback)
            } catch (_: SecurityException) {
                // Permission revoked while scanning: the system stops the scan itself.
            } catch (_: IllegalStateException) {
                // Bluetooth was switched off meanwhile, so there is no scan left to stop.
            }
        }
        isRunning = false
        listener = null
    }

    private fun deliver(result: ScanResult) {
        listener?.onAdvertisement(ScanResultMapper.fromLowEnergy(result, clock.nowMs()))
    }

    /** Reports every advertisement immediately; also receives extended advertising where supported. */
    private fun scanSettings(): ScanSettings {
        val builder = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && adapter.isLeExtendedAdvertisingSupported) {
            builder.setLegacy(false).setPhy(ScanSettings.PHY_LE_ALL_SUPPORTED)
        }
        return builder.build()
    }

    private fun failureOf(errorCode: Int): LowEnergyScanFailure = when (errorCode) {
        ScanCallback.SCAN_FAILED_ALREADY_STARTED -> LowEnergyScanFailure.ALREADY_STARTED
        ScanCallback.SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> LowEnergyScanFailure.TOO_FREQUENT
        ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED -> LowEnergyScanFailure.UNSUPPORTED
        ScanCallback.SCAN_FAILED_INTERNAL_ERROR -> LowEnergyScanFailure.INTERNAL_ERROR
        else -> LowEnergyScanFailure.UNKNOWN
    }
}
