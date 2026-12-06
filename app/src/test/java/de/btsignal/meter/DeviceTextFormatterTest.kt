package de.btsignal.meter

import de.btsignal.meter.domain.model.ClassicDeviceType
import de.btsignal.meter.domain.model.DeviceDescription
import de.btsignal.meter.domain.model.KnownProduct
import de.btsignal.meter.presentation.DeviceTextFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Tests the display texts of [DeviceTextFormatter] in both supported languages:
 * English (default resources) and German (`de` qualifier).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DeviceTextFormatterTest {

    private val resources = RuntimeEnvironment.getApplication().resources
    private val formatter = DeviceTextFormatter(resources)

    @Test
    fun `describes devices without name in English`() {
        assertEquals("Apple · AirTag/Find My", formatter.describe(DeviceDescription.Product(KnownProduct.APPLE_FIND_MY)))
        assertEquals(
            "Smartwatch · Garmin International",
            formatter.describe(DeviceDescription.Category("Smartwatch", "Garmin International")),
        )
        assertEquals("Laptop", formatter.describe(DeviceDescription.Category("Laptop", null)))
        assertEquals("Device by Samsung Electronics", formatter.describe(DeviceDescription.Company("Samsung Electronics")))
        assertEquals("Manufacturer 0xFFF0", formatter.describe(DeviceDescription.UnregisteredCompany(0xFFF0)))
        assertEquals("Battery", formatter.describe(DeviceDescription.StandardService("Battery")))
        assertEquals("Service by GN Netcom", formatter.describe(DeviceDescription.MemberService("GN Netcom")))
        assertEquals("Phone", formatter.describe(DeviceDescription.Classic(ClassicDeviceType.PHONE)))
    }

    @Test
    @Config(qualifiers = "de")
    fun `describes devices without name in German`() {
        assertEquals("Apple · AirTag/Wo ist?", formatter.describe(DeviceDescription.Product(KnownProduct.APPLE_FIND_MY)))
        assertEquals(
            "Smartwatch · Garmin International",
            formatter.describe(DeviceDescription.Category("Smartwatch", "Garmin International")),
        )
        assertEquals("Gerät von Samsung Electronics", formatter.describe(DeviceDescription.Company("Samsung Electronics")))
        assertEquals("Hersteller 0xFFF0", formatter.describe(DeviceDescription.UnregisteredCompany(0xFFF0)))
        assertEquals("Dienst von GN Netcom", formatter.describe(DeviceDescription.MemberService("GN Netcom")))
        assertEquals("Telefon", formatter.describe(DeviceDescription.Classic(ClassicDeviceType.PHONE)))
    }

    @Test
    fun `formats distances with English decimal separator`() {
        assertEquals("< 1 m", formatter.distance(0.4))
        assertEquals("~3.2 m", formatter.distance(3.16))
        assertEquals("~42 m", formatter.distance(42.0))
        assertEquals("> 100 m", formatter.distance(250.0))
    }

    @Test
    @Config(qualifiers = "de")
    fun `formats distances with German decimal separator`() {
        assertEquals("~3,2 m", formatter.distance(3.16))
    }

    @Test
    fun `uses plural forms for the number of measurements`() {
        assertEquals(" · 1 measurement", resources.getQuantityString(R.plurals.detail_measurements, 1, 1))
        assertEquals(" · 5 measurements", resources.getQuantityString(R.plurals.detail_measurements, 5, 5))
    }

    @Test
    @Config(qualifiers = "de")
    fun `uses German plural forms for the number of measurements`() {
        assertEquals(" · 1 Messung", resources.getQuantityString(R.plurals.detail_measurements, 1, 1))
        assertEquals(" · 5 Messungen", resources.getQuantityString(R.plurals.detail_measurements, 5, 5))
    }
}
