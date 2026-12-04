package de.btsignal.meter

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.View

/** Liniendiagramm: RSSI-Verlauf der stärksten Geräte über die letzten 60 Sekunden. */
class RssiChartView(context: Context, private val store: DeviceStore) : View(context) {

    var maxLines = 8

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.grid
        strokeWidth = dp(1f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.muted
        textSize = sp(10f)
    }
    private val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.text
        textSize = sp(11f)
    }
    private val bandPaint = Paint()
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.muted
        textSize = sp(14f)
        textAlign = Paint.Align.CENTER
    }
    private val path = Path()
    private val plot = RectF()

    private fun yOf(rssi: Int): Float =
        plot.bottom - signalFraction(rssi) * plot.height()

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.elapsedRealtime()
        canvas.drawColor(Palette.surface)

        plot.set(dp(36f), dp(50f), width - dp(10f), height - dp(20f))
        if (plot.width() <= 0 || plot.height() <= 0) return

        // Qualitätsbänder im Hintergrund
        val bands = intArrayOf(-30, -55, -67, -77, -87, -100)
        for (i in 0 until bands.size - 1) {
            bandPaint.color = signalColor(bands[i] - 1)
            bandPaint.alpha = 20
            canvas.drawRect(plot.left, yOf(bands[i]), plot.right, yOf(bands[i + 1]), bandPaint)
        }

        // Horizontale Gitterlinien alle 10 dB
        labelPaint.textAlign = Paint.Align.RIGHT
        var db = RSSI_MAX
        while (db >= RSSI_MIN) {
            val y = yOf(db)
            canvas.drawLine(plot.left, y, plot.right, y, gridPaint)
            canvas.drawText("$db", plot.left - dp(4f), y + dp(3.5f), labelPaint)
            db -= 10
        }
        // Vertikale Gitterlinien alle 10 s
        labelPaint.textAlign = Paint.Align.CENTER
        for (s in 0..60 step 10) {
            val x = plot.right - s / 60f * plot.width()
            canvas.drawLine(x, plot.top, x, plot.bottom, gridPaint)
            canvas.drawText(if (s == 0) "jetzt" else "-${s}s", x.coerceIn(plot.left + dp(10f), plot.right - dp(12f)),
                plot.bottom + dp(14f), labelPaint)
        }
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("dBm", dp(4f), plot.top - dp(6f), labelPaint)

        // Welche Geräte zeichnen?
        val selected = store.get(store.selected)
        val active = store.visible(now).filter { !it.isStale(now) }.take(maxLines).toMutableList()
        if (selected != null && selected !in active) active.add(selected)

        if (active.isEmpty()) {
            canvas.drawText("Noch keine Signale – Scan starten", plot.centerX(), plot.centerY(), emptyPaint)
            return
        }

        canvas.save()
        canvas.clipRect(plot.left, plot.top - dp(4f), plot.right + dp(4f), plot.bottom + dp(4f))
        // Ausgewähltes Gerät zuletzt (oben) zeichnen
        val ordered = active.sortedBy { it.address == store.selected }
        for (d in ordered) {
            if (d.samples.isEmpty()) continue
            val isSel = d.address == store.selected
            val faded = selected != null && !isSel
            linePaint.color = d.color
            linePaint.alpha = if (faded) 70 else 255
            linePaint.strokeWidth = dp(if (isSel) 3.5f else 2f)

            path.reset()
            var first = true
            var lastX = 0f
            var lastY = 0f
            for (s in d.samples) {
                val x = plot.right - (now - s.time).toFloat() / HISTORY_MS * plot.width()
                val y = yOf(s.rssi)
                if (first) path.moveTo(x, y) else path.lineTo(x, y)
                first = false
                lastX = x
                lastY = y
            }
            canvas.drawPath(path, linePaint)
            dotPaint.color = d.color
            dotPaint.alpha = linePaint.alpha
            canvas.drawCircle(lastX, lastY, dp(if (isSel) 5f else 3.5f), dotPaint)
        }
        canvas.restore()

        // Legende
        var x = plot.left
        var y = dp(16f)
        for (d in active) {
            val label = ellipsize(d.name ?: d.vendor?.substringBefore(" ·") ?: d.address.takeLast(5), 12)
            val w = dp(14f) + legendPaint.measureText(label) + dp(10f)
            if (x + w > width) {
                if (y > dp(20f)) break
                x = plot.left
                y += dp(17f)
            }
            dotPaint.color = d.color
            dotPaint.alpha = if (selected != null && d !== selected) 90 else 255
            canvas.drawCircle(x + dp(5f), y - dp(4f), dp(4.5f), dotPaint)
            legendPaint.color = if (d === selected) Color.WHITE else Palette.text
            legendPaint.isFakeBoldText = d === selected
            canvas.drawText(label, x + dp(13f), y, legendPaint)
            x += w
        }
    }
}
