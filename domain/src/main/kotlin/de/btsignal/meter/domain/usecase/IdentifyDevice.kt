package de.btsignal.meter.domain.usecase

import de.btsignal.meter.domain.identification.KnownProducts
import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.AdvertisingPayload
import de.btsignal.meter.domain.model.DeviceDescription
import de.btsignal.meter.domain.model.DeviceIdentity
import de.btsignal.meter.domain.policy.CompanyNames
import de.btsignal.meter.domain.port.AssignedNumbers

/**
 * Determines from a measurement what kind of device probably sent it.
 *
 * Precedence: known product → device category (with manufacturer) → manufacturer → service.
 *
 * @param assignedNumbers lookup of the official Bluetooth SIG numbers.
 */
class IdentifyDevice(private val assignedNumbers: AssignedNumbers) {

    /**
     * @param advertisement the measurement to examine.
     * @return everything that could be derived; [DeviceIdentity.description] is `null` if nothing matched.
     */
    operator fun invoke(advertisement: Advertisement): DeviceIdentity {
        advertisement.classicDeviceType?.let { return DeviceIdentity(DeviceDescription.Classic(it), manufacturer = null) }
        val payload = advertisement.payload
        val manufacturer = manufacturerOf(payload)
        return DeviceIdentity(describe(payload, manufacturer), manufacturer)
    }

    private fun manufacturerOf(payload: AdvertisingPayload): String? =
        payload.manufacturerData?.let { assignedNumbers.companyName(it.companyId) }
            ?: payload.serviceUuids16.firstNotNullOfOrNull(assignedNumbers::memberUuidOwner)

    private fun describe(payload: AdvertisingPayload, manufacturer: String?): DeviceDescription? {
        KnownProducts.find(payload)?.let { return DeviceDescription.Product(it) }
        val company = manufacturer?.let(CompanyNames::shorten)
        val category = payload.appearance?.let(assignedNumbers::appearanceName)
        val manufacturerData = payload.manufacturerData
        return when {
            category != null -> DeviceDescription.Category(category, company)
            manufacturerData != null -> describeCompany(manufacturerData.companyId)
            else -> describeService(payload.serviceUuids16)
        }
    }

    private fun describeCompany(companyId: Int): DeviceDescription =
        assignedNumbers.companyName(companyId)
            ?.let { DeviceDescription.Company(CompanyNames.shorten(it)) }
            ?: DeviceDescription.UnregisteredCompany(companyId)

    private fun describeService(uuids16: List<Int>): DeviceDescription? =
        uuids16.firstNotNullOfOrNull { uuid ->
            assignedNumbers.serviceName(uuid)?.let(DeviceDescription::StandardService)
                ?: assignedNumbers.memberUuidOwner(uuid)
                    ?.let { DeviceDescription.MemberService(CompanyNames.shorten(it)) }
        }
}
