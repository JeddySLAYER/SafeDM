package com.safedm.feature.settings

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.domain.ProtectionStatus
import com.safedm.core.model.MessageSource

@Composable
internal fun StatusRoute(onBack: () -> Unit, onFixBattery: () -> Unit, onFixAccess: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val crash by viewModel.crash.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val title = stringResource(R.string.status_crash_share)
    StatusScreen(state, onBack, onFixBattery, onFixAccess, crashed = crash != null) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, crash)
        // Seulement si l'envoi s'ouvre : sinon le rapport reste disponible.
        if (runCatching { context.startActivity(Intent.createChooser(send, title)) }.isSuccess) viewModel.forgetCrash()
    }
}

/** Dire honnêtement ce qui est protégé, ce qui ne l'est pas, et comment corriger (PRODUCT.md, principe 2). */
@Composable
internal fun StatusScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onFixBattery: () -> Unit,
    onFixAccess: () -> Unit,
    crashed: Boolean = false,
    onShareCrash: () -> Unit = {},
) {
    val c = SafeDmTheme.colors
    val status = state.status
    val (title, body) = when {
        !status.notificationAccess || !status.alertsAllowed -> R.string.status_title_paused to R.string.status_body_paused
        !status.batteryUnrestricted -> R.string.status_title_partial to R.string.status_body_partial
        else -> R.string.status_title_ok to R.string.status_body_ok
    }
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(stringResource(R.string.status_bar), Modifier.statusBarsPadding(), onNavigate = onBack)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        ) {
            DisplayTitle(stringResource(title), style = SafeDmTheme.type.headline)
            Text(stringResource(body), style = SafeDmTheme.type.bodySmall, color = c.textBody)
            Column {
                if (status.notificationAccess) {
                    RuleRow(stringResource(R.string.status_access), text = stringResource(R.string.status_access_ok), icon = SafeDmIcons.Bell, tone = Tone.Safe, showRule = false)
                } else {
                    RuleRow(stringResource(R.string.status_access), text = stringResource(R.string.status_access_missing), icon = SafeDmIcons.Bell, tone = Tone.Caution, showRule = false) {
                        SafeDmButton(stringResource(R.string.status_fix), onFixAccess, variant = ButtonVariant.Ink, fullWidth = false, small = true)
                    }
                }
                if (status.alertsAllowed) {
                    RuleRow(stringResource(R.string.status_alerts), text = stringResource(R.string.status_alerts_ok), icon = SafeDmIcons.ShieldCheck, tone = Tone.Safe)
                } else {
                    RuleRow(stringResource(R.string.status_alerts), text = stringResource(R.string.status_alerts_missing), icon = SafeDmIcons.ShieldAlert, tone = Tone.Caution) {
                        SafeDmButton(stringResource(R.string.status_fix), onFixAccess, variant = ButtonVariant.Ink, fullWidth = false, small = true)
                    }
                }
                if (status.batteryUnrestricted) {
                    RuleRow(stringResource(R.string.status_battery), text = stringResource(R.string.status_battery_ok), icon = SafeDmIcons.Battery, tone = Tone.Safe)
                } else {
                    RuleRow(stringResource(R.string.status_battery), text = stringResource(R.string.status_battery_sub), icon = SafeDmIcons.Battery, tone = Tone.Caution) {
                        SafeDmButton(stringResource(R.string.status_fix), onFixBattery, variant = ButtonVariant.Ink, fullWidth = false, small = true)
                    }
                }
                val monitored = state.monitored
                RuleRow(
                    if (monitored.isEmpty()) stringResource(R.string.settings_sources_none) else sourcesSummary(monitored),
                    text = stringResource(if (status.notificationAccess && monitored.isNotEmpty()) R.string.status_sources_ok else R.string.status_sources_off),
                    icon = SafeDmIcons.ShieldCheck,
                    tone = if (status.notificationAccess && monitored.isNotEmpty()) Tone.Safe else Tone.Caution,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && monitored.isNotEmpty()) {
                    RuleRow(stringResource(R.string.status_hidden_codes), text = stringResource(R.string.status_hidden_codes_sub), icon = SafeDmIcons.Info, tone = Tone.Caution)
                }
                if (crashed) {
                    RuleRow(stringResource(R.string.status_crash), text = stringResource(R.string.status_crash_sub), icon = SafeDmIcons.Activity, tone = Tone.Caution) {
                        SafeDmButton(stringResource(R.string.status_crash_share), onShareCrash, variant = ButtonVariant.Ink, fullWidth = false, small = true)
                    }
                }
                if (MessageSource.GMAIL in monitored) {
                    RuleRow(stringResource(R.string.status_gmail), text = stringResource(R.string.status_gmail_sub), icon = SafeDmIcons.Info, tone = Tone.Caution)
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun StatusPreview() = SafeDmTheme { StatusScreen(SettingsUiState(status = ProtectionStatus(notificationAccess = true)), {}, {}, {}) }
