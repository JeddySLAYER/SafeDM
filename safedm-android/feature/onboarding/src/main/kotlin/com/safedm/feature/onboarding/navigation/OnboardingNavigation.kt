package com.safedm.feature.onboarding.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.safedm.feature.onboarding.BatteryRoute as BatteryScreenRoute
import com.safedm.feature.onboarding.HowItWorksScreen
import com.safedm.feature.onboarding.PermissionsRoute as PermissionsScreenRoute
import com.safedm.feature.onboarding.SourcesRoute as SourcesScreenRoute
import com.safedm.feature.onboarding.WelcomeRoute as WelcomeScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object WelcomeRoute

@Serializable data object HowItWorksRoute

/** [fromSettings] : ouvert depuis Réglages (titre et retour au lieu de « Étape 2 sur 4 »). */
@Serializable data class SourcesRoute(val fromSettings: Boolean = false)

/** [fromSettings] : ouvert depuis l'Accueil, Réglages ou État de la protection pour réparer un accès. */
@Serializable data class PermissionsRoute(val fromSettings: Boolean = false)

/** [fromSettings] : ouvert depuis Réglages ou État de la protection (retour au lieu de l'Accueil). */
@Serializable data class BatteryRoute(val fromSettings: Boolean = false)

fun NavController.navigateToSources(fromSettings: Boolean) = navigate(SourcesRoute(fromSettings))

fun NavController.navigateToPermissions(fromSettings: Boolean) = navigate(PermissionsRoute(fromSettings))

fun NavController.navigateToBattery(fromSettings: Boolean = false) = navigate(BatteryRoute(fromSettings))

/**
 * Premier lancement en 5 écrans : Bienvenue → Comment ça marche → Applications → Autorisations →
 * Batterie. « Plus tard » passe à l'étape suivante ; seule la dernière termine l'onboarding
 * ([onFinished] ouvre l'Accueil). L'État de la protection signale ensuite ce qui manque.
 */
fun NavGraphBuilder.onboardingScreens(
    navController: NavController,
    onFinished: () -> Unit,
    onOpenLegal: (terms: Boolean) -> Unit,
) {
    composable<WelcomeRoute> {
        WelcomeScreenRoute(onStart = { navController.navigate(HowItWorksRoute) }, onOpenLegal = onOpenLegal)
    }
    composable<HowItWorksRoute> {
        val next = { navController.navigateToSources(fromSettings = false) }
        HowItWorksScreen(onContinue = next, onLater = next)
    }
    composable<SourcesRoute> { entry ->
        val fromSettings = entry.toRoute<SourcesRoute>().fromSettings
        val next = { navController.navigateToPermissions(fromSettings = false) }
        SourcesScreenRoute(fromSettings = fromSettings, onBack = { navController.popBackStack() }, onContinue = next, onLater = next)
    }
    composable<PermissionsRoute> { entry ->
        val fromSettings = entry.toRoute<PermissionsRoute>().fromSettings
        val next = { navController.navigateToBattery() }
        PermissionsScreenRoute(fromSettings = fromSettings, onBack = { navController.popBackStack() }, onContinue = next, onLater = next)
    }
    composable<BatteryRoute> { entry ->
        val fromSettings = entry.toRoute<BatteryRoute>().fromSettings
        BatteryScreenRoute(
            fromSettings = fromSettings,
            onBack = { navController.popBackStack() },
            onDone = { if (fromSettings) navController.popBackStack() else onFinished() },
        )
    }
}
