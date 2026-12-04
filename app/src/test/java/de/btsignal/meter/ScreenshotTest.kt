package de.btsignal.meter

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.sin

/**
 * Startet die Activity mit simulierten Bluetooth-Messwerten und speichert Screenshots
 * nach app/build/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    private fun call(act: Activity, name: String, vararg args: Any?) {
        val m = act.javaClass.declaredMethods.first { it.name == name && it.parameterCount == args.size }
        m.isAccessible = true
        m.invoke(act, *args)
    }

    private fun shot(act: Activity, file: String) {
        shadowOf(Looper.getMainLooper()).idleFor(600, TimeUnit.MILLISECONDS)
        val root: View = act.window.decorView
        val w = 1080
        val h = 2340
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val dir = File(System.getProperty("shot.dir") ?: "build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, file)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun rendersMeasurements() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
        val bm = app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        shadowOf(bm.adapter).setEnabled(true)
        shadowOf(Looper.getMainLooper()).idleFor(65, TimeUnit.SECONDS)

        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val f = MainActivity::class.java.getDeclaredField("store").apply { isAccessible = true }
        val store = f.get(act) as DeviceStore
        val scannerField = MainActivity::class.java.getDeclaredField("scanner").apply { isAccessible = true }
        assertTrue("Scan sollte nach Start laufen", (scannerField.get(act) as BtScanner).isRunning)

        data class Fake(val name: String?, val addr: String, val base: Double, val amp: Double, val kind: Kind, val tx: Int?)
        val fakes = listOf(
            Fake("Galaxy Buds2", "4C:A1:61:0B:22:9F", -48.0, 5.0, Kind.BLE, null),
            Fake("Mi Smart Band 7", "E4:5F:01:AA:3C:11", -61.0, 6.0, Kind.BLE, -4),
            Fake("JBL Flip 5", "00:1A:7D:DA:71:13", -70.0, 4.0, Kind.CLASSIC, null),
            Fake("LE-Bose QC45", "AC:BF:71:22:10:4E", -66.0, 7.0, Kind.BLE, null),
            Fake(null, "5D:12:8A:F0:07:B3", -82.0, 5.0, Kind.BLE, null),
            Fake("[TV] Samsung 7 Series", "70:2A:D5:91:8C:20", -88.0, 4.0, Kind.BLE, 8),
            Fake("Tile", "D8:3A:DD:01:5E:77", -76.0, 6.0, Kind.BLE, -12),
        )
        val now = SystemClock.elapsedRealtime()
        for ((i, fk) in fakes.withIndex()) {
            var t = now - 60_000L
            while (t <= now) {
                if (fk.kind != Kind.CLASSIC || (t / 250) % 12 == 0L) {
                    val rssi = (fk.base + fk.amp * sin(t / 4000.0 + i) + ((t / 250 + i * 7) % 5 - 2)).toInt()
                    store.update(fk.addr, fk.name, rssi, fk.tx, fk.kind, t)
                }
                t += 250
            }
        }
        call(act, "refresh")
        assertEquals(7, store.sortedByStrength(now).size)
        shot(act, "1_verlauf.png")

        call(act, "toggleSelection", "E4:5F:01:AA:3C:11")
        shot(act, "2_auswahl.png")

        call(act, "toggleSelection", null as String?)
        call(act, "setRadar", true)
        call(act, "refresh")
        shot(act, "3_radar.png")
    }
}
