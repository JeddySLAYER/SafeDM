package com.safedm.core.domain

data class LegalDocument(val slug: String, val title: String, val body: String, val version: Int)

/** Conditions et politique de confidentialité, servies par `GET /legal/documents` (public). */
interface LegalRepository {
    /** Null si hors ligne ou indisponible. */
    suspend fun document(slug: String): LegalDocument?

    companion object {
        const val TERMS = "terms"
        const val PRIVACY = "privacy"
    }
}
