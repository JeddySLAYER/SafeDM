package com.safedm.core.domain

/** Ce que l'utilisateur pense que c'est (aide la modération ; jamais le texte du message). */
enum class ReportCategory { MOBILE_MONEY, CONTEST, JOB, UNKNOWN }

sealed interface ReportResult {
    /** [reportId] permet d'annuler le signalement juste après. */
    data class Sent(val reportId: Int) : ReportResult
    data object NeedsSignIn : ReportResult
    data object Offline : ReportResult
    data object Failed : ReportResult
}

/**
 * Signalement **par empreinte uniquement** (décision produit) : le texte reste sur le téléphone,
 * seule son empreinte SimHash part, chiffrée quand la clé publique du serveur est configurée.
 */
interface ReportRepository {
    /** Signale une alerte enregistrée. */
    suspend fun reportAlert(alertId: String, category: ReportCategory): ReportResult

    /** Signale un message collé par l'utilisateur (sans alerte). Le texte sert seulement à l'empreinte. */
    suspend fun reportText(text: String, category: ReportCategory): ReportResult

    /** Retire un signalement envoyé (`DELETE /reports/{id}`). Faux si l'annulation a échoué. */
    suspend fun withdraw(reportId: Int): Boolean
}
