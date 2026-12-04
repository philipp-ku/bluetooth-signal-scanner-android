package de.btsignal.meter

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/** Eine Zeile der Geräteliste, komplett selbst gezeichnet (Name, Details, Balken, dBm, Signalstufen). */
class DeviceRowView(context: Context) : View(context) {

    private var device: TrackedDevice? = null
    private var now = 0L
    private var selected = false

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stripePaint = Paint()
    private val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.text
        textSize = sp(16f)
        isFakeBoldText = true
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.muted
        textSize = sp(12f)
    }
    private val dbmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(20f)
        isFakeBoldText = true
        textAlign = Paint.Align.RIGHT
    }
    private val qualPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(11f)
        textAlign = Paint.Align.RIGHT
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.grid }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    fun bind(device: TrackedDevice, now: Long, selected: Boolean) {
        this.device = device
        this.now = now
        this.selected = selected
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (dp(76f)).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val d = device ?: return
        val stale = d.isStale(now)
        val alpha = if (stale) 110 else 255
        val rssi = d.smoothedRssi
        val sigColor = if (stale) Palette.muted else signalColor(rssi)

        val pad = dp(4f)
        rect.set(pad * 2, pad, width - pad * 2, height - pad)
        bgPaint.color = if (selected) Palette.surfaceHi else Palette.surface
        canvas.drawRoundRect(rect, dp(10f), dp(10f), bgPaint)
        if (selected) {
            bgPaint.style = Paint.Style.STROKE
            bgPaint.strokeWidth = dp(1.5f)
            bgPaint.color = d.color
            canvas.drawRoundRect(rect, dp(10f), dp(10f), bgPaint)
            bgPaint.style = Paint.Style.FILL
        }

        // Farbstreifen = Farbe im Diagramm
        stripePaint.color = d.color
        stripePaint.alpha = alpha
        canvas.drawRect(rect.left, rect.top + dp(10f), rect.left + dp(4f), rect.bottom - dp(10f), stripePaint)

        val left = rect.left + dp(14f)
        val rightBlock = dp(104f)
        val textRight = rect.right - rightBlock

        // Name
        // Echte Namen fett/hell, abgeleitete Geräteart normal/gedämpft
        namePaint.isFakeBoldText = d.hasName
        namePaint.color = if (d.hasName) Palette.text else 0xFFB8C4CE.toInt()
        namePaint.alpha = alpha
        canvas.drawText(fit(d.displayName, namePaint, textRight - left), left, rect.top + dp(24f), namePaint)

        // Details
        val ago = ((now - d.lastSeen) / 1000).toInt()
        val sub = buildString {
            append(d.address)
            append(" · ").append(d.kindLabel)
            append(" · ").append(formatDistance(d.estimatedDistanceMeters()))
            if (ago >= 2) append(" · vor ${ago}s")
        }
        subPaint.alpha = alpha
        canvas.drawText(fit(sub, subPaint, textRight - left), left, rect.top + dp(42f), subPaint)

        // Stärkebalken
        val barTop = rect.top + dp(52f)
        val barBottom = barTop + dp(6f)
        canvas.drawRoundRect(left, barTop, textRight, barBottom, dp(3f), dp(3f), trackPaint)
        barPaint.color = sigColor
        barPaint.alpha = alpha
        val frac = signalFraction(rssi).coerceAtLeast(0.03f)
        canvas.drawRoundRect(left, barTop, left + (textRight - left) * frac, barBottom, dp(3f), dp(3f), barPaint)

        // dBm-Wert
        dbmPaint.color = sigColor
        dbmPaint.alpha = alpha
        val right = rect.right - dp(12f)
        canvas.drawText("$rssi dBm", right, rect.top + dp(27f), dbmPaint)

        // Signalstufen-Symbol (5 Balken) + Text
        val bars = when {
            rssi >= -55 -> 5; rssi >= -67 -> 4; rssi >= -77 -> 3; rssi >= -87 -> 2; else -> 1
        }
        val bw = dp(5f)
        val gap = dp(3f)
        val baseY = rect.bottom - dp(12f)
        var bx = right - 5 * bw - 4 * gap
        for (i in 1..5) {
            val h = dp(4f) + i * dp(3.2f)
            barPaint.color = if (i <= bars) sigColor else Palette.grid
            barPaint.alpha = if (i <= bars) alpha else 255
            canvas.drawRoundRect(bx, baseY - h, bx + bw, baseY, dp(1.5f), dp(1.5f), barPaint)
            bx += bw + gap
        }
        qualPaint.color = if (stale) Palette.muted else Color.argb(220, 230, 237, 243)
        canvas.drawText(if (stale) "weg" else signalLabel(rssi), right - 5 * bw - 4 * gap - dp(6f), baseY, qualPaint)
    }

    private fun fit(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text, 0, end) + paint.measureText("…") > maxWidth) end--
        return text.substring(0, end) + "…"
    }
}
