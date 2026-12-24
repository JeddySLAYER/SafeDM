package com.safedm.feature.guide

import com.safedm.core.domain.QuizChoice
import com.safedm.core.domain.QuizQuestion
import com.safedm.core.model.ThreatCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQuizTest {
    private fun q(id: String, category: ThreatCategory?) =
        QuizQuestion(id, category, "?", listOf(QuizChoice("a", true), QuizChoice("b", false)), "")

    private val all = (1..20).map { q("q$it", if (it <= 3) ThreatCategory.JOB_OFFER else ThreatCategory.MOBILE_MONEY) }

    @Test fun `mêmes questions toute la journée, autres le lendemain`() {
        assertEquals(DailyQuiz.pick(all, emptySet(), 100), DailyQuiz.pick(all, emptySet(), 100))
        assertNotEquals(DailyQuiz.pick(all, emptySet(), 100).map { it.id }, DailyQuiz.pick(all, emptySet(), 101).map { it.id })
        assertEquals(DailyQuiz.SIZE, DailyQuiz.pick(all, emptySet(), 100).size)
    }

    @Test fun `deux questions sur les pièges reçus cette semaine`() {
        repeat(30) { day ->
            val picked = DailyQuiz.pick(all, setOf(ThreatCategory.JOB_OFFER), day.toLong())
            assertTrue(picked.count { it.category == ThreatCategory.JOB_OFFER } >= 2)
            assertEquals(picked.size, picked.distinctBy { it.id }.size)
        }
    }

    @Test fun `moins de questions que prévu`() {
        assertEquals(2, DailyQuiz.pick(all.take(2), emptySet(), 5).size)
    }
}
