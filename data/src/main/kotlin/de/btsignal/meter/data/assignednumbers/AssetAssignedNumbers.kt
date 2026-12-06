package de.btsignal.meter.data.assignednumbers

import android.content.Context
import de.btsignal.meter.domain.port.AssignedNumbers
import java.io.InputStream

/**
 * Offizielle Bluetooth-SIG-Tabellen aus assets/sig/
 * (erzeugt mit `./gradlew :data:updateSigDatabase`).
 * Die Tabellen werden beim ersten Zugriff geladen; [preload] erlaubt das vorab im Hintergrund.
 */
class AssetAssignedNumbers(private val openTable: (fileName: String) -> InputStream) : AssignedNumbers {

    constructor(context: Context) : this({ fileName ->
        context.applicationContext.assets.open("$ASSET_DIRECTORY/$fileName")
    })

    private class Tables(
        val companies: Map<Int, String>,
        val memberUuids: Map<Int, String>,
        val serviceUuids: Map<Int, String>,
        val appearances: Map<Int, String>,
    )

    private val tables by lazy {
        Tables(
            companies = load("companies.tsv"),
            memberUuids = load("member_uuids.tsv"),
            serviceUuids = load("service_uuids.tsv"),
            appearances = load("appearance.tsv"),
        )
    }

    val companyCount: Int get() = tables.companies.size

    fun preload() {
        tables
    }

    override fun companyName(companyId: Int): String? = tables.companies[companyId]

    override fun serviceName(uuid16: Int): String? = tables.serviceUuids[uuid16]

    override fun memberUuidOwner(uuid16: Int): String? = tables.memberUuids[uuid16]

    override fun appearanceName(appearance: Int): String? {
        if (appearance and CATEGORY_MASK == UNKNOWN_CATEGORY) return null
        return tables.appearances[appearance] ?: tables.appearances[appearance and CATEGORY_MASK]
    }

    private fun load(fileName: String): Map<Int, String> = openTable(fileName).use(TsvTable::read)

    private companion object {
        const val ASSET_DIRECTORY = "sig"

        /** Obere 10 Bit = Kategorie, untere 6 Bit = Unterkategorie. */
        const val CATEGORY_MASK = 0xFFC0
        const val UNKNOWN_CATEGORY = 0
    }
}
