package de.btsignal.meter.domain.model

/**
 * A single measurement: one received Bluetooth LE advertising packet or one Bluetooth Classic discovery hit.
 *
 * @property address the sender's Bluetooth address.
 * @property transport the radio technology the packet was received on.
 * @property rssi received signal strength in dBm (typically between -100 and -30).
 * @property timestampMs reception time on a monotonic clock in milliseconds (see [de.btsignal.meter.domain.port.Clock]).
 * @property advertisedName the name the device broadcasts itself, if any.
 * @property txPowerDbm the transmit power the device advertises, if any; improves the distance estimate.
 * @property payload advertising content used to identify devices without a name.
 * @property classicDeviceType the major device class of a Bluetooth Classic device, if reported.
 */
data class Advertisement(
    val address: DeviceAddress,
    val transport: Transport,
    val rssi: Int,
    val timestampMs: Long,
    val advertisedName: String? = null,
    val txPowerDbm: Int? = null,
    val payload: AdvertisingPayload = AdvertisingPayload.EMPTY,
    val classicDeviceType: ClassicDeviceType? = null,
)

/**
 * The parts of a Bluetooth LE advertisement that help to identify a device.
 *
 * @property manufacturerData the first "Manufacturer Specific Data" structure, if present.
 * @property serviceUuids16 16-bit service UUIDs from the service UUID lists and service data structures.
 * @property appearance the GAP appearance value (AD type `0x19`): category in the upper 10 bits,
 * subcategory in the lower 6 bits.
 */
data class AdvertisingPayload(
    val manufacturerData: ManufacturerData? = null,
    val serviceUuids16: List<Int> = emptyList(),
    val appearance: Int? = null,
) {
    companion object {
        /** A payload without any identifying content. */
        val EMPTY = AdvertisingPayload()
    }
}

/**
 * "Manufacturer Specific Data" of an advertisement.
 *
 * @property companyId the company identifier assigned by the Bluetooth SIG, e.g. `0x004C` for Apple.
 * @param bytes the manufacturer-defined payload following the company identifier.
 */
class ManufacturerData(val companyId: Int, private val bytes: ByteArray) {

    /** The first payload byte, which Apple and Microsoft use as message type; `null` if the payload is empty. */
    val messageType: Int? get() = bytes.firstOrNull()?.toUByte()?.toInt()

    override fun equals(other: Any?): Boolean =
        other is ManufacturerData && companyId == other.companyId && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = 31 * companyId + bytes.contentHashCode()
}
