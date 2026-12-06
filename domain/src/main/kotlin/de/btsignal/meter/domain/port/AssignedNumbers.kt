package de.btsignal.meter.domain.port

/**
 * Lookup of the official numbers assigned by the Bluetooth SIG ("Assigned Numbers").
 *
 * @see <a href="https://www.bluetooth.com/specifications/assigned-numbers/">Bluetooth SIG Assigned Numbers</a>
 */
interface AssignedNumbers {

    /**
     * @param companyId company identifier from "Manufacturer Specific Data".
     * @return the official company name, e.g. `0x004C` → `"Apple, Inc."`, or `null` if unassigned.
     */
    fun companyName(companyId: Int): String?

    /**
     * @param uuid16 16-bit UUID of a service.
     * @return the name of the standard service, e.g. `0x180D` → `"Heart Rate"`, or `null` if unknown.
     */
    fun serviceName(uuid16: Int): String?

    /**
     * @param uuid16 16-bit UUID assigned to a member company.
     * @return the owning company, e.g. `0xFEED` → `"Tile, Inc."`, or `null` if unassigned.
     */
    fun memberUuidOwner(uuid16: Int): String?

    /**
     * @param appearance GAP appearance value (category in the upper 10 bits, subcategory in the lower 6 bits).
     * @return the subcategory name, e.g. `0x00C2` → `"Smartwatch"`, falling back to the category name
     * for unknown subcategories; `null` for the category "Unknown" or unassigned values.
     */
    fun appearanceName(appearance: Int): String?
}
