package de.btsignal.meter

import android.bluetooth.BluetoothClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class VendorsTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun loadDatabase() {
            // Unit-Tests laufen im Modulordner app/
            SigDatabase.load { name -> File("src/main/assets/sig/$name").inputStream() }
        }
    }

    @Test
    fun sigDatabaseIsComplete() {
        assertTrue(SigDatabase.companyCount > 3000)
        assertEquals("Apple, Inc.", SigDatabase.company(0x004C))
        assertEquals("Samsung Electronics Co. Ltd.", SigDatabase.company(0x0075))
        assertEquals("Heart Rate", SigDatabase.serviceName(0x180D))
        assertEquals("Tile, Inc.", SigDatabase.memberUuidOwner(0xFEED))
        assertEquals("Smartwatch", SigDatabase.appearance(0x00C2))
        assertEquals("Earbud", SigDatabase.appearance(0x0941))
        assertEquals("Watch", SigDatabase.appearance(0x00FF and 0xFFC0 or 0x3F)) // unbekannte Unterkategorie → Kategorie
        assertNull(SigDatabase.appearance(0x0000))
        assertTrue(SigDatabase.dataDate!!.matches(Regex("""\d{4}-\d{2}-\d{2}""")))
    }

    @Test
    fun shortCompanyNames() {
        assertEquals("Apple", SigDatabase.shortCompany("Apple, Inc."))
        assertEquals("Samsung Electronics", SigDatabase.shortCompany("Samsung Electronics Co. Ltd."))
        assertEquals("Google", SigDatabase.shortCompany("Google LLC"))
        assertEquals("Rosenberger Hochfrequenztechnik", SigDatabase.shortCompany("Rosenberger Hochfrequenztechnik GmbH & Co. KG"))
        assertEquals("Microsoft", SigDatabase.shortCompany("Microsoft"))
    }

    @Test
    fun manufacturerAndServiceLabels() {
        assertEquals("Apple · iPhone/iPad/Mac", Vendors.forManufacturer(0x004C, byteArrayOf(0x10, 0x05)))
        assertEquals("Apple · AirTag/Wo ist?", Vendors.forManufacturer(0x004C, byteArrayOf(0x12)))
        assertEquals("iBeacon", Vendors.forManufacturer(0x004C, byteArrayOf(0x02, 0x15)))
        assertEquals("Gerät von Apple", Vendors.forManufacturer(0x004C, null))
        assertEquals("Microsoft · Swift Pair", Vendors.forManufacturer(0x0006, byteArrayOf(0x03)))
        assertEquals("Gerät von Samsung Electronics", Vendors.forManufacturer(0x0075, byteArrayOf()))
        assertEquals("Gerät von Garmin International", Vendors.forManufacturer(0x0087, null))
        assertEquals("Hersteller 0xFFF0", Vendors.forManufacturer(0xFFF0, null))
        assertEquals("Tile-Tracker", Vendors.forService(0xFEED))
        assertEquals("Battery", Vendors.forService(0x180F))
        assertEquals("Dienst von GN Netcom", Vendors.forService(0xFEFF))
        assertEquals("Telefon", Vendors.fromDeviceClass(BluetoothClass.Device.Major.PHONE))
    }

    @Test
    fun appearanceFromRawAdvertising() {
        // Flags (02 01 06) + Appearance 0x00C2 (03 19 C2 00) + Name "Fx" (03 09 46 78)
        val raw = byteArrayOf(2, 1, 6, 3, 0x19, 0xC2.toByte(), 0x00, 3, 9, 0x46, 0x78, 0, 0)
        assertEquals(0x00C2, Vendors.parseAppearance(raw))
        assertNull(Vendors.parseAppearance(byteArrayOf(2, 1, 6)))
        assertNull(Vendors.parseAppearance(byteArrayOf(5, 0x19))) // abgeschnitten
        assertNull(Vendors.parseAppearance(null))
    }

    @Test
    fun identifyCombinesAppearanceAndManufacturer() {
        val garminWatch = Vendors.identify(0x0087, byteArrayOf(1, 2), emptyList(), 0x00C2)
        assertEquals("Smartwatch · Garmin International", garminWatch.label)
        assertEquals("Garmin International, Inc.", garminWatch.manufacturer)

        val apple = Vendors.identify(0x004C, byteArrayOf(0x07), emptyList(), 0x0941)
        assertEquals("Apple · AirPods/Beats", apple.label) // Sonderfall hat Vorrang
        assertEquals("Apple, Inc.", apple.manufacturer)

        val fastPair = Vendors.identify(null, null, listOf(0xFE2C), null)
        assertEquals("Google Fast Pair", fastPair.label)
        assertEquals("Google LLC", fastPair.manufacturer)

        val onlyAppearance = Vendors.identify(null, null, emptyList(), 0x0083)
        assertEquals("Laptop", onlyAppearance.label)

        val nothing = Vendors.identify(null, null, emptyList(), null)
        assertNull(nothing.label)
        assertNull(nothing.manufacturer)
    }

    @Test
    fun filterHidesUnnamedAndWeak() {
        val s = DeviceStore()
        s.update("A", "Box", -60, null, Kind.BLE, 1000)
        s.update("B", null, -50, null, Kind.BLE, 1000, vendor = "Gerät von Apple", manufacturer = "Apple, Inc.")
        s.update("C", "Weit", -90, null, Kind.BLE, 1000)
        assertEquals("Gerät von Apple", s.get("B")!!.displayName)
        assertEquals("Apple, Inc.", s.get("B")!!.manufacturer)
        assertEquals(3, s.visible(1500).size)
        s.namedOnly = true
        assertEquals(listOf("A", "C"), s.visible(1500).map { it.address })
        s.minRssi = -80
        assertEquals(listOf("A"), s.visible(1500).map { it.address })
    }
}
