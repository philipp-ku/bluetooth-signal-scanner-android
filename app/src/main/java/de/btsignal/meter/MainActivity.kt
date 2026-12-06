package de.btsignal.meter

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

class MainActivity : Activity() {

    private val store = DeviceStore()
    private lateinit var scanner: BtScanner

    private lateinit var chart: RssiChartView
    private lateinit var radar: RadarView
    private lateinit var listAdapter: DeviceAdapter
    private lateinit var startButton: Button
    private lateinit var statusText: TextView
    private lateinit var summaryText: TextView
    private lateinit var detailText: TextView
    private lateinit var tabChart: TextView
    private lateinit var tabRadar: TextView
    private lateinit var minRssiChip: TextView

    private var showRadar = false
    private var resumeScanOnStart = false

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SigDatabase.init(this)
        scanner = BtScanner(this, store) { msg -> statusText.text = msg }
        loadFilters()
        @Suppress("DEPRECATION")
        window.statusBarColor = Palette.bg
        @Suppress("DEPRECATION")
        window.navigationBarColor = Palette.bg
        setContentView(buildUi())
        if (savedInstanceState == null) startScanFlow()
    }

    override fun onStart() {
        super.onStart()
        handler.post(ticker)
        if (resumeScanOnStart) {
            resumeScanOnStart = false
            startScanFlow()
        }
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(ticker)
        radar.animate = false
        if (scanner.isRunning) {
            stopScan()
            resumeScanOnStart = true
        }
    }

    override fun onDestroy() {
        scanner.stop()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- Scan-Steuerung

    private fun requiredPermissions(): List<String> =
        if (Build.VERSION.SDK_INT >= 31) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION,
            )
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    private fun missingPermissions() =
        requiredPermissions().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

    private fun startScanFlow() {
        val adapter = scanner.adapter
        if (adapter == null) {
            statusText.text = "Dieses Gerät hat kein Bluetooth"
            return
        }
        val missing = missingPermissions()
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), REQ_PERMISSIONS)
            return
        }
        if (!adapter.isEnabled) {
            statusText.text = "Bluetooth ist aus – bitte einschalten"
            try {
                @Suppress("DEPRECATION")
                startActivityForResult(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQ_ENABLE_BT)
            } catch (e: SecurityException) {
                statusText.text = "Bitte Bluetooth in den Einstellungen einschalten"
            }
            return
        }
        if (scanner.start()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (Build.VERSION.SDK_INT < 31 && !isLocationEnabled()) {
                statusText.text = "Scanne … Hinweis: Standort ist aus – Android liefert dann evtl. keine BLE-Treffer"
            }
        }
        updateButton()
    }

    private fun stopScan() {
        scanner.stop()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        statusText.text = "Gestoppt"
        updateButton()
    }

    private fun isLocationEnabled(): Boolean {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        return if (Build.VERSION.SDK_INT >= 28) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_PERMISSIONS) return
        val missing = missingPermissions()
        val critical = if (Build.VERSION.SDK_INT >= 31) {
            missing.filter { it != Manifest.permission.ACCESS_FINE_LOCATION }
        } else {
            missing
        }
        if (critical.isEmpty()) {
            startScanFlow()
            if (missing.isNotEmpty()) {
                statusText.text = "Scanne … ohne genauen Standort werden evtl. nicht alle Geräte gefunden"
            }
        } else {
            statusText.text = "Berechtigung „Geräte in der Nähe“/Standort fehlt – Tippen öffnet die Einstellungen"
            statusText.setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                )
            }
            updateButton()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_ENABLE_BT) {
            if (resultCode == RESULT_OK) startScanFlow() else statusText.text = "Bluetooth bleibt aus"
        }
    }

    // ---------------------------------------------------------------- Aktualisierung

    private fun refresh() {
        val now = SystemClock.elapsedRealtime()
        store.prune(now)
        val devices = store.visible(now)
        listAdapter.submit(devices, now)

        val active = devices.count { !it.isStale(now) }
        val strongest = devices.firstOrNull { !it.isStale(now) }
        val hidden = store.size - devices.size
        summaryText.text = buildString {
            append("$active aktiv · ${devices.size} angezeigt")
            if (hidden > 0) append(" · $hidden ausgefiltert")
            if (strongest != null) append(" · stärkstes: ${ellipsize(strongest.displayName, 18)} (${strongest.smoothedRssi} dBm)")
        }

        val sel = store.get(store.selected)
        if (sel != null) {
            detailText.visibility = View.VISIBLE
            detailText.text = "▶ ${sel.displayName}: aktuell ${sel.smoothedRssi} dBm · min ${sel.minRssi} / max ${sel.maxRssi} dBm · " +
                "${formatDistance(sel.estimatedDistanceMeters())} · ${sel.sampleCount} Messungen" +
                (sel.txPower?.let { " · TX $it dBm" } ?: "") +
                (sel.manufacturer?.let { " · Hersteller: $it" } ?: "")
        } else {
            detailText.visibility = View.GONE
        }

        if (showRadar) radar.invalidate() else chart.invalidate()
    }

    private fun toggleSelection(address: String?) {
        store.selected = if (address == null || store.selected == address) null else address
        refresh()
    }

    // ---------------------------------------------------------------- UI-Aufbau (ohne XML)

    @SuppressLint("SetTextI18n")
    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Palette.bg)
        }
        // Systemleisten berücksichtigen (Edge-to-Edge ab Android 15)
        root.setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(i.left, i.top, i.right, i.bottom)
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }

        val pad = dpi(12f)

        // Kopfzeile
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, pad, pad, dpi(4f))
        }
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(TextView(this).apply {
            text = "Bluetooth-Signalmesser"
            setTextColor(Palette.text)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        })
        statusText = TextView(this).apply {
            text = "Bereit"
            setTextColor(Palette.muted)
            textSize = 12f
        }
        titleBox.addView(statusText)
        header.addView(titleBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        startButton = Button(this).apply {
            isAllCaps = false
            setTextColor(Palette.bg)
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener { if (scanner.isRunning) stopScan() else startScanFlow() }
        }
        header.addView(startButton, LinearLayout.LayoutParams(dpi(104f), dpi(44f)))
        root.addView(header)

        // Tabs + Optionen
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, dpi(4f), pad, dpi(6f))
        }
        tabChart = makeTab("Verlauf") { setRadar(false) }
        tabRadar = makeTab("Radar") { setRadar(true) }
        controls.addView(tabChart, LinearLayout.LayoutParams(dpi(84f), dpi(34f)))
        controls.addView(tabRadar, LinearLayout.LayoutParams(dpi(84f), dpi(34f)).apply { leftMargin = dpi(6f) })
        controls.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        controls.addView(CheckBox(this).apply {
            text = "Klassisch"
            setTextColor(Palette.text)
            textSize = 13f
            isChecked = true
            setOnCheckedChangeListener { _, checked -> scanner.classicEnabled = checked }
        })
        root.addView(controls)

        // Filterzeile
        val filters = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, 0, pad, dpi(6f))
        }
        filters.addView(CheckBox(this).apply {
            text = "Nur mit Namen"
            setTextColor(Palette.text)
            textSize = 13f
            isChecked = store.namedOnly
            setOnCheckedChangeListener { _, checked ->
                store.namedOnly = checked
                saveFilters()
                refresh()
            }
        })
        minRssiChip = TextView(this).apply {
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Palette.text)
            setPadding(dpi(12f), dpi(6f), dpi(12f), dpi(6f))
            background = GradientDrawable().apply {
                cornerRadius = dp(15f)
                setColor(Palette.surface)
                setStroke(dpi(1f), Palette.grid)
            }
            setOnClickListener {
                val i = MIN_RSSI_STEPS.indexOf(store.minRssi)
                store.minRssi = MIN_RSSI_STEPS[(i + 1) % MIN_RSSI_STEPS.size]
                saveFilters()
                updateMinRssiChip()
                refresh()
            }
        }
        filters.addView(minRssiChip, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dpi(6f) })
        filters.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        filters.addView(TextView(this).apply {
            text = "Leeren"
            setTextColor(Palette.accent)
            textSize = 13f
            setPadding(dpi(10f), dpi(8f), dpi(4f), dpi(8f))
            setOnClickListener {
                store.clear()
                refresh()
            }
        })
        root.addView(filters)
        updateMinRssiChip()

        // Grafikbereich
        chart = RssiChartView(this, store)
        radar = RadarView(this, store).apply { onDeviceTapped = { toggleSelection(it) } }
        chart.setOnClickListener { toggleSelection(null) }
        val graphFrame = FrameLayout(this).apply {
            setPadding(pad, 0, pad, 0)
            addView(chart, FrameLayout.LayoutParams(-1, -1))
            addView(radar, FrameLayout.LayoutParams(-1, -1))
            clipToOutline = true
        }
        root.addView(graphFrame, LinearLayout.LayoutParams(-1, 0, 1f))

        summaryText = TextView(this).apply {
            setTextColor(Palette.text)
            textSize = 13f
            setPadding(pad, dpi(8f), pad, dpi(2f))
        }
        root.addView(summaryText)
        detailText = TextView(this).apply {
            setTextColor(Palette.accent)
            textSize = 12f
            setPadding(pad, dpi(2f), pad, dpi(2f))
            visibility = View.GONE
        }
        root.addView(detailText)

        // Geräteliste
        listAdapter = DeviceAdapter()
        val list = ListView(this).apply {
            adapter = listAdapter
            divider = null
            selector = GradientDrawable().apply { setColor(0) }
            setOnItemClickListener { _, _, position, _ -> toggleSelection(listAdapter.getItem(position).address) }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1.25f))

        setRadar(false)
        updateButton()
        return root
    }

    private fun makeTab(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        textSize = 14f
        setOnClickListener { onClick() }
    }

    private fun styleTab(tab: TextView, active: Boolean) {
        tab.background = GradientDrawable().apply {
            cornerRadius = dp(17f)
            setColor(if (active) Palette.accent else Palette.surface)
        }
        tab.setTextColor(if (active) Palette.bg else Palette.text)
        tab.typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun setRadar(radarOn: Boolean) {
        showRadar = radarOn
        chart.visibility = if (radarOn) View.GONE else View.VISIBLE
        radar.visibility = if (radarOn) View.VISIBLE else View.GONE
        radar.animate = radarOn
        styleTab(tabChart, !radarOn)
        styleTab(tabRadar, radarOn)
    }

    private fun updateMinRssiChip() {
        minRssiChip.text = store.minRssi?.let { "Signal ≥ $it dBm" } ?: "Signal: alle"
        minRssiChip.setTextColor(if (store.minRssi != null) Palette.accent else Palette.text)
    }

    private fun loadFilters() {
        val p = getSharedPreferences("filter", MODE_PRIVATE)
        store.namedOnly = p.getBoolean("namedOnly", false)
        store.minRssi = p.getInt("minRssi", 0).takeIf { it != 0 && it in MIN_RSSI_STEPS }
    }

    private fun saveFilters() {
        getSharedPreferences("filter", MODE_PRIVATE).edit()
            .putBoolean("namedOnly", store.namedOnly)
            .putInt("minRssi", store.minRssi ?: 0)
            .apply()
    }

    private fun updateButton() {
        val running = scanner.isRunning
        startButton.text = if (running) "Stopp" else "Start"
        startButton.background = GradientDrawable().apply {
            cornerRadius = dp(22f)
            setColor(if (running) Palette.weak else Palette.excellent)
        }
    }

    // ---------------------------------------------------------------- Listen-Adapter

    private inner class DeviceAdapter : BaseAdapter() {
        private var items: List<TrackedDevice> = emptyList()
        private var now = 0L

        fun submit(devices: List<TrackedDevice>, now: Long) {
            items = devices
            this.now = now
            notifyDataSetChanged()
        }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = items[position].address.hashCode().toLong()
        override fun hasStableIds() = true

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val row = convertView as? DeviceRowView ?: DeviceRowView(this@MainActivity)
            val d = items[position]
            row.bind(d, now, d.address == store.selected)
            return row
        }
    }

    companion object {
        private const val REQ_PERMISSIONS = 1
        private const val REQ_ENABLE_BT = 2

        /** Stufen für den Mindestsignal-Filter (Tippen schaltet weiter). */
        private val MIN_RSSI_STEPS = listOf<Int?>(null, -90, -80, -70, -60)
    }
}
