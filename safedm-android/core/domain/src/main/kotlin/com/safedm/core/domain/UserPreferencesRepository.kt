package com.safedm.core.domain

import com.safedm.core.model.DefaultMonitoredSources
import com.safedm.core.model.MessageSource
import kotlinx.coroutines.flow.Flow

data class UserPreferences(
    val onboardingDone: Boolean = false,
    val linkCheckBeforeOpen: Boolean = true,
    val onlineCheck: Boolean = false,
    val hideAlertText: Boolean = false,
    /** Identifiant ou e-mail du compte connecté, ou null. Le compte est facultatif. */
    val accountName: String? = null,
    val monitoredSources: Set<MessageSource> = DefaultMonitoredSources,
    /** Autres applications choisies (noms de paquets), en protection de base. */
    val otherApps: Set<String> = emptySet(),
    /** Notifier les actualités « arnaque en cours » et « agir maintenant ». */
    val newsNotifications: Boolean = true,
) {
    val signedIn: Boolean get() = accountName != null
}

/** Préférences de l'utilisateur. Le compte se gère par [AuthRepository]. */
interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setOnboardingDone(done: Boolean)
    suspend fun setLinkCheckBeforeOpen(enabled: Boolean)
    suspend fun setOnlineCheck(enabled: Boolean)
    suspend fun setHideAlertText(enabled: Boolean)
    suspend fun setMonitoredSources(sources: Set<MessageSource>)
    suspend fun setOtherApps(packages: Set<String>)
    suspend fun setNewsNotifications(enabled: Boolean)
}
