package com.safedm.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.safedm.core.model.Alert
import com.safedm.core.model.Severity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prévient d'un message dangereux reçu. Le texte du message n'est jamais repris : seulement ce qu'il
 * faut faire et pourquoi. Écran verrouillé : une version publique sans détail.
 * Incertain : rien (visible dans l'historique). Moyen et Élevé : canal normal. Critique : canal prioritaire.
 */
@Singleton
class AlertNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    fun notify(alert: Alert, appName: String?) {
        if (alert.severity < Severity.MEDIUM || !allowed()) return
        createChannels()
        val critical = alert.severity == Severity.CRITICAL
        val title = if (appName != null) context.getString(R.string.alert_title_from, appName) else context.getString(R.string.alert_title)
        val public = NotificationCompat.Builder(context, if (critical) CHANNEL_CRITICAL else CHANNEL_WARNING)
            .setSmallIcon(R.drawable.ic_notification_alert)
            .setContentTitle(context.getString(R.string.alert_title))
            .setContentText(context.getString(R.string.alert_public_text))
            .build()
        val notification = NotificationCompat.Builder(context, if (critical) CHANNEL_CRITICAL else CHANNEL_WARNING)
            .setSmallIcon(R.drawable.ic_notification_alert)
            .setContentTitle(title)
            .setContentText(alert.decision)
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOf(alert.decision, alert.summary).filter { it.isNotBlank() }.joinToString("\n")))
            .setPriority(if (critical) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setGroup(GROUP)
            .setContentIntent(open(alert.id))
            .addAction(0, context.getString(R.string.alert_action_why), open(alert.id))
            .addAction(0, context.getString(R.string.alert_action_not_scam), notScam(alert.id))
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // vérifié par allowed()
        NotificationManagerCompat.from(context).notify(TAG, alert.id.hashCode(), notification)
        updateSummary()
    }

    /**
     * Plusieurs alertes affichées : un résumé les regroupe (« 3 messages suspects ») au lieu d'une pile.
     * Une seule : pas de résumé. Rappelé quand une alerte est retirée.
     */
    fun updateSummary() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val count = manager.activeNotifications.count { it.tag == TAG }
        if (count < 2 || !allowed()) {
            manager.cancel(SUMMARY_TAG, SUMMARY_ID)
            return
        }
        createChannels()
        val text = context.resources.getQuantityString(R.plurals.alert_summary, count, count)
        val summary = NotificationCompat.Builder(context, CHANNEL_WARNING)
            .setSmallIcon(R.drawable.ic_notification_alert)
            .setContentTitle(context.getString(R.string.alert_title))
            .setContentText(text)
            .setStyle(NotificationCompat.InboxStyle().setSummaryText(text))
            .setGroup(GROUP)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // vérifié par allowed()
        NotificationManagerCompat.from(context).notify(SUMMARY_TAG, SUMMARY_ID, summary)
    }

    private fun notScam(id: String): PendingIntent {
        val intent = Intent(context, NotScamReceiver::class.java)
            .setAction(NotScamReceiver.ACTION)
            .putExtra(NotScamReceiver.EXTRA_ALERT_ID, id)
        return PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun allowed(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_CRITICAL, context.getString(R.string.channel_alerts_critical), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.channel_alerts_critical_description)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_WARNING, context.getString(R.string.channel_alerts_warning), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.channel_alerts_warning_description)
            },
        )
    }

    /** Ouvre le détail de l'alerte (`safedm://alert/{id}`). */
    private fun open(id: String): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("$ALERT_DEEP_LINK_BASE/$id")).setPackage(context.packageName)
        return PendingIntent.getActivity(context, id.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object {
        /** Même valeur que ALERT_DEEP_LINK_BASE (feature:result). */
        const val ALERT_DEEP_LINK_BASE = "safedm://alert"
        private const val CHANNEL_CRITICAL = "alerts_critical"
        private const val CHANNEL_WARNING = "alerts_warning"
        private const val GROUP = "alerts"
        internal const val TAG = "alert"
        private const val SUMMARY_TAG = "alert_summary"
        private const val SUMMARY_ID = 0
    }
}
