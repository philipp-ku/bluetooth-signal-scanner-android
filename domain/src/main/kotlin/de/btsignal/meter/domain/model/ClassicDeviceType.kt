package de.btsignal.meter.domain.model

/**
 * Major device class reported by Bluetooth Classic devices during discovery
 * (see the "Class of Device" field of the Bluetooth Core Specification).
 */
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
