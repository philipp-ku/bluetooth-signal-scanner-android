package de.btsignal.meter.ui.theme

import android.content.Context
import android.util.TypedValue
import android.view.View

/** Converts density-independent pixels to pixels. */
fun Context.dp(value: Float): Float = value * resources.displayMetrics.density

/** Converts density-independent pixels to whole pixels, rounded. */
fun Context.dpInt(value: Float): Int = (dp(value) + 0.5f).toInt()

/** Converts scale-independent pixels (respecting the user's font size) to pixels. */
fun Context.sp(value: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

/** @see Context.dp */
fun View.dp(value: Float): Float = context.dp(value)

/** @see Context.sp */
fun View.sp(value: Float): Float = context.sp(value)
