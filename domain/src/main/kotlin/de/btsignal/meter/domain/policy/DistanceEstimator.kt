package de.btsignal.meter.domain.policy

import kotlin.math.pow

/**
 * Rough distance estimation using the log-distance path loss model:
 * `d = 10 ^ ((RSSI at 1 m − RSSI) / (10 · n))`.
 *
 * Walls, bodies and antenna orientation distort the result considerably; treat it as an order of magnitude.
 *
 * @param pathLossExponent environment factor `n`: 2 in free space, about 2.5–4 indoors.
 * @param defaultRssiAtOneMeter expected RSSI in dBm at one meter when the device advertises no transmit power.
 */
class DistanceEstimator(
    private val pathLossExponent: Double = INDOOR_PATH_LOSS_EXPONENT,
    private val defaultRssiAtOneMeter: Int = TYPICAL_RSSI_AT_ONE_METER,
) {
    /**
     * @param rssi measured signal strength in dBm.
     * @param txPowerDbm transmit power advertised by the device, or `null` to use the default reference.
     * @return the estimated distance in meters.
     */
    fun estimateMeters(rssi: Int, txPowerDbm: Int?): Double {
        val rssiAtOneMeter = txPowerDbm?.let { it - TX_POWER_LOSS_AT_ONE_METER } ?: defaultRssiAtOneMeter
        return DECIMAL_BASE.pow((rssiAtOneMeter - rssi) / (DECIBELS_PER_DECADE * pathLossExponent))
    }

    private companion object {
        /** Path loss exponent for typical indoor environments. */
        const val INDOOR_PATH_LOSS_EXPONENT = 2.5

        /** RSSI of a typical smartphone or beacon at one meter, in dBm. */
        const val TYPICAL_RSSI_AT_ONE_METER = -59

        const val DECIMAL_BASE = 10.0

        /** Decibels are tenths of a decimal power of ten. */
        const val DECIBELS_PER_DECADE = 10

        /** Typical attenuation in dB between the advertised transmit power (0 m) and reception at 1 m. */
        const val TX_POWER_LOSS_AT_ONE_METER = 41
    }
}
