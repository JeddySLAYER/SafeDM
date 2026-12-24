package com.safedm.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.GuideProgressRepository
import com.safedm.core.domain.MonitoringActivity
import com.safedm.core.domain.MonitoringActivityRepository
import com.safedm.core.domain.NewsRepository
import com.safedm.core.domain.ProtectionStatus
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.model.Alert
import com.safedm.core.model.Bulletin
import com.safedm.core.model.MessageSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
    /** L'actualité la plus récente, ou null : la section n'apparaît pas. */
    val latestNews: Bulletin? = null,
    /** Preuve que l'écoute fonctionne : messages vérifiés aujourd'hui et dernier vérifié. */
    val activity: MonitoringActivity = MonitoringActivity(),
    /** Défi du jour déjà fait, et série en cours (jours d'affilée). */
    val challengeDoneToday: Boolean = false,
    val streakDays: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    alerts: AlertRepository,
    prefs: UserPreferencesRepository,
    private val news: NewsRepository,
    activity: MonitoringActivityRepository,
    private val protection: ProtectionStatusRepository,
    guide: GuideProgressRepository,
) : ViewModel() {
    private val base = combine(
        alerts.observeAlerts(),
        prefs.preferences,
        protection.status,
        news.observe(),
        activity.activity,
    ) { list, p, status, bulletins, checked ->
        val monitored = p.monitoredSources.filter { it in status.installedSources }
        HomeUiState(
            level = status.level(),
            monitoredCount = monitored.size + p.otherApps.size,
            gmailPartial = MessageSource.GMAIL in monitored,
            accountInitial = p.accountName?.firstOrNull()?.uppercase(),
            latestAlerts = list.take(2),
            sourcePackages = status.installedSources,
            latestNews = bulletins.firstOrNull { !it.read } ?: bulletins.firstOrNull(),
            activity = checked,
        )
    }

    val state: StateFlow<HomeUiState> = combine(base, guide.progress) { s, g ->
        s.copy(challengeDoneToday = g.playedToday, streakDays = g.streakDays)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /** Tirer pour actualiser : relit les accès accordés et récupère les actualités. */
    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            protection.refresh()
            news.refresh()
            _refreshing.value = false
        }
    }
}

internal fun ProtectionStatus.level() = when {
    // Sans lecture des notifications ou sans droit d'alerter, SafeDM ne peut pas prévenir.
    !notificationAccess || !alertsAllowed -> ProtectionLevel.NO_ACCESS
    !batteryUnrestricted -> ProtectionLevel.BATTERY_RISK
    else -> ProtectionLevel.PROTECTED
}
