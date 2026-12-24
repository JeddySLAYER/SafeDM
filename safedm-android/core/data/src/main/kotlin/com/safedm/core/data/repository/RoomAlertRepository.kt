package com.safedm.core.data.repository

import com.safedm.core.database.AlertDao
import com.safedm.core.database.toEntity
import com.safedm.core.database.toModel
import com.safedm.core.domain.AlertRepository
import com.safedm.core.model.Alert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject
import javax.inject.Singleton

/** Historique chiffré. La rétention de 7 jours s'applique à chaque lecture et écriture. */
@Singleton
internal class RoomAlertRepository @Inject constructor(private val dao: AlertDao) : AlertRepository {
    override fun observeAlerts(): Flow<List<Alert>> =
        dao.observeVisible().onStart { purge() }.map { list -> list.map { it.toModel() } }

    override fun observeChecked(sinceEpochMillis: Long): Flow<List<Alert>> =
        dao.observeChecked(sinceEpochMillis).onStart { purge() }.map { list -> list.map { it.toModel() } }

    override fun observeAlert(id: String): Flow<Alert?> = dao.observe(id).map { it?.toModel() }

    override suspend fun get(id: String): Alert? = dao.get(id)?.toModel()

    override suspend fun save(alert: Alert) {
        dao.upsert(alert.toEntity())
        purge()
    }

    override suspend fun delete(id: String) = dao.delete(id)

    override suspend fun clear() = dao.deleteAll()

    private suspend fun purge() {
        dao.deleteOlderThan(System.currentTimeMillis() - AlertRepository.RETENTION_MILLIS)
    }
}
