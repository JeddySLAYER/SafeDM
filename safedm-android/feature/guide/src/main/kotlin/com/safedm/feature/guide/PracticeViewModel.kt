package com.safedm.feature.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.GuideProgressRepository
import com.safedm.core.domain.QuizQuestion
import com.safedm.core.domain.QuizRepository
import com.safedm.core.model.Severity
import com.safedm.core.model.localEpochDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Réponse choisie : l'index d'un choix, ou « je ne sais pas ». */
internal sealed interface Pick {
    data class Choice(val index: Int) : Pick
    data object Unsure : Pick
}

internal data class PracticeUiState(
    val questions: List<QuizQuestion> = emptyList(),
    val index: Int = 0,
    val pick: Pick? = null,
    val score: Int = 0,
    val finished: Boolean = false,
) {
    val total: Int get() = questions.size
    val question: QuizQuestion? get() = questions.getOrNull(index)
    val correctIndex: Int get() = question?.choices?.indexOfFirst { it.correct } ?: -1
    val answeredRight: Boolean get() = (pick as? Pick.Choice)?.index == correctIndex
}

/** Défi du jour : une réponse par question, explication, question suivante, score, série. */
@HiltViewModel
internal class PracticeViewModel @Inject constructor(
    quiz: QuizRepository,
    alerts: AlertRepository,
    private val progress: GuideProgressRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(PracticeUiState())
    val state: StateFlow<PracticeUiState> = _state

    init {
        viewModelScope.launch {
            val recent = alerts.observeAlerts().first().filter { it.severity != Severity.SAFE }.map { it.category }.toSet()
            _state.value = PracticeUiState(DailyQuiz.pick(quiz.questions(), recent, localEpochDay()))
        }
    }

    fun choose(pick: Pick) = _state.update { s ->
        if (s.pick != null || s.question == null) {
            s
        } else {
            val right = (pick as? Pick.Choice)?.index == s.correctIndex
            s.copy(pick = pick, score = s.score + if (right) 1 else 0)
        }
    }

    fun next() {
        val s = _state.value
        if (s.index + 1 >= s.total) {
            _state.value = s.copy(finished = true)
            viewModelScope.launch { progress.recordChallengeDone() }
        } else {
            _state.value = s.copy(index = s.index + 1, pick = null)
        }
    }
}
