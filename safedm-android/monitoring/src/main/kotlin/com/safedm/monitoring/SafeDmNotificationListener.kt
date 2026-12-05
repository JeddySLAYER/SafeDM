package com.safedm.monitoring

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.safedm.core.domain.ProtectionStatusRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Point d'entrée des notifications. Déclaré dès maintenant pour que SafeDM apparaisse dans
 * « Accès aux notifications ». Filtres, adaptateurs de sources et analyse : étape 6 (plan §5).
 */
@AndroidEntryPoint
class SafeDmNotificationListener : NotificationListenerService() {
    @Inject lateinit var protectionStatus: ProtectionStatusRepository

    override fun onListenerConnected() = protectionStatus.refresh()

    override fun onListenerDisconnected() = protectionStatus.refresh()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Étape 6 : FilterChain → SourceAdapter → AnalysisQueue → AlertNotifier.
    }
}
