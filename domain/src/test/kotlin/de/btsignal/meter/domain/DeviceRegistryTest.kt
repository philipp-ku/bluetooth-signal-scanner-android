package de.btsignal.meter.domain

import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.DeviceDescription
import de.btsignal.meter.domain.model.DeviceIdentity
import de.btsignal.meter.domain.model.Transport
import de.btsignal.meter.domain.policy.TrackingPolicy
import de.btsignal.meter.domain.tracking.DeviceRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests history, retention and smoothing in [de.btsignal.meter.domain.tracking.DeviceRegistry]. */
class DeviceRegistryTest {

    private val registry = DeviceRegistry(TrackingPolicy())

    @Test
    fun `smoothes rssi over the last five samples and keeps min and max`() {
        listOf(-50, -52, -48, -60, -40, -50).forEachIndexed { i, rssi ->
            registry.record(advertisement("A", rssi, 1000L + i), DeviceIdentity.UNKNOWN)
        }
        val device = registry.snapshots(2000).single()
        assertEquals(-50, device.smoothedRssi)
        assertEquals(-60, device.minRssi)
        assertEquals(-40, device.maxRssi)
        assertEquals(6, device.sampleCount)
    }

    @Test
    fun `merges names transports and identity from several advertisements`() {
        val identity = DeviceIdentity(DeviceDescription.Company("Apple"), "Apple, Inc.")
        registry.record(advertisement("B", -90, 1000, transport = Transport.CLASSIC), identity)
        registry.record(advertisement("B", -88, 2000, name = "Box"), DeviceIdentity.UNKNOWN)
        val device = registry.snapshots(2000).single()
        assertEquals("Box", device.advertisedName)
        assertEquals(setOf(Transport.CLASSIC, Transport.LOW_ENERGY), device.transports)
        assertEquals(identity, device.identity)
    }

    @Test
    fun `assigns discovery indices in order of first sight`() {
        registry.record(advertisement("X", -70, 0), DeviceIdentity.UNKNOWN)
        registry.record(advertisement("Y", -70, 0), DeviceIdentity.UNKNOWN)
        registry.record(advertisement("X", -70, 1), DeviceIdentity.UNKNOWN)
        val indices = registry.snapshots(1).associate { it.address to it.discoveryIndex }
        assertEquals(mapOf(DeviceAddress("X") to 0, DeviceAddress("Y") to 1), indices)
    }

    @Test
    fun `marks stale devices, trims history and forgets silent devices`() {
        registry.record(advertisement("Old", -60, 0), DeviceIdentity.UNKNOWN)
        registry.record(advertisement("New", -60, 5_000), DeviceIdentity.UNKNOWN)
        registry.record(advertisement("New", -60, 50_000), DeviceIdentity.UNKNOWN)

        assertTrue(registry.snapshots(20_000).first { it.address.value == "Old" }.isStale)
        assertFalse(registry.snapshots(55_000).first { it.address.value == "New" }.isStale)

        registry.removeExpired(70_000)
        val remaining = registry.snapshots(70_000)
        assertEquals(listOf("New"), remaining.map { it.address.value })
        assertEquals(listOf(50_000L), remaining.single().history.map { it.timestampMs })
    }

    @Test
    fun `clear forgets everything and restarts numbering`() {
        registry.record(advertisement("A", -70, 0), DeviceIdentity.UNKNOWN)
        registry.clear()
        registry.record(advertisement("B", -70, 0), DeviceIdentity.UNKNOWN)
        assertEquals(0, registry.snapshots(0).single().discoveryIndex)
    }
}
