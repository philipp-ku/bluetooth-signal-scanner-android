package de.btsignal.meter.data.scanner

import java.util.UUID

/** Parses raw BLE advertising data (a sequence of AD structures: [length][type][data …]). */
internal object AdvertisingData {

    private const val AD_TYPE_APPEARANCE = 0x19

    /** Minimum value of the length byte of an appearance structure: type byte + 2 data bytes. */
    private const val APPEARANCE_LENGTH = 3

    /** Position of the type byte, relative to the start of an AD structure (after the length byte). */
    private const val TYPE_OFFSET = 1

    /** Position of the first data byte, relative to the start of an AD structure. */
    private const val DATA_OFFSET = 2

    private const val UNSIGNED_BYTE_MASK = 0xFF

    /** Bluetooth base UUID 0000xxxx-0000-1000-8000-00805F9B34FB. */
    private const val BASE_UUID_LEAST_SIGNIFICANT_BITS = -0x7fffff7fa064cb05L
    private const val BASE_UUID_VERSION_BITS = 0x1000L
    private const val LOWER_32_BITS = 0xFFFFFFFFL
    private const val SHORT_UUID_SHIFT = 32
    private const val SHORT_UUID_MASK = 0xFFFFL

    /**
     * @param raw the complete advertising data, or `null`.
     * @return the GAP appearance value (little endian), or `null` if absent or truncated.
     */
    fun appearance(raw: ByteArray?): Int? = raw?.let { data ->
        structureStarts(data)
            .firstOrNull { data.unsignedAt(it + TYPE_OFFSET) == AD_TYPE_APPEARANCE && data.unsignedAt(it) >= APPEARANCE_LENGTH }
            ?.let { data.unsignedAt(it + DATA_OFFSET) or (data.unsignedAt(it + DATA_OFFSET + 1) shl Byte.SIZE_BITS) }
    }

    /**
     * @param uuid a full 128-bit UUID.
     * @return its 16-bit short form if it is derived from the Bluetooth base UUID, otherwise `null`.
     */
    fun shortUuid(uuid: UUID): Int? {
        val isBaseUuid = uuid.leastSignificantBits == BASE_UUID_LEAST_SIGNIFICANT_BITS &&
            (uuid.mostSignificantBits and LOWER_32_BITS) == BASE_UUID_VERSION_BITS
        return if (isBaseUuid) ((uuid.mostSignificantBits ushr SHORT_UUID_SHIFT) and SHORT_UUID_MASK).toInt() else null
    }

    /**
     * Start positions of the complete AD structures. Stops at the zero padding that fills up the
     * advertising packet, and before a structure that is truncated.
     */
    private fun structureStarts(raw: ByteArray): Sequence<Int> = generateSequence(0) { it + raw.unsignedAt(it) + 1 }
        .takeWhile { start -> start < raw.size && raw.unsignedAt(start) != 0 && start + raw.unsignedAt(start) < raw.size }

    private fun ByteArray.unsignedAt(index: Int): Int = this[index].toInt() and UNSIGNED_BYTE_MASK
}
