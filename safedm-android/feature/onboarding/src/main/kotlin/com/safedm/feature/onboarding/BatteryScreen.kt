package com.safedm.feature.onboarding

import android.provider.Settings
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.IconDisc
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

@Composable
internal fun BatteryRoute(fromSettings: Boolean, onBack: () -> Unit, onDone: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    BatteryScreen(
        fromSettings = fromSettings,
        unrestricted = state.batteryUnrestricted,
        onBack = onBack,
        onLater = onDone,
        onDone = onDone,
        // Les infos de l'appli mènent directement à « Batterie » de SafeDM, sans chercher dans une liste.
        onOpenSettings = { context.openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, withPackage = true) },
    )
}

/** Étape 4 (dernière) : le premier risque de rater une alerte est la mise en veille de l'app par Android. */
@Composable
internal fun BatteryScreen(
    fromSettings: Boolean,
    unrestricted: Boolean,
    onBack: () -> Unit,
    onLater: () -> Unit,
    onDone: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        if (fromSettings) {
            SafeDmTopBar("", Modifier.statusBarsPadding(), onNavigate = onBack)
        } else {
            Column(Modifier.statusBarsPadding().padding(top = SpacingTokens.sm)) { OnboardingStepHeader(4, ONBOARDING_STEPS, onLater) }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
        ) {
            Spacer(Modifier.height(SpacingTokens.xxxl))
            if (unrestricted) {
                IconDisc(SafeDmIcons.Check, size = DiscSize.Hero, tone = Tone.Safe)
                Spacer(Modifier.height(SpacingTokens.xxl))
                DisplayTitle(stringResource(R.string.battery_done_title), style = SafeDmTheme.type.headline)
                Spacer(Modifier.height(SpacingTokens.lg))
                Text(stringResource(R.string.battery_done_body), style = SafeDmTheme.type.bodyLarge, color = c.textBody)
            } else {
                IconDisc(SafeDmIcons.Battery, size = DiscSize.Hero, tone = Tone.Brand)
                Spacer(Modifier.height(SpacingTokens.xxl))
                DisplayTitle(stringResource(R.string.battery_title), style = SafeDmTheme.type.headline)
                Spacer(Modifier.height(SpacingTokens.lg))
                Text(stringResource(R.string.battery_body), style = SafeDmTheme.type.bodyLarge, color = c.textBody)
                Spacer(Modifier.height(SpacingTokens.lg))
                RuleRow(stringResource(R.string.battery_how_title), text = stringResource(R.string.battery_how_text), icon = SafeDmIcons.Settings, tone = Tone.Brand, showRule = false)
                RuleRow(stringResource(R.string.battery_impact_title), text = stringResource(R.string.battery_impact_text), icon = SafeDmIcons.Battery)
                RuleRow(stringResource(R.string.battery_brands_title), text = stringResource(R.string.battery_brands_text), icon = SafeDmIcons.Phone)
            }
        }
        BottomActionBar {
            if (unrestricted) {
                SafeDmButton(stringResource(if (fromSettings) R.string.sources_done else R.string.battery_finish), onDone)
            } else {
                SafeDmButton(stringResource(R.string.battery_open), onOpenSettings)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun BatteryPreview() = SafeDmTheme { BatteryScreen(false, false, {}, {}, {}, {}) }
