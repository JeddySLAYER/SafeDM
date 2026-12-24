package com.safedm.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.LogoVariant
import com.safedm.core.designsystem.component.MistCard
import com.safedm.core.designsystem.component.RiskBadge
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmLogo
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

/** Étape 1 : montrer à quoi ressemble une alerte avant de demander quoi que ce soit. */
@Composable
internal fun HowItWorksScreen(onContinue: () -> Unit, onLater: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.statusBarsPadding().padding(top = SpacingTokens.sm)) { OnboardingStepHeader(1, ONBOARDING_STEPS, onLater) }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
        ) {
            Spacer(Modifier.height(SpacingTokens.xxl))
            DisplayTitle(stringResource(R.string.how_title), style = SafeDmTheme.type.headline)
            Spacer(Modifier.height(SpacingTokens.md))
            Text(stringResource(R.string.how_body), style = SafeDmTheme.type.body, color = c.textBody)
            Spacer(Modifier.height(SpacingTokens.xl))
            ExampleAlert()
            Spacer(Modifier.height(SpacingTokens.lg))
            RuleRow(stringResource(R.string.how_step_arrives), text = stringResource(R.string.how_step_arrives_text), icon = SafeDmIcons.Bell, tone = Tone.Brand, showRule = false)
            RuleRow(stringResource(R.string.how_step_checks), text = stringResource(R.string.how_step_checks_text), icon = SafeDmIcons.Lock, tone = Tone.Brand)
            RuleRow(stringResource(R.string.how_step_warns), text = stringResource(R.string.how_step_warns_text), icon = SafeDmIcons.ShieldAlert, tone = Tone.Brand)
        }
        BottomActionBar { SafeDmButton(stringResource(R.string.onboarding_continue), onContinue) }
    }
}

/** Reproduction d'une notification d'alerte SafeDM, lue comme un seul exemple par TalkBack. */
@Composable
private fun ExampleAlert() {
    val c = SafeDmTheme.colors
    val description = stringResource(R.string.how_example_a11y)
    MistCard(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
            SafeDmLogo(variant = LogoVariant.Icon, height = 20.dp, decorative = true)
            Text(stringResource(R.string.how_example_app), style = SafeDmTheme.type.caption, color = c.textSecondary, modifier = Modifier.weight(1f))
            RiskBadge(stringResource(R.string.how_example_badge), Tone.Critical)
        }
        Text(stringResource(R.string.how_example_title), style = SafeDmTheme.type.itemTitle, color = c.textPrimary)
        Text(stringResource(R.string.how_example_quote), style = SafeDmTheme.type.bodySmall, color = c.textBody)
        Text(stringResource(R.string.how_example_advice), style = SafeDmTheme.type.bodySmall, color = c.severity.critical.badge, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HowItWorksPreview() = SafeDmTheme { HowItWorksScreen({}, {}) }
