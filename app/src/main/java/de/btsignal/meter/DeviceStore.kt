package de.btsignal.meter

import java.util.EnumSet
import kotlin.math.pow
import kotlin.math.roundToInt

/** Wie lange die RSSI-Historie im Diagramm zurückreicht. */
const val HISTORY_MS = 60_000L

/** Ab wann ein Gerät als "nicht mehr gesehen" gilt (ausgegraut). */
const val STALE_MS = 10_000L

/** Nach dieser Zeit ohne Signal wird ein Gerät aus der Liste entfernt. */
const val REMOVE_MS = 60_000L

enum class Kind { BLE, CLASSIC }

data class RssiSample(val time: Long, val rssi: Int)

class TrackedDevice(val address: String, val color: Int, val slot: Int = 0) {
    var name: String? = null
    /** Aus den Advertising-Daten abgeleitete Geräteart/Hersteller, falls kein Name gesendet wird. */
    var vendor: String? = null
    /** Offizieller Herstellername laut Bluetooth-SIG-Datenbank. */
    var manufacturer: String? = null
    var txPower: Int? = null
    val kinds: EnumSet<Kind> = EnumSet.noneOf(Kind::class.java)
    val samples = ArrayDeque<RssiSample>()
    var lastSeen = 0L
        private set
    var lastRssi = -127
        private set
    var minRssi = 0
        private set
    var maxRssi = -127
        private set
    var sampleCount = 0
        private set

    fun add(time: Long, rssi: Int) {
        samples.addLast(RssiSample(time, rssi))
        if (samples.size > 2000) samples.removeFirst()
        lastSeen = time
        lastRssi = rssi
        if (sampleCount == 0 || rssi < minRssi) minRssi = rssi
        if (rssi > maxRssi) maxRssi = rssi
        sampleCount++
    }

    fun trim(now: Long) {
        while (samples.isNotEmpty() && now - samples.first().time > HISTORY_MS) samples.removeFirst()
    }

    /** Gleitender Mittelwert über die letzten Messungen, glättet das starke RSSI-Rauschen. */
    val smoothedRssi: Int
        get() {
            if (samples.isEmpty()) return lastRssi
            val n = minOf(5, samples.size)
            var sum = 0
            for (i in samples.size - n until samples.size) sum += samples[i].rssi
            return (sum.toDouble() / n).roundToInt()
        }

    /**
     * Grobe Entfernungsschätzung (Log-Distance-Path-Loss-Modell).
     * Referenz: erwarteter RSSI in 1 m – aus gesendeter TX-Leistung (falls vorhanden) sonst -59 dBm.
     */
    fun estimatedDistanceMeters(): Double {
        val refAt1m = txPower?.let { it - 41 } ?: -59
        val pathLossExponent = 2.5
        return 10.0.pow((refAt1m - smoothedRssi) / (10 * pathLossExponent))
    }

    val hasName: Boolean get() = !name.isNullOrBlank()

    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: vendor ?: "Unbekanntes Gerät"

    val kindLabel: String
        get() = when {
            kinds.containsAll(listOf(Kind.BLE, Kind.CLASSIC)) -> "BLE + Klassisch"
            Kind.CLASSIC in kinds -> "Klassisch"
            else -> "BLE"
        }

    fun isStale(now: Long) = now - lastSeen > STALE_MS
}

class DeviceStore {
    private val devices = LinkedHashMap<String, TrackedDevice>()
    private var colorIndex = 0

    /** Vom Nutzer ausgewähltes Gerät (Adresse) – wird in den Grafiken hervorgehoben. */
    var selected: String? = null

    var totalSamples = 0L
        private set

    /** Filter: nur Geräte mit gesendetem Namen anzeigen. */
    var namedOnly = false

    /** Filter: Mindest-Signalstärke in dBm (null = alle). */
    var minRssi: Int? = null

    fun update(
        address: String, name: String?, rssi: Int, txPower: Int?, kind: Kind, now: Long,
        vendor: String? = null,
        manufacturer: String? = null,
    ) {
        val device = devices.getOrPut(address) {
            val slot = colorIndex++
            TrackedDevice(address, Palette.device[slot % Palette.device.size], slot)
        }
        if (!name.isNullOrBlank()) device.name = name
        if (txPower != null) device.txPower = txPower
        if (vendor != null) device.vendor = vendor
        if (manufacturer != null) device.manufacturer = manufacturer
        device.kinds.add(kind)
        device.add(now, rssi)
        totalSamples++
    }

    fun prune(now: Long) {
        val it = devices.values.iterator()
        while (it.hasNext()) {
            val d = it.next()
            if (now - d.lastSeen > REMOVE_MS) {
                if (d.address == selected) selected = null
                it.remove()
            } else {
                d.trim(now)
            }
        }
    }

    /** Aktive Geräte zuerst, darin nach Signalstärke absteigend. */
    fun sortedByStrength(now: Long): List<TrackedDevice> =
        devices.values.sortedWith(compareBy<TrackedDevice>({ it.isStale(now) }, { -it.smoothedRssi }))

    fun passesFilter(d: TrackedDevice): Boolean =
        (!namedOnly || d.hasName) && (minRssi?.let { d.smoothedRssi >= it } ?: true)

    /** Wie [sortedByStrength], aber nur Geräte, die den Filter passieren (für Liste und Grafiken). */
    fun visible(now: Long): List<TrackedDevice> = sortedByStrength(now).filter(::passesFilter)

    val size: Int get() = devices.size

    fun get(address: String?): TrackedDevice? = address?.let { devices[it] }

    fun clear() {
        devices.clear()
        selected = null
        colorIndex = 0
        totalSamples = 0
    }
}
