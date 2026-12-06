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

/** Übersetzt Android-Bluetooth-Objekte in Domain-Modelle. */
internal object ScanResultMapper {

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

    private fun payloadOf(record: ScanRecord): AdvertisingPayload {
        val uuids = record.serviceUuids.orEmpty() + record.serviceData?.keys.orEmpty()
        return AdvertisingPayload(
            manufacturerData = firstManufacturerData(record),
            serviceUuids16 = uuids.mapNotNull { AdvertisingData.shortUuid(it.uuid) }.distinct(),
            appearance = AdvertisingData.appearance(record.bytes),
        )
    }

    private fun firstManufacturerData(record: ScanRecord): ManufacturerData? {
        val all = record.manufacturerSpecificData ?: return null
        if (all.size() == 0) return null
        return ManufacturerData(all.keyAt(0), all.valueAt(0) ?: ByteArray(0))
    }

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

    /** Ab Android 12 ohne BLUETOOTH_CONNECT nicht lesbar – dann eben ohne Namen. */
    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.nameOrNull(): String? = try {
        name
    } catch (_: SecurityException) {
        null
    }
}
