package com.safedm.core.data.repository

import com.safedm.core.domain.CommunityRepository
import com.safedm.core.domain.CommunityTrend
import com.safedm.core.domain.TrendsResult
import com.safedm.core.network.api.SafeDmApi
import javax.inject.Inject

internal class NetworkCommunityRepository @Inject constructor(private val api: SafeDmApi) : CommunityRepository {
    override suspend fun trends(): TrendsResult = when (val r = call { api.communityTrends() }) {
        is Call.Ok -> TrendsResult.Ready(r.value.trends.map { CommunityTrend(it.category, it.reports, it.changePercent) }, r.value.windowDays)
        Call.Offline -> TrendsResult.Offline
        else -> TrendsResult.Failed
    }
}
