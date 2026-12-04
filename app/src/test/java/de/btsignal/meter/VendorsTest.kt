package de.btsignal.meter

import android.bluetooth.BluetoothClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VendorsTest {
    @Test
    fun manufacturerAndServiceLabels() {
        assertEquals("Apple · iPhone/iPad/Mac", Vendors.forManufacturer(0x004C, byteArrayOf(0x10, 0x05)))
        assertEquals("Apple · AirTag/Wo ist?", Vendors.forManufacturer(0x004C, byteArrayOf(0x12)))
        assertEquals("iBeacon", Vendors.forManufacturer(0x004C, byteArrayOf(0x02, 0x15)))
        assertEquals("Apple-Gerät", Vendors.forManufacturer(0x004C, null))
        assertEquals("Microsoft · Swift Pair", Vendors.forManufacturer(0x0006, byteArrayOf(0x03)))
        assertEquals("Samsung-Gerät", Vendors.forManufacturer(0x0075, byteArrayOf()))
        assertEquals("Hersteller 0x1234", Vendors.forManufacturer(0x1234, null))
        assertEquals("Tile-Tracker", Vendors.forService(0xFEED))
        assertNull(Vendors.forService(0x1800))
        assertEquals("Telefon", Vendors.fromDeviceClass(BluetoothClass.Device.Major.PHONE))
    }

    @Test
    fun filterHidesUnnamedAndWeak() {
        val s = DeviceStore()
        s.update("A", "Box", -60, null, Kind.BLE, 1000)
        s.update("B", null, -50, null, Kind.BLE, 1000, vendor = "Apple-Gerät")
        s.update("C", "Weit", -90, null, Kind.BLE, 1000)
        assertEquals("Apple-Gerät", s.get("B")!!.displayName)
        assertEquals(3, s.visible(1500).size)
        s.namedOnly = true
        assertEquals(listOf("A", "C"), s.visible(1500).map { it.address })
        s.minRssi = -80
        assertEquals(listOf("A"), s.visible(1500).map { it.address })
    }
}
