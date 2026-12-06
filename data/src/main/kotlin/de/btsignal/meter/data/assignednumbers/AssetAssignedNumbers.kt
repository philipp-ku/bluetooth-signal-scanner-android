package de.btsignal.meter.data.assignednumbers

import android.content.Context
import de.btsignal.meter.domain.port.AssignedNumbers
import java.io.InputStream

/**
 * [AssignedNumbers] backed by the official Bluetooth SIG tables in assets/sig/
 * (generated with `./gradlew :data:updateSigDatabase`).
 *
 * The tables are loaded on first access; [preload] allows doing that in advance on a background thread.
 *
 * @param openTable opens a table file by name; replaceable for tests.
 */
class AssetAssignedNumbers(private val openTable: (fileName: String) -> InputStream) : AssignedNumbers {

    /** Reads the tables from the app's assets. */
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

    /** Number of known company identifiers. */
    val companyCount: Int get() = tables.companies.size

    /** Loads all tables now so that later lookups do not block. */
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

        /** Upper 10 bits = category, lower 6 bits = subcategory. */
        const val CATEGORY_MASK = 0xFFC0
        const val UNKNOWN_CATEGORY = 0
    }
}
