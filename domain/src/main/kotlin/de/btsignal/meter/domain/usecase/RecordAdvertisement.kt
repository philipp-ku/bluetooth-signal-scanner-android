package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.tracking.DeviceRegistry

/**
 * Adds a measurement to the device history, together with the identity derived from it.
 *
 * @param registry the tracked devices.
 * @param identifyDevice derives the identity of the sending device.
 */
class RecordAdvertisement(
    private val registry: DeviceRegistry,
    private val identifyDevice: IdentifyDevice,
) {
    /** @param advertisement the received measurement. */
    operator fun invoke(advertisement: Advertisement) {
        registry.record(advertisement, identifyDevice(advertisement))
    }
}
