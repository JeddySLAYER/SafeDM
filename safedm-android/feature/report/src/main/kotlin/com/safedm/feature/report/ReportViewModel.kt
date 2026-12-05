package com.safedm.feature.report

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.safedm.core.domain.ReportCategory
import com.safedm.core.domain.ReportRepository
import com.safedm.core.domain.ReportResult
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.feature.report.navigation.ReportRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ReportError { OFFLINE, FAILED, EMPTY_TEXT }

data class ReportUiState(
    /** Faux quand on signale un message collé (pas d'alerte enregistrée). */
    val fromAlert: Boolean = true,
    val category: ReportCategory = ReportCategory.MOBILE_MONEY,
    val text: String = "",
    val signedIn: Boolean = false,
    val sending: Boolean = false,
    val error: ReportError? = null,
)

sealed interface ReportEffect {
    data class Sent(val reportId: Int) : ReportEffect
    data object NeedsSignIn : ReportEffect
}

private data class Form(val category: ReportCategory, val text: String, val sending: Boolean, val error: ReportError?)

@HiltViewModel
class ReportViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val reports: ReportRepository,
    prefs: UserPreferencesRepository,
) : ViewModel() {
    private val alertId = savedState.toRoute<ReportRoute>().alertId
    private val form = MutableStateFlow(Form(if (alertId == null) ReportCategory.UNKNOWN else ReportCategory.MOBILE_MONEY, "", false, null))
    private val effects = Channel<ReportEffect>(Channel.BUFFERED)
    val effect = effects.receiveAsFlow()

    val state: StateFlow<ReportUiState> = combine(form, prefs.preferences) { f, p ->
        ReportUiState(alertId != null, f.category, f.text, p.signedIn, f.sending, f.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportUiState(fromAlert = alertId != null))

    fun select(category: ReportCategory) = form.update { it.copy(category = category) }

    fun editText(text: String) = form.update { it.copy(text = text, error = null) }

    fun send() {
        val f = form.value
        if (f.sending) return
        if (alertId == null && f.text.isBlank()) {
            form.update { it.copy(error = ReportError.EMPTY_TEXT) }
            return
        }
        viewModelScope.launch {
            form.update { it.copy(sending = true, error = null) }
            val result = if (alertId != null) reports.reportAlert(alertId, f.category) else reports.reportText(f.text, f.category)
            form.update { it.copy(sending = false, error = result.toError()) }
            when (result) {
                is ReportResult.Sent -> effects.send(ReportEffect.Sent(result.reportId))
                ReportResult.NeedsSignIn -> effects.send(ReportEffect.NeedsSignIn)
                else -> Unit
            }
        }
    }

    private fun ReportResult.toError() = when (this) {
        ReportResult.Offline -> ReportError.OFFLINE
        ReportResult.Failed -> ReportError.FAILED
        else -> null
    }
}
