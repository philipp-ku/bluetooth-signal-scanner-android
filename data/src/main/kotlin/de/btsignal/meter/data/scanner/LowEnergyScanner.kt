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

/** Kontinuierlicher BLE-Scan mit höchster Messrate. Berechtigungen prüft der Aufrufer. */
@SuppressLint("MissingPermission")
internal class LowEnergyScanner(
    private val adapter: BluetoothAdapter,
    private val clock: Clock,
) {
    private var listener: ScanListener? = null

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
     * @return false, wenn das Gerät keinen BLE-Scanner bereitstellt.
     * @throws SecurityException bei fehlender Berechtigung.
     */
    fun start(listener: ScanListener): Boolean {
        val scanner = adapter.bluetoothLeScanner ?: return false
        this.listener = listener
        scanner.startScan(null, scanSettings(), callback)
        isRunning = true
        return true
    }

    fun stop() {
        if (isRunning) runCatching { adapter.bluetoothLeScanner?.stopScan(callback) }
        isRunning = false
        listener = null
    }

    private fun deliver(result: ScanResult) {
        listener?.onAdvertisement(ScanResultMapper.fromLowEnergy(result, clock.nowMs()))
    }

    private fun scanSettings(): ScanSettings {
        val builder = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
        if (Build.VERSION.SDK_INT >= 26 && adapter.isLeExtendedAdvertisingSupported) {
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
