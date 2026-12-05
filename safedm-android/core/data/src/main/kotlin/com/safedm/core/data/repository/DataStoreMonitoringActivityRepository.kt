package com.safedm.core.data.repository

import com.safedm.core.datastore.PreferencesDataSource
import com.safedm.core.domain.MonitoringActivity
import com.safedm.core.domain.MonitoringActivityRepository
import com.safedm.core.model.localEpochDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class DataStoreMonitoringActivityRepository @Inject constructor(
    private val source: PreferencesDataSource,
) : MonitoringActivityRepository {
    override val activity: Flow<MonitoringActivity> = source.monitoring.map { (day, count, last) ->
        MonitoringActivity(checkedToday = if (day == localEpochDay()) count else 0, lastCheckedAtEpochMillis = last)
    }

    override suspend fun recordChecked(atEpochMillis: Long) = source.recordChecked(localEpochDay(atEpochMillis), atEpochMillis)
}
