package com.safedm.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.ProtectionStatus
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Ce que l'Accueil peut affirmer : seulement ce qu'Android autorise réellement. */
enum class ProtectionLevel { PROTECTED, BATTERY_RISK, NO_ACCESS }

data class HomeUiState(
    val level: ProtectionLevel = ProtectionLevel.PROTECTED,
    /** Applications cochées ET installées. */
    val monitoredCount: Int = 0,
    val gmailPartial: Boolean = false,
    /** Initiale du compte connecté, ou null (compte facultatif). */
    val accountInitial: String? = null,
    val latestAlerts: List<Alert> = emptyList(),
    val sourcePackages: Map<MessageSource, String> = emptyMap(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    alerts: AlertRepository,
    prefs: UserPreferencesRepository,
    protection: ProtectionStatusRepository,
) : ViewModel() {
    val state: StateFlow<HomeUiState> = combine(alerts.observeAlerts(), prefs.preferences, protection.status) { list, p, status ->
        val monitored = p.monitoredSources.filter { it in status.installedSources }
        HomeUiState(
            level = status.level(),
            monitoredCount = monitored.size + p.otherApps.size,
            gmailPartial = MessageSource.GMAIL in monitored,
            accountInitial = p.accountName?.firstOrNull()?.uppercase(),
            latestAlerts = list.take(2),
            sourcePackages = status.installedSources,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}

internal fun ProtectionStatus.level() = when {
    // Sans lecture des notifications ou sans droit d'alerter, SafeDM ne peut pas prévenir.
    !notificationAccess || !alertsAllowed -> ProtectionLevel.NO_ACCESS
    !batteryUnrestricted -> ProtectionLevel.BATTERY_RISK
    else -> ProtectionLevel.PROTECTED
}
