package com.safedm.feature.onboarding

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.R as DsR
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SpacingTokens

/** Bienvenue, puis 4 étapes : Comment ça marche, Applications, Autorisations, Batterie. */
internal const val ONBOARDING_STEPS = 4

/** « Étape 2 sur 3 · Plus tard » + barre de progression, en haut des étapes d'onboarding. */
@Composable
internal fun OnboardingStepHeader(step: Int, total: Int, onLater: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.padding(horizontal = SpacingTokens.screen)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(DsR.string.ds_step_of, step, total), Modifier.weight(1f), style = SafeDmTheme.type.bodySmall, color = c.textBody)
            TextButton(onClick = onLater) { Text(stringResource(R.string.onboarding_later), style = SafeDmTheme.type.labelSmall, color = c.textLink) }
        }
        LinearProgressIndicator(
            progress = { step.toFloat() / total },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ShapeTokens.pill),
            color = c.actionPrimary,
            trackColor = c.surfaceMist,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}
