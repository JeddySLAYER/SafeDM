package com.safedm.feature.alerts.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.safedm.feature.alerts.AlertsRoute as AlertsScreenRoute
import com.safedm.feature.alerts.CheckedRoute as CheckedScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object AlertsRoute

@Serializable data object CheckedRoute

fun NavGraphBuilder.alertsScreen(
    onOpenAlert: (String) -> Unit,
    onVerify: () -> Unit,
    onOpenSources: () -> Unit,
    onManageHistory: () -> Unit,
) {
    composable<AlertsRoute> { AlertsScreenRoute(onOpenAlert, onVerify, onOpenSources, onManageHistory) }
}

/** « Messages vérifiés » : tout ce que SafeDM a analysé, y compris les messages sûrs. */
fun NavGraphBuilder.checkedScreen(onBack: () -> Unit, onOpenAlert: (String) -> Unit) {
    composable<CheckedRoute> { CheckedScreenRoute(onBack, onOpenAlert) }
}
