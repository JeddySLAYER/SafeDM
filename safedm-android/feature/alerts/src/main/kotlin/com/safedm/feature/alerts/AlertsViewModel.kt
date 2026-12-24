package com.safedm.feature.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

enum class DayBucket { TODAY, YESTERDAY, EARLIER }

data class AlertGroup(val day: DayBucket, val alerts: List<Alert>)

sealed interface AlertsUiState {
    data object Loading : AlertsUiState

    /** Aucune alerte du tout : état vide pédagogique. */
    data object Empty : AlertsUiState

    data class Content(
        val filter: Severity?,
        val counts: Map<Severity, Int>,
        val groups: List<AlertGroup>,
        val sourcePackages: Map<MessageSource, String> = emptyMap(),
    ) : AlertsUiState
}

sealed interface AlertsAction {
    data class FilterChanged(val severity: Severity?) : AlertsAction
}

@HiltViewModel
class AlertsViewModel @Inject constructor(alerts: AlertRepository, protection: ProtectionStatusRepository) : ViewModel() {
    private val filter = MutableStateFlow<Severity?>(null)

    val state: StateFlow<AlertsUiState> = combine(alerts.observeAlerts(), filter, protection.status) { list, selected, status ->
        if (list.isEmpty()) {
            AlertsUiState.Empty
        } else {
            val visible = if (selected == null) list else list.filter { it.severity == selected }
            AlertsUiState.Content(
                filter = selected,
                counts = list.groupingBy { it.severity }.eachCount(),
                groups = groupByDay(visible, System.currentTimeMillis()),
                sourcePackages = status.installedSources,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlertsUiState.Loading)

    fun onAction(action: AlertsAction) = when (action) {
        is AlertsAction.FilterChanged -> filter.value = action.severity
    }

    companion object {
        /** Regroupe par jour calendaire local (Aujourd'hui, Hier, Plus tôt), du plus récent au plus ancien. */
        fun groupByDay(alerts: List<Alert>, now: Long): List<AlertGroup> {
            val startOfToday = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val startOfYesterday = startOfToday - 86_400_000L
            return alerts.sortedByDescending { it.receivedAtEpochMillis }
                .groupBy {
                    when {
                        it.receivedAtEpochMillis >= startOfToday -> DayBucket.TODAY
                        it.receivedAtEpochMillis >= startOfYesterday -> DayBucket.YESTERDAY
                        else -> DayBucket.EARLIER
                    }
                }
                .toSortedMap()
                .map { (day, list) -> AlertGroup(day, list) }
        }
    }
}
