package de.btsignal.meter

import android.bluetooth.BluetoothClass
import android.bluetooth.le.ScanRecord

/** Ergebnis der Namensauflösung für ein Gerät ohne eigenen Namen. */
data class Identity(
    /** Kurze Bezeichnung für die Anzeige, z. B. "Smartwatch · Garmin". */
    val label: String?,
    /** Vollständiger offizieller Herstellername laut Bluetooth SIG. */
    val manufacturer: String?,
)

/**
 * Leitet aus den Advertising-Daten ab, um welches Gerät es sich vermutlich handelt.
 * Reihenfolge: bekannte Sonderfälle (Apple-Typen, Fast Pair …) → Gerätekategorie (Appearance)
 * + Hersteller → Hersteller → Dienst – alles über die offizielle Bluetooth-SIG-Datenbank.
 */
object Vendors {

    /** Dienste mit klarer Bedeutung, die besser beschrieben werden als nur mit dem Firmennamen. */
    private val knownServices = mapOf(
        0xFE2C to "Google Fast Pair",
        0xFD6F to "Corona-Warn/Exposure-Notification",
        0xFEAA to "Eddystone-Beacon",
        0xFEED to "Tile-Tracker",
        0xFD5A to "Samsung SmartThings Find",
        0x180D to "Pulsmesser",
        0x1812 to "Eingabegerät (Tastatur/Maus)",
        0x181A to "Umweltsensor",
        0x1816 to "Fahrradsensor",
        0x1826 to "Fitnessgerät",
    )

    private const val BASE_UUID_LSB = -0x7fffff7fa064cb05L // 0x800000805F9B34FB
    private const val AD_TYPE_APPEARANCE = 0x19

    fun forService(shortUuid: Int): String? =
        knownServices[shortUuid]
            ?: SigDatabase.serviceName(shortUuid)
            ?: SigDatabase.memberUuidOwner(shortUuid)?.let { "Dienst von ${SigDatabase.shortCompany(it)}" }

    /** Sonderfälle, bei denen der Typ-Byte mehr verrät als der Firmenname. */
    private fun special(companyId: Int, data: ByteArray?): String? {
        val type = data?.firstOrNull()?.toInt()?.and(0xFF)
        return when (companyId) {
            0x004C -> when (type) {
                0x02 -> "iBeacon"
                0x05 -> "Apple · AirDrop"
                0x07 -> "Apple · AirPods/Beats"
                0x09 -> "Apple · AirPlay"
                0x0C -> "Apple · Handoff (iPhone/Mac)"
                0x10 -> "Apple · iPhone/iPad/Mac"
                0x12 -> "Apple · AirTag/Wo ist?"
                else -> null
            }
            0x0006 -> if (type == 0x03) "Microsoft · Swift Pair" else "Microsoft · Windows-Gerät"
            else -> null
        }
    }

    fun forManufacturer(companyId: Int, data: ByteArray?): String =
        special(companyId, data)
            ?: SigDatabase.company(companyId)?.let { "Gerät von ${SigDatabase.shortCompany(it)}" }
            ?: "Hersteller 0x%04X".format(companyId)

    /** Liest den Appearance-Wert (AD-Typ 0x19) aus den rohen Advertising-Daten. */
    fun parseAppearance(raw: ByteArray?): Int? {
        raw ?: return null
        var i = 0
        while (i < raw.size) {
            val len = raw[i].toInt() and 0xFF
            // Struktur: [Länge][Typ][Daten …], Länge zählt Typ + Daten
            if (len == 0 || i + len >= raw.size) break
            val type = raw[i + 1].toInt() and 0xFF
            if (type == AD_TYPE_APPEARANCE && len >= 3) {
                return (raw[i + 2].toInt() and 0xFF) or ((raw[i + 3].toInt() and 0xFF) shl 8)
            }
            i += len + 1
        }
        return null
    }

    fun identify(
        companyId: Int?,
        manufacturerData: ByteArray?,
        serviceUuids16: List<Int>,
        appearanceValue: Int?,
    ): Identity {
        val companyFull = companyId?.let { SigDatabase.company(it) }
            ?: serviceUuids16.firstNotNullOfOrNull { SigDatabase.memberUuidOwner(it) }
        val companyShort = companyFull?.let { SigDatabase.shortCompany(it) }
        val appearance = appearanceValue?.let { SigDatabase.appearance(it) }

        val label = companyId?.let { special(it, manufacturerData) }
            ?: serviceUuids16.firstNotNullOfOrNull { knownServices[it] }
            ?: when {
                appearance != null && companyShort != null -> "$appearance · $companyShort"
                appearance != null -> appearance
                companyId != null -> forManufacturer(companyId, manufacturerData)
                else -> serviceUuids16.firstNotNullOfOrNull { forService(it) }
            }
        return Identity(label, companyFull)
    }

    fun fromScanRecord(rec: ScanRecord?): Identity? {
        rec ?: return null
        val shorts = buildList {
            rec.serviceUuids?.let { addAll(it) }
            rec.serviceData?.keys?.let { addAll(it) }
        }.mapNotNull { pu ->
            val u = pu.uuid
            if (u.leastSignificantBits == BASE_UUID_LSB && (u.mostSignificantBits and 0xFFFFFFFFL) == 0x1000L) {
                ((u.mostSignificantBits ushr 32) and 0xFFFF).toInt()
            } else {
                null
            }
        }.distinct()
        val msd = rec.manufacturerSpecificData
        val cid = if (msd != null && msd.size() > 0) msd.keyAt(0) else null
        val data = if (msd != null && msd.size() > 0) msd.valueAt(0) else null
        val id = identify(cid, data, shorts, parseAppearance(rec.bytes))
        return if (id.label == null && id.manufacturer == null) null else id
    }

    fun fromDeviceClass(major: Int): String? = when (major) {
        BluetoothClass.Device.Major.PHONE -> "Telefon"
        BluetoothClass.Device.Major.COMPUTER -> "Computer"
        BluetoothClass.Device.Major.AUDIO_VIDEO -> "Audio-/Video-Gerät"
        BluetoothClass.Device.Major.PERIPHERAL -> "Eingabegerät"
        BluetoothClass.Device.Major.WEARABLE -> "Wearable"
        BluetoothClass.Device.Major.IMAGING -> "Drucker/Kamera"
        BluetoothClass.Device.Major.HEALTH -> "Gesundheitsgerät"
        BluetoothClass.Device.Major.TOY -> "Spielzeug"
        BluetoothClass.Device.Major.NETWORKING -> "Netzwerkgerät"
        else -> null
    }
}
