package com.safedm.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.InstalledApp
import com.safedm.core.domain.InstalledAppsRepository
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.model.MessageSource
import com.safedm.core.model.MonitorableSources
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer
import javax.inject.Inject

/** Une application recommandée : seulement si elle est installée sur ce téléphone. */
data class SourceOption(val source: MessageSource, val packageName: String, val checked: Boolean)

/** Une autre application du téléphone, en protection de base. */
data class OtherAppOption(val app: InstalledApp, val checked: Boolean)

data class OnboardingUiState(
    val sources: List<SourceOption> = emptyList(),
    /** Null tant que la liste se charge. */
    val otherApps: List<OtherAppOption>? = null,
    val query: String = "",
    val notificationAccess: Boolean = false,
    val alertsAllowed: Boolean = true,
    val batteryUnrestricted: Boolean = false,
) {
    val checkedCount: Int get() = sources.count { it.checked } + otherApps.orEmpty().count { it.checked }

    /** Les applications cochées d'abord, puis celles qui correspondent à la recherche. */
    val visibleOtherApps: List<OtherAppOption>
        get() {
            val all = otherApps.orEmpty()
            val q = query.fold()
            return if (q.isEmpty()) all.sortedByDescending { it.checked } else all.filter { q in it.app.label.fold() }
        }
}

private fun String.fold() = Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

/** Partagé par les écrans de l'onboarding : l'état vient d'Android, pas d'une supposition. */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository,
    private val protection: ProtectionStatusRepository,
    private val installedApps: InstalledAppsRepository,
) : ViewModel() {
    private val apps = MutableStateFlow<List<InstalledApp>?>(null)
    private val query = MutableStateFlow("")

    val state: StateFlow<OnboardingUiState> = combine(prefs.preferences, protection.status, apps, query) { p, status, list, q ->
        OnboardingUiState(
            sources = MonitorableSources.mapNotNull { source ->
                status.installedSources[source]?.let { SourceOption(source, it, source in p.monitoredSources) }
            },
            otherApps = list?.map { OtherAppOption(it, it.packageName in p.otherApps) },
            query = q,
            notificationAccess = status.notificationAccess,
            alertsAllowed = status.alertsAllowed,
            batteryUnrestricted = status.batteryUnrestricted,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OnboardingUiState())

    fun loadApps() {
        if (apps.value != null) return
        viewModelScope.launch { apps.value = installedApps.otherApps() }
    }

    fun search(text: String) {
        query.value = text
    }

    /** Enregistré tout de suite : rien à « valider » en plus. */
    fun toggle(source: MessageSource, on: Boolean) {
        viewModelScope.launch {
            val current = prefs.preferences.first().monitoredSources
            prefs.setMonitoredSources(if (on) current + source else current - source)
        }
    }

    fun toggleOther(packageName: String, on: Boolean) {
        viewModelScope.launch {
            val current = prefs.preferences.first().otherApps
            prefs.setOtherApps(if (on) current + packageName else current - packageName)
        }
    }

    fun refresh() = protection.refresh()
}
