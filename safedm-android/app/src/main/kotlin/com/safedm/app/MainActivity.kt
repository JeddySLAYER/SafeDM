package com.safedm.app

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.safedm.app.link.SharedContent
import com.safedm.app.link.open
import androidx.compose.runtime.getValue
import androidx.core.util.Consumer
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.safedm.app.navigation.rememberSafeDmAppState
import com.safedm.app.ui.SafeDmApp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.feature.home.navigation.HomeRoute
import com.safedm.feature.onboarding.navigation.WelcomeRoute
import dagger.hilt.android.AndroidEntryPoint

/** Activité unique : démarrage système, puis la coquille Compose. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // Le logo reste affiché jusqu'à ce que l'on sache si l'onboarding est fait.
        splash.setKeepOnScreenCondition { viewModel.launch.value is LaunchState.Loading }
        // L'app n'a qu'un thème clair : icônes de barres sombres même si le téléphone est en mode sombre.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            SafeDmTheme {
                val launch by viewModel.launch.collectAsStateWithLifecycle()
                val ready = launch as? LaunchState.Ready ?: return@SafeDmTheme
                // La destination de départ est figée au premier affichage (le graphe ne doit pas changer ensuite).
                val start = remember { if (ready.onboardingDone) HomeRoute else WelcomeRoute }
                val appState = rememberSafeDmAppState()
                // App déjà ouverte (singleTask) : un lien safedm://alert/… arrive par onNewIntent.
                DisposableEffect(appState) {
                    val listener = Consumer<Intent> { incoming ->
                        val shared = SharedContent.from(incoming)
                        if (shared != null) appState.navController.open(shared) else appState.navController.handleDeepLink(incoming)
                    }
                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }
                // Texte partagé ou sélectionné au lancement : une seule fois (pas après une rotation).
                LaunchedEffect(appState) {
                    if (savedInstanceState == null) SharedContent.from(intent)?.let { appState.navController.open(it) }
                }
                SafeDmApp(
                    appState = appState,
                    startDestination = start,
                    onOnboardingFinished = {
                        viewModel.finishOnboarding {
                            appState.navController.navigate(HomeRoute) {
                                popUpTo(appState.navController.graph.findStartDestination().id) { inclusive = true }
                            }
                        }
                    },
                )
            }
        }
    }
}
