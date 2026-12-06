package de.btsignal.meter.domain.model

/** Bluetooth-Adresse eines Geräts, z. B. "AC:BF:71:22:10:4E". Bei BLE oft eine wechselnde Zufallsadresse. */
@JvmInline
value class DeviceAddress(val value: String) {
    override fun toString(): String = value
}
