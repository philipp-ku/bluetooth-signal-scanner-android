package de.btsignal.meter.domain.policy

import kotlin.math.pow

/**
 * Grobe Entfernungsschätzung nach dem Log-Distance-Path-Loss-Modell:
 * d = 10 ^ ((RSSI in 1 m − RSSI) / (10 · n)).
 * Wände, Körper und Antennen verfälschen das Ergebnis stark.
 */
class DistanceEstimator(
    private val pathLossExponent: Double = 2.5,
    private val defaultRssiAtOneMeter: Int = -59,
) {
    fun estimateMeters(rssi: Int, txPowerDbm: Int?): Double {
        val rssiAtOneMeter = txPowerDbm?.let { it - TX_POWER_LOSS_AT_ONE_METER } ?: defaultRssiAtOneMeter
        return 10.0.pow((rssiAtOneMeter - rssi) / (10 * pathLossExponent))
    }

    private companion object {
        /** Typische Dämpfung zwischen gesendeter Leistung (0 m) und Empfang in 1 m. */
        const val TX_POWER_LOSS_AT_ONE_METER = 41
    }
}
