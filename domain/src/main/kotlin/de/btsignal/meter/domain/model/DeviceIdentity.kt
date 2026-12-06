package de.btsignal.meter.domain.model

/**
 * What could be derived about a device from the data it transmits.
 *
 * @property description the most specific description found, or `null` if nothing is known.
 * @property manufacturer the full official manufacturer name according to the Bluetooth SIG, e.g. `"Apple, Inc."`.
 */
data class DeviceIdentity(
    val description: DeviceDescription?,
    val manufacturer: String?,
) {
    /**
     * Combines this identity with a newer one. New findings complement known ones but never erase them,
     * because a device does not repeat every detail in every packet.
     *
     * @param newer the identity derived from a more recent advertisement.
     * @return an identity preferring the newer values where present.
     */
    fun mergedWith(newer: DeviceIdentity) = DeviceIdentity(
        description = newer.description ?: description,
        manufacturer = newer.manufacturer ?: manufacturer,
    )

    companion object {
        /** Nothing is known about the device. */
        val UNKNOWN = DeviceIdentity(description = null, manufacturer = null)
    }
}

/** Description of a device that does not broadcast a name, from the most to the least specific kind. */
sealed interface DeviceDescription {

    /** A product recognized from manufacturer-specific message types or well-known services. */
    data class Product(val product: KnownProduct) : DeviceDescription

    /**
     * A device category from the GAP appearance value.
     *
     * @property category the official appearance name, e.g. `"Smartwatch"`.
     * @property company the shortened manufacturer name, if known.
     */
    data class Category(val category: String, val company: String?) : DeviceDescription

    /** Only the (shortened) manufacturer name is known. */
    data class Company(val company: String) : DeviceDescription

    /** The device sends a company identifier that is not (yet) registered with the Bluetooth SIG. */
    data class UnregisteredCompany(val companyId: Int) : DeviceDescription

    /** The device offers a standard service defined by the Bluetooth SIG, e.g. `"Battery"`. */
    data class StandardService(val service: String) : DeviceDescription

    /** The device offers a service whose 16-bit UUID is assigned to a member company. */
    data class MemberService(val company: String) : DeviceDescription

    /** A Bluetooth Classic device of the given major device class. */
    data class Classic(val type: ClassicDeviceType) : DeviceDescription
}

/** Products and services that can be identified more precisely than by their manufacturer alone. */
enum class KnownProduct {
    IBEACON,
    APPLE_AIRDROP,
    APPLE_AIRPODS,
    APPLE_AIRPLAY,
    APPLE_HANDOFF,
    APPLE_NEARBY,
    APPLE_FIND_MY,
    MICROSOFT_SWIFT_PAIR,
    MICROSOFT_WINDOWS,
    GOOGLE_FAST_PAIR,
    EXPOSURE_NOTIFICATION,
    EDDYSTONE_BEACON,
    TILE_TRACKER,
    SAMSUNG_FIND,
    HEART_RATE_SENSOR,
    INPUT_DEVICE,
    ENVIRONMENTAL_SENSOR,
    CYCLING_SENSOR,
    FITNESS_MACHINE,
}
