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
    private val pathLossExponent: Double = 2.5,
    private val defaultRssiAtOneMeter: Int = -59,
) {
    /**
     * @param rssi measured signal strength in dBm.
     * @param txPowerDbm transmit power advertised by the device, or `null` to use the default reference.
     * @return the estimated distance in meters.
     */
    fun estimateMeters(rssi: Int, txPowerDbm: Int?): Double {
        val rssiAtOneMeter = txPowerDbm?.let { it - TX_POWER_LOSS_AT_ONE_METER } ?: defaultRssiAtOneMeter
        return 10.0.pow((rssiAtOneMeter - rssi) / (10 * pathLossExponent))
    }

    private companion object {
        /** Typical attenuation in dB between the advertised transmit power (0 m) and reception at 1 m. */
        const val TX_POWER_LOSS_AT_ONE_METER = 41
    }
}
