package com.safedm.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.safedm.core.model.Alert
import com.safedm.core.model.Fact
import com.safedm.core.model.FactKind
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Reason
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Une alerte de l'historique. Les listes sont stockées en JSON (petites, jamais interrogées). */
@Entity(tableName = "alerts", indices = [Index("received_at")])
data class AlertEntity(
    @PrimaryKey val id: String,
    val source: String,
    val severity: String,
    val category: String,
    @androidx.room.ColumnInfo(name = "received_at") val receivedAt: Long,
    val preview: String,
    val message: String,
    val decision: String,
    val summary: String,
    val highlights: String,
    val sender: String?,
    @androidx.room.ColumnInfo(name = "sender_note") val senderNote: String?,
    val url: String?,
    @androidx.room.ColumnInfo(name = "url_emphasis") val urlEmphasis: String?,
    val reasons: String,
    val advice: String,
    val note: String?,
    @androidx.room.ColumnInfo(name = "risk_score") val riskScore: Int,
    @androidx.room.ColumnInfo(name = "similar_count") val similarCount: Int,
    @androidx.room.ColumnInfo(name = "source_package") val sourcePackage: String? = null,
    @androidx.room.ColumnInfo(name = "source_label") val sourceLabel: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "[]") val facts: String = "[]",
)

@Serializable
private data class FactJson(val kind: String, val value: String)

@Serializable
private data class ReasonJson(val kind: String, val title: String, val detail: String? = null)

private val json = Json { ignoreUnknownKeys = true }
private val Strings = ListSerializer(String.serializer())
private val Reasons = ListSerializer(ReasonJson.serializer())
private val Facts = ListSerializer(FactJson.serializer())

/** Une ligne abîmée perd un détail ; elle ne doit jamais empêcher l'app de s'ouvrir. */
private fun <T> decodeOrEmpty(serializer: KSerializer<List<T>>, value: String): List<T> =
    runCatching { json.decodeFromString(serializer, value) }.getOrDefault(emptyList())

/** Retire les moitiés de caractère (emoji coupé en deux) : SQLite les écrit mal et le JSON devient illisible. */
internal fun wellFormed(text: String): String = text.filterIndexed { i, c ->
    when {
        c.isHighSurrogate() -> text.getOrNull(i + 1)?.isLowSurrogate() == true
        c.isLowSurrogate() -> text.getOrNull(i - 1)?.isHighSurrogate() == true
        else -> true
    }
}

/** Une valeur d'énumération inconnue (base écrite par une version plus récente) retombe sur un défaut sûr. */
private inline fun <reified E : Enum<E>> enumOr(name: String, fallback: E): E = enumValues<E>().firstOrNull { it.name == name } ?: fallback

fun Alert.toEntity() = AlertEntity(
    id = id,
    source = source.name,
    severity = severity.name,
    category = category.name,
    receivedAt = receivedAtEpochMillis,
    preview = preview,
    message = message,
    decision = decision,
    summary = summary,
    highlights = json.encodeToString(Strings, highlights.map(::wellFormed)),
    sender = sender,
    senderNote = senderNote,
    url = url,
    urlEmphasis = urlEmphasis,
    reasons = json.encodeToString(Reasons, reasons.map { ReasonJson(it.kind.name, wellFormed(it.title), it.detail?.let(::wellFormed)) }),
    advice = json.encodeToString(Strings, advice),
    note = note,
    riskScore = riskScore,
    similarCount = similarCount,
    sourcePackage = sourcePackage,
    sourceLabel = sourceLabel,
    facts = json.encodeToString(Facts, facts.map { FactJson(it.kind.name, wellFormed(it.value)) }),
)

fun AlertEntity.toModel() = Alert(
    id = id,
    source = enumOr(source, MessageSource.MANUAL),
    severity = enumOr(severity, Severity.UNCERTAIN),
    category = enumOr(category, ThreatCategory.UNKNOWN),
    receivedAtEpochMillis = receivedAt,
    preview = preview,
    message = message,
    decision = decision,
    summary = summary,
    highlights = decodeOrEmpty(Strings, highlights),
    sender = sender,
    senderNote = senderNote,
    url = url,
    urlEmphasis = urlEmphasis,
    reasons = decodeOrEmpty(Reasons, reasons).map { Reason(enumOr(it.kind, ReasonKind.entries.first()), it.title, it.detail) },
    advice = decodeOrEmpty(Strings, advice),
    note = note,
    riskScore = riskScore,
    similarCount = similarCount,
    sourcePackage = sourcePackage,
    sourceLabel = sourceLabel,
    // Un type inconnu (base écrite par une version plus récente) est ignoré plutôt que mal affiché.
    facts = decodeOrEmpty(Facts, facts).mapNotNull { f -> FactKind.entries.firstOrNull { it.name == f.kind }?.let { Fact(it, f.value) } },
)
