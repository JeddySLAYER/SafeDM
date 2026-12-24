package com.safedm.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import com.safedm.core.designsystem.token.MotionTokens

/*
 * Transitions de l'app. L'écran qui part reste opaque (KeepUntilTransitionsFinished) : on ne voit
 * jamais le fond blanc entre deux écrans, donc aucun clignotement.
 *  - Onglet → onglet : fondu court de l'arrivant par-dessus.
 *  - Ouvrir un écran : il glisse depuis la droite (un cinquième de largeur) en apparaissant.
 *  - Retour : l'écran courant repart vers la droite et révèle le précédent, déjà en place.
 *    Le geste retour prédictif d'Android suit ces mêmes animations.
 */

private fun NavBackStackEntry.isTopLevel() = TopLevelDestination.entries.any { destination.hasRoute(it.routeClass) }

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch() = initialState.isTopLevel() && targetState.isTopLevel()

internal fun tabEnter(): EnterTransition = fadeIn(tween(MotionTokens.MEDIUM, easing = MotionTokens.Standard))

internal fun pushEnter(): EnterTransition =
    slideInHorizontally(tween(MotionTokens.LONG, easing = MotionTokens.Standard)) { it / 5 } +
        fadeIn(tween(MotionTokens.MEDIUM, easing = MotionTokens.Standard))

internal fun popExit(): ExitTransition =
    slideOutHorizontally(tween(MotionTokens.LONG, easing = MotionTokens.Standard)) { it / 5 } +
        fadeOut(tween(MotionTokens.MEDIUM, easing = MotionTokens.Standard))
