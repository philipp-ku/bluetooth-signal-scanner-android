package de.btsignal.meter

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.AdvertisingPayload
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.ManufacturerData
import de.btsignal.meter.domain.model.Transport
import de.btsignal.meter.presentation.DisplayMode
import de.btsignal.meter.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.sin

/**
 * Starts the real app (with the real SIG database) under Robolectric, feeds in simulated
 * measurements and saves screenshots to app/build/screenshots/, once per supported language.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    /** A device whose signal oscillates by [amplitude] around [baseRssi], plus some noise. */
    private class SimulatedDevice(
        val address: String,
        val name: String?,
        val baseRssi: Double,
        val amplitude: Double,
        val transport: Transport = Transport.LOW_ENERGY,
        val payload: AdvertisingPayload = AdvertisingPayload.EMPTY,
    )

    private val simulatedDevices = listOf(
        SimulatedDevice("4C:A1:61:0B:22:9F", "Galaxy Buds2", -48.0, 5.0),
        SimulatedDevice("E4:5F:01:AA:3C:11", "Mi Smart Band 7", -61.0, 6.0),
        SimulatedDevice("00:1A:7D:DA:71:13", "JBL Flip 5", -70.0, 4.0, Transport.CLASSIC),
        SimulatedDevice("AC:BF:71:22:10:4E", "LE-Bose QC45", -66.0, 7.0),
        SimulatedDevice("5D:12:8A:F0:07:B3", null, -82.0, 5.0, payload = AdvertisingPayload(ManufacturerData(0x004C, byteArrayOf(0x10)))),
        SimulatedDevice("6A:01:22:9C:44:D0", null, -58.0, 4.0, payload = AdvertisingPayload(serviceUuids16 = listOf(0xFE2C))),
        SimulatedDevice(
            "D2:44:19:7A:0E:61",
            null,
            -64.0,
            4.0,
            payload = AdvertisingPayload(ManufacturerData(0x0087, byteArrayOf(1)), appearance = 0x00C2),
        ),
        SimulatedDevice("D8:3A:DD:01:5E:77", "Tile", -76.0, 6.0),
        SimulatedDevice("F0:F0:11:22:33:44", null, -91.0, 3.0),
    )

    @Before
    fun grantPermissionsAndEnableBluetooth() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
        shadowOf((app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter).setEnabled(true)
        shadowOf(Looper.getMainLooper()).idleFor(65, TimeUnit.SECONDS)
    }

    @Test
    @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun rendersInEnglish() = rendersMeasurementsAndFilters(language = "en", namedOnlyLabel = "Named only")

    @Test
    @Config(qualifiers = "de-w360dp-h780dp-xxhdpi")
    fun rendersInGerman() = rendersMeasurementsAndFilters(language = "de", namedOnlyLabel = "Nur mit Namen")

    /**
     * @param language prefix of the screenshot files.
     * @param namedOnlyLabel expected label of the "named only" check box, proving the language is applied.
     */
    private fun rendersMeasurementsAndFilters(language: String, namedOnlyLabel: String) {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue("Scanning should be running after start", activity.viewModel.isScanning)

        feedLastMinute((activity.application as BtSignalApplication).container.recordAdvertisement::invoke)
        activity.viewModel.publish()
        val titles = activity.viewModel.uiState.value!!.devices.map { it.title }
        assertTrue(titles.containsAll(listOf("Apple · iPhone/iPad/Mac", "Google Fast Pair", "Smartwatch · Garmin International")))
        screenshot(activity, "${language}_1_history.png")

        activity.viewModel.onDeviceTapped("D2:44:19:7A:0E:61")
        assertTrue(
            activity.viewModel.uiState.value!!.selectionDetail!!.contains(
                activity.getString(R.string.detail_manufacturer, "Garmin International, Inc."),
            ),
        )
        screenshot(activity, "${language}_2_selection.png")

        activity.viewModel.onDeviceTapped(null)
        activity.viewModel.onDisplayModeSelected(DisplayMode.RADAR)
        screenshot(activity, "${language}_3_radar.png")

        // Filter via the real controls
        activity.viewModel.onDisplayModeSelected(DisplayMode.HISTORY)
        val views = allViews(activity.window.decorView)
        val namedOnly = views.filterIsInstance<CheckBox>().first { it.text == namedOnlyLabel }
        namedOnly.performClick()
        val chip = views.filterIsInstance<TextView>().first { it.text.startsWith("Signal") }
        repeat(2) { chip.performClick() }
        val state = activity.viewModel.uiState.value!!
        assertEquals("Signal ≥ -80 dBm", state.filter.minimumRssiLabel)
        assertTrue("Check mark must stay set", namedOnly.isChecked && state.filter.namedOnly)
        assertTrue(state.devices.isNotEmpty())
        assertTrue(state.devices.all { it.hasAdvertisedName && it.rssi >= -80 })
        screenshot(activity, "${language}_4_filter.png")
    }

    private fun feedLastMinute(record: (Advertisement) -> Unit) {
        val now = SystemClock.elapsedRealtime()
        simulatedDevices.forEachIndexed { index, device ->
            var t = now - 60_000L
            while (t <= now) {
                val isClassicRound = device.transport == Transport.LOW_ENERGY || (t / 250) % 12 == 0L
                if (isClassicRound) record(advertisementOf(device, index, t))
                t += 250
            }
        }
    }

    private fun advertisementOf(device: SimulatedDevice, index: Int, t: Long): Advertisement {
        val noise = (t / 250 + index * 7) % 5 - 2
        val rssi = (device.baseRssi + device.amplitude * sin(t / 4000.0 + index) + noise).toInt()
        return Advertisement(DeviceAddress(device.address), device.transport, rssi, t, device.name, payload = device.payload)
    }

    private fun allViews(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { allViews(view.getChildAt(it)) } else emptyList()

    private fun screenshot(activity: MainActivity, fileName: String) {
        shadowOf(Looper.getMainLooper()).idleFor(600, TimeUnit.MILLISECONDS)
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, WIDTH, HEIGHT)
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val dir = File(System.getProperty("shot.dir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, fileName).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val WIDTH = 1080
        const val HEIGHT = 2340
    }
}
