package com.altomedia.altoprint

import android.app.Application
import com.altomedia.altoprint.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AltoprintApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.usb.start()
        container.updateManager.start()
        appScope.launch { container.printRepository.resetInterrupted() }
    }
}
