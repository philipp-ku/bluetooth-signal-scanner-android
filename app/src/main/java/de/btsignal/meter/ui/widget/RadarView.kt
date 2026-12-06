package de.btsignal.meter.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import de.btsignal.meter.R
import de.btsignal.meter.presentation.DeviceUiModel
import de.btsignal.meter.ui.theme.Palette
import de.btsignal.meter.ui.theme.SignalScale
import de.btsignal.meter.ui.theme.dp
import de.btsignal.meter.ui.theme.sp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.sin

/**
 * Radar: every device as a dot, distance from the center = estimated distance (logarithmic scale).
 * The direction cannot be measured and only serves to tell devices apart.
 */
class RadarView(context: Context) : View(context) {

    /** Called with the address of a tapped dot, or `null` for a tap into empty space. */
    var onDeviceTapped: ((String?) -> Unit)? = null

    /** Whether the sweep animation runs; should be `false` while invisible to save battery. */
    var isAnimating = false
        set(value) {
            field = value
            if (value) postInvalidateOnAnimation()
        }

    private var devices: List<DeviceUiModel> = emptyList()

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Palette.GRID
        strokeWidth = dp(1f)
    }
    private val ringLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT_MUTED
        textSize = sp(10f)
    }
    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = Color.WHITE
    }
    private val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT
        textSize = sp(10f)
        textAlign = Paint.Align.CENTER
    }
    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.ACCENT }
    private val sweepMatrix = Matrix()
    private var sweepShader: SweepGradient? = null

    private class Dot(val device: DeviceUiModel, val x: Float, val y: Float, val radius: Float)

    private val dots = ArrayList<Dot>()
    private val labelBounds = ArrayList<RectF>()

    /** Shows the given devices. */
    fun render(devices: List<DeviceUiModel>) {
        this.devices = devices
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        sweepShader = SweepGradient(
            w / 2f, h / 2f,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, SWEEP_COLOR_SOFT, SWEEP_COLOR_STRONG),
            floatArrayOf(0f, 0.75f, 0.97f, 1f),
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Palette.SURFACE)
        val centerX = width / 2f
        val centerY = height / 2f
        val maxRadius = min(width, height) / 2f - dp(14f)
        if (maxRadius <= 0) return

        drawSweep(canvas, centerX, centerY, maxRadius)
        drawRings(canvas, centerX, centerY, maxRadius)
        layoutDots(centerX, centerY, maxRadius)
        drawDots(canvas)
        drawLabels(canvas)

        if (isAnimating && isShown) postInvalidateOnAnimation()
    }

    private fun radiusFor(meters: Double, maxRadius: Float): Float =
        (log10(1 + meters.coerceIn(0.0, MAX_METERS)) / log10(1 + MAX_METERS)).toFloat() * maxRadius

    private fun drawSweep(canvas: Canvas, centerX: Float, centerY: Float, maxRadius: Float) {
        val shader = sweepShader ?: return
        val angle = (SystemClock.uptimeMillis() % SWEEP_PERIOD_MS) / SWEEP_PERIOD_MS.toFloat() * FULL_CIRCLE
        sweepMatrix.setRotate(angle, centerX, centerY)
        shader.setLocalMatrix(sweepMatrix)
        sweepPaint.shader = shader
        canvas.drawCircle(centerX, centerY, maxRadius, sweepPaint)
    }

    private fun drawRings(canvas: Canvas, centerX: Float, centerY: Float, maxRadius: Float) {
        for (meters in RING_METERS) {
            val radius = radiusFor(meters.toDouble(), maxRadius)
            canvas.drawCircle(centerX, centerY, radius, ringPaint)
            // Label at the bottom right, away from the device names
            canvas.drawText(
                context.getString(R.string.radar_ring_meters, meters),
                centerX + radius * DIAGONAL + dp(2f),
                centerY + radius * DIAGONAL + dp(10f),
                ringLabelPaint,
            )
        }
        canvas.drawCircle(centerX, centerY, maxRadius, ringPaint)
        canvas.drawLine(centerX - maxRadius, centerY, centerX + maxRadius, centerY, ringPaint)
        canvas.drawLine(centerX, centerY - maxRadius, centerX, centerY + maxRadius, ringPaint)
        canvas.drawCircle(centerX, centerY, dp(5f), centerPaint)
    }

    private fun layoutDots(centerX: Float, centerY: Float, maxRadius: Float) {
        dots.clear()
        // Draw the weakest first so that the strongest end up on top
        for (device in devices.filter { !it.isStale }.asReversed()) {
            val angle = Math.toRadians(device.radarAngleDegrees)
            val distance = radiusFor(device.distanceMeters, maxRadius)
            val dotRadius = dp(4f) + SignalScale.fraction(device.rssi) * dp(7f)
            dots += Dot(device, centerX + (cos(angle) * distance).toFloat(), centerY + (sin(angle) * distance).toFloat(), dotRadius)
        }
    }

    private fun drawDots(canvas: Canvas) {
        val hasSelection = dots.any { it.device.isSelected }
        for (dot in dots) {
            val faded = hasSelection && !dot.device.isSelected
            dotPaint.color = dot.device.color
            dotPaint.alpha = if (faded) HALO_FADED_ALPHA else HALO_ALPHA
            canvas.drawCircle(dot.x, dot.y, dot.radius * HALO_SCALE, dotPaint)
            dotPaint.alpha = if (faded) DOT_FADED_ALPHA else OPAQUE
            canvas.drawCircle(dot.x, dot.y, dot.radius, dotPaint)
            if (dot.device.isSelected) canvas.drawCircle(dot.x, dot.y, dot.radius + dp(4f), selectionPaint)
        }
    }

    /** Labels the selected and strongest devices first; omits overlapping names. */
    private fun drawLabels(canvas: Canvas) {
        labelBounds.clear()
        val hasSelection = dots.any { it.device.isSelected }
        val ordered = dots.asReversed().sortedByDescending { it.device.isSelected }
        for (dot in ordered) {
            if (hasSelection && !dot.device.isSelected) continue
            val label = dot.device.title.ellipsize(LABEL_MAX_CHARS)
            val halfWidth = namePaint.measureText(label) / 2 + dp(2f)
            val top = dot.y + dot.radius + dp(2f)
            val bounds = RectF(dot.x - halfWidth, top, dot.x + halfWidth, top + sp(12f))
            if (labelBounds.any { RectF.intersects(it, bounds) }) continue
            labelBounds += bounds
            canvas.drawText(label, dot.x, top + sp(10f), namePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val nearest = dots.minByOrNull { hypot(it.x - event.x, it.y - event.y) }
                ?.takeIf { hypot(it.x - event.x, it.y - event.y) < dp(TOUCH_SLOP_DP) }
            onDeviceTapped?.invoke(nearest?.device?.address)
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private companion object {
        const val MAX_METERS = 30.0
        val RING_METERS = intArrayOf(1, 2, 5, 10, 20)
        const val SWEEP_PERIOD_MS = 3000L
        const val FULL_CIRCLE = 360f
        const val DIAGONAL = 0.707f
        const val SWEEP_COLOR_SOFT = 0x554FC3F7
        const val SWEEP_COLOR_STRONG = 0xAA4FC3F7.toInt()
        const val HALO_SCALE = 1.9f
        const val HALO_ALPHA = 70
        const val HALO_FADED_ALPHA = 60
        const val DOT_FADED_ALPHA = 110
        const val OPAQUE = 255
        const val LABEL_MAX_CHARS = 14
        const val TOUCH_SLOP_DP = 28f
    }
}
