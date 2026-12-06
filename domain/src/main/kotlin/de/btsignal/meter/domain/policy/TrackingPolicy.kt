package de.btsignal.meter.domain.policy

/**
 * Rules for how long measurements and devices are kept and how values are smoothed.
 *
 * @property historyWindowMs how far back the signal history reaches.
 * @property staleAfterMs time without a measurement after which a device counts as "no longer seen".
 * @property forgetAfterMs time without a measurement after which a device is removed entirely.
 * @property smoothingWindow number of latest measurements in the moving average; RSSI values are very noisy.
 * @property maxSamplesPerDevice upper bound of stored measurements per device to limit memory usage.
 */
data class TrackingPolicy(
    val historyWindowMs: Long = 60_000,
    val staleAfterMs: Long = 10_000,
    val forgetAfterMs: Long = 60_000,
    val smoothingWindow: Int = 5,
    val maxSamplesPerDevice: Int = 2_000,
)
