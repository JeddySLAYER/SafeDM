package com.safedm.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.safedm.app.push.PushRegistrar
import com.safedm.core.domain.CrashReports
import com.safedm.core.model.MessageSource
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.ThreatEngine
import com.safedm.workers.DetectionUpdateWorker
import com.safedm.workers.NewsSyncWorker
import com.safedm.workers.ProtectionHealthWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SafeDmApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var pushRegistrar: PushRegistrar
    @Inject lateinit var engine: ThreatEngine
    @Inject lateinit var crashReports: CrashReports

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        crashReports.install()
        DetectionUpdateWorker.schedule(this)
        NewsSyncWorker.schedule(this)
        ProtectionHealthWorker.schedule(this)
        pushRegistrar.start()
        // Charge le modèle de texte et chauffe le moteur hors du fil principal : le premier vrai message n'attend pas.
        Thread { runCatching { engine.analyze(AnalysisInput("Bonjour, ceci est un message de chauffe du moteur de SafeDM.", MessageSource.MANUAL)) } }.start()
    }
}
