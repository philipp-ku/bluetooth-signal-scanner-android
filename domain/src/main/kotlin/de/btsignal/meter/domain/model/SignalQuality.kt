package de.btsignal.meter.domain.model

/**
 * Classification of a signal strength into quality levels.
 *
 * @property minimumRssi the weakest RSSI in dBm that still belongs to this level.
 */
enum class SignalQuality(private val minimumRssi: Int) {
    EXCELLENT(-55),
    GOOD(-67),
    FAIR(-77),
    WEAK(-87),
    POOR(Int.MIN_VALUE),
    ;

    /** Number of bars in a signal indicator: 5 for [EXCELLENT] down to 1 for [POOR]. */
    val bars: Int get() = entries.size - ordinal

    companion object {
        /**
         * @param rssi signal strength in dBm.
         * @return the quality level the given signal strength falls into.
         */
        fun of(rssi: Int): SignalQuality = entries.first { rssi >= it.minimumRssi }
    }
}
