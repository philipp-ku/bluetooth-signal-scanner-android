package de.btsignal.meter.domain

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.AdvertisingPayload
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.Transport
import de.btsignal.meter.domain.port.AssignedNumbers
import de.btsignal.meter.domain.port.Clock

/** Creates a measurement with sensible defaults for tests. */
fun advertisement(
    address: String,
    rssi: Int,
    timestampMs: Long,
    name: String? = null,
    transport: Transport = Transport.LOW_ENERGY,
    payload: AdvertisingPayload = AdvertisingPayload.EMPTY,
) = Advertisement(DeviceAddress(address), transport, rssi, timestampMs, advertisedName = name, payload = payload)

/** Clock whose time is set manually by the test. */
class FakeClock(var nowMs: Long = 0) : Clock {
    override fun nowMs(): Long = nowMs
}

/** Small excerpt of the real Bluetooth SIG data. */
object FakeAssignedNumbers : AssignedNumbers {
    private val companies = mapOf(0x004C to "Apple, Inc.", 0x0087 to "Garmin International, Inc.", 0x0075 to "Samsung Electronics Co. Ltd.")
    private val services = mapOf(0x180F to "Battery")
    private val members = mapOf(0xFE2C to "Google LLC", 0xFEFF to "GN Netcom")
    private val appearances = mapOf(0x00C0 to "Watch", 0x00C2 to "Smartwatch", 0x0083 to "Laptop")

    override fun companyName(companyId: Int) = companies[companyId]
    override fun serviceName(uuid16: Int) = services[uuid16]
    override fun memberUuidOwner(uuid16: Int) = members[uuid16]
    override fun appearanceName(appearance: Int) = appearances[appearance] ?: appearances[appearance and 0xFFC0]
}
