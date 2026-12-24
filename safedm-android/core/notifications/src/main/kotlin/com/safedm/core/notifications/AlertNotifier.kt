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
 * [notify] avec `hideDetails` (réglage « Masquer le texte des alertes ») : cette version partout.
 * Incertain : notification silencieuse. Moyen et plus : affichée en haut de l'écran, avec le son, pour être vue
 * avant de répondre au message.
 */
@Singleton
class AlertNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    fun notify(alert: Alert, appName: String?, hideDetails: Boolean = false) {
        if (alert.severity < Severity.UNCERTAIN || !allowed()) return
        createChannels()
        val loud = alert.severity >= Severity.MEDIUM
        val channel = if (loud) CHANNEL_SCAM else CHANNEL_UNCERTAIN
        val publicText = context.getString(R.string.alert_public_text)
        val publicTitle = context.getString(if (loud) R.string.alert_title else R.string.uncertain_title)
        val title = if (appName != null && !hideDetails) context.getString(if (loud) R.string.alert_title_from else R.string.uncertain_title_from, appName) else publicTitle
        val public = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification_alert)
            .setContentTitle(publicTitle)
            .setContentText(publicText)
            .build()
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification_alert)
            .setContentTitle(title)
            .setContentText(if (hideDetails) publicText else alert.decision)
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (hideDetails) publicText else listOf(alert.decision, alert.summary).filter { it.isNotBlank() }.joinToString("\n")))
            .setPriority(if (loud) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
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
        val summary = NotificationCompat.Builder(context, CHANNEL_UNCERTAIN)
            .setSmallIcon(R.drawable.ic_notification_alert)
            .setContentTitle(context.getString(R.string.uncertain_title))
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
            NotificationChannel(CHANNEL_SCAM, context.getString(R.string.channel_alerts_critical), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.channel_alerts_critical_description)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_UNCERTAIN, context.getString(R.string.channel_alerts_uncertain), NotificationManager.IMPORTANCE_LOW).apply {
                description = context.getString(R.string.channel_alerts_uncertain_description)
            },
        )
        // Ancien canal des alertes moyennes, qui ne s'affichaient pas en haut de l'écran.
        manager.deleteNotificationChannel("alerts_warning")
    }

    /** Ouvre le détail de l'alerte (`safedm://alert/{id}`). */
    private fun open(id: String): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("$ALERT_DEEP_LINK_BASE/$id")).setPackage(context.packageName)
        return PendingIntent.getActivity(context, id.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object {
        /** Même valeur que ALERT_DEEP_LINK_BASE (feature:result). */
        const val ALERT_DEEP_LINK_BASE = "safedm://alert"
        private const val CHANNEL_SCAM = "alerts_critical"
        private const val CHANNEL_UNCERTAIN = "alerts_uncertain"
        private const val GROUP = "alerts"
        internal const val TAG = "alert"
        private const val SUMMARY_TAG = "alert_summary"
        private const val SUMMARY_ID = 0
    }
}
