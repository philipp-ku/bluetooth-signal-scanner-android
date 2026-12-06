package de.btsignal.meter.data

import de.btsignal.meter.data.assignednumbers.AssetAssignedNumbers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the real Bluetooth SIG tables shipped with the app. */
class AssetAssignedNumbersTest {

    // Unit tests run with the module directory data/ as working directory
    private val numbers = AssetAssignedNumbers { fileName -> File("src/main/assets/sig/$fileName").inputStream() }

    @Test
    fun `contains the official tables`() {
        assertTrue(numbers.companyCount > 3000)
        assertEquals("Apple, Inc.", numbers.companyName(0x004C))
        assertEquals("Samsung Electronics Co. Ltd.", numbers.companyName(0x0075))
        assertEquals("Heart Rate", numbers.serviceName(0x180D))
        assertEquals("Tile, Inc.", numbers.memberUuidOwner(0xFEED))
    }

    @Test
    fun `resolves appearance with category fallback`() {
        assertEquals("Smartwatch", numbers.appearanceName(0x00C2))
        assertEquals("Earbud", numbers.appearanceName(0x0941))
        assertEquals("Watch", numbers.appearanceName(0x00FF))
        assertNull(numbers.appearanceName(0x0000))
        assertNull(numbers.appearanceName(0x0005))
    }

    @Test
    fun `source file names the data date`() {
        val source = File("src/main/assets/sig/SOURCE.txt").readText()
        assertTrue(Regex("""Retrieved: \d{4}-\d{2}-\d{2}""").containsMatchIn(source))
    }
}
