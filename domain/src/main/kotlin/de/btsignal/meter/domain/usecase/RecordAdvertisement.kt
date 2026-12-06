package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.tracking.DeviceRegistry

/** Nimmt eine Messung in den Geräteverlauf auf. */
class RecordAdvertisement(
    private val registry: DeviceRegistry,
    private val identifyDevice: IdentifyDevice,
) {
    operator fun invoke(advertisement: Advertisement) {
        registry.record(advertisement, identifyDevice(advertisement))
    }
}
