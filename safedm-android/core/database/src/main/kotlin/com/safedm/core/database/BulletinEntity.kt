package com.safedm.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.safedm.core.model.Bulletin
import com.safedm.core.model.BulletinLevel
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "bulletins")
data class BulletinEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val body: String,
    val level: String,
    @ColumnInfo(name = "published_at") val publishedAt: Long,
    val category: String?,
    val action: String?,
    @ColumnInfo(name = "source_name") val sourceName: String?,
    @ColumnInfo(name = "source_url") val sourceUrl: String?,
    @ColumnInfo(name = "expires_at") val expiresAt: Long?,
    val read: Boolean,
)

fun BulletinEntity.toModel() = Bulletin(
    id = id,
    title = title,
    body = body,
    level = BulletinLevel.entries.firstOrNull { it.name == level } ?: BulletinLevel.INFO,
    publishedAtEpochMillis = publishedAt,
    category = category,
    action = action,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    expiresAtEpochMillis = expiresAt,
    read = read,
)

fun Bulletin.toEntity() = BulletinEntity(id, title, body, level.name, publishedAtEpochMillis, category, action, sourceName, sourceUrl, expiresAtEpochMillis, read)

@Dao
interface BulletinDao {
    @Query("SELECT * FROM bulletins WHERE expires_at IS NULL OR expires_at > :now ORDER BY published_at DESC")
    fun observe(now: Long): Flow<List<BulletinEntity>>

    @Query("SELECT * FROM bulletins WHERE id = :id")
    fun observe(id: Int): Flow<BulletinEntity?>

    @Query("SELECT id FROM bulletins")
    suspend fun ids(): List<Int>

    @Query("SELECT id FROM bulletins WHERE read = 1")
    suspend fun readIds(): List<Int>

    @Query("UPDATE bulletins SET read = 1 WHERE id = :id")
    suspend fun markRead(id: Int)

    @Query("DELETE FROM bulletins WHERE id NOT IN (:keep)")
    suspend fun deleteAllExcept(keep: List<Int>)

    @Query("DELETE FROM bulletins")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(items: List<BulletinEntity>)

    /** Le serveur fait foi : un bulletin retiré disparaît, l'état « lu » est conservé. */
    @Transaction
    suspend fun replaceAll(items: List<BulletinEntity>) {
        if (items.isEmpty()) deleteAll() else deleteAllExcept(items.map { it.id })
        val read = readIds().toSet()
        upsert(items.map { it.copy(read = it.id in read) })
    }
}
