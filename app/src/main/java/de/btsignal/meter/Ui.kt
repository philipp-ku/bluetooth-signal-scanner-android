package de.btsignal.meter

import android.content.Context
import android.util.TypedValue
import android.view.View

object Palette {
    val bg = 0xFF0F1419.toInt()
    val surface = 0xFF1A2129.toInt()
    val surfaceHi = 0xFF243039.toInt()
    val grid = 0xFF2E3943.toInt()
    val text = 0xFFE6EDF3.toInt()
    val muted = 0xFF8B949E.toInt()
    val accent = 0xFF4FC3F7.toInt()

    val excellent = 0xFF4CAF50.toInt()
    val good = 0xFFCDDC39.toInt()
    val fair = 0xFFFFB300.toInt()
    val weak = 0xFFFF7043.toInt()
    val bad = 0xFFE53935.toInt()

    val device = intArrayOf(
        0xFF4FC3F7.toInt(), 0xFFFF8A65.toInt(), 0xFFAED581.toInt(), 0xFFBA68C8.toInt(),
        0xFFFFD54F.toInt(), 0xFF4DB6AC.toInt(), 0xFFF06292.toInt(), 0xFF9575CD.toInt(),
        0xFF81C784.toInt(), 0xFFE57373.toInt(), 0xFF64B5F6.toInt(), 0xFFFFB74D.toInt(),
    )
}

/** Darstellungsbereich der Signalstärke in dBm. */
const val RSSI_MIN = -100
const val RSSI_MAX = -30

fun signalColor(rssi: Int): Int = when {
    rssi >= -55 -> Palette.excellent
    rssi >= -67 -> Palette.good
    rssi >= -77 -> Palette.fair
    rssi >= -87 -> Palette.weak
    else -> Palette.bad
}

fun signalLabel(rssi: Int): String = when {
    rssi >= -55 -> "sehr gut"
    rssi >= -67 -> "gut"
    rssi >= -77 -> "mittel"
    rssi >= -87 -> "schwach"
    else -> "sehr schwach"
}

/** 0..1 – Anteil am Darstellungsbereich. */
fun signalFraction(rssi: Int): Float =
    ((rssi.coerceIn(RSSI_MIN, RSSI_MAX) - RSSI_MIN).toFloat() / (RSSI_MAX - RSSI_MIN))

fun formatDistance(m: Double): String = when {
    m < 1.0 -> "< 1 m"
    m < 10.0 -> "~%.1f m".format(m)
    m < 100.0 -> "~%.0f m".format(m)
    else -> "> 100 m"
}

fun Context.dp(v: Float): Float = v * resources.displayMetrics.density
fun Context.dpi(v: Float): Int = (dp(v) + 0.5f).toInt()
fun Context.sp(v: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

fun View.dp(v: Float): Float = context.dp(v)
fun View.sp(v: Float): Float = context.sp(v)

fun ellipsize(s: String, max: Int): String = if (s.length <= max) s else s.take(max - 1) + "…"
