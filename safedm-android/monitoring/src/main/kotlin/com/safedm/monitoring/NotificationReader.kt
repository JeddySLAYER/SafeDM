package com.safedm.monitoring

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.safedm.monitoring.filter.RawNotification

/**
 * Lit le message d'une notification : le dernier message d'une conversation et ceux qui le précèdent
 * (MessagingStyle, WhatsApp, Telegram, Messages), sinon le texte long, sinon le texte court.
 */
internal object NotificationReader {
    fun read(sbn: StatusBarNotification): RawNotification = read(sbn.packageName, sbn.postTime, sbn.isOngoing, sbn.notification)

    fun read(packageName: String, postTime: Long, ongoing: Boolean, n: Notification): RawNotification {
        val style = runCatching { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n) }.getOrNull()
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val summary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0
        val messages = style?.messages.orEmpty()
        if (style == null || messages.isEmpty()) {
            val text = (n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: n.extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
            return RawNotification(packageName, postTime, ongoing, summary, title?.take(MAX_SENDER), text?.take(MAX_TEXT))
        }
        fun message(index: Int): RawNotification {
            val m = messages[index]
            val who = m.person?.name?.toString()
            // Groupe : « Groupe : Nom ». Discussion simple : le nom ou le numéro.
            val sender = listOfNotNull(style.conversationTitle?.toString(), who).distinct().joinToString(" : ").ifBlank { null } ?: title
            return RawNotification(
                packageName = packageName,
                postTime = postTime,
                ongoing = ongoing,
                groupSummary = summary,
                sender = sender?.take(MAX_SENDER),
                text = m.text?.toString()?.take(MAX_TEXT),
                // Réponse envoyée depuis la notification : l'auteur est la personne elle-même.
                fromSelf = who != null && who == style.user.name?.toString(),
                // Une arnaque arrive souvent en morceaux (« Bonjour », « c'est le service client », « donnez le code »).
                previous = messages.take(index)
                    .filter { it.person?.name?.toString() == who && m.timestamp - it.timestamp <= CONVERSATION_WINDOW_MS }
                    .mapNotNull { it.text?.toString()?.trim()?.take(MAX_TEXT)?.ifBlank { null } }
                    .takeLast(MAX_PREVIOUS),
                messageTime = m.timestamp.takeIf { it > 0 },
            )
        }
        return message(messages.lastIndex).copy(earlier = (maxOf(0, messages.size - 1 - MAX_EARLIER) until messages.lastIndex).map(::message))
    }

    private const val MAX_EARLIER = 10
    private const val MAX_PREVIOUS = 5
    private const val CONVERSATION_WINDOW_MS = 30 * 60 * 1000L
    private const val MAX_TEXT = 5000
    private const val MAX_SENDER = 120
}
