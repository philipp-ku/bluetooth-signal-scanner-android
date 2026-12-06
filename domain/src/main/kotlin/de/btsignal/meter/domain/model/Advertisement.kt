package de.btsignal.meter.domain.model

/** Eine einzelne Messung: ein empfangenes BLE-Advertising-Paket oder ein Treffer der klassischen Discovery. */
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

/** Die für die Identifikation relevanten Inhalte eines BLE-Advertisings. */
data class AdvertisingPayload(
    val manufacturerData: ManufacturerData? = null,
    val serviceUuids16: List<Int> = emptyList(),
    /** Appearance-Wert (AD-Typ 0x19): Kategorie (10 Bit) und Unterkategorie (6 Bit). */
    val appearance: Int? = null,
) {
    companion object {
        val EMPTY = AdvertisingPayload()
    }
}

/** Manufacturer Specific Data: Company-ID der Bluetooth SIG und herstellerspezifische Bytes. */
class ManufacturerData(val companyId: Int, private val bytes: ByteArray) {

    /** Erstes Byte; bei Apple und Microsoft der Nachrichtentyp. */
    val messageType: Int? get() = bytes.firstOrNull()?.toInt()?.and(0xFF)

    override fun equals(other: Any?): Boolean =
        other is ManufacturerData && companyId == other.companyId && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = 31 * companyId + bytes.contentHashCode()
}
