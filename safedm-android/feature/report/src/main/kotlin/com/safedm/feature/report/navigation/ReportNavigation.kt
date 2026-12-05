package com.safedm.feature.report.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.safedm.feature.report.LoginRoute as LoginScreenRoute
import com.safedm.feature.report.ReportDoneRoute as ReportDoneScreenRoute
import com.safedm.feature.report.ReportRoute as ReportScreenRoute
import kotlinx.serialization.Serializable

/** Signaler une alerte, ou un message collé si [alertId] est nul. Seule une empreinte part. */
@Serializable data class ReportRoute(val alertId: String? = null)

/** Connexion facultative. [thenSend] : revenir envoyer le signalement après connexion. */
@Serializable data class LoginRoute(val thenSend: Boolean = false)

@Serializable data class ReportDoneRoute(val reportId: Int)

private const val SEND_NOW = "report_send_now"

fun NavController.navigateToReport(alertId: String?) = navigate(ReportRoute(alertId))

fun NavController.navigateToLogin() = navigate(LoginRoute())

fun NavGraphBuilder.reportScreens(navController: NavController, onGoHome: () -> Unit) {
    composable<ReportRoute> { entry ->
        val sendNow by entry.savedStateHandle.getStateFlow(SEND_NOW, false).collectAsStateWithLifecycle()
        ReportScreenRoute(
            sendNow = sendNow,
            onSendNowConsumed = { entry.savedStateHandle[SEND_NOW] = false },
            onBack = { navController.popBackStack() },
            onNeedLogin = { navController.navigate(LoginRoute(thenSend = true)) },
            onSent = { id -> navController.navigate(ReportDoneRoute(id)) { popUpTo<ReportRoute> { inclusive = true } } },
        )
    }
    composable<LoginRoute> { entry ->
        val thenSend = entry.toRoute<LoginRoute>().thenSend
        LoginScreenRoute(
            onClose = { navController.popBackStack() },
            onSignedIn = {
                // Retour au signalement, qui part alors tout seul.
                if (thenSend) navController.previousBackStackEntry?.savedStateHandle?.set(SEND_NOW, true)
                navController.popBackStack()
            },
        )
    }
    composable<ReportDoneRoute> { entry ->
        ReportDoneScreenRoute(reportId = entry.toRoute<ReportDoneRoute>().reportId, onHome = onGoHome)
    }
}
