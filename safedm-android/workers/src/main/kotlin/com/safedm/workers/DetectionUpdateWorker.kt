package com.safedm.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.safedm.core.domain.DetectionUpdates
import com.safedm.core.domain.UpdateCheck
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Cherche un nouveau paquet de détection signé. Deux fois par jour, seulement avec un réseau
 * (non facturé de préférence n'est pas exigé : le paquet pèse quelques Ko). Un refus garde
 * l'ancien paquet ; une erreur réseau réessaie plus tard.
 */
@HiltWorker
class DetectionUpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val updates: DetectionUpdates,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when (updates.checkNow()) {
        UpdateCheck.Offline -> if (runAttemptCount < 3) Result.retry() else Result.success()
        else -> Result.success()
    }

    companion object {
        private const val PERIODIC = "detection-updates"
        private const val NOW = "detection-updates-now"
        private val Online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Planifié au démarrage de l'app ; ne fait rien si c'est déjà planifié. */
        fun schedule(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<DetectionUpdateWorker>(12, TimeUnit.HOURS)
                    .setConstraints(Online)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                    .build(),
            )
            // Une première vérification dès que le réseau est là (installation récente).
            wm.enqueueUniqueWork(
                NOW,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<DetectionUpdateWorker>().setConstraints(Online).build(),
            )
        }
    }
}
