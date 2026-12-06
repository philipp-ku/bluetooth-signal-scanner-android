package de.btsignal.meter.ui.theme

import de.btsignal.meter.domain.model.SignalQuality

/** Colors of the app (dark theme) as ARGB values. */
object Palette {
    const val BACKGROUND = 0xFF0F1419.toInt()
    const val SURFACE = 0xFF1A2129.toInt()
    const val SURFACE_HIGHLIGHT = 0xFF243039.toInt()
    const val GRID = 0xFF2E3943.toInt()
    const val TEXT = 0xFFE6EDF3.toInt()
    const val TEXT_DERIVED = 0xFFB8C4CE.toInt()
    const val TEXT_MUTED = 0xFF8B949E.toInt()
    const val ACCENT = 0xFF4FC3F7.toInt()
    const val ACTION_START = 0xFF4CAF50.toInt()
    const val ACTION_STOP = 0xFFFF7043.toInt()

    private val deviceColors = intArrayOf(
        0xFF4FC3F7.toInt(), 0xFFFF8A65.toInt(), 0xFFAED581.toInt(), 0xFFBA68C8.toInt(),
        0xFFFFD54F.toInt(), 0xFF4DB6AC.toInt(), 0xFFF06292.toInt(), 0xFF9575CD.toInt(),
        0xFF81C784.toInt(), 0xFFE57373.toInt(), 0xFF64B5F6.toInt(), 0xFFFFB74D.toInt(),
    )

    /**
     * Fixed color per device, so that list, chart and radar match.
     *
     * @param discoveryIndex the device's sequence number in order of discovery.
     */
    fun deviceColor(discoveryIndex: Int): Int = deviceColors[discoveryIndex % deviceColors.size]

    /** @return green for strong down to red for weak signals. */
    fun signalColor(quality: SignalQuality): Int = when (quality) {
        SignalQuality.EXCELLENT -> 0xFF4CAF50.toInt()
        SignalQuality.GOOD -> 0xFFCDDC39.toInt()
        SignalQuality.FAIR -> 0xFFFFB300.toInt()
        SignalQuality.WEAK -> 0xFFFF7043.toInt()
        SignalQuality.POOR -> 0xFFE53935.toInt()
    }
}
