package com.safedm.app.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.safedm.workers.NewsSyncWorker

/**
 * Reçoit le signal « il y a du nouveau » (aucun texte dedans) et relève les actualités tout de suite.
 * L'affichage et la règle « ne notifier que le récent » restent ceux de [NewsSyncWorker].
 */
class SafeDmMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data["type"] == "news") NewsSyncWorker.syncNow(applicationContext)
    }
}
