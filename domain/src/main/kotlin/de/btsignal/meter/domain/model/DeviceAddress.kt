package de.btsignal.meter.domain.model

/**
 * Bluetooth address of a device, e.g. `"AC:BF:71:22:10:4E"`.
 *
 * Bluetooth LE devices often use random addresses that rotate every few minutes for privacy,
 * so one physical device may appear under several addresses over time.
 *
 * @property value the address in the colon-separated hexadecimal notation reported by the platform.
 */
@JvmInline
value class DeviceAddress(val value: String) {
    override fun toString(): String = value
}
