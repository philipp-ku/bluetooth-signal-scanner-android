package de.btsignal.meter.data.scanner

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.ScanRecord
import android.bluetooth.le.ScanResult
import android.os.Build
import de.btsignal.meter.domain.model.Advertisement
import de.btsignal.meter.domain.model.AdvertisingPayload
import de.btsignal.meter.domain.model.ClassicDeviceType
import de.btsignal.meter.domain.model.DeviceAddress
import de.btsignal.meter.domain.model.ManufacturerData
import de.btsignal.meter.domain.model.Transport

/** Translates Android Bluetooth objects into domain models. */
internal object ScanResultMapper {

    /**
     * @param result a Bluetooth LE scan result.
     * @param timestampMs reception time on the monotonic clock.
     * @return the measurement including the parsed advertising content.
     */
    fun fromLowEnergy(result: ScanResult, timestampMs: Long): Advertisement {
        val record = result.scanRecord
        return Advertisement(
            address = DeviceAddress(result.device.address),
            transport = Transport.LOW_ENERGY,
            rssi = result.rssi,
            timestampMs = timestampMs,
            advertisedName = record?.deviceName ?: result.device.nameOrNull(),
            txPowerDbm = txPowerOf(result),
            payload = record?.let(::payloadOf) ?: AdvertisingPayload.EMPTY,
        )
    }

    /**
     * @param device the discovered device.
     * @param rssi signal strength reported with the discovery broadcast.
     * @param name name reported with the broadcast, if any.
     * @param deviceClass Bluetooth class of the device, if reported.
     * @param timestampMs reception time on the monotonic clock.
     * @return the measurement of a Bluetooth Classic device.
     */
    fun fromClassic(
        device: BluetoothDevice,
        rssi: Int,
        name: String?,
        deviceClass: BluetoothClass?,
        timestampMs: Long,
    ) = Advertisement(
        address = DeviceAddress(device.address),
        transport = Transport.CLASSIC,
        rssi = rssi,
        timestampMs = timestampMs,
        advertisedName = name ?: device.nameOrNull(),
        classicDeviceType = deviceClass?.let { classicTypeOf(it.majorDeviceClass) },
    )

    /** Service UUIDs are taken from both the service list and the service data keys. */
    private fun payloadOf(record: ScanRecord): AdvertisingPayload {
        val uuids = record.serviceUuids.orEmpty() + record.serviceData?.keys.orEmpty()
        return AdvertisingPayload(
            manufacturerData = firstManufacturerData(record),
            serviceUuids16 = uuids.mapNotNull { AdvertisingData.shortUuid(it.uuid) }.distinct(),
            appearance = AdvertisingData.appearance(record.bytes),
        )
    }

    /** Devices practically always advertise a single company; only the first one is used. */
    private fun firstManufacturerData(record: ScanRecord): ManufacturerData? {
        val all = record.manufacturerSpecificData ?: return null
        if (all.size() == 0) return null
        return ManufacturerData(all.keyAt(0), all.valueAt(0) ?: ByteArray(0))
    }

    /** Prefers the transport-level value (Android 8+) over the advertised TX power level. */
    private fun txPowerOf(result: ScanResult): Int? {
        if (Build.VERSION.SDK_INT >= 26 && result.txPower != ScanResult.TX_POWER_NOT_PRESENT) return result.txPower
        return result.scanRecord?.txPowerLevel?.takeIf { it != Int.MIN_VALUE }
    }

    private fun classicTypeOf(majorDeviceClass: Int): ClassicDeviceType? = when (majorDeviceClass) {
        BluetoothClass.Device.Major.PHONE -> ClassicDeviceType.PHONE
        BluetoothClass.Device.Major.COMPUTER -> ClassicDeviceType.COMPUTER
        BluetoothClass.Device.Major.AUDIO_VIDEO -> ClassicDeviceType.AUDIO_VIDEO
        BluetoothClass.Device.Major.PERIPHERAL -> ClassicDeviceType.PERIPHERAL
        BluetoothClass.Device.Major.WEARABLE -> ClassicDeviceType.WEARABLE
        BluetoothClass.Device.Major.IMAGING -> ClassicDeviceType.IMAGING
        BluetoothClass.Device.Major.HEALTH -> ClassicDeviceType.HEALTH
        BluetoothClass.Device.Major.TOY -> ClassicDeviceType.TOY
        BluetoothClass.Device.Major.NETWORKING -> ClassicDeviceType.NETWORKING
        else -> null
    }

    /** Not readable without BLUETOOTH_CONNECT on Android 12+; the device then stays unnamed. */
    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.nameOrNull(): String? = try {
        name
    } catch (_: SecurityException) {
        null
    }
}
