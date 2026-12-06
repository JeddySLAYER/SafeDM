package com.safedm.app.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.safedm.app.BuildConfig

/**
 * Firebase Cloud Messaging, sans plugin google-services : les réglages viennent de la configuration
 * de build (local.properties). Aucun réglage = push désactivé, sans erreur : l'app relève alors
 * les actualités toutes les 6 heures.
 */
internal object PushConfig {
    const val NEWS_TOPIC = "news"

    val configured: Boolean
        get() = listOf(BuildConfig.FCM_PROJECT_ID, BuildConfig.FCM_APP_ID, BuildConfig.FCM_API_KEY, BuildConfig.FCM_SENDER_ID).all { it.isNotBlank() }

    /** Initialise Firebase une seule fois. Renvoie faux si le push n'est pas configuré. */
    fun init(context: Context): Boolean {
        if (!configured) return false
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId(BuildConfig.FCM_PROJECT_ID)
                    .setApplicationId(BuildConfig.FCM_APP_ID)
                    .setApiKey(BuildConfig.FCM_API_KEY)
                    .setGcmSenderId(BuildConfig.FCM_SENDER_ID)
                    .build(),
            )
        }
        return true
    }
}
