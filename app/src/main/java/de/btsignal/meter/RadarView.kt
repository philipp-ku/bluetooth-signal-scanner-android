package de.btsignal.meter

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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.sin

/**
 * Radar-Ansicht: jedes Gerät als Punkt, Abstand zur Mitte = geschätzte Entfernung
 * (logarithmische Skala). Die Richtung ist NICHT messbar und nur zur Unterscheidung
 * fest aus der Geräteadresse abgeleitet.
 */
class RadarView(context: Context, private val store: DeviceStore) : View(context) {

    var animate = false
        set(value) {
            field = value
            if (value) postInvalidateOnAnimation()
        }

    /** Wird aufgerufen, wenn der Nutzer einen Punkt antippt (null = ins Leere getippt). */
    var onDeviceTapped: ((String?) -> Unit)? = null

    private val maxMeters = 30.0
    private val rings = doubleArrayOf(1.0, 2.0, 5.0, 10.0, 20.0)

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Palette.grid
        strokeWidth = dp(1f)
    }
    private val ringLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.muted
        textSize = sp(10f)
    }
    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = Color.WHITE
    }
    private val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.text
        textSize = sp(10f)
        textAlign = Paint.Align.CENTER
    }
    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.accent }
    private val sweepMatrix = Matrix()
    private var sweepShader: SweepGradient? = null

    private data class Hit(val address: String, val x: Float, val y: Float)
    private val hits = ArrayList<Hit>()
    private val labelRects = ArrayList<RectF>()

    private fun radiusFor(meters: Double, maxR: Float): Float =
        (log10(1 + meters.coerceIn(0.0, maxMeters)) / log10(1 + maxMeters)).toFloat() * maxR

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        sweepShader = SweepGradient(
            w / 2f, h / 2f,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, 0x554FC3F7, 0xAA4FC3F7.toInt()),
            floatArrayOf(0f, 0.75f, 0.97f, 1f),
        )
    }

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.elapsedRealtime()
        canvas.drawColor(Palette.surface)
        val cx = width / 2f
        val cy = height / 2f
        val maxR = min(width, height) / 2f - dp(14f)
        if (maxR <= 0) return

        // Radarschwenk
        sweepShader?.let {
            val angle = (now % 3000L) / 3000f * 360f
            sweepMatrix.setRotate(angle, cx, cy)
            it.setLocalMatrix(sweepMatrix)
            sweepPaint.shader = it
            canvas.drawCircle(cx, cy, maxR, sweepPaint)
        }

        // Entfernungsringe
        for (m in rings) {
            val r = radiusFor(m, maxR)
            canvas.drawCircle(cx, cy, r, ringPaint)
            // Ringbeschriftung unten rechts, weg von den Gerätenamen
            canvas.drawText("${m.toInt()} m", cx + r * 0.707f + dp(2f), cy + r * 0.707f + dp(10f), ringLabel)
        }
        canvas.drawCircle(cx, cy, maxR, ringPaint)
        canvas.drawLine(cx - maxR, cy, cx + maxR, cy, ringPaint)
        canvas.drawLine(cx, cy - maxR, cx, cy + maxR, ringPaint)
        canvas.drawCircle(cx, cy, dp(5f), centerPaint)

        // Geräte
        hits.clear()
        labelRects.clear()
        val devices = store.sortedByStrength(now).filter { !it.isStale(now) }
        val selected = store.selected
        for (d in devices.asReversed()) { // stärkste zuletzt = oben
            // Goldener Winkel verteilt die Geräte gleichmäßig rundherum (Richtung ist nicht messbar)
            val angle = Math.toRadians(d.slot * 137.508 - 90.0)
            val r = radiusFor(d.estimatedDistanceMeters(), maxR)
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            val size = dp(4f) + signalFraction(d.smoothedRssi) * dp(7f)
            val faded = selected != null && d.address != selected

            dotPaint.color = d.color
            dotPaint.alpha = if (faded) 60 else 70
            canvas.drawCircle(x, y, size * 1.9f, dotPaint)
            dotPaint.alpha = if (faded) 110 else 255
            canvas.drawCircle(x, y, size, dotPaint)
            if (d.address == selected) canvas.drawCircle(x, y, size + dp(4f), haloPaint)

            hits.add(Hit(d.address, x, y))
        }
        // Beschriftungen: stärkste/ausgewählte zuerst, überlappende weglassen
        for (h in hits.asReversed().sortedByDescending { it.address == selected }) {
            val d = store.get(h.address) ?: continue
            if (selected != null && d.address != selected) continue
            val label = ellipsize(d.displayName, 14)
            val size = dp(4f) + signalFraction(d.smoothedRssi) * dp(7f)
            val w = namePaint.measureText(label)
            val top = h.y + size + dp(2f)
            val r = RectF(h.x - w / 2 - dp(2f), top, h.x + w / 2 + dp(2f), top + sp(12f))
            if (labelRects.any { RectF.intersects(it, r) }) continue
            labelRects.add(r)
            canvas.drawText(label, h.x, top + sp(10f), namePaint)
        }

        if (animate && isShown) postInvalidateOnAnimation()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val best = hits.minByOrNull { hypot(it.x - event.x, it.y - event.y) }
            val hit = best?.takeIf { hypot(it.x - event.x, it.y - event.y) < dp(28f) }
            onDeviceTapped?.invoke(hit?.address)
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
