package com.safedm.core.data.repository

import com.safedm.core.domain.LinkReputationRepository
import com.safedm.core.domain.OnlineCheckResult
import com.safedm.core.domain.OnlineLinkCheck
import com.safedm.core.domain.OnlineReason
import com.safedm.core.domain.OnlineSource
import com.safedm.core.domain.OnlineVerdict
import com.safedm.core.domain.SourceState
import com.safedm.core.network.api.SafeDmApi
import com.safedm.core.network.dto.LinkCheckDto
import com.safedm.core.network.dto.LinkCheckRequestDto
import javax.inject.Inject

internal class NetworkLinkReputationRepository @Inject constructor(private val api: SafeDmApi) : LinkReputationRepository {
    override suspend fun check(url: String): OnlineCheckResult = when (val r = call { api.checkLink(LinkCheckRequestDto(url)) }) {
        is Call.Ok -> OnlineCheckResult.Ready(r.value.toDomain())
        Call.Offline -> OnlineCheckResult.Offline
        else -> OnlineCheckResult.Failed
    }
}

/** Une valeur inconnue (serveur plus récent) retombe sur « impossible de confirmer », jamais sur « sûr ». */
internal fun LinkCheckDto.toDomain() = OnlineLinkCheck(
    verdict = OnlineVerdict.entries.firstOrNull { it.name == verdict } ?: OnlineVerdict.UNKNOWN,
    headline = headline,
    confidence = confidence.coerceIn(0, 100),
    reasons = reasons.map { OnlineReason(it.title, it.detail) },
    sources = sources.map { s -> OnlineSource(s.name, SourceState.entries.firstOrNull { it.name == s.status } ?: SourceState.UNAVAILABLE, s.detail) },
    finalUrl = finalUrl,
    pageInspected = pageInspected,
)

internal class NetworkFileReputationRepository @Inject constructor(private val api: SafeDmApi) : com.safedm.core.domain.FileReputationRepository {
    override suspend fun check(sha256: String, sizeBytes: Long): OnlineCheckResult =
        when (val r = call { api.checkFile(com.safedm.core.network.dto.FileCheckRequestDto(sha256, sizeBytes)) }) {
            is Call.Ok -> OnlineCheckResult.Ready(
                OnlineLinkCheck(
                    verdict = OnlineVerdict.entries.firstOrNull { it.name == r.value.verdict } ?: OnlineVerdict.UNKNOWN,
                    headline = r.value.headline,
                    confidence = r.value.confidence.coerceIn(0, 100),
                    reasons = r.value.reasons.map { OnlineReason(it.title, it.detail) },
                    sources = r.value.sources.map { s -> OnlineSource(s.name, SourceState.entries.firstOrNull { it.name == s.status } ?: SourceState.UNAVAILABLE, s.detail) },
                    finalUrl = null,
                    pageInspected = false,
                ),
            )
            Call.Offline -> OnlineCheckResult.Offline
            else -> OnlineCheckResult.Failed
        }
}
