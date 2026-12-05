package com.safedm.core.domain

/** Une famille d'arnaque signalée cette semaine. [changePercent] null : pas assez de recul pour comparer. */
data class CommunityTrend(val category: String, val reports: Int, val changePercent: Int?)

sealed interface TrendsResult {
    data class Ready(val trends: List<CommunityTrend>, val windowDays: Int) : TrendsResult
    data object Offline : TrendsResult
    data object Failed : TrendsResult
}

/** Tendances agrégées des signalements (public, sans compte). Jamais un message ni un numéro. */
interface CommunityRepository {
    suspend fun trends(): TrendsResult
}
