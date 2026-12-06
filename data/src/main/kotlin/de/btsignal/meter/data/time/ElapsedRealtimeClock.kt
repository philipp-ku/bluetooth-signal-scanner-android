package de.btsignal.meter.data.time

import android.os.SystemClock
import de.btsignal.meter.domain.port.Clock

/** Monotone Systemuhr seit dem Gerätestart (unabhängig von Zeitzonen oder Uhrumstellungen). */
class ElapsedRealtimeClock : Clock {
    override fun nowMs(): Long = SystemClock.elapsedRealtime()
}
