package com.safedm.feature.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.safedm.core.domain.AlertRepository
import com.safedm.core.model.Alert
import com.safedm.feature.result.navigation.ResultRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ResultUiState {
    data object Loading : ResultUiState
    data object Missing : ResultUiState
    data class Content(val alert: Alert) : ResultUiState
}

@HiltViewModel
class ResultViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val alerts: AlertRepository,
) : ViewModel() {
    private val alertId = savedState.toRoute<ResultRoute>().alertId

    val state: StateFlow<ResultUiState> = alerts.observeAlert(alertId)
        .map { alert -> if (alert == null) ResultUiState.Missing else ResultUiState.Content(alert) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResultUiState.Loading)

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            alerts.delete(alertId)
            onDone()
        }
    }

    /** « Pas une arnaque » : retour d'utilisateur, envoyé au moteur à l'étape 5 (SubmitFeedbackUseCase). */
    fun markNotScam(onDone: () -> Unit) = delete(onDone)
}
