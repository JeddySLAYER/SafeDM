package com.safedm.feature.result.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.safedm.feature.result.ResultRoute as ResultScreenRoute
import kotlinx.serialization.Serializable

/** Détail d'une alerte ou résultat d'une vérification. Lien profond : `safedm://alert/{alertId}`. */
@Serializable data class ResultRoute(val alertId: String)

const val ALERT_DEEP_LINK_BASE = "safedm://alert"

fun NavController.navigateToResult(alertId: String, builder: NavOptionsBuilder.() -> Unit = {}) =
    navigate(ResultRoute(alertId), builder)

fun NavGraphBuilder.resultScreen(
    onBack: () -> Unit,
    onReport: (alertId: String) -> Unit,
    onOpenLink: (url: String) -> Unit,
    onLearn: (lessonId: String) -> Unit,
) {
    composable<ResultRoute>(deepLinks = listOf(navDeepLink<ResultRoute>(basePath = ALERT_DEEP_LINK_BASE))) {
        ResultScreenRoute(onBack = onBack, onReport = onReport, onOpenLink = onOpenLink, onLearn = onLearn)
    }
}
