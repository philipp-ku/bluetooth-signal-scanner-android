package de.btsignal.meter.domain.model

/**
 * One signal strength measurement.
 *
 * @property timestampMs measurement time on a monotonic clock in milliseconds.
 * @property rssi received signal strength in dBm.
 */
data class RssiSample(val timestampMs: Long, val rssi: Int)
