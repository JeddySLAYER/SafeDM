package com.safedm.feature.verify.navigation

import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import com.safedm.core.model.CheckFailure
import com.safedm.feature.verify.AnalyzingRoute as AnalyzingScreenRoute
import com.safedm.feature.verify.QrScanRoute as QrScanScreenRoute
import com.safedm.feature.verify.VerifyErrorRoute as VerifyErrorScreenRoute
import com.safedm.feature.verify.VerifySheetRoute as VerifySheetScreenRoute
import kotlinx.serialization.Serializable

/** Feuille « Que voulez-vous vérifier ? » posée par-dessus l'écran courant. */
@Serializable data class VerifySheetRoute(val prefill: String = "")

@Serializable data class AnalyzingRoute(val content: String)

@Serializable data class VerifyErrorRoute(val cause: CheckFailure, val content: String = "")

@Serializable data object QrScanRoute

fun NavController.navigateToVerify(prefill: String = "") = navigate(VerifySheetRoute(prefill))

fun NavController.navigateToQrScan() = navigate(QrScanRoute)

/**
 * Parcours Vérifier : feuille → vérification en cours → résultat (feature result) ou erreur.
 * [onResult] remplace l'écran « Vérification… » par le résultat (le retour ramène à l'écran d'origine).
 */
fun NavGraphBuilder.verifyScreens(
    navController: NavController,
    onResult: (alertId: String) -> Unit,
    onPickFile: (() -> Unit)?,
    onReportProblem: () -> Unit,
) {
    dialog<VerifySheetRoute>(dialogProperties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { entry ->
        VerifySheetScreenRoute(
            prefill = entry.toRoute<VerifySheetRoute>().prefill,
            onDismiss = { navController.popBackStack() },
            onCheck = { content ->
                navController.popBackStack()
                navController.navigate(AnalyzingRoute(content))
            },
            onScanQr = {
                navController.popBackStack()
                navController.navigateToQrScan()
            },
            onPickFile = onPickFile,
        )
    }
    composable<AnalyzingRoute> {
        AnalyzingScreenRoute(
            onCancel = { navController.popBackStack() },
            onResult = onResult,
            onError = { cause, content ->
                navController.navigate(VerifyErrorRoute(cause, content)) {
                    popUpTo<AnalyzingRoute> { inclusive = true }
                }
            },
        )
    }
    composable<VerifyErrorRoute> { entry ->
        val route = entry.toRoute<VerifyErrorRoute>()
        VerifyErrorScreenRoute(
            cause = route.cause,
            onClose = { navController.popBackStack() },
            onRetry = {
                navController.popBackStack()
                navController.navigateToVerify(route.content)
            },
            onReport = onReportProblem,
        )
    }
    composable<QrScanRoute> {
        QrScanScreenRoute(
            onClose = { navController.popBackStack() },
            // Le scanner est remplacé par la vérification : le retour ramène à l'écran d'origine.
            onDecoded = { content -> navController.navigate(AnalyzingRoute(content)) { popUpTo<QrScanRoute> { inclusive = true } } },
        )
    }
}
