package de.btsignal.meter.presentation

import android.os.Handler
import android.os.Looper

/** Ruft eine Aktion periodisch auf, solange der Bildschirm sichtbar ist. */
interface RefreshScheduler {
    fun start(intervalMs: Long, action: () -> Unit)

    fun stop()
}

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
