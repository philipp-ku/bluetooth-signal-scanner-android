package de.btsignal.meter

import android.content.Context
import java.io.InputStream

/**
 * Offizielle "Assigned Numbers" der Bluetooth SIG (Hersteller-IDs, UUIDs, Gerätekategorien).
 * Die Tabellen liegen in assets/sig/ und werden mit `./gradlew :app:updateSigDatabase` erneuert.
 */
object SigDatabase {

    @Volatile private var companies: Map<Int, String> = emptyMap()
    @Volatile private var memberUuids: Map<Int, String> = emptyMap()
    @Volatile private var serviceUuids: Map<Int, String> = emptyMap()
    @Volatile private var appearances: Map<Int, String> = emptyMap()

    @Volatile var isLoaded = false
        private set

    /** Datenstand laut SOURCE.txt, z. B. "2026-12-06". */
    @Volatile var dataDate: String? = null
        private set

    fun init(context: Context) {
        if (isLoaded) return
        val assets = context.applicationContext.assets
        load { name -> assets.open("sig/$name") }
    }

    @Synchronized
    fun load(open: (String) -> InputStream) {
        if (isLoaded) return
        companies = read(open("companies.tsv"))
        memberUuids = read(open("member_uuids.tsv"))
        serviceUuids = read(open("service_uuids.tsv"))
        appearances = read(open("appearance.tsv"))
        dataDate = try {
            open("SOURCE.txt").bufferedReader().useLines { lines ->
                lines.firstOrNull { it.startsWith("Stand:") }?.substringAfter(":")?.trim()
            }
        } catch (_: Exception) {
            null
        }
        isLoaded = true
    }

    private fun read(input: InputStream): Map<Int, String> {
        val map = HashMap<Int, String>()
        input.bufferedReader().useLines { lines ->
            for (line in lines) {
                val tab = line.indexOf('\t')
                if (tab <= 0) continue
                val key = line.substring(0, tab).toIntOrNull(16) ?: continue
                map[key] = line.substring(tab + 1)
            }
        }
        return map
    }

    val companyCount: Int get() = companies.size

    /** Offizieller Firmenname zur Company-ID aus den Manufacturer Specific Data. */
    fun company(id: Int): String? = companies[id]

    /** Name eines Standard-Dienstes der SIG, z. B. 0x180D → "Heart Rate". */
    fun serviceName(uuid16: Int): String? = serviceUuids[uuid16]

    /** Firma, der eine 16-Bit-Mitglieds-UUID zugeteilt wurde, z. B. 0xFEED → "Tile, Inc.". */
    fun memberUuidOwner(uuid16: Int): String? = memberUuids[uuid16]

    /** Gerätekategorie aus dem Appearance-Wert (AD-Typ 0x19), z. B. 0x00C2 → "Smartwatch". */
    fun appearance(value: Int): String? {
        if (value shr 6 == 0) return null // Kategorie "Unknown"
        return appearances[value] ?: appearances[value and 0xFFC0]
    }

    private val legalSuffix = Regex(
        """[,.]?\s+(Inc\.?|LLC|L\.L\.C\.|Ltd\.?|Co\.?,?\s*Ltd\.?|Co\.|Company|Corporation|Corp\.?|Limited|GmbH(\s*&\s*Co\.?\s*KG)?|""" +
            """AG|KG|SE|SA|S\.A\.|SAS|S\.A\.S\.|B\.V\.|BV|N\.V\.|AB|A/S|AS|ASA|Oy|S\.p\.A\.|S\.r\.l\.|Pty\.?\s*Ltd\.?|PLC|plc|Sp\.\s*z\s*o\.o\.)$""",
        RegexOption.IGNORE_CASE,
    )

    /** "Samsung Electronics Co. Ltd." → "Samsung Electronics", "Apple, Inc." → "Apple". */
    fun shortCompany(name: String): String {
        var s = name.trim()
        while (true) {
            val next = legalSuffix.replace(s, "").trim().trimEnd(',')
            if (next == s || next.isEmpty()) return s
            s = next
        }
    }
}
