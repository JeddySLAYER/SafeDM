package com.safedm.monitoring

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.safedm.monitoring.filter.RawNotification

/**
 * Lit le message d'une notification : le dernier message d'une conversation (MessagingStyle,
 * WhatsApp, Telegram, Messages), sinon le texte long, sinon le texte court.
 */
internal object NotificationReader {
    fun read(sbn: StatusBarNotification): RawNotification = read(sbn.packageName, sbn.postTime, sbn.isOngoing, sbn.notification)

    fun read(packageName: String, postTime: Long, ongoing: Boolean, n: Notification): RawNotification {
        val extras = n.extras
        val style = runCatching { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n) }.getOrNull()
        val last = style?.messages?.lastOrNull()
        val sender: String?
        val text: String?
        val fromSelf: Boolean
        if (last != null) {
            text = last.text?.toString()
            val who = last.person?.name?.toString()
            // Réponse envoyée depuis la notification : l'auteur est la personne elle-même.
            fromSelf = who != null && who == style.user.name?.toString()
            // Groupe : « Groupe : Nom ». Discussion simple : le nom ou le numéro.
            sender = listOfNotNull(style.conversationTitle?.toString(), who).distinct().joinToString(" : ").ifBlank { null }
                ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        } else {
            text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
            sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            fromSelf = false
        }
        return RawNotification(
            packageName = packageName,
            postTime = postTime,
            ongoing = ongoing,
            groupSummary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            sender = sender?.take(MAX_SENDER),
            text = text?.take(MAX_TEXT),
            fromSelf = fromSelf,
        )
    }

    private const val MAX_TEXT = 5000
    private const val MAX_SENDER = 120
}
