package de.btsignal.meter.data.time

import android.os.SystemClock
import de.btsignal.meter.domain.port.Clock

/**
 * Monotonic system clock counting from device boot, independent of time zones and clock changes.
 * Matches the time base of Android scan results.
 */
class ElapsedRealtimeClock : Clock {
    override fun nowMs(): Long = SystemClock.elapsedRealtime()
}
