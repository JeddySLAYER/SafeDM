package com.safedm.core.domain

import kotlinx.coroutines.flow.StateFlow

/** Paquet de détection actif (0 : seulement les règles embarquées dans l'app). */
data class DetectionRules(
    val version: Int = 0,
    val installedAtEpochMillis: Long? = null,
    val blockedDomains: Int = 0,
    /** Retour au paquet précédent après un paquet illisible. */
    val rolledBack: Boolean = false,
)

sealed interface UpdateCheck {
    data object UpToDate : UpdateCheck
    data class Installed(val version: Int) : UpdateCheck
    /** Pas de clé publique dans ce build : aucune mise à jour ne peut être vérifiée, donc aucune n'est installée. */
    data object Disabled : UpdateCheck
    data object Offline : UpdateCheck
    /** Paquet refusé (signature, empreinte, version, contenu) : l'ancien reste actif. */
    data class Rejected(val reason: String) : UpdateCheck
}

/** Mises à jour signées des règles de détection, sans nouvelle version de l'app. */
interface DetectionUpdates {
    val rules: StateFlow<DetectionRules>
    suspend fun checkNow(): UpdateCheck
}
