package de.btsignal.meter.domain

import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.DeviceIdentity
import de.btsignal.meter.domain.tracking.DeviceRegistry
import de.btsignal.meter.domain.usecase.GetDeviceOverview
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests filtering and sorting in [de.btsignal.meter.domain.usecase.GetDeviceOverview]. */
class GetDeviceOverviewTest {

    private val clock = FakeClock()
    private val registry = DeviceRegistry()
    private val getOverview = GetDeviceOverview(registry, clock)

    private fun record(address: String, rssi: Int, atMs: Long, name: String? = null) =
        registry.record(advertisement(address, rssi, atMs, name), DeviceIdentity.UNKNOWN)

    @Test
    fun `sorts active devices first, then by strength`() {
        record("weak", -80, 20_000)
        record("strong", -40, 20_000)
        record("staleButStrong", -30, 0)
        clock.nowMs = 20_500
        val overview = getOverview(DeviceFilter())
        assertEquals(listOf("strong", "weak", "staleButStrong"), overview.visibleDevices.map { it.address.value })
        assertEquals("strong", overview.strongestActive?.address?.value)
        assertEquals(2, overview.activeCount)
    }

    @Test
    fun `applies name and minimum signal filters`() {
        record("named", -60, 0, name = "Box")
        record("unnamed", -50, 0)
        record("far", -90, 0, name = "Far")
        clock.nowMs = 100

        val namedOnly = getOverview(DeviceFilter(namedOnly = true))
        assertEquals(listOf("named", "far"), namedOnly.visibleDevices.map { it.address.value })
        assertEquals(1, namedOnly.hiddenCount)

        val strongNamed = getOverview(DeviceFilter(namedOnly = true, minimumRssi = -80))
        assertEquals(listOf("named"), strongNamed.visibleDevices.map { it.address.value })
        assertEquals(3, strongNamed.trackedCount)
    }

    @Test
    fun `forgets devices that have been silent too long`() {
        record("gone", -60, 0)
        clock.nowMs = 61_000
        assertEquals(0, getOverview(DeviceFilter()).trackedCount)
    }
}
