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
import com.safedm.core.model.Bulletin
import com.safedm.core.model.BulletinLevel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notifications des actualités. Deux canaux, réglables séparément dans Android :
 * « Actualités » (arnaques en cours, son discret) et « Actualités urgentes » (agir maintenant).
 * Les bulletins « à savoir » ne notifient jamais : ils restent dans l'app.
 */
@Singleton
class NewsNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    fun notify(bulletins: List<Bulletin>) {
        val worth = bulletins.filter { it.level != BulletinLevel.INFO }.sortedByDescending { it.level }.take(MAX_PER_SYNC)
        if (worth.isEmpty() || !allowed()) return
        createChannels()
        val manager = NotificationManagerCompat.from(context)
        worth.forEach { b ->
            val urgent = b.level == BulletinLevel.URGENT
            val notification = NotificationCompat.Builder(context, if (urgent) CHANNEL_URGENT else CHANNEL_NEWS)
                .setSmallIcon(R.drawable.ic_notification_news)
                .setContentTitle(b.title)
                .setContentText(b.action ?: b.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(b.action, b.body).joinToString("\n\n")))
                .setPriority(if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setContentIntent(open(b.id))
                .setAutoCancel(true)
                .build()
            @Suppress("MissingPermission") // vérifié par allowed()
            manager.notify(TAG, b.id, notification)
        }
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
            NotificationChannel(CHANNEL_NEWS, context.getString(R.string.channel_news), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.channel_news_description)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_URGENT, context.getString(R.string.channel_news_urgent), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.channel_news_urgent_description)
            },
        )
    }

    /** Ouvre le bulletin dans l'app (`safedm://news/{id}`). */
    private fun open(id: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("$NEWS_DEEP_LINK_BASE/$id")).setPackage(context.packageName)
        return PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object {
        const val NEWS_DEEP_LINK_BASE = "safedm://news"
        private const val CHANNEL_NEWS = "news"
        private const val CHANNEL_URGENT = "news_urgent"
        private const val TAG = "news"
        /** Jamais une rafale : au-delà, la personne verra le reste dans l'app. */
        private const val MAX_PER_SYNC = 3
    }
}
