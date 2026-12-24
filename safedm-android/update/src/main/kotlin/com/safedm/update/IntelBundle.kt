package com.safedm.update

import com.safedm.engine.api.BrandSpec
import com.safedm.engine.api.IntelPack
import com.safedm.engine.api.PhraseRule
import com.safedm.engine.api.SignalType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Format du paquet (schéma 1), tel que produit par `app/services/intel_bundle.py`. */
@Serializable
internal data class IntelBundle(
    val schema: Int,
    val version: Int,
    @SerialName("issued_at") val issuedAt: String? = null,
    @SerialName("min_app_version") val minAppVersion: Int = 1,
    @SerialName("blocked_domains") val blockedDomains: List<String> = emptyList(),
    val brands: List<BrandJson> = emptyList(),
    val phrases: List<PhraseJson> = emptyList(),
    val quiz: List<QuizQuestionJson> = emptyList(),
) {
    @Serializable
    data class BrandJson(val name: String, val domains: List<String>, val keywords: List<String> = emptyList())

    @Serializable
    data class PhraseJson(val type: String, val pattern: String, val weight: Int)

    @Serializable
    data class QuizQuestionJson(
        val id: String,
        val category: String? = null,
        val prompt: String,
        val choices: List<ChoiceJson>,
        val explanation: String? = null,
        val message: String? = null,
        val sender: String? = null,
    )

    @Serializable
    data class ChoiceJson(val text: String, val correct: Boolean = false)

    companion object {
        const val SCHEMA = 1
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(bytes: ByteArray): IntelBundle = json.decodeFromString(serializer(), bytes.decodeToString())
    }
}

class IntelRejected(reason: String) : Exception(reason)

/**
 * Contrôles de l'app, en plus de ceux du serveur : un paquet signé mais mauvais (erreur humaine)
 * ne doit ni bloquer les grands sites, ni ajouter des règles démesurées, ni casser l'analyse.
 */
internal object IntelValidation {
    private const val MAX_DOMAINS = 50_000
    private const val MAX_PHRASES = 500
    private val Domain = Regex("""^(?=.{4,253}$)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$""")
    private val NeverBlock = setOf(
        "google.com", "youtube.com", "whatsapp.com", "wa.me", "facebook.com", "gouv.tg", "togocom.tg",
        "moov-africa.tg", "yas.tg", "wikipedia.org", "apple.com", "microsoft.com",
    )
    private val AllowedTypes = setOf(
        SignalType.SECRET_CODE_REQUEST, SignalType.USSD_TRANSFER, SignalType.MONEY_REQUEST, SignalType.ADVANCE_FEE,
        SignalType.ACCOUNT_THREAT, SignalType.CREDENTIALS, SignalType.PRIZE, SignalType.JOB_OFFER, SignalType.INVESTMENT,
        SignalType.NEW_NUMBER, SignalType.FAMILY_EMERGENCY, SignalType.AUTHORITY_CLAIM, SignalType.URGENCY,
    )

    /** Messages ordinaires : aucune règle ajoutée ne doit s'y déclencher. */
    private val Ordinary = listOf(
        "salut, ca va ? on se voit demain au marche a 18h",
        "vous avez recu 5000 fcfa de 90123456. nouveau solde : 12500 fcfa",
        "votre code whatsapp : 123-456. ne le partagez avec personne.",
        "joyeux anniversaire maman, que dieu te benisse",
    )

    fun toPack(b: IntelBundle): IntelPack {
        if (b.schema != IntelBundle.SCHEMA) throw IntelRejected("schéma ${b.schema} inconnu")
        if (b.blockedDomains.size > MAX_DOMAINS || b.phrases.size > MAX_PHRASES) throw IntelRejected("paquet démesuré")
        val blocked = b.blockedDomains.map { it.trim().lowercase() }.toSet()
        blocked.forEach { d ->
            if (!Domain.matches(d)) throw IntelRejected("domaine invalide")
            if (d in NeverBlock || NeverBlock.any { d.endsWith(".$it") }) throw IntelRejected("domaine protégé bloqué : $d")
        }
        val brands = b.brands.map { br ->
            if (br.name.isBlank() || br.domains.isEmpty() || br.domains.any { !Domain.matches(it) || it in blocked }) {
                throw IntelRejected("marque invalide : ${br.name}")
            }
            BrandSpec(br.name, br.domains, br.keywords.map { it.lowercase() }.filter { it.length >= 3 })
        }
        val phrases = b.phrases.map { p ->
            val type = SignalType.entries.firstOrNull { it.name == p.type }?.takeIf { it in AllowedTypes }
                ?: throw IntelRejected("type de règle refusé : ${p.type}")
            if (p.weight !in 1..40 || p.pattern.length !in 3..200) throw IntelRejected("règle hors limites")
            val regex = runCatching { Regex("(?<![a-z0-9])(?:${p.pattern})(?![a-z0-9])") }.getOrElse { throw IntelRejected("motif illisible") }
            if (Ordinary.any { regex.containsMatchIn(it) }) throw IntelRejected("règle trop large : ${p.pattern}")
            PhraseRule(type, regex, p.weight)
        }
        b.quiz.forEach { q ->
            if (q.id.isBlank() || q.prompt.isBlank() || q.choices.size !in 2..4 || q.choices.count { it.correct } != 1) throw IntelRejected("question ${q.id} invalide")
        }
        return IntelPack(b.version, blocked, brands, phrases)
    }
}
