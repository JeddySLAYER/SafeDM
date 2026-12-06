package com.safedm.app.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.safedm.feature.alerts.navigation.CheckedRoute
import com.safedm.feature.alerts.navigation.alertsScreen
import com.safedm.feature.file.navigation.fileScreen
import com.safedm.feature.file.navigation.navigateToFile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.safedm.feature.alerts.navigation.checkedScreen
import com.safedm.feature.community.navigation.CommunityRoute
import com.safedm.feature.community.navigation.communityScreen
import com.safedm.feature.guide.navigation.guideScreens
import com.safedm.feature.news.navigation.navigateToNews
import com.safedm.feature.news.navigation.newsScreens
import com.safedm.feature.guide.navigation.navigateToPractice
import com.safedm.feature.home.navigation.HomeNavigation
import com.safedm.feature.home.navigation.homeScreen
import com.safedm.app.link.ExternalBrowser
import com.safedm.feature.guide.navigation.LessonRoute
import com.safedm.feature.linkguard.navigation.LinkGateRoute
import com.safedm.feature.linkguard.navigation.linkGateScreen
import com.safedm.feature.onboarding.navigation.navigateToBattery
import com.safedm.feature.onboarding.navigation.navigateToPermissions
import com.safedm.feature.onboarding.navigation.navigateToSources
import com.safedm.feature.onboarding.navigation.onboardingScreens
import com.safedm.feature.report.navigation.navigateToLogin
import com.safedm.feature.report.navigation.navigateToReport
import com.safedm.feature.report.navigation.reportScreens
import com.safedm.feature.result.navigation.navigateToResult
import com.safedm.feature.result.navigation.resultScreen
import com.safedm.feature.settings.navigation.SettingsNavigation
import com.safedm.feature.settings.navigation.StatusRoute
import com.safedm.feature.settings.navigation.LegalRoute
import com.safedm.feature.settings.navigation.settingsScreens
import com.safedm.feature.verify.navigation.AnalyzingRoute
import com.safedm.feature.verify.navigation.navigateToQrScan
import com.safedm.feature.verify.navigation.navigateToVerify
import com.safedm.feature.verify.navigation.verifyScreens

/**
 * Le seul endroit qui connaît toutes les features : il relie leurs actions entre elles.
 * Une feature n'importe jamais une autre feature (règle vérifiée par checkArchitecture).
 */
@Composable
fun SafeDmNavHost(
    navController: NavHostController,
    startDestination: Any,
    onOnboardingFinished: () -> Unit,
    appState: SafeDmAppState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val back: () -> Unit = { navController.popBackStack() }
    // Jamais un simple ACTION_VIEW : si SafeDM ouvre les liens du téléphone, le lien reviendrait ici.
    val openExternal: (String) -> Unit = { url -> ExternalBrowser.open(context, url) }
    // Sélecteur de documents d'Android : SafeDM ne reçoit que le fichier choisi, jamais l'accès au stockage.
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { navController.navigateToFile(it.toString()) }
    }
    val pickFile: () -> Unit = { filePicker.launch(arrayOf("*/*")) }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { if (isTabSwitch()) tabEnter() else pushEnter() },
        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
        popEnterTransition = { if (isTabSwitch()) tabEnter() else EnterTransition.None },
        popExitTransition = { if (isTabSwitch()) ExitTransition.KeepUntilTransitionsFinished else popExit() },
    ) {
        onboardingScreens(
            navController = navController,
            onFinished = onOnboardingFinished,
            onOpenLegal = { terms -> navController.navigate(LegalRoute(if (terms) "terms" else "privacy")) },
        )
        homeScreen(
            HomeNavigation(
                onSignIn = { navController.navigateToLogin() },
                onOpenSettings = { appState.navigateTo(TopLevelDestination.SETTINGS) },
                onOpenStatus = { navController.navigate(StatusRoute) },
                onFixAccess = { navController.navigateToPermissions(fromSettings = true) },
                onVerify = { navController.navigateToVerify() },
                onScanQr = { navController.navigateToQrScan() },
                onPickFile = pickFile,
                onOpenAlert = { navController.navigateToResult(it) },
                onSeeAllAlerts = { appState.navigateTo(TopLevelDestination.ALERTS) },
                onStartChallenge = { navController.navigateToPractice() },
                onOpenNews = { navController.navigateToNews() },
                onOpenChecked = { navController.navigate(CheckedRoute) },
            ),
        )
        verifyScreens(
            navController = navController,
            onResult = { id -> navController.navigateToResult(id) { popUpTo<AnalyzingRoute> { inclusive = true } } },
            onPickFile = pickFile,
            onReportProblem = { navController.navigateToReport(null) },
        )
        resultScreen(
            onBack = back,
            onReport = { navController.navigateToReport(it) },
            onOpenLink = { navController.navigate(LinkGateRoute(it)) },
            onLearn = { navController.navigate(LessonRoute(it)) },
        )
        linkGateScreen(
            onClose = back,
            onOpenAnyway = openExternal,
            onReport = { navController.navigateToReport(null) },
        )
        alertsScreen(
            onOpenAlert = { navController.navigateToResult(it) },
            onVerify = { navController.navigateToVerify() },
            onOpenSources = { navController.navigateToSources(fromSettings = true) },
            onManageHistory = { appState.navigateTo(TopLevelDestination.SETTINGS) },
        )
        fileScreen(onClose = back)
        checkedScreen(onBack = back, onOpenAlert = { navController.navigateToResult(it) })
        reportScreens(navController, onGoHome = { appState.navigateTo(TopLevelDestination.HOME) })
        guideScreens(navController)
        communityScreen(onBack = back)
        newsScreens(navController, onOpenSource = openExternal)
        settingsScreens(
            SettingsNavigation(
                onSignIn = { navController.navigateToLogin() },
                onOpenSources = { navController.navigateToSources(fromSettings = true) },
                onReport = { navController.navigateToReport(null) },
                onOpenCommunity = { navController.navigate(CommunityRoute) },
                onOpenNews = { navController.navigateToNews() },
                onOpenStatus = { navController.navigate(StatusRoute) },
                onOpenBattery = { navController.navigateToBattery(fromSettings = true) },
                onOpenPermissions = { navController.navigateToPermissions(fromSettings = true) },
                onOpenLegal = { navController.navigate(LegalRoute(it)) },
            ),
            onBack = back,
        )
    }
}
