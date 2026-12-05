package com.safedm.core.data.repository

import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.AuthRepository
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.domain.ReportCategory
import com.safedm.core.domain.ReportRepository
import com.safedm.core.domain.ReportResult
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.core.network.NetworkConfig
import com.safedm.core.network.api.SafeDmApi
import com.safedm.core.network.dto.FingerprintEnvelopeDto
import com.safedm.core.network.dto.FingerprintReportDto
import com.safedm.core.security.FingerprintEnvelope
import com.safedm.core.security.SimilarityHash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

/**
 * Seule l'empreinte part (jamais le texte, jamais l'expéditeur). Chiffrée en enveloppe si la clé
 * publique du serveur est configurée ; sinon l'empreinte seule, qui ne révèle déjà aucun contenu.
 */
internal class DefaultReportRepository @Inject constructor(
    private val api: SafeDmApi,
    private val alerts: AlertRepository,
    private val prefs: UserPreferencesRepository,
    private val auth: AuthRepository,
    private val protection: ProtectionStatusRepository,
) : ReportRepository {
    private val json = Json { explicitNulls = false }

    override suspend fun reportAlert(alertId: String, category: ReportCategory): ReportResult {
        val alert = alerts.get(alertId) ?: return ReportResult.Failed
        return send(
            FingerprintReportDto(
                similarityHash = SimilarityHash.compute(alert.message),
                source = if (alert.source == MessageSource.MANUAL) "MANUAL_ANALYSIS" else "NOTIFICATION",
                severity = alert.severity.toApi(),
                observedAt = iso(alert.receivedAtEpochMillis),
                applicationPackage = protection.status.value.installedSources[alert.source],
                category = category.name,
            ),
        )
    }

    override suspend fun reportText(text: String, category: ReportCategory): ReportResult {
        if (text.isBlank()) return ReportResult.Failed
        return send(
            FingerprintReportDto(
                similarityHash = SimilarityHash.compute(text),
                source = "DIRECT_REPORT",
                severity = "MEDIUM",
                observedAt = iso(System.currentTimeMillis()),
                category = category.name,
            ),
        )
    }

    private suspend fun send(report: FingerprintReportDto): ReportResult {
        if (!prefs.preferences.first().signedIn) return ReportResult.NeedsSignIn
        val key = NetworkConfig.fingerprintPublicKey
        val result = if (key != null) {
            val envelope = withContext(Dispatchers.Default) { FingerprintEnvelope.encrypt(json.encodeToString(FingerprintReportDto.serializer(), report), key) }
            call { api.reportFingerprintEnvelope(FingerprintEnvelopeDto(envelope.encryptedKey, envelope.nonce, envelope.ciphertext)) }
        } else {
            call { api.reportFingerprint(report) }
        }
        return when (result) {
            is Call.Ok -> ReportResult.Sent(result.value.report.id)
            is Call.Http -> if (result.code == 401) {
                // Jeton expiré : on oublie la session, l'écran propose de se reconnecter.
                auth.signOut()
                ReportResult.NeedsSignIn
            } else {
                ReportResult.Failed
            }
            Call.Offline -> ReportResult.Offline
            Call.Broken -> ReportResult.Failed
        }
    }

    override suspend fun withdraw(reportId: Int): Boolean = call { api.withdrawReport(reportId) } is Call.Ok

    private fun Severity.toApi() = when (this) {
        Severity.CRITICAL -> "CRITICAL"
        Severity.HIGH -> "HIGH"
        Severity.MEDIUM -> "MEDIUM"
        Severity.UNCERTAIN, Severity.SAFE -> "LOW"
    }

    private fun iso(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(millis))
}
