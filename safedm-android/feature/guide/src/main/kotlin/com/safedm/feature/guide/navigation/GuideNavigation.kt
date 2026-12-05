package com.safedm.feature.guide.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.safedm.feature.guide.GuideRoute as GuideScreenRoute
import com.safedm.feature.guide.LessonRoute as LessonScreenRoute
import com.safedm.feature.guide.PracticeRoute as PracticeScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object GuideRoute

@Serializable data class LessonRoute(val lessonId: String)

@Serializable data object PracticeRoute

fun NavController.navigateToPractice() = navigate(PracticeRoute)

fun NavGraphBuilder.guideScreens(navController: NavController) {
    composable<GuideRoute> {
        GuideScreenRoute(
            onPlay = { navController.navigateToPractice() },
            onOpenLesson = { navController.navigate(LessonRoute(it)) },
        )
    }
    composable<LessonRoute> { entry ->
        LessonScreenRoute(
            lessonId = entry.toRoute<LessonRoute>().lessonId,
            onBack = { navController.popBackStack() },
            onPractice = { navController.navigateToPractice() },
        )
    }
    composable<PracticeRoute> { PracticeScreenRoute(onQuit = { navController.popBackStack() }) }
}
