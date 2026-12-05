package com.safedm.feature.verify

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.safedm.core.domain.CheckProgress
import com.safedm.core.domain.ContentChecker
import com.safedm.core.model.CheckOutcome
import com.safedm.core.model.CheckStep
import com.safedm.feature.verify.navigation.AnalyzingRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnalyzingUiState(val content: String, val current: CheckStep = CheckStep.READING)

@HiltViewModel
class AnalyzingViewModel @Inject constructor(
    savedState: SavedStateHandle,
    checker: ContentChecker,
) : ViewModel() {
    private val content = savedState.toRoute<AnalyzingRoute>().content
    private val _state = MutableStateFlow(AnalyzingUiState(content))
    val state: StateFlow<AnalyzingUiState> = _state

    /** Effet ponctuel : le résultat, consommé une seule fois par la navigation. */
    private val _outcome = Channel<CheckOutcome>(Channel.BUFFERED)
    val outcome = _outcome.receiveAsFlow()

    init {
        viewModelScope.launch {
            checker.check(content).collect { progress ->
                when (progress) {
                    is CheckProgress.Running -> _state.value = _state.value.copy(current = progress.step)
                    is CheckProgress.Finished -> _outcome.send(progress.outcome)
                }
            }
        }
    }
}
