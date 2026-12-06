package com.safedm.feature.home.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.safedm.feature.home.HomeRoute as HomeScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

/** Actions de l'Accueil vers les autres features (câblées par `app`, jamais en direct). */
data class HomeNavigation(
    /** Non connecté : connexion. Connecté : Réglages (où se trouve le compte). */
    val onSignIn: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenStatus: () -> Unit,
    /** Accès aux notifications manquant : écran des applications surveillées. */
    val onFixAccess: () -> Unit,
    val onVerify: () -> Unit,
    val onScanQr: () -> Unit,
    /** null : analyse de fichiers pas encore disponible, le bouton est masqué. */
    val onPickFile: (() -> Unit)?,
    val onOpenAlert: (String) -> Unit,
    val onSeeAllAlerts: () -> Unit,
    val onStartChallenge: () -> Unit,
    val onOpenNews: () -> Unit = {},
    /** Liste des messages vérifiés (compteur de l'Accueil). */
    val onOpenChecked: () -> Unit = {},
)

fun NavGraphBuilder.homeScreen(navigation: HomeNavigation) {
    composable<HomeRoute> { HomeScreenRoute(navigation) }
}
