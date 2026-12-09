package de.btsignal.meter

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import de.btsignal.meter.data.scanner.AndroidSignalScanner
import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.ScanProblem
import de.btsignal.meter.domain.model.ScanStartResult
import de.btsignal.meter.domain.port.ScanListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Tests how [AndroidSignalScanner] follows the state of the Bluetooth adapter. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidSignalScannerTest {

    private val application = RuntimeEnvironment.getApplication()
    private val scanner = AndroidSignalScanner(application) { 0L }
    private val stopped = mutableListOf<ScanProblem>()
    private val degraded = mutableListOf<ScanProblem>()

    private val listener = object : ScanListener {
        override fun onAdvertisement(advertisement: Advertisement) = Unit
        override fun onProblem(problem: ScanProblem) {
            degraded += problem
        }
        override fun onStopped(problem: ScanProblem) {
            stopped += problem
        }
    }

    private fun enableBluetooth() {
        @Suppress("DEPRECATION")
        shadowOf(BluetoothAdapter.getDefaultAdapter()).setEnabled(true)
    }

    private fun grantPermissions() = shadowOf(application).grantPermissions(
        android.Manifest.permission.BLUETOOTH_SCAN,
        android.Manifest.permission.BLUETOOTH_CONNECT,
        android.Manifest.permission.ACCESS_FINE_LOCATION,
    )

    private fun broadcastState(state: Int) {
        application.sendBroadcast(
            Intent(BluetoothAdapter.ACTION_STATE_CHANGED).putExtra(BluetoothAdapter.EXTRA_STATE, state),
        )
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun `switching bluetooth off while scanning stops the scanner and reports it`() {
        grantPermissions()
        enableBluetooth()
        val result = scanner.start(listener)
        assertTrue("start result: $result", result is ScanStartResult.Started)
        assertTrue(scanner.isScanning)

        broadcastState(BluetoothAdapter.STATE_TURNING_OFF)

        assertFalse(scanner.isScanning)
        assertEquals(listOf<ScanProblem>(ScanProblem.BluetoothDisabled), stopped)
        assertTrue(degraded.isEmpty())
    }

    @Test
    fun `state changes after stopping are ignored`() {
        grantPermissions()
        enableBluetooth()
        scanner.start(listener)
        scanner.stop()

        broadcastState(BluetoothAdapter.STATE_OFF)

        assertTrue(stopped.isEmpty())
    }
}
