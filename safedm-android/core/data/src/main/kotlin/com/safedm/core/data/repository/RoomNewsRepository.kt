package com.safedm.core.data.repository

import com.safedm.core.database.BulletinDao
import com.safedm.core.database.toEntity
import com.safedm.core.database.toModel
import com.safedm.core.domain.NewsRepository
import com.safedm.core.domain.NewsSync
import com.safedm.core.model.Bulletin
import com.safedm.core.model.BulletinLevel
import com.safedm.core.network.api.SafeDmApi
import com.safedm.core.network.dto.BulletinDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

internal class RoomNewsRepository @Inject constructor(
    private val dao: BulletinDao,
    private val api: SafeDmApi,
) : NewsRepository {
    override fun observe(): Flow<List<Bulletin>> = dao.observe(System.currentTimeMillis()).map { list -> list.map { it.toModel() } }

    override fun observe(id: Int): Flow<Bulletin?> = dao.observe(id).map { it?.toModel() }

    override suspend fun refresh(): NewsSync {
        val remote = when (val r = call { api.bulletins() }) {
            is Call.Ok -> r.value.mapNotNull { it.toModel() }
            Call.Offline -> return NewsSync.Offline
            else -> return NewsSync.Failed
        }
        val known = dao.ids().toSet()
        dao.replaceAll(remote.map { it.toEntity() })
        return NewsSync.Done(remote.filter { it.id !in known })
    }

    override suspend fun markRead(id: Int) = dao.markRead(id)
}

/** Une date illisible écarte le bulletin plutôt que d'afficher une date fausse. */
internal fun BulletinDto.toModel(): Bulletin? {
    val published = parseIso(publishedAt) ?: return null
    return Bulletin(
        id = id,
        title = title,
        body = body,
        level = BulletinLevel.entries.firstOrNull { it.name.equals(level, ignoreCase = true) } ?: BulletinLevel.INFO,
        publishedAtEpochMillis = published,
        category = category,
        action = action,
        sourceName = sourceName,
        sourceUrl = sourceUrl?.takeIf { it.startsWith("https://") },
        expiresAtEpochMillis = expiresAt?.let(::parseIso),
    )
}

/** ISO 8601 du serveur (« 2026-12-05T10:15:30.123456Z » ou « +00:00 ») ; sans java.time (Android 7). */
internal fun parseIso(value: String): Long? {
    val m = Regex("""^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})(?:\.(\d+))?(Z|[+-]\d{2}:?\d{2})?$""").find(value.trim()) ?: return null
    val (date, time, fraction, zone) = m.destructured
    val tz = when {
        zone.isEmpty() || zone == "Z" -> "GMT"
        else -> "GMT" + zone.replace(":", "").let { it.substring(0, 3) + ":" + it.substring(3) }
    }
    val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone(tz); isLenient = false }
    return try {
        format.parse("$date $time")!!.time + fraction.take(3).padEnd(3, '0').toInt()
    } catch (_: ParseException) {
        null
    }
}
