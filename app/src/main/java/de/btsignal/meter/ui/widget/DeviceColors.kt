package de.btsignal.meter.ui.widget

import de.btsignal.meter.presentation.DeviceUiModel
import de.btsignal.meter.ui.theme.Palette

/** The device's color, identical in list, history chart and radar. */
internal val DeviceUiModel.color: Int get() = Palette.deviceColor(colorSlot)
