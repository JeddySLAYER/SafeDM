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
 * Analyse locale d'un message reçu. Un message sûr n'est pas gardé (seul le compteur avance) ;
 * les autres vont dans l'historique chiffré, comme une vérification manuelle.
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
        if (assessment.severity == Severity.SAFE) return@withContext null
        val alert = assessment.toAlert(
            id = UUID.randomUUID().toString(),
            source = message.source,
            text = message.text,
            receivedAt = message.receivedAtEpochMillis,
            sourcePackage = message.packageName,
            sourceLabel = message.appLabel,
        ).copy(sender = message.sender)
        alerts.save(alert)
        alert
    }
}
