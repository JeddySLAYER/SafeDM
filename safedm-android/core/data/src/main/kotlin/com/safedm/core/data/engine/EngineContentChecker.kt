package com.safedm.core.data.engine

import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.CheckProgress
import com.safedm.core.domain.ContentChecker
import com.safedm.core.model.Alert
import com.safedm.core.model.CheckFailure
import com.safedm.core.model.CheckOutcome
import com.safedm.core.model.CheckStep
import com.safedm.core.model.MessageSource
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.ThreatAssessment
import com.safedm.engine.api.ThreatEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.UUID
import javax.inject.Inject

/**
 * Vérification manuelle par le moteur local. L'analyse prend quelques millisecondes ; les étapes
 * restent visibles un court instant pour que la personne voie ce qui est vérifié.
 * Le verdict est enregistré dans l'historique chiffré, comme une alerte reçue.
 */
internal class EngineContentChecker @Inject constructor(
    private val engine: ThreatEngine,
    private val alerts: AlertRepository,
) : ContentChecker {
    override fun check(content: String): Flow<CheckProgress> = flow {
        val text = content.trim()
        if (text.isBlank()) {
            emit(CheckProgress.Finished(CheckOutcome.Failed(CheckFailure.EMPTY_OR_UNREADABLE)))
            return@flow
        }
        val now = System.currentTimeMillis()
        val assessment = runCatching { engine.analyze(AnalysisInput(text, MessageSource.MANUAL, receivedAtEpochMillis = now)) }.getOrNull()
        CheckStep.entries.forEach { step ->
            emit(CheckProgress.Running(step))
            delay(STEP_MS)
        }
        if (assessment == null) {
            emit(CheckProgress.Finished(CheckOutcome.Failed(CheckFailure.INTERNAL)))
            return@flow
        }
        val alert = assessment.toAlert(UUID.randomUUID().toString(), MessageSource.MANUAL, text, now)
        alerts.save(alert)
        emit(CheckProgress.Finished(CheckOutcome.Done(alert.id)))
    }.flowOn(Dispatchers.Default)

    private companion object {
        const val STEP_MS = 250L
    }
}

/** Verdict du moteur → alerte affichable et enregistrable. */
internal fun ThreatAssessment.toAlert(
    id: String,
    source: MessageSource,
    text: String,
    receivedAt: Long,
    sourcePackage: String? = null,
    sourceLabel: String? = null,
) = Alert(
    id = id,
    source = source,
    severity = severity,
    category = category,
    receivedAtEpochMillis = receivedAt,
    preview = text.replace(Regex("\\s+"), " ").take(140),
    message = text,
    decision = decision,
    summary = summary,
    highlights = highlights,
    url = url,
    urlEmphasis = urlEmphasis,
    reasons = reasons,
    advice = advice,
    note = note,
    riskScore = riskScore,
    sourcePackage = sourcePackage,
    sourceLabel = sourceLabel,
    facts = facts,
)
