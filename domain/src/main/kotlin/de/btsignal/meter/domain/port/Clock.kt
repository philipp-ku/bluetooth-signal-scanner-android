package de.btsignal.meter.domain.port

/**
 * Monotonic clock in milliseconds.
 *
 * Must use the same time base as [de.btsignal.meter.domain.model.Advertisement.timestampMs],
 * because ages and staleness are computed from the difference of both.
 */
fun interface Clock {

    /** @return the current time in milliseconds. */
    fun nowMs(): Long
}
