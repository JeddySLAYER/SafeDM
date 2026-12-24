package com.safedm.core.data.engine

import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.IncomingMessage
import com.safedm.core.domain.IncomingMessageAnalyzer
import com.safedm.core.domain.MonitoringActivityRepository
import com.safedm.core.model.Alert
import com.safedm.core.model.Severity
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.ThreatAssessment
import com.safedm.engine.api.ThreatEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

/**
 * Analyse locale d'un message reçu, puis de la conversation quand le message seul ne suffit pas. Tout message va dans l'historique chiffré (7 jours), comme une vérification
 * manuelle ; un message sûr n'est pas renvoyé, donc ne déclenche aucune alerte.
 */
internal class EngineIncomingAnalyzer @Inject constructor(
    private val engine: ThreatEngine,
    private val alerts: AlertRepository,
    private val activity: MonitoringActivityRepository,
) : IncomingMessageAnalyzer {
    override suspend fun analyze(message: IncomingMessage): Alert? = withContext(Dispatchers.Default) {
        val alone = assess(message, message.text)
        val whole = if (alone.severity < Severity.MEDIUM && message.previous.isNotEmpty()) assessConversation(message) else null
        val assessment = whole ?: alone
        val text = if (whole != null) (message.previous + message.text).joinToString("\n") else message.text
        activity.recordChecked(System.currentTimeMillis())
        val alert = assessment.toAlert(
            id = UUID.randomUUID().toString(),
            source = message.source,
            text = text,
            receivedAt = message.receivedAtEpochMillis,
            sourcePackage = message.packageName,
            sourceLabel = message.appLabel,
        ).copy(sender = message.sender)
        // Les messages sûrs sont gardés eux aussi (7 jours, chiffrés, sur le téléphone) pour la liste
        // « Messages vérifiés » ; seuls les autres déclenchent une alerte.
        alerts.save(alert)
        if (assessment.severity == Severity.SAFE) null else alert
    }

    /** La conversation n'est retenue que si ce dernier message la fait basculer : sinon l'alerte a déjà été donnée. */
    private fun assessConversation(message: IncomingMessage): ThreatAssessment? {
        val before = message.previous.joinToString("\n")
        val whole = assess(message, "$before\n${message.text}")
        if (whole.severity < Severity.MEDIUM) return null
        val alreadyKnown = assess(message, before).severity >= Severity.MEDIUM || message.previous.any { assess(message, it).severity >= Severity.MEDIUM }
        return whole.takeUnless { alreadyKnown }
    }

    private fun assess(message: IncomingMessage, text: String): ThreatAssessment = engine.analyze(
        AnalysisInput(
            text = text,
            source = message.source,
            sourcePackage = message.packageName,
            sender = message.sender,
            receivedAtEpochMillis = message.receivedAtEpochMillis,
        ),
    )
}
