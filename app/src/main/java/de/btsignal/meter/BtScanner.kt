package de.btsignal.meter

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock

/**
 * Misst die Signalstärke (RSSI) von Geräten in der Nähe:
 *  - Bluetooth Low Energy über den BluetoothLeScanner (kontinuierlich, mehrere Messungen pro Sekunde)
 *  - klassisches Bluetooth über die Geräteerkennung (Discovery, ca. alle 12 s eine Runde)
 *
 * Alle Aufrufe erfolgen auf dem Main-Thread. Berechtigungen prüft die Activity vor start().
 */
@SuppressLint("MissingPermission")
class BtScanner(
    private val context: Context,
    private val store: DeviceStore,
    private val onStatus: (String) -> Unit,
) {
    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager?
    val adapter: BluetoothAdapter? get() = manager?.adapter

    var isRunning = false
        private set

    /** Klassische Discovery stört auf manchen Geräten den BLE-Scan etwas, daher abschaltbar. */
    var classicEnabled = true
        set(value) {
            field = value
            if (!isRunning) return
            try {
                if (value) adapter?.startDiscovery() else adapter?.cancelDiscovery()
            } catch (e: SecurityException) {
                onStatus("Keine Berechtigung für klassischen Scan")
            }
        }

    private var receiverRegistered = false
    private var leScanning = false

    private val leCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) = handle(result)

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach(::handle)
        }

        override fun onScanFailed(errorCode: Int) {
            leScanning = false
            val reason = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED -> "läuft bereits"
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "zu viele Scan-Starts – kurz warten"
                SCAN_FAILED_FEATURE_UNSUPPORTED -> "nicht unterstützt"
                SCAN_FAILED_INTERNAL_ERROR -> "interner Fehler"
                else -> "Code $errorCode"
            }
            onStatus("BLE-Scan fehlgeschlagen: $reason")
        }
    }

    private fun handle(r: ScanResult) {
        val tx: Int? = if (Build.VERSION.SDK_INT >= 26 && r.txPower != ScanResult.TX_POWER_NOT_PRESENT) {
            r.txPower
        } else {
            r.scanRecord?.txPowerLevel?.takeIf { it != Int.MIN_VALUE }
        }
        val name = r.scanRecord?.deviceName ?: safeName(r.device)
        val identity = Vendors.fromScanRecord(r.scanRecord)
        store.update(
            r.device.address, name, r.rssi, tx, Kind.BLE, SystemClock.elapsedRealtime(),
            vendor = identity?.label, manufacturer = identity?.manufacturer,
        )
    }

    private fun safeName(device: BluetoothDevice): String? =
        try {
            device.name
        } catch (e: SecurityException) {
            null
        }

    private val classicReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    if (device != null && rssi != Short.MIN_VALUE.toInt()) {
                        val name = intent.getStringExtra(BluetoothDevice.EXTRA_NAME) ?: safeName(device)
                        val btClass: BluetoothClass? = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_CLASS, BluetoothClass::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_CLASS)
                        }
                        store.update(
                            device.address, name, rssi, null, Kind.CLASSIC, SystemClock.elapsedRealtime(),
                            vendor = btClass?.let { Vendors.fromDeviceClass(it.majorDeviceClass) },
                        )
                    }
                }

                // Eine Discovery-Runde dauert ~12 s – danach sofort die nächste starten.
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> if (isRunning && classicEnabled) {
                    try {
                        adapter?.startDiscovery()
                    } catch (_: SecurityException) {
                    }
                }
            }
        }
    }

    /** @return true, wenn mindestens eine Scan-Art gestartet wurde. */
    fun start(): Boolean {
        if (isRunning) return true
        val a = adapter ?: run {
            onStatus("Dieses Gerät hat kein Bluetooth")
            return false
        }
        if (!a.isEnabled) {
            onStatus("Bluetooth ist ausgeschaltet")
            return false
        }
        try {
            val le = a.bluetoothLeScanner
            if (le != null) {
                val builder = ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .setReportDelay(0)
                    .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
                    .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
                    .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
                if (Build.VERSION.SDK_INT >= 26 && a.isLeExtendedAdvertisingSupported) {
                    builder.setLegacy(false).setPhy(ScanSettings.PHY_LE_ALL_SUPPORTED)
                }
                le.startScan(null, builder.build(), leCallback)
                leScanning = true
            }

            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(classicReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(classicReceiver, filter)
            }
            receiverRegistered = true
            if (classicEnabled) a.startDiscovery()
        } catch (e: SecurityException) {
            onStatus("Fehlende Berechtigung: ${e.message}")
            stop()
            return false
        }
        isRunning = true
        onStatus(if (leScanning) "Scanne …" else "Scanne (nur klassisch, kein BLE) …")
        return true
    }

    fun stop() {
        isRunning = false
        val a = adapter
        try {
            if (leScanning) a?.bluetoothLeScanner?.stopScan(leCallback)
        } catch (_: Exception) {
        }
        leScanning = false
        try {
            a?.cancelDiscovery()
        } catch (_: Exception) {
        }
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(classicReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
    }
}
