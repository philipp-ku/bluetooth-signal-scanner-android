package de.btsignal.meter.domain.model

/** The Bluetooth radio technology through which a device was observed. */
enum class Transport {
    /** Bluetooth Low Energy advertising. */
    LOW_ENERGY,

    /** Bluetooth Classic (BR/EDR) inquiry, also called discovery. */
    CLASSIC,
}
