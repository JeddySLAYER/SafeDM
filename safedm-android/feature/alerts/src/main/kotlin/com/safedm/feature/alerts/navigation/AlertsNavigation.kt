package com.safedm.feature.alerts.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.safedm.feature.alerts.AlertsRoute as AlertsScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object AlertsRoute

fun NavGraphBuilder.alertsScreen(
    onOpenAlert: (String) -> Unit,
    onVerify: () -> Unit,
    onOpenSources: () -> Unit,
    onManageHistory: () -> Unit,
) {
    composable<AlertsRoute> { AlertsScreenRoute(onOpenAlert, onVerify, onOpenSources, onManageHistory) }
}
