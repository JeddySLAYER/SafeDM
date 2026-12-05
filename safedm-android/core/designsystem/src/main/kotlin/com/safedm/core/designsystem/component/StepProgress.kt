package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.R
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

enum class StepState { Done, Running, Todo }

data class ProgressStep(val label: String, val state: StepState)

/** Étapes d'une analyse en cours (« Lecture du message », « Vérification du lien »…). */
@Composable
fun StepProgress(steps: List<ProgressStep>, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Column(modifier.fillMaxWidth()) {
        steps.forEachIndexed { i, step ->
            if (i > 0) Rule()
            val state = stringResource(
                when (step.state) {
                    StepState.Done -> R.string.ds_step_done
                    StepState.Running -> R.string.ds_step_running
                    StepState.Todo -> R.string.ds_step_todo
                },
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .semantics(mergeDescendants = true) { stateDescription = state },
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (step.state) {
                    StepState.Done -> IconDisc(SafeDmIcons.Check, tone = Tone.Safe, size = DiscSize.Small)
                    StepState.Running -> CircularProgressIndicator(
                        modifier = Modifier.size(DiscSize.Small.disc),
                        color = c.actionPrimary,
                        trackColor = c.fieldHero,
                        strokeWidth = 3.dp,
                    )
                    StepState.Todo -> Box(Modifier.size(DiscSize.Small.disc).background(c.surfaceMist, CircleShape))
                }
                Text(
                    step.label,
                    style = SafeDmTheme.type.bodyLarge.copy(
                        fontWeight = if (step.state == StepState.Running) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (step.state == StepState.Todo) c.textSecondary else c.textPrimary,
                )
            }
        }
    }
}
