package com.safedm.core.data.engine

import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.IncomingMessage
import com.safedm.core.domain.IncomingMessageAnalyzer
import com.safedm.core.domain.MonitoringActivityRepository
import com.safedm.core.model.Alert
import com.safedm.core.model.Severity
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.ThreatEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

/**
 * Analyse locale d'un message reçu. Tout message va dans l'historique chiffré (7 jours), comme une vérification
 * manuelle ; un message sûr n'est pas renvoyé, donc ne déclenche aucune alerte.
 */
internal class EngineIncomingAnalyzer @Inject constructor(
    private val engine: ThreatEngine,
    private val alerts: AlertRepository,
    private val activity: MonitoringActivityRepository,
) : IncomingMessageAnalyzer {
    override suspend fun analyze(message: IncomingMessage): Alert? = withContext(Dispatchers.Default) {
        val assessment = engine.analyze(
            AnalysisInput(
                text = message.text,
                source = message.source,
                sourcePackage = message.packageName,
                sender = message.sender,
                receivedAtEpochMillis = message.receivedAtEpochMillis,
            ),
        )
        activity.recordChecked(System.currentTimeMillis())
        val alert = assessment.toAlert(
            id = UUID.randomUUID().toString(),
            source = message.source,
            text = message.text,
            receivedAt = message.receivedAtEpochMillis,
            sourcePackage = message.packageName,
            sourceLabel = message.appLabel,
        ).copy(sender = message.sender)
        // Les messages sûrs sont gardés eux aussi (7 jours, chiffrés, sur le téléphone) pour la liste
        // « Messages vérifiés » ; seuls les autres déclenchent une alerte.
        alerts.save(alert)
        if (assessment.severity == Severity.SAFE) null else alert
    }
}
