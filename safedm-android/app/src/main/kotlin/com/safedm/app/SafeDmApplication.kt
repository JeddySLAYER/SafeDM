package com.safedm.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.safedm.workers.DetectionUpdateWorker
import com.safedm.workers.NewsSyncWorker
import com.safedm.workers.ProtectionHealthWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SafeDmApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        DetectionUpdateWorker.schedule(this)
        NewsSyncWorker.schedule(this)
        ProtectionHealthWorker.schedule(this)
    }
}
