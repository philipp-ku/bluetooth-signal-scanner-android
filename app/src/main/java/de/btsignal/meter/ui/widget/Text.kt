package de.btsignal.meter.ui.widget

import android.graphics.Paint

private const val ELLIPSIS = "…"

/** Kürzt einen Text mit "…", bis er in [maxWidth] Pixel passt. */
internal fun Paint.fitText(text: String, maxWidth: Float): String {
    if (measureText(text) <= maxWidth) return text
    var end = text.length
    val ellipsisWidth = measureText(ELLIPSIS)
    while (end > 1 && measureText(text, 0, end) + ellipsisWidth > maxWidth) end--
    return text.substring(0, end) + ELLIPSIS
}

/** Kürzt einen Text auf höchstens [maxChars] Zeichen. */
internal fun String.ellipsize(maxChars: Int): String = if (length <= maxChars) this else take(maxChars - 1) + ELLIPSIS
