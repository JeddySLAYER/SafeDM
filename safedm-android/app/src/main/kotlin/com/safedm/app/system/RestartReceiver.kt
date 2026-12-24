package com.safedm.app.system

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import com.safedm.monitoring.SafeDmNotificationListener
import com.safedm.workers.ProtectionHealthWorker

/**
 * Après un redémarrage du téléphone ou une mise à jour de SafeDM : on redemande à Android de relier
 * l'écoute des notifications (certains fabricants l'oublient), puis on vérifie qu'elle tourne.
 */
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { NotificationListenerService.requestRebind(ComponentName(context, SafeDmNotificationListener::class.java)) }
        }
        ProtectionHealthWorker.checkNow(context)
    }
}
