package de.btsignal.meter.domain.identification

import de.btsignal.meter.domain.model.AdvertisingPayload
import de.btsignal.meter.domain.model.KnownProduct
import de.btsignal.meter.domain.model.ManufacturerData

/** Recognizes products whose advertisements reveal more than just the manufacturer. */
internal object KnownProducts {

    private const val COMPANY_APPLE = 0x004C
    private const val COMPANY_MICROSOFT = 0x0006
    private const val MICROSOFT_TYPE_SWIFT_PAIR = 0x03

    /** Apple "Continuity" message types (first byte of Apple's manufacturer data). */
    @Suppress("MagicNumber") // Protocol codes; the map itself gives them their meaning.
    private val appleMessageTypes = mapOf(
        0x02 to KnownProduct.IBEACON,
        0x05 to KnownProduct.APPLE_AIRDROP,
        0x07 to KnownProduct.APPLE_AIRPODS,
        0x09 to KnownProduct.APPLE_AIRPLAY,
        0x0C to KnownProduct.APPLE_HANDOFF,
        0x10 to KnownProduct.APPLE_NEARBY,
        0x12 to KnownProduct.APPLE_FIND_MY,
    )

    /** 16-bit service UUIDs whose meaning is more specific than the owning company. */
    @Suppress("MagicNumber") // UUIDs assigned by the Bluetooth SIG; the map itself gives them their meaning.
    private val services = mapOf(
        0xFE2C to KnownProduct.GOOGLE_FAST_PAIR,
        0xFD6F to KnownProduct.EXPOSURE_NOTIFICATION,
        0xFEAA to KnownProduct.EDDYSTONE_BEACON,
        0xFEED to KnownProduct.TILE_TRACKER,
        0xFD5A to KnownProduct.SAMSUNG_FIND,
        0x180D to KnownProduct.HEART_RATE_SENSOR,
        0x1812 to KnownProduct.INPUT_DEVICE,
        0x181A to KnownProduct.ENVIRONMENTAL_SENSOR,
        0x1816 to KnownProduct.CYCLING_SENSOR,
        0x1826 to KnownProduct.FITNESS_MACHINE,
    )

    /**
     * @param payload the advertising content to examine.
     * @return the recognized product, preferring manufacturer data over services; `null` if none matches.
     */
    fun find(payload: AdvertisingPayload): KnownProduct? = payload.manufacturerData?.let(::fromManufacturerData)
        ?: payload.serviceUuids16.firstNotNullOfOrNull(services::get)

    private fun fromManufacturerData(data: ManufacturerData): KnownProduct? = when (data.companyId) {
        COMPANY_APPLE -> data.messageType?.let(appleMessageTypes::get)
        COMPANY_MICROSOFT -> if (data.messageType == MICROSOFT_TYPE_SWIFT_PAIR) {
            KnownProduct.MICROSOFT_SWIFT_PAIR
        } else {
            KnownProduct.MICROSOFT_WINDOWS
        }
        else -> null
    }
}
