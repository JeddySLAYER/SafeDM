package com.safedm.monitoring.filter

import com.safedm.core.model.MessageSource
import com.safedm.core.model.packageNames

/** Ce qu'on retient d'une notification Android, avant toute décision. */
data class RawNotification(
    val packageName: String,
    val postTime: Long,
    val ongoing: Boolean,
    val groupSummary: Boolean,
    val sender: String?,
    val text: String?,
    /** Le dernier message vient de la personne elle-même (réponse envoyée depuis la notification). */
    val fromSelf: Boolean = false,
    /** Messages précédents du même expéditeur, encore visibles dans la notification. */
    val previous: List<String> = emptyList(),
    /** Heure d'envoi du message, quand l'application la donne : deux envois du même texte restent distincts. */
    val messageTime: Long? = null,
    /** Les autres messages de la notification, du plus ancien au plus récent. */
    val earlier: List<RawNotification> = emptyList(),
) {
    /**
     * Les messages à examiner : dans une rafale, Android ne livre parfois que la dernière version de la
     * notification. Ceux d'avant [since] ont déjà été vus.
     */
    fun messages(since: Long): List<RawNotification> = earlier.filter { (it.messageTime ?: 0) > since } + this
}

/** Notifications qui ne sont pas un message reçu : jamais analysées. */
object NotificationGate {
    private val NotAMessage = listOf(
        // Résumés et états des messageries (WhatsApp, Telegram, Gmail), en français et en anglais.
        Regex("""^\d+\s+(nouveaux\s+)?messages?(\s+(de|dans)\s+\d+\s+(discussions?|conversations?|chats?))?$""", RegexOption.IGNORE_CASE),
        Regex("""^\d+\s+new\s+messages?(\s+from\s+\d+\s+chats?)?$""", RegexOption.IGNORE_CASE),
        Regex("""^\d+\s+messages?\s+from\s+\d+\s+chats?$""", RegexOption.IGNORE_CASE),
        Regex("""^(checking for new messages|recherche de nouveaux messages|vérification des nouveaux messages)\W*$""", RegexOption.IGNORE_CASE),
        // Court et sans chiffre : « Appel vocal entrant », mais pas « Appel à tous, gagnez 50 000 F ».
        Regex("""^(appel|call|missed (voice |video )?call|incoming (voice|video) call)\b[^.!?,:\d]{0,30}$""", RegexOption.IGNORE_CASE),
        // Android 15 masque le contenu sensible (codes) aux applications d'écoute.
        Regex("""^(sensitive notification content hidden|contenu (de notification )?sensible masqué)\W*$""", RegexOption.IGNORE_CASE),
    )

    fun accept(n: RawNotification, ownPackage: String): Boolean {
        if (n.packageName == ownPackage || n.ongoing || n.groupSummary || n.fromSelf) return false
        val text = n.text?.trim().orEmpty()
        if (text.length < MIN_LENGTH) return false
        return NotAMessage.none { it.matches(text) }
    }

    /** « Ok », « 👍 » : trop court pour une arnaque, et pour une analyse utile. */
    private const val MIN_LENGTH = 6
}

/**
 * Les messageries republient la même notification à chaque nouveau message de la conversation
 * (le dernier message reste le même pendant un moment) : un message n'est analysé qu'une fois.
 * Avec l'heure d'envoi, un même texte renvoyé plus tard est un nouveau message ; sans elle, on attend [windowMillis].
 */
class RecentMessages(private val windowMillis: Long = 10 * 60 * 1000L, private val capacity: Int = 300) {
    private val seen = object : LinkedHashMap<Int, Long>(capacity, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Long>?) = size > capacity
    }

    @Synchronized
    fun firstTime(packageName: String, sender: String?, text: String, now: Long, messageTime: Long? = null): Boolean {
        val key = listOf(packageName, sender.orEmpty(), text.trim()).hashCode()
        if (messageTime != null) {
            val sent = 31 * key + messageTime.hashCode()
            if (seen.put(sent, now) != null) return false
            // Certaines applications changent l'heure en republiant : deux textes égaux coup sur coup n'en font qu'un.
            val last = seen.put(key, now)
            return last == null || now - last > REPOST_MILLIS
        }
        val last = seen[key]
        seen[key] = now
        return last == null || now - last > windowMillis
    }

    private companion object {
        const val REPOST_MILLIS = 5_000L
    }
}

/** De quelle source surveillée vient ce paquet ? null : application non surveillée, on n'y touche pas. */
object SourceResolver {
    /** Applications SMS courantes, en plus de l'application SMS par défaut du téléphone. */
    val KnownSmsApps = setOf(
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.android.messaging",
        "com.samsung.android.messaging",
        "com.transsion.message", // Tecno, Infinix, itel
        "com.miui.mms",
        "com.oneplus.mms",
    )

    fun resolve(packageName: String, monitored: Set<MessageSource>, otherApps: Set<String>, smsPackages: Set<String>): MessageSource? {
        monitored.firstOrNull { packageName in it.packageNames }?.let { return it }
        if (MessageSource.SMS in monitored && packageName in smsPackages) return MessageSource.SMS
        if (packageName in otherApps) return MessageSource.OTHER
        return null
    }
}
