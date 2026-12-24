package com.safedm.app.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.safedm.app.R
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.feature.alerts.navigation.AlertsRoute
import com.safedm.feature.guide.navigation.GuideRoute
import com.safedm.feature.home.navigation.HomeRoute
import com.safedm.feature.settings.navigation.SettingsRoute
import kotlin.reflect.KClass

/** Les 4 destinations de la barre de navigation. Ajouter un onglet = une entrée ici. */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    val icon: ImageVector,
    @StringRes val label: Int,
) {
    HOME(HomeRoute, HomeRoute::class, SafeDmIcons.Home, R.string.tab_home),
    ALERTS(AlertsRoute, AlertsRoute::class, SafeDmIcons.Bell, R.string.tab_alerts),
    GUIDE(GuideRoute, GuideRoute::class, SafeDmIcons.Book, R.string.tab_guide),
    SETTINGS(SettingsRoute, SettingsRoute::class, SafeDmIcons.Settings, R.string.tab_settings),
}
