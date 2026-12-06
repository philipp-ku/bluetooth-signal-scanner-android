package de.btsignal.meter.domain.port

/** Nachschlagewerk der offiziellen Bluetooth-SIG-Nummern ("Assigned Numbers"). */
interface AssignedNumbers {
    /** Offizieller Firmenname zur Company-ID, z. B. 0x004C → "Apple, Inc.". */
    fun companyName(companyId: Int): String?

    /** Name eines Standard-Dienstes, z. B. 0x180D → "Heart Rate". */
    fun serviceName(uuid16: Int): String?

    /** Firma, der eine 16-Bit-Mitglieds-UUID gehört, z. B. 0xFEED → "Tile, Inc.". */
    fun memberUuidOwner(uuid16: Int): String?

    /** Gerätekategorie zum Appearance-Wert, z. B. 0x00C2 → "Smartwatch"; null für "Unknown". */
    fun appearanceName(appearance: Int): String?
}
