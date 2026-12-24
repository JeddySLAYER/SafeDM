package com.safedm.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prévient quand l'écoute est coupée (accès aux notifications retiré, souvent après une mise à jour
 * ou un « nettoyage » du téléphone) : sans cela, la personne se croit protégée alors qu'elle ne l'est plus.
 * Une seule fois par coupure ; retirée dès que l'accès revient.
 */
@Singleton
class ProtectionNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val store = context.getSharedPreferences("protection_notifier", Context.MODE_PRIVATE)

    fun update(accessGranted: Boolean) {
        val manager = NotificationManagerCompat.from(context)
        if (accessGranted) {
            manager.cancel(TAG, ID)
            store.edit().putBoolean(KEY_WARNED, false).apply()
            return
        }
        if (store.getBoolean(KEY_WARNED, false) || !manager.areNotificationsEnabled()) return
        createChannel()
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification_alert)
            .setContentTitle(context.getString(R.string.protection_off_title))
            .setContentText(context.getString(R.string.protection_off_text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.protection_off_text)))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .apply { if (open != null) setContentIntent(PendingIntent.getActivity(context, ID, open, PendingIntent.FLAG_IMMUTABLE)) }
            .build()
        @Suppress("MissingPermission") // areNotificationsEnabled() vérifié plus haut
        manager.notify(TAG, ID, notification)
        store.edit().putBoolean(KEY_WARNED, true).apply()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_protection), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.channel_protection_description)
            },
        )
    }

    private companion object {
        const val CHANNEL = "protection_status"
        const val TAG = "protection"
        const val ID = 1
        const val KEY_WARNED = "warned_access_lost"
    }
}
