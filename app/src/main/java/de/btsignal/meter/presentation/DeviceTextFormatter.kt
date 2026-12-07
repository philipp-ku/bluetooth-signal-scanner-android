package de.btsignal.meter.presentation

import android.content.res.Resources
import androidx.annotation.StringRes
import de.btsignal.meter.R
import de.btsignal.meter.domain.model.ClassicDeviceType
import de.btsignal.meter.domain.model.DeviceDescription
import de.btsignal.meter.domain.model.DeviceSnapshot
import de.btsignal.meter.domain.model.KnownProduct
import de.btsignal.meter.domain.model.SignalQuality
import de.btsignal.meter.domain.model.Transport

/**
 * Phrases device information for display, using the app's string resources.
 *
 * @param resources source of the localized texts.
 */
class DeviceTextFormatter(private val resources: Resources) {

    /**
     * @return the advertised name, else a description derived from the identity, else "unknown device".
     */
    fun title(device: DeviceSnapshot): String = device.advertisedName?.takeIf { it.isNotBlank() }
        ?: device.identity.description?.let(::describe)
        ?: resources.getString(R.string.device_unknown)

    /**
     * Short form for the chart legend.
     *
     * @return the advertised name, else the first part of the description, else the end of the address.
     */
    fun legendLabel(device: DeviceSnapshot): String = device.advertisedName?.takeIf { it.isNotBlank() }
        ?: device.identity.description?.let { describe(it).substringBefore(" · ") }
        ?: device.address.value.takeLast(LEGEND_ADDRESS_SUFFIX_LENGTH)

    /**
     * @param nowMs the current time, used for the "seen … s ago" hint.
     * @return address, transport and distance, plus the age of the last measurement if it is noticeable.
     */
    fun subtitle(device: DeviceSnapshot, nowMs: Long): String = buildString {
        append(device.address.value)
        append(SEPARATOR).append(transports(device.transports))
        append(SEPARATOR).append(distance(device.estimatedDistanceMeters))
        val secondsAgo = (nowMs - device.lastSeenMs) / MILLIS_PER_SECOND
        if (secondsAgo >= MIN_SECONDS_FOR_AGE_HINT) append(resources.getString(R.string.device_seen_ago, secondsAgo.toInt()))
    }

    /**
     * @param isStale `true` if the device is no longer seen; overrides the quality.
     * @return the text for the signal quality.
     */
    fun qualityLabel(quality: SignalQuality, isStale: Boolean): String = resources.getString(
        if (isStale) R.string.quality_gone else qualityText(quality),
    )

    /**
     * @param meters estimated distance.
     * @return the distance rounded to a precision that matches the estimate's accuracy.
     */
    fun distance(meters: Double): String = when {
        meters < ONE_METER -> resources.getString(R.string.distance_below_one_meter)
        meters < DECIMAL_PRECISION_LIMIT_METERS -> resources.getString(R.string.distance_meters_decimal, meters)
        meters < FAR_DISTANCE_METERS -> resources.getString(R.string.distance_meters, meters)
        else -> resources.getString(R.string.distance_far)
    }

    /** @return the display text for a derived device description. */
    fun describe(description: DeviceDescription): String = when (description) {
        is DeviceDescription.Product -> resources.getString(productText(description.product))
        is DeviceDescription.Category ->
            description.company
                ?.let { resources.getString(R.string.description_category_with_company, description.category, it) }
                ?: description.category
        is DeviceDescription.Company -> resources.getString(R.string.description_company, description.company)
        is DeviceDescription.UnregisteredCompany ->
            resources.getString(R.string.description_unregistered_company, description.companyId)
        is DeviceDescription.StandardService -> description.service
        is DeviceDescription.MemberService -> resources.getString(R.string.description_member_service, description.company)
        is DeviceDescription.Classic -> resources.getString(classicText(description.type))
    }

    private fun transports(transports: Set<Transport>): String = resources.getString(
        when {
            transports.containsAll(Transport.entries) -> R.string.transport_both
            Transport.CLASSIC in transports -> R.string.transport_classic
            else -> R.string.transport_low_energy
        },
    )

    @StringRes
    private fun qualityText(quality: SignalQuality) = when (quality) {
        SignalQuality.EXCELLENT -> R.string.quality_excellent
        SignalQuality.GOOD -> R.string.quality_good
        SignalQuality.FAIR -> R.string.quality_fair
        SignalQuality.WEAK -> R.string.quality_weak
        SignalQuality.POOR -> R.string.quality_poor
    }

    @StringRes
    private fun productText(product: KnownProduct) = when (product) {
        KnownProduct.IBEACON -> R.string.product_ibeacon
        KnownProduct.APPLE_AIRDROP -> R.string.product_apple_airdrop
        KnownProduct.APPLE_AIRPODS -> R.string.product_apple_airpods
        KnownProduct.APPLE_AIRPLAY -> R.string.product_apple_airplay
        KnownProduct.APPLE_HANDOFF -> R.string.product_apple_handoff
        KnownProduct.APPLE_NEARBY -> R.string.product_apple_nearby
        KnownProduct.APPLE_FIND_MY -> R.string.product_apple_find_my
        KnownProduct.MICROSOFT_SWIFT_PAIR -> R.string.product_microsoft_swift_pair
        KnownProduct.MICROSOFT_WINDOWS -> R.string.product_microsoft_windows
        KnownProduct.GOOGLE_FAST_PAIR -> R.string.product_google_fast_pair
        KnownProduct.EXPOSURE_NOTIFICATION -> R.string.product_exposure_notification
        KnownProduct.EDDYSTONE_BEACON -> R.string.product_eddystone_beacon
        KnownProduct.TILE_TRACKER -> R.string.product_tile_tracker
        KnownProduct.SAMSUNG_FIND -> R.string.product_samsung_find
        KnownProduct.HEART_RATE_SENSOR -> R.string.product_heart_rate_sensor
        KnownProduct.INPUT_DEVICE -> R.string.product_input_device
        KnownProduct.ENVIRONMENTAL_SENSOR -> R.string.product_environmental_sensor
        KnownProduct.CYCLING_SENSOR -> R.string.product_cycling_sensor
        KnownProduct.FITNESS_MACHINE -> R.string.product_fitness_machine
    }

    @StringRes
    private fun classicText(type: ClassicDeviceType) = when (type) {
        ClassicDeviceType.PHONE -> R.string.classic_phone
        ClassicDeviceType.COMPUTER -> R.string.classic_computer
        ClassicDeviceType.AUDIO_VIDEO -> R.string.classic_audio_video
        ClassicDeviceType.PERIPHERAL -> R.string.classic_peripheral
        ClassicDeviceType.WEARABLE -> R.string.classic_wearable
        ClassicDeviceType.IMAGING -> R.string.classic_imaging
        ClassicDeviceType.HEALTH -> R.string.classic_health
        ClassicDeviceType.TOY -> R.string.classic_toy
        ClassicDeviceType.NETWORKING -> R.string.classic_networking
    }

    private companion object {
        const val SEPARATOR = " · "
        const val ONE_METER = 1.0

        /** Below this distance one decimal is shown; the estimate is not precise enough beyond. */
        const val DECIMAL_PRECISION_LIMIT_METERS = 10.0

        /** Beyond this distance only "far" is shown. */
        const val FAR_DISTANCE_METERS = 100.0
        const val MILLIS_PER_SECOND = 1000
        const val MIN_SECONDS_FOR_AGE_HINT = 2
        const val LEGEND_ADDRESS_SUFFIX_LENGTH = 5
    }
}
