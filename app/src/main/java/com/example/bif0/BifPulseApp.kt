package com.example.bif0

import android.app.Application
import android.content.Context
import com.example.bif0.data.repository.RateRepositoryImpl
import com.example.bif0.data.update.AppUpdateManager
import com.example.bif0.domain.RateRepository
import com.example.bif0.widget.BifPulseWidget
import com.example.bif0.worker.RateSyncScheduler

class AppContainer(appContext: Context) {
    val repository: RateRepository = RateRepositoryImpl.create(appContext) {
        BifPulseWidget.updateAllWidgets(appContext)
    }
    val syncScheduler: RateSyncScheduler = RateSyncScheduler(appContext)
    val updateManager: AppUpdateManager = AppUpdateManager(appContext)
}

class BifPulseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.syncScheduler.schedulePeriodicSync()
    }

    companion object {
        fun from(context: Context): BifPulseApp = context.applicationContext as BifPulseApp
    }
}
