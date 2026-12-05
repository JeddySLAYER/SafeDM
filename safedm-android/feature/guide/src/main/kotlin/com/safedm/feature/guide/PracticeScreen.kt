package com.safedm.feature.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.ChatBubble
import com.safedm.core.designsystem.component.ChoiceButton
import com.safedm.core.designsystem.component.ChoiceState
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.HeroField
import com.safedm.core.designsystem.component.ProgressHeader
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.clip

@Composable
internal fun PracticeRoute(onQuit: () -> Unit, viewModel: PracticeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PracticeScreen(state, viewModel::choose, viewModel::next, onQuit)
}

@Composable
internal fun PracticeScreen(state: PracticeUiState, onChoose: (Answer) -> Unit, onNext: () -> Unit, onQuit: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        ProgressHeader(
            current = if (state.finished) state.total else state.index + 1,
            total = state.total,
            modifier = Modifier.statusBarsPadding(),
            onClose = onQuit,
            closeLabel = stringResource(R.string.practice_quit),
            isQuiz = true,
        )
        if (state.finished) {
            Column(Modifier.weight(1f)) {
                StatusScreen(
                    SafeDmIcons.Target,
                    stringResource(R.string.practice_score_title, state.score, state.total),
                    stringResource(R.string.practice_score_body),
                    tone = Tone.Brand,
                )
            }
            BottomActionBar { SafeDmButton(stringResource(R.string.practice_finish), onQuit, variant = ButtonVariant.Ink) }
            return@Column
        }
        val q = state.question
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.lg),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.lg),
        ) {
            DisplayTitle(q.prompt, style = SafeDmTheme.type.headline)
            ChatBubble(q.message, sender = q.sender)
            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                listOf(
                    Answer.SCAM to R.string.practice_choice_scam,
                    Answer.NORMAL to R.string.practice_choice_normal,
                    Answer.UNSURE to R.string.practice_choice_unsure,
                ).forEach { (answer, label) ->
                    val choiceState = when {
                        state.chosen == null -> ChoiceState.Idle
                        answer == q.answer -> ChoiceState.Correct
                        answer == state.chosen -> if (answer == Answer.UNSURE) ChoiceState.Dimmed else ChoiceState.Wrong
                        else -> ChoiceState.Dimmed
                    }
                    ChoiceButton(stringResource(label), choiceState, { onChoose(answer) })
                }
            }
            state.chosen?.let { chosen ->
                val tone = when (chosen) {
                    q.answer -> Tone.Safe
                    Answer.UNSURE -> Tone.Brand
                    else -> Tone.Critical
                }
                HeroField(
                    Modifier
                        .fillMaxWidth()
                        .clip(ShapeTokens.field)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    tone = tone,
                    contentPadding = PaddingValues(SpacingTokens.xl),
                    verticalSpacing = SpacingTokens.sm,
                ) {
                    DisplayTitle(
                        stringResource(
                            when (chosen) {
                                q.answer -> R.string.practice_right
                                Answer.UNSURE -> R.string.practice_unsure
                                else -> R.string.practice_wrong
                            },
                        ),
                        style = SafeDmTheme.type.title,
                    )
                    Text(q.explanation, style = SafeDmTheme.type.bodySmall)
                }
            }
        }
        if (state.chosen != null) {
            BottomActionBar {
                SafeDmButton(
                    stringResource(if (state.index + 1 >= state.total) R.string.practice_finish else R.string.practice_next),
                    onNext,
                    variant = ButtonVariant.Ink,
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PracticePreview() = SafeDmTheme { PracticeScreen(PracticeUiState(chosen = Answer.NORMAL, score = 1), {}, {}, {}) }
