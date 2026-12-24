package com.safedm.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertDao {
    /** Historique visible : les verdicts « Sûr » restent consultables mais ne sont pas listés. */
    @Query("SELECT * FROM alerts WHERE severity != 'SAFE' ORDER BY received_at DESC")
    fun observeVisible(): Flow<List<AlertEntity>>

    /** Tout ce que SafeDM a vérifié, verdicts « Sûr » compris (liste « Messages vérifiés »). */
    @Query("SELECT * FROM alerts WHERE received_at >= :since ORDER BY received_at DESC")
    fun observeChecked(since: Long): Flow<List<AlertEntity>>

    @Query("SELECT * FROM alerts WHERE id = :id")
    fun observe(id: String): Flow<AlertEntity?>

    @Query("SELECT * FROM alerts WHERE id = :id")
    suspend fun get(id: String): AlertEntity?

    @Upsert
    suspend fun upsert(alert: AlertEntity)

    @Query("DELETE FROM alerts WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM alerts")
    suspend fun deleteAll()

    /** Rétention de 7 jours (PRODUCT.md). */
    @Query("DELETE FROM alerts WHERE received_at < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long): Int
}
