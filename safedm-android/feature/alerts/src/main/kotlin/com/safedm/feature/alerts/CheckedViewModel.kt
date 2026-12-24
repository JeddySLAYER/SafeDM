package com.safedm.feature.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface CheckedUiState {
    data object Loading : CheckedUiState

    /** [total] : tous les messages vérifiés dans la fenêtre de 7 jours ; [today] : ceux d'aujourd'hui. */
    data class Content(
        val today: Int,
        val total: Int,
        val safe: Int,
        val groups: List<AlertGroup>,
        val sourcePackages: Map<MessageSource, String> = emptyMap(),
    ) : CheckedUiState
}

/** Tout ce que SafeDM a vérifié (verdicts « Sûr » compris), du plus récent au plus ancien. */
@HiltViewModel
class CheckedViewModel @Inject constructor(alerts: AlertRepository, protection: ProtectionStatusRepository) : ViewModel() {
    val state: StateFlow<CheckedUiState> = combine(
        alerts.observeChecked(System.currentTimeMillis() - AlertRepository.RETENTION_MILLIS),
        protection.status,
    ) { list, status -> content(list, status.installedSources, System.currentTimeMillis()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckedUiState.Loading)

    companion object {
        internal fun content(list: List<Alert>, sources: Map<MessageSource, String>, now: Long): CheckedUiState.Content {
            val groups = AlertsViewModel.groupByDay(list, now)
            return CheckedUiState.Content(
                today = groups.firstOrNull { it.day == DayBucket.TODAY }?.alerts?.size ?: 0,
                total = list.size,
                safe = list.count { it.severity == com.safedm.core.model.Severity.SAFE },
                groups = groups,
                sourcePackages = sources,
            )
        }
    }
}
