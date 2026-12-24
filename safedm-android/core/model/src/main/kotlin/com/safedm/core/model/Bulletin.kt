package com.safedm.core.model

/** INFO : à savoir. WARNING : arnaque en cours. URGENT : agir maintenant (faille exploitée, mise à jour). */
enum class BulletinLevel { INFO, WARNING, URGENT }

/** Actualité de sécurité rédigée et relue par l'équipe SafeDM, gardée hors ligne. */
data class Bulletin(
    val id: Int,
    val title: String,
    val body: String,
    val level: BulletinLevel,
    val publishedAtEpochMillis: Long,
    val category: String? = null,
    /** Le geste à faire, en une phrase. */
    val action: String? = null,
    val sourceName: String? = null,
    val sourceUrl: String? = null,
    val expiresAtEpochMillis: Long? = null,
    val read: Boolean = false,
)
