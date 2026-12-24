package com.safedm.core.domain

/** Verdict de la vérification en ligne. « Aucun signal » n'est jamais « sûr » : l'absence de signal n'est pas une preuve. */
enum class OnlineVerdict { DANGEROUS, SUSPICIOUS, NO_SIGNAL, UNKNOWN }

enum class SourceState { MALICIOUS, SUSPICIOUS, CLEAN, UNAVAILABLE }

data class OnlineSource(val name: String, val state: SourceState, val detail: String?)

data class OnlineReason(val title: String, val detail: String)

data class OnlineLinkCheck(
    val verdict: OnlineVerdict,
    val headline: String,
    /** 0-100 : à quel point le verdict est étayé (nombre de sources et accord), pas une probabilité. */
    val confidence: Int,
    val reasons: List<OnlineReason>,
    val sources: List<OnlineSource>,
    /** Où le lien mène vraiment après les redirections, si la page a pu être lue. */
    val finalUrl: String?,
    val pageInspected: Boolean,
)

sealed interface OnlineCheckResult {
    data class Ready(val check: OnlineLinkCheck) : OnlineCheckResult
    /** Pas de réseau : seul le contrôle local a eu lieu. */
    data object Offline : OnlineCheckResult
    data object Failed : OnlineCheckResult
}

/**
 * Vérification d'un lien par le serveur (plusieurs sources de réputation + lecture de la page).
 * Ne reçoit que le lien, sur demande de la personne ; jamais le message.
 */
interface LinkReputationRepository {
    suspend fun check(url: String): OnlineCheckResult
}
