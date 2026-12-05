package com.safedm.feature.settings.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.safedm.feature.settings.LegalRoute as LegalScreenRoute
import com.safedm.feature.settings.SettingsRoute as SettingsScreenRoute
import com.safedm.feature.settings.StatusRoute as StatusScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object SettingsRoute

@Serializable data object StatusRoute

/** Document légal servi par `/legal/documents` : « terms » ou « privacy ». */
@Serializable data class LegalRoute(val slug: String)

data class SettingsNavigation(
    val onSignIn: () -> Unit,
    val onOpenSources: () -> Unit,
    val onReport: () -> Unit,
    val onOpenCommunity: () -> Unit,
    val onOpenStatus: () -> Unit,
    val onOpenBattery: () -> Unit,
    val onOpenPermissions: () -> Unit,
    val onOpenLegal: (slug: String) -> Unit,
    val onOpenNews: () -> Unit = {},
)

fun NavGraphBuilder.settingsScreens(navigation: SettingsNavigation, onBack: () -> Unit) {
    composable<SettingsRoute> { SettingsScreenRoute(navigation) }
    composable<LegalRoute> { LegalScreenRoute(onBack = onBack) }
    composable<StatusRoute> { StatusScreenRoute(onBack = onBack, onFixBattery = navigation.onOpenBattery, onFixAccess = navigation.onOpenPermissions) }
}
