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

@RunWith(RobolectricTestRunner::class)
/** Tests the German display texts of [de.btsignal.meter.presentation.DeviceTextFormatter]. */
@Config(sdk = [35], qualifiers = "de")
class DeviceTextFormatterTest {

    private val formatter = DeviceTextFormatter(RuntimeEnvironment.getApplication().resources)

    @Test
    fun `describes devices without name`() {
        assertEquals("Apple · AirTag/Wo ist?", formatter.describe(DeviceDescription.Product(KnownProduct.APPLE_FIND_MY)))
        assertEquals("Smartwatch · Garmin International", formatter.describe(DeviceDescription.Category("Smartwatch", "Garmin International")))
        assertEquals("Laptop", formatter.describe(DeviceDescription.Category("Laptop", null)))
        assertEquals("Gerät von Samsung Electronics", formatter.describe(DeviceDescription.Company("Samsung Electronics")))
        assertEquals("Hersteller 0xFFF0", formatter.describe(DeviceDescription.UnregisteredCompany(0xFFF0)))
        assertEquals("Battery", formatter.describe(DeviceDescription.StandardService("Battery")))
        assertEquals("Dienst von GN Netcom", formatter.describe(DeviceDescription.MemberService("GN Netcom")))
        assertEquals("Telefon", formatter.describe(DeviceDescription.Classic(ClassicDeviceType.PHONE)))
    }

    @Test
    fun `formats distances`() {
        assertEquals("< 1 m", formatter.distance(0.4))
        assertEquals("~3,2 m", formatter.distance(3.16))
        assertEquals("~42 m", formatter.distance(42.0))
        assertEquals("> 100 m", formatter.distance(250.0))
    }
}
