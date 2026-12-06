package de.btsignal.meter.ui.widget

import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import de.btsignal.meter.presentation.DeviceUiModel

/** Adapter of the device list; one [DeviceRowView] per device, stable IDs derived from the address. */
class DeviceListAdapter : BaseAdapter() {

    private var devices: List<DeviceUiModel> = emptyList()

    /** Replaces the displayed devices. */
    fun submit(devices: List<DeviceUiModel>) {
        this.devices = devices
        notifyDataSetChanged()
    }

    override fun getCount(): Int = devices.size

    override fun getItem(position: Int): DeviceUiModel = devices[position]

    override fun getItemId(position: Int): Long = devices[position].address.hashCode().toLong()

    override fun hasStableIds(): Boolean = true

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val row = convertView as? DeviceRowView ?: DeviceRowView(parent.context)
        row.bind(devices[position])
        return row
    }
}
