package com.safedm.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.AuthRepository
import com.safedm.core.domain.CrashReports
import com.safedm.core.domain.DetectionRules
import com.safedm.core.domain.DetectionUpdates
import com.safedm.core.domain.ProtectionStatus
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.domain.UserPreferences
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.model.MessageSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val prefs: UserPreferences = UserPreferences(),
    val status: ProtectionStatus = ProtectionStatus(),
    val rules: DetectionRules = DetectionRules(),
) {
    /** Sources cochées ET installées, dans l'ordre d'affichage. */
    val monitored: List<MessageSource> get() = prefs.monitoredSources.filter { it in status.installedSources }.sortedBy { it.ordinal }
}

sealed interface SettingsAction {
    data class OnlineCheck(val on: Boolean) : SettingsAction
    data class HideText(val on: Boolean) : SettingsAction
    data class NewsNotifications(val on: Boolean) : SettingsAction
    data object ClearHistory : SettingsAction
    data object SignOut : SettingsAction
}

/** Réglages et État de la protection : mêmes données, deux écrans. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository,
    private val alerts: AlertRepository,
    private val auth: AuthRepository,
    private val protection: ProtectionStatusRepository,
    private val crashReports: CrashReports,
    updates: DetectionUpdates,
) : ViewModel() {
    private val _crash = MutableStateFlow(crashReports.last())

    /** Rapport du dernier plantage, à partager ou à effacer. */
    val crash: StateFlow<String?> = _crash

    fun forgetCrash() {
        crashReports.clear()
        _crash.value = null
    }

    /** Relit l'état réel (retour d'une demande Android). */
    fun refreshStatus() = protection.refresh()

    val state: StateFlow<SettingsUiState> = combine(prefs.preferences, protection.status, updates.rules, ::SettingsUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onAction(action: SettingsAction) {
        viewModelScope.launch {
            when (action) {
                is SettingsAction.OnlineCheck -> prefs.setOnlineCheck(action.on)
                is SettingsAction.HideText -> prefs.setHideAlertText(action.on)
                is SettingsAction.NewsNotifications -> prefs.setNewsNotifications(action.on)
                SettingsAction.ClearHistory -> alerts.clear()
                SettingsAction.SignOut -> auth.signOut()
            }
        }
    }
}
