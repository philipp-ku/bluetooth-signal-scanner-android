package de.btsignal.meter.ui.theme

import android.content.Context
import android.util.TypedValue
import android.view.View

fun Context.dp(value: Float): Float = value * resources.displayMetrics.density

fun Context.dpInt(value: Float): Int = (dp(value) + 0.5f).toInt()

fun Context.sp(value: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

fun View.dp(value: Float): Float = context.dp(value)

fun View.sp(value: Float): Float = context.sp(value)
