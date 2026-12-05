package com.safedm.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.notifications.ProtectionNotifier
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Vérifie que l'écoute est toujours autorisée ; sinon, prévient une fois (sans réseau). */
@HiltWorker
class ProtectionHealthWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val status: ProtectionStatusRepository,
    private val prefs: UserPreferencesRepository,
    private val notifier: ProtectionNotifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Avant la fin de l'onboarding, l'accès n'a pas encore été demandé : rien à signaler.
        if (!prefs.preferences.first().onboardingDone) return Result.success()
        status.refresh()
        notifier.update(accessGranted = status.status.value.notificationAccess)
        return Result.success()
    }

    companion object {
        private const val PERIODIC = "protection-health"
        private const val NOW = "protection-health-now"

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ProtectionHealthWorker>(6, TimeUnit.HOURS).build(),
            )
        }

        /** Après un redémarrage ou une mise à jour de l'app. */
        fun checkNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOW,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<ProtectionHealthWorker>().setInitialDelay(2, TimeUnit.MINUTES).build(),
            )
        }
    }
}
