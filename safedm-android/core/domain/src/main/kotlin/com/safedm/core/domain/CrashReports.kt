package com.safedm.core.domain

/**
 * Dernier plantage, gardé sur le téléphone. Rien n'est envoyé tout seul : la personne choisit de partager le rapport.
 * Il contient le type d'erreur et les lignes de code, jamais le texte de l'erreur (il pourrait citer un message reçu).
 */
interface CrashReports {
    fun install()
    fun last(): String?
    fun clear()
}
