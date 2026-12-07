package de.btsignal.meter.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import de.btsignal.meter.R
import de.btsignal.meter.presentation.DisplayMode
import de.btsignal.meter.presentation.ScanUiState
import de.btsignal.meter.ui.theme.Palette
import de.btsignal.meter.ui.theme.dp
import de.btsignal.meter.ui.theme.dpInt
import de.btsignal.meter.ui.widget.DeviceListAdapter
import de.btsignal.meter.ui.widget.RadarView
import de.btsignal.meter.ui.widget.RssiChartView

/**
 * Builds the user interface in code and displays a [ScanUiState]. Contains no logic.
 *
 * @param context used to create the views.
 * @param listener receives all user actions.
 */
class ScanScreen(private val context: Context, private val listener: Listener) {

    /** User actions on the screen. */
    interface Listener {
        /** The start/stop button was tapped. */
        fun onStartStopClicked()

        /** The status line was tapped. */
        fun onStatusClicked()

        /** A chart was selected. */
        fun onDisplayModeSelected(mode: DisplayMode)

        /** The Bluetooth Classic switch was toggled. */
        fun onClassicDiscoveryToggled(enabled: Boolean)

        /** The "named devices only" filter was toggled. */
        fun onNamedOnlyToggled(enabled: Boolean)

        /** The minimum signal strength button was tapped. */
        fun onMinimumRssiClicked()

        /** The clear button was tapped. */
        fun onClearClicked()

        /** A device was tapped in the list or radar; `null` for a tap outside any device. */
        fun onDeviceTapped(address: String?)

        /** The "Open-source licenses" link was tapped. */
        fun onLicensesClicked()
    }

    private val padding = context.dpInt(12f)
    private val listAdapter = DeviceListAdapter()

    private val statusText = text(sizeSp = 12f, color = Palette.TEXT_MUTED).apply {
        setOnClickListener { listener.onStatusClicked() }
    }
    private val startStopButton = Button(context).apply {
        isAllCaps = false
        setTextColor(Palette.BACKGROUND)
        typeface = Typeface.DEFAULT_BOLD
        setOnClickListener { listener.onStartStopClicked() }
    }
    private val historyTab = tab(R.string.mode_history) { listener.onDisplayModeSelected(DisplayMode.HISTORY) }
    private val radarTab = tab(R.string.mode_radar) { listener.onDisplayModeSelected(DisplayMode.RADAR) }
    private val classicCheckBox = checkBox(R.string.option_classic) { listener.onClassicDiscoveryToggled(it) }
    private val namedOnlyCheckBox = checkBox(R.string.filter_named_only) { listener.onNamedOnlyToggled(it) }
    private val minimumRssiChip = text(sizeSp = 13f, color = Palette.TEXT).apply {
        gravity = Gravity.CENTER
        setPadding(context.dpInt(12f), context.dpInt(6f), context.dpInt(12f), context.dpInt(6f))
        background = roundedBackground(Palette.SURFACE, radiusDp = 15f, strokeColor = Palette.GRID)
        setOnClickListener { listener.onMinimumRssiClicked() }
    }
    private val licensesLink = text(sizeSp = 12f, color = Palette.TEXT_MUTED).apply {
        setText(R.string.licenses_link)
        gravity = Gravity.CENTER
        setPadding(padding, context.dpInt(10f), padding, context.dpInt(10f))
        setOnClickListener { listener.onLicensesClicked() }
    }
    private val chart = RssiChartView(context).apply { setOnClickListener { listener.onDeviceTapped(null) } }
    private val radar = RadarView(context).apply { onDeviceTapped = listener::onDeviceTapped }
    private val summaryText = text(sizeSp = 13f, color = Palette.TEXT).apply {
        setPadding(padding, context.dpInt(8f), padding, context.dpInt(2f))
    }
    private val selectionText = text(sizeSp = 12f, color = Palette.ACCENT).apply {
        setPadding(padding, context.dpInt(2f), padding, context.dpInt(2f))
    }

