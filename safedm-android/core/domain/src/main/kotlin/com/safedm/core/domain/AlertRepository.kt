package com.safedm.core.domain

import com.safedm.core.model.Alert
import kotlinx.coroutines.flow.Flow

/** Historique local des alertes : chiffré (SQLCipher), conservé 7 jours, jamais envoyé. */
interface AlertRepository {
    /** Alertes listées (sans les verdicts « Sûr »), de la plus récente à la plus ancienne. */
    fun observeAlerts(): Flow<List<Alert>>
    /** Messages vérifiés depuis [sinceEpochMillis], verdicts « Sûr » compris. */
    fun observeChecked(sinceEpochMillis: Long): Flow<List<Alert>>
    fun observeAlert(id: String): Flow<Alert?>
    suspend fun get(id: String): Alert?
    suspend fun save(alert: Alert)
    suspend fun delete(id: String)
    suspend fun clear()

    companion object {
        const val RETENTION_MILLIS = 7L * 24 * 60 * 60 * 1000
    }
}
