package de.btsignal.meter.data

import de.btsignal.meter.data.scanner.AdvertisingData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

/** Tests parsing of raw advertising data in [de.btsignal.meter.data.scanner.AdvertisingData]. */
class AdvertisingDataTest {

    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun `reads appearance among other ad structures`() {
        // Flags (02 01 06) + Appearance 0x00C2 (03 19 C2 00) + Name "Fx" (03 09 46 78) + padding
        val raw = bytes(2, 1, 6, 3, 0x19, 0xC2, 0x00, 3, 9, 0x46, 0x78, 0, 0)
        assertEquals(0x00C2, AdvertisingData.appearance(raw))
    }

    @Test
    fun `missing or truncated appearance yields null`() {
        assertNull(AdvertisingData.appearance(bytes(2, 1, 6)))
        assertNull(AdvertisingData.appearance(bytes(5, 0x19)))
        assertNull(AdvertisingData.appearance(null))
    }

    @Test
    fun `converts base uuids to their 16 bit form`() {
        assertEquals(0xFE2C, AdvertisingData.shortUuid(UUID.fromString("0000fe2c-0000-1000-8000-00805f9b34fb")))
        assertNull(AdvertisingData.shortUuid(UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")))
    }
}
