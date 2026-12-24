package com.safedm.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.safedm.feature.home.navigation.HomeRoute

/** État de navigation de l'app : onglet courant, visibilité de la barre, navigation entre onglets. */
@Stable
class SafeDmAppState(val navController: NavHostController) {
    val currentDestination: NavDestination?
        @Composable get() {
            val entry by navController.currentBackStackEntryAsState()
            return entry?.destination
        }

    val currentTopLevel: TopLevelDestination?
        @Composable get() = currentDestination?.let { d -> TopLevelDestination.entries.firstOrNull { d.hasRoute(it.routeClass) } }

    /**
     * Grand écran : le rail reste affiché dans les écrans de détail des onglets, mais pas pendant
     * l'onboarding (aucun onglet dans la pile : l'Accueil n'existe pas encore).
     */
    val insideTabs: Boolean
        @Composable get() {
            // Relu à chaque changement d'écran. L'Accueil est la racine des onglets : présent dès la fin de l'onboarding.
            val entry by navController.currentBackStackEntryAsState()
            return remember(entry) { entry != null && runCatching { navController.getBackStackEntry<HomeRoute>() }.isSuccess }
        }

    /**
     * Un onglet garde sa pile : on revient où on était (saveState / restoreState).
     * Ancré sur l'Accueil, racine des onglets (la destination de départ peut être Bienvenue).
     */
    fun navigateTo(destination: TopLevelDestination) {
        navController.navigate(destination.route) {
            popUpTo<HomeRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    /**
     * Fin d'un parcours (signalement envoyé) : retour à l'Accueil sans garder la pile de l'onglet quitté.
     * Avec [navigateTo], l'onglet rouvrirait à chaque fois sur l'écran de fin, sans la barre du bas.
     */
    fun goHome() {
        if (!navController.popBackStack<HomeRoute>(inclusive = false)) navigateTo(TopLevelDestination.HOME)
    }
}

@Composable
fun rememberSafeDmAppState(navController: NavHostController = rememberNavController()) =
    remember(navController) { SafeDmAppState(navController) }
