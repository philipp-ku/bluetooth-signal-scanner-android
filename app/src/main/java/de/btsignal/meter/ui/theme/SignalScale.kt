package de.btsignal.meter.ui.theme

/** Darstellungsbereich der Signalstärke in den Grafiken. */
object SignalScale {
    const val MIN_RSSI = -100
    const val MAX_RSSI = -30
    const val GRID_STEP_DB = 10

    /** Position im Darstellungsbereich: 0 = [MIN_RSSI], 1 = [MAX_RSSI]. */
    fun fraction(rssi: Int): Float =
        (rssi.coerceIn(MIN_RSSI, MAX_RSSI) - MIN_RSSI).toFloat() / (MAX_RSSI - MIN_RSSI)

    /** Untergrenzen der Qualitätsbänder im Diagrammhintergrund (passend zu SignalQuality). */
    val qualityBandEdges = intArrayOf(MAX_RSSI, -55, -67, -77, -87, MIN_RSSI)
}
