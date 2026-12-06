package de.btsignal.meter.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import de.btsignal.meter.R
import de.btsignal.meter.domain.model.SignalQuality
import de.btsignal.meter.presentation.DeviceUiModel
import de.btsignal.meter.ui.theme.Palette
import de.btsignal.meter.ui.theme.SignalScale
import de.btsignal.meter.ui.theme.dp
import de.btsignal.meter.ui.theme.sp

/** One row of the device list: name, details, strength bar, dBm value and signal bars; drawn directly on the canvas. */
class DeviceRowView(context: Context) : View(context) {

    private var device: DeviceUiModel? = null

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.5f)
    }
    private val stripePaint = Paint()
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = sp(16f) }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT_MUTED
        textSize = sp(12f)
    }
    private val rssiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(20f)
        isFakeBoldText = true
        textAlign = Paint.Align.RIGHT
    }
    private val qualityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(11f)
        textAlign = Paint.Align.RIGHT
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.GRID }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val card = RectF()

    /** Area left of the signal block that holds title, subtitle and strength bar. */
    private val textArea = RectF()

    /** Shows the given device. */
    fun bind(device: DeviceUiModel) {
        this.device = device
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(ROW_HEIGHT_DP).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val device = device ?: return
        val alpha = if (device.isStale) STALE_ALPHA else OPAQUE
        val signalColor = if (device.isStale) Palette.TEXT_MUTED else Palette.signalColor(device.quality)

        drawCard(canvas, device, alpha)
        textArea.set(card.left + dp(14f), card.top, card.right - dp(RIGHT_BLOCK_WIDTH_DP), card.bottom)
        drawTexts(canvas, device, alpha)
        drawStrengthBar(canvas, device, alpha, signalColor)
        drawSignalBlock(canvas, device, alpha, signalColor)
    }

    private fun drawCard(canvas: Canvas, device: DeviceUiModel, alpha: Int) {
        val margin = dp(4f)
        card.set(margin * 2, margin, width - margin * 2, height - margin)
        val corner = dp(10f)
        backgroundPaint.color = if (device.isSelected) Palette.SURFACE_HIGHLIGHT else Palette.SURFACE
        canvas.drawRoundRect(card, corner, corner, backgroundPaint)
        if (device.isSelected) {
            outlinePaint.color = device.color
            canvas.drawRoundRect(card, corner, corner, outlinePaint)
        }
        // Color stripe = the device's color in chart and radar
        stripePaint.color = device.color
        stripePaint.alpha = alpha
        canvas.drawRect(card.left, card.top + dp(10f), card.left + dp(4f), card.bottom - dp(10f), stripePaint)
    }

    private fun drawTexts(canvas: Canvas, device: DeviceUiModel, alpha: Int) {
        val left = textArea.left
        val width = textArea.width()
        // Real names bold and bright, derived descriptions regular and muted
        titlePaint.isFakeBoldText = device.hasAdvertisedName
        titlePaint.color = if (device.hasAdvertisedName) Palette.TEXT else Palette.TEXT_DERIVED
        titlePaint.alpha = alpha
        canvas.drawText(titlePaint.fitText(device.title, width), left, card.top + dp(24f), titlePaint)
        subtitlePaint.alpha = alpha
        canvas.drawText(subtitlePaint.fitText(device.subtitle, width), left, card.top + dp(42f), subtitlePaint)
    }

    private fun drawStrengthBar(canvas: Canvas, device: DeviceUiModel, alpha: Int, color: Int) {
        val left = textArea.left
        val right = textArea.right
        val top = card.top + dp(52f)
        val bottom = top + dp(6f)
        val corner = dp(3f)
        canvas.drawRoundRect(left, top, right, bottom, corner, corner, trackPaint)
        barPaint.color = color
        barPaint.alpha = alpha
        val fraction = SignalScale.fraction(device.rssi).coerceAtLeast(MIN_BAR_FRACTION)
        canvas.drawRoundRect(left, top, left + (right - left) * fraction, bottom, corner, corner, barPaint)
    }

    private fun drawSignalBlock(canvas: Canvas, device: DeviceUiModel, alpha: Int, color: Int) {
        val right = card.right - dp(12f)
        rssiPaint.color = color
        rssiPaint.alpha = alpha
        canvas.drawText(context.getString(R.string.device_rssi, device.rssi), right, card.top + dp(27f), rssiPaint)

        val barWidth = dp(5f)
        val gap = dp(3f)
        val baseline = card.bottom - dp(12f)
        val maxBars = SignalQuality.EXCELLENT.bars
        val barsLeft = right - maxBars * barWidth - (maxBars - 1) * gap
        for (bar in 1..maxBars) {
            val active = bar <= device.quality.bars
            val x = barsLeft + (bar - 1) * (barWidth + gap)
            val barHeight = dp(4f) + bar * dp(3.2f)
            barPaint.color = if (active) color else Palette.GRID
            barPaint.alpha = if (active) alpha else OPAQUE
            canvas.drawRoundRect(x, baseline - barHeight, x + barWidth, baseline, dp(1.5f), dp(1.5f), barPaint)
        }
        qualityPaint.color = if (device.isStale) Palette.TEXT_MUTED else Palette.TEXT
        canvas.drawText(device.qualityLabel, barsLeft - dp(6f), baseline, qualityPaint)
    }

    private companion object {
        const val ROW_HEIGHT_DP = 76f
        const val RIGHT_BLOCK_WIDTH_DP = 104f
        const val MIN_BAR_FRACTION = 0.03f
        const val STALE_ALPHA = 110
        const val OPAQUE = 255
    }
}
