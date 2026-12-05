package com.safedm.core.domain

import com.safedm.core.model.ThreatCategory
import kotlinx.coroutines.flow.Flow

data class QuizChoice(val text: String, val correct: Boolean)

/**
 * Une question du Défi. [message] et [sender] : le message à juger, affiché comme une bulle
 * (facultatifs : certaines questions portent sur un réflexe, sans message).
 */
data class QuizQuestion(
    val id: String,
    val category: ThreatCategory?,
    val prompt: String,
    val choices: List<QuizChoice>,
    val explanation: String,
    val message: String? = null,
    val sender: String? = null,
)

/** Questions embarquées, complétées par celles des mises à jour signées (arnaques du moment). */
interface QuizRepository {
    fun questions(): List<QuizQuestion>
}

data class GuideProgress(
    /** Jours d'affilée avec un Défi terminé ; 0 si la série est rompue. */
    val streakDays: Int = 0,
    val playedToday: Boolean = false,
    val doneLessons: Set<String> = emptySet(),
)

interface GuideProgressRepository {
    val progress: Flow<GuideProgress>
    suspend fun markLessonDone(lessonId: String)
    suspend fun recordChallengeDone()
}
