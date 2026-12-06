package de.btsignal.meter.domain

import de.btsignal.meter.domain.model.AdvertisingPayload
import de.btsignal.meter.domain.model.ClassicDeviceType
import de.btsignal.meter.domain.model.DeviceDescription
import de.btsignal.meter.domain.model.KnownProduct
import de.btsignal.meter.domain.model.ManufacturerData
import de.btsignal.meter.domain.usecase.IdentifyDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests device identification in [de.btsignal.meter.domain.usecase.IdentifyDevice]. */
class IdentifyDeviceTest {

    private val identify = IdentifyDevice(FakeAssignedNumbers)

    private fun identityOf(payload: AdvertisingPayload) = identify(advertisement("A", -60, 0, payload = payload))

    private fun manufacturer(companyId: Int, vararg bytes: Int) = ManufacturerData(companyId, ByteArray(bytes.size) { bytes[it].toByte() })

    @Test
    fun `known product wins over category`() {
        val identity = identityOf(AdvertisingPayload(manufacturer(0x004C, 0x07), appearance = 0x00C2))
        assertEquals(DeviceDescription.Product(KnownProduct.APPLE_AIRPODS), identity.description)
        assertEquals("Apple, Inc.", identity.manufacturer)
    }

    @Test
    fun `combines appearance category with shortened company`() {
        val identity = identityOf(AdvertisingPayload(manufacturer(0x0087, 1), appearance = 0x00C2))
        assertEquals(DeviceDescription.Category("Smartwatch", "Garmin International"), identity.description)
        assertEquals("Garmin International, Inc.", identity.manufacturer)
    }

    @Test
    fun `unknown subcategory falls back to category`() {
        val identity = identityOf(AdvertisingPayload(appearance = 0x00FF))
        assertEquals(DeviceDescription.Category("Watch", null), identity.description)
    }

    @Test
    fun `describes registered and unregistered companies`() {
        assertEquals(DeviceDescription.Company("Samsung Electronics"), identityOf(AdvertisingPayload(manufacturer(0x0075))).description)
        assertEquals(DeviceDescription.UnregisteredCompany(0xFFF0), identityOf(AdvertisingPayload(manufacturer(0xFFF0))).description)
    }

    @Test
    fun `microsoft and apple message types`() {
        assertEquals(
            DeviceDescription.Product(KnownProduct.MICROSOFT_SWIFT_PAIR),
            identityOf(AdvertisingPayload(manufacturer(0x0006, 0x03))).description,
        )
        assertEquals(
            DeviceDescription.Product(KnownProduct.APPLE_FIND_MY),
            identityOf(AdvertisingPayload(manufacturer(0x004C, 0x12))).description,
        )
        assertEquals(DeviceDescription.Company("Apple"), identityOf(AdvertisingPayload(manufacturer(0x004C, 0x77))).description)
    }

    @Test
    fun `services identify devices without manufacturer data`() {
        val fastPair = identityOf(AdvertisingPayload(serviceUuids16 = listOf(0xFE2C)))
        assertEquals(DeviceDescription.Product(KnownProduct.GOOGLE_FAST_PAIR), fastPair.description)
        assertEquals("Google LLC", fastPair.manufacturer)
        assertEquals(
            DeviceDescription.StandardService("Battery"),
            identityOf(AdvertisingPayload(serviceUuids16 = listOf(0x180F))).description,
        )
        assertEquals(
            DeviceDescription.MemberService("GN Netcom"),
            identityOf(AdvertisingPayload(serviceUuids16 = listOf(0xFEFF))).description,
        )
    }

    @Test
    fun `classic device class and empty payload`() {
        val classic = identify(advertisement("C", -60, 0).copy(classicDeviceType = ClassicDeviceType.PHONE))
        assertEquals(DeviceDescription.Classic(ClassicDeviceType.PHONE), classic.description)
        assertNull(identityOf(AdvertisingPayload.EMPTY).description)
    }
}
