package com.safedm.core.domain

import com.safedm.core.model.MessageSource
import kotlinx.coroutines.flow.StateFlow

/** Ce que le système autorise réellement : la base de « Vous êtes protégé » (jamais supposé). */
data class ProtectionStatus(
    /** SafeDM est activé dans « Accès aux notifications ». Sans lui, aucune alerte. */
    val notificationAccess: Boolean = false,
    /** Android ne met pas SafeDM en pause (optimisation de batterie désactivée). */
    val batteryUnrestricted: Boolean = false,
    /** Sources installées sur ce téléphone → paquet Android (pour l'icône et la surveillance). */
    val installedSources: Map<MessageSource, String> = emptyMap(),
    /** SafeDM peut afficher ses propres alertes (permission Android 13+, ou notifications non coupées). */
    val alertsAllowed: Boolean = true,
    /**
     * SafeDM ouvre les liens du téléphone (rôle « navigateur par défaut ») : chaque lien touché
     * est vérifié avant d'aller plus loin. Facultatif : ne compte pas dans « protégé ».
     */
    val linkGuard: Boolean = false,
) {
    val fullyProtected: Boolean get() = notificationAccess && alertsAllowed && batteryUnrestricted
    val issueCount: Int get() = listOf(notificationAccess, alertsAllowed, batteryUnrestricted).count { !it }
}

/** Relu chaque fois que l'app revient au premier plan (retour des réglages Android, par exemple). */
interface ProtectionStatusRepository {
    val status: StateFlow<ProtectionStatus>
    fun refresh()
}
