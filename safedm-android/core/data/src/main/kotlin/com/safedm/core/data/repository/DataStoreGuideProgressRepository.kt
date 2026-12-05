package com.safedm.core.data.repository

import com.safedm.core.datastore.PreferencesDataSource
import com.safedm.core.domain.GuideProgress
import com.safedm.core.domain.GuideProgressRepository
import com.safedm.core.model.localEpochDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Série du Défi et leçons lues, sur le téléphone. Le jour est celui du fuseau du téléphone. */
internal class DataStoreGuideProgressRepository @Inject constructor(
    private val source: PreferencesDataSource,
) : GuideProgressRepository {
    override val progress: Flow<GuideProgress> = source.guide.map { stored ->
        val today = today()
        val last = stored.lastChallengeEpochDay
        GuideProgress(
            // Un jour sauté rompt la série : on n'affiche pas une série qui n'existe plus.
            streakDays = if (last != null && last >= today - 1) stored.streak else 0,
            playedToday = last == today,
            doneLessons = stored.doneLessons,
        )
    }

    override suspend fun markLessonDone(lessonId: String) = source.addDoneLesson(lessonId)

    override suspend fun recordChallengeDone() = source.recordChallenge(today())

    private fun today() = localEpochDay()
}
