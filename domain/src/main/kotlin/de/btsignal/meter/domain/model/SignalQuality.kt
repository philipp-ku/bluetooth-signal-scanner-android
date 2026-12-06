package de.btsignal.meter.domain.model

/** Einteilung der Signalstärke in Stufen. */
enum class SignalQuality(private val minimumRssi: Int) {
    EXCELLENT(-55),
    GOOD(-67),
    FAIR(-77),
    WEAK(-87),
    POOR(Int.MIN_VALUE),
    ;

    /** Anzahl Balken der Signalanzeige: 5 bei EXCELLENT bis 1 bei POOR. */
    val bars: Int get() = entries.size - ordinal

    companion object {
        fun of(rssi: Int): SignalQuality = entries.first { rssi >= it.minimumRssi }
    }
}
