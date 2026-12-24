package com.safedm.core.datastore

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.safedm.core.domain.UserPreferences
import com.safedm.core.model.DefaultMonitoredSources
import com.safedm.core.model.MessageSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.store: DataStore<Preferences> by preferencesDataStore(
    name = "safedm_preferences",
    produceMigrations = { context -> listOf(RnMigration(context)) },
)

private object Keys {
    val OnboardingDone = booleanPreferencesKey("onboarding_done")
    val LinkCheck = booleanPreferencesKey("link_check_before_open")
    val OnlineCheck = booleanPreferencesKey("online_check")
    val HideText = booleanPreferencesKey("hide_alert_text")
    val AccountName = stringPreferencesKey("account_name")
    val Sources = stringSetPreferencesKey("monitored_sources")
    val OtherApps = stringSetPreferencesKey("other_apps")
    val RnMigrated = booleanPreferencesKey("rn_migrated")
    val NewsNotifications = booleanPreferencesKey("news_notifications")
    val DoneLessons = stringSetPreferencesKey("guide_done_lessons")
    val ChallengeDay = longPreferencesKey("guide_last_challenge_day")
    val Streak = intPreferencesKey("guide_streak")
    val CheckedDay = longPreferencesKey("monitor_checked_day")
    val CheckedCount = intPreferencesKey("monitor_checked_count")
    val LastChecked = longPreferencesKey("monitor_last_checked")
}

/** Progression du Guide telle qu'enregistrée ; la série est recalculée par rapport à aujourd'hui. */
data class StoredGuideProgress(val doneLessons: Set<String>, val lastChallengeEpochDay: Long?, val streak: Int)

/** Préférences persistées. Le jeton, lui, est chiffré à part (core:security). */
@Singleton
class PreferencesDataSource @Inject constructor(@ApplicationContext private val context: Context) {
    val preferences: Flow<UserPreferences> = context.store.data.map { p ->
        UserPreferences(
            onboardingDone = p[Keys.OnboardingDone] ?: false,
            linkCheckBeforeOpen = p[Keys.LinkCheck] ?: true,
            onlineCheck = p[Keys.OnlineCheck] ?: false,
            hideAlertText = p[Keys.HideText] ?: false,
            accountName = p[Keys.AccountName],
            monitoredSources = p[Keys.Sources]?.mapNotNull { name -> MessageSource.entries.firstOrNull { it.name == name } }?.toSet()
                ?: DefaultMonitoredSources,
            otherApps = p[Keys.OtherApps] ?: emptySet(),
            newsNotifications = p[Keys.NewsNotifications] ?: true,
        )
    }

    suspend fun setOnboardingDone(done: Boolean) = edit { it[Keys.OnboardingDone] = done }
    suspend fun setLinkCheckBeforeOpen(enabled: Boolean) = edit { it[Keys.LinkCheck] = enabled }
    suspend fun setOnlineCheck(enabled: Boolean) = edit { it[Keys.OnlineCheck] = enabled }
    suspend fun setHideAlertText(enabled: Boolean) = edit { it[Keys.HideText] = enabled }
    suspend fun setAccountName(name: String?) = edit { if (name == null) it.remove(Keys.AccountName) else it[Keys.AccountName] = name }
    suspend fun setMonitoredSources(sources: Set<MessageSource>) = edit { it[Keys.Sources] = sources.map { s -> s.name }.toSet() }

    suspend fun setOtherApps(packages: Set<String>) = edit { it[Keys.OtherApps] = packages }
    suspend fun setNewsNotifications(enabled: Boolean) = edit { it[Keys.NewsNotifications] = enabled }

    val guide: Flow<StoredGuideProgress> = context.store.data.map { p ->
        StoredGuideProgress(p[Keys.DoneLessons] ?: emptySet(), p[Keys.ChallengeDay], p[Keys.Streak] ?: 0)
    }

    suspend fun addDoneLesson(id: String) = edit { it[Keys.DoneLessons] = (it[Keys.DoneLessons] ?: emptySet()) + id }

    /** Défi terminé [today] : la série continue si le dernier date d'hier, sinon elle repart à 1. */
    suspend fun recordChallenge(today: Long) = edit { p ->
        val last = p[Keys.ChallengeDay]
        if (last == today) return@edit
        p[Keys.Streak] = if (last == today - 1) (p[Keys.Streak] ?: 0) + 1 else 1
        p[Keys.ChallengeDay] = today
    }

    /** (jour local du compteur, messages vérifiés ce jour-là, dernier message vérifié). */
    val monitoring: Flow<Triple<Long?, Int, Long?>> = context.store.data.map { p ->
        Triple(p[Keys.CheckedDay], p[Keys.CheckedCount] ?: 0, p[Keys.LastChecked])
    }

    suspend fun recordChecked(day: Long, at: Long) = edit { p ->
        p[Keys.CheckedCount] = if (p[Keys.CheckedDay] == day) (p[Keys.CheckedCount] ?: 0) + 1 else 1
        p[Keys.CheckedDay] = day
        p[Keys.LastChecked] = at
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.store.edit(block)
    }
}

/** Une seule fois : reprend les réglages de l'app RN si elle était installée avant. */
private class RnMigration(private val context: Context) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences) = currentData[Keys.RnMigrated] != true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val legacy = LegacyRnMapping.map(RnAsyncStorageReader.read(context, LegacyRnMapping.Keys))
        return currentData.toMutablePreferences().apply {
            this[Keys.RnMigrated] = true
            if (legacy != null) {
                this[Keys.OnboardingDone] = legacy.onboardingDone
                this[Keys.OnlineCheck] = legacy.onlineCheck
                this[Keys.HideText] = legacy.hideAlertText
                legacy.monitoredSources?.let { s -> this[Keys.Sources] = s.map { it.name }.toSet() }
                if (legacy.otherApps.isNotEmpty()) this[Keys.OtherApps] = legacy.otherApps
            }
        }
    }

    override suspend fun cleanUp() = Unit
}
