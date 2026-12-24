package com.safedm.app.push

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import com.safedm.core.domain.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abonne le téléphone au sujet « news » tant que la personne veut les notifications d'actualités.
 * Le serveur n'enregistre aucun appareil : il écrit au sujet, Google distribue.
 */
@Singleton
class PushRegistrar @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: UserPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        if (!PushConfig.init(context)) return
        scope.launch {
            prefs.preferences
                .map { it.onboardingDone && it.newsNotifications }
                .distinctUntilChanged()
                .collect { wanted ->
                    val messaging = FirebaseMessaging.getInstance()
                    if (wanted) messaging.subscribeToTopic(PushConfig.NEWS_TOPIC) else messaging.unsubscribeFromTopic(PushConfig.NEWS_TOPIC)
                }
        }
    }
}
