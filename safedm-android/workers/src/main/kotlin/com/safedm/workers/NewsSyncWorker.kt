package com.safedm.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.safedm.core.domain.NewsRepository
import com.safedm.core.domain.NewsSync
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.notifications.NewsNotifier
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Récupère les actualités (sans compte ni identifiant : le serveur ne sait pas qui lit quoi)
 * et notifie les nouvelles « arnaque en cours » / « agir maintenant », si la personne le veut.
 * Relevé toutes les 6 h, avec réseau ; un signal push (FCM) peut le déclencher plus tôt.
 */
@HiltWorker
class NewsSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val news: NewsRepository,
    private val prefs: UserPreferencesRepository,
    private val notifier: NewsNotifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val fresh = (news.refresh() as? NewsSync.Done)?.fresh ?: return if (runAttemptCount < 3) Result.retry() else Result.success()
        val p = prefs.preferences.first()
        // Après une installation, tout est « nouveau » : on ne notifie que ce qui est récent, pas l'historique.
        val recent = fresh.filter { it.publishedAtEpochMillis > System.currentTimeMillis() - RECENT_MS }
        if (p.onboardingDone && p.newsNotifications) notifier.notify(recent)
        return Result.success()
    }

    companion object {
        private const val PERIODIC = "news-sync"
        private const val RECENT_MS = 48L * 60 * 60 * 1000

        /** Relevé immédiat (signal push). Remplace un relevé déjà en attente plutôt que de s'empiler. */
        fun syncNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "news-sync-now",
                androidx.work.ExistingWorkPolicy.REPLACE,
                androidx.work.OneTimeWorkRequestBuilder<NewsSyncWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build(),
            )
        }

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<NewsSyncWorker>(6, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                    .build(),
            )
        }
    }
}
