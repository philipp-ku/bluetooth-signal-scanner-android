package de.btsignal.meter.domain.model

/** Hauptgeräteklasse, die klassische Bluetooth-Geräte bei der Discovery melden. */
enum class ClassicDeviceType {
    PHONE,
    COMPUTER,
    AUDIO_VIDEO,
    PERIPHERAL,
    WEARABLE,
    IMAGING,
    HEALTH,
    TOY,
    NETWORKING,
}