    /** The root view to be set as the activity's content. */
    val root: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(Palette.BACKGROUND)
        applySystemBarInsets()
        addView(header())
        addView(modeBar())
        addView(filterBar())
        addView(graphArea(), LinearLayout.LayoutParams(MATCH, 0, GRAPH_WEIGHT))
        addView(summaryText)
        addView(selectionText)
        addView(deviceList(), LinearLayout.LayoutParams(MATCH, 0, LIST_WEIGHT))
        addView(licensesLink)
    }

    /** Shows the given state in all views. */
    fun render(state: ScanUiState) {
        statusText.text = state.status.text
        renderStartStop(state.isScanning)
        renderDisplayMode(state.displayMode)
        classicCheckBox.setCheckedSilently(state.classicDiscoveryEnabled)
        namedOnlyCheckBox.setCheckedSilently(state.filter.namedOnly)
        minimumRssiChip.text = state.filter.minimumRssiLabel
        minimumRssiChip.setTextColor(if (state.filter.minimumRssiActive) Palette.ACCENT else Palette.TEXT)

        chart.render(state.devices, state.historyWindowMs)
        radar.render(state.devices)
        listAdapter.submit(state.devices)
        summaryText.text = state.summary
        selectionText.text = state.selectionDetail
        selectionText.visibility = if (state.selectionDetail == null) View.GONE else View.VISIBLE
    }

    /** Runs the radar animation only while the screen is visible. */
    fun onVisibilityChanged(visible: Boolean) {
        radar.isAnimating = visible && radar.visibility == View.VISIBLE
    }

    // --- Layout ---------------------------------------------------------------------------------

    private fun header() = row(top = padding, bottom = context.dpInt(4f)).apply {
        val titleBlock = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(
                text(sizeSp = 20f, color = Palette.TEXT).apply {
                    setText(R.string.screen_title)
                    typeface = Typeface.DEFAULT_BOLD
                },
            )
            addView(statusText)
        }
        addView(titleBlock, LinearLayout.LayoutParams(0, WRAP, 1f))
        addView(startStopButton, LinearLayout.LayoutParams(context.dpInt(104f), context.dpInt(44f)))
    }

    private fun modeBar() = row(top = context.dpInt(4f), bottom = context.dpInt(6f)).apply {
        addView(historyTab, LinearLayout.LayoutParams(context.dpInt(84f), context.dpInt(34f)))
        addView(
            radarTab,
            LinearLayout.LayoutParams(context.dpInt(84f), context.dpInt(34f)).apply {
                leftMargin = context.dpInt(6f)
            },
        )
        addView(spacer())
        addView(classicCheckBox)
    }

    private fun filterBar() = row(top = 0, bottom = context.dpInt(6f)).apply {
        addView(namedOnlyCheckBox)
        addView(minimumRssiChip, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = context.dpInt(6f) })
        addView(spacer())
        addView(
            text(sizeSp = 13f, color = Palette.ACCENT).apply {
                setText(R.string.action_clear)
                setPadding(context.dpInt(10f), context.dpInt(8f), context.dpInt(4f), context.dpInt(8f))
                setOnClickListener { listener.onClearClicked() }
            },
        )
    }

    private fun graphArea() = FrameLayout(context).apply {
        setPadding(padding, 0, padding, 0)
        addView(chart, FrameLayout.LayoutParams(MATCH, MATCH))
        addView(radar, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun deviceList() = ListView(context).apply {
        adapter = listAdapter
        divider = null
        selector = GradientDrawable()
        setOnItemClickListener { _, _, position, _ -> listener.onDeviceTapped(listAdapter.getItem(position).address) }
    }

    // --- Rendering ---------------------------------------------------------------------------------

    private fun renderStartStop(isScanning: Boolean) {
        startStopButton.setText(if (isScanning) R.string.action_stop else R.string.action_start)
        startStopButton.background = roundedBackground(
            if (isScanning) Palette.ACTION_STOP else Palette.ACTION_START,
            radiusDp = 22f,
        )
    }

    private fun renderDisplayMode(mode: DisplayMode) {
        val radarVisible = mode == DisplayMode.RADAR
        chart.visibility = if (radarVisible) View.GONE else View.VISIBLE
        radar.visibility = if (radarVisible) View.VISIBLE else View.GONE
        radar.isAnimating = radarVisible
        styleTab(historyTab, active = !radarVisible)
        styleTab(radarTab, active = radarVisible)
    }

    private fun styleTab(tab: TextView, active: Boolean) {
        tab.background = roundedBackground(if (active) Palette.ACCENT else Palette.SURFACE, radiusDp = 17f)
        tab.setTextColor(if (active) Palette.BACKGROUND else Palette.TEXT)
        tab.typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    // --- Building blocks -----------------------------------------------------------------------------

    private fun row(top: Int, bottom: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(padding, top, padding, bottom)
    }

    private fun spacer() = View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }

    private fun text(sizeSp: Float, color: Int) = TextView(context).apply {
        textSize = sizeSp
        setTextColor(color)
    }

    private fun tab(labelRes: Int, onClick: () -> Unit) = text(sizeSp = 14f, color = Palette.TEXT).apply {
        setText(labelRes)
        gravity = Gravity.CENTER
        setOnClickListener { onClick() }
    }

    private fun checkBox(labelRes: Int, onToggle: (Boolean) -> Unit) = CheckBox(context).apply {
        setText(labelRes)
        setTextColor(Palette.TEXT)
        textSize = 13f
        setOnCheckedChangeListener { view, checked -> if (view.isPressed || view.tag != SILENT) onToggle(checked) }
    }

    /** Sets the check mark without triggering the listener (the display only follows the state). */
    private fun CheckBox.setCheckedSilently(checked: Boolean) {
        if (isChecked == checked) return
        tag = SILENT
        isChecked = checked
        tag = null
    }

    private fun roundedBackground(color: Int, radiusDp: Float, strokeColor: Int? = null) = GradientDrawable().apply {
        cornerRadius = context.dp(radiusDp)
        setColor(color)
        strokeColor?.let { setStroke(context.dpInt(1f), it) }
    }

    /** Edge-to-edge (Android 15+): keeps content clear of the status and navigation bars. */
    private fun View.applySystemBarInsets() {
        setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom,
                )
            }
            insets
        }
    }

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        const val GRAPH_WEIGHT = 1f
        const val LIST_WEIGHT = 1.25f

        /** View tag marking programmatic check changes. */
        const val SILENT = "silent"
    }
}
