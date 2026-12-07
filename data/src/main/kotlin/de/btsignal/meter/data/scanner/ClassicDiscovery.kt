package de.btsignal.meter.data.scanner

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Parcelable
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.port.Clock
import de.btsignal.meter.domain.port.ScanListener

/**
 * Bluetooth Classic device discovery. One discovery round takes about 12 s;
 * while scanning is running, the next round starts immediately afterwards.
 *
 * @param context used to register the broadcast receiver.
 * @param adapter the device's Bluetooth adapter.
 * @param clock time base for the measurements.
 */
@SuppressLint("MissingPermission")
internal class ClassicDiscovery(private val context: Context, private val adapter: BluetoothAdapter, private val clock: Clock) {
    private var listener: ScanListener? = null
    private var isRunning = false

    /** Whether discovery rounds are run; can be changed while scanning. */
    var enabled = true
        set(value) {
            field = value
            if (isRunning) applyEnabledState()
        }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> deliver(intent)
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> if (isRunning && enabled) applyEnabledState()
            }
        }
    }

    /**
     * @param listener receives the discovered devices.
     * @throws SecurityException if a required permission is missing.
     */
    fun start(listener: ScanListener) {
        this.listener = listener
        registerReceiver()
        isRunning = true
        if (enabled) adapter.startDiscovery()
    }

    /** Cancels discovery and unregisters the receiver; safe to call when not running. */
    fun stop() {
        if (!isRunning) return
        isRunning = false
        try {
            adapter.cancelDiscovery()
        } catch (_: SecurityException) {
            // Permission revoked while scanning: discovery ends on its own, nothing left to cancel.
        }
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            // Receiver was never registered or is already gone; stopping must stay idempotent.
        }
        listener = null
    }

    private fun applyEnabledState() {
        try {
            if (enabled) adapter.startDiscovery() else adapter.cancelDiscovery()
        } catch (_: SecurityException) {
            listener?.onProblem(ScanProblem.ClassicDiscoveryNotPermitted)
        }
    }

    /** Exported, because the broadcasts are sent by the Bluetooth system service. */
    private fun registerReceiver() {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
    }

    private fun deliver(intent: Intent) {
        val device = intent.parcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
        val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, RSSI_MISSING)
        if (rssi == RSSI_MISSING) return
        val advertisement = ScanResultMapper.fromClassic(
            device = device,
            rssi = rssi.toInt(),
            name = intent.getStringExtra(BluetoothDevice.EXTRA_NAME),
            deviceClass = intent.parcelableExtra<BluetoothClass>(BluetoothDevice.EXTRA_CLASS),
            timestampMs = clock.nowMs(),
        )
        listener?.onAdvertisement(advertisement)
    }

    /** Type-safe variant on Android 13+, deprecated variant on older versions. */
    private inline fun <reified T : Parcelable> Intent.parcelableExtra(key: String): T? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(key)
        }

    private companion object {
        const val RSSI_MISSING = Short.MIN_VALUE
    }
}
