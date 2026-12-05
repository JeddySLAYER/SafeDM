package com.safedm.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.Capsule
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

@Composable
internal fun PermissionsRoute(fromSettings: Boolean, onBack: () -> Unit, onContinue: () -> Unit, onLater: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Vrai une fois les réglages ouverts : si l'accès manque encore au retour, on explique pourquoi.
    var askedAccess by rememberSaveable { mutableStateOf(false) }
    // Après un premier refus, Android ne montre plus la question : on ouvre alors ses réglages.
    var alertRequests by rememberSaveable { mutableIntStateOf(0) }
    val requestAlerts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.refresh() }
    PermissionsScreen(
        fromSettings = fromSettings,
        state = state,
        showRestrictedHelp = askedAccess && !state.notificationAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        onBack = onBack,
        onLater = onLater,
        onAllowAccess = {
            askedAccess = true
            context.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        },
        onAllowAlerts = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && alertRequests == 0) {
                alertRequests++
                requestAlerts.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.openAppNotificationSettings()
            }
        },
        onOpenAppInfo = { context.openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, withPackage = true) },
        onContinue = if (fromSettings) onBack else onContinue,
    )
}

private fun Context.openAppNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    runCatching { startActivity(intent) }.onFailure { openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, withPackage = true) }
}

/**
 * Étape 3 : deux autorisations Android, chacune avec son état réel et son bouton.
 * Lire les notifications des applis choisies ; afficher les alertes de SafeDM.
 */
@Composable
internal fun PermissionsScreen(
    fromSettings: Boolean,
    state: OnboardingUiState,
    showRestrictedHelp: Boolean,
    onBack: () -> Unit,
    onLater: () -> Unit,
    onAllowAccess: () -> Unit,
    onAllowAlerts: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onContinue: () -> Unit,
) {
    val c = SafeDmTheme.colors
    val allGranted = state.notificationAccess && state.alertsAllowed
    Column(Modifier.fillMaxSize().background(c.background)) {
        if (fromSettings) {
            SafeDmTopBar("", Modifier.statusBarsPadding(), onNavigate = onBack)
        } else {
            Column(Modifier.statusBarsPadding().padding(top = SpacingTokens.sm)) { OnboardingStepHeader(3, ONBOARDING_STEPS, onLater) }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
        ) {
            Spacer(Modifier.height(SpacingTokens.xxl))
            DisplayTitle(stringResource(R.string.permissions_title), style = SafeDmTheme.type.headline)
            Spacer(Modifier.height(SpacingTokens.md))
            Text(stringResource(R.string.permissions_body), style = SafeDmTheme.type.body, color = c.textBody)
            Spacer(Modifier.height(SpacingTokens.lg))
            PermissionRow(
                title = stringResource(R.string.permissions_access_title),
                text = stringResource(R.string.permissions_access_text),
                granted = state.notificationAccess,
                action = stringResource(R.string.permissions_access_action),
                onAction = onAllowAccess,
                showRule = false,
            )
            if (showRestrictedHelp) {
                RuleRow(
                    stringResource(R.string.sources_restricted_title),
                    text = stringResource(R.string.sources_restricted_body),
                    icon = SafeDmIcons.Info,
                    tone = Tone.Caution,
                    showRule = false,
                )
                SafeDmButton(stringResource(R.string.sources_restricted_action), onOpenAppInfo, variant = ButtonVariant.Text, fullWidth = false, small = true)
            }
            PermissionRow(
                title = stringResource(R.string.permissions_alerts_title),
                text = stringResource(R.string.permissions_alerts_text),
                granted = state.alertsAllowed,
                action = stringResource(R.string.permissions_alerts_action),
                onAction = onAllowAlerts,
            )
        }
        BottomActionBar {
            when {
                allGranted -> SafeDmButton(stringResource(if (fromSettings) R.string.sources_done else R.string.onboarding_continue), onContinue)
                !state.notificationAccess -> {
                    SafeDmButton(stringResource(R.string.permissions_access_action), onAllowAccess)
                    Text(stringResource(R.string.sources_allow_hint), style = SafeDmTheme.type.caption, color = c.textSecondary, modifier = Modifier.padding(horizontal = SpacingTokens.lg))
                }
                else -> SafeDmButton(stringResource(R.string.permissions_alerts_action), onAllowAlerts)
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, text: String, granted: Boolean, action: String, onAction: () -> Unit, showRule: Boolean = true) {
    RuleRow(
        title,
        text = text,
        icon = if (granted) SafeDmIcons.Check else SafeDmIcons.Lock,
        tone = if (granted) Tone.Safe else Tone.Brand,
        showRule = showRule,
        onClick = if (granted) null else onAction,
        trailing = if (granted) {
            { Capsule(stringResource(R.string.permissions_granted), SafeDmIcons.Check, tone = Tone.Safe) }
        } else {
            null
        },
    )
    if (!granted) SafeDmButton(action, onAction, Modifier.padding(start = SpacingTokens.xxxl), variant = ButtonVariant.Tonal, fullWidth = false, small = true)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PermissionsPreview() = SafeDmTheme {
    PermissionsScreen(false, OnboardingUiState(notificationAccess = true, alertsAllowed = false), false, {}, {}, {}, {}, {}, {})
}
