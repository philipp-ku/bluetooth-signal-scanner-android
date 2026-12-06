package de.btsignal.meter.ui.widget

import android.graphics.Paint

private const val ELLIPSIS = "…"

/** Shortens a text with "…" until it fits into [maxWidth] pixels with this paint. */
internal fun Paint.fitText(text: String, maxWidth: Float): String {
    if (measureText(text) <= maxWidth) return text
    var end = text.length
    val ellipsisWidth = measureText(ELLIPSIS)
    while (end > 1 && measureText(text, 0, end) + ellipsisWidth > maxWidth) end--
    return text.substring(0, end) + ELLIPSIS
}

/** Shortens a text to at most [maxChars] characters, including the "…". */
internal fun String.ellipsize(maxChars: Int): String = if (length <= maxChars) this else take(maxChars - 1) + ELLIPSIS
