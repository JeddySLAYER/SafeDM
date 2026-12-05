package com.safedm.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safedm.app.navigation.SafeDmAppState
import com.safedm.app.navigation.SafeDmNavHost
import com.safedm.app.navigation.TopLevelDestination
import com.safedm.core.designsystem.component.NavDestinationItem
import com.safedm.core.designsystem.component.SafeDmNavigationBar
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.MotionTokens
import com.safedm.core.ui.LocalBottomBarInset

/**
 * Coquille : la barre à 4 onglets est posée par-dessus le contenu et glisse avec les transitions.
 * Le NavHost garde toujours la même taille ; seuls les écrans d'onglet réservent la place de la
 * barre ([LocalBottomBarInset]). Avant, la barre disparaissait d'un coup en début de transition
 * et redimensionnait les deux écrans en pleine animation.
 */
@Composable
fun SafeDmApp(appState: SafeDmAppState, startDestination: Any, onOnboardingFinished: () -> Unit) {
    val current = appState.currentTopLevel
    val density = LocalDensity.current
    // Dernière hauteur connue : reste valable pendant que la barre est cachée.
    var barHeight by remember { mutableStateOf(0.dp) }
    CompositionLocalProvider(LocalBottomBarInset provides barHeight) {
        Box(Modifier.fillMaxSize().background(SafeDmTheme.colors.background)) {
            SafeDmNavHost(
                navController = appState.navController,
                startDestination = startDestination,
                onOnboardingFinished = onOnboardingFinished,
                appState = appState,
                modifier = Modifier.fillMaxSize(),
            )
            AnimatedVisibility(
                visible = current != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(tween(MotionTokens.LONG, easing = MotionTokens.Standard)) { it } + fadeIn(tween(MotionTokens.MEDIUM)),
                exit = slideOutVertically(tween(MotionTokens.MEDIUM, easing = MotionTokens.Standard)) { it } + fadeOut(tween(MotionTokens.MEDIUM)),
            ) {
                SafeDmNavigationBar(
                    TopLevelDestination.entries.map { d ->
                        NavDestinationItem(
                            label = stringResource(d.label),
                            icon = d.icon,
                            selected = d == current,
                            onClick = { appState.navigateTo(d) },
                        )
                    },
                    modifier = Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } },
                )
            }
        }
    }
}
