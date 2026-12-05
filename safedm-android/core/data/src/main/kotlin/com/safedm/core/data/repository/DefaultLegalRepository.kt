package com.safedm.core.data.repository

import com.safedm.core.domain.LegalDocument
import com.safedm.core.domain.LegalRepository
import com.safedm.core.network.api.SafeDmApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Documents publics, gardés en mémoire le temps de la session. */
@Singleton
internal class DefaultLegalRepository @Inject constructor(private val api: SafeDmApi) : LegalRepository {
    private val mutex = Mutex()
    private var cache: List<LegalDocument>? = null

    override suspend fun document(slug: String): LegalDocument? = mutex.withLock {
        val docs = cache ?: (call { api.legalDocuments() } as? Call.Ok)?.value
            ?.map { LegalDocument(it.slug, it.title, it.body, it.version) }
            ?.also { cache = it }
        docs?.firstOrNull { it.slug == slug }
    }
}
