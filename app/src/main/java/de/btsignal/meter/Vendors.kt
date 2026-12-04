package de.btsignal.meter

import android.bluetooth.BluetoothClass
import android.bluetooth.le.ScanRecord

/**
 * Leitet aus den Advertising-Daten ab, um welche Art Gerät es sich vermutlich handelt –
 * für Geräte, die keinen Namen senden (z. B. Smartphones, AirTags, Laptops).
 */
object Vendors {

    /** Bluetooth SIG Company Identifiers (Auswahl häufiger Hersteller). */
    private val companies = mapOf(
        0x0001 to "Nokia",
        0x0002 to "Intel",
        0x0006 to "Microsoft",
        0x000D to "Texas Instruments",
        0x000F to "Broadcom",
        0x001D to "Qualcomm",
        0x004C to "Apple",
        0x0057 to "Harman/JBL",
        0x0059 to "Nordic Semiconductor",
        0x0075 to "Samsung",
        0x0087 to "Garmin",
        0x009E to "Bose",
        0x00C4 to "LG",
        0x00E0 to "Google",
        0x012D to "Sony",
        0x0131 to "Cypress",
        0x0157 to "Huami/Amazfit",
        0x0171 to "Amazon",
        0x027D to "Huawei",
        0x02E5 to "Espressif",
        0x038F to "Xiaomi",
        0x0499 to "Ruuvi",
    )

    /** Bekannte 16-Bit-Service-UUIDs. */
    private val services = mapOf(
        0xFE2C to "Google Fast Pair",
        0xFD6F to "Corona-Warn/Exposure-Notification",
        0xFEAA to "Eddystone-Beacon",
        0xFE9F to "Google-Gerät",
        0xFEED to "Tile-Tracker",
        0xFD5A to "Samsung SmartTag",
        0xFE95 to "Xiaomi-Gerät",
        0x180D to "Pulsmesser",
        0x1812 to "Eingabegerät (Tastatur/Maus)",
        0x181A to "Umweltsensor",
        0x1816 to "Fahrradsensor",
        0x1826 to "Fitnessgerät",
    )

    private const val BASE_UUID_LSB = -0x7fffff7fa064cb05L // 0x800000805F9B34FB

    fun forService(shortUuid: Int): String? = services[shortUuid]

    fun forManufacturer(companyId: Int, data: ByteArray?): String {
        val type = data?.firstOrNull()?.toInt()?.and(0xFF)
        when (companyId) {
            0x004C -> return when (type) {
                0x02 -> "iBeacon"
                0x05 -> "Apple · AirDrop"
                0x07 -> "Apple · AirPods/Beats"
                0x09 -> "Apple · AirPlay"
                0x0C -> "Apple · Handoff (iPhone/Mac)"
                0x10 -> "Apple · iPhone/iPad/Mac"
                0x12 -> "Apple · AirTag/Wo ist?"
                else -> "Apple-Gerät"
            }
            0x0006 -> return if (type == 0x03) "Microsoft · Swift Pair" else "Microsoft · Windows-Gerät"
        }
        return companies[companyId]?.let { "$it-Gerät" } ?: "Hersteller 0x%04X".format(companyId)
    }

    fun fromScanRecord(rec: ScanRecord?): String? {
        rec ?: return null
        // Spezifische Dienste zuerst (z. B. Fast Pair, Tracker, Beacons)
        val uuids = buildList {
            rec.serviceUuids?.let { addAll(it) }
            rec.serviceData?.keys?.let { addAll(it) }
        }
        for (pu in uuids) {
            val u = pu.uuid
            if (u.leastSignificantBits == BASE_UUID_LSB && (u.mostSignificantBits and 0xFFFFFFFFL) == 0x1000L) {
                val short = ((u.mostSignificantBits ushr 32) and 0xFFFF).toInt()
                forService(short)?.let { return it }
            }
        }
        val msd = rec.manufacturerSpecificData
        if (msd != null && msd.size() > 0) return forManufacturer(msd.keyAt(0), msd.valueAt(0))
        return null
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
