package com.safedm.feature.guide

import com.safedm.core.domain.QuizQuestion
import com.safedm.core.model.ThreatCategory
import kotlin.random.Random

/**
 * Choix des questions du jour : les mêmes toute la journée (graine = jour), différentes le
 * lendemain. Jusqu'à deux questions portent sur les pièges que la personne a réellement reçus
 * cette semaine : on s'entraîne sur ce qui la vise.
 */
internal object DailyQuiz {
    const val SIZE = 5
    private const val PERSONAL = 2

    fun pick(all: List<QuizQuestion>, recent: Set<ThreatCategory>, epochDay: Long, size: Int = SIZE): List<QuizQuestion> {
        val shuffled = all.shuffled(Random(epochDay))
        val personal = shuffled.filter { it.category != null && it.category in recent }.take(PERSONAL)
        val rest = shuffled.filter { it !in personal }
        return (personal + rest).take(size).shuffled(Random(epochDay + 1))
    }
}
