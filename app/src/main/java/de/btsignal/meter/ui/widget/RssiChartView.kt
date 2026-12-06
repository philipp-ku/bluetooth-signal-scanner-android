package de.btsignal.meter.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import de.btsignal.meter.R
import de.btsignal.meter.domain.model.SignalQuality
import de.btsignal.meter.presentation.DeviceUiModel
import de.btsignal.meter.ui.theme.Palette
import de.btsignal.meter.ui.theme.SignalScale
import de.btsignal.meter.ui.theme.dp
import de.btsignal.meter.ui.theme.sp

/** Line chart: RSSI history of the strongest devices over the history window. */
class RssiChartView(context: Context) : View(context) {

    private var devices: List<DeviceUiModel> = emptyList()
    private var windowMs = 60_000L

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.GRID
        strokeWidth = dp(1f)
    }
    private val axisLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT_MUTED
        textSize = sp(10f)
    }
    private val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = sp(11f) }
    private val bandPaint = Paint()
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT_MUTED
        textSize = sp(14f)
        textAlign = Paint.Align.CENTER
    }
    private val path = Path()
    private val plot = RectF()

    /**
     * @param devices the devices, strongest first.
     * @param windowMs time span of the x axis.
     */
    fun render(devices: List<DeviceUiModel>, windowMs: Long) {
        this.devices = devices
        this.windowMs = windowMs
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Palette.SURFACE)
        plot.set(dp(36f), dp(50f), width - dp(10f), height - dp(20f))
        if (plot.width() <= 0 || plot.height() <= 0) return

        drawQualityBands(canvas)
        drawRssiGrid(canvas)
        drawTimeGrid(canvas)

        val lines = devicesToDraw()
        if (lines.isEmpty()) {
            canvas.drawText(context.getString(R.string.chart_empty), plot.centerX(), plot.centerY(), emptyPaint)
            return
        }
        val hasSelection = lines.any { it.isSelected }
        drawLines(canvas, lines.sortedBy { it.isSelected }, hasSelection)
        drawLegend(canvas, lines, hasSelection)
    }

    /** The strongest active devices plus the selected one, if any. */
    private fun devicesToDraw(): List<DeviceUiModel> {
        val strongest = devices.filter { !it.isStale }.take(MAX_LINES)
        val selected = devices.firstOrNull { it.isSelected }
        return if (selected == null || selected in strongest) strongest else strongest + selected
    }

    private fun yOf(rssi: Int): Float = plot.bottom - SignalScale.fraction(rssi) * plot.height()

    private fun xOf(ageMs: Long): Float = plot.right - ageMs.toFloat() / windowMs * plot.width()

    private fun drawQualityBands(canvas: Canvas) {
        val edges = SignalScale.qualityBandEdges
        for (i in 0 until edges.size - 1) {
            bandPaint.color = Palette.signalColor(SignalQuality.of(edges[i] - 1))
            bandPaint.alpha = BAND_ALPHA
            canvas.drawRect(plot.left, yOf(edges[i]), plot.right, yOf(edges[i + 1]), bandPaint)
        }
    }

    private fun drawRssiGrid(canvas: Canvas) {
        axisLabelPaint.textAlign = Paint.Align.RIGHT
        for (db in SignalScale.MAX_RSSI downTo SignalScale.MIN_RSSI step SignalScale.GRID_STEP_DB) {
            val y = yOf(db)
            canvas.drawLine(plot.left, y, plot.right, y, gridPaint)
            canvas.drawText("$db", plot.left - dp(4f), y + dp(3.5f), axisLabelPaint)
        }
        axisLabelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(context.getString(R.string.chart_unit), dp(4f), plot.top - dp(6f), axisLabelPaint)
    }

    private fun drawTimeGrid(canvas: Canvas) {
        axisLabelPaint.textAlign = Paint.Align.CENTER
        val windowSeconds = (windowMs / 1000).toInt()
        for (seconds in 0..windowSeconds step TIME_GRID_STEP_SECONDS) {
            val x = xOf(seconds * 1000L)
            canvas.drawLine(x, plot.top, x, plot.bottom, gridPaint)
            val label = if (seconds == 0) {
                context.getString(R.string.chart_now)
            } else {
                context.getString(R.string.chart_seconds_ago, seconds)
            }
            canvas.drawText(label, x.coerceIn(plot.left + dp(10f), plot.right - dp(12f)), plot.bottom + dp(14f), axisLabelPaint)
        }
    }

    private fun drawLines(canvas: Canvas, lines: List<DeviceUiModel>, hasSelection: Boolean) {
        canvas.save()
        canvas.clipRect(plot.left, plot.top - dp(4f), plot.right + dp(4f), plot.bottom + dp(4f))
        for (device in lines) {
            if (device.history.isEmpty()) continue
            val alpha = if (hasSelection && !device.isSelected) FADED_ALPHA else OPAQUE
            linePaint.color = device.color
            linePaint.alpha = alpha
            linePaint.strokeWidth = dp(if (device.isSelected) 3.5f else 2f)
            path.reset()
            device.history.forEachIndexed { index, point ->
                if (index == 0) path.moveTo(xOf(point.ageMs), yOf(point.rssi)) else path.lineTo(xOf(point.ageMs), yOf(point.rssi))
            }
            canvas.drawPath(path, linePaint)
            val latest = device.history.last()
            dotPaint.color = device.color
            dotPaint.alpha = alpha
            canvas.drawCircle(xOf(latest.ageMs), yOf(latest.rssi), dp(if (device.isSelected) 5f else 3.5f), dotPaint)
        }
        canvas.restore()
    }

    /** Legend in up to two lines above the chart. */
    private fun drawLegend(canvas: Canvas, lines: List<DeviceUiModel>, hasSelection: Boolean) {
        var x = plot.left
        var y = dp(16f)
        for (device in lines) {
            val label = device.legendLabel.ellipsize(LEGEND_MAX_CHARS)
            val entryWidth = dp(14f) + legendPaint.measureText(label) + dp(10f)
            if (x + entryWidth > width) {
                if (y > dp(20f)) break
                x = plot.left
                y += dp(17f)
            }
            dotPaint.color = device.color
            dotPaint.alpha = if (hasSelection && !device.isSelected) LEGEND_FADED_ALPHA else OPAQUE
            canvas.drawCircle(x + dp(5f), y - dp(4f), dp(4.5f), dotPaint)
            legendPaint.color = if (device.isSelected) Color.WHITE else Palette.TEXT
            legendPaint.isFakeBoldText = device.isSelected
            canvas.drawText(label, x + dp(13f), y, legendPaint)
            x += entryWidth
        }
    }

    private companion object {
        const val MAX_LINES = 8
        const val TIME_GRID_STEP_SECONDS = 10
        const val LEGEND_MAX_CHARS = 12
        const val BAND_ALPHA = 20
        const val FADED_ALPHA = 70
        const val LEGEND_FADED_ALPHA = 90
        const val OPAQUE = 255
    }
}
