package com.safedm.core.domain

import com.safedm.core.model.Reason

/** Ce que l'adresse d'un lien révèle, sans l'ouvrir. */
data class LinkCheck(
    val host: String,
    /** Partie trompeuse à mettre en évidence (« verif-tg.com »), ou null. */
    val deceptivePart: String?,
    val path: String,
    /** Le lien passe par un raccourcisseur : la vraie destination est cachée. */
    val shortened: Boolean,
    val dangerous: Boolean,
    val summary: String,
    val reasons: List<Reason>,
)

interface LinkInspector {
    fun inspect(url: String): LinkCheck
}
