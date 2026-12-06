package de.btsignal.meter

import android.app.Application
import de.btsignal.meter.di.AppContainer
import kotlin.concurrent.thread

/** Application entry point; owns the [AppContainer] for the whole process lifetime. */
class BtSignalApplication : Application() {

    /** Dependencies of the app; available after [onCreate]. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Load the SIG tables (~4000 entries) in the background before the first measurements arrive
        thread(name = "assigned-numbers-preload") { container.assignedNumbers.preload() }
    }
}
