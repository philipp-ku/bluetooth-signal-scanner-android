package de.btsignal.meter.domain.port

/** Monotone Uhr in Millisekunden; dieselbe Zeitbasis wie [de.btsignal.meter.domain.model.Advertisement.timestampMs]. */
fun interface Clock {
    fun nowMs(): Long
}
