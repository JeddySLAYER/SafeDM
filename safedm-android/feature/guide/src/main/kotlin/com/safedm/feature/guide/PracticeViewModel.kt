package com.safedm.feature.guide

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

internal data class PracticeUiState(
    val index: Int = 0,
    val total: Int = GuideContent.dailyChallenge.size,
    val chosen: Answer? = null,
    val score: Int = 0,
    val finished: Boolean = false,
) {
    val question: Question get() = GuideContent.dailyChallenge[index]
}

/** Défi « Arnaque ou pas ? » : une réponse par question, explication, question suivante, score. */
@HiltViewModel
internal class PracticeViewModel @Inject constructor() : ViewModel() {
    private val _state = MutableStateFlow(PracticeUiState())
    val state: StateFlow<PracticeUiState> = _state

    fun choose(answer: Answer) = _state.update { s ->
        if (s.chosen != null) s else s.copy(chosen = answer, score = s.score + if (answer == s.question.answer) 1 else 0)
    }

    fun next() = _state.update { s ->
        if (s.index + 1 >= s.total) s.copy(finished = true) else s.copy(index = s.index + 1, chosen = null)
    }
}
