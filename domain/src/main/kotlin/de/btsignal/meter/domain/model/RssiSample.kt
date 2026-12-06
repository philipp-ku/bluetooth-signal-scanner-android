package de.btsignal.meter.domain.model

/** Eine RSSI-Messung in dBm zu einem Zeitpunkt (monotone Uhr, Millisekunden). */
data class RssiSample(val timestampMs: Long, val rssi: Int)
