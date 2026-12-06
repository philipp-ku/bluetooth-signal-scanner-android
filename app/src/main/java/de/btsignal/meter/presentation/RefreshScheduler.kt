package de.btsignal.meter.presentation

import android.os.Handler
import android.os.Looper

/** Calls an action periodically while the screen is visible; replaceable for tests. */
interface RefreshScheduler {

    /**
     * Calls [action] immediately and then every [intervalMs] milliseconds; replaces a running schedule.
     *
     * @param intervalMs time between two calls.
     * @param action the action to run.
     */
    fun start(intervalMs: Long, action: () -> Unit)

    /** Stops calling the action. */
    fun stop()
}

/** [RefreshScheduler] running the action on the main thread. */
class MainThreadRefreshScheduler : RefreshScheduler {

    private val handler = Handler(Looper.getMainLooper())
    private var task: Runnable? = null

    override fun start(intervalMs: Long, action: () -> Unit) {
        stop()
        task = object : Runnable {
            override fun run() {
                action()
                handler.postDelayed(this, intervalMs)
            }
        }.also(handler::post)
    }

    override fun stop() {
        task?.let(handler::removeCallbacks)
        task = null
    }
}
