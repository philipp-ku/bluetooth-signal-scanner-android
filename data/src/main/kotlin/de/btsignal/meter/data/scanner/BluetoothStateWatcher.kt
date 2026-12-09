package de.btsignal.meter.data.scanner

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build

/**
 * Reports when Bluetooth is being switched off, so that a running scan does not keep pretending to work.
 *
 * @param context used to register the broadcast receiver.
 */
internal class BluetoothStateWatcher(private val context: Context) {
    private var onSwitchedOff: (() -> Unit)? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            if (state == BluetoothAdapter.STATE_TURNING_OFF || state == BluetoothAdapter.STATE_OFF) {
                onSwitchedOff?.invoke()
            }
        }
    }

    /** @param onSwitchedOff called on the main thread when Bluetooth turns off; [stop] unregisters. */
    fun start(onSwitchedOff: () -> Unit) {
        if (this.onSwitchedOff != null) return
        this.onSwitchedOff = onSwitchedOff
        val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        // Exported, because the broadcast is sent by the Bluetooth system service.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
    }

    /** Unregisters the receiver; safe to call when not started. */
    fun stop() {
        if (onSwitchedOff == null) return
        onSwitchedOff = null
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered; stopping must stay idempotent.
        }
    }
}
