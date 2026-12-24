package com.safedm.app.navigation

import android.app.Application
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import com.safedm.feature.alerts.navigation.AlertsRoute
import com.safedm.feature.home.navigation.HomeRoute
import com.safedm.feature.report.navigation.ReportDoneRoute
import com.safedm.feature.settings.navigation.SettingsRoute
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SafeDmAppStateTest {
    private val nav = NavHostController(RuntimeEnvironment.getApplication()).apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = HomeRoute) {
            composable<HomeRoute> {}
            composable<AlertsRoute> {}
            composable<SettingsRoute> {}
            composable<ReportDoneRoute> {}
        }
    }
    private val state = SafeDmAppState(nav)

    @Test
    fun `après un signalement, l'onglet Réglages rouvre les réglages`() {
        state.navigateTo(TopLevelDestination.SETTINGS)
        nav.navigate(ReportDoneRoute(1))
        state.goHome()
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
        state.navigateTo(TopLevelDestination.SETTINGS)
        assertTrue(nav.currentDestination!!.hasRoute<SettingsRoute>())
    }
}
