package de.btsignal.meter.data.scanner

import java.util.UUID

/** Auswertung roher BLE-Advertising-Daten (Folge von AD-Strukturen: [Länge][Typ][Daten …]). */
internal object AdvertisingData {

    private const val AD_TYPE_APPEARANCE = 0x19
    private const val APPEARANCE_LENGTH = 3 // Typ-Byte + 2 Datenbytes

    /** Bluetooth-Basis-UUID 0000xxxx-0000-1000-8000-00805F9B34FB. */
    private const val BASE_UUID_LEAST_SIGNIFICANT_BITS = -0x7fffff7fa064cb05L
    private const val BASE_UUID_VERSION_BITS = 0x1000L

    /** Appearance-Wert (Little Endian) oder null, wenn nicht enthalten. */
    fun appearance(raw: ByteArray?): Int? {
        raw ?: return null
        var offset = 0
        while (offset < raw.size) {
            val length = raw.unsignedAt(offset)
            if (length == 0 || offset + length >= raw.size) return null
            if (raw.unsignedAt(offset + 1) == AD_TYPE_APPEARANCE && length >= APPEARANCE_LENGTH) {
                return raw.unsignedAt(offset + 2) or (raw.unsignedAt(offset + 3) shl 8)
            }
            offset += length + 1
        }
        return null
    }

    /** 16-Bit-Kurzform einer UUID, wenn sie auf der Bluetooth-Basis-UUID beruht. */
    fun shortUuid(uuid: UUID): Int? {
        val isBaseUuid = uuid.leastSignificantBits == BASE_UUID_LEAST_SIGNIFICANT_BITS &&
            (uuid.mostSignificantBits and 0xFFFFFFFFL) == BASE_UUID_VERSION_BITS
        return if (isBaseUuid) ((uuid.mostSignificantBits ushr 32) and 0xFFFF).toInt() else null
    }

    private fun ByteArray.unsignedAt(index: Int): Int = this[index].toInt() and 0xFF
}
