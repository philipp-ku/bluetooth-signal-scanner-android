package de.btsignal.meter

import android.app.Application
import de.btsignal.meter.di.AppContainer
import kotlin.concurrent.thread

class BtSignalApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // SIG-Tabellen (~4000 Einträge) im Hintergrund laden, bevor die ersten Messungen eintreffen
        thread(name = "assigned-numbers-preload") { container.assignedNumbers.preload() }
    }
}
