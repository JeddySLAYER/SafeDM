package com.safedm.feature.verify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.MistCard
import com.safedm.core.designsystem.component.ProgressStep
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.StepProgress
import com.safedm.core.designsystem.component.StepState
import com.safedm.core.designsystem.component.TopBarNavigation
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.model.CheckFailure
import com.safedm.core.model.CheckOutcome
import com.safedm.core.model.CheckStep

@Composable
internal fun AnalyzingRoute(
    onCancel: () -> Unit,
    onResult: (String) -> Unit,
    onError: (CheckFailure, String) -> Unit,
    viewModel: AnalyzingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.outcome.collect { outcome ->
            when (outcome) {
                is CheckOutcome.Done -> onResult(outcome.alertId)
                is CheckOutcome.Failed -> onError(outcome.cause, state.content)
            }
        }
    }
    AnalyzingScreen(state, onCancel)
}

/** Des étapes visibles plutôt qu'un simple chargement : l'utilisateur sait ce qui est vérifié. */
@Composable
internal fun AnalyzingScreen(state: AnalyzingUiState, onCancel: () -> Unit) {
    val c = SafeDmTheme.colors
    val labels = mapOf(
        CheckStep.READING to stringResource(R.string.analyzing_step_reading),
        CheckStep.KNOWN_TRAPS to stringResource(R.string.analyzing_step_traps),
        CheckStep.LINK to stringResource(R.string.analyzing_step_link),
        CheckStep.CONCLUSION to stringResource(R.string.analyzing_step_conclusion),
    )
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(
            "",
            Modifier.statusBarsPadding(),
            navigation = TopBarNavigation.Close,
            navigationLabel = stringResource(R.string.analyzing_cancel),
            onNavigate = onCancel,
        )
        Column(Modifier.padding(horizontal = SpacingTokens.screen)) {
            DisplayTitle(stringResource(R.string.analyzing_title))
            Spacer(Modifier.height(SpacingTokens.xl))
            MistCard {
                Text("« ${state.content} »", style = SafeDmTheme.type.body, color = c.textBody, maxLines = 4)
            }
            Spacer(Modifier.height(SpacingTokens.xl))
            StepProgress(
                CheckStep.entries.map { step ->
                    ProgressStep(
                        labels.getValue(step),
                        when {
                            step.ordinal < state.current.ordinal -> StepState.Done
                            step == state.current -> StepState.Running
                            else -> StepState.Todo
                        },
                    )
                },
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(SpacingTokens.lg))
            InfoNote(stringResource(R.string.analyzing_local), icon = SafeDmIcons.Lock, plain = true)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun AnalyzingPreview() = SafeDmTheme {
    AnalyzingScreen(AnalyzingUiState("Félicitations ! Vous avez gagné 500 000 FCFA.", CheckStep.LINK), {})
}
