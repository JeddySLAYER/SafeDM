package com.safedm.core.domain

import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import kotlinx.coroutines.flow.Flow

/** Un message lu dans une notification d'une application surveillée. Ne quitte jamais le téléphone. */
data class IncomingMessage(
    val source: MessageSource,
    val packageName: String,
    val text: String,
    val receivedAtEpochMillis: Long,
    val sender: String? = null,
    val appLabel: String? = null,
    /** Messages précédents de la même personne dans la conversation, du plus ancien au plus récent. */
    val previous: List<String> = emptyList(),
)

/** Analyse un message reçu. Renvoie l'alerte à signaler, ou null si le message est sûr (il est quand même consigné dans l'historique). */
interface IncomingMessageAnalyzer {
    suspend fun analyze(message: IncomingMessage): Alert?
}

/**
 * La preuve que l'écoute fonctionne : combien de messages ont été vérifiés aujourd'hui, et quand
 * le dernier l'a été. Un simple compteur : aucun texte, aucun expéditeur.
 */
data class MonitoringActivity(val checkedToday: Int = 0, val lastCheckedAtEpochMillis: Long? = null)

interface MonitoringActivityRepository {
    val activity: Flow<MonitoringActivity>
    suspend fun recordChecked(atEpochMillis: Long)
}
