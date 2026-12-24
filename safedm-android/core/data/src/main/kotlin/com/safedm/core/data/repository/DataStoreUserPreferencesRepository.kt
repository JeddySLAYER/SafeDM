package com.safedm.core.data.repository

import com.safedm.core.datastore.PreferencesDataSource
import com.safedm.core.domain.UserPreferences
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.model.MessageSource
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

internal class DataStoreUserPreferencesRepository @Inject constructor(private val source: PreferencesDataSource) : UserPreferencesRepository {
    override val preferences: Flow<UserPreferences> = source.preferences
    override suspend fun setOnboardingDone(done: Boolean) = source.setOnboardingDone(done)
    override suspend fun setLinkCheckBeforeOpen(enabled: Boolean) = source.setLinkCheckBeforeOpen(enabled)
    override suspend fun setOnlineCheck(enabled: Boolean) = source.setOnlineCheck(enabled)
    override suspend fun setHideAlertText(enabled: Boolean) = source.setHideAlertText(enabled)
    override suspend fun setMonitoredSources(sources: Set<MessageSource>) = source.setMonitoredSources(sources)
    override suspend fun setOtherApps(packages: Set<String>) = source.setOtherApps(packages)

    override suspend fun setNewsNotifications(enabled: Boolean) = source.setNewsNotifications(enabled)
}
