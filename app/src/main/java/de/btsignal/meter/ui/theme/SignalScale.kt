package de.btsignal.meter.ui.theme

/** Displayed range of signal strengths in the charts, in dBm. */
object SignalScale {
    const val MIN_RSSI = -100
    const val MAX_RSSI = -30

    /** Distance between horizontal grid lines. */
    const val GRID_STEP_DB = 10

    /** @return the position within the displayed range: 0 = [MIN_RSSI], 1 = [MAX_RSSI]; clamped. */
    fun fraction(rssi: Int): Float =
        (rssi.coerceIn(MIN_RSSI, MAX_RSSI) - MIN_RSSI).toFloat() / (MAX_RSSI - MIN_RSSI)

    /** Edges of the quality bands in the chart background (matching SignalQuality), strongest first. */
    val qualityBandEdges = intArrayOf(MAX_RSSI, -55, -67, -77, -87, MIN_RSSI)
}
