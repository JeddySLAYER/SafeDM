package com.safedm.core.domain

import com.safedm.core.model.Reason
import com.safedm.core.model.Severity

/** Ce que SafeDM a trouvé en regardant un fichier sur le téléphone, sans l'envoyer nulle part. */
data class FileReport(
    val alertId: String,
    val name: String,
    val sizeBytes: Long,
    /** « Document PDF », « Application Android »… d'après le contenu, pas le nom. */
    val typeLabel: String,
    /** Empreinte SHA-256 : ce qui peut être comparé en ligne, avec l'accord de la personne. */
    val sha256: String,
    val severity: Severity,
    val summary: String,
    val reasons: List<Reason>,
    val advice: List<String>,
)

sealed interface FileInspection {
    data class Done(val report: FileReport) : FileInspection
    data object Unreadable : FileInspection
    data class TooLarge(val limitBytes: Long) : FileInspection
}

interface FileInspector {
    /** Analyse le fichier désigné par [uri] (sélecteur de documents) et l'ajoute à l'historique chiffré. */
    suspend fun inspect(uri: String): FileInspection
}

/** Recherche de l'empreinte d'un fichier auprès du serveur. Seule l'empreinte est envoyée, jamais le fichier. */
interface FileReputationRepository {
    suspend fun check(sha256: String, sizeBytes: Long): OnlineCheckResult
}
