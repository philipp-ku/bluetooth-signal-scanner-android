package de.btsignal.meter.domain.model

/** Was sich aus den gesendeten Daten über ein Gerät ableiten lässt. */
data class DeviceIdentity(
    val description: DeviceDescription?,
    /** Vollständiger offizieller Herstellername laut Bluetooth SIG. */
    val manufacturer: String?,
) {
    /** Neue Erkenntnisse ergänzen bekannte, löschen sie aber nicht. */
    fun mergedWith(newer: DeviceIdentity) = DeviceIdentity(
        description = newer.description ?: description,
        manufacturer = newer.manufacturer ?: manufacturer,
    )

    companion object {
        val UNKNOWN = DeviceIdentity(description = null, manufacturer = null)
    }
}

/** Beschreibung eines Geräts ohne eigenen Namen, vom genauesten zum ungenauesten Fall. */
sealed interface DeviceDescription {
    data class Product(val product: KnownProduct) : DeviceDescription
    data class Category(val category: String, val company: String?) : DeviceDescription
    data class Company(val company: String) : DeviceDescription
    data class UnregisteredCompany(val companyId: Int) : DeviceDescription
    data class StandardService(val service: String) : DeviceDescription
    data class MemberService(val company: String) : DeviceDescription
    data class Classic(val type: ClassicDeviceType) : DeviceDescription
}

/** Produkte und Dienste, die sich genauer bestimmen lassen als nur über den Hersteller. */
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
